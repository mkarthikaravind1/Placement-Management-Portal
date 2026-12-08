-- =====================================================
-- Placement Management System - Sample Data (Flyway repeatable migration)
-- Only loaded when spring.flyway.locations includes classpath:db/sample-data
-- (local development and Docker do; a real deployment can leave it out).
-- Runs after the versioned migrations, and again whenever this file changes:
-- every insert is "WHERE NOT EXISTS", so nothing is ever duplicated.
-- Passwords below are plain text only here: PasswordMigrationRunner
-- replaces them with BCrypt hashes when the application starts.
-- =====================================================

-- =====================================================
-- Admin
-- =====================================================
INSERT INTO admins (name, email, password)
SELECT 'Placement Officer', 'admin@placement.com', 'admin123'
WHERE NOT EXISTS (
    SELECT 1 FROM admins WHERE email = 'admin@placement.com'
);

-- =====================================================
-- Students
-- =====================================================
INSERT INTO students (roll_number, name, email, password, phone, department, cgpa, batch_year, active_backlogs, skills)
SELECT '24BCS124', 'Karthik Aravind M', 'karthikaravindm@student.com', 'student123',
       '9876543210', 'Computer Science Engineering', 8.7, 2028, 0, 'Java, Spring Boot, MySQL, HTML, CSS, JavaScript, Git'
WHERE NOT EXISTS (
    SELECT 1 FROM students WHERE roll_number = '24BCS124'
);

INSERT INTO students (roll_number, name, email, password, phone, department, cgpa, batch_year, active_backlogs, skills)
SELECT '21CSE002', 'Priya Sharma', 'priya@student.com', 'student123',
       '9876543211', 'Computer Science Engineering', 9.1, 2027, 0, 'Java, Python, Data Structures, Algorithms, SQL, React'
WHERE NOT EXISTS (
    SELECT 1 FROM students WHERE roll_number = '21CSE002'
);

INSERT INTO students (roll_number, name, email, password, phone, department, cgpa, batch_year, active_backlogs, skills)
SELECT '21IT001', 'Rahul Verma', 'rahul@student.com', 'student123',
       '9876543212', 'Information Technology', 7.5, 2027, 1, 'Python, SQL, Linux, HTML, CSS'
WHERE NOT EXISTS (
    SELECT 1 FROM students WHERE roll_number = '21IT001'
);

INSERT INTO students (roll_number, name, email, password, phone, department, cgpa, batch_year, active_backlogs, skills)
SELECT '21ECE001', 'Sneha Patel', 'sneha@student.com', 'student123',
       '9876543213', 'Electronics and Communication', 6.8, 2027, 2, 'C, Embedded Systems, MATLAB, Python'
WHERE NOT EXISTS (
    SELECT 1 FROM students WHERE roll_number = '21ECE001'
);

INSERT INTO students (roll_number, name, email, password, phone, department, cgpa, batch_year, active_backlogs, skills)
SELECT '21CSE003', 'Vikram Singh', 'vikram@student.com', 'student123',
       '9876543214', 'Computer Science Engineering', 8.2, 2027, 0, 'Java, SQL, OOP, Git'
WHERE NOT EXISTS (
    SELECT 1 FROM students WHERE roll_number = '21CSE003'
);

-- =====================================================
-- Companies
-- =====================================================
INSERT INTO companies (name, email, location, description)
SELECT 'Tata Consultancy Services', 'hr@tcs.com', 'Chennai, Tamil Nadu',
       'TCS is one of India''s largest IT services companies, offering a wide range of technology solutions and services to clients across the globe.'
WHERE NOT EXISTS (
    SELECT 1 FROM companies WHERE email = 'hr@tcs.com'
);

INSERT INTO companies (name, email, location, description)
SELECT 'Infosys', 'careers@infosys.com', 'Bengaluru, Karnataka',
       'Infosys is a global leader in next-generation digital services and consulting, enabling clients in more than 56 countries to navigate their digital transformation.'
WHERE NOT EXISTS (
    SELECT 1 FROM companies WHERE email = 'careers@infosys.com'
);

