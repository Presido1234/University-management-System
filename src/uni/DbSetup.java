package uni;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;

/**
 * Sets up the database schema and seeds minimal demo data on first run.
 * Keeps the database ready so the app can start without manual setup.
 */
public final class DbSetup {

    private DbSetup() {
    }

    public static void ensureSchema() {
        try (Connection conn = DBConnection.getConnection();
                Statement st = conn.createStatement()) {

            // Core tables
            st.executeUpdate("CREATE TABLE IF NOT EXISTS login ("
                    + "username VARCHAR(50) NOT NULL PRIMARY KEY, "
                    + "password VARCHAR(100) NOT NULL, "
                    + "email VARCHAR(120) NULL UNIQUE, "
                    + "role VARCHAR(20) NOT NULL DEFAULT 'student', "
                    + "linked_id VARCHAR(30) NULL, "
                    + "dept_code VARCHAR(30) NULL)");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS staff ("
                    + "tid VARCHAR(30) NOT NULL PRIMARY KEY, "
                    + "tname VARCHAR(100) NOT NULL, "
                    + "qualification VARCHAR(100) NOT NULL, "
                    + "dateofjoining VARCHAR(30) NOT NULL, "
                    + "department VARCHAR(100) NOT NULL, "
                    + "dept_code VARCHAR(30) NULL, "
                    + "email VARCHAR(120) NULL, "
                    + "is_hod TINYINT(1) NOT NULL DEFAULT 0)");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS stureg ("
                    + "sid VARCHAR(30) NOT NULL PRIMARY KEY, "
                    + "sname VARCHAR(100) NOT NULL, "
                    + "dob VARCHAR(30) NOT NULL, "
                    + "dept VARCHAR(100) NOT NULL, "
                    + "email VARCHAR(120) NULL UNIQUE, "
                    + "level INT NOT NULL DEFAULT 100, "
                    + "cgpa DECIMAL(3,2) NOT NULL DEFAULT 0.00, "
                    + "dept_code VARCHAR(20) NULL, "
                    + "status VARCHAR(20) NOT NULL DEFAULT 'active')");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS faculty ("
                    + "fcode VARCHAR(20) NOT NULL PRIMARY KEY, "
                    + "fname VARCHAR(120) NOT NULL)");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS department ("
                    + "dcode VARCHAR(30) NOT NULL PRIMARY KEY, "
                    + "dname VARCHAR(100) NOT NULL, "
                    + "capacity INT NOT NULL DEFAULT 100, "
                    + "faculty_code VARCHAR(20) NULL)");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS programme ("
                    + "pcode VARCHAR(30) NOT NULL PRIMARY KEY, "
                    + "pname VARCHAR(150) NOT NULL, "
                    + "fcode VARCHAR(20) NULL, "
                    + "dcode VARCHAR(30) NULL, "
                    + "duration INT NOT NULL DEFAULT 4)");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS academic_session ("
                    + "code VARCHAR(30) NOT NULL PRIMARY KEY, "
                    + "start_date VARCHAR(20) NULL, "
                    + "end_date VARCHAR(20) NULL, "
                    + "is_current TINYINT(1) NOT NULL DEFAULT 0)");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS academic_semester ("
                    + "session_code VARCHAR(30) NOT NULL, "
                    + "semester TINYINT NOT NULL, "
                    + "start_date VARCHAR(20) NULL, "
                    + "end_date VARCHAR(20) NULL, "
                    + "is_current TINYINT(1) NOT NULL DEFAULT 0, "
                    + "registration_open TINYINT(1) NOT NULL DEFAULT 1, "
                    + "PRIMARY KEY (session_code, semester))");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS course ("
                    + "ccode VARCHAR(30) NOT NULL PRIMARY KEY, "
                    + "cname VARCHAR(100) NOT NULL, "
                    + "cteacher VARCHAR(100) NOT NULL, "
                    + "level INT NOT NULL DEFAULT 100, "
                    + "units INT NOT NULL DEFAULT 0, "
                    + "dept_code VARCHAR(20) NULL, "
                    + "semester TINYINT NOT NULL DEFAULT 1, "
                    + "lecturer_tid VARCHAR(30) NULL, "
                    + "allocation_status VARCHAR(20) NOT NULL DEFAULT 'approved')");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS course_registration ("
                    + "id INT NOT NULL AUTO_INCREMENT PRIMARY KEY, "
                    + "sid VARCHAR(30) NOT NULL, "
                    + "ccode VARCHAR(30) NOT NULL, "
                    + "session_code VARCHAR(30) NOT NULL, "
                    + "semester TINYINT NOT NULL, "
                    + "level INT NULL, "
                    + "units INT NOT NULL DEFAULT 0, "
                    + "status VARCHAR(20) NOT NULL DEFAULT 'pending', "
                    + "approved_by VARCHAR(50) NULL, "
                    + "approved_at VARCHAR(30) NULL, "
                    + "registered_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, "
                    + "UNIQUE KEY uq_registration (sid, ccode, session_code, semester))");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS result ("
                    + "id INT NOT NULL AUTO_INCREMENT PRIMARY KEY, "
                    + "sid VARCHAR(30) NOT NULL, "
                    + "ccode VARCHAR(30) NOT NULL, "
                    + "session_code VARCHAR(30) NOT NULL, "
                    + "semester TINYINT NOT NULL, "
                    + "level INT NULL, "
                    + "units INT NOT NULL DEFAULT 0, "
                    + "ca_score DECIMAL(5,2) NOT NULL DEFAULT 0.00, "
                    + "exam_score DECIMAL(5,2) NOT NULL DEFAULT 0.00, "
                    + "total DECIMAL(5,2) NOT NULL DEFAULT 0.00, "
                    + "grade VARCHAR(2) NOT NULL DEFAULT 'F', "
                    + "grade_point DECIMAL(3,2) NOT NULL DEFAULT 0.00, "
                    + "status VARCHAR(20) NOT NULL DEFAULT 'draft', "
                    + "submitted_by VARCHAR(50) NULL, "
                    + "submitted_at VARCHAR(30) NULL, "
                    + "approved_by VARCHAR(50) NULL, "
                    + "approved_at VARCHAR(30) NULL, "
                    + "published_by VARCHAR(50) NULL, "
                    + "published_at VARCHAR(30) NULL, "
                    + "remarks VARCHAR(255) NULL, "
                    + "UNIQUE KEY uq_result (sid, ccode, session_code, semester))");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS fee ("
                    + "id INT NOT NULL AUTO_INCREMENT PRIMARY KEY, "
                    + "sid VARCHAR(30) NOT NULL, "
                    + "sname VARCHAR(100) NOT NULL, "
                    + "amount VARCHAR(30) NOT NULL, "
                    + "`date` VARCHAR(30) NOT NULL, "
                    + "level INT NULL, "
                    + "receipt_no VARCHAR(30) NULL, "
                    + "payment_method VARCHAR(30) NULL, "
                    + "recorded_by VARCHAR(50) NULL, "
                    + "INDEX idx_fee_sid (sid))");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS level_fee ("
                    + "level INT NOT NULL PRIMARY KEY, "
                    + "amount DECIMAL(10,2) NOT NULL DEFAULT 0.00, "
                    + "description VARCHAR(120) NULL)");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS attendance ("
                    + "id INT NOT NULL AUTO_INCREMENT PRIMARY KEY, "
                    + "sid VARCHAR(30) NOT NULL, "
                    + "ccode VARCHAR(30) NOT NULL, "
                    + "session_code VARCHAR(30) NOT NULL, "
                    + "semester TINYINT NOT NULL, "
                    + "class_date VARCHAR(20) NOT NULL, "
                    + "status VARCHAR(10) NOT NULL DEFAULT 'present', "
                    + "recorded_by VARCHAR(50) NULL, "
                    + "recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, "
                    + "UNIQUE KEY uq_attendance (sid, ccode, session_code, semester, class_date))");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS announcement ("
                    + "id INT NOT NULL AUTO_INCREMENT PRIMARY KEY, "
                    + "title VARCHAR(150) NOT NULL, "
                    + "body TEXT NOT NULL, "
                    + "audience_type VARCHAR(20) NOT NULL DEFAULT 'all', "
                    + "audience_value VARCHAR(50) NULL, "
                    + "created_by VARCHAR(50) NULL, "
                    + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS audit_log ("
                    + "id INT NOT NULL AUTO_INCREMENT PRIMARY KEY, "
                    + "actor VARCHAR(50) NULL, "
                    + "role VARCHAR(20) NULL, "
                    + "action VARCHAR(60) NOT NULL, "
                    + "entity VARCHAR(60) NULL, "
                    + "entity_id VARCHAR(60) NULL, "
                    + "details VARCHAR(500) NULL, "
                    + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)");

            // Demo admin account (password upgraded to BCrypt on first login)
            st.executeUpdate("INSERT IGNORE INTO login (username, password, email, role) "
                    + "VALUES ('admin', 'admin', 'admin@ums.local', 'admin')");

            // Demo staff
            st.executeUpdate("INSERT IGNORE INTO staff (tid, tname, qualification, dateofjoining, "
                    + "department, dept_code, email, is_hod) VALUES "
                    + "('LEC001', 'Dr. Adewale Johnson', 'Ph.D. Computer Science', '2018-09-01', "
                    + "'Computer Science', 'CSC', 'a.johnson@ums.local', 0)");
            st.executeUpdate("INSERT IGNORE INTO staff (tid, tname, qualification, dateofjoining, "
                    + "department, dept_code, email, is_hod) VALUES "
                    + "('LEC002', 'Prof. Ngozi Okafor', 'Ph.D. Computer Science', '2012-09-01', "
                    + "'Computer Science', 'CSC', 'n.okafor@ums.local', 1)");

            // Demo students
            st.executeUpdate("INSERT IGNORE INTO stureg (sid, sname, dob, dept, email, level, dept_code, status) "
                    + "VALUES ('MAT20260003', 'Ada Obi', '2005-03-14', 'Computer Science', "
                    + "'ada.obi@ums.local', 100, 'CSC', 'active')");
            st.executeUpdate("INSERT IGNORE INTO stureg (sid, sname, dob, dept, email, level, dept_code, status) "
                    + "VALUES ('MAT20260004', 'Bola Adeyemi', '2004-07-22', 'Computer Science', "
                    + "'bola.adeyemi@ums.local', 200, 'CSC', 'active')");

            // Demo lecturer and HOD accounts
            st.executeUpdate("INSERT IGNORE INTO login (username, password, email, role, linked_id, dept_code) "
                    + "VALUES ('lecturer', 'lecturer', 'lecturer@ums.local', 'lecturer', 'LEC001', 'CSC')");
            st.executeUpdate("INSERT IGNORE INTO login (username, password, email, role, linked_id, dept_code) "
                    + "VALUES ('hod', 'hod', 'hod@ums.local', 'hod', 'LEC002', 'CSC')");
            st.executeUpdate("INSERT IGNORE INTO login (username, password, email, role) "
                    + "VALUES ('bursar', 'bursar', 'bursar@ums.local', 'bursar')");

            // Demo student accounts
            st.executeUpdate("INSERT IGNORE INTO login (username, password, email, role, linked_id, dept_code) "
                    + "VALUES ('MAT20260003', 'student123', 'ada.obi@ums.local', 'student', 'MAT20260003', 'CSC')");
            st.executeUpdate("INSERT IGNORE INTO login (username, password, email, role, linked_id, dept_code) "
                    + "VALUES ('MAT20260004', 'student123', 'bola.adeyemi@ums.local', 'student', 'MAT20260004', 'CSC')");

            // Academic session and semester (current)
            st.executeUpdate("INSERT IGNORE INTO academic_session (code, start_date, end_date, is_current) "
                    + "VALUES ('2025/2026', '2025-09-01', '2026-08-31', 1)");
            st.executeUpdate("INSERT IGNORE INTO academic_semester "
                    + "(session_code, semester, start_date, end_date, is_current, registration_open) "
                    + "VALUES ('2025/2026', 1, '2025-09-01', '2026-01-31', 1, 1)");
            st.executeUpdate("INSERT IGNORE INTO academic_semester "
                    + "(session_code, semester, start_date, end_date, is_current, registration_open) "
                    + "VALUES ('2025/2026', 2, '2026-02-01', '2026-08-31', 0, 1)");

            // Level fees
            st.executeUpdate("INSERT IGNORE INTO level_fee (level, amount, description) VALUES (100, 75000.00, '100 Level fees')");
            st.executeUpdate("INSERT IGNORE INTO level_fee (level, amount, description) VALUES (200, 80000.00, '200 Level fees')");
            st.executeUpdate("INSERT IGNORE INTO level_fee (level, amount, description) VALUES (300, 85000.00, '300 Level fees')");
            st.executeUpdate("INSERT IGNORE INTO level_fee (level, amount, description) VALUES (400, 90000.00, '400 Level fees')");

            // Demo courses
            st.executeUpdate("INSERT IGNORE INTO course (ccode, cname, cteacher, level, units, dept_code, semester, lecturer_tid) "
                    + "VALUES ('CSC 101', 'Introduction to Computing', 'Dr. Adewale Johnson', 100, 2, 'CSC', 1, 'LEC001')");
            st.executeUpdate("INSERT IGNORE INTO course (ccode, cname, cteacher, level, units, dept_code, semester, lecturer_tid) "
                    + "VALUES ('MTS 105', 'Mathematics for Non-Major I', 'Prof. Ngozi Okafor', 100, 3, 'MTS', 1, 'LEC002')");

            System.out.println("Database schema ready.");

        } catch (Exception e) {
            System.err.println("Database setup failed: " + e.getMessage());
        }
    }
}
