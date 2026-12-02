package uni;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;

public class dashboard extends JFrame {

    private final CardLayout cards = new CardLayout();
    private final JPanel cardHost = new JPanel(cards);
    private final Map<String, ModulePanel> panels = new HashMap<>();
    private final Map<String, JButton> navButtons = new HashMap<>();
    private final boolean admin = Session.isAdmin();

    public dashboard() {
        setTitle("University Management System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(920, 620));
        setSize(1220, 780);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.BACKGROUND);
        setContentPane(root);

        JScrollPane navScroll = new JScrollPane(buildSidebar(),
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        navScroll.setBorder(null);
        navScroll.getViewport().setBackground(UiTheme.PRIMARY);
        navScroll.setPreferredSize(new Dimension(220, 0));

        root.add(buildHeader(), BorderLayout.NORTH);
        root.add(navScroll, BorderLayout.WEST);
        root.add(buildCardHost(), BorderLayout.CENTER);

        showCard("overview");
        IdleLogout.install(this);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UiTheme.CARD);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                BorderFactory.createEmptyBorder(16, 28, 16, 28)));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("University Management System");
        title.setFont(UiTheme.font(Font.BOLD, 21f));
        title.setForeground(UiTheme.TEXT);

        String subtitleText = Session.isStudent() ? "Student Portal" : Session.roleLabel() + " Console";
        JLabel subtitle = new JLabel(subtitleText);
        subtitle.setFont(UiTheme.font(Font.PLAIN, 13f));
        subtitle.setForeground(UiTheme.MUTED);

        titles.add(title);
        titles.add(subtitle);

        String name = Session.displayName != null ? Session.displayName
                : (Session.username == null ? "user" : Session.username);
        JLabel user = new JLabel("Signed in as " + name + "  |  " + Session.roleLabel(),
                SwingConstants.RIGHT);
        user.setFont(UiTheme.font(Font.PLAIN, 13f));
        user.setForeground(UiTheme.MUTED);

        header.add(titles, BorderLayout.WEST);
        header.add(user, BorderLayout.EAST);
        return header;
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setBackground(UiTheme.PRIMARY);
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setPreferredSize(new Dimension(220, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(24, 16, 24, 16));

        JLabel brand = new JLabel("UMS");
        brand.setFont(UiTheme.font(Font.BOLD, 28f));
        brand.setForeground(Color.WHITE);
        brand.setAlignmentX(LEFT_ALIGNMENT);
        sidebar.add(brand);

        JLabel tag = new JLabel(Session.roleLabel());
        tag.setFont(UiTheme.font(Font.PLAIN, 12f));
        tag.setForeground(new Color(0xBBF7D0));
        tag.setAlignmentX(LEFT_ALIGNMENT);
        sidebar.add(tag);
        sidebar.add(Box.createVerticalStrut(26));

        addNav(sidebar, "overview", "Overview");

        if (Session.isStudent()) {
            addNav(sidebar, "registration", "Course Registration");
            addNav(sidebar, "results", "My Results");
            addNav(sidebar, "attendance", "My Attendance");
            addNav(sidebar, "fee", "My Fee");
            addNav(sidebar, "announcements", "Announcements");
            addNav(sidebar, "staff", "Staff Directory");
        } else if (Session.isLecturer()) {
            addNav(sidebar, "courses", "Courses");
            addNav(sidebar, "attendance", "Attendance");
            addNav(sidebar, "scores", "Score Entry");
            addNav(sidebar, "announcements", "Announcements");
            addNav(sidebar, "staff", "Staff Directory");
        } else if (Session.isHod()) {
            addNav(sidebar, "coursealloc", "Course Allocations");
            addNav(sidebar, "regapprovals", "Registration Approvals");
            addNav(sidebar, "resultapprovals", "Result Approvals");
            addNav(sidebar, "reports", "Reports");
            addNav(sidebar, "announcements", "Announcements");
            addNav(sidebar, "staff", "Staff Directory");
        } else if (Session.isBursar()) {
            addNav(sidebar, "fee", "Fees");
            addNav(sidebar, "levelfees", "Level Fees");
            addNav(sidebar, "reports", "Reports");
            addNav(sidebar, "announcements", "Announcements");
        } else if (admin) {
            addNav(sidebar, "courses", "Courses");
            addNav(sidebar, "registration", "Registrations");
            addNav(sidebar, "results", "Results");
            addNav(sidebar, "faculties", "Faculties");
            addNav(sidebar, "departments", "Departments");
            addNav(sidebar, "programmes", "Programmes");
            addNav(sidebar, "sessions", "Sessions");
            addNav(sidebar, "semesters", "Semesters");
            addNav(sidebar, "students", "Student Registration");
            addNav(sidebar, "users", "User & Access");
            addNav(sidebar, "staff", "Staff");
            addNav(sidebar, "announcements", "Announcements");
            addNav(sidebar, "reports", "Reports");
            addNav(sidebar, "audit", "Audit Log");
        }

        sidebar.add(Box.createVerticalGlue());
        JButton password = navButton("Change Password");
        password.addActionListener(e -> ChangePasswordDialog.show(this));
        sidebar.add(password);
        sidebar.add(Box.createVerticalStrut(6));

        JButton logout = navButton("Logout");
        logout.addActionListener(e -> logout());
        sidebar.add(logout);
        return sidebar;
    }

    private void addNav(JPanel sidebar, String key, String text) {
        JButton button = navButton(text);
        button.addActionListener(e -> showCard(key));
        navButtons.put(key, button);
        sidebar.add(button);
        sidebar.add(Box.createVerticalStrut(6));
    }

    private JButton navButton(String text) {
        JButton button = new JButton(text);
        button.setFont(UiTheme.font(Font.BOLD, 13f));
        button.setForeground(new Color(0xDCFCE7));
        button.setBackground(UiTheme.PRIMARY);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 10));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (button.getBackground() != UiTheme.ACCENT) {
                    button.setBackground(UiTheme.ACCENT_DARK);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (button.getBackground() != UiTheme.ACCENT) {
                    button.setBackground(UiTheme.PRIMARY);
                }
            }
        });
        return button;
    }

    private JPanel buildCardHost() {
        cardHost.setBackground(UiTheme.BACKGROUND);
        cardHost.add(buildOverview(), "overview");

        if (Session.isStudent()) {
            addPanel("registration", new CourseRegistrationPanel());
            addPanel("results", new ResultPanel());
            addPanel("attendance", new AttendancePanel());
            addPanel("fee", new FeePanel());
            addPanel("announcements", new AnnouncementPanel());
            addPanel("staff", new StaffPanel());
        } else if (Session.isLecturer()) {
            addPanel("courses", new CoursePanel());
            addPanel("attendance", new AttendancePanel());
            addPanel("scores", new ScoreEntryPanel());
            addPanel("announcements", new AnnouncementPanel());
            addPanel("staff", new StaffPanel());
        } else if (Session.isHod()) {
            addPanel("coursealloc", new CourseAllocationPanel());
            addPanel("regapprovals", new RegistrationApprovalPanel());
            addPanel("resultapprovals", new ResultApprovalPanel());
            cardHost.add(new ReportPanel(), "reports");
            addPanel("announcements", new AnnouncementPanel());
            addPanel("staff", new StaffPanel());
        } else if (Session.isBursar()) {
            addPanel("fee", new FeePanel());
            addPanel("levelfees", new LevelFeePanel());
            cardHost.add(new ReportPanel(), "reports");
            addPanel("announcements", new AnnouncementPanel());
        } else if (admin) {
            addPanel("courses", new CoursePanel());
            addPanel("registration", new CourseRegistrationPanel());
            addPanel("results", new ResultPanel());
            addPanel("faculties", new FacultyPanel());
            addPanel("departments", new DepartmentPanel());
            addPanel("programmes", new ProgrammePanel());
            addPanel("sessions", new SessionPanel());
            addPanel("semesters", new SemesterPanel());
            addPanel("students", new StudentRegistrationPanel());
            addPanel("users", new UserPanel());
            addPanel("staff", new StaffPanel());
            addPanel("announcements", new AnnouncementPanel());
            cardHost.add(new ReportPanel(), "reports");
            addPanel("audit", new AuditLogPanel());
        }
        return cardHost;
    }

    private void addPanel(String key, ModulePanel panel) {
        panels.put(key, panel);
        cardHost.add(panel, key);
    }

    private JPanel buildOverview() {
        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(UiTheme.BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        String name = Session.displayName != null ? Session.displayName
                : (Session.username == null ? "user" : Session.username);
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));

        JLabel welcome = new JLabel("Welcome back, " + name);
        welcome.setFont(UiTheme.font(Font.BOLD, 26f));
        welcome.setForeground(UiTheme.TEXT);
        welcome.setAlignmentX(LEFT_ALIGNMENT);

        JLabel hint = new JLabel(hintForRole());
        hint.setFont(UiTheme.font(Font.PLAIN, 14f));
        hint.setForeground(UiTheme.MUTED);
        hint.setAlignmentX(LEFT_ALIGNMENT);

        JLabel period = new JLabel("Current period: " + AcademicCalendar.describeCurrent());
        period.setFont(UiTheme.font(Font.BOLD, 13f));
        period.setForeground(UiTheme.ACCENT_DARK);
        period.setAlignmentX(LEFT_ALIGNMENT);

        heading.add(welcome);
        heading.add(Box.createVerticalStrut(4));
        heading.add(hint);
        heading.add(Box.createVerticalStrut(4));
        heading.add(period);
        if (admin) {
            JLabel stats = new JLabel(adminStatsText());
            stats.setFont(UiTheme.font(Font.BOLD, 13f));
            stats.setForeground(UiTheme.TEXT);
            stats.setAlignmentX(LEFT_ALIGNMENT);
            heading.add(Box.createVerticalStrut(6));
            heading.add(stats);
        }
        content.add(heading, BorderLayout.NORTH);

        final GridLayout cardGrid = new GridLayout(0, 3, 16, 16);
        JPanel cardsPanel = new JPanel(cardGrid);
        cardsPanel.setOpaque(false);
        cardsPanel.setBorder(BorderFactory.createEmptyBorder(20, 0, 0, 0));
        buildCards(cardsPanel);

        JScrollPane cardsScroll = new JScrollPane(cardsPanel,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        cardsScroll.setBorder(null);
        cardsScroll.setOpaque(false);
        cardsScroll.getViewport().setBackground(UiTheme.BACKGROUND);
        cardsScroll.getVerticalScrollBar().setUnitIncrement(18);
        cardsScroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                int width = cardsScroll.getViewport().getWidth();
                int columns = width >= 820 ? 3 : width >= 520 ? 2 : 1;
                if (cardGrid.getColumns() != columns) {
                    cardGrid.setColumns(columns);
                    cardsPanel.revalidate();
                }
            }
        });
        content.add(cardsScroll, BorderLayout.CENTER);

        JTextArea announcements = new JTextArea(announcementFeed());
        announcements.setEditable(false);
        announcements.setLineWrap(true);
        announcements.setWrapStyleWord(true);
        announcements.setFont(UiTheme.font(Font.PLAIN, 12f));
        announcements.setBackground(UiTheme.CARD);
        announcements.setForeground(UiTheme.TEXT);
        announcements.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JScrollPane feed = new JScrollPane(announcements);
        feed.setBorder(BorderFactory.createTitledBorder("Latest Announcements"));
        feed.setPreferredSize(new Dimension(0, 140));
        content.add(feed, BorderLayout.SOUTH);
        return content;
    }

    private void buildCards(JPanel cardsPanel) {
        if (Session.isStudent()) {
            cardsPanel.add(moduleCard("Course Registration", "Register courses for the open semester.",
                    "Register Courses", () -> showCard("registration")));
            cardsPanel.add(moduleCard("My Results", "View your published results, GPA and CGPA.",
                    "View Results", () -> showCard("results")));
            cardsPanel.add(moduleCard("My Attendance", "Check the attendance recorded for you.",
                    "View Attendance", () -> showCard("attendance")));
            cardsPanel.add(moduleCard("My Fee", "Pay fees and download your receipts.",
                    "Open My Fee", () -> showCard("fee")));
            cardsPanel.add(moduleCard("Announcements", "Notices published to you.",
                    "Read Notices", () -> showCard("announcements")));
            cardsPanel.add(moduleCard("Academic Standing", studentAcademicSummary(),
                    "View Courses", () -> showCard("registration")));
        } else if (Session.isLecturer()) {
            cardsPanel.add(moduleCard("My Courses", "Courses assigned to you.",
                    "View Courses", () -> showCard("courses")));
            cardsPanel.add(moduleCard("Attendance", "Record class attendance.",
                    "Take Attendance", () -> showCard("attendance")));
            cardsPanel.add(moduleCard("Score Entry", "Upload CA and exam scores.",
                    "Enter Scores", () -> showCard("scores")));
            cardsPanel.add(moduleCard("Announcements", "Publish notices to your students.",
                    "Open Notices", () -> showCard("announcements")));
        } else if (Session.isHod()) {
            cardsPanel.add(moduleCard("Course Allocations", "Approve lecturer course allocations.",
                    "Review Allocations", () -> showCard("coursealloc")));
            cardsPanel.add(moduleCard("Registration Approvals", "Approve student registrations.",
                    "Review Registrations", () -> showCard("regapprovals")));
            cardsPanel.add(moduleCard("Result Approvals", "Approve results from lecturers.",
                    "Review Results", () -> showCard("resultapprovals")));
            cardsPanel.add(moduleCard("Attendance", "Record class attendance.",
                    "Take Attendance", () -> showCard("attendance")));
            cardsPanel.add(moduleCard("Score Entry", "Upload CA and exam scores.",
                    "Enter Scores", () -> showCard("scores")));
            cardsPanel.add(moduleCard("Reports", "Department enrolment, results, attendance and fees.",
                    "Open Reports", () -> showCard("reports")));
        } else if (Session.isBursar()) {
            cardsPanel.add(moduleCard("Fees", "Record payments and issue receipts.",
                    "Open Fees", () -> showCard("fee")));
            cardsPanel.add(moduleCard("Level Fees", "Set the fee each level must pay.",
                    "Manage Level Fees", () -> showCard("levelfees")));
            cardsPanel.add(moduleCard("Reports", "Fee and enrolment summaries.",
                    "Open Reports", () -> showCard("reports")));
            cardsPanel.add(moduleCard("Announcements", "Publish fee notices.",
                    "Open Notices", () -> showCard("announcements")));
        } else if (admin) {
            cardsPanel.add(moduleCard("Courses", "Manage the course catalogue and lecturer assignments.",
                    "Manage Courses", () -> showCard("courses")));
            cardsPanel.add(moduleCard("Registrations", "View all student registrations.",
                    "Manage Registrations", () -> showCard("registration")));
            cardsPanel.add(moduleCard("Results", "Publish HOD-approved results.",
                    "Manage Results", () -> showCard("results")));
            cardsPanel.add(moduleCard("Student Registration", "Register students or import a CSV file.",
                    "Manage Students", () -> showCard("students")));
            cardsPanel.add(moduleCard("User & Access", "Create accounts and assign roles.",
                    "Manage Users", () -> showCard("users")));
            cardsPanel.add(moduleCard("Academic Setup", "Faculties, departments, programmes and sessions.",
                    "Open Setup", () -> showCard("faculties")));
            cardsPanel.add(moduleCard("Reports", "Export enrolment, results, attendance and fee reports.",
                    "Open Reports", () -> showCard("reports")));
            cardsPanel.add(moduleCard("Announcements", "Publish notices to selected groups.",
                    "Open Notices", () -> showCard("announcements")));
            cardsPanel.add(moduleCard("Audit Log", "Review important system actions.",
                    "Open Audit Log", () -> showCard("audit")));
        }
    }

    private String hintForRole() {
        if (Session.isAdmin()) {
            return "Manage university records, users, results and reports.";
        }
        if (Session.isHod()) {
            return "Approve course allocations, registrations and results for your department.";
        }
        if (Session.isLecturer()) {
            return "Manage your courses, attendance and score uploads.";
        }
        if (Session.isBursar()) {
            return "Manage fees, payments, receipts and financial reports.";
        }
        return "Register courses, check results and manage your fees.";
    }

    private JPanel moduleCard(String title, String description, String actionText, Runnable action) {
        JPanel card = UiFactory.card();
        card.setLayout(new BorderLayout(0, 10));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(UiTheme.font(Font.BOLD, 18f));
        titleLabel.setForeground(UiTheme.TEXT);

        JLabel descLabel = new JLabel("<html><div style='width:190px'>" + description + "</div></html>");
        descLabel.setFont(UiTheme.font(Font.PLAIN, 12f));
        descLabel.setForeground(UiTheme.MUTED);

        JButton open = UiFactory.primaryButton(actionText, e -> action.run());

        card.add(titleLabel, BorderLayout.NORTH);
        card.add(descLabel, BorderLayout.CENTER);
        card.add(open, BorderLayout.SOUTH);
        return card;
    }

    private void showCard(String key) {
        cards.show(cardHost, key);
        ModulePanel panel = panels.get(key);
        if (panel != null) {
            panel.refresh();
        }
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(key);
            entry.getValue().setBackground(active ? UiTheme.ACCENT : UiTheme.PRIMARY);
            entry.getValue().setForeground(Color.WHITE);
        }
    }

    private String studentAcademicSummary() {
        int level = 100;
        double cgpa = 0.0;
        double fee = -1;
        double paid = 0;
        String department = "";
        String status = "active";
        try (Connection conn = DBConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT s.level, s.cgpa, s.status, COALESCE(d.dname, s.dept) AS dname "
                    + "FROM stureg s LEFT JOIN department d ON d.dcode = s.dept_code WHERE s.sid=?")) {
                ps.setString(1, Session.username);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        level = rs.getInt("level");
                        cgpa = rs.getDouble("cgpa");
                        department = rs.getString("dname");
                        String st = rs.getString("status");
                        if (st != null && !st.trim().isEmpty()) {
                            status = st;
                        }
                    }
                }
            }
            try (PreparedStatement ps = conn.prepareStatement("SELECT amount FROM level_fee WHERE level=?")) {
                ps.setInt(1, level);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        fee = rs.getDouble(1);
                    }
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COALESCE(SUM(CAST(amount AS DECIMAL(12,2))),0) FROM fee WHERE sid=?")) {
                ps.setString(1, Session.username);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        paid = rs.getDouble(1);
                    }
                }
            }
        } catch (SQLException ignored) {
        }
        String feeText = fee >= 0 ? "NGN " + String.format(Locale.US, "%.2f", fee) : "not set";
        String paidText = "NGN " + String.format(Locale.US, "%.2f", paid);
        String balanceText = fee >= 0
                ? "NGN " + String.format(Locale.US, "%.2f", Math.max(0, fee - paid))
                : "not set";
        String deptText = department == null || department.trim().isEmpty() ? "not set" : department;
        String currentSession = AcademicCalendar.currentSessionCode();
        int registeredUnits = currentSession == null ? 0
                : Registrations.totalUnits(Session.username, currentSession,
                        AcademicCalendar.currentSemester());
        return "Department: " + deptText + "<br/>Level: " + level + " Level<br/>Status: "
                + status + "<br/>CGPA: " + String.format(Locale.US, "%.2f", cgpa)
                + "<br/>Fee required: " + feeText + " &middot; paid: " + paidText
                + "<br/>Fee balance: " + balanceText
                + "<br/>Registered units this semester: " + registeredUnits;
    }

    private String adminStatsText() {
        String sql = "SELECT (SELECT COUNT(*) FROM stureg) AS students, "
                + "(SELECT COUNT(*) FROM staff) AS staff, "
                + "(SELECT COUNT(*) FROM course) AS courses, "
                + "(SELECT COUNT(*) FROM course_registration WHERE status='pending') AS pending_regs, "
                + "(SELECT COUNT(*) FROM result WHERE status='submitted') AS pending_results";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return "Students: " + rs.getInt("students") + "   |   Staff: " + rs.getInt("staff")
                        + "   |   Courses: " + rs.getInt("courses")
                        + "   |   Pending registrations: " + rs.getInt("pending_regs")
                        + "   |   Results awaiting review: " + rs.getInt("pending_results");
            }
        } catch (SQLException e) {
            return "Summary unavailable: " + e.getMessage();
        }
        return "";
    }

    private String announcementFeed() {
        StringBuilder text = new StringBuilder();
        StringBuilder sql = new StringBuilder(
                "SELECT title, created_at FROM announcement WHERE (audience_type='all' "
                + "OR (audience_type='role' AND audience_value=?) "
                + "OR (audience_type='department' AND audience_value=?) "
                + "OR (audience_type='user' AND audience_value=?)");
        if (Session.isStudent()) {
            sql.append(" OR (audience_type='level' AND audience_value=?)");
        }
        sql.append(") ORDER BY created_at DESC LIMIT 5");
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            ps.setString(1, Session.role);
            ps.setString(2, Session.departmentCode == null ? "" : Session.departmentCode);
            ps.setString(3, Session.username);
            if (Session.isStudent()) {
                ps.setString(4, String.valueOf(studentLevel()));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    text.append(rs.getString("title")).append("  (")
                            .append(rs.getString("created_at")).append(")\n\n");
                }
            }
        } catch (SQLException e) {
            return "Could not load announcements: " + e.getMessage();
        }
        return text.length() == 0 ? "No announcements yet." : text.toString();
    }

    private static int studentLevel() {
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement("SELECT level FROM stureg WHERE sid=?")) {
            ps.setString(1, Session.username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException ignored) {
            return 0;
        }
    }

    private void logout() {
        Audit.log("LOGOUT", "login", Session.username, null);
        IdleLogout.stop();
        Session.clear();
        new loginpage().setVisible(true);
        dispose();
    }
}
