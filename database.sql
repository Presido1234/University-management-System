CREATE DATABASE IF NOT EXISTS university;
USE university;

CREATE TABLE IF NOT EXISTS login (
    username VARCHAR(50) NOT NULL PRIMARY KEY,
    password VARCHAR(100) NOT NULL,
    email VARCHAR(120) NULL UNIQUE,
    role VARCHAR(20) NOT NULL DEFAULT 'student',
    linked_id VARCHAR(30) NULL,
    dept_code VARCHAR(30) NULL
);

CREATE TABLE IF NOT EXISTS course (
    ccode VARCHAR(30) NOT NULL PRIMARY KEY,
    cname VARCHAR(100) NOT NULL,
    cteacher VARCHAR(100) NOT NULL,
    level INT NOT NULL DEFAULT 100,
    units INT NOT NULL DEFAULT 0,
    dept_code VARCHAR(20) NULL,
    semester TINYINT NOT NULL DEFAULT 1,
    lecturer_tid VARCHAR(30) NULL,
    allocation_status VARCHAR(20) NOT NULL DEFAULT 'approved',
    INDEX idx_course_level_dept (level, dept_code, semester),
    INDEX idx_course_lecturer (lecturer_tid)
);

CREATE TABLE IF NOT EXISTS faculty (
    fcode VARCHAR(20) NOT NULL PRIMARY KEY,
    fname VARCHAR(120) NOT NULL
);

CREATE TABLE IF NOT EXISTS department (
    dcode VARCHAR(30) NOT NULL PRIMARY KEY,
    dname VARCHAR(100) NOT NULL,
    capacity INT NOT NULL,
    faculty_code VARCHAR(20) NULL,
    INDEX idx_department_faculty (faculty_code)
);

CREATE TABLE IF NOT EXISTS programme (
    pcode VARCHAR(30) NOT NULL PRIMARY KEY,
    pname VARCHAR(150) NOT NULL,
    fcode VARCHAR(20) NULL,
    dcode VARCHAR(30) NULL,
    duration INT NOT NULL DEFAULT 4,
    INDEX idx_programme_faculty (fcode),
    INDEX idx_programme_department (dcode)
);

