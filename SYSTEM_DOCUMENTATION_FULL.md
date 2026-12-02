# University Management System (UMS) — Full System Documentation

**Project location (workspace):** `C:\Users\PRESIDO\Documents\UniversityManagementSystem-311`  
**Document generated:** 2026-12-01 (for project state observed in repository)  
**Audience:** Developers, administrators, reviewers, and technical stakeholders.

---

## 1. Executive summary

The **University Management System (UMS)** is a **desktop application** built with **Java Swing** that helps manage core university operations: user authentication and role-based access, student and staff records, faculties/departments/programmes, academic sessions/semesters, courses and lecturer allocation, course registration, attendance, results (CA/exam → grades/GPA/CGPA), fees and receipts, announcements, reporting/exports, and an audit trail. Data is stored in **MySQL** and accessed through **JDBC** (no ORM framework). The application bootstraps/initializes the database schema and seed data programmatically at startup via `DbSetup.ensureSchema()`.

**Key characteristics**
- **Client model:** Single-user desktop app (Swing UI). Multiple users can share the same MySQL database if configured, but the app is launched per workstation.
- **Persistence:** MySQL (database name `university` by default).
- **Security notes (important):** Default DB credentials are hardcoded in source (see §4). Passwords are stored as **BCrypt hashes** for new/updated accounts; legacy **plain-text** passwords are accepted once and then upgraded to BCrypt on successful login.
- **No web server / no REST API:** Navigation and “routes” are Swing cards/panels inside the main dashboard.

---

## 2. Technology stack

| Layer | Technology |
|------|------------|
| Language | Java (source/target **Java 17**) — `nbproject/project.properties` (`javac.source=17`, `javac.target=17`) |
| Build system | **Apache Ant** + **NetBeans** project metadata (`build.xml`, `nbproject/*`) |
| Main class | `uni.Uni` (`project.properties`, `src/uni/Uni.java`) |
| UI | **Java Swing / AWT**, NetBeans `.form` files for some legacy screens; newer modules use `*Panel.java` classes |
| Database | **MySQL** via **JDBC** (`com.mysql.cj.jdbc.Driver`, Connector/J JARs in `lib/`) |
| Password hashing | **jBCrypt** (`org.mindrot.jbcrypt`) |
| Exports / documents | **Apache POI** (Excel export), custom CSV utilities, **PDF** utilities (`PdfDocuments`, `PdfGenerator`) |
| Tests | JUnit 4 + Hamcrest in `lib/`; `run-tests.ps1` compiles and runs selected tests if `test/` sources exist |

**Notable files**
- `build.xml` — Ant entry point (imports NetBeans-generated build)
- `manifest.mf` — JAR manifest
- `run-tests.ps1` — PowerShell helper: compiles `src/uni/*.java` and `test/uni/*.java`, runs `uni.PasswordUtilTest uni.ResultsTest` via `org.junit.runner.JUnitCore`

---

## 3. Project structure (high level)

```
UniversityManagementSystem-311/
├── build.xml
├── manifest.mf
├── database.sql                 # Standalone MySQL schema + seed script
├── DATABASE_ADMIN_QUERIES.md    # Admin SQL reference (short)
├── run-tests.ps1
├── lib/                         # Third-party JARs (MySQL connector, POI, jBCrypt, JUnit, …)
├── nbproject/                   # NetBeans/Ant configuration
├── src/
│   └── uni/                     # Application source (Java packages under uni)
│       ├── Uni.java             # Entry point
│       ├── DBConnection.java    # JDBC connection factory
│       ├── DbSetup.java         # Schema + seed bootstrap (ensures tables/seed rows)
│       ├── Session.java         # In-memory session/role helpers
│       ├── loginpage.java       # Login UI
│       ├── dashboard.java       # Main shell (sidebar + CardLayout)
│       ├── *Panel.java          # Feature panels (modules)
│       ├── AcademicCalendar.java
│       ├── Registrations.java
│       ├── Results.java
│       ├── Audit.java
│       ├── PasswordUtil.java
│       └── … (exporters, PDF, UI helpers, legacy forms .form/.java)
├── mysql-connector-j-26.10.0/   # Bundled connector distribution (reference)
└── *.pdf / *.docx               # Existing documentation artifacts (root)
```

**Legacy/paired files:** Some screens exist as both modern `*Panel.java` and older NetBeans form files (e.g., `course.form/.java`, `department.form/.java`, `loginpage.form/.java`). Behavior should be verified before changing legacy classes.

---

## 4. Configuration and database connection

### 4.1 Connection factory

**File:** `src/uni/DBConnection.java`

- Loads JDBC driver: `com.mysql.cj.jdbc.Driver`
- **Default URL:**
  ```
  jdbc:mysql://localhost:3306/university?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
  ```
- **Default user:** `root`
- **Default password:** `presido` (hardcoded fallback)

**Overrides (checked in order):**
1. Java system properties: `-Ddb.url=... -Ddb.user=... -Ddb.password=...`
2. Environment variables: `DB_URL`, `DB_USER`, `DB_PASSWORD`

**Example (PowerShell):**
```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/university?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USER="root"
$env:DB_PASSWORD="your_password"
java -cp "build/classes;lib/*" uni.Uni
```

### 4.2 Database name