INSERT INTO companies (name, email, location, description)
SELECT 'Wipro Technologies', 'recruitment@wipro.com', 'Hyderabad, Telangana',
       'Wipro is a leading global information technology, consulting and business process services company with a strong commitment to sustainability and social good.'
WHERE NOT EXISTS (
    SELECT 1 FROM companies WHERE email = 'recruitment@wipro.com'
);

INSERT INTO companies (name, email, location, description)
SELECT 'Zoho Corporation', 'hr@zoho.com', 'Chennai, Tamil Nadu',
       'Zoho is a privately held technology company that offers a comprehensive suite of business, collaboration, and productivity applications used by millions worldwide.'
WHERE NOT EXISTS (
    SELECT 1 FROM companies WHERE email = 'hr@zoho.com'
);

INSERT INTO companies (name, email, location, description)
SELECT 'Cognizant Technology Solutions', 'campus@cognizant.com', 'Coimbatore, Tamil Nadu',
       'Cognizant is one of the world''s leading professional services companies, transforming clients'' business, operating and technology models for the digital era.'
WHERE NOT EXISTS (
    SELECT 1 FROM companies WHERE email = 'campus@cognizant.com'
);

-- =====================================================
-- Jobs
-- (Uses subqueries to get company IDs safely. Deadlines are relative to the day the
--  database is first filled, so a fresh install always has open jobs - plus one
--  closed job, to show the deadline rule.)
-- =====================================================
INSERT INTO jobs (job_title, description, location, salary, package_lpa, minimum_cgpa, deadline, max_backlogs, eligible_batch_year, required_skills, company_id)
SELECT
    'Software Engineer',
    'We are looking for a passionate Software Engineer to design, develop and maintain high-quality software solutions. Responsibilities include writing clean and efficient code, collaborating with cross-functional teams, and participating in code reviews.',
    'Chennai, Tamil Nadu',
    '6.5 LPA',
    6.5,
    7.0,
    DATE_ADD(CURDATE(), INTERVAL 45 DAY),
    NULL,
    NULL,
    'Java, SQL, Data Structures, OOP, Git',
    (SELECT id FROM companies WHERE email = 'hr@tcs.com')
WHERE NOT EXISTS (
    SELECT 1 FROM jobs WHERE job_title = 'Software Engineer'
    AND company_id = (SELECT id FROM companies WHERE email = 'hr@tcs.com')
);

INSERT INTO jobs (job_title, description, location, salary, package_lpa, minimum_cgpa, deadline, max_backlogs, eligible_batch_year, required_skills, company_id)
SELECT
    'Systems Engineer',
    'Join our team as a Systems Engineer and work on cutting-edge technology projects. You will be responsible for developing and maintaining enterprise-level applications, working with modern tech stacks and agile methodologies.',
    'Multiple Locations',
    '5.5 LPA',
    5.5,
    6.0,
    DATE_ADD(CURDATE(), INTERVAL 30 DAY),
    2,
    NULL,
    'Java, Python, SQL, DBMS',
    (SELECT id FROM companies WHERE email = 'hr@tcs.com')
WHERE NOT EXISTS (
    SELECT 1 FROM jobs WHERE job_title = 'Systems Engineer'
    AND company_id = (SELECT id FROM companies WHERE email = 'hr@tcs.com')
);

INSERT INTO jobs (job_title, description, location, salary, package_lpa, minimum_cgpa, deadline, max_backlogs, eligible_batch_year, required_skills, company_id)
SELECT
    'Associate Software Engineer',
    'Infosys is hiring Associate Software Engineers for its digital transformation projects. Candidates will work on Java, Python, and cloud technologies. Strong problem-solving skills and a passion for technology are essential.',
    'Bengaluru, Karnataka',
    '7.0 LPA',
    7.0,
    8.0,
    DATE_ADD(CURDATE(), INTERVAL 20 DAY),
    0,
    2027,
    'Java, Spring Boot, MySQL, REST API, Git',
    (SELECT id FROM companies WHERE email = 'careers@infosys.com')
WHERE NOT EXISTS (
    SELECT 1 FROM jobs WHERE job_title = 'Associate Software Engineer'
    AND company_id = (SELECT id FROM companies WHERE email = 'careers@infosys.com')
);

