-- =====================================================
-- V1: the portal's ORIGINAL schema (before Phase 1), exactly as Hibernate first created it.
-- Every statement is "IF NOT EXISTS", so on a database that already has these tables
-- (an install from before Flyway) nothing changes; on a new database it creates them.
-- V2 then upgrades both kinds of database to the current schema in the same way.
-- =====================================================

CREATE TABLE IF NOT EXISTS admins (
    id       BIGINT       NOT NULL AUTO_INCREMENT,
    email    VARCHAR(255) NOT NULL,
    name     VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY UK47bvqemyk6vlm0w7crc3opdd4 (email)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS students (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    cgpa        DOUBLE       NOT NULL,
    department  VARCHAR(255) NOT NULL,
    email       VARCHAR(255) NOT NULL,
    name        VARCHAR(255) NOT NULL,
    password    VARCHAR(255) NOT NULL,
    phone       VARCHAR(255) NOT NULL,
    roll_number VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY UKe2rndfrsx22acpq2ty1caeuyw (email),
    UNIQUE KEY UKkmd86jf46110c60b412tjt2bg (roll_number)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS companies (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    description TEXT,
    email       VARCHAR(255) NOT NULL,
    location    VARCHAR(255) NOT NULL,
    name        VARCHAR(255) NOT NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS jobs (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    deadline     DATE         NOT NULL,
    description  TEXT,
    job_title    VARCHAR(255) NOT NULL,
    location     VARCHAR(255) NOT NULL,
    minimum_cgpa DOUBLE       NOT NULL,
    salary       VARCHAR(255) NOT NULL,
    company_id   BIGINT       NOT NULL,
    PRIMARY KEY (id),
    KEY FKrtmqcrktb6s7xq8djbs2a2war (company_id),
    CONSTRAINT FKrtmqcrktb6s7xq8djbs2a2war FOREIGN KEY (company_id) REFERENCES companies (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS applications (
    id               BIGINT NOT NULL AUTO_INCREMENT,
    application_date DATE   NOT NULL,
    status           ENUM ('APPLIED','REJECTED','SELECTED','SHORTLISTED') NOT NULL,
    job_id           BIGINT NOT NULL,
    student_id       BIGINT NOT NULL,
    PRIMARY KEY (id),
    KEY FK65weib1lru9dkrbto5pv389vi (job_id),
    KEY FKbxjuiec753shgoyw6x0l8opn8 (student_id),
    CONSTRAINT FK65weib1lru9dkrbto5pv389vi FOREIGN KEY (job_id) REFERENCES jobs (id),
    CONSTRAINT FKbxjuiec753shgoyw6x0l8opn8 FOREIGN KEY (student_id) REFERENCES students (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
