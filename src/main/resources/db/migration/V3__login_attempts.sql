-- V3: failed-login tracking for the login lockout (see LoginAttemptService).
-- One row per area + email (also for emails with no account, so the lockout does not
-- reveal which accounts exist). Rows are removed after a successful login and by a
-- clean-up job once they are old.
CREATE TABLE IF NOT EXISTS login_attempts (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    account_type VARCHAR(20)  NOT NULL,
    email        VARCHAR(255) NOT NULL,
    failures     INT          NOT NULL,
    window_start DATETIME(6)  NOT NULL,
    locked_until DATETIME(6)  NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_login_attempts_account (account_type, email)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
