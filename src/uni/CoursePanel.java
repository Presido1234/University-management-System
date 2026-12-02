package uni;

import java.awt.Font;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class CoursePanel extends ModulePanel {

    private static final String[] COLUMNS = {"Course Code", "Course Name", "Level", "Department",
        "Semester", "Units", "Course Teacher", "Dept Code"};

    private static final String BASE_SELECT = "SELECT c.ccode, c.cname, c.level, c.dept_code, "
            + "COALESCE(d.dname, c.dept_code, '-') AS dept_name, c.semester, c.units, c.cteacher "
            + "FROM course c LEFT JOIN department d ON d.dcode = c.dept_code ";

    private final JComboBox<String> semesterFilter = UiFactory.semesterCombo();
    private final JLabel scopeLabel = new JLabel();

    public CoursePanel() {
        super("Courses", Session.isAdmin()
                ? "Course catalogue by level and semester. Administrators manage all courses."
                : "Courses for your level and department, grouped by semester.",
                COLUMNS, "courses");

        if (table.getColumnCount() > 7) {
            table.removeColumn(table.getColumnModel().getColumn(7));
        }

        semesterFilter.setSelectedIndex(AcademicCalendar.currentSemester() == 2 ? 2 : 1);

        if (!admin) {
            scopeLabel.setFont(UiTheme.font(Font.PLAIN, 12f));
            scopeLabel.setForeground(UiTheme.MUTED);
            actions.add(scopeLabel, 0);
        }
        JLabel semesterLabel = new JLabel("Semester:");
        semesterLabel.setFont(UiTheme.font(Font.PLAIN, 12f));
        semesterLabel.setForeground(UiTheme.MUTED);
        actions.add(semesterLabel, admin ? 0 : 1);
        actions.add(semesterFilter, admin ? 1 : 2);
        semesterFilter.addActionListener(e -> refresh());

        if (admin) {
            action("Add Course", false, e -> addCourse());
            action("Edit", false, e -> editCourse());
            action("Assign Lecturer", false, e -> assignLecturer());
            action("Delete", true, e -> deleteCourse());
        }
        refresh();
    }

    @Override
    protected void load() {
        int semester = UiFactory.selectedSemester(semesterFilter);
        if (admin || Session.isTeaching()) {
            loadAdmin(semester);
        } else {
            loadStudent(semester);
        }
    }

    private void loadAdmin(int semester) {
        String sql = BASE_SELECT + "WHERE (? = 0 OR c.semester = ?) "
                + "ORDER BY c.level, c.semester, c.ccode";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, semester);
            ps.setInt(2, semester);
            fill(ps);
        } catch (SQLException e) {
            UiFactory.error(this, "Could not load courses: " + e.getMessage());
        }
    }

    private void loadStudent(int semester) {
        String[] info = studentInfo();
        int level = 100;
        try {
            level = Integer.parseInt(info[0]);
        } catch (NumberFormatException ignored) {
        }
        String deptCode = info[1];
        boolean hasDept = deptCode != null && !deptCode.trim().isEmpty();

        String sql;
        if (hasDept) {
            scopeLabel.setText("Showing " + info[2] + " - " + level + " Level courses");
            sql = BASE_SELECT + "WHERE c.level = ? AND (c.dept_code = ? OR c.dept_code = 'GNS') "
                    + "AND (? = 0 OR c.semester = ?) ORDER BY c.semester, c.ccode";
        } else {
            scopeLabel.setText("Showing " + level + " Level courses (no department matched)");
            sql = BASE_SELECT + "WHERE c.level = ? "
                    + "AND (? = 0 OR c.semester = ?) ORDER BY c.semester, c.ccode";
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            if (hasDept) {
                ps.setInt(1, level);
                ps.setString(2, deptCode);
                ps.setInt(3, semester);
                ps.setInt(4, semester);
            } else {
                ps.setInt(1, level);
                ps.setInt(2, semester);
                ps.setInt(3, semester);
            }
            fill(ps);
        } catch (SQLException e) {
            UiFactory.error(this, "Could not load courses: " + e.getMessage());
        }
    }

    private void fill(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int sem = rs.getInt("semester");
                model.addRow(new Object[]{rs.getString("ccode"), rs.getString("cname"),
                    rs.getInt("level"), rs.getString("dept_name"),
                    sem == 2 ? "2nd" : "1st", rs.getInt("units"),
                    rs.getString("cteacher"), rs.getString("dept_code")});
            }
        }
    }

    private String[] studentInfo() {
        String sql = "SELECT s.level, s.dept_code, COALESCE(d.dname, s.dept) AS dname "
                + "FROM stureg s LEFT JOIN department d ON d.dcode = s.dept_code WHERE s.sid = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, Session.username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new String[]{String.valueOf(rs.getInt("level")),
                        rs.getString("dept_code"), rs.getString("dname")};
                }
            }
        } catch (SQLException ignored) {
        }
        return new String[]{"100", null, "your department"};
    }

    private void addCourse() {
        JTextField code = UiFactory.textField();
        JTextField name = UiFactory.textField();
        JComboBox<String> level = UiFactory.levelCombo("100");
        JComboBox<Departments.Item> dept = Departments.comboBox();
        JComboBox<String> semester = UiFactory.editSemesterCombo(1);
        JTextField units = UiFactory.textField();
        JTextField teacher = UiFactory.textField();
        Values values = showForm("Add Course", code, name, level, dept, semester, units, teacher);
        if (values == null) {
            return;
        }
        String sql = "INSERT INTO course "
                + "(ccode, cname, level, units, cteacher, dept_code, semester) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, values.code);
            ps.setString(2, values.name);
            ps.setInt(3, values.level);
            ps.setInt(4, values.units);
            ps.setString(5, values.teacher);
            ps.setString(6, values.deptCode);
            ps.setInt(7, values.semester);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not add course: " + e.getMessage());
        }
    }

    private void editCourse() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String originalCode = String.valueOf(model.getValueAt(row, 0));
        JTextField code = UiFactory.textField();
        JTextField name = UiFactory.textField();
        JComboBox<String> level = UiFactory.levelCombo(String.valueOf(model.getValueAt(row, 2)));
        JComboBox<Departments.Item> dept = Departments.comboBox();
        Departments.select(dept, String.valueOf(model.getValueAt(row, 7)));
        JComboBox<String> semester = UiFactory.editSemesterCombo("2nd".equals(model.getValueAt(row, 4)) ? 2 : 1);
        JTextField units = UiFactory.textField();
        JTextField teacher = UiFactory.textField();
        code.setText(originalCode);
        name.setText(String.valueOf(model.getValueAt(row, 1)));
        units.setText(String.valueOf(model.getValueAt(row, 5)));
        teacher.setText(String.valueOf(model.getValueAt(row, 6)));

        Values values = showForm("Edit Course", code, name, level, dept, semester, units, teacher);
        if (values == null) {
            return;
        }
        String sql = "UPDATE course SET ccode=?, cname=?, level=?, units=?, cteacher=?, "
                + "dept_code=?, semester=? WHERE ccode=?";
        try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, values.code);
            ps.setString(2, values.name);
            ps.setInt(3, values.level);
            ps.setInt(4, values.units);
            ps.setString(5, values.teacher);
            ps.setString(6, values.deptCode);
            ps.setInt(7, values.semester);
            ps.setString(8, originalCode);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not update course: " + e.getMessage());
        }
    }

    private void assignLecturer() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String code = String.valueOf(model.getValueAt(row, 0));
        JTextField tid = UiFactory.textField();
        if (JOptionPane.showConfirmDialog(this, tid,
                "Staff ID (TID) to assign to " + code,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        String staffId = tid.getText().trim();
        if (staffId.isEmpty()) {
            UiFactory.info(this, "Enter a staff ID.");
            return;
        }
        try (Connection conn = DBConnection.getConnection()) {
            String name;
            try (PreparedStatement ps = conn.prepareStatement("SELECT tname FROM staff WHERE tid=?")) {
                ps.setString(1, staffId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        UiFactory.info(this, "No staff member found with TID " + staffId + ".");
                        return;
                    }
                    name = rs.getString(1);
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE course SET lecturer_tid=?, cteacher=?, allocation_status='pending' WHERE ccode=?")) {
                ps.setString(1, staffId);
                ps.setString(2, name);
                ps.setString(3, code);
                ps.executeUpdate();
            }
            Audit.log("COURSE_ASSIGN_LECTURER", "course", code, "Assigned " + staffId);
            refresh();
            UiFactory.info(this, name + " was assigned to " + code + " and is awaiting HOD approval.");
        } catch (SQLException e) {
            UiFactory.error(this, "Could not assign lecturer: " + e.getMessage());
        }
    }

    private void deleteCourse() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String code = String.valueOf(model.getValueAt(row, 0));
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete course " + code + "?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement("DELETE FROM course WHERE ccode=?")) {
            ps.setString(1, code);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not delete course: " + e.getMessage());
        }
    }

    private int selectedRow() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiFactory.info(this, "Select a course first.");
            return -1;
        }
        return table.convertRowIndexToModel(viewRow);
    }

    private Values showForm(String title, JTextField code, JTextField name, JComboBox<String> level,
            JComboBox<Departments.Item> dept, JComboBox<String> semester, JTextField units,
            JTextField teacher) {
        JPanel form = UiFactory.formPanel();
        UiFactory.addFormRow(form, "Course Code", code);
        UiFactory.addFormRow(form, "Course Name", name);
        UiFactory.addFormRow(form, "Level", level);
        UiFactory.addFormRow(form, "Department", dept);
        UiFactory.addFormRow(form, "Semester", semester);
        UiFactory.addFormRow(form, "Units", units);
        UiFactory.addFormRow(form, "Course Teacher", teacher);

        int result = JOptionPane.showConfirmDialog(this, form, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return null;
        }
        if (code.getText().trim().isEmpty() || name.getText().trim().isEmpty()
                || teacher.getText().trim().isEmpty()) {
            UiFactory.info(this, "Code, name and teacher are required.");
            return null;
        }
        Departments.Item deptItem = Departments.selected(dept);
        if (deptItem == null) {
            UiFactory.info(this, "Select a department.");
            return null;
        }
        int levelValue;
        int unitsValue;
        try {
            levelValue = Integer.parseInt(String.valueOf(level.getSelectedItem()));
            unitsValue = Integer.parseInt(units.getText().trim());
            if (unitsValue <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            UiFactory.info(this, "Enter a valid positive number of units.");
            return null;
        }
        return new Values(code.getText().trim(), name.getText().trim(), levelValue, unitsValue,
                teacher.getText().trim(), deptItem.code, UiFactory.semesterOf(semester));
    }

    private static final class Values {

        final String code;
        final String name;
        final int level;
        final int units;
        final String teacher;
        final String deptCode;
        final int semester;

        Values(String code, String name, int level, int units, String teacher, String deptCode,
                int semester) {
            this.code = code;
            this.name = name;
            this.level = level;
            this.units = units;
            this.teacher = teacher;
            this.deptCode = deptCode;
            this.semester = semester;
        }
    }
}
