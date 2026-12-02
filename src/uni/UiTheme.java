package uni;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.InputStream;
import javax.swing.BorderFactory;
import javax.swing.JButton;

public final class UiTheme {

    public static final Color PRIMARY = new Color(0x14532D);
    public static final Color PRIMARY_DARK = new Color(0x052E16);
    public static final Color PRIMARY_HOVER = new Color(0x1D7A3C);
    public static final Color ACCENT = new Color(0x16A34A);
    public static final Color ACCENT_DARK = new Color(0x15803D);
    public static final Color ACCENT_HOVER = new Color(0x22C55E);
    public static final Color BACKGROUND = new Color(0xF0FDF4);
    public static final Color CARD = Color.WHITE;
    public static final Color TEXT = new Color(0x052E16);
    public static final Color MUTED = new Color(0x4D6B57);
    public static final Color BORDER = new Color(0xD1FAE5);
    public static final Color DANGER = new Color(0xDC2626);
    public static final Color DANGER_HOVER = new Color(0xB91C1C);

    private static final String FAMILY = "Poppins";
    private static boolean loaded = false;

    static {
        String[] names = {
            "Poppins-Regular.ttf",
            "Poppins-Medium.ttf",
            "Poppins-SemiBold.ttf",
            "Poppins-Bold.ttf"
        };
        for (String name : names) {
            try (InputStream in = UiTheme.class.getResourceAsStream("/uni/fonts/" + name)) {
                if (in != null) {
                    Font font = Font.createFont(Font.TRUETYPE_FONT, in);
                    GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
                    loaded = true;
                }
            } catch (Exception ignored) {
            }
        }
    }

    private UiTheme() {
    }

    public static Font font(int style, float size) {
        Font base = new Font(loaded ? FAMILY : Font.SANS_SERIF, style, Math.round(size));
        return base.deriveFont(size);
    }

    public static void apply(Component component) {
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                apply(child);
            }
        }
        Font current = component.getFont();
        if (current != null) {
            component.setFont(font(current.getStyle(), current.getSize()));
        } else {
            component.setFont(font(Font.PLAIN, 13f));
        }
    }

    public static void styleButton(JButton button, boolean accent) {
        button.setFont(font(Font.BOLD, 13f));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setBackground(accent ? ACCENT : PRIMARY);
        button.setForeground(Color.WHITE);
        button.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
    }

    /**
     * Styles a button with a hover effect. The button transitions between its base
     * color and the hover color when the mouse enters/exits.
     */
    public static void styleHoverButton(JButton button, Color base, Color hover) {
        button.setFont(font(Font.BOLD, 13f));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setBackground(base);
        button.setForeground(Color.WHITE);
        button.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                button.setBackground(hover);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                button.setBackground(base);
            }
        });
    }
}
