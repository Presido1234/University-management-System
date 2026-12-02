# University Management System — Admin Database Query Guide

This guide shows SQL queries an administrator can run against the `university` database to retrieve information. All queries assume you are connected to the `university` database:

```sql
USE university;
```

## 1. Admin / Login Accounts

List all admin users:
```sql
SELECT username, email, role, linked_id, dept_code
FROM login
WHERE role = 'admin';
```

List all users by role:
```sql
SELECT username, email, role, linked_id, dept_code
FROM login
ORDER BY role, username;
```

Find a user's role:
```sql
SELECT username, role, email
FROM login
WHERE username = 'admin';
```

## 2. Students (stureg)

List all active students:
```sql
SELECT sid, sname, dob, dept, email, level, cgpa, status
FROM stureg
WHERE status = 'active'
ORDER BY sid;
```

Find a specific student:
```sql
SELECT sid, sname, dob, dept, email, level, cgpa, status
FROM stureg
WHERE sid = 'STU001';
```

Count students per department:
```sql
SELECT dept, COUNT(*) AS student_count
FROM stureg
GROUP BY dept
ORDER BY student_count DESC;
```

Students by level:
```sql
SELECT level, COUNT(*) AS student_count
FROM stureg
GROUP BY level
ORDER BY level;
```

## 3. Sessions & Semesters (academic_session, academic_semester)

List all academic sessions:
```sql
SELECT code, start_date, end_date, is_current
FROM academic_session
ORDER BY code DESC;
```

Get the current session:
```sql
SELECT code
FROM academic_session
WHERE is_current = 1
ORDER BY code DESC
LIMIT 1;
```

List semesters for a session:
```sql
SELECT session_code, semester, start_date, end_date, is_current, registration_open
FROM academic_semester
WHERE session_code = '2025/2026'
ORDER BY semester;
```

Get current semester:
```sql
SELECT session_code, semester
FROM academic_semester
WHERE is_current = 1
LIMIT 1;
```

Check if registration is open for a session/semester:
```sql
SELECT registration_open
FROM academic_semester
WHERE session_code = '2025/2026' AND semester = 1;
```

## 4. Courses (course)

List all courses:
```sql
SELECT ccode, cname, cteacher, level, units, dept_code, semester, lecturer_tid, allocation_status
FROM course
ORDER BY level, ccode;
```

Courses by department:
```sql
SELECT ccode, cname, level, units, semester
FROM course
WHERE dept_code = 'CSC'
ORDER BY level, semester;
```

Courses by level:
```sql
SELECT ccode, cname, units, dept_code, semester
FROM course
WHERE level = 100
ORDER BY ccode;
```

Unallocated courses:
```sql
SELECT ccode, cname, dept_code
FROM course
WHERE allocation_status != 'approved' OR lecturer_tid IS NULL;
```

## 5. Departments & Faculties (department, faculty, programme)

List departments with their faculty:
```sql
SELECT d.dcode, d.dname, d.capacity, f.fname AS faculty
FROM department d
LEFT JOIN faculty f ON d.faculty_code = f.fcode
ORDER BY d.dcode;
```

List programmes:
```sql
SELECT p.pcode, p.pname, p.duration, f.fname AS faculty, d.dname AS department
FROM programme p
LEFT JOIN faculty f ON p.fcode = f.fcode
LEFT JOIN department d ON p.dcode = d.dcode
ORDER BY p.pcode;
```

## 6. Course Registrations (course_registration)

List pending registrations awaiting approval:
```sql
SELECT id, sid, ccode, session_code, semester, status, approved_by, registered_at
FROM course_registration
WHERE status = 'pending'
ORDER BY registered_at;
```

Registrations for a student:
```sql
SELECT cr.id, cr.ccode, c.cname, cr.session_code, cr.semester, cr.status, cr.units
FROM course_registration cr
JOIN course c ON cr.ccode = c.ccode
WHERE cr.sid = 'STU001'
ORDER BY cr.session_code, cr.semester;
```

Count registrations per course:
```sql
SELECT c.ccode, c.cname, COUNT(cr.id) AS registered_count
FROM course c
LEFT JOIN course_registration cr ON c.ccode = cr.ccode
GROUP BY c.ccode, c.cname
ORDER BY registered_count DESC;
```

## 7. Results (result)

List all results for a student:
```sql
SELECT r.ccode, c.cname, r.session_code, r.semester, r.ca_score, r.exam_score,
       r.total, r.grade, r.grade_point, r.status
FROM result r
JOIN course c ON r.ccode = c.ccode
WHERE r.sid = 'STU001'
ORDER BY r.session_code, r.semester, r.ccode;
```

