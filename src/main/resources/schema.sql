-- =====================================================
-- Placement Management System - Schema
-- Database: placement_management
-- =====================================================

-- The database itself is the one named in spring.datasource.url
-- (no USE statement here, so a different database name in the URL still works).

-- =====================================================
-- Table: admins
-- =====================================================
CREATE TABLE IF NOT EXISTS admins (
    id       BIGINT       NOT NULL AUTO_INCREMENT,
    name     VARCHAR(255) NOT NULL,
    email    VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_admins_email (email)
);

-- =====================================================
-- Table: students
-- =====================================================
CREATE TABLE IF NOT EXISTS students (
    id          BIGINT         NOT NULL AUTO_INCREMENT,
    roll_number VARCHAR(255)   NOT NULL,
    name        VARCHAR(255)   NOT NULL,
    email       VARCHAR(255)   NOT NULL,
    password    VARCHAR(255)   NOT NULL,
    phone       VARCHAR(255)   NOT NULL,
    department  VARCHAR(255)   NOT NULL,
    cgpa        DOUBLE         NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_students_email (email),
    UNIQUE KEY uk_students_roll_number (roll_number)
);

-- =====================================================
-- Table: companies
-- =====================================================
CREATE TABLE IF NOT EXISTS companies (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(255) NOT NULL,
    email       VARCHAR(255) NOT NULL,
    location    VARCHAR(255) NOT NULL,
    description TEXT,
    PRIMARY KEY (id)
);

-- =====================================================
-- Table: jobs
-- =====================================================
CREATE TABLE IF NOT EXISTS jobs (
    id           BIGINT         NOT NULL AUTO_INCREMENT,
    job_title    VARCHAR(255)   NOT NULL,
    description  TEXT,
    location     VARCHAR(255)   NOT NULL,
    salary       VARCHAR(255)   NOT NULL,
    minimum_cgpa DOUBLE         NOT NULL,
    deadline     DATE           NOT NULL,
    company_id   BIGINT         NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_jobs_company
        FOREIGN KEY (company_id)
        REFERENCES companies (id)
        ON DELETE CASCADE
);

-- =====================================================
-- Table: applications
-- =====================================================
CREATE TABLE IF NOT EXISTS applications (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    student_id       BIGINT       NOT NULL,
    job_id           BIGINT       NOT NULL,
    application_date DATE         NOT NULL,
    status           VARCHAR(50)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_applications_student
        FOREIGN KEY (student_id)
        REFERENCES students (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_applications_job
        FOREIGN KEY (job_id)
        REFERENCES jobs (id)
        ON DELETE CASCADE
);