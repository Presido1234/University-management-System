package uni;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

public final class UiFactory {

    public static final String[] LEVELS = {"100", "200", "300", "400", "500", "600"};
    public static final String[] SEMESTERS = {"All Semesters", "1st Semester", "2nd Semester"};

    private UiFactory() {
    }

    public static JComboBox<String> semesterCombo() {
        JComboBox<String> box = new JComboBox<>(SEMESTERS);
        box.setFont(UiTheme.font(Font.PLAIN, 13f));
        return box;
    }

    public static int selectedSemester(JComboBox<String> box) {
        int index = box.getSelectedIndex();
        return index == 1 ? 1 : index == 2 ? 2 : 0;
    }

    public static JComboBox<String> editSemesterCombo(int semester) {
        JComboBox<String> box = new JComboBox<>(new String[]{"1st Semester", "2nd Semester"});
        box.setFont(UiTheme.font(Font.PLAIN, 13f));
        box.setSelectedIndex(semester == 2 ? 1 : 0);
        return box;
    }

    public static int semesterOf(JComboBox<String> box) {
        return box.getSelectedIndex() == 1 ? 2 : 1;
    }

    public static JComboBox<String> levelCombo(String selected) {
        JComboBox<String> box = new JComboBox<>(LEVELS);
        box.setFont(UiTheme.font(Font.PLAIN, 13f));
        if (selected != null) {
            String digits = selected.replaceAll("[^0-9]", "");
            if (!digits.isEmpty()) {
                box.setSelectedItem(digits);
            }
        }
        return box;
    }

    public static JLabel title(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.font(Font.BOLD, 24f));
        label.setForeground(UiTheme.TEXT);
        return label;
    }

    public static JLabel subtitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.font(Font.PLAIN, 13f));
        label.setForeground(UiTheme.MUTED);
        return label;
    }

    public static JLabel badge(String text) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setFont(UiTheme.font(Font.BOLD, 11f));
        label.setForeground(UiTheme.ACCENT_DARK);
        label.setOpaque(true);
        label.setBackground(new Color(0xDCFCE7));
        label.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        return label;
    }

    public static JButton primaryButton(String text, ActionListener listener) {
        JButton button = new JButton(text);
        UiTheme.styleHoverButton(button, UiTheme.PRIMARY, UiTheme.PRIMARY_HOVER);
        if (listener != null) {
            button.addActionListener(listener);
        }
        return button;
    }

    public static JButton secondaryButton(String text, ActionListener listener) {
        JButton button = new JButton(text);
        UiTheme.styleHoverButton(button, UiTheme.ACCENT, UiTheme.ACCENT_HOVER);
        if (listener != null) {
            button.addActionListener(listener);
        }
        return button;
    }

    public static JButton dangerButton(String text, ActionListener listener) {
        JButton button = new JButton(text);
        UiTheme.styleHoverButton(button, UiTheme.DANGER, UiTheme.DANGER_HOVER);
        if (listener != null) {
            button.addActionListener(listener);
        }
        return button;
    }

    public static JTextField searchField() {
        JTextField field = new JTextField(18);
        field.setFont(UiTheme.font(Font.PLAIN, 13f));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        field.setToolTipText("Search");
        return field;
    }

    public static JTextField textField() {
        JTextField field = new JTextField();
        field.setFont(UiTheme.font(Font.PLAIN, 13f));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        return field;
    }

    public static JPasswordField passwordField() {
        JPasswordField field = new JPasswordField();
        field.setFont(UiTheme.font(Font.PLAIN, 13f));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        return field;
    }

    public static JPanel formPanel() {
        JPanel panel = new JPanel(new GridLayout(0, 2, 12, 12));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        panel.setBackground(UiTheme.CARD);
        return panel;
    }

    public static void addFormRow(JPanel form, String label, JComponent field) {
        JLabel jLabel = new JLabel(label);
        jLabel.setFont(UiTheme.font(Font.PLAIN, 13f));
        jLabel.setForeground(UiTheme.TEXT);
        form.add(jLabel);
        form.add(field);
    }

    public static JPanel card() {
        JPanel panel = new JPanel();
        panel.setBackground(UiTheme.CARD);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(20, 20, 20, 20)));
        return panel;
    }

    public static JPanel actionRow() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);
        return row;
    }

    public static JScrollPane scroll(JTable table) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        scroll.getViewport().setBackground(UiTheme.CARD);
        return scroll;
    }

    public static void styleTable(JTable table) {
        table.setFont(UiTheme.font(Font.PLAIN, 13f));
        table.setRowHeight(34);
        table.setBackground(UiTheme.CARD);
        table.setForeground(UiTheme.TEXT);
        table.setGridColor(UiTheme.BORDER);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(new Color(0xDCFCE7));
        table.setSelectionForeground(UiTheme.TEXT);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JTableHeader header = table.getTableHeader();
        header.setFont(UiTheme.font(Font.BOLD, 12f));
        header.setBackground(UiTheme.PRIMARY);
        header.setForeground(Color.WHITE);
        header.setPreferredSize(new Dimension(0, 40));
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                    boolean focused, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(t, value, selected, focused, row, column);
                label.setFont(UiTheme.font(Font.BOLD, 12f));
                label.setBackground(UiTheme.PRIMARY);
                label.setForeground(Color.WHITE);
                label.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                return label;
            }
        });

        DefaultTableCellRenderer cell = new DefaultTableCellRenderer();
        cell.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        table.setDefaultRenderer(Object.class, cell);
    }

    public static DefaultTableModel tableModel(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Information", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Shows a modern confirmation dialog with styled primary/danger buttons.
     * Returns true if the user confirmed.
     */
    public static boolean confirm(Component parent, String message, String title, boolean danger) {
        Object[] options = {danger ? "Delete" : "Confirm", "Cancel"};
        int choice = JOptionPane.showOptionDialog(
                parent, message, title,
                JOptionPane.YES_NO_OPTION, danger ? JOptionPane.WARNING_MESSAGE : JOptionPane.QUESTION_MESSAGE,
                null, options, options[1]);
        return choice == JOptionPane.YES_OPTION;
    }
}