Results awaiting publication (draft):
```sql
SELECT r.id, r.sid, r.ccode, c.cname, r.session_code, r.semester, r.total, r.grade, r.status
FROM result r
JOIN course c ON r.ccode = c.ccode
WHERE r.status = 'draft'
ORDER BY r.submitted_at;
```

Published results per session/semester:
```sql
SELECT r.sid, st.sname, r.ccode, c.cname, r.total, r.grade, r.grade_point
FROM result r
JOIN stureg st ON r.sid = st.sid
JOIN course c ON r.ccode = c.ccode
WHERE r.session_code = '2025/2026' AND r.semester = 1 AND r.status = 'published'
ORDER BY r.sid, r.ccode;
```

Compute a student's semester GPA (mirrors Results.semesterGPA):
```sql
SELECT ROUND(SUM(r.grade_point * r.units) / NULLIF(SUM(r.units), 0), 2) AS semester_gpa
FROM result r
WHERE r.sid = 'STU001'
  AND r.session_code = '2025/2026'
  AND r.semester = 1
  AND r.status = 'published';
```

Compute a student's CGPA (mirrors Results.cgpa):
```sql
SELECT ROUND(SUM(r.grade_point * r.units) / NULLIF(SUM(r.units), 0), 2) AS cgpa
FROM result r
WHERE r.sid = 'STU001'
  AND r.status = 'published';
```

## 8. Staff (staff)

List all staff:
```sql
SELECT tid, tname, qualification, department, dept_code, email, is_hod
FROM staff
ORDER BY department, tname;
```

List Heads of Department:
```sql
SELECT tid, tname, department, email
FROM staff
WHERE is_hod = 1;
```

Staff by department:
```sql
SELECT department, COUNT(*) AS staff_count
FROM staff
GROUP BY department
ORDER BY staff_count DESC;
```

## 9. Fees (fee, level_fee)

List fee payments:
```sql
SELECT id, sid, sname, amount, `date`, level, receipt_no, payment_method, recorded_by
FROM fee
ORDER BY `date` DESC;
```

Fee payments for a student:
```sql
SELECT id, amount, `date`, receipt_no, payment_method
FROM fee
WHERE sid = 'STU001'
ORDER BY `date` DESC;
```

Level fee structure:
```sql
SELECT level, amount, description
FROM level_fee
ORDER BY level;
```

## 10. Attendance (attendance)

Attendance for a student in a course:
```sql
SELECT class_date, status, recorded_by, recorded_at
FROM attendance
WHERE sid = 'STU001' AND ccode = 'CSC101'
ORDER BY class_date;
```

Attendance summary per course:
```sql
SELECT ccode, class_date,
       SUM(CASE WHEN status = 'present' THEN 1 ELSE 0 END) AS present,
       SUM(CASE WHEN status = 'absent' THEN 1 ELSE 0 END) AS absent
FROM attendance
GROUP BY ccode, class_date
ORDER BY ccode, class_date;
```

## 11. Announcements (announcement)

List all announcements:
```sql
SELECT id, title, body, audience_type, audience_value, created_by, created_at
FROM announcement
ORDER BY created_at DESC;
```

Announcements for all users:
```sql
SELECT title, body, created_at
FROM announcement
WHERE audience_type = 'all'
ORDER BY created_at DESC;
```

## 12. Audit Log (audit_log)

Recent audit entries:
```sql
SELECT id, actor, role, action, entity, entity_id, details, created_at
FROM audit_log
ORDER BY created_at DESC
LIMIT 100;
```

Audit by actor:
```sql
SELECT action, entity, entity_id, created_at
FROM audit_log
WHERE actor = 'admin'
ORDER BY created_at DESC;
```

## 13. Useful Admin Summary Queries

Dashboard counts:
```sql
SELECT
  (SELECT COUNT(*) FROM stureg WHERE status='active') AS active_students,
  (SELECT COUNT(*) FROM staff) AS staff_count,
  (SELECT COUNT(*) FROM course) AS total_courses,
  (SELECT COUNT(*) FROM course_registration WHERE status='pending') AS pending_registrations,
  (SELECT COUNT(*) FROM result WHERE status='draft') AS draft_results;
```

Students with CGPA below a threshold:
```sql
SELECT sid, sname, dept, level, cgpa
FROM stureg
WHERE cgpa < 1.0 AND status = 'active'
ORDER BY cgpa;
```

---

### Connection Info
- Database name: `university`
- Default admin account: `admin` / `admin` (password upgraded to BCrypt on first login)
