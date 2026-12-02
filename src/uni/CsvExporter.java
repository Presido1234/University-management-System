package uni;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.table.TableModel;

public final class CsvExporter {

    private CsvExporter() {
    }

    public static void export(JTable table, String baseName) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export CSV");
        chooser.setSelectedFile(new File(baseName + ".csv"));
        if (chooser.showSaveDialog(table) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) {
            file = new File(file.getParentFile(), file.getName() + ".csv");
        }

        TableModel model = table.getModel();
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            StringBuilder header = new StringBuilder();
            for (int col = 0; col < model.getColumnCount(); col++) {
                if (col > 0) {
                    header.append(',');
                }
                header.append(escape(model.getColumnName(col)));
            }
            writer.write(header.toString());
            writer.newLine();

            for (int row = 0; row < model.getRowCount(); row++) {
                StringBuilder line = new StringBuilder();
                for (int col = 0; col < model.getColumnCount(); col++) {
                    if (col > 0) {
                        line.append(',');
                    }
                    Object value = model.getValueAt(row, col);
                    line.append(escape(value == null ? "" : value.toString()));
                }
                writer.write(line.toString());
                writer.newLine();
            }

            JOptionPane.showMessageDialog(table, "Exported to:\n" + file.getAbsolutePath());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(table, "Export failed: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String escape(String value) {
        String escaped = value.replace("\"", "\"\"");
        if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n")) {
            return "\"" + escaped + "\"";
        }
        return escaped;
    }
}
