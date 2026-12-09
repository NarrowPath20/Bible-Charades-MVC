package view;

import controller.Direction;
import controller.GameController;
import model.GameListener;
import model.GameModel;
import model.WordCard;
import repo.WordRepository;
import util.ScreenUtil;
import util.WindowModeUtil;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.nio.file.Files;

public class PublicView extends JFrame implements GameListener {
    private final GameController controller;
    private final GameModel model;
    private final WordRepository repo;

    private final FitText header = new FitText()
            .withWeight(Font.BOLD).withMinPt(18f).withMaxPt(220f);
    private final FitText main = new FitText()
            .withWeight(Font.BOLD).withMinPt(24f).withMaxPt(320f);

    private boolean isFullscreen = false;
    private boolean exclusiveMode = false; // default borderless
    private int currentScreenIndex = 0;

    // Slide animation
    private javax.swing.Timer slideTimer;
    private int slideOffset;
    private int slideStep;

    // NEW: background painter panel
    private final BackgroundPanel root = new BackgroundPanel();

    public PublicView(GameController controller, GameModel model, WordRepository repo) {
        super("Bible Charades — Public");
        this.controller = controller;
        this.model = model;
        this.repo = repo;

        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(900, 600));
        setAlwaysOnTop(true);

        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {}
            @Override public void windowIconified(WindowEvent e) {
                SwingUtilities.invokeLater(() -> setExtendedState(JFrame.NORMAL));
            }
        });

        buildUI();
        onModelChanged();
    }

    private void buildUI() {
        root.setLayout(new BorderLayout());
        root.setBackgroundColor(Color.BLACK);
        setContentPane(root);

        header.setForeground(new Color(240, 240, 240));
        header.setBorder(new CompoundBorder(
                new EmptyBorder(18, 28, 12, 28),
                new MatteBorder(0, 0, 2, 0, new Color(255, 255, 255, 40))
        ));

        main.setForeground(Color.WHITE);
        main.setBorder(new EmptyBorder(24, 28, 24, 28));

        root.add(header, BorderLayout.NORTH);
        root.add(main, BorderLayout.CENTER);

        root.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e) && e.getClickCount() == 2) {
                    toggleFullscreen();
                }
            }
        });
    }

    // --- Public window behavior ---

    public void setExclusiveMode(boolean exclusive) {
        if (this.exclusiveMode == exclusive) return;
        this.exclusiveMode = exclusive;
        if (isFullscreen) setFullscreen(false);
        setFullscreen(true);
    }

    public boolean isExclusiveMode() { return exclusiveMode; }

    public void setAlwaysOnTopSafe(boolean onTop) {
        WindowModeUtil.safeAlwaysOnTop(this, onTop);
    }

    public void moveToScreen(int screenIndex, boolean goFullscreen) {
        currentScreenIndex = ScreenUtil.clampScreenIndex(screenIndex);

        if (isFullscreen) setFullscreen(false);

        Rectangle b = ScreenUtil.boundsOf(currentScreenIndex);
        setLocation(b.x + 80, b.y + 80);
        setSize(1000, 700);

        if (goFullscreen) setFullscreen(true);
        else setVisible(true);
    }

    public void toggleFullscreen() { setFullscreen(!isFullscreen); }

    private void setFullscreen(boolean fullscreen) {
        if (fullscreen) {
            if (exclusiveMode) {
                WindowModeUtil.setExclusiveFullscreen(this, currentScreenIndex);
            } else {
                WindowModeUtil.setBorderlessFullscreen(this, currentScreenIndex);
            }
            isFullscreen = true;
        } else {
            WindowModeUtil.exitFullscreen(this, currentScreenIndex, new Dimension(1000, 700));
            isFullscreen = false;
        }
    }

    // --- Slide animation API ---
    public void playSlide(Direction dir) {
        int width = getContentPane().getWidth();
        if (width <= 0) return;

        slideOffset = (dir == Direction.RIGHT) ? width : -width;
        main.setOffsetX(slideOffset);

        int durationMs = 250;
        int fps = 60;
        int ticks = Math.max(4, durationMs * fps / 1000);
        slideStep = -slideOffset / ticks;

        if (slideTimer != null && slideTimer.isRunning()) slideTimer.stop();

        slideTimer = new javax.swing.Timer(1000 / fps, e -> {
            int next = main.getOffsetX() + slideStep;
            boolean done = (slideStep > 0 && next >= 0) || (slideStep < 0 && next <= 0);
            main.setOffsetX(done ? 0 : next);
            if (done) slideTimer.stop();
        });
        slideTimer.start();
    }

    @Override
    public void onModelChanged() {
        WordCard cur = controller.current();
        if (cur == null) {
            header.setText("");
            main.setText("No words loaded");
            root.setBackgroundImage(null);
            root.setBackgroundColor(Color.DARK_GRAY);
            return;
        }

        if (controller.showClueOnPublic()) header.setText("Category: " + cur.category);
        else header.setText("");

        if (controller.isRevealed()) {
            main.setText(cur.word);

            // NEW: if revealed + has image -> use it as background
            BufferedImage bg = tryLoadImageFor(cur);
            if (bg != null) {
                root.setBackgroundImage(bg);
                // give a darker overlay effect by using a darker "tint" color (panel draws overlay)
                root.setBackgroundColor(new Color(0, 0, 0));
            } else {
                root.setBackgroundImage(null);
                root.setBackgroundColor(new Color(20, 90, 40));
            }
        } else {
            main.setText("Guess!");
            root.setBackgroundImage(null);
            root.setBackgroundColor(new Color(40, 40, 70));
        }

        main.setOffsetX(0);
        root.repaint();
    }

    private BufferedImage tryLoadImageFor(WordCard card) {
        try {
            if (card == null || !card.hasImage()) return null;
            var p = repo.resolveLocalAsset(card.imageRelPath);
            if (p == null || !Files.exists(p)) return null;
            return ImageIO.read(p.toFile());
        } catch (Exception ignored) {
            return null;
        }
    }

    // ============================================================
    // Background panel (draw image scaled to fill + subtle dark overlay)
    // ============================================================
    private static class BackgroundPanel extends JPanel {
        private BufferedImage bg;
        private Color bgColor = Color.BLACK;

        public void setBackgroundImage(BufferedImage img) {
            this.bg = img;
        }

        public void setBackgroundColor(Color c) {
            this.bgColor = (c == null) ? Color.BLACK : c;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                int w = getWidth();
                int h = getHeight();

                // Base color fill
                g2.setColor(bgColor);
                g2.fillRect(0, 0, w, h);

                if (bg != null) {
                    // Scale-to-fill (cover)
                    int iw = bg.getWidth();
                    int ih = bg.getHeight();
                    if (iw > 0 && ih > 0) {
                        double scale = Math.max(w / (double) iw, h / (double) ih);
                        int dw = (int) (iw * scale);
                        int dh = (int) (ih * scale);
                        int x = (w - dw) / 2;
                        int y = (h - dh) / 2;

                        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                        g2.drawImage(bg, x, y, dw, dh, null);

                        // Dark overlay so white text reads well
                        g2.setColor(new Color(0, 0, 0, 120));
                        g2.fillRect(0, 0, w, h);
                    }
                }
            } finally {
                g2.dispose();
            }
        }
    }
}
