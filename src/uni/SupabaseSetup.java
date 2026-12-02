package uni;

import java.sql.Connection;
import java.sql.Statement;

/**
 * Sets up the database schema and seeds minimal demo data for Supabase
 * (PostgreSQL). Keeps the database ready so the app can start without manual
 * setup. Runs independently of the MySQL {@link DbSetup} schema.
 */
public final class SupabaseSetup {

    private SupabaseSetup() {
    }

    public static void ensureSchema() {
        try (Connection conn = DBConnection.getConnection();
                Statement st = conn.createStatement()) {

            // Core tables (PostgreSQL syntax)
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
                    + "is_hod BOOLEAN NOT NULL DEFAULT FALSE)");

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
                    + "is_current BOOLEAN NOT NULL DEFAULT FALSE)");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS academic_semester ("
                    + "session_code VARCHAR(30) NOT NULL, "
                    + "semester SMALLINT NOT NULL, "
                    + "start_date VARCHAR(20) NULL, "
                    + "end_date VARCHAR(20) NULL, "
                    + "is_current BOOLEAN NOT NULL DEFAULT FALSE, "
                    + "registration_open BOOLEAN NOT NULL DEFAULT TRUE, "
                    + "PRIMARY KEY (session_code, semester))");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS course ("
                    + "ccode VARCHAR(30) NOT NULL PRIMARY KEY, "
                    + "cname VARCHAR(100) NOT NULL, "
                    + "cteacher VARCHAR(100) NOT NULL, "
                    + "level INT NOT NULL DEFAULT 100, "
                    + "units INT NOT NULL DEFAULT 0, "
                    + "dept_code VARCHAR(20) NULL, "
                    + "semester SMALLINT NOT NULL DEFAULT 1, "
                    + "lecturer_tid VARCHAR(30) NULL, "
                    + "allocation_status VARCHAR(20) NOT NULL DEFAULT 'approved')");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS course_registration ("
                    + "id SERIAL PRIMARY KEY, "
                    + "sid VARCHAR(30) NOT NULL, "
                    + "ccode VARCHAR(30) NOT NULL, "
                    + "session_code VARCHAR(30) NOT NULL, "
                    + "semester SMALLINT NOT NULL, "
                    + "level INT NULL, "
                    + "units INT NOT NULL DEFAULT 0, "
                    + "status VARCHAR(20) NOT NULL DEFAULT 'pending', "
                    + "approved_by VARCHAR(50) NULL, "
                    + "approved_at VARCHAR(30) NULL, "
                    + "registered_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, "
                    + "UNIQUE (sid, ccode, session_code, semester))");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS result ("
                    + "id SERIAL PRIMARY KEY, "
                    + "sid VARCHAR(30) NOT NULL, "
                    + "ccode VARCHAR(30) NOT NULL, "
                    + "session_code VARCHAR(30) NOT NULL, "
                    + "semester SMALLINT NOT NULL, "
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
                    + "UNIQUE (sid, ccode, session_code, semester))");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS fee ("
                    + "id SERIAL PRIMARY KEY, "
                    + "sid VARCHAR(30) NOT NULL, "
                    + "sname VARCHAR(100) NOT NULL, "
                    + "amount VARCHAR(30) NOT NULL, "
                    + "\"date\" VARCHAR(30) NOT NULL, "
                    + "level INT NULL, "
                    + "receipt_no VARCHAR(30) NULL, "
                    + "payment_method VARCHAR(30) NULL, "
                    + "recorded_by VARCHAR(50) NULL)");
            st.executeUpdate("CREATE INDEX IF NOT EXISTS idx_fee_sid ON fee (sid)");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS level_fee ("
                    + "level INT NOT NULL PRIMARY KEY, "
                    + "amount DECIMAL(10,2) NOT NULL DEFAULT 0.00, "
                    + "description VARCHAR(120) NULL)");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS attendance ("
                    + "id SERIAL PRIMARY KEY, "
                    + "sid VARCHAR(30) NOT NULL, "
                    + "ccode VARCHAR(30) NOT NULL, "
                    + "session_code VARCHAR(30) NOT NULL, "
                    + "semester SMALLINT NOT NULL, "
                    + "class_date VARCHAR(20) NOT NULL, "
                    + "status VARCHAR(10) NOT NULL DEFAULT 'present', "
                    + "recorded_by VARCHAR(50) NULL, "
                    + "recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, "
                    + "UNIQUE (sid, ccode, session_code, semester, class_date))");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS announcement ("
                    + "id SERIAL PRIMARY KEY, "
                    + "title VARCHAR(150) NOT NULL, "
                    + "body TEXT NOT NULL, "
                    + "audience_type VARCHAR(20) NOT NULL DEFAULT 'all', "
                    + "audience_value VARCHAR(50) NULL, "
                    + "created_by VARCHAR(50) NULL, "
                    + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS audit_log ("
                    + "id SERIAL PRIMARY KEY, "
                    + "actor VARCHAR(50) NULL, "
                    + "role VARCHAR(20) NULL, "
                    + "action VARCHAR(60) NOT NULL, "
                    + "entity VARCHAR(60) NULL, "
                    + "entity_id VARCHAR(60) NULL, "
                    + "details VARCHAR(500) NULL, "
                    + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)");

            // Demo admin account
            st.executeUpdate("INSERT INTO login (username, password, email, role) "
                    + "VALUES ('admin', 'admin', 'admin@ums.local', 'admin') "
                    + "ON CONFLICT (username) DO NOTHING");

            // Demo staff
            st.executeUpdate("INSERT INTO staff (tid, tname, qualification, dateofjoining, "
                    + "department, dept_code, email, is_hod) VALUES "
                    + "('LEC001', 'Dr. Adewale Johnson', 'Ph.D. Computer Science', '2018-09-01', "
                    + "'Computer Science', 'CSC', 'a.johnson@ums.local', FALSE) "
                    + "ON CONFLICT (tid) DO NOTHING");
            st.executeUpdate("INSERT INTO staff (tid, tname, qualification, dateofjoining, "
                    + "department, dept_code, email, is_hod) VALUES "
                    + "('LEC002', 'Prof. Ngozi Okafor', 'Ph.D. Computer Science', '2012-09-01', "
                    + "'Computer Science', 'CSC', 'n.okafor@ums.local', TRUE) "
                    + "ON CONFLICT (tid) DO NOTHING");

            // Demo students
            st.executeUpdate("INSERT INTO stureg (sid, sname, dob, dept, email, level, dept_code, status) "
                    + "VALUES ('MAT20260003', 'Ada Obi', '2005-03-14', 'Computer Science', "
                    + "'ada.obi@ums.local', 100, 'CSC', 'active') "
                    + "ON CONFLICT (sid) DO NOTHING");
            st.executeUpdate("INSERT INTO stureg (sid, sname, dob, dept, email, level, dept_code, status) "
                    + "VALUES ('MAT20260004', 'Bola Adeyemi', '2004-07-22', 'Computer Science', "
                    + "'bola.adeyemi@ums.local', 200, 'CSC', 'active') "
                    + "ON CONFLICT (sid) DO NOTHING");

            // Demo lecturer and HOD accounts
            st.executeUpdate("INSERT INTO login (username, password, email, role, linked_id, dept_code) "
                    + "VALUES ('lecturer', 'lecturer', 'lecturer@ums.local', 'lecturer', 'LEC001', 'CSC') "
                    + "ON CONFLICT (username) DO NOTHING");
            st.executeUpdate("INSERT INTO login (username, password, email, role, linked_id, dept_code) "
                    + "VALUES ('hod', 'hod', 'hod@ums.local', 'hod', 'LEC002', 'CSC') "
                    + "ON CONFLICT (username) DO NOTHING");
            st.executeUpdate("INSERT INTO login (username, password, email, role) "
                    + "VALUES ('bursar', 'bursar', 'bursar@ums.local', 'bursar') "
                    + "ON CONFLICT (username) DO NOTHING");

            // Demo student accounts
            st.executeUpdate("INSERT INTO login (username, password, email, role, linked_id, dept_code) "
                    + "VALUES ('MAT20260003', 'student123', 'ada.obi@ums.local', 'student', 'MAT20260003', 'CSC') "
                    + "ON CONFLICT (username) DO NOTHING");
            st.executeUpdate("INSERT INTO login (username, password, email, role, linked_id, dept_code) "
                    + "VALUES ('MAT20260004', 'student123', 'bola.adeyemi@ums.local', 'student', 'MAT20260004', 'CSC') "
                    + "ON CONFLICT (username) DO NOTHING");

            // Academic session and semester (current)
            st.executeUpdate("INSERT INTO academic_session (code, start_date, end_date, is_current) "
                    + "VALUES ('2025/2026', '2025-09-01', '2026-08-31', TRUE) "
                    + "ON CONFLICT (code) DO NOTHING");
            st.executeUpdate("INSERT INTO academic_semester "
                    + "(session_code, semester, start_date, end_date, is_current, registration_open) "
                    + "VALUES ('2025/2026', 1, '2025-09-01', '2026-01-31', TRUE, TRUE) "
                    + "ON CONFLICT (session_code, semester) DO NOTHING");
            st.executeUpdate("INSERT INTO academic_semester "
                    + "(session_code, semester, start_date, end_date, is_current, registration_open) "
                    + "VALUES ('2025/2026', 2, '2026-02-01', '2026-08-31', FALSE, TRUE) "
                    + "ON CONFLICT (session_code, semester) DO NOTHING");

            // Level fees
            st.executeUpdate("INSERT INTO level_fee (level, amount, description) VALUES (100, 75000.00, '100 Level fees') "
                    + "ON CONFLICT (level) DO NOTHING");
            st.executeUpdate("INSERT INTO level_fee (level, amount, description) VALUES (200, 80000.00, '200 Level fees') "
                    + "ON CONFLICT (level) DO NOTHING");
            st.executeUpdate("INSERT INTO level_fee (level, amount, description) VALUES (300, 85000.00, '300 Level fees') "
                    + "ON CONFLICT (level) DO NOTHING");
            st.executeUpdate("INSERT INTO level_fee (level, amount, description) VALUES (400, 90000.00, '400 Level fees') "
                    + "ON CONFLICT (level) DO NOTHING");

            // Demo courses
            st.executeUpdate("INSERT INTO course (ccode, cname, cteacher, level, units, dept_code, semester, lecturer_tid) "
                    + "VALUES ('CSC 101', 'Introduction to Computing', 'Dr. Adewale Johnson', 100, 2, 'CSC', 1, 'LEC001') "
                    + "ON CONFLICT (ccode) DO NOTHING");
            st.executeUpdate("INSERT INTO course (ccode, cname, cteacher, level, units, dept_code, semester, lecturer_tid) "
                    + "VALUES ('MTS 105', 'Mathematics for Non-Major I', 'Prof. Ngozi Okafor', 100, 3, 'MTS', 1, 'LEC002') "
                    + "ON CONFLICT (ccode) DO NOTHING");

            System.out.println("Supabase (PostgreSQL) schema ready.");

        } catch (Exception e) {
            System.err.println("Supabase setup failed: " + e.getMessage());
        }
    }
}
