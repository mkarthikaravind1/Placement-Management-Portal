# Placement Management System

A web-based college placement management system built with Spring Boot, Thymeleaf, and MySQL.

---

## Project Overview

The Placement Management System allows students to browse available job listings posted
by recruiting companies, apply for positions, and track their application status.
Placement officers (admins) can manage companies, post jobs, and update application statuses
from a central admin dashboard.

---

## Features

### Student

- Register and login (with "Remember me"); reset a forgotten password with a 6-digit emailed code
- View personal dashboard with statistics and a "Placed" banner once selected
- Browse available job listings, each marked Eligible / Not eligible, with search, an
  **"Eligible for me"** switch, a minimum-package filter, sorting (closing soonest, highest
  package, best skill match, newest) and pages
- View full job details with a criteria checklist explaining exactly why you can or cannot apply
- Apply for jobs (checked by the placement policy engine)
- Track every application with a stage progress bar and a timeline of status changes
- Upload a resume (PDF): skills are read from it automatically, and every job shows a
  **skill-match score** with the skills you have and the ones you are missing
- Email alerts: new jobs you can apply for, every round you clear, and a reminder two days
  before a deadline for jobs you have not applied to yet
- See scheduled interviews (date, round, meeting link or venue) on the dashboard and each
  application, and add them to Google / Outlook / Apple Calendar with an **.ics invite**
- **Withdraw** an application (with an optional reason); its upcoming interviews are cancelled
- A **notification bell** with the latest updates (status changes, interviews, new jobs, reminders)
- View and edit profile and skills

### Admin

- Login to admin panel
- Dashboard with system-wide statistics
- Add, edit, and delete companies
- Add, edit, and delete jobs
- View all registered students
- Edit a student's academics (CGPA, active backlogs, batch year)
- View all applications and move them to the next stage with an optional note
- **Pipeline board** - a Kanban board per job: drag candidates through
  Applied → Shortlisted → Aptitude → Technical → HR → Selected / Rejected
- **Analytics** - placement rate, offers, highest / median / average package,
  placement rate by department, offers by company and the hiring funnel (Chart.js)
- **Placement policy** - switch the one-offer rule on/off and set the dream package
- Give each job a list of required skills; see each candidate's skill match and resume on the pipeline board
- Create **recruiter accounts** for a company (a temporary password is emailed), switch them off or delete them
- Send the "applications close soon" reminders on demand (they also go out every morning at 9)
- **Schedule interviews** for a round (online link or venue, duration, notes); the student gets an
  email with a calendar invite; overlapping interviews for the same student are refused;
  cancelling sends a calendar cancellation
- **Import students from CSV** (sample file provided; departments like "CSE" are understood). The whole
  file is checked first and nothing is imported if any row has a problem; each new student is
  emailed a temporary password
- Search, filter (stage, job, department, placed) and sort the student and application lists, with pages
- **Bulk status change**: tick several applications and move them all to a stage at once
- **Export** applications to Excel or PDF and students to Excel (the download uses the filters on screen)
- **Audit log** of sign-ins (and failed attempts), status changes, interviews, imports, exports,
  company/job/recruiter/policy changes and password resets, with filters
- A notification bell for new applications and withdrawals

### Recruiter

- Login at `/recruiter/login` with an account created by the placement admin; forgot-password by email
- Dashboard of their company's jobs with applicant counts
- Applicants ranked by skill match, with CGPA, backlogs and resume
- Move candidates to the next round with a note; the student is emailed automatically
- Schedule and cancel interviews for their own applicants (with calendar invites)
- A notification bell for new applications and withdrawals at their company
- A recruiter can only ever see their own company's jobs and applicants

### Business Rules Enforced

- A student cannot apply for the same job twice
- Each job can require a minimum CGPA, specific departments, a batch year and a
  maximum number of active backlogs; every failed rule is shown to the student
- A student cannot apply after the job deadline
- **One-offer policy:** a placed student may only apply to "dream" jobs that pay at least
  the dream package *and* more than their current best offer (configurable by the admin)
- Application stages only move forward; Selected and Rejected are final, and every change
  is recorded with who made it and when
- Students can only see their own applications
- Students cannot change their own CGPA, backlogs or batch (only the admin can)
- Admin and student logins are kept separate (logging out of one does not log out the other)

---

## Technology Stack

| Layer      | Technology                        |
| ---------- | --------------------------------- |
| Backend    | Java 26, Spring Boot 4.1.0        |
| Web Layer  | Spring MVC, Thymeleaf             |
| Security   | Spring Security (BCrypt, CSRF, remember-me) |
| Validation | Spring Boot Validation            |
| Database   | MySQL, Spring Data JPA, Hibernate |
| Frontend   | Bootstrap 5, Chart.js 4, HTML5, CSS3 |
| Email      | Spring Mail + Thymeleaf email templates, Mailpit for testing |
| Resumes    | Apache PDFBox (reads text from PDFs) |
| Build Tool | Maven                             |
| Testing    | JUnit 5, Mockito                  |

---

## Requirements

- JDK 26
- Apache Maven 3.9+
- MySQL 8.0+
- Docker Desktop (only for the Mailpit test inbox)
- A code editor (VS Code recommended)

---

## Java 26 Setup

1. Download JDK 26 from:
   https://jdk.java.net/26/

2. Install and set JAVA_HOME:

   **Windows (PowerShell):**

```powershell
   $env:JAVA_HOME = "C:\Program Files\Java\jdk-26"
   $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
```

3. Verify:

```powershell
   java -version
```

Expected output: `openjdk 26 ...`

---

## Maven Setup

1. Download Maven from:
   https://maven.apache.org/download.cgi

2. Extract and set M2_HOME:

   **Windows (PowerShell):**

```powershell
   $env:M2_HOME = "C:\apache-maven-3.9.x"
   $env:PATH = "$env:M2_HOME\bin;$env:PATH"
```

3. Verify:

```powershell
   mvn -version
```

---

## MySQL Database Setup

1. Open MySQL command line or MySQL Workbench.

2. Create the database:

```sql
   CREATE DATABASE placement_management;
```

3. Verify:

```sql
   SHOW DATABASES;
```

The tables will be created automatically by Hibernate when the application starts
for the first time.

---

## Configure the Database

`application.properties` holds your MySQL password, so it is **not** in git.
Create it from the example file:

```powershell
Copy-Item src/main/resources/application.properties.example src/main/resources/application.properties
```

Then open `src/main/resources/application.properties` and replace `YOUR_PASSWORD`
with your actual MySQL root password:

```properties
spring.datasource.password=YOUR_PASSWORD
```

---

## Email (Mailpit test inbox)

The portal sends real emails. While developing, they all go to **Mailpit**, a test mail
server that catches every message and shows it in a web inbox, so no real person is emailed.

```powershell
docker compose up -d mailpit
```

Then open http://localhost:8025 to see the emails. The mail settings are already in
`application.properties.example` (`spring.mail.host=localhost`, `spring.mail.port=1025`).
If Mailpit is not running, the portal keeps working and simply logs that the email could
not be sent. Set `portal.mail.enabled=false` to switch emails off completely.

Stop Mailpit with `docker compose down`.

---

## Sample Data

The example configuration already contains:

```properties
spring.sql.init.mode=always
spring.jpa.defer-datasource-initialization=true
```

so `schema.sql` and `data.sql` run on every startup. `schema.sql` holds small
migrations Hibernate cannot do by itself (for example widening the status column for the
new interview stages and filling in the numeric package from the old salary text), and
`data.sql` loads the sample admin, students, companies and jobs. The inserts use `WHERE NOT EXISTS`, so data is never
duplicated. Sample passwords are written in plain text in `data.sql` and are
replaced with BCrypt hashes automatically when the application starts.

---

## How to Build

Open a terminal in the project root folder and run:

```powershell
mvn clean package
```

This compiles the project, runs tests, and packages it into a JAR file inside the
`target/` folder.

---

## How to Run

### Option 1 — Maven (recommended during development)

```powershell
mvn spring-boot:run
```

### Option 2 — Run the JAR directly

```powershell
java -jar target/portal-1.0.0.jar
```

## Once started, open your browser and go to: http://localhost:8080

## Default Admin Login

| Field    | Value                             |
| -------- | --------------------------------- |
| Email    | admin@placement.com               |
| Password | admin123                          |
| URL      | http://localhost:8080/admin/login |

## Sample Recruiter Login

| Field    | Value                                 |
| -------- | ------------------------------------- |
| Email    | recruiter@zoho.com                    |
| Password | recruiter123                          |
| URL      | http://localhost:8080/recruiter/login |

---

## Sample Student Logins

All sample students use the password: `student123`

| Name              | Email                       | Roll Number | CGPA |
| ----------------- | --------------------------- | ----------- | ---- |
| Karthik Aravind M | karthikaravindm@student.com | 24BCS124    | 8.7  |
| Priya Sharma      | priya@student.com           | 21CSE002    | 9.1  |
| Rahul Verma       | rahul@student.com           | 21IT001     | 7.5  |
| Sneha Patel       | sneha@student.com           | 21ECE001    | 6.8  |
| Vikram Singh      | vikram@student.com          | 21CSE003    | 8.2  |

---

## Main URLs