Default schema/database is **`university`** (see URL and `database.sql` / `DATABASE_ADMIN_QUERIES.md`).

---

## 5. Application startup and navigation flow

### 5.1 Entry point

**File:** `src/uni/Uni.java`
1. Calls `DbSetup.ensureSchema()` (creates tables if missing, inserts seed/demo rows where appropriate).
2. Launches `loginpage` on the Swing Event Dispatch Thread (`EventQueue.invokeLater`).

### 5.2 Login

**File:** `src/uni/loginpage.java`
- User enters **username or email** and password.
- Query (conceptually): looks up `login` by `username = ? OR email = ?`.
- Password verification via `PasswordUtil.verify(raw, stored)`.
  - If stored is **BCrypt** (`$2a$/$2b$/$2y$` style, length 60), uses `BCrypt.checkpw`.
  - If stored is **legacy plain text**, compares directly; on success, upgrades the row to BCrypt (`PasswordUtil.hash`) via `UPDATE login SET password=? WHERE username=?`.
- On success: fills `Session.*`, loads display name (staff name from `staff.tid` if staff account linked; otherwise student name from `stureg.sid`), logs `LOGIN` via `Audit.log`, opens `dashboard`, disposes login window.
- **Create Account** opens `StudentSignup` (student self-registration flow).
- **Change Password** opens `ChangePasswordDialog`.

### 5.3 Session model

**File:** `src/uni/Session.java` (static fields)
- `username`, `email`, `role`, `password` (kept in memory after login in this design), `staffId` (`linked_id`), `departmentCode`, `displayName`.
- Role helpers: `isAdmin`, `isStudent`, `isLecturer`, `isHod`, `isBursar`, `isTeaching`, `isStaff`, `canManageResults`.
- `roleLabel()` maps roles to display strings (e.g. `hod` → “Head of Department”).
- `clear()` resets all fields (used on logout).

**Roles (from code):** `admin`, `hod`, `lecturer`, `bursar`, `student` (plus legacy behavior: some admin checks also consider `username == "admin"` or `admin@ums.local`).

### 5.4 Main dashboard

**File:** `src/uni/dashboard.java`
- Builds a sidebar with role-based navigation items.
- Uses `CardLayout` (`cardHost`) to switch between panels/modules.
- Shows **Overview** with: welcome text, current academic period (`AcademicCalendar.describeCurrent()`), role-specific cards, admin summary stats (counts), and a latest announcements feed (audience-aware).
- Installs **idle logout** (`IdleLogout.install(this)`).
- Logout calls `Audit.log("LOGOUT", "login", Session.username, null)`, stops idle logout, clears session, returns to `loginpage`.

**Typical navigation by role (observed):**
- **Student:** Course Registration, My Results, My Attendance, My Fee, Announcements, Staff Directory (+ Change Password/Logout)
- **Lecturer:** Courses, Attendance, Score Entry, Announcements, Staff Directory
- **HOD:** Course Allocations, Registration Approvals, Result Approvals, Reports, Announcements, Staff Directory
- **Bursar:** Fees, Level Fees, Reports, Announcements
- **Admin:** Courses, Registrations, Results, Faculties, Departments, Programmes, Sessions, Semesters, Students, Users & Access, Staff, Announcements, Reports, Audit Log

---

## 6. Core domain services and helpers (non-UI)

| Class | Responsibility (summary) |
|------|---------------------------|
| `DBConnection` | Central JDBC connection creation |
| `DbSetup` | `ensureSchema()`: creates tables (CREATE IF NOT EXISTS), inserts demo/seed data (INSERT IGNORE), prints status/errors to console |
| `Session` | In-memory auth context and role checks |
| `AcademicCalendar` | Current session/semester, listing sessions, registration window checks, setters for current session/semester, labels |
| `Registrations` | Student course availability logic, unit totals, batch registration inserts |
| `Results` | Grade/grade-point rules, GPA/CGPA computation, recompute-and-refresh workflow |
| `Audit` | Inserts into `audit_log` (best-effort; logs errors to stderr) |
| `PasswordUtil` | BCrypt hashing/verification + legacy plain-text detection |
| `Departments` / `Faculties` | Helper utilities used by panels (lookup/list behavior as used in UI) |
| `CsvExporter`, `ExcelExporter` | Export table data |
| `CsvImporter` | CSV import flows (e.g., student import) |
| `PdfDocuments`, `PdfGenerator` | PDF generation helpers (receipts/slips/lists) |
| `UiFactory`, `UiTheme`, `UiUtil` | Shared Swing styling/layout helpers |
| `IdleLogout` | Idle timeout logout behavior |
| `ModulePanel` | Abstract base panel: table + search filter + refresh/load contract + export buttons for staff |

---

## 7. Database design

### 7.1 Important note: two schema sources

1. **`database.sql`** — full script: `CREATE DATABASE IF NOT EXISTS university; USE university;` then all `CREATE TABLE IF NOT EXISTS ...` and seed `INSERT IGNORE ...` (includes faculties/departments/programmes/sessions/semesters/demo accounts/staff/level fees and comments about course catalogue seeding).
2. **`src/uni/DbSetup.java`** — programmatic bootstrap run at app startup. It creates/ensures core tables and inserts a **smaller demo seed set** (admin, two staff, two demo students, demo lecturer/hod/bursar logins, current session/semester 2025/2026, some level fees, two demo courses). It does **not** create every table/seed present in `database.sql` in the same form in all cases (see differences below).

