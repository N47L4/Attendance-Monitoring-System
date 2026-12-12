# How to Run the Attendance Monitoring System

Follow these steps in order. You need **Java 21**, access to the configured MySQL database, and **VS Code with Live Server**.

## Before you start: check the database

The backend uses the MySQL database named `attendance_monitoring` configured in `backend\src\main\resources\application.properties`. The current configuration points to the project's hosted Aiven MySQL database. The backend checks that its tables exist, but it does not create them for you.

Make sure the hosted database is running and that its address allows connections from your computer. Use the database username and password provided for this project. You can connect to the same database in MySQL Workbench to inspect it.

Run these scripts in Workbench only if the matching table or column is missing, and only once:

- `backend\sql\add-admin-profile-picture.sql`
- `backend\sql\add-subject-attendance.sql`
- `backend\sql\add-subject-archive.sql`

**Important:** The checked-in `backend\sql\add-master-admin-management.sql` is not a setup script right now; it contains only `SELECT * FROM attendance`. If the management schema is already installed in your database, do not run that file again. A new database cannot be set up from this project’s SQL files alone because its complete original schema is not included.

## Start the system

### 1. Check the database

Open MySQL Workbench and connect to the project's configured database. The current setup uses hosted Aiven MySQL, so starting a local MySQL Server will not start the configured database.

### 2. Start the backend

Open a **PowerShell terminal** in VS Code. Replace the example values with the same username and password you use to connect in MySQL Workbench, then run these commands:

```powershell
cd "C:\Users\junio\OneDrive\Documents\Beta Testing\attending-monitoring-system\backend"
$env:DB_USERNAME = "YOUR_MYSQL_USERNAME"
$env:DB_PASSWORD = "YOUR_MYSQL_PASSWORD"
$env:SESSION_COOKIE_SAME_SITE = "lax"
$env:SESSION_COOKIE_SECURE = "false"
.\mvnw.cmd spring-boot:run
```

Do not type `YOUR_MYSQL_USERNAME` or `YOUR_MYSQL_PASSWORD` literally. `attendance_monitoring` is the database name, not your MySQL username. These settings apply only to this terminal.

Keep this terminal open. The backend is ready when the log says Tomcat started on port `8080`.

**Important:** Set the username and password in the same terminal before starting Spring Boot. If you open a new terminal later, set them again. Do not save your real password in this guide or in project files.
The cookie settings above are for local HTTP development. The hosted HTTPS server uses secure cross-site cookies by default.

### 3. Start the website

1. In VS Code, open the project folder.
2. Find `index.html` in the file list.
3. Right-click it and choose **Open with Live Server** (or click **Go Live**).
4. Open the page Live Server launches. The usual address is `http://127.0.0.1:5500/`.
5. Sign in as an admin. For students, use the **Login as Student** link.

Keep the database available, and keep the backend and Live Server running while you use the website. Do not open `index.html` directly from File Explorer.

### 4. Check the connection

Open this address in your browser:

```text
http://127.0.0.1:8080/api/health/database
```

If it is working, you will see:

```json
{"status":"connected"}
```

### Stop the system

- Stop the backend by clicking its terminal and pressing **Ctrl+C**.
- Stop Live Server by clicking **Port: 5500** in VS Code’s bottom bar.

## If something goes wrong

- **The log says `Access denied for user '${DB_USERNAME}'`:** The MySQL username variable was not set. Repeat Step 2 in the same PowerShell terminal, using your real MySQL credentials.
- **The log says `Access denied for user '...'`:** Check that the username and password are correct.
- **The log says a table or column is missing:** The database setup is incomplete. Check the database section above; Spring Boot does not create missing tables.
- **The website cannot connect:** Make sure MySQL, Spring Boot, and Live Server are all running. Open the site using Live Server, not a `file://` address.
- **The website shows a 403 error:** Sign out and sign in again with an account that has permission.

## System structure

### How the parts connect

```text
Website in your browser
        │
        │ API requests
        ▼
Spring Boot backend (port 8080)
        │
        │ database connection
        ▼
MySQL database: attendance_monitoring
```

### Main project files

```text
attending-monitoring-system/
├── index.html                   Admin sign-in
├── login-student.html           Student sign-in
├── admin-dashboard.html         Admin dashboard and attendance
├── admin-account.html           Admin account page
├── admin-student-accounts.html  Master Admin: accounts and subjects
├── student-dashboard.html       Student attendance history
├── student-account.html         Student account page
├── css/                         Website styles
├── js/                          Website scripts and API connection
└── backend/
    ├── pom.xml                  Java project setup
    ├── mvnw.cmd                 Build/run helper for Windows
    ├── src/main/java/           Spring Boot API and database logic
    ├── src/main/resources/      Backend settings
    ├── src/test/java/           Backend tests
    └── sql/                     Database update scripts
```

### Main database tables

| Table | What it stores |
|---|---|
| `admin` | Admin sign-in, role, account status, and profile picture |
| `student` | Student sign-in, name, class, and account status |
| `subject` | Subject name, class details, and whether it is archived |
| `student_subject_enrollment` | Which students take which subjects, and enrollment dates |
| `subject_attendance` | Attendance status for one enrollment on a date; references `enrollment_id` |

```mermaid
erDiagram
    ADMIN {
        int admin_id PK
    }
    STUDENT {
        string student_id PK
    }
    SUBJECT {
        int subject_id PK
    }
    STUDENT_SUBJECT_ENROLLMENT {
        bigint enrollment_id PK
        string student_id FK
        int subject_id FK
        date start_date
        date end_date
    }
    SUBJECT_ATTENDANCE {
        bigint enrollment_id PK, FK
        date attendance_date PK
        string status
    }

    STUDENT ||--o{ STUDENT_SUBJECT_ENROLLMENT : enrolls_in
    SUBJECT ||--o{ STUDENT_SUBJECT_ENROLLMENT : has_enrollments
    STUDENT_SUBJECT_ENROLLMENT ||--o{ SUBJECT_ATTENDANCE : records
```

An attendance record belongs to one enrollment and is uniquely keyed by `enrollment_id` plus `attendance_date`. Student and subject details are reached through the enrollment. The full ERD and relationship notes are in [SYSTEM_DOCUMENTATION.md](./SYSTEM_DOCUMENTATION.md#36-entity-relationship-diagram-erd). Archiving a subject hides it from active lists but keeps its enrollment and attendance history.

For an existing database, back it up and run `backend/sql/migrate-subject-attendance-to-enrollment.sql` before deploying the updated backend. Its enrollment-match check must return no rows.