INSERT INTO jobs (job_title, description, location, salary, package_lpa, minimum_cgpa, deadline, max_backlogs, eligible_batch_year, required_skills, company_id)
SELECT
    'Project Engineer',
    'Wipro is looking for Project Engineers to join our dynamic delivery teams. You will work on client projects involving application development, maintenance, and support. Good communication skills and technical aptitude required.',
    'Hyderabad, Telangana',
    '6.0 LPA',
    6.0,
    6.5,
    DATE_ADD(CURDATE(), INTERVAL 25 DAY),
    1,
    NULL,
    'Python, SQL, Linux, Computer Networks',
    (SELECT id FROM companies WHERE email = 'recruitment@wipro.com')
WHERE NOT EXISTS (
    SELECT 1 FROM jobs WHERE job_title = 'Project Engineer'
    AND company_id = (SELECT id FROM companies WHERE email = 'recruitment@wipro.com')
);

INSERT INTO jobs (job_title, description, location, salary, package_lpa, minimum_cgpa, deadline, max_backlogs, eligible_batch_year, required_skills, company_id)
SELECT
    'Software Developer',
    'Zoho Corporation is hiring passionate Software Developers to build world-class SaaS products used by millions. You will work on product development, feature design, and performance optimization. Strong coding fundamentals required.',
    'Chennai, Tamil Nadu',
    '8.0 LPA',
    8.0,
    8.5,
    DATE_ADD(CURDATE(), INTERVAL 40 DAY),
    0,
    NULL,
    'Java, Data Structures, Algorithms, JavaScript, MySQL',
    (SELECT id FROM companies WHERE email = 'hr@zoho.com')
WHERE NOT EXISTS (
    SELECT 1 FROM jobs WHERE job_title = 'Software Developer'
    AND company_id = (SELECT id FROM companies WHERE email = 'hr@zoho.com')
);

INSERT INTO jobs (job_title, description, location, salary, package_lpa, minimum_cgpa, deadline, max_backlogs, eligible_batch_year, required_skills, company_id)
SELECT
    'Programmer Analyst',
    'Cognizant is recruiting Programmer Analysts for its campus hiring program. Selected candidates will undergo an intensive training program before being deployed on client projects. Strong analytical and coding skills required.',
    'Coimbatore, Tamil Nadu',
    '5.8 LPA',
    5.8,
    6.0,
    DATE_ADD(CURDATE(), INTERVAL -5 DAY),
    NULL,
    NULL,
    'Java, SQL, HTML, CSS, JavaScript',
    (SELECT id FROM companies WHERE email = 'campus@cognizant.com')
WHERE NOT EXISTS (
    SELECT 1 FROM jobs WHERE job_title = 'Programmer Analyst'
    AND company_id = (SELECT id FROM companies WHERE email = 'campus@cognizant.com')
);

-- =====================================================
-- Department restrictions (eligibility criteria)
-- Zoho and Infosys hire only from computing departments; other jobs are open to all.
-- =====================================================
INSERT INTO job_departments (job_id, department)
SELECT j.id, d.department
FROM jobs j
JOIN companies c ON c.id = j.company_id
JOIN (SELECT 'Computer Science Engineering' AS department
      UNION ALL SELECT 'Information Technology'
      UNION ALL SELECT 'Artificial Intelligence and Data Science') d
WHERE ((j.job_title = 'Software Developer' AND c.email = 'hr@zoho.com')
    OR (j.job_title = 'Associate Software Engineer' AND c.email = 'careers@infosys.com'))
  AND NOT EXISTS (SELECT 1 FROM job_departments x WHERE x.job_id = j.id);

-- =====================================================
-- Recruiter (password recruiter123, hashed with BCrypt on startup)
-- =====================================================
INSERT INTO recruiters (name, email, password, company_id, active, created_at)
SELECT 'Zoho HR Team', 'recruiter@zoho.com', 'recruiter123',
       (SELECT id FROM companies WHERE email = 'hr@zoho.com'), TRUE, NOW()
WHERE NOT EXISTS (
    SELECT 1 FROM recruiters WHERE email = 'recruiter@zoho.com'
);
