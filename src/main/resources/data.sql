-- =====================================================
-- Placement Management System - Sample Data
-- Run AFTER the schema is created and tables exist
-- Passwords below are plain text only here: PasswordMigrationRunner
-- replaces them with BCrypt hashes when the application starts.
-- =====================================================

USE placement_management;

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
INSERT INTO students (roll_number, name, email, password, phone, department, cgpa)
SELECT '24BCS124', 'Karthik Aravind M', 'karthikaravindm@student.com', 'student123',
       '9876543210', 'Computer Science Engineering', 8.7
WHERE NOT EXISTS (
    SELECT 1 FROM students WHERE roll_number = '24BCS124'
);

INSERT INTO students (roll_number, name, email, password, phone, department, cgpa)
SELECT '21CSE002', 'Priya Sharma', 'priya@student.com', 'student123',
       '9876543211', 'Computer Science Engineering', 9.1
WHERE NOT EXISTS (
    SELECT 1 FROM students WHERE roll_number = '21CSE002'
);

INSERT INTO students (roll_number, name, email, password, phone, department, cgpa)
SELECT '21IT001', 'Rahul Verma', 'rahul@student.com', 'student123',
       '9876543212', 'Information Technology', 7.5
WHERE NOT EXISTS (
    SELECT 1 FROM students WHERE roll_number = '21IT001'
);

INSERT INTO students (roll_number, name, email, password, phone, department, cgpa)
SELECT '21ECE001', 'Sneha Patel', 'sneha@student.com', 'student123',
       '9876543213', 'Electronics and Communication', 6.8
WHERE NOT EXISTS (
    SELECT 1 FROM students WHERE roll_number = '21ECE001'
);

INSERT INTO students (roll_number, name, email, password, phone, department, cgpa)
SELECT '21CSE003', 'Vikram Singh', 'vikram@student.com', 'student123',
       '9876543214', 'Computer Science Engineering', 8.2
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
-- (Uses subqueries to get company IDs safely)
-- =====================================================
INSERT INTO jobs (job_title, description, location, salary, minimum_cgpa, deadline, company_id)
SELECT
    'Software Engineer',
    'We are looking for a passionate Software Engineer to design, develop and maintain high-quality software solutions. Responsibilities include writing clean and efficient code, collaborating with cross-functional teams, and participating in code reviews.',
    'Chennai, Tamil Nadu',
    '6.5 LPA',
    7.0,
    '2026-12-31',
    (SELECT id FROM companies WHERE email = 'hr@tcs.com')
WHERE NOT EXISTS (
    SELECT 1 FROM jobs WHERE job_title = 'Software Engineer'
    AND company_id = (SELECT id FROM companies WHERE email = 'hr@tcs.com')
);

INSERT INTO jobs (job_title, description, location, salary, minimum_cgpa, deadline, company_id)
SELECT
    'Systems Engineer',
    'Join our team as a Systems Engineer and work on cutting-edge technology projects. You will be responsible for developing and maintaining enterprise-level applications, working with modern tech stacks and agile methodologies.',
    'Multiple Locations',
    '5.5 LPA',
    6.0,
    '2026-11-30',
    (SELECT id FROM companies WHERE email = 'hr@tcs.com')
WHERE NOT EXISTS (
    SELECT 1 FROM jobs WHERE job_title = 'Systems Engineer'
    AND company_id = (SELECT id FROM companies WHERE email = 'hr@tcs.com')
);

INSERT INTO jobs (job_title, description, location, salary, minimum_cgpa, deadline, company_id)
SELECT
    'Associate Software Engineer',
    'Infosys is hiring Associate Software Engineers for its digital transformation projects. Candidates will work on Java, Python, and cloud technologies. Strong problem-solving skills and a passion for technology are essential.',
    'Bengaluru, Karnataka',
    '7.0 LPA',
    8.0,
    '2026-10-31',
    (SELECT id FROM companies WHERE email = 'careers@infosys.com')
WHERE NOT EXISTS (
    SELECT 1 FROM jobs WHERE job_title = 'Associate Software Engineer'
    AND company_id = (SELECT id FROM companies WHERE email = 'careers@infosys.com')
);

INSERT INTO jobs (job_title, description, location, salary, minimum_cgpa, deadline, company_id)
SELECT
    'Project Engineer',
    'Wipro is looking for Project Engineers to join our dynamic delivery teams. You will work on client projects involving application development, maintenance, and support. Good communication skills and technical aptitude required.',
    'Hyderabad, Telangana',
    '6.0 LPA',
    6.5,
    '2026-11-15',
    (SELECT id FROM companies WHERE email = 'recruitment@wipro.com')
WHERE NOT EXISTS (
    SELECT 1 FROM jobs WHERE job_title = 'Project Engineer'
    AND company_id = (SELECT id FROM companies WHERE email = 'recruitment@wipro.com')
);

INSERT INTO jobs (job_title, description, location, salary, minimum_cgpa, deadline, company_id)
SELECT
    'Software Developer',
    'Zoho Corporation is hiring passionate Software Developers to build world-class SaaS products used by millions. You will work on product development, feature design, and performance optimization. Strong coding fundamentals required.',
    'Chennai, Tamil Nadu',
    '8.0 LPA',
    8.5,
    '2026-09-30',
    (SELECT id FROM companies WHERE email = 'hr@zoho.com')
WHERE NOT EXISTS (
    SELECT 1 FROM jobs WHERE job_title = 'Software Developer'
    AND company_id = (SELECT id FROM companies WHERE email = 'hr@zoho.com')
);

INSERT INTO jobs (job_title, description, location, salary, minimum_cgpa, deadline, company_id)
SELECT
    'Programmer Analyst',
    'Cognizant is recruiting Programmer Analysts for its campus hiring program. Selected candidates will undergo an intensive training program before being deployed on client projects. Strong analytical and coding skills required.',
    'Coimbatore, Tamil Nadu',
    '5.8 LPA',
    6.0,
    '2026-12-15',
    (SELECT id FROM companies WHERE email = 'campus@cognizant.com')
WHERE NOT EXISTS (
    SELECT 1 FROM jobs WHERE job_title = 'Programmer Analyst'
    AND company_id = (SELECT id FROM companies WHERE email = 'campus@cognizant.com')
);