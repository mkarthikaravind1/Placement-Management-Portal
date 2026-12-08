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

- Register and login
- View personal dashboard with statistics
- Browse available job listings
- View full job details
- Apply for jobs (with eligibility checks)
- Track application status
- View and edit profile

### Admin

- Login to admin panel
- Dashboard with system-wide statistics
- Add, edit, and delete companies
- Add, edit, and delete jobs
- View all registered students
- View all applications
- Update application status (Applied / Shortlisted / Selected / Rejected)

### Business Rules Enforced

- A student cannot apply for the same job twice
- A student must meet the minimum CGPA requirement to apply
- A student cannot apply after the job deadline
- Students can only see their own applications
- Students cannot change their own CGPA (only the admin can, from the Students page)
- Admin and student logins are kept separate (logging out of one does not log out the other)

---

## Technology Stack

| Layer      | Technology                        |
| ---------- | --------------------------------- |
| Backend    | Java 26, Spring Boot 4.1.0        |
| Web Layer  | Spring MVC, Thymeleaf             |
| Validation | Spring Boot Validation            |
| Database   | MySQL, Spring Data JPA, Hibernate |
| Frontend   | Bootstrap 5, HTML5, CSS3          |
| Build Tool | Maven                             |
| Testing    | Spring Boot Test                  |

---

## Requirements

- JDK 26
- Apache Maven 3.9+
- MySQL 8.0+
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

## Configure the Database Password

Open the file: src/main/resources/application.properties
Find this line:

```properties
spring.datasource.password=YOUR_PASSWORD
```

Replace `YOUR_PASSWORD` with your actual MySQL root password. For example:

```properties
spring.datasource.password=root
```

---

## Load Sample Data

To automatically load sample admin, students, companies, and jobs on startup,
add these two lines to `application.properties`:

```properties
spring.sql.init.mode=always
spring.jpa.defer-datasource-initialization=true
```

This will execute `src/main/resources/data.sql` on every startup.
The inserts use `WHERE NOT EXISTS` so data is never duplicated.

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

---

## Sample Student Logins

All sample students use the password: `student123`

| Name         | Email              | Roll Number | CGPA |
| ------------ | ------------------ | ----------- | ---- |
| Arjun Kumar  | arjun@student.com  | 21CSE001    | 8.7  |
| Priya Sharma | priya@student.com  | 21CSE002    | 9.1  |
| Rahul Verma  | rahul@student.com  | 21IT001     | 7.5  |
| Sneha Patel  | sneha@student.com  | 21ECE001    | 6.8  |
| Vikram Singh | vikram@student.com | 21CSE003    | 8.2  |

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

---

## Project Structure

```text
src/
└── main/
├── java/com/placement/portal/
│ ├── PlacementManagementSystemApplication.java
│ ├── controller/
│ │ ├── HomeController.java
│ │ ├── StudentController.java
│ │ ├── AdminController.java
│ │ ├── JobController.java
│ │ └── ApplicationController.java
│ ├── entity/
│ │ ├── Student.java
│ │ ├── Admin.java
│ │ ├── Company.java
│ │ ├── Job.java
│ │ └── Application.java
│ ├── repository/
│ │ ├── StudentRepository.java
│ │ ├── AdminRepository.java
│ │ ├── CompanyRepository.java
│ │ ├── JobRepository.java
│ │ └── ApplicationRepository.java
│ └── service/
│ ├── StudentService.java
│ ├── AdminService.java
│ ├── CompanyService.java
│ ├── JobService.java
│ └── ApplicationService.java
└── resources/
├── application.properties
├── schema.sql
├── data.sql
├── static/
│ └── css/
│ └── styles.css
└── templates/
├── index.html
├── student/
│ ├── login.html
│ ├── register.html
│ ├── dashboard.html
│ ├── profile.html
│ ├── edit-profile.html
│ ├── jobs.html
│ ├── job-details.html
│ └── applications.html
└── admin/
├── login.html
├── dashboard.html
├── students.html
├── companies.html
├── company-form.html
├── jobs.html
├── job-form.html
└── applications.html
```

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

- Confirm both lines are in `application.properties`:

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

- Authentication is session-based using `HttpSession` — no Spring Security
- Passwords are hashed with BCrypt (`spring-security-crypto`); any plain-text password
  (e.g. the sample rows from `data.sql`) is hashed automatically on startup by `PasswordMigrationRunner`
- No Lombok — all getters, setters, and constructors are written explicitly
- Business rules (CGPA check, deadline check, duplicate application check)
  are enforced in `ApplicationService.java`
- The same Thymeleaf form template is reused for both Add and Edit
  (company-form.html and job-form.html) using dynamic `formAction` and `pageTitle`