CREATE TABLE IF NOT EXISTS academic_session (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    start_date VARCHAR(20) NULL,
    end_date VARCHAR(20) NULL,
    is_current TINYINT(1) NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS academic_semester (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    session_code VARCHAR(30) NOT NULL,
    semester TINYINT NOT NULL,
    start_date VARCHAR(20) NULL,
    end_date VARCHAR(20) NULL,
    is_current TINYINT(1) NOT NULL DEFAULT 0,
    registration_open TINYINT(1) NOT NULL DEFAULT 1,
    UNIQUE KEY uq_session_semester (session_code, semester),
    INDEX idx_semester_session (session_code)
);

CREATE TABLE IF NOT EXISTS course_registration (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    sid VARCHAR(30) NOT NULL,
    ccode VARCHAR(30) NOT NULL,
    session_code VARCHAR(30) NOT NULL,
    semester TINYINT NOT NULL,
    level INT NULL,
    units INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'pending',
    approved_by VARCHAR(50) NULL,
    approved_at VARCHAR(30) NULL,
    registered_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_registration (sid, ccode, session_code, semester),
    INDEX idx_reg_sid_session (sid, session_code, semester),
    INDEX idx_reg_course (ccode),
    INDEX idx_reg_status (status)
);

CREATE TABLE IF NOT EXISTS result (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    sid VARCHAR(30) NOT NULL,
    ccode VARCHAR(30) NOT NULL,
    session_code VARCHAR(30) NOT NULL,
    semester TINYINT NOT NULL,
    level INT NULL,
    units INT NOT NULL DEFAULT 0,
    ca_score DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    exam_score DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    total DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    grade VARCHAR(2) NOT NULL DEFAULT 'F',
    grade_point DECIMAL(3,2) NOT NULL DEFAULT 0.00,
    status VARCHAR(20) NOT NULL DEFAULT 'draft',
    submitted_by VARCHAR(50) NULL,
    submitted_at VARCHAR(30) NULL,
    approved_by VARCHAR(50) NULL,
    approved_at VARCHAR(30) NULL,
    published_by VARCHAR(50) NULL,
    published_at VARCHAR(30) NULL,
    remarks VARCHAR(255) NULL,
    UNIQUE KEY uq_result (sid, ccode, session_code, semester),
    INDEX idx_result_sid (sid),
    INDEX idx_result_session (session_code, semester),
    INDEX idx_result_status (status)
);

CREATE TABLE IF NOT EXISTS attendance (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    sid VARCHAR(30) NOT NULL,
    ccode VARCHAR(30) NOT NULL,
    session_code VARCHAR(30) NOT NULL,
    semester TINYINT NOT NULL,
    class_date VARCHAR(20) NOT NULL,
    status VARCHAR(10) NOT NULL DEFAULT 'present',
    recorded_by VARCHAR(50) NULL,
    recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_attendance (sid, ccode, session_code, semester, class_date),
    INDEX idx_attendance_course (ccode, session_code, semester, class_date),
    INDEX idx_attendance_sid (sid)
);

CREATE TABLE IF NOT EXISTS announcement (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(150) NOT NULL,
    body TEXT NOT NULL,
    audience_type VARCHAR(20) NOT NULL DEFAULT 'all',
    audience_value VARCHAR(50) NULL,
    created_by VARCHAR(50) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_announcement_audience (audience_type, audience_value)
);

CREATE TABLE IF NOT EXISTS audit_log (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    actor VARCHAR(50) NULL,
    role VARCHAR(20) NULL,
    action VARCHAR(60) NOT NULL,
    entity VARCHAR(60) NULL,
    entity_id VARCHAR(60) NULL,
    details VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_audit_created (created_at),
    INDEX idx_audit_entity (entity, entity_id)
);

CREATE TABLE IF NOT EXISTS staff (
    tid VARCHAR(30) NOT NULL PRIMARY KEY,
    tname VARCHAR(100) NOT NULL,
    qualification VARCHAR(100) NOT NULL,
    dateofjoining VARCHAR(30) NOT NULL,
    department VARCHAR(100) NOT NULL,
    dept_code VARCHAR(30) NULL,
    email VARCHAR(120) NULL,
    is_hod TINYINT(1) NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS stureg (
    sid VARCHAR(30) NOT NULL PRIMARY KEY,
    sname VARCHAR(100) NOT NULL,
    dob VARCHAR(30) NOT NULL,
    dept VARCHAR(100) NOT NULL,
    email VARCHAR(120) NULL UNIQUE,
    level INT NOT NULL DEFAULT 100,
    cgpa DECIMAL(3,2) NOT NULL DEFAULT 0.00,
    dept_code VARCHAR(20) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'active'
);

CREATE TABLE IF NOT EXISTS fee (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    sid VARCHAR(30) NOT NULL,
    sname VARCHAR(100) NOT NULL,
    amount VARCHAR(30) NOT NULL,
    `date` VARCHAR(30) NOT NULL,
    level INT NULL,
    receipt_no VARCHAR(30) NULL,
    payment_method VARCHAR(30) NULL,
    recorded_by VARCHAR(50) NULL,
    INDEX idx_fee_sid (sid)
);

CREATE TABLE IF NOT EXISTS level_fee (
    level INT NOT NULL PRIMARY KEY,
    amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    description VARCHAR(120) NULL
);

CREATE TABLE IF NOT EXISTS app_meta (
    k VARCHAR(50) NOT NULL PRIMARY KEY,
    v VARCHAR(100) NULL
);

INSERT IGNORE INTO faculty (fcode, fname) VALUES
    ('SCI', 'Faculty of Science'),
    ('AGRI', 'Faculty of Agriculture'),
    ('ENV', 'Faculty of Environmental Sciences'),
    ('MGMT', 'Faculty of Management Sciences'),
    ('VET', 'Faculty of Veterinary Medicine'),
    ('GEN', 'General Studies Unit');

INSERT IGNORE INTO department (dcode, dname, capacity) VALUES
    ('CSC', 'Computer Science', 150),
    ('CHM', 'Chemistry', 150),
    ('BIO', 'Biological Sciences', 150),
    ('MTS', 'Mathematics', 150),
    ('PHS', 'Physics', 150),
    ('AEM', 'Agricultural Economics', 150),
    ('EMT', 'Environmental Management', 150),
    ('PCP', 'Crop Production', 150),
    ('BCH', 'Biochemistry', 150),
    ('APH', 'Animal Production', 150),
    ('ANP', 'Animal Physiology', 150),
    ('ETS', 'Entrepreneurship', 150),
    ('STS', 'Statistics', 150),
    ('SOS', 'Soil Science', 150),
    ('FWM', 'Forestry and Wildlife', 150),
    ('FST', 'Food Science', 150),
    ('AFP', 'Aquaculture and Fisheries', 150),
    ('HRT', 'Horticulture', 150),
    ('VET', 'Veterinary Medicine', 150),
    ('GNS', 'General Studies', 150);

UPDATE department SET faculty_code =
    CASE
        WHEN dcode IN ('CSC', 'CHM', 'BIO', 'MTS', 'PHS', 'BCH', 'STS') THEN 'SCI'
        WHEN dcode IN ('AEM', 'ETS') THEN 'MGMT'
        WHEN dcode IN ('EMT', 'FWM') THEN 'ENV'
        WHEN dcode IN ('PCP', 'APH', 'ANP', 'SOS', 'FST', 'AFP', 'HRT') THEN 'AGRI'
        WHEN dcode = 'VET' THEN 'VET'
        WHEN dcode = 'GNS' THEN 'GEN'
        ELSE faculty_code
    END
WHERE faculty_code IS NULL;

INSERT IGNORE INTO programme (pcode, pname, fcode, dcode, duration) VALUES
    ('CSC-BSC', 'B.Sc. Computer Science', 'SCI', 'CSC', 4),
    ('CHM-BSC', 'B.Sc. Chemistry', 'SCI', 'CHM', 4),
    ('BIO-BSC', 'B.Sc. Biology', 'SCI', 'BIO', 4),
    ('MTS-BSC', 'B.Sc. Mathematics', 'SCI', 'MTS', 4),
    ('PHS-BSC', 'B.Sc. Physics', 'SCI', 'PHS', 4),
    ('STS-BSC', 'B.Sc. Statistics', 'SCI', 'STS', 4),
    ('BCH-BSC', 'B.Sc. Biochemistry', 'SCI', 'BCH', 4),
    ('AEM-BAGRIC', 'B.Agric. Agricultural Economics', 'MGMT', 'AEM', 5),
    ('ETS-BSC', 'B.Sc. Entrepreneurship', 'MGMT', 'ETS', 4),
    ('EMT-BSC', 'B.Sc. Environmental Management', 'ENV', 'EMT', 4),
    ('FWM-BSC', 'B.Sc. Forestry and Wildlife Management', 'ENV', 'FWM', 4),
    ('PCP-BAGRIC', 'B.Agric. Crop Production', 'AGRI', 'PCP', 5),
    ('APH-BAGRIC', 'B.Agric. Animal Production', 'AGRI', 'APH', 5),
    ('ANP-BSC', 'B.Sc. Animal Physiology', 'AGRI', 'ANP', 4),
    ('SOS-BAGRIC', 'B.Agric. Soil Science', 'AGRI', 'SOS', 5),
    ('FST-BSC', 'B.Sc. Food Science', 'AGRI', 'FST', 4),
    ('AFP-BFISH', 'B.Fisheries and Aquaculture', 'AGRI', 'AFP', 5),
    ('HRT-BAGRIC', 'B.Agric. Horticulture', 'AGRI', 'HRT', 5),
    ('VET-DVM', 'Doctor of Veterinary Medicine (DVM)', 'VET', 'VET', 6),
    ('GNS-CERT', 'General Studies Programme', 'GEN', 'GNS', 1);

INSERT IGNORE INTO academic_session (code, start_date, end_date, is_current) VALUES
    ('2024/2025', '2024-09-01', '2025-08-31', 0),
    ('2025/2026', '2025-09-01', '2026-08-31', 1);

INSERT IGNORE INTO academic_semester (session_code, semester, start_date, end_date, is_current, registration_open) VALUES
    ('2024/2025', 1, '2024-09-01', '2025-01-31', 0, 0),
    ('2024/2025', 2, '2025-02-01', '2025-08-31', 0, 0),
    ('2025/2026', 1, '2025-09-01', '2026-01-31', 1, 1),
    ('2025/2026', 2, '2026-02-01', '2026-08-31', 0, 1);

-- Demo accounts. Passwords are upgraded to BCrypt automatically on first login.
INSERT IGNORE INTO login (username, password, email, role, linked_id, dept_code) VALUES
    ('admin', 'admin', 'admin@ums.local', 'admin', NULL, NULL),
    ('lecturer', 'lecturer', 'lecturer@ums.local', 'lecturer', 'LEC001', 'CSC'),
    ('hod', 'hod', 'hod@ums.local', 'hod', 'LEC002', 'CSC'),
    ('bursar', 'bursar', 'bursar@ums.local', 'bursar', NULL, NULL);

INSERT IGNORE INTO staff (tid, tname, qualification, dateofjoining, department, dept_code, email, is_hod) VALUES
    ('LEC001', 'Dr. Adewale Johnson', 'Ph.D. Computer Science', '2018-09-01', 'Computer Science', 'CSC', 'a.johnson@ums.local', 0),
    ('LEC002', 'Prof. Ngozi Okafor', 'Ph.D. Computer Science', '2012-09-01', 'Computer Science', 'CSC', 'n.okafor@ums.local', 1);

INSERT IGNORE INTO level_fee (level, amount, description) VALUES
    (100, 75000.00,  '100 Level fees'),
    (200, 80000.00,  '200 Level fees'),
    (300, 85000.00,  '300 Level fees'),
    (400, 90000.00,  '400 Level fees'),
    (500, 95000.00,  '500 Level fees'),
    (600, 120000.00, '600 Level (clinical/professional) fees');

-- The FUNAAB-style course catalogue for levels 100-600 is seeded automatically
-- by DbSetup.seedCourses() when the application starts.
