package uni;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;

public final class Departments {

    public static final class Item {

        public final String code;
        public final String name;

        public Item(String code, String name) {
            this.code = code;
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    private Departments() {
    }

    public static List<Item> list() {
        List<Item> items = new ArrayList<>();
        String sql = "SELECT DISTINCT d.dcode, d.dname FROM course c "
                + "JOIN department d ON d.dcode = c.dept_code ORDER BY d.dname";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                items.add(new Item(rs.getString("dcode"), rs.getString("dname")));
            }
        } catch (SQLException e) {
            System.err.println("Could not load course departments: " + e.getMessage());
        }
        if (items.isEmpty()) {
            String fallback = "SELECT dcode, dname FROM department ORDER BY dname";
            try (Connection conn = DBConnection.getConnection();
                    PreparedStatement ps = conn.prepareStatement(fallback);
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(new Item(rs.getString("dcode"), rs.getString("dname")));
                }
            } catch (SQLException ignored) {
            }
        }
        if (items.isEmpty()) {
            items.add(new Item("CSC", "Computer Science"));
        }
        return items;
    }

    public static JComboBox<Item> comboBox() {
        JComboBox<Item> box = new JComboBox<>();
        for (Item item : list()) {
            box.addItem(item);
        }
        return box;
    }

    public static void select(JComboBox<Item> box, String code) {
        if (code == null) {
            return;
        }
        for (int i = 0; i < box.getItemCount(); i++) {
            if (code.equalsIgnoreCase(box.getItemAt(i).code)) {
                box.setSelectedIndex(i);
                return;
            }
        }
    }

    public static Item selected(JComboBox<Item> box) {
        return (Item) box.getSelectedItem();
    }
}
