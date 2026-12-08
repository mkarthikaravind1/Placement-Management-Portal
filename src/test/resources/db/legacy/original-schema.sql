-- The portal's original schema (before Phase 1, before Flyway), exactly as mysqldump shows it
-- on an old install, plus a few rows. MySqlMigrationTest upgrades it with the Flyway migrations.
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE `admins` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `email` varchar(255) NOT NULL,
  `name` varchar(255) NOT NULL,
  `password` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK47bvqemyk6vlm0w7crc3opdd4` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `applications` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `application_date` date NOT NULL,
  `status` enum('APPLIED','REJECTED','SELECTED','SHORTLISTED') NOT NULL,
  `job_id` bigint NOT NULL,
  `student_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK65weib1lru9dkrbto5pv389vi` (`job_id`),
  KEY `FKbxjuiec753shgoyw6x0l8opn8` (`student_id`),
  CONSTRAINT `FK65weib1lru9dkrbto5pv389vi` FOREIGN KEY (`job_id`) REFERENCES `jobs` (`id`),
  CONSTRAINT `FKbxjuiec753shgoyw6x0l8opn8` FOREIGN KEY (`student_id`) REFERENCES `students` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `companies` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `description` text,
  `email` varchar(255) NOT NULL,
  `location` varchar(255) NOT NULL,
  `name` varchar(255) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `jobs` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `deadline` date NOT NULL,
  `description` text,
  `job_title` varchar(255) NOT NULL,
  `location` varchar(255) NOT NULL,
  `minimum_cgpa` double NOT NULL,
  `salary` varchar(255) NOT NULL,
  `company_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKrtmqcrktb6s7xq8djbs2a2war` (`company_id`),
  CONSTRAINT `FKrtmqcrktb6s7xq8djbs2a2war` FOREIGN KEY (`company_id`) REFERENCES `companies` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `students` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cgpa` double NOT NULL,
  `department` varchar(255) NOT NULL,
  `email` varchar(255) NOT NULL,
  `name` varchar(255) NOT NULL,
  `password` varchar(255) NOT NULL,
  `phone` varchar(255) NOT NULL,
  `roll_number` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKe2rndfrsx22acpq2ty1caeuyw` (`email`),
  UNIQUE KEY `UKkmd86jf46110c60b412tjt2bg` (`roll_number`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

SET FOREIGN_KEY_CHECKS = 1;

INSERT INTO admins (id, email, name, password) VALUES (1, 'old-admin@test.local', 'Old Admin', 'admin123');
INSERT INTO companies (id, description, email, location, name) VALUES (1, 'Old company', 'hr@old.test', 'Chennai', 'Old Co');
INSERT INTO jobs (id, deadline, description, job_title, location, minimum_cgpa, salary, company_id)
VALUES (1, '2030-01-31', 'Old job', 'Old Developer', 'Chennai', 6.5, '6.5 LPA', 1),
       (2, '2030-02-28', NULL, 'No Number Job', 'Pune', 6.0, 'Negotiable', 1);
INSERT INTO students (id, cgpa, department, email, name, password, phone, roll_number)
VALUES (1, 8.1, 'Computer Science Engineering', 'old-student@test.local', 'Old Student', 'student123', '9876543210', 'OLD001');
INSERT INTO applications (id, application_date, status, job_id, student_id) VALUES (1, '2026-01-15', 'SHORTLISTED', 1, 1);