**Recommendation:** Treat `database.sql` as the **reference schema dump** for a fresh MySQL setup, and verify against `DbSetup.java` for what the running app auto-creates. Align them before production use.

### 7.2 Schema differences observed (DbSetup.java vs database.sql)

| Area | `DbSetup.java` | `database.sql` |
|------|----------------|----------------|
| `academic_session` | PK `code VARCHAR(30) PRIMARY KEY`, no `id`, no `UNIQUE(code)` separate line needed | `id INT AUTO_INCREMENT PRIMARY KEY`, `code VARCHAR(30) NOT NULL UNIQUE`, plus dates/current |
| `academic_semester` | Composite PK `(session_code, semester)` | `id` PK + `UNIQUE KEY uq_session_semester (session_code,semester)`, indexes |
| `department` | `capacity INT NOT NULL DEFAULT 100` in CREATE; seeds insert `dcode,dname,capacity` only in some paths? (DbSetup shows minimal inserts in shown snippet context) | Seeds include capacity values and later updates `faculty_code`; also has index `idx_department_faculty` |
| `programme`, `faculty` full seeds | Not fully shown as inserted in the `DbSetup.java` snippet read (may be partial in file) | Includes full faculty/programme seed blocks and updates |
| `app_meta` table | **Not created** in `DbSetup.java` (in the read version) | **Created** (`app_meta k/v`) |
| Indexes (many) | Minimal/no explicit secondary indexes in `DbSetup.java` table definitions shown | Includes indexes such as `idx_course_level_dept`, `idx_reg_*`, `idx_result_*`, etc. |
| `fee.date` column name | Created as `` `date` VARCHAR(30) NOT NULL `` (backticks in SQL string) | Same style in SQL script |

### 7.3 Tables (consolidated description)

Below is a practical description combining both sources. Column types/names are taken from the scripts/read code.

#### 7.3.1 `login`
Stores authentication accounts and role links.

| Column | Type (typical) | Notes |
|--------|----------------|-------|
| `username` | VARCHAR(50), PK | Login identifier (may equal student SID or staff username) |
| `password` | VARCHAR(100) | BCrypt hash (after upgrade) or legacy plain text until upgraded |
| `email` | VARCHAR(120), UNIQUE, nullable | Used for login lookup and contact |
| `role` | VARCHAR(20), default `'student'` | `admin`, `student`, `lecturer`, `hod`, `bursar` (by convention) |
| `linked_id` | VARCHAR(30), nullable | Often `tid` for staff accounts, or related ID |
| `dept_code` | VARCHAR(30), nullable | Department scoping (e.g. HOD/lecturer context) |

**Seed examples (from scripts):** `admin/admin`, `lecturer/lecturer` (linked to `LEC001`, dept `CSC`), `hod/hod` (`LEC002`), `bursar/bursar`, plus demo student logins `MAT20260003/student123`, `MAT20260004/student123` (as in `DbSetup.java`).

#### 7.3.2 `staff`
| Column | Type | Notes |
|--------|------|-------|
| `tid` | VARCHAR(30), PK | Staff ID |
| `tname` | VARCHAR(100) | Full name |
| `qualification` | VARCHAR(100) | |
| `dateofjoining` | VARCHAR(30) | Stored as string in schema |
| `department` | VARCHAR(100) | Display department name |
| `dept_code` | VARCHAR(30), nullable | Code link to `department.dcode` |
| `email` | VARCHAR(120), nullable | |
| `is_hod` | TINYINT(1), default 0 | HOD flag |

#### 7.3.3 `stureg` (students)
| Column | Type | Notes |
|--------|------|-------|
| `sid` | VARCHAR(30), PK | Student ID / matric number |
| `sname` | VARCHAR(100) | Name |
| `dob` | VARCHAR(30) | |
| `dept` | VARCHAR(100) | Department display name |
| `email` | VARCHAR(120), UNIQUE, nullable | |
| `level` | INT, default 100 | e.g. 100,200,300,400,… |
| `cgpa` | DECIMAL(3,2), default 0.00 | Updated by results recomputation logic |
| `dept_code` | VARCHAR(20), nullable | |
| `status` | VARCHAR(20), default `'active'` | e.g. active/inactive (used in queries/UI) |

#### 7.3.4 `faculty`
| Column | Type | Notes |
|--------|------|-------|
| `fcode` | VARCHAR(20), PK | |
| `fname` | VARCHAR(120) | |

#### 7.3.5 `department`
| Column | Type | Notes |
|--------|------|-------|
| `dcode` | VARCHAR(30), PK | |
| `dname` | VARCHAR(100) | |
| `capacity` | INT | In `DbSetup`: default 100; in `database.sql`: NOT NULL (seeded values) |
| `faculty_code` | VARCHAR(20), nullable | Links to `faculty.fcode` (indexed in SQL script) |

#### 7.3.6 `programme`
| Column | Type | Notes |
|--------|------|-------|
| `pcode` | VARCHAR(30), PK | |
| `pname` | VARCHAR(150) | |
| `fcode` | VARCHAR(20), nullable | |
| `dcode` | VARCHAR(30), nullable | |
| `duration` | INT, default 4 | Years (typical) |

