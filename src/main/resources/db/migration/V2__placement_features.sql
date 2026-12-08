-- =====================================================
-- V2: everything Phases 1-4 added (eligibility rules, pipeline stages and history,
-- placement policy, resumes, recruiters, password reset codes, interviews,
-- notifications, audit log), plus the data fixes that used to live in schema.sql.
--
-- Written to be safe on three kinds of database:
--   * a new one (V1 just created the original tables),
--   * an original install (only the V1 tables exist),
--   * one that Hibernate's ddl-auto=update already brought up to date before Flyway.
-- Columns, keys and tables are only added when missing, so the script can also be
-- re-run after a failure (MySQL cannot roll back DDL).
-- =====================================================

-- ---- helpers (dropped again at the end) ----
DROP PROCEDURE IF EXISTS pmp_add_column;
DROP PROCEDURE IF EXISTS pmp_add_unique_key;
DROP PROCEDURE IF EXISTS pmp_cascade_fk;

DELIMITER //

-- ALTER TABLE t ADD COLUMN c <definition>, unless the column exists
CREATE PROCEDURE pmp_add_column(IN t VARCHAR(64), IN c VARCHAR(64), IN definition VARCHAR(500))
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE() AND table_name = t AND column_name = c) THEN
        SET @pmp_ddl = CONCAT('ALTER TABLE `', t, '` ADD COLUMN `', c, '` ', definition);
        PREPARE pmp_stmt FROM @pmp_ddl;
        EXECUTE pmp_stmt;
        DEALLOCATE PREPARE pmp_stmt;
    END IF;
END //

-- ALTER TABLE t ADD CONSTRAINT k UNIQUE (cols), unless an index named k exists
CREATE PROCEDURE pmp_add_unique_key(IN t VARCHAR(64), IN k VARCHAR(64), IN cols VARCHAR(200))
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics
                   WHERE table_schema = DATABASE() AND table_name = t AND index_name = k) THEN
        SET @pmp_ddl = CONCAT('ALTER TABLE `', t, '` ADD CONSTRAINT `', k, '` UNIQUE (', cols, ')');
        PREPARE pmp_stmt FROM @pmp_ddl;
        EXECUTE pmp_stmt;
        DEALLOCATE PREPARE pmp_stmt;
    END IF;
END //

-- Make foreign key fk (t.col -> ref.id) delete-cascade, recreating it if needed
CREATE PROCEDURE pmp_cascade_fk(IN t VARCHAR(64), IN fk VARCHAR(64), IN col VARCHAR(64), IN ref VARCHAR(64))
BEGIN
    DECLARE rule VARCHAR(20) DEFAULT NULL;
    SELECT delete_rule INTO rule FROM information_schema.referential_constraints
    WHERE constraint_schema = DATABASE() AND table_name = t AND constraint_name = fk;
    IF rule IS NULL OR rule <> 'CASCADE' THEN
        IF rule IS NOT NULL THEN
            SET @pmp_ddl = CONCAT('ALTER TABLE `', t, '` DROP FOREIGN KEY `', fk, '`');
            PREPARE pmp_stmt FROM @pmp_ddl;
            EXECUTE pmp_stmt;
            DEALLOCATE PREPARE pmp_stmt;
        END IF;
        SET @pmp_ddl = CONCAT('ALTER TABLE `', t, '` ADD CONSTRAINT `', fk, '` FOREIGN KEY (`', col,
                              '`) REFERENCES `', ref, '` (`id`) ON DELETE CASCADE');
        PREPARE pmp_stmt FROM @pmp_ddl;
        EXECUTE pmp_stmt;
        DEALLOCATE PREPARE pmp_stmt;
    END IF;
END //

DELIMITER ;

-- ---- students: academics, skills, resume ----
CALL pmp_add_column('students', 'batch_year', 'INT NULL');
CALL pmp_add_column('students', 'active_backlogs', 'INT NOT NULL DEFAULT 0');
CALL pmp_add_column('students', 'skills', 'VARCHAR(1000) NULL');
CALL pmp_add_column('students', 'resume_file', 'VARCHAR(255) NULL');
CALL pmp_add_column('students', 'resume_original_name', 'VARCHAR(255) NULL');
CALL pmp_add_column('students', 'resume_uploaded_at', 'DATETIME(6) NULL');

-- ---- jobs: numeric package and eligibility rules ----
CALL pmp_add_column('jobs', 'package_lpa', 'DOUBLE NOT NULL DEFAULT 0');
CALL pmp_add_column('jobs', 'max_backlogs', 'INT NULL');
CALL pmp_add_column('jobs', 'eligible_batch_year', 'INT NULL');
CALL pmp_add_column('jobs', 'required_skills', 'VARCHAR(500) NULL');
CALL pmp_add_column('jobs', 'reminder_sent_for', 'DATE NULL');
CALL pmp_cascade_fk('jobs', 'FKrtmqcrktb6s7xq8djbs2a2war', 'company_id', 'companies');

-- Fill the numeric package from the old salary text ("6.5 LPA" -> 6.5)
UPDATE jobs
SET package_lpa = REGEXP_SUBSTR(salary, '[0-9]+([.][0-9]+)?') + 0
WHERE (package_lpa IS NULL OR package_lpa = 0)
  AND salary REGEXP '[0-9]';