| Page                 | URL                                        |
| -------------------- | ------------------------------------------ |
| Home                 | http://localhost:8080/                     |
| Student Login        | http://localhost:8080/student/login        |
| Student Register     | http://localhost:8080/student/register     |
| Student Dashboard    | http://localhost:8080/student/dashboard    |
| Browse Jobs          | http://localhost:8080/student/jobs         |
| My Applications      | http://localhost:8080/student/applications |
| Student Profile      | http://localhost:8080/student/profile      |
| Admin Login          | http://localhost:8080/admin/login          |
| Admin Dashboard      | http://localhost:8080/admin/dashboard      |
| Admin - Students     | http://localhost:8080/admin/students       |
| Admin - Companies    | http://localhost:8080/admin/companies      |
| Admin - Jobs         | http://localhost:8080/admin/jobs           |
| Admin - Applications | http://localhost:8080/admin/applications   |
| Admin - Pipeline     | http://localhost:8080/admin/pipeline       |
| Admin - Analytics    | http://localhost:8080/admin/analytics      |
| Admin - Policy       | http://localhost:8080/admin/policy         |
| Admin - Interviews   | http://localhost:8080/admin/interviews     |
| Admin - Import CSV   | http://localhost:8080/admin/students/import |
| Admin - Audit Log    | http://localhost:8080/admin/audit          |
| Recruiter Login      | http://localhost:8080/recruiter/login      |
| Recruiter Dashboard  | http://localhost:8080/recruiter/dashboard  |
| Forgot Password      | http://localhost:8080/student/forgot-password |
| Mailpit inbox        | http://localhost:8025                      |

---

## Project Structure

```text
src/
├── main/
│   ├── java/com/placement/portal/
│   │   ├── PlacementManagementSystemApplication.java
│   │   ├── config/
│   │   │   ├── PasswordConfig.java            (BCrypt password encoder)
│   │   │   ├── PasswordMigrationRunner.java   (hashes plain-text passwords on startup)
│   │   │   └── AsyncSchedulingConfig.java     (background emails, daily reminder job)
│   │   ├── security/
│   │   │   ├── SecurityConfig.java            (separate admin and student login chains)
│   │   │   ├── PortalUser.java                (the logged-in user)
│   │   │   └── PortalUserDetailsServices.java (loads students and admins by email)
│   │   ├── controller/
│   │   │   ├── HomeController.java
│   │   │   ├── StudentController.java
│   │   │   ├── AdminController.java
│   │   │   ├── JobController.java
│   │   │   ├── ApplicationController.java
│   │   │   ├── AdminInsightsController.java   (pipeline board, analytics, policy)
│   │   │   ├── GlobalModelAttributes.java     (department list for every page)
│   │   │   ├── RecruiterController.java       (recruiter portal)
│   │   │   ├── AdminRecruiterController.java  (admin manages recruiter accounts)
│   │   │   ├── PasswordResetController.java   (forgot password with an emailed code)
│   │   │   ├── ResumeResponses.java
│   │   │   ├── GlobalExceptionHandler.java    (friendly errors instead of Whitelabel pages)
│   │   │   └── ValidationMessages.java
│   │   ├── entity/
│   │   │   ├── Student.java
│   │   │   ├── Admin.java
│   │   │   ├── Company.java
│   │   │   ├── Job.java
│   │   │   ├── Departments.java
│   │   │   ├── Application.java               (with the Status pipeline)
│   │   │   ├── ApplicationStatusHistory.java  (who moved an application, and when)
│   │   │   ├── PlacementPolicy.java
│   │   │   ├── Recruiter.java
│   │   │   ├── PasswordResetCode.java
│   │   │   └── SkillCsv.java
│   │   ├── repository/
│   │   │   ├── StudentRepository.java
│   │   │   ├── AdminRepository.java
│   │   │   ├── CompanyRepository.java
│   │   │   ├── JobRepository.java
│   │   │   ├── ApplicationRepository.java
│   │   │   ├── ApplicationStatusHistoryRepository.java
│   │   │   ├── PlacementPolicyRepository.java
│   │   │   ├── RecruiterRepository.java
│   │   │   └── PasswordResetCodeRepository.java
│   │   └── service/
│   │       ├── StudentService.java
│   │       ├── AdminService.java
│   │       ├── CompanyService.java
│   │       ├── JobService.java
│   │       ├── ApplicationService.java
│   │       ├── EligibilityService.java        (placement policy engine)
│   │       ├── PolicyService.java
│   │       ├── AnalyticsService.java
│   │       ├── SkillService.java              (skill catalogue, resume skill extraction, match score)
│   │       ├── ResumeService.java             (stores resume PDFs, reads their text)
│   │       ├── MailService.java               (sends email in the background)
│   │       ├── NotificationService.java       (what each email says and who gets it)
│   │       ├── ReminderService.java           (daily deadline reminders)
│   │       ├── PasswordResetService.java
│   │       └── RecruiterService.java
│   └── resources/
│       ├── application.properties.example     (copy to application.properties)
│       ├── schema.sql
│       ├── data.sql
│       ├── static/css/styles.css
│       └── templates/
│           ├── index.html
│           ├── error.html                     (404 / 500 page)
│           ├── fragments/
│           │   ├── student.html               (shared student navbar + footer)
│           │   ├── admin.html                 (shared admin sidebar + mobile navbar)
│           │   ├── common.html                (status badge, progress bar, skill match)
│           │   └── recruiter.html             (recruiter navbar + footer)
│           ├── auth/                          (forgot / reset password)
│           ├── email/message.html             (layout of every email)
│           ├── recruiter/                     (login, dashboard, applicants)
│           ├── student/
│           │   ├── login.html
│           │   ├── register.html
│           │   ├── dashboard.html
│           │   ├── profile.html
│           │   ├── edit-profile.html
│           │   ├── jobs.html
│           │   ├── job-details.html
│           │   └── applications.html
│           └── admin/
│               ├── login.html
│               ├── dashboard.html
│               ├── students.html
│               ├── companies.html
│               ├── company-form.html
│               ├── jobs.html
│               ├── job-form.html
│               ├── applications.html
│               ├── pipeline.html
│               ├── analytics.html
│               ├── policy.html
│               └── recruiters.html
└── test/java/com/placement/portal/
    ├── entity/
    │   ├── ApplicationStatusTest.java
    │   └── JobTest.java
    └── service/
        ├── ApplicationServiceTest.java
        ├── EligibilityServiceTest.java
        ├── PasswordResetServiceTest.java
        ├── SkillServiceTest.java
        └── StudentServiceTest.java
```