#### 7.3.7 `academic_session`
- **DbSetup:** `code PK`, `start_date`, `end_date`, `is_current TINYINT(1) default 0`
- **database.sql:** `id AUTO_INCREMENT PK`, `code UNIQUE`, `start_date`, `end_date`, `is_current TINYINT(1) default 0`

Application code uses `code` as the session identifier in most foreign references (e.g. `course_registration.session_code`, `result.session_code`, `attendance.session_code`).

#### 7.3.8 `academic_semester`
- **DbSetup:** PK `(session_code, semester)`, `start_date`, `end_date`, `is_current TINYINT(1) default 0`, `registration_open TINYINT(1) default 1`
- **database.sql:** `id PK`, `UNIQUE (session_code, semester)`, same fields plus index on `session_code`

`semester` is typically `1` or `2` (TINYINT). UI displays “1st/2nd Semester”.

#### 7.3.9 `course`
| Column | Type | Notes |
|--------|------|-------|
| `ccode` | VARCHAR(30), PK | Course code |
| `cname` | VARCHAR(100) | |
| `cteacher` | VARCHAR(100) | Display teacher name (denormalized in parts of UI) |
| `level` | INT, default 100 | |
| `units` | INT, default 0 | Credit/load units |
| `dept_code` | VARCHAR(20), nullable | Owning/target department context (varies by design) |
| `semester` | TINYINT, default 1 | 1 or 2 |
| `lecturer_tid` | VARCHAR(30), nullable | Assigned staff |
| `allocation_status` | VARCHAR(20), default `'approved'` | Workflow (e.g. pending/approved seen in panels) |

Indexes in `database.sql`: `idx_course_level_dept (level, dept_code, semester)`, `idx_course_lecturer (lecturer_tid)`.

#### 7.3.10 `course_registration`
| Column | Type | Notes |
|--------|------|-------|
| `id` | INT AUTO_INCREMENT, PK | |
| `sid` | VARCHAR(30) | Student |
| `ccode` | VARCHAR(30) | Course |
| `session_code` | VARCHAR(30) | |
| `semester` | TINYINT | |
| `level` | INT, nullable | Snapshot/context |
| `units` | INT, default 0 | Snapshot |
| `status` | VARCHAR(20), default `'pending'` | e.g. pending/approved/rejected (workflow in approval panels) |
| `approved_by` | VARCHAR(50), nullable | |
| `approved_at` | VARCHAR(30), nullable | Stored as string in some flows |
| `registered_at` | TIMESTAMP, default CURRENT_TIMESTAMP | |

Unique: `(sid, ccode, session_code, semester)`. Indexes in SQL: by sid/session/semester, by course, by status.

**Business rules (from `Registrations.java`, `CourseRegistrationPanel.java`):**
- Max total units per student per session/semester: **30** (`MAX_UNITS = 30`).
- Available courses: same `level` as student; if student has `dept_code`, allows courses in that dept OR `dept_code='GNS'` (general studies pattern); matches `semester`; excludes already registered in same session/semester.
- Registration insert uses `INSERT IGNORE INTO course_registration ...` with status `'pending'` (student self) or `'approved'` (admin register flow) depending on UI path.
- Students can drop only if registration window is open for that session/semester (`AcademicCalendar.isRegistrationOpen`).

#### 7.3.11 `result`
Stores CA, exam, total, grade, grade point per student per course per session/semester.

| Column | Type | Notes |
|--------|------|-------|
| `id` | INT AUTO_INCREMENT, PK | |
| `sid`, `ccode`, `session_code`, `semester`, `level`, `units` | as before | |
| `ca_score` | DECIMAL(5,2), default 0 | Max typically 30 (`Results.CA_MAX`) |
| `exam_score` | DECIMAL(5,2), default 0 | Max typically 70 (`Results.EXAM_MAX`) |
| `total` | DECIMAL(5,2), default 0 | ca + exam |
| `grade` | VARCHAR(2), default `'F'` | |
| `grade_point` | DECIMAL(3,2), default 0.00 | |
| `status` | VARCHAR(20), default `'draft'` | Workflow: draft/submitted/approved/published (seen in panels/services) |
| `submitted_by/at`, `approved_by/at`, `published_by/at` | VARCHAR/nullable | Audit fields |
| `remarks` | VARCHAR(255), nullable | |

Unique: `(sid, ccode, session_code, semester)`. Indexes on sid, (session,semester), status (in SQL script).

**Grading (from `Results.java`):**  
- A: total ≥ 70 → GP 5.0  
- B: ≥60 → 4.0  
- C: ≥50 → 3.0  
- D: ≥45 → 2.0  
- E: ≥40 → 1.0  
- F: otherwise → 0.0  

**GPA/CGPA:** Weighted by `units`, formula `SUM(grade_point * units) / SUM(units)`, rounded to 2 decimals in SQL (`ROUND(...,2)`) and in some Java formatting. `Results.recomputeAll(...)` recomputes totals/grades/points for a scope, then updates `stureg.cgpa` from published results.

#### 7.3.12 `attendance`
| Column | Notes |
|--------|-------|
| `id` PK | |
| `sid, ccode, session_code, semester, class_date` | Unique together (`uq_attendance`) |
| `status` | e.g. `present`/`absent` (default `present` in schema) |
| `recorded_by`, `recorded_at` | |

