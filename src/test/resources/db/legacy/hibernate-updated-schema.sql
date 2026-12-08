-- The schema that Hibernate (ddl-auto=update) produced for Phases 1-4, before Flyway existed.
-- MySqlMigrationTest checks that Flyway takes such a database over without errors.
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE `admins` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `email` varchar(255) NOT NULL,
  `name` varchar(255) NOT NULL,
  `password` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK47bvqemyk6vlm0w7crc3opdd4` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `application_status_history` (
  `application_id` bigint NOT NULL,
  `changed_at` datetime(6) NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `from_status` varchar(30) DEFAULT NULL,
  `to_status` varchar(30) NOT NULL,
  `note` varchar(500) DEFAULT NULL,
  `changed_by` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKfdvnrm195jdlti0syxo6qah6h` (`application_id`),
  CONSTRAINT `FKfdvnrm195jdlti0syxo6qah6h` FOREIGN KEY (`application_id`) REFERENCES `applications` (`id`) ON DELETE CASCADE,
  CONSTRAINT `application_status_history_chk_1` CHECK ((`from_status` in (_utf8mb4'APPLIED',_utf8mb4'SHORTLISTED',_utf8mb4'APTITUDE',_utf8mb4'TECHNICAL',_utf8mb4'HR',_utf8mb4'SELECTED',_utf8mb4'REJECTED',_utf8mb4'WITHDRAWN'))),
  CONSTRAINT `application_status_history_chk_2` CHECK ((`to_status` in (_utf8mb4'APPLIED',_utf8mb4'SHORTLISTED',_utf8mb4'APTITUDE',_utf8mb4'TECHNICAL',_utf8mb4'HR',_utf8mb4'SELECTED',_utf8mb4'REJECTED',_utf8mb4'WITHDRAWN')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `applications` (
  `application_date` date NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `job_id` bigint NOT NULL,
  `student_id` bigint NOT NULL,
  `status` varchar(30) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_applications_student_job` (`student_id`,`job_id`),
  KEY `FK65weib1lru9dkrbto5pv389vi` (`job_id`),
  CONSTRAINT `FK65weib1lru9dkrbto5pv389vi` FOREIGN KEY (`job_id`) REFERENCES `jobs` (`id`) ON DELETE CASCADE,
  CONSTRAINT `FKbxjuiec753shgoyw6x0l8opn8` FOREIGN KEY (`student_id`) REFERENCES `students` (`id`) ON DELETE CASCADE,
  CONSTRAINT `applications_chk_1` CHECK ((`status` in (_utf8mb4'APPLIED',_utf8mb4'SHORTLISTED',_utf8mb4'APTITUDE',_utf8mb4'TECHNICAL',_utf8mb4'HR',_utf8mb4'SELECTED',_utf8mb4'REJECTED',_utf8mb4'WITHDRAWN')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `audit_log` (
  `at` datetime(6) NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `actor_role` varchar(20) NOT NULL,
  `ip_address` varchar(45) DEFAULT NULL,
  `action` varchar(60) NOT NULL,
  `details` varchar(1000) DEFAULT NULL,
  `actor_email` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_audit_at` (`at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `companies` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `description` text,
  `email` varchar(255) NOT NULL,
  `location` varchar(255) NOT NULL,
  `name` varchar(255) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `interviews` (
  `cancelled` bit(1) NOT NULL,
  `duration_minutes` int NOT NULL,
  `sequence` int NOT NULL,
  `application_id` bigint NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `starts_at` datetime(6) NOT NULL,
  `mode` varchar(20) NOT NULL,
  `round` varchar(30) NOT NULL,
  `location` varchar(300) NOT NULL,
  `notes` varchar(500) DEFAULT NULL,
  `scheduled_by` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_interview_starts` (`starts_at`),
  KEY `FKok2bail5ls3jjbjgl5c6nt620` (`application_id`),
  CONSTRAINT `FKok2bail5ls3jjbjgl5c6nt620` FOREIGN KEY (`application_id`) REFERENCES `applications` (`id`) ON DELETE CASCADE,
  CONSTRAINT `interviews_chk_1` CHECK ((`mode` in (_utf8mb4'ONLINE',_utf8mb4'IN_PERSON'))),
  CONSTRAINT `interviews_chk_2` CHECK ((`round` in (_utf8mb4'APPLIED',_utf8mb4'SHORTLISTED',_utf8mb4'APTITUDE',_utf8mb4'TECHNICAL',_utf8mb4'HR',_utf8mb4'SELECTED',_utf8mb4'REJECTED',_utf8mb4'WITHDRAWN')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `job_departments` (
  `job_id` bigint NOT NULL,
  `department` varchar(255) NOT NULL,
  PRIMARY KEY (`job_id`,`department`),
  CONSTRAINT `FK1f4tp1ddpgla5jyvd9vyg55xo` FOREIGN KEY (`job_id`) REFERENCES `jobs` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `jobs` (
  `deadline` date NOT NULL,
  `eligible_batch_year` int DEFAULT NULL,
  `max_backlogs` int DEFAULT NULL,
  `minimum_cgpa` double NOT NULL,
  `package_lpa` double NOT NULL,
  `reminder_sent_for` date DEFAULT NULL,
  `company_id` bigint NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `required_skills` varchar(500) DEFAULT NULL,
  `description` text,
  `job_title` varchar(255) NOT NULL,
  `location` varchar(255) NOT NULL,
  `salary` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKrtmqcrktb6s7xq8djbs2a2war` (`company_id`),
  CONSTRAINT `FKrtmqcrktb6s7xq8djbs2a2war` FOREIGN KEY (`company_id`) REFERENCES `companies` (`id`) ON DELETE CASCADE,
  CONSTRAINT `jobs_chk_1` CHECK (((`eligible_batch_year` <= 2100) and (`eligible_batch_year` >= 2000))),
  CONSTRAINT `jobs_chk_2` CHECK ((`max_backlogs` >= 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `notifications` (
  `created_at` datetime(6) NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `read_at` datetime(6) DEFAULT NULL,
  `recipient_id` bigint NOT NULL,
  `recipient_role` varchar(20) NOT NULL,
  `link` varchar(300) DEFAULT NULL,
  `message` varchar(500) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_notification_recipient` (`recipient_role`,`recipient_id`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `password_reset_codes` (
  `attempts` int NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `expires_at` datetime(6) NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `account_type` varchar(20) NOT NULL,
  `code_hash` varchar(255) NOT NULL,
  `email` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_reset_email` (`email`,`account_type`),
  CONSTRAINT `password_reset_codes_chk_1` CHECK ((`account_type` in (_utf8mb4'STUDENT',_utf8mb4'RECRUITER')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `placement_policy` (
  `dream_package_lpa` double NOT NULL,
  `one_offer_enabled` bit(1) NOT NULL,
  `id` bigint NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `recruiters` (
  `active` bit(1) NOT NULL,
  `company_id` bigint NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `email` varchar(255) NOT NULL,
  `name` varchar(255) NOT NULL,
  `password` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKa0uhh4x3y581eh1bxgnhc4qm0` (`email`),
  KEY `FKbfxdaa7me3dlmmd3hqd2uqpc2` (`company_id`),
  CONSTRAINT `FKbfxdaa7me3dlmmd3hqd2uqpc2` FOREIGN KEY (`company_id`) REFERENCES `companies` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `students` (
  `active_backlogs` int NOT NULL,
  `batch_year` int DEFAULT NULL,
  `cgpa` double NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `resume_uploaded_at` datetime(6) DEFAULT NULL,
  `skills` varchar(1000) DEFAULT NULL,
  `department` varchar(255) NOT NULL,
  `email` varchar(255) NOT NULL,
  `name` varchar(255) NOT NULL,
  `password` varchar(255) NOT NULL,
  `phone` varchar(255) NOT NULL,
  `resume_file` varchar(255) DEFAULT NULL,
  `resume_original_name` varchar(255) DEFAULT NULL,
  `roll_number` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKe2rndfrsx22acpq2ty1caeuyw` (`email`),
  UNIQUE KEY `UKkmd86jf46110c60b412tjt2bg` (`roll_number`),
  CONSTRAINT `students_chk_1` CHECK (((`active_backlogs` <= 50) and (`active_backlogs` >= 0))),
  CONSTRAINT `students_chk_2` CHECK (((`batch_year` >= 2000) and (`batch_year` <= 2100)))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

SET FOREIGN_KEY_CHECKS = 1;

INSERT INTO companies (id, description, email, location, name) VALUES (1, NULL, 'hr@new.test', 'Pune', 'New Co');
INSERT INTO jobs (deadline, minimum_cgpa, package_lpa, company_id, id, job_title, location, salary)
VALUES ('2030-01-31', 6.0, 7.0, 1, 1, 'Developer', 'Pune', '7 LPA');
