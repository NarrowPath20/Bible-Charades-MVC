package util;

import java.awt.*;

public final class ScreenUtil {
    private ScreenUtil() {}

    public static GraphicsDevice[] devices() {
        return GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices();
    }

    public static int clampScreenIndex(int idx) {
        GraphicsDevice[] ds = devices();
        if (ds.length == 0) return 0;
        if (idx < 0) return 0;
        if (idx >= ds.length) return ds.length - 1;
        return idx;
    }

    public static Rectangle boundsOf(int screenIndex) {
        GraphicsDevice[] ds = devices();
        if (ds.length == 0) return new Rectangle(0, 0, 1280, 720);
        int i = clampScreenIndex(screenIndex);
        return ds[i].getDefaultConfiguration().getBounds();
    }

    public static int primaryIndex() {
        GraphicsDevice primary = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        GraphicsDevice[] ds = devices();
        for (int i = 0; i < ds.length; i++) {
            if (ds[i] == primary) return i;
        }
        return 0;
    }

    public static boolean isPrimary(GraphicsDevice d) {
        return d == GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
    }
}