#### 7.3.13 `announcement`
| Column | Notes |
|--------|-------|
| `id` PK | |
| `title`, `body` | |
| `audience_type` | e.g. `all`, `role`, `department`, `level`, `user` (observed in dashboard feed logic) |
| `audience_value` | Target value (role name, dept code, level string, username, etc.) |
| `created_by`, `created_at` | |

Dashboard “Latest Announcements” filters by audience including role, department code, username, and for students also by level.

#### 7.3.14 `audit_log`
| Column | Notes |
|--------|-------|
| `id` PK | |
| `actor` | `Session.username` |
| `role` | `Session.role` |
| `action` | Short code (e.g. `LOGIN`, `LOGOUT`, `PAYMENT_RECORD`, …) |
| `entity`, `entity_id` | Context |
| `details` | Truncated to 500 chars in `Audit.log` |
| `created_at` | Timestamp default/current |

#### 7.3.15 `fee`
| Column | Notes |
|--------|-------|
| `id` PK | |
| `sid`, `sname` | |
| `amount` | VARCHAR(30) in schema (stored as string in some code paths) |
| `date` | VARCHAR(30) (backticked column name in SQL) |
| `level` | INT nullable |
| `receipt_no` | VARCHAR(30) |
| `payment_method` | VARCHAR(30) |
| `recorded_by` | VARCHAR(50) |

#### 7.3.16 `level_fee`
| Column | Notes |
|--------|-------|
| `level` | INT PK |
| `amount` | DECIMAL(10,2) default 0 |
| `description` | VARCHAR(120) |

Seed examples (from scripts): 100→75000, 200→80000, 300→85000, 400→90000, 500→95000, 600→120000.

#### 7.3.17 `app_meta`
Present in `database.sql`: key-value table (`k VARCHAR(50) PK`, `v VARCHAR(100)`). Not created in the `DbSetup.java` version shown; may be used for app settings/metadata if introduced.

---

## 8. Authentication and password handling (detail)

- **Login query:**  
  `SELECT username, password, email, role, linked_id, dept_code FROM login WHERE username = ? OR email = ?`
- **Verification:** `PasswordUtil.verify(raw, stored)`
  - If `isHashed(stored)` is true (60 chars and prefix `$2a$`, `$2b$`, or `$2y$`): `BCrypt.checkpw(raw, stored)`.
  - Else treat as plain text and compare with `equals`; if match, login proceeds and password is upgraded to BCrypt via `UPDATE login SET password=? WHERE username=?`.
- **Display name resolution:**
  - If not a student account and `linked_id` present: load `staff.tname` where `tid = linked_id`.
  - Else load `stureg.sname` where `sid = username`.
- **Audit:** successful login logs `LOGIN` (entity `login`, details = role label). Logout logs `LOGOUT`.

---

## 9. Academic calendar behavior (`AcademicCalendar.java`)

- Lists sessions: `SELECT code, start_date, end_date, is_current FROM academic_session ORDER BY code DESC`.
- Current session: prefers `is_current=1` (latest code if tie in ordering), falls back to first in list or `null`.
- Current semester: `SELECT semester FROM academic_semester WHERE is_current=1 LIMIT 1`, default `1` if none.
- Registration open: `SELECT registration_open FROM academic_semester WHERE session_code=? AND semester=?` → true if row exists and value is `1`.
- `setCurrentSession(code)`: transaction sets all `is_current=0`, then sets chosen code to `1`.
- `setCurrentSemester(sessionCode, semester)`: transaction clears all semester `is_current`, sets the pair, then sets session `is_current` based on match.
- Labels: semester 2 → “2nd Semester”, else “1st Semester”.

---

## 10. Key workflows (operational)

### 10.1 Course registration (student)
1. Student opens Course Registration panel (dashboard). Current session/semester from `AcademicCalendar`.
2. System checks `AcademicCalendar.isRegistrationOpen(session, semester)`. If closed, registration blocked.
3. `Registrations.availableCourses(sid, session, semester)`:
   - Reads student level and `dept_code` from `stureg` (joined to `department` for display name in some contexts).
   - Selects courses where `level = studentLevel`, semester matches, and `(dept_code matches student dept OR dept_code='GNS')`, excluding courses already registered for that sid/session/semester.
4. UI shows options; user selects courses. Client checks `existing units + added units <= 30`.
5. Insert via `Registrations.register(...)` uses `INSERT IGNORE` into `course_registration` with `status='pending'` (student self) or `'approved'` (admin path in UI).
6. Audit/logging occurs in panel actions (e.g. `REGISTRATION_SUBMIT` / admin variants as implemented).

### 10.2 Results and grading
- **Score entry (lecturer/HOD contexts per UI):** `ScoreEntryPanel` loads approved registrations for the lecturer’s course (and current session/semester context) and allows entering CA/exam. Saves/updates into `result` (workflow fields like status/submitted info appear in full panel logic).
- **Grading:** `Results.grade(total)` and `Results.gradePoint(total)` as in §7.3.11.
- **Semester GPA:** `Results.semesterGpa(sid, sessionCode, semester)` uses published results:  
  `SUM(grade_point*units)/SUM(units)` rounded to 2 decimals.
