-- =====================================================
-- Placement Management System - schema migrations
-- =====================================================
-- Hibernate (spring.jpa.hibernate.ddl-auto=update) creates every table and adds new
-- columns from the entity classes. This file runs right after Hibernate on every
-- startup and does only what Hibernate cannot: change an existing column's type and
-- fill new columns for rows that already existed. Every statement is safe to re-run.

-- 1. Application status was created as a MySQL ENUM by older versions, which rejects
--    the new pipeline stages (APTITUDE, TECHNICAL, HR, WITHDRAWN). Store it as text.
ALTER TABLE applications MODIFY status VARCHAR(30) NOT NULL;

-- 2. Jobs got a numeric package column; fill it from the old salary text ("6.5 LPA" -> 6.5).
--    "+ 0" turns the text into a number (CAST ... AS DECIMAL drops the decimals here).
UPDATE jobs
SET package_lpa = REGEXP_SUBSTR(salary, '[0-9]+([.][0-9]+)?') + 0
WHERE (package_lpa IS NULL OR package_lpa = 0)
  AND salary REGEXP '[0-9]';

-- 3. Give every application that existed before the status history feature
--    one history entry for its current stage, so timelines and the funnel include it.
INSERT INTO application_status_history (application_id, from_status, to_status, changed_at, changed_by, note)
SELECT a.id, NULL, a.status, a.application_date, 'system', 'Recorded before status history was added'
FROM applications a
WHERE NOT EXISTS (SELECT 1 FROM application_status_history h WHERE h.application_id = a.id);

-- 4. The single placement-policy row (one-offer rule on, dream package 8 LPA).
INSERT INTO placement_policy (id, one_offer_enabled, dream_package_lpa)
SELECT 1, TRUE, 8.0
WHERE NOT EXISTS (SELECT 1 FROM placement_policy WHERE id = 1);