---

## Running the Tests

```powershell
mvn test
```

The unit tests use Mockito, so they need no database. They cover the business rules:
duplicate applications, every eligibility rule (CGPA, deadline day, department, batch,
backlogs, the one-offer policy), forward-only stage changes and their history,
skill extraction and match scores, the forgot-password code rules,
BCrypt password hashing, that a student cannot change their own CGPA, withdrawing,
the calendar (.ics) file format, the CSV reader and student import checks, and paging.

---

## Basic Troubleshooting

### Application fails to start — database connection error

- Make sure MySQL is running
- Verify the database `placement_management` exists
- Check the password in `application.properties`

### Tables not created

- Confirm `spring.jpa.hibernate.ddl-auto=update` is set
- Check the console for Hibernate errors

### Sample data not loading

- Confirm both lines are in `application.properties` (they are in the example file):

```properties
  spring.sql.init.mode=always
  spring.jpa.defer-datasource-initialization=true
```

### Port 8080 already in use

- Change the port in `application.properties`:

```properties
  server.port=8081
```

### `java: error: release version 26 not supported`

- Your Maven or IDE is using an older JDK
- Set JAVA_HOME to JDK 26 and restart the terminal

### Thymeleaf template not found

- Make sure all HTML files are inside `src/main/resources/templates/`
- Student pages go in the `student/` subfolder
- Admin pages go in the `admin/` subfolder

---

## Notes for Viva

- Authentication uses Spring Security with two filter chains: `/admin/**` and the student
  side each have their own login page, role and session key, so an admin and a student can
  be logged in at the same time in one browser
- Every form carries a CSRF token (added automatically by Thymeleaf); logout is a POST
- Passwords are hashed with BCrypt; any plain-text password
  (e.g. the sample rows from `data.sql`) is hashed automatically on startup by `PasswordMigrationRunner`
- No Lombok — all getters, setters, and constructors are written explicitly
- Eligibility rules live in `EligibilityService.java` and return every reason a student is
  not eligible, so the same check drives the job list, the job page and the apply button
- Allowed stage changes are defined once on the `Application.Status` enum (`canMoveTo`)
- Skill matching is built in (no external AI): `SkillService` knows ~70 skills and the spellings
  people use for them ("reactjs" = React), matches whole words only ("java" is not found inside
  "javascript"), and scores a student as matched required skills / all required skills
- Resumes are stored outside the web folder (`uploads/`, not in git) and served only through
  controllers that check who is asking; the upload is checked to really be a PDF
- Emails are rendered with Thymeleaf and sent with `@Async`, so a slow mail server never slows
  a page; the daily reminder uses `@Scheduled` and remembers which deadline it reminded for
- The password-reset code is stored only as a BCrypt hash, expires in 10 minutes, allows 5 wrong
  tries, and the page never reveals whether an email has an account
- The navbar, sidebar and footer are shared Thymeleaf fragments (`templates/fragments/`)
- The same Thymeleaf form template is reused for both Add and Edit
  (company-form.html and job-form.html) using dynamic `formAction` and `pageTitle`