- **CGPA:** `Results.cgpa(sid)` over all published results for student.
- **Recompute:** `Results.recomputeAll(sessionCode, semester)` (both nullable in signature behavior) recalculates total/grade/point for matching rows, then bulk-updates `stureg.cgpa` from published results aggregate.

### 10.3 Fees
- **Bursar/Admin:** record/edit/delete payments in `fee`; view outstanding balances (joins `stureg`, `level_fee`, sums from `fee`). Exports (CSV/Excel/PDF) available in UI flows.
- **Student:** “Pay Fee” flow records into `fee` (see `FeePanel.payOwnFee` logic: checks level, optional level fee suggestion, inserts payment with receipt number and method).
- **Level fees:** managed via `LevelFeePanel` / `level_fee` table.

### 10.4 Attendance
- `AttendancePanel` allows marking present/absent for a course/session/semester/date context (unique per sid+ccode+session+semester+class_date). Student view shows their attendance records.

### 10.5 Announcements
- Created with audience type/value (`all`, `role`, `department`, `level`, `user`). Dashboard feed filters relevant announcements (latest 5 in the overview query shown in `dashboard.java`).

### 10.6 Reports and exports
- `ReportPanel` provides enrolment/results/attendance/fees style reports with filters and exports (CSV/Excel/PDF depending on implementation).
- `CsvExporter` / `ExcelExporter` / `PdfDocuments` used across modules.

### 10.7 Audit trail
- `Audit.log(action, entity, entityId, details)` inserts into `audit_log`. Used for login/logout and many administrative/payment/registration/result actions (seen throughout panels).

---

## 11. Database queries reference (practical)

> **Connection:** `USE university;` (MySQL). Adjust names if your schema differs from `database.sql`.

### 11.1 Connection and environment
- JDBC URL default: see §4.1.
- Verify connectivity:
```sql
SELECT DATABASE() AS db, NOW() AS server_time;
```

### 11.2 Authentication and users

**List all users:**
```sql
SELECT username, email, role, linked_id, dept_code
FROM login
ORDER BY role, username;
```

**Find user by username or email:**
```sql
SELECT username, email, role, linked_id, dept_code
FROM login
WHERE username = 'admin' OR email = 'admin@ums.local';
```

**List admins:**
```sql
SELECT username, email, role
FROM login
WHERE role = 'admin';
```

**Reset a user password to a known plain text (temporary) — app will upgrade to BCrypt on next successful login:**
```sql
UPDATE login SET password = 'newTemporaryPassword' WHERE username = 'someuser';
```
> Prefer using the application’s “Change Password” flow when possible.

### 11.3 Students (`stureg`)

**All active students:**
```sql
SELECT sid, sname, dob, dept, dept_code, email, level, cgpa, status
FROM stureg
WHERE status = 'active'
ORDER BY sid;
```

**Find student by SID:**
```sql
SELECT sid, sname, dob, dept, dept_code, email, level, cgpa, status
FROM stureg
WHERE sid = 'MAT20260003';
```

**Students by department (count):**
```sql
SELECT dept, COUNT(*) AS student_count
FROM stureg
GROUP BY dept
ORDER BY student_count DESC;
```

**Students by level:**
```sql
SELECT level, COUNT(*) AS student_count
FROM stureg
GROUP BY level
ORDER BY level;
```

**Students with low CGPA (example threshold):**
```sql
SELECT sid, sname, dept, level, cgpa
FROM stureg
WHERE cgpa < 1.0 AND status = 'active'
ORDER BY cgpa;
```

### 11.4 Staff

**List staff:**
```sql
SELECT tid, tname, qualification, department, dept_code, email, is_hod
FROM staff
ORDER BY department, tname;
```

**Heads of Department:**
```sql
SELECT tid, tname, department, email
FROM staff
WHERE is_hod = 1;
```

### 11.5 Faculties, departments, programmes

**Departments with faculty:**
```sql
SELECT d.dcode, d.dname, d.capacity, f.fname AS faculty
FROM department d
LEFT JOIN faculty f ON d.faculty_code = f.fcode
ORDER BY d.dcode;
```

**Programmes:**
```sql
SELECT p.pcode, p.pname, p.duration, f.fname AS faculty, d.dname AS department
FROM programme p
LEFT JOIN faculty f ON p.fcode = f.fcode
LEFT JOIN department d ON p.dcode = d.dcode
ORDER BY p.pcode;
```

### 11.6 Academic sessions and semesters

**List sessions:**
```sql
SELECT code, start_date, end_date, is_current
FROM academic_session
ORDER BY code DESC;
```

**Current session:**
```sql
SELECT code, start_date, end_date
FROM academic_session
WHERE is_current = 1
ORDER BY code DESC
LIMIT 1;
```

**Semesters for a session:**
```sql
SELECT session_code, semester, start_date, end_date, is_current, registration_open
FROM academic_semester
WHERE session_code = '2025/2026'
ORDER BY semester;
```

**Current semester:**
```sql
SELECT session_code, semester, registration_open
FROM academic_semester
WHERE is_current = 1
LIMIT 1;
```

**Set current session (example — prefer app UI to keep consistency):**
```sql
UPDATE academic_session SET is_current = 0;
UPDATE academic_session SET is_current = 1 WHERE code = '2025/2026';
```

**Open/close registration for a semester:**
```sql
UPDATE academic_semester
SET registration_open = 1
WHERE session_code = '2025/2026' AND semester = 1;
```

