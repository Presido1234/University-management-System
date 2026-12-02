package uni;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class LevelFeePanel extends ModulePanel {

    private static final String[] COLUMNS = {"Level", "Amount (NGN)", "Description"};

    public LevelFeePanel() {
        super("Level Fees", "Set the fee each level (100 - 600) is required to pay.",
                COLUMNS, "level_fees");
        if (Session.isAdmin() || Session.isBursar()) {
            action("Set Fee", false, e -> addFee());
            action("Edit", false, e -> editFee());
            action("Delete", true, e -> deleteFee());
        }
        refresh();
    }

    @Override
    protected void load() {
        String sql = "SELECT level, amount, description FROM level_fee ORDER BY level";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String desc = rs.getString("description");
                model.addRow(new Object[]{rs.getInt("level"), formatAmount(rs.getDouble("amount")),
                    desc == null ? "" : desc});
            }
        } catch (SQLException e) {
            UiFactory.error(this, "Could not load level fees: " + e.getMessage());
        }
    }

    private static String formatAmount(double amount) {
        return String.format(java.util.Locale.US, "%.2f", amount);
    }

    private void addFee() {
        JComboBox<String> level = UiFactory.levelCombo("100");
        JTextField amount = UiFactory.textField();
        JTextField description = UiFactory.textField();
        Values values = showForm("Set Level Fee", level, amount, description);
        if (values == null) {
            return;
        }
        String sql = "INSERT INTO level_fee (level, amount, description) VALUES (?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE amount=VALUES(amount), description=VALUES(description)";
        try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, values.level);
            ps.setDouble(2, values.amount);
            ps.setString(3, values.description);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not save level fee: " + e.getMessage());
        }
    }

    private void editFee() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        int originalLevel = Integer.parseInt(String.valueOf(model.getValueAt(row, 0)));
        JComboBox<String> level = UiFactory.levelCombo(String.valueOf(originalLevel));
        JTextField amount = UiFactory.textField();
        JTextField description = UiFactory.textField();
        amount.setText(String.valueOf(model.getValueAt(row, 1)));
        Object descValue = model.getValueAt(row, 2);
        description.setText(descValue == null ? "" : descValue.toString());

        Values values = showForm("Edit Level Fee", level, amount, description);
        if (values == null) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "UPDATE level_fee SET level=?, amount=?, description=? WHERE level=?")) {
            ps.setInt(1, values.level);
            ps.setDouble(2, values.amount);
            ps.setString(3, values.description);
            ps.setInt(4, originalLevel);
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not update level fee: " + e.getMessage());
        }
    }

    private void deleteFee() {
        int row = selectedRow();
        if (row < 0) {
            return;
        }
        String level = String.valueOf(model.getValueAt(row, 0));
        if (JOptionPane.showConfirmDialog(this, "Remove the fee for level " + level + "?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement("DELETE FROM level_fee WHERE level=?")) {
            ps.setInt(1, Integer.parseInt(level));
            ps.executeUpdate();
            refresh();
        } catch (SQLException e) {
            UiFactory.error(this, "Could not delete level fee: " + e.getMessage());
        }
    }

    private int selectedRow() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiFactory.info(this, "Select a level fee first.");
            return -1;
        }
        return table.convertRowIndexToModel(viewRow);
    }

    private Values showForm(String title, JComboBox<String> level, JTextField amount, JTextField description) {
        JPanel form = UiFactory.formPanel();
        UiFactory.addFormRow(form, "Level", level);
        UiFactory.addFormRow(form, "Amount (NGN)", amount);
        UiFactory.addFormRow(form, "Description", description);

        if (JOptionPane.showConfirmDialog(this, form, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return null;
        }
        int levelValue;
        double amountValue;
        try {
            levelValue = Integer.parseInt(String.valueOf(level.getSelectedItem()));
            amountValue = Double.parseDouble(amount.getText().trim());
            if (amountValue <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            UiFactory.info(this, "Enter a valid positive amount.");
            return null;
        }
        return new Values(levelValue, amountValue, description.getText().trim());
    }

    private static final class Values {

        final int level;
        final double amount;
        final String description;

        Values(int level, double amount, String description) {
            this.level = level;
            this.amount = amount;
            this.description = description;
        }
    }
}
