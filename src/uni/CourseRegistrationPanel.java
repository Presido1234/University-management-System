package uni;

import java.awt.Dimension;
import java.awt.Font;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

public class CourseRegistrationPanel extends ModulePanel {

    private static final String[] ADMIN_COLUMNS = {"SID", "Student", "Course Code", "Course Name",
        "Level", "Session", "Semester", "Units", "Status"};
    private static final String[] STUDENT_COLUMNS = {"Course Code", "Course Name", "Level",
        "Session", "Semester", "Units", "Status"};

    private final JComboBox<String> sessionFilter = new JComboBox<>();
    private final JComboBox<String> semesterFilter = UiFactory.semesterCombo();

    public CourseRegistrationPanel() {
        super("Course Registration",
                Session.isAdmin() ? "View and manage student course registrations."
                        : "Register your courses for the open semester.",
                Session.isAdmin() ? ADMIN_COLUMNS : STUDENT_COLUMNS, "course_registrations");

        if (admin) {
            sessionFilter.setFont(UiTheme.font(Font.PLAIN, 13f));
            sessionFilter.addItem("All Sessions");
            for (String code : AcademicCalendar.sessionCodes()) {
                sessionFilter.addItem(code);
            }
            String current = AcademicCalendar.currentSessionCode();
            if (current != null) {
                sessionFilter.setSelectedItem(current);
            }
            semesterFilter.setSelectedIndex(AcademicCalendar.currentSemester() == 2 ? 2 : 1);

            actions.add(filterLabel("Session:"), 0);
            actions.add(sessionFilter, 1);
            actions.add(filterLabel("Semester:"), 2);
            actions.add(semesterFilter, 3);
            sessionFilter.addActionListener(e -> refresh());
            semesterFilter.addActionListener(e -> refresh());

            action("Register Student", false, e -> registerForStudent());
            action("Remove", true, e -> removeSelected());
        } else {
            action("Register Courses", false, e -> registerSelf());
            action("Drop Selected", true, e -> dropSelected());
        }
        refresh();
    }

