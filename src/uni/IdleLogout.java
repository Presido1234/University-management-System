package uni;

import java.awt.AWTEvent;
import java.awt.Toolkit;
import java.awt.event.AWTEventListener;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.Timer;

/** Signs the user out after a period of inactivity (PDF section 8). */
public final class IdleLogout {

    private static final long TIMEOUT_MS = 15L * 60L * 1000L;
    private static final int CHECK_MS = 30 * 1000;

    private static JFrame frame;
    private static long lastActivity = System.currentTimeMillis();
    private static Timer timer;
    private static AWTEventListener listener;
    private static boolean installed;

    private IdleLogout() {
    }

    public static void install(JFrame dashboard) {
        frame = dashboard;
        lastActivity = System.currentTimeMillis();
        if (installed) {
            if (timer != null) {
                timer.restart();
            }
            return;
        }
        installed = true;
        listener = (AWTEvent event) -> lastActivity = System.currentTimeMillis();
        Toolkit.getDefaultToolkit().addAWTEventListener(listener,
                AWTEvent.MOUSE_EVENT_MASK | AWTEvent.KEY_EVENT_MASK | AWTEvent.MOUSE_MOTION_EVENT_MASK);
        timer = new Timer(CHECK_MS, e -> check());
        timer.start();
    }

    private static void check() {
        if (frame == null || !frame.isDisplayable()) {
            return;
        }
        if (System.currentTimeMillis() - lastActivity < TIMEOUT_MS) {
            return;
        }
        if (timer != null) {
            timer.stop();
        }
        frame.dispose();
        Session.clear();
        JOptionPane.showMessageDialog(null,
                "You have been signed out because you were inactive for 15 minutes.");
        new loginpage().setVisible(true);
    }

    public static void stop() {
        if (timer != null) {
            timer.stop();
        }
        if (listener != null) {
            Toolkit.getDefaultToolkit().removeAWTEventListener(listener);
            listener = null;
        }
        installed = false;
        frame = null;
    }
}
