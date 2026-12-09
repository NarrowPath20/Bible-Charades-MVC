package util;

import java.awt.*;
import javax.swing.JFrame;

import view.PublicView;

public class DisplayUtil {

    public static void initialPlaceWindows(JFrame presenter, PublicView publicView) {
        GraphicsDevice[] devices =
                GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices();

        if (devices.length >= 2) {
            int primaryIdx = primaryIndex(devices);
            int publicIdx = (primaryIdx == 0 && devices.length > 1)
                    ? 1
                    : (primaryIdx == 1 ? 0 : 1);

            Rectangle pb = devices[primaryIdx]
                    .getDefaultConfiguration()
                    .getBounds();

            presenter.setSize(1100, 700);
            presenter.setLocation(
                    pb.x + (pb.width - presenter.getWidth()) / 2,
                    pb.y + (pb.height - presenter.getHeight()) / 2
            );

            publicView.moveToScreen(publicIdx, true);
        } else {
            Dimension scr = Toolkit.getDefaultToolkit().getScreenSize();

            presenter.setSize(1000, 650);
            presenter.setLocation(
                    (scr.width - presenter.getWidth()) / 2 - 250,
                    (scr.height - presenter.getHeight()) / 2
            );

            publicView.setSize(900, 600);
            publicView.setLocation(
                    (scr.width - publicView.getWidth()) / 2 + 250,
                    (scr.height - publicView.getHeight()) / 2
            );
        }
    }

    public static boolean isPrimary(GraphicsDevice d) {
        return d == GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getDefaultScreenDevice();
    }

    public static int primaryIndex(GraphicsDevice[] devices) {
        GraphicsDevice primary =
                GraphicsEnvironment
                        .getLocalGraphicsEnvironment()
                        .getDefaultScreenDevice();

        for (int i = 0; i < devices.length; i++) {
            if (devices[i] == primary) return i;
        }
        return 0;
    }
}