    private static JLabel filterLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.font(Font.PLAIN, 12f));
        label.setForeground(UiTheme.MUTED);
        return label;
    }

    @Override
    protected void load() {
        if (admin) {
            loadAdmin();
        } else {
            loadStudent();
        }
    }

    private void loadAdmin() {
        String session = (String) sessionFilter.getSelectedItem();
        boolean allSessions = session == null || "All Sessions".equals(session);
        int semester = UiFactory.selectedSemester(semesterFilter);

        StringBuilder sql = new StringBuilder(
                "SELECT r.sid, COALESCE(s.sname, '') AS sname, r.ccode, "
                + "COALESCE(c.cname, '') AS cname, r.level, r.session_code, r.semester, "
                + "r.units, r.status FROM course_registration r "
                + "LEFT JOIN stureg s ON s.sid = r.sid "
                + "LEFT JOIN course c ON c.ccode = r.ccode WHERE 1=1");
        if (!allSessions) {
            sql.append(" AND r.session_code = ?");
        }
        if (semester != 0) {
            sql.append(" AND r.semester = ?");
        }
        sql.append(" ORDER BY r.session_code DESC, r.semester, r.sid, r.ccode");

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int index = 1;
            if (!allSessions) {
                ps.setString(index++, session);
            }
            if (semester != 0) {
                ps.setInt(index, semester);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{rs.getString("sid"), rs.getString("sname"),
                        rs.getString("ccode"), rs.getString("cname"), rs.getInt("level"),
                        rs.getString("session_code"), formatSemester(rs.getInt("semester")),
                        rs.getInt("units"), rs.getString("status")});
                }
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not load registrations: " + e.getMessage());
        }
    }

    private void loadStudent() {
        String session = AcademicCalendar.currentSessionCode();
        if (session == null) {
            return;
        }
        int semester = AcademicCalendar.currentSemester();
        String sql = "SELECT r.ccode, COALESCE(c.cname, '') AS cname, r.level, r.session_code, "
                + "r.semester, r.units, r.status FROM course_registration r "
                + "LEFT JOIN course c ON c.ccode = r.ccode "
                + "WHERE r.sid = ? AND r.session_code = ? AND r.semester = ? ORDER BY r.ccode";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, Session.username);
            ps.setString(2, session);
            ps.setInt(3, semester);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{rs.getString("ccode"), rs.getString("cname"),
                        rs.getInt("level"), rs.getString("session_code"),
                        formatSemester(rs.getInt("semester")), rs.getInt("units"),
                        rs.getString("status")});
                }
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not load your registrations: " + e.getMessage());
        }
    }

    private void registerSelf() {
        String session = AcademicCalendar.currentSessionCode();
        if (session == null) {
            UiFactory.info(this, "No academic session is set. Contact the administrator.");
            return;
        }
        int semester = AcademicCalendar.currentSemester();
        if (!AcademicCalendar.isRegistrationOpen(session, semester)) {
            UiFactory.info(this, "Course registration is currently closed for "
                    + session + " - " + AcademicCalendar.semesterLabel(semester) + ".");
            return;
        }
        registerDialog(Session.username, session, semester);
    }

    private void registerForStudent() {
        JTextField sid = UiFactory.textField();
        if (JOptionPane.showConfirmDialog(this, sid, "Enter student SID / Matric Number",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        String studentId = sid.getText().trim();
        if (studentId.isEmpty()) {
            UiFactory.info(this, "Enter a student SID.");
            return;
        }
        if (Registrations.studentInfo(studentId) == null) {
            UiFactory.error(this, "No student found with SID " + studentId + ".");
            return;
        }
        String session = AcademicCalendar.currentSessionCode();
        if (session == null) {
            UiFactory.info(this, "Set an academic session first.");
            return;
        }
        registerDialog(studentId, session, AcademicCalendar.currentSemester());
    }

    private void registerDialog(String sid, String session, int semester) {
        String[] info = Registrations.studentInfo(sid);
        if (info == null) {
            UiFactory.error(this, "Student record not found.");
            return;
        }
        List<Registrations.CourseOption> options = Registrations.availableCourses(sid, session, semester);
        if (options.isEmpty()) {
            UiFactory.info(this, "No unregistered courses are available for " + info[2]
                    + " - " + info[0] + " Level, " + AcademicCalendar.semesterLabel(semester) + ".");
            return;
        }

        DefaultListModel<Registrations.CourseOption> listModel = new DefaultListModel<>();
        for (Registrations.CourseOption option : options) {
            listModel.addElement(option);
        }
        JList<Registrations.CourseOption> list = new JList<>(listModel);
        list.setFont(UiTheme.font(Font.PLAIN, 13f));
        list.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        list.setVisibleRowCount(12);
        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(460, 280));

        int existing = Registrations.totalUnits(sid, session, semester);
        String header = "<html><b>" + sid + "</b> &middot; " + info[2] + " &middot; "
                + info[0] + " Level<br/>" + session + " - "
                + AcademicCalendar.semesterLabel(semester)
                + " &middot; Already registered: " + existing + " units"
                + " &middot; Max: " + Registrations.MAX_UNITS + " units<br/>"
                + "Select the courses to add:</html>";

        Object[] message = {header, scroll};
        if (JOptionPane.showConfirmDialog(this, message, "Register Courses",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }

        List<Registrations.CourseOption> selected = list.getSelectedValuesList();
        if (selected.isEmpty()) {
            UiFactory.info(this, "Select at least one course to register.");
            return;
        }
        int addedUnits = 0;
        for (Registrations.CourseOption option : selected) {
            addedUnits += option.units;
        }
        if (existing + addedUnits > Registrations.MAX_UNITS) {
            UiFactory.info(this, "That would exceed the " + Registrations.MAX_UNITS
                    + "-unit limit (" + (existing + addedUnits) + " units).");
            return;
        }
        try {
            Registrations.register(sid, session, semester, selected, admin ? "approved" : "pending");
            Audit.log(admin ? "REGISTRATION_ADMIN" : "REGISTRATION_SUBMIT", "course_registration", sid,
                    selected.size() + " course(s), " + addedUnits + " units");
            refresh();
            UiFactory.info(this, selected.size() + " course(s) registered for " + sid
                    + " (" + addedUnits + " units)."
                    + (admin ? "" : " Awaiting department approval."));
        } catch (SQLException e) {
            UiFactory.error(this, "Could not register courses: " + e.getMessage());
        }
    }

    private void dropSelected() {
        int row = selectedRow("course registration");
        if (row < 0) {
            return;
        }
        String code = String.valueOf(model.getValueAt(row, 0));
        String session = String.valueOf(model.getValueAt(row, 3));
        int semester = AcademicCalendar.semesterValue(String.valueOf(model.getValueAt(row, 4)));
        if (!AcademicCalendar.isRegistrationOpen(session, semester)) {
            UiFactory.info(this, "Registration is closed for " + session + " - "
                    + AcademicCalendar.semesterLabel(semester) + ".");
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Drop " + code + "?",
                "Confirm Drop", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM course_registration WHERE sid=? AND ccode=? AND session_code=? AND semester=?")) {
            ps.setString(1, Session.username);
            ps.setString(2, code);
            ps.setString(3, session);
            ps.setInt(4, semester);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not drop course: " + e.getMessage());
        }
    }

    private void removeSelected() {
        int row = selectedRow("registration");
        if (row < 0) {
            return;
        }
        String sid = String.valueOf(model.getValueAt(row, 0));
        String code = String.valueOf(model.getValueAt(row, 2));
        String session = String.valueOf(model.getValueAt(row, 5));
        int semester = AcademicCalendar.semesterValue(String.valueOf(model.getValueAt(row, 6)));
        if (JOptionPane.showConfirmDialog(this, "Remove " + code + " for " + sid + "?",
                "Confirm Remove", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM course_registration WHERE sid=? AND ccode=? AND session_code=? AND semester=?")) {
            ps.setString(1, sid);
            ps.setString(2, code);
            ps.setString(3, session);
            ps.setInt(4, semester);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not remove registration: " + e.getMessage());
        }
    }

    private int selectedRow(String what) {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiFactory.info(this, "Select a " + what + " first.");
            return -1;
        }
        return table.convertRowIndexToModel(viewRow);
    }

    private static String formatSemester(int semester) {
        return semester == 2 ? "2nd" : "1st";
    }
}
