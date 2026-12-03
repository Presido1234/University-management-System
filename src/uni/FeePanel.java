package uni;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Fee management, payments, receipts and outstanding balances (requirements F11, F12). */
public class FeePanel extends ModulePanel {

    private static final String[] COLUMNS = {"ID", "SID", "Student Name", "Level", "Amount",
        "Date", "Receipt No", "Method"};

    private final boolean manager = Session.isAdmin() || Session.isBursar();

    public FeePanel() {
        super("Fee", (Session.isAdmin() || Session.isBursar())
                ? "Record payments, issue receipts and review outstanding balances."
                : "Pay the fee for your level and download your receipts.",
                COLUMNS, "fees");
        if (manager) {
            action("Add Payment", false, e -> addPayment());
            action("Edit", false, e -> editPayment());
            action("Outstanding", false, e -> outstanding());
            action("Delete", true, e -> deletePayment());
        } else {
            action("Pay Fee", false, e -> payOwnFee());
            action("Print Receipt", false, e -> printReceipt());
        }
        refresh();
    }

    @Override
    protected void load() {
        String sql = manager
                ? "SELECT id, sid, sname, level, amount, date, receipt_no, payment_method "
                + "FROM fee ORDER BY id DESC"
                : "SELECT id, sid, sname, level, amount, date, receipt_no, payment_method "
                + "FROM fee WHERE sid=? ORDER BY id DESC";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            if (!manager) {
                ps.setString(1, Session.username);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Object levelValue = rs.getObject("level");
                    model.addRow(new Object[]{rs.getInt("id"), rs.getString("sid"), rs.getString("sname"),
                        levelValue == null ? "" : rs.getInt("level"), rs.getString("amount"),
                        rs.getString("date"), nullToDash(rs.getString("receipt_no")),
                        nullToDash(rs.getString("payment_method"))});
                }
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not load fees: " + e.getMessage());
        }
    }

    private void addPayment() {
        JTextField sid = UiFactory.textField();
        JTextField sname = UiFactory.textField();
        JComboBox<String> level = UiFactory.levelCombo("100");
        JTextField amount = UiFactory.textField();
        JTextField date = UiFactory.textField();
        JComboBox<String> method = new JComboBox<>(new String[]{"Cash", "Bank Transfer", "Card", "POS"});
        date.setText(LocalDate.now().toString());

        Values values = showForm("Add Payment", sid, sname, level, amount, date, method);
        if (values == null) {
            return;
        }
        String receipt = receiptNumber();
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO fee (sid, sname, level, amount, date, receipt_no, payment_method, recorded_by) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
            ps.setString(1, values.sid);
            ps.setString(2, values.sname);
            ps.setInt(3, values.level);
            ps.setString(4, values.amount);
            ps.setString(5, values.date);
            ps.setString(6, receipt);
            ps.setString(7, values.method);
            ps.setString(8, Session.username);
            ps.executeUpdate();
            Audit.log("PAYMENT_RECORD", "fee", values.sid, receipt + " " + values.amount);
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not add payment: " + e.getMessage());
        }
    }

    private void payOwnFee() {
        int level = studentLevel();
        double due = levelFee(level);
        JTextField amount = UiFactory.textField();
        if (due > 0) {
            amount.setText(formatAmount(due));
        }
        JTextField date = UiFactory.textField();
        date.setText(LocalDate.now().toString());
        JComboBox<String> method = new JComboBox<>(new String[]{"Cash", "Bank Transfer", "Card", "POS"});

        JPanel form = UiFactory.formPanel();
        UiFactory.addFormRow(form, "Your Level", new JLabel(String.valueOf(level)));
        UiFactory.addFormRow(form, "Required Fee (NGN)",
                new JLabel(due > 0 ? formatAmount(due) : "Not set for your level"));
        UiFactory.addFormRow(form, "Amount Paid", amount);
        UiFactory.addFormRow(form, "Payment Method", method);
        UiFactory.addFormRow(form, "Date", date);

        if (JOptionPane.showConfirmDialog(this, form, "Pay Fee",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        String amountText = amount.getText().trim();
        String dateText = date.getText().trim();
        if (amountText.isEmpty() || dateText.isEmpty()) {
            UiFactory.info(this, "Amount and date are required.");
            return;
        }
        try {
            if (Double.parseDouble(amountText) <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            UiFactory.info(this, "Enter a valid positive amount.");
            return;
        }
        String name = studentName();
        String receipt = receiptNumber();
        String methodText = String.valueOf(method.getSelectedItem());
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO fee (sid, sname, level, amount, date, receipt_no, payment_method, recorded_by) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
            ps.setString(1, Session.username);
            ps.setString(2, name);
            ps.setInt(3, level);
            ps.setString(4, amountText);
            ps.setString(5, dateText);
            ps.setString(6, receipt);
            ps.setString(7, methodText);
            ps.setString(8, Session.username);
            ps.executeUpdate();
            Audit.log("PAYMENT_SELF", "fee", Session.username, receipt + " " + amountText);
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not record payment: " + e.getMessage());
        }
    }

    private void outstanding() {
        String sql = "SELECT s.sid, s.sname, s.level, COALESCE(lf.amount,0) AS required, "
                + "COALESCE(p.paid,0) AS paid, COALESCE(lf.amount,0)-COALESCE(p.paid,0) AS balance "
                + "FROM stureg s LEFT JOIN level_fee lf ON lf.level=s.level "
                + "LEFT JOIN (SELECT sid, SUM(CAST(amount AS DECIMAL(12,2))) AS paid FROM fee GROUP BY sid) p "
                + "ON p.sid=s.sid WHERE COALESCE(lf.amount,0)-COALESCE(p.paid,0) > 0 "
                + "ORDER BY balance DESC, s.sid";
        DefaultTableModel listModel = new DefaultTableModel(
                new Object[]{"SID", "Student", "Level", "Required", "Paid", "Balance"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        List<String> pdfLines = new ArrayList<>();
        pdfLines.add("Students Owing Fees");
        pdfLines.add("");
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                listModel.addRow(new Object[]{rs.getString("sid"), rs.getString("sname"),
                    rs.getInt("level"), rs.getBigDecimal("required"), rs.getBigDecimal("paid"),
                    rs.getBigDecimal("balance")});
                pdfLines.add(rs.getString("sid") + " - " + rs.getString("sname")
                        + " (Level " + rs.getInt("level") + "): balance " + rs.getBigDecimal("balance"));
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not compute balances: " + e.getMessage());
            return;
        }
        if (listModel.getRowCount() == 0) {
            UiFactory.info(this, "No student currently owes fees.");
            return;
        }
        JTable listTable = new JTable(listModel);
        UiFactory.styleTable(listTable);
        JScrollPane scroll = new JScrollPane(listTable);
        JButton csv = UiFactory.secondaryButton("CSV", e -> CsvExporter.export(listTable, "outstanding_fees"));
        JButton excel = UiFactory.secondaryButton("Excel", e -> ExcelExporter.export(listTable, "outstanding_fees"));
        JButton pdf = UiFactory.secondaryButton("Print PDF", e -> {
            try {
                java.nio.file.Path file = PdfDocuments.writeToDesktop(
                        "OutstandingFees.pdf", "Outstanding Fees", pdfLines);
                UiFactory.info(this, "List saved to:\n" + file);
            } catch (Exception ex) {
                UiFactory.error(this, "Could not create PDF: " + ex.getMessage());
            }
        });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(csv);
        buttons.add(excel);
        buttons.add(pdf);

        JDialog dialog = new JDialog(JOptionPane.getFrameForComponent(this),
                "Students Owing Fees", true);
        dialog.setLayout(new BorderLayout());
        dialog.add(scroll, BorderLayout.CENTER);
        dialog.add(buttons, BorderLayout.SOUTH);
        dialog.setSize(760, 480);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void editPayment() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String id = String.valueOf(model.getValueAt(row, 0));
        JTextField sid = UiFactory.textField();
        JTextField sname = UiFactory.textField();
        JComboBox<String> level = UiFactory.levelCombo(String.valueOf(model.getValueAt(row, 3)));
        JTextField amount = UiFactory.textField();
        JTextField date = UiFactory.textField();
        JComboBox<String> method = new JComboBox<>(new String[]{"Cash", "Bank Transfer", "Card", "POS"});
        sid.setText(String.valueOf(model.getValueAt(row, 1)));
        sname.setText(String.valueOf(model.getValueAt(row, 2)));
        amount.setText(String.valueOf(model.getValueAt(row, 4)));
        date.setText(String.valueOf(model.getValueAt(row, 5)));
        method.setSelectedItem(String.valueOf(model.getValueAt(row, 7)));

        Values values = showForm("Edit Payment", sid, sname, level, amount, date, method);
        if (values == null) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "UPDATE fee SET sid=?, sname=?, level=?, amount=?, date=?, payment_method=? WHERE id=?")) {
            ps.setString(1, values.sid);
            ps.setString(2, values.sname);
            ps.setInt(3, values.level);
            ps.setString(4, values.amount);
            ps.setString(5, values.date);
            ps.setString(6, values.method);
            ps.setInt(7, Integer.parseInt(id));
            ps.executeUpdate();
            Audit.log("PAYMENT_UPDATE", "fee", id, values.sid + " " + values.amount);
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not update payment: " + e.getMessage());
        }
    }

    private void deletePayment() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String id = String.valueOf(model.getValueAt(row, 0));
        if (!UiFactory.confirm(this, "Delete payment #" + id + "?", "Confirm Delete", true)) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement("DELETE FROM fee WHERE id=?")) {
            ps.setInt(1, Integer.parseInt(id));
            ps.executeUpdate();
            Audit.log("PAYMENT_DELETE", "fee", id, null);
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not delete payment: " + e.getMessage());
        }
    }

    /** Prints a printable receipt for the selected payment (students print their own payments). */
    private void printReceipt() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String id = String.valueOf(model.getValueAt(row, 0));
        String sid = String.valueOf(model.getValueAt(row, 1));
        String sname = String.valueOf(model.getValueAt(row, 2));
        int level = parseInt(String.valueOf(model.getValueAt(row, 3)));
        String amount = String.valueOf(model.getValueAt(row, 4));
        String date = String.valueOf(model.getValueAt(row, 5));
        String receiptNo = String.valueOf(model.getValueAt(row, 6));
        String method = String.valueOf(model.getValueAt(row, 7));
        String receivedBy = recordedBy(id);

        boolean printed = false;
        String printError = null;
        try {
            printed = ReceiptPrinter.print(this, receiptNo, sid, sname, level, amount,
                    method, date, receivedBy);
        } catch (java.awt.print.PrinterException ex) {
            printError = ex.getMessage();
        }

        java.nio.file.Path pdf = null;
        String pdfError = null;
        try {
            String safeName = receiptNo.replaceAll("[^A-Za-z0-9-_]", "");
            if (safeName.isEmpty() || safeName.equals("-")) {
                safeName = "receipt-" + id;
            }
            pdf = PdfDocuments.writeReceipt("Receipt-" + safeName + ".pdf", receiptNo, sid,
                    sname, level, amount, method, date, receivedBy);
        } catch (Exception ex) {
            pdfError = ex.getMessage();
        }

        StringBuilder message = new StringBuilder();
        if (printed) {
            message.append("Receipt sent to printer.");
        } else if (printError != null) {
            message.append("Could not print receipt: ").append(printError);
        } else {
            message.append("Printing cancelled.");
        }
        if (pdf != null) {
            message.append("\nPDF copy saved to:\n").append(pdf);
        } else if (pdfError != null) {
            message.append("\nCould not save PDF copy: ").append(pdfError);
        }
        UiFactory.info(this, message.toString());
    }

    /** Looks up who recorded a payment; returns "-" when unknown. */
    private String recordedBy(String id) {
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement("SELECT recorded_by FROM fee WHERE id=?")) {
            ps.setInt(1, Integer.parseInt(id));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String value = rs.getString(1);
                    if (value != null && !value.trim().isEmpty()) {
                        return value;
                    }
                }
            }
        } catch (SQLException | NumberFormatException ignored) {
        }
        return "-";
    }

    private int studentLevel() {
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement("SELECT level FROM stureg WHERE sid=?")) {
            ps.setString(1, Session.username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException ignored) {
        }
        return 100;
    }

    private double levelFee(int level) {
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement("SELECT amount FROM level_fee WHERE level=?")) {
            ps.setInt(1, level);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble(1);
                }
            }
        } catch (SQLException ignored) {
        }
        return -1;
    }

    private static String formatAmount(double amount) {
        return String.format(Locale.US, "%.2f", amount);
    }

    private String studentName() {
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement("SELECT sname FROM stureg WHERE sid=?")) {
            ps.setString(1, Session.username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString(1);
                }
            }
        } catch (SQLException ignored) {
        }
        return Session.username;
    }

    private int selectedRow() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiFactory.info(this, "Select a fee record first.");
            return -1;
        }
        return table.convertRowIndexToModel(viewRow);
    }

    private Values showForm(String title, JTextField sid, JTextField sname, JComboBox<String> level,
            JTextField amount, JTextField date, JComboBox<String> method) {
        JPanel form = UiFactory.formPanel();
        UiFactory.addFormRow(form, "SID", sid);
        UiFactory.addFormRow(form, "Student Name", sname);
        UiFactory.addFormRow(form, "Level", level);
        UiFactory.addFormRow(form, "Amount", amount);
        UiFactory.addFormRow(form, "Payment Method", method);
        UiFactory.addFormRow(form, "Date", date);

        if (JOptionPane.showConfirmDialog(this, form, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return null;
        }
        String amountText = amount.getText().trim();
        String dateText = date.getText().trim();
        if (sid.getText().trim().isEmpty() || sname.getText().trim().isEmpty()
                || amountText.isEmpty() || dateText.isEmpty()) {
            UiFactory.info(this, "SID, student name, amount and date are required.");
            return null;
        }
        int levelValue;
        try {
            levelValue = Integer.parseInt(String.valueOf(level.getSelectedItem()));
            if (Double.parseDouble(amountText) <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            UiFactory.info(this, "Enter a valid positive amount.");
            return null;
        }
        return new Values(sid.getText().trim(), sname.getText().trim(), levelValue, amountText,
                dateText, String.valueOf(method.getSelectedItem()));
    }

    private static String receiptNumber() {
        return "RCPT-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + "-" + (int) (Math.random() * 900 + 100);
    }

    private static String nullToDash(String value) {
        return value == null || value.trim().isEmpty() ? "-" : value;
    }

    private static int parseInt(String value) {
        try {
            return Integer.parseInt(value.replaceAll("[^0-9-]", ""));
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private static final class Values {

        final String sid;
        final String sname;
        final int level;
        final String amount;
        final String date;
        final String method;

        Values(String sid, String sname, int level, String amount, String date, String method) {
            this.sid = sid;
            this.sname = sname;
            this.level = level;
            this.amount = amount;
            this.date = date;
            this.method = method;
        }
    }
}