CREATE TABLE IF NOT EXISTS job_departments (
    job_id     BIGINT       NOT NULL,
    department VARCHAR(255) NOT NULL,
    PRIMARY KEY (job_id, department),
    CONSTRAINT FK1f4tp1ddpgla5jyvd9vyg55xo FOREIGN KEY (job_id) REFERENCES jobs (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---- applications: text status for the new stages, one application per job ----
ALTER TABLE applications MODIFY status VARCHAR(30) NOT NULL;
CALL pmp_add_unique_key('applications', 'uk_applications_student_job', '`student_id`, `job_id`');
CALL pmp_cascade_fk('applications', 'FK65weib1lru9dkrbto5pv389vi', 'job_id', 'jobs');
CALL pmp_cascade_fk('applications', 'FKbxjuiec753shgoyw6x0l8opn8', 'student_id', 'students');

CREATE TABLE IF NOT EXISTS application_status_history (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    application_id BIGINT       NOT NULL,
    from_status    VARCHAR(30)  NULL,
    to_status      VARCHAR(30)  NOT NULL,
    changed_at     DATETIME(6)  NOT NULL,
    changed_by     VARCHAR(255) NOT NULL,
    note           VARCHAR(500) NULL,
    PRIMARY KEY (id),
    KEY FKfdvnrm195jdlti0syxo6qah6h (application_id),
    CONSTRAINT FKfdvnrm195jdlti0syxo6qah6h FOREIGN KEY (application_id) REFERENCES applications (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Every application that existed before the history feature gets one entry for its current stage
INSERT INTO application_status_history (application_id, from_status, to_status, changed_at, changed_by, note)
SELECT a.id, NULL, a.status, a.application_date, 'system', 'Recorded before status history was added'
FROM applications a
WHERE NOT EXISTS (SELECT 1 FROM application_status_history h WHERE h.application_id = a.id);

-- ---- placement policy: one row (one-offer rule on, dream package 8 LPA) ----
CREATE TABLE IF NOT EXISTS placement_policy (
    id                BIGINT NOT NULL,
    one_offer_enabled BIT(1) NOT NULL,
    dream_package_lpa DOUBLE NOT NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

INSERT INTO placement_policy (id, one_offer_enabled, dream_package_lpa)
SELECT 1, TRUE, 8.0
WHERE NOT EXISTS (SELECT 1 FROM placement_policy WHERE id = 1);

-- ---- recruiter accounts ----
CREATE TABLE IF NOT EXISTS recruiters (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    name       VARCHAR(255) NOT NULL,
    email      VARCHAR(255) NOT NULL,
    password   VARCHAR(255) NOT NULL,
    active     BIT(1)       NOT NULL,
    created_at DATETIME(6)  NOT NULL,
    company_id BIGINT       NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY UKa0uhh4x3y581eh1bxgnhc4qm0 (email),
    KEY FKbfxdaa7me3dlmmd3hqd2uqpc2 (company_id),
    CONSTRAINT FKbfxdaa7me3dlmmd3hqd2uqpc2 FOREIGN KEY (company_id) REFERENCES companies (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---- forgot-password codes (stored as BCrypt hashes) ----
CREATE TABLE IF NOT EXISTS password_reset_codes (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    email        VARCHAR(255) NOT NULL,
    account_type VARCHAR(20)  NOT NULL,
    code_hash    VARCHAR(255) NOT NULL,
    attempts     INT          NOT NULL,
    created_at   DATETIME(6)  NOT NULL,
    expires_at   DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    KEY idx_reset_email (email, account_type)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---- interviews ----
CREATE TABLE IF NOT EXISTS interviews (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    application_id   BIGINT       NOT NULL,
    round            VARCHAR(30)  NOT NULL,
    starts_at        DATETIME(6)  NOT NULL,
    duration_minutes INT          NOT NULL,
    mode             VARCHAR(20)  NOT NULL,
    location         VARCHAR(300) NOT NULL,
    notes            VARCHAR(500) NULL,
    scheduled_by     VARCHAR(255) NOT NULL,
    created_at       DATETIME(6)  NOT NULL,
    cancelled        BIT(1)       NOT NULL,
    sequence         INT          NOT NULL,
    PRIMARY KEY (id),
    KEY idx_interview_starts (starts_at),
    KEY FKok2bail5ls3jjbjgl5c6nt620 (application_id),
    CONSTRAINT FKok2bail5ls3jjbjgl5c6nt620 FOREIGN KEY (application_id) REFERENCES applications (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---- notification bell ----
CREATE TABLE IF NOT EXISTS notifications (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    recipient_role VARCHAR(20)  NOT NULL,
    recipient_id   BIGINT       NOT NULL,
    message        VARCHAR(500) NOT NULL,
    link           VARCHAR(300) NULL,
    created_at     DATETIME(6)  NOT NULL,
    read_at        DATETIME(6)  NULL,
    PRIMARY KEY (id),
    KEY idx_notification_recipient (recipient_role, recipient_id, created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---- audit log ----
CREATE TABLE IF NOT EXISTS audit_log (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    at          DATETIME(6)   NOT NULL,
    actor_role  VARCHAR(20)   NOT NULL,
    actor_email VARCHAR(255)  NULL,
    action      VARCHAR(60)   NOT NULL,
    details     VARCHAR(1000) NULL,
    ip_address  VARCHAR(45)   NULL,
    PRIMARY KEY (id),
    KEY idx_audit_at (at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

DROP PROCEDURE pmp_add_column;
DROP PROCEDURE pmp_add_unique_key;
DROP PROCEDURE pmp_cascade_fk;
