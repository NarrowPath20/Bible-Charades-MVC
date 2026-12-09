package util;

import javax.swing.*;
import java.awt.*;

public final class WindowModeUtil {
    private WindowModeUtil() {}

    /** Borderless fullscreen: undecorated window stretched to screen bounds (recommended). */
    public static void setBorderlessFullscreen(JFrame frame, int screenIndex) {
        GraphicsDevice[] ds = ScreenUtil.devices();
        if (ds.length == 0) return;

        int idx = ScreenUtil.clampScreenIndex(screenIndex);
        GraphicsDevice device = ds[idx];
        Rectangle b = device.getDefaultConfiguration().getBounds();

        // If frame is in exclusive mode, release it first
        if (device.getFullScreenWindow() == frame) {
            device.setFullScreenWindow(null);
        }

        // Rebuild frame decoration state properly
        frame.dispose();
        frame.setUndecorated(true);
        frame.setResizable(false);
        frame.setVisible(true);

        frame.setBounds(b);
        safeAlwaysOnTop(frame, true);
        frame.setExtendedState(JFrame.NORMAL);
        frame.toFront();
    }

    /** Exclusive fullscreen: uses GraphicsDevice#setFullScreenWindow (can be picky). */
    public static void setExclusiveFullscreen(JFrame frame, int screenIndex) {
        GraphicsDevice[] ds = ScreenUtil.devices();
        if (ds.length == 0) return;

        int idx = ScreenUtil.clampScreenIndex(screenIndex);
        GraphicsDevice device = ds[idx];

        frame.dispose();
        frame.setUndecorated(true);
        frame.setResizable(false);
        device.setFullScreenWindow(frame);
        frame.setVisible(true);
        safeAlwaysOnTop(frame, true);
        frame.toFront();
    }

    /** Exit fullscreen back to windowed mode (centered). */
    public static void exitFullscreen(JFrame frame, int screenIndex, Dimension windowSize) {
        GraphicsDevice[] ds = ScreenUtil.devices();
        if (ds.length == 0) return;

        int idx = ScreenUtil.clampScreenIndex(screenIndex);
        GraphicsDevice device = ds[idx];
        Rectangle b = device.getDefaultConfiguration().getBounds();

        // Release exclusive fullscreen if held
        try { if (device.getFullScreenWindow() == frame) device.setFullScreenWindow(null); }
        catch (Exception ignored) {}

        frame.dispose();
        frame.setUndecorated(false);
        frame.setResizable(true);
        frame.setVisible(true);

        int w = windowSize != null ? windowSize.width : 1000;
        int h = windowSize != null ? windowSize.height : 700;
        frame.setSize(w, h);

        frame.setLocation(b.x + (b.width - w) / 2, b.y + (b.height - h) / 2);
    }

    public static void safeAlwaysOnTop(Window w, boolean onTop) {
        try { w.setAlwaysOnTop(onTop); } catch (Exception ignored) {}
    }
}

