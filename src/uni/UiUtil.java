package uni;

import java.net.URL;
import javax.swing.ImageIcon;

public final class UiUtil {

    private UiUtil() {
    }

    public static ImageIcon loadIcon(String path) {
        URL url = UiUtil.class.getResource(path);
        return url == null ? null : new ImageIcon(url);
    }
}
