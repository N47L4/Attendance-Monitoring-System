# OBJECT-ORIENTED PROGRAMMING
## Attendance Monitoring System

## 1. Daily Report

Complete one row for each actual work session. Add a screenshot or photo of work you personally completed; do not present this template as a record of work that has not happened.

| Date | Work completed | File, feature, or method | Result/output | Evidence image |
|---|---|---|---|---|
| [Date] | [Describe actual work] | [Name the related file or feature] | [Describe what worked or changed] | [Insert screenshot] |
| [Date] | [Describe actual work] | [Name the related file or feature] | [Describe what worked or changed] | [Insert screenshot] |
| [Date] | [Describe actual work] | [Name the related file or feature] | [Describe what worked or changed] | [Insert screenshot] |

## 2. Code and Output

Use a short code excerpt from the project and show its matching output. This example represents the attendance-save API; the response and data are illustrative and do not contain real student information.

**Example request**

```http
PUT /api/admin/attendance/records
Content-Type: application/json

{
  "subjectId": 1,
  "attendanceDate": "2026-01-15",
  "entries": [
    { "studentId": "SAMPLE-001", "status": "Present" },
    { "studentId": "SAMPLE-002", "status": "Late" }
  ]
}
```

**Expected successful response:** `204 No Content` (no response body). The backend validates the subject, attendance statuses, duplicate IDs, and enrollment date before saving.

For the live presentation, show the matching handler in `AdminAttendanceController.java` and save method in `SubjectAttendanceService.java`, then demonstrate the result in the admin interface using safe sample data.

## 3. Documentation

### 3.1 Title Page

**Project Title:** Attendance Monitoring System

**Members:** [Enter member names]

