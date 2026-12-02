package uni;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.event.ActionListener;
import java.util.regex.Pattern;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

public abstract class ModulePanel extends JPanel {

    protected final boolean admin = Session.isAdmin();
    protected final DefaultTableModel model;
    protected final JTable table;
    protected final JTextField search = UiFactory.searchField();
    protected final JPanel actions = UiFactory.actionRow();
    protected final TableRowSorter<DefaultTableModel> sorter;

    private final String exportBaseName;

    protected ModulePanel(String title, String subtitle, String[] columns, String exportBaseName) {
        this.exportBaseName = exportBaseName;
        setLayout(new BorderLayout(0, 18));
        setBackground(UiTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        model = UiFactory.tableModel(columns);
        table = new JTable(model);
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        UiFactory.styleTable(table);

        JPanel top = new JPanel(new BorderLayout(0, 14));
        top.setOpaque(false);
        top.add(buildHeading(title, subtitle), BorderLayout.NORTH);
        top.add(buildToolbar(), BorderLayout.CENTER);

        add(top, BorderLayout.NORTH);
        add(UiFactory.scroll(table), BorderLayout.CENTER);
    }

    private JPanel buildHeading(String title, String subtitle) {
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));

        JPanel titleRow = new JPanel(new BorderLayout(12, 0));
        titleRow.setOpaque(false);
        titleRow.add(UiFactory.title(title), BorderLayout.WEST);
        titleRow.add(UiFactory.badge(Session.roleLabel().toUpperCase()), BorderLayout.EAST);

        heading.add(titleRow);
        heading.add(Box.createVerticalStrut(2));
        heading.add(UiFactory.subtitle(subtitle));
        return heading;
    }

    private JPanel buildToolbar() {
        JPanel bar = new JPanel();
        bar.setLayout(new BoxLayout(bar, BoxLayout.Y_AXIS));
        bar.setOpaque(false);

        JPanel left = UiFactory.actionRow();
        left.setAlignmentX(LEFT_ALIGNMENT);
        search.setMaximumSize(new java.awt.Dimension(320, 36));
        left.add(search);
        left.add(UiFactory.secondaryButton("Refresh", e -> refresh()));
        bar.add(left);

        if (Session.isStaff()) {
            actions.add(UiFactory.secondaryButton("Export CSV", e -> CsvExporter.export(table, exportBaseName)));
            actions.add(UiFactory.secondaryButton("Export Excel", e -> ExcelExporter.export(table, exportBaseName)));
        }
        actions.setAlignmentX(LEFT_ALIGNMENT);
        bar.add(Box.createVerticalStrut(8));
        bar.add(actions);

        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilter();
            }
        });
        return bar;
    }

    private void applyFilter() {
        String text = search.getText().trim();
        if (text.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(text)));
        }
    }

    protected JButton action(String text, boolean danger, ActionListener listener) {
        JButton button = danger
                ? UiFactory.dangerButton(text, listener)
                : UiFactory.primaryButton(text, listener);
        actions.add(button);
        return button;
    }

    public void refresh() {
        model.setRowCount(0);
        load();
    }

    protected abstract void load();
}