### 11.7 Courses

**All courses:**
```sql
SELECT ccode, cname, cteacher, level, units, dept_code, semester, lecturer_tid, allocation_status
FROM course
ORDER BY level, ccode;
```

**Courses by department and semester:**
```sql
SELECT ccode, cname, level, units, semester, lecturer_tid
FROM course
WHERE dept_code = 'CSC' AND semester = 1
ORDER BY level, ccode;
```

**Unassigned or not approved (example):**
```sql
SELECT ccode, cname, dept_code, allocation_status, lecturer_tid
FROM course
WHERE allocation_status <> 'approved' OR lecturer_tid IS NULL OR lecturer_tid = '';
```

### 11.8 Course registrations

**Pending registrations:**
```sql
SELECT cr.id, cr.sid, s.sname, cr.ccode, c.cname, cr.session_code, cr.semester, cr.status, cr.registered_at
FROM course_registration cr
LEFT JOIN stureg s ON s.sid = cr.sid
LEFT JOIN course c ON c.ccode = cr.ccode
WHERE cr.status = 'pending'
ORDER BY cr.registered_at;
```

**Registrations for a student (with course titles):**
```sql
SELECT cr.id, cr.ccode, c.cname, cr.session_code, cr.semester, cr.level, cr.units, cr.status
FROM course_registration cr
LEFT JOIN course c ON c.ccode = cr.ccode
WHERE cr.sid = 'MAT20260003'
ORDER BY cr.session_code DESC, cr.semester, cr.ccode;
```

**Total units registered by student per session/semester:**
```sql
SELECT sid, session_code, semester, SUM(units) AS total_units
FROM course_registration
WHERE sid = 'MAT20260003'
GROUP BY sid, session_code, semester
ORDER BY session_code DESC, semester;
```

**Count registered students per course (by session/semester):**
```sql
SELECT cr.ccode, c.cname, cr.session_code, cr.semester, COUNT(*) AS registered_count
FROM course_registration cr
LEFT JOIN course c ON c.ccode = cr.ccode
GROUP BY cr.ccode, c.cname, cr.session_code, cr.semester
ORDER BY cr.session_code DESC, cr.semester, cr.ccode;
```

### 11.9 Results

**Published results for a student:**
```sql
SELECT r.ccode, c.cname, r.session_code, r.semester, r.units,
       r.ca_score, r.exam_score, r.total, r.grade, r.grade_point, r.status
FROM result r
LEFT JOIN course c ON c.ccode = r.ccode
WHERE r.sid = 'MAT20260003' AND r.status = 'published'
ORDER BY r.session_code DESC, r.semester, r.ccode;
```

**Results awaiting publication (example status):**
```sql
SELECT r.id, r.sid, s.sname, r.ccode, r.session_code, r.semester, r.total, r.grade, r.status
FROM result r
LEFT JOIN stureg s ON s.sid = r.sid
WHERE r.status IN ('submitted', 'approved', 'draft')
ORDER BY r.session_code DESC, r.semester, r.sid;
```

**Semester GPA (published) — matches `Results.semesterGpa` logic:**
```sql
SELECT ROUND(SUM(grade_point * units) / NULLIF(SUM(units), 0), 2) AS semester_gpa
FROM result
WHERE sid = 'MAT20260003'
  AND session_code = '2025/2026'
  AND semester = 1
  AND status = 'published';
```

**CGPA (published) — matches `Results.cgpa` logic:**
```sql
SELECT ROUND(SUM(grade_point * units) / NULLIF(SUM(units), 0), 2) AS cgpa
FROM result
WHERE sid = 'MAT20260003'
  AND status = 'published';
```

### 11.10 Fees

**All fee payments (newest first if by id):**
```sql
SELECT id, sid, sname, level, amount, `date`, receipt_no, payment_method, recorded_by
FROM fee
ORDER BY id DESC;
```

**Payments for a student:**
```sql
SELECT id, amount, `date`, receipt_no, payment_method, recorded_by
FROM fee
WHERE sid = 'MAT20260003'
ORDER BY id DESC;
```

**Total paid per student:**
```sql
SELECT sid, sname, SUM(CAST(amount AS DECIMAL(12,2))) AS total_paid
FROM fee
GROUP BY sid, sname
ORDER BY total_paid DESC;
```

**Level fees:**
```sql
SELECT level, amount, description
FROM level_fee
ORDER BY level;
```

**Outstanding balances (students who owe):**
```sql
SELECT s.sid, s.sname, s.level,
       COALESCE(lf.amount, 0) AS required,
       COALESCE(p.paid, 0) AS paid,
       COALESCE(lf.amount, 0) - COALESCE(p.paid, 0) AS balance
FROM stureg s
LEFT JOIN level_fee lf ON lf.level = s.level
LEFT JOIN (
    SELECT sid, SUM(CAST(amount AS DECIMAL(12,2))) AS paid
    FROM fee
    GROUP BY sid
) p ON p.sid = s.sid
WHERE COALESCE(lf.amount, 0) - COALESCE(p.paid, 0) > 0
ORDER BY balance DESC, s.sid;
```

### 11.11 Attendance

**Attendance for a student in a course:**
```sql
SELECT class_date, status, recorded_by, recorded_at
FROM attendance
WHERE sid = 'MAT20260003' AND ccode = 'CSC 101'
ORDER BY class_date;
```