**Professor:** [Enter professor's name]

**Date:** [Enter presentation/submission date]

**Course/Section:** [Enter course and section]

### 3.2 Introduction

The Attendance Monitoring System is a web application for recording and reviewing student attendance by subject and date. It provides separate interfaces for administrators and students. Administrators manage attendance and system records according to their assigned access, while students can review their own attendance history and account information.

The system has three main parts:

1. **Frontend:** HTML pages, CSS styles, and JavaScript provide the sign-in screens, dashboards, account pages, reports, and account-management interface.
2. **Backend:** A Java Spring Boot application exposes JSON API endpoints, checks requests and permissions, and applies attendance and account-management rules.
3. **Database:** MySQL stores admin and student accounts, subject offerings, student-subject enrollments, and subject attendance.

### Main functions

- Admin and student sign-in and sign-out.
- Admin attendance entry by subject and date, with the statuses **Present**, **Late**, **Absent**, and **No Class**.
- Attendance summaries and date-range reports, which can be printed from the reports page.
- Student attendance history and dashboard summaries.
- Master Admin management of student and admin accounts, including account status and password resets.
- Student account creation, including bulk import from a roster file.
- Subject creation, archiving/restoring, and student enrollment management.
- Admin profile picture and account password management; student profile management.

The frontend communicates with the backend over HTTP JSON APIs. The backend reads and writes data in the MySQL database. The application requires an existing database schema; the backend validates the schema rather than creating all tables automatically.

### 3.3 Significance

The system is intended to make attendance records easier to maintain and review in a subject-based setting.

- **Centralized records:** Attendance entries are stored by student, subject, and date rather than in separate paper lists.
- **Consistent status values:** The system uses a defined set of attendance statuses, reducing inconsistent labels in records.
- **Historical review:** Students can review attendance history, and admins can generate reports for a selected subject and date range.
- **Role-based access:** Admin functions and student functions are separated. Master Admin management operations are restricted to the Master Admin role; student endpoints require a student account.
- **Enrollment-aware attendance:** The backend checks that each student was enrolled in the selected subject on the attendance date before saving a record.
- **Preserved history:** Archiving a subject removes it from active subject lists without deleting its enrollment or attendance history.
- **Account administration:** Authorized Master Admin users can create and manage accounts, reset passwords, and manage subject enrollments.

### Users and permissions

| User type | Main access |
|---|---|
| Master Admin | Account and subject management, plus attendance and admin account functions |
| Admissions, Professor, Head Department | Attendance, reports, and permitted admin account/profile functions |
| Student | Own account, enrolled subjects, and own attendance history |

Actual permissions are enforced by the backend, not only by hiding or showing frontend controls. Sign-in uses a server-managed session, and requests that change data are protected with CSRF validation.

### 3.4 Algorithm

### Attendance recording algorithm

1. The admin signs in with a valid account.
2. The frontend requests the list of active subjects the admin may access.
3. The admin selects a subject and an attendance date.
4. The frontend requests the roster for that subject and date.
5. The backend confirms that the subject exists and is active. It selects students enrolled on that date and shows any existing attendance status; a student without a saved entry is initially displayed as **Absent**.
6. The admin assigns or reviews a status for each student.
7. On save, the backend validates the request, checks each status, rejects duplicate student IDs, and verifies that every student was enrolled on the selected date.
8. The backend inserts each attendance record or updates the existing record for the same enrollment and date.
9. The frontend refreshes the displayed roster and attendance totals.

### Student attendance review algorithm

1. The student signs in.
2. The frontend requests the authenticated user's profile, enrolled subjects, and attendance history.
3. The backend identifies the student from the authenticated session and returns only that student's records.
4. The frontend displays the history and calculates dashboard summaries from the returned records.

### Login and authorization algorithm

1. The frontend obtains a CSRF token and submits the username and password.
2. The backend verifies the credentials using the stored password hash.
3. If valid, the backend creates an authenticated session and returns the user's role and profile information.
4. For each later request, the backend checks the session and the required role for that API route.
5. On sign-out, the session is invalidated.

### 3.5 Flowchart

```text
                         ┌───────────────┐
                         │ Open website  │
                         └───────┬───────┘
                                 │
                         ┌───────▼───────┐
                         │ Sign in       │
                         └───────┬───────┘
                                 │
                    ┌────────────▼────────────┐
                    │ Credentials valid?      │
                    └───────┬───────────┬─────┘
                           No           Yes
                            │             │
                    ┌───────▼────┐  ┌────▼──────────┐
                    │ Show error │  │ Check user role│
                    └───────┬────┘  └────┬──────────┘
                            │             │
                            └──────┐ ┌────┴────────────────────┐
                                   │ │                         │
                              retry │ │                         │
                                     │ ▼                         ▼
                              ┌──────┴──────┐            ┌─────────────┐
                              │ Admin view  │            │ Student view│
                              └──────┬──────┘            └──────┬──────┘
                                     │                          │
                        ┌────────────▼───────────┐  ┌───────────▼────────┐
                        │ Select subject/date   │  │ Request own history│
                        │ and load roster       │  │ and enrolled subjects│
                        └────────────┬───────────┘  └───────────┬────────┘
                                     │                          │
                        ┌────────────▼───────────┐              │
                        │ Set statuses and save  │              │
                        └────────────┬───────────┘              │
                                     │                          │
                        ┌────────────▼───────────┐  ┌───────────▼────────┐
                        │ Validate role, subject,│  │ Display history and│
                        │ enrollment and statuses│  │ dashboard summaries│
                        └────────────┬───────────┘  └───────────┬────────┘
                                     │                          │
                        ┌────────────▼───────────┐              │
                        │ Save/read MySQL data   │◄─────────────┘
                        └────────────┬───────────┘
                                     │
                              ┌──────▼───────┐
                              │ Sign out     │
                              └──────────────┘
```

The frontend sends API requests to the Spring Boot backend. The backend checks authentication, authorization, and input rules before accessing MySQL. The diagram summarizes the normal sign-in and attendance paths; Master Admin account and subject-management operations use the same authenticated backend and database.

### 3.6 Entity Relationship Diagram (ERD)

```mermaid
erDiagram
    ADMIN {
        int admin_id PK
        string username
        string full_name
        string position
        string account_status
        blob profile_picture
    }

    STUDENT {
        string student_id PK
        string username
        string full_name
        string grade
        string track
        string section
        string account_status
    }

    SUBJECT {
        int subject_id PK
        string subject_name
        string grade
        string track
        string section
        boolean is_archived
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

### Relationship notes

- A student can have multiple subject enrollments; each enrollment connects one student to one subject and includes an enrollment date range.
- A subject can have multiple enrolled students.
- Each attendance row references one enrollment. Its primary key is the combination of `enrollment_id` and `attendance_date`, so a single enrollment cannot have duplicate records for the same date.
- Student and subject details for an attendance record are reached through `student_subject_enrollment`; attendance does not store separate student or subject foreign keys.
- Admin accounts are stored separately and do not have a student-subject relationship.
- `end_date` is optional; the system treats an enrollment as active on a date when `start_date` is on or before that date and `end_date` is after it or absent.

**Schema note:** This ERD shows the enrollment-based attendance schema. Existing databases must be backed up and migrated with `backend/sql/migrate-subject-attendance-to-enrollment.sql` before using it. The repository does not include the complete original database-creation schema, so compare the remaining fields with the actual MySQL schema before treating this as a full physical database specification.

### 3.7 Screenshots and Methods Used

Replace each bracketed area with a screenshot from your own running system. Use test accounts and sample data approved for your class; hide usernames, passwords, and personal student information before printing.

### Screenshot 1: Sign-in page

**Insert screenshot:** [Capture `index.html` admin sign-in and/or `login-student.html` student sign-in.]

**Description:** The user chooses the appropriate sign-in page and submits account credentials. The backend validates the credentials and returns the user's role for access to the relevant pages.

### Screenshot 2: Admin attendance dashboard

**Insert screenshot:** [Capture `admin-dashboard.html` with a sample subject, date, roster, and attendance statuses.]

**Description:** An authorized admin selects a subject and date, reviews the enrolled-student roster, records attendance, and saves the entries. The dashboard presents attendance totals for the displayed roster.

### Screenshot 3: Attendance report

**Insert screenshot:** [Capture `admin-reports.html` after selecting a subject and date range.]

**Description:** The report page retrieves attendance records for the selected subject and period. The report can be printed using the browser's print function.

### Screenshot 4: Student dashboard

**Insert screenshot:** [Capture `student-dashboard.html` using a sample student account.]

**Description:** The student reviews their attendance history and visual summaries. The data is scoped to the signed-in student.

### Screenshot 5: Master Admin management

**Insert screenshot:** [Capture `admin-student-accounts.html` showing account, subject, or enrollment management.]

**Description:** The Master Admin can manage student/admin accounts, create student accounts from a roster, assign subjects, and archive or restore subjects.

### Method used

The system uses a browser-based frontend built with HTML, CSS, and JavaScript, a REST-style JSON API built with Java and Spring Boot, and a MySQL relational database. The frontend sends authenticated requests to the API. The backend applies role-based access and business rules, then queries or updates MySQL. Attendance is stored per enrollment and date, with student and subject details resolved through the enrollment.

---

## 4. Suggested PPT Order

1. Daily report highlights, with actual work evidence.
2. Code and output demonstration.
3. Title, members, professor, and date.
4. Introduction and system purpose.
5. Significance and user roles.
6. Attendance algorithm.
7. System flowchart.
8. ERD.
9. Screenshots, method, and conclusion.

## Reference — Running the System

The project includes setup instructions and system structure in [`RUNNING_AND_SYSTEM_STRUCTURE.md`](./RUNNING_AND_SYSTEM_STRUCTURE.md). In brief, run MySQL, start the Spring Boot backend with the required database credentials configured as environment variables, and serve the frontend using VS Code Live Server. Do not include real database credentials in this document or presentation.
