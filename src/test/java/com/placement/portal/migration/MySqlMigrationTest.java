package com.placement.portal.migration;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.output.MigrateResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import javax.sql.DataSource;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// The Flyway migrations against a real MySQL 8.4 (the version docker-compose.yml uses), in Docker.
// Skipped when Docker is not available. The application context starts on a fresh database with
// the real production settings (Flyway + sample data, Hibernate only validates), and older
// databases are upgraded with Flyway directly.
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {
        "spring.flyway.enabled=true",
        "spring.flyway.locations=classpath:db/migration,classpath:db/sample-data",
        "spring.flyway.baseline-on-migrate=true",
        "spring.flyway.baseline-version=0",
        "spring.jpa.hibernate.ddl-auto=validate" })
@AutoConfigureMockMvc
class MySqlMigrationTest {

    @Container
    @ServiceConnection
    static final MySQLContainer MYSQL = new MySQLContainer("mysql:8.4");

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private MockMvc mvc;

    // --- A new database: what Docker Compose and a fresh install get ---

    @Test
    void newDatabaseGetsEveryMigrationAndMatchesTheEntities() {
        // the context started, so Hibernate validated every entity against the migrated tables
        List<String> applied = jdbc.queryForList(
                "SELECT COALESCE(version, description) FROM flyway_schema_history WHERE success = 1 ORDER BY installed_rank",
                String.class);
        assertEquals(List.of("1", "2", "3", "sample data"), applied);
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM placement_policy WHERE id = 1", Integer.class));
    }

    @Test
    void sampleDataIsLoadedAndItsPasswordsWork() throws Exception {
        mvc.perform(get("/api/admin/students").with(httpBasic("admin@placement.com", "admin123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(5));
        mvc.perform(get("/api/recruiter/jobs").with(httpBasic("recruiter@zoho.com", "recruiter123")))
                .andExpect(status().isOk());
    }

    @Test
    void healthEndpointsAreUp() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/actuator/health/readiness")).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/actuator/health/liveness")).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/actuator/env")).andExpect(status().isNotFound());
    }

    // --- An original install from before Phase 1 (only 5 tables, enum status) ---

    @Test
    void originalDatabaseIsUpgradedAndKeepsItsData() {
        DataSource ds = newDatabase("legacy_original", "db/legacy/original-schema.sql");
        MigrateResult result = migrate(ds);
        assertTrue(result.success);
        JdbcTemplate legacy = new JdbcTemplate(ds);

        assertEquals(List.of("0", "1", "2", "3"), legacy.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success = 1 ORDER BY installed_rank", String.class));
        // existing rows survived and were converted
        assertEquals("SHORTLISTED", legacy.queryForObject("SELECT status FROM applications WHERE id = 1", String.class));
        assertEquals(6.5, legacy.queryForObject("SELECT package_lpa FROM jobs WHERE id = 1", Double.class));
        assertEquals(0.0, legacy.queryForObject("SELECT package_lpa FROM jobs WHERE id = 2", Double.class));
        assertEquals(0, legacy.queryForObject("SELECT active_backlogs FROM students WHERE id = 1", Integer.class));
        assertEquals(1, legacy.queryForObject(
                "SELECT COUNT(*) FROM application_status_history WHERE application_id = 1 AND to_status = 'SHORTLISTED'",
                Integer.class));
        // the new stages fit in the status column
        legacy.update("UPDATE applications SET status = 'TECHNICAL' WHERE id = 1");
        // deleting a company now cascades to its jobs and their applications
        legacy.update("DELETE FROM companies WHERE id = 1");
        assertEquals(0, legacy.queryForObject("SELECT COUNT(*) FROM applications", Integer.class));
        // no helper procedures are left behind
        assertEquals(0, legacy.queryForObject(
                "SELECT COUNT(*) FROM information_schema.routines WHERE routine_schema = DATABASE()", Integer.class));

        assertEquals(columns(jdbc), columns(legacy), "upgraded database has exactly the columns of a new one");
        assertEquals(0, migrate(ds).migrationsExecuted, "running again changes nothing");
    }

    // --- A database Hibernate (ddl-auto=update) already brought up to date, before Flyway ---

    @Test
    void hibernateCreatedDatabaseIsTakenOverWithoutErrors() {
        DataSource ds = newDatabase("legacy_hibernate", "db/legacy/hibernate-updated-schema.sql");
        assertTrue(migrate(ds).success);
        JdbcTemplate legacy = new JdbcTemplate(ds);
        assertEquals(7.0, legacy.queryForObject("SELECT package_lpa FROM jobs WHERE id = 1", Double.class));
        assertEquals(1, legacy.queryForObject("SELECT COUNT(*) FROM placement_policy", Integer.class));
        assertEquals(columns(jdbc), columns(legacy));
    }

    // Flyway configured like the application (without the sample data)
    private static MigrateResult migrate(DataSource ds) {
        return Flyway.configure().dataSource(ds).locations("classpath:db/migration")
                .baselineOnMigrate(true).baselineVersion("0").load().migrate();
    }

    private static DataSource newDatabase(String name, String script) {
        DriverManagerDataSource root = dataSource("", "root");
        new JdbcTemplate(root).execute("CREATE DATABASE " + name);
        DriverManagerDataSource ds = dataSource(name, "root");
        new ResourceDatabasePopulator(new ClassPathResource(script)).execute(ds);
        return ds;
    }

    private static DriverManagerDataSource dataSource(String database, String user) {
        String url = "jdbc:mysql://" + MYSQL.getHost() + ":" + MYSQL.getMappedPort(3306) + "/" + database
                + "?allowPublicKeyRetrieval=true&useSSL=false";
        return new DriverManagerDataSource(url, user, MYSQL.getPassword());
    }

    // table.column type null/not-null, for every table except Flyway's own
    private static Set<String> columns(JdbcTemplate db) {
        Set<String> result = new TreeSet<>();
        for (Map<String, Object> row : db.queryForList("SELECT table_name t, column_name c, column_type ty, is_nullable n "
                + "FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name <> 'flyway_schema_history'")) {
            result.add(row.get("t") + "." + row.get("c") + " " + row.get("ty") + " " + row.get("n"));
        }
        return result;
    }
}
