package util;

import java.awt.Desktop;
import java.io.File;
import java.nio.file.Path;

public final class DesktopUtil {
    private DesktopUtil() {}

    public static boolean canOpenFolder() {
        return Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN);
    }

    public static void openFolder(Path dir) throws Exception {
        if (dir == null) return;
        File f = dir.toFile();
        if (!f.exists()) return;
        Desktop.getDesktop().open(f);
    }
}