**Attendance summary per course/date:**
```sql
SELECT ccode, class_date,
       SUM(CASE WHEN status = 'present' THEN 1 ELSE 0 END) AS present_count,
       SUM(CASE WHEN status = 'absent' THEN 1 ELSE 0 END) AS absent_count
FROM attendance
GROUP BY ccode, class_date
ORDER BY ccode, class_date DESC;
```

### 11.12 Announcements

**Latest announcements:**
```sql
SELECT id, title, audience_type, audience_value, created_by, created_at
FROM announcement
ORDER BY created_at DESC
LIMIT 20;
```

**Announcements for all:**
```sql
SELECT title, body, created_at
FROM announcement
WHERE audience_type = 'all'
ORDER BY created_at DESC;
```

### 11.13 Audit log

**Recent audit entries:**
```sql
SELECT id, actor, role, action, entity, entity_id, details, created_at
FROM audit_log
ORDER BY created_at DESC
LIMIT 100;
```

**Audit by actor:**
```sql
SELECT action, entity, entity_id, details, created_at
FROM audit_log
WHERE actor = 'admin'
ORDER BY created_at DESC;
```

**Audit by action (example):**
```sql
SELECT actor, entity, entity_id, created_at
FROM audit_log
WHERE action = 'LOGIN'
ORDER BY created_at DESC
LIMIT 50;
```

### 11.14 Dashboard-style summary counts

```sql
SELECT
  (SELECT COUNT(*) FROM stureg WHERE status = 'active') AS active_students,
  (SELECT COUNT(*) FROM staff) AS staff_count,
  (SELECT COUNT(*) FROM course) AS total_courses,
  (SELECT COUNT(*) FROM course_registration WHERE status = 'pending') AS pending_registrations,
  (SELECT COUNT(*) FROM result WHERE status = 'draft') AS draft_results;
```

> Note: The exact “pending results” status values depend on your workflow (`draft`/`submitted`/`approved`/`published`). Adjust the last count to match your business rules (e.g. `status='submitted'` awaiting HOD/admin review).

---

## 12. Security and operational recommendations

1. **Change default DB password** (`presido`) and avoid committing real credentials; prefer environment variables/system properties.
2. **Do not store plain-text passwords** in new accounts; the app upgrades legacy rows on login but seed data may include plain text until first login.
3. **Back up MySQL** regularly (`university` database). Test restores.
4. **Align `database.sql` and `DbSetup.java`** (especially `academic_session`/`academic_semester` structure, indexes, and any extra tables like `app_meta`) to prevent drift.
5. **Audit log is best-effort** in code (failures printed to stderr). Monitor logs if compliance matters.
6. **Input validation:** UI performs some checks; database constraints (UNIQUE, FKs not heavily enforced in all shown schemas) mean application discipline is important.

---

## 13. How to build and run (typical NetBeans/Ant workflow)

- Open the project in **NetBeans** (Ant project) and run, or use Ant commands if configured:
  - `ant clean jar` (common NetBeans targets; verify in `build.xml` / NetBeans)
- Ensure MySQL is running and the `university` database exists (run `database.sql`) or let `DbSetup.ensureSchema()` create tables (and then apply full seeds/indexes from `database.sql` as needed).
- Ensure required JARs are on the classpath (NetBeans does this automatically via `lib/` and `project.properties`).
- Run main class `uni.Uni`.

---

## 14. Appendix: Key source files (quick reference)

| Area | Files |
|------|-------|
| Entry / bootstrap | `src/uni/Uni.java`, `src/uni/DbSetup.java`, `src/uni/DBConnection.java` |
| Auth/session | `src/uni/loginpage.java`, `src/uni/Session.java`, `src/uni/PasswordUtil.java`, `src/uni/ChangePasswordDialog.java`, `src/uni/StudentSignup.java` |
| Shell | `src/uni/dashboard.java` |
| Calendar | `src/uni/AcademicCalendar.java` |
| Academics | `src/uni/FacultyPanel.java`, `DepartmentPanel.java`, `ProgrammePanel.java`, `SessionPanel.java`, `SemesterPanel.java`, `CoursePanel.java`, `CourseAllocationPanel.java` |
| Registration | `src/uni/Registrations.java`, `src/uni/CourseRegistrationPanel.java`, `src/uni/RegistrationApprovalPanel.java` |
| Results | `src/uni/Results.java`, `src/uni/ScoreEntryPanel.java`, `src/uni/ResultApprovalPanel.java`, `src/uni/ResultPanel.java` |
| Attendance | `src/uni/AttendancePanel.java` |
| Fees | `src/uni/FeePanel.java`, `src/uni/LevelFeePanel.java` |
| People | `src/uni/StudentRegistrationPanel.java`, `src/uni/StaffPanel.java`, `src/uni/UserPanel.java` |
| Comms/reporting/audit | `src/uni/AnnouncementPanel.java`, `src/uni/ReportPanel.java`, `src/uni/Audit.java`, `src/uni/AuditLogPanel.java` |
| Export/PDF | `src/uni/CsvExporter.java`, `src/uni/ExcelExporter.java`, `src/uni/CsvImporter.java`, `src/uni/PdfDocuments.java`, `src/uni/PdfGenerator.java` |

---

*End of document.*