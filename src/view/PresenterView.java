package view;

import controller.GameController;
import model.GameListener;
import model.GameModel;
import model.WordCard;
import repo.WordRepository;
import util.DesktopUtil;
import util.ScreenUtil;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.nio.file.Files;

public class PresenterView extends JFrame implements GameListener {

    /* ============================================================
       Theme / Branding Colors
       These colors define the consistent visual identity of the Presenter UI.
       ============================================================ */
    private static final Color WHITE = Color.decode("#FFFFFF");
    private static final Color RED   = Color.decode("#7E0101");
    private static final Color TEAL  = Color.decode("#078F9F");

    /* ============================================================
       Neutral UI Colors
       Used for text, borders, and general backgrounds.
       ============================================================ */
    private static final Color INK = new Color(22, 22, 22);
    private static final Color MUTED = new Color(85, 85, 85);
    private static final Color CARD_BORDER = new Color(225, 225, 225);
    private static final Color SOFT_BG = new Color(248, 248, 248);

    private final GameController controller;
    private final GameModel model;
    private final WordRepository repo;

    /* ============================================================
       Main Display Labels
       These show the current prompt and category on the Presenter screen.
       ============================================================ */
    private final JLabel wordLabel = new JLabel("", SwingConstants.CENTER);
    private final JLabel catLabel  = new JLabel("", SwingConstants.CENTER);

    /* ============================================================
       Status Badge
       Shows game state (Hidden/Revealed) and deck size.
       ============================================================ */
    private final JLabel statusBadge = new JLabel("", SwingConstants.CENTER);

    /* ============================================================
       Toggle Controls
       These options control what the Public screen can show and whether the
       Presenter shows an optional image preview.
       ============================================================ */
    private final JCheckBox showClueOnPublic = new JCheckBox("Show category on Public screen", true);
    private final JCheckBox showImagePreview = new JCheckBox("Show image preview on Presenter", true);

    /* ============================================================
       Image Preview Area
       Displays the optional image linked to the current word (Presenter only).
       ============================================================ */
    private final ImagePreviewPanel previewPanel = new ImagePreviewPanel();

    /* ============================================================
       Menu state (synced with Public window)
       ============================================================ */
    private JCheckBoxMenuItem keepOnTopItem;
    private JRadioButtonMenuItem borderlessItem;
    private JRadioButtonMenuItem exclusiveItem;

    public PresenterView(GameController controller, GameModel model, WordRepository repo) {
        super("Bible Charades — Presenter");
        this.controller = controller;
        this.model = model;
        this.repo = repo;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1150, 740));

        applySystemLAF();
        buildUI();
        installKeyBindings();

        onModelChanged();
    }

    /* ============================================================
       System Look & Feel
       Uses the native OS style (Windows/Mac/Linux) for better consistency.
       ============================================================ */
    private void applySystemLAF() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}
    }

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(14, 14));
        root.setBorder(new EmptyBorder(14, 14, 14, 14));
        root.setBackground(SOFT_BG);
        setContentPane(root);

        setJMenuBar(buildMenuBarStyled());

        /* ----------------------------
           Top header area
           ---------------------------- */
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);

        JLabel title = new JLabel("Presenter Console");
        title.setForeground(INK);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));

        // Keyboard reminder (centered)
        JLabel subtitle = new JLabel("← Prev   → Next   ↑ Reveal   ↓ Hide", SwingConstants.CENTER);
        subtitle.setForeground(MUTED);
        subtitle.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));

        JPanel titleWrap = new JPanel(new BorderLayout());
        titleWrap.setOpaque(false);
        titleWrap.add(title, BorderLayout.WEST);
        titleWrap.add(subtitle, BorderLayout.SOUTH);

        top.add(titleWrap, BorderLayout.CENTER);

        statusBadge.setOpaque(true);
        statusBadge.setBorder(new EmptyBorder(8, 12, 8, 12));
        statusBadge.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        top.add(statusBadge, BorderLayout.EAST);

        root.add(top, BorderLayout.NORTH);

        /* ----------------------------
           Center area: prompt card + image preview card
           ---------------------------- */
        JPanel centerWrap = new JPanel(new BorderLayout(14, 14));
        centerWrap.setOpaque(false);

        JPanel mainCard = cardPanel();
        mainCard.setLayout(new BorderLayout(10, 10));

        // Word prompt (large and centered)
        wordLabel.setForeground(INK);
        wordLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 46));
        wordLabel.setBorder(new EmptyBorder(10, 6, 0, 6));

        // Category label (smaller and centered)
        catLabel.setForeground(MUTED);
        catLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 18));
        catLabel.setBorder(new EmptyBorder(0, 6, 10, 6));

        JPanel wordArea = new JPanel(new GridLayout(2, 1, 0, 8));
        wordArea.setOpaque(false);
        wordArea.add(wordLabel);
        wordArea.add(catLabel);

        mainCard.add(wordArea, BorderLayout.CENTER);

        // Toggle row
        JPanel toggles = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0));
        toggles.setOpaque(false);

        styleCheckBox(showClueOnPublic);
        showClueOnPublic.setSelected(model.showClueOnPublic());
        showClueOnPublic.addItemListener(e -> controller.setShowClueOnPublic(showClueOnPublic.isSelected()));

        styleCheckBox(showImagePreview);
        showImagePreview.setSelected(true);
        showImagePreview.addItemListener(e -> {
            previewPanel.setVisible(showImagePreview.isSelected());
            previewPanel.getParent().revalidate();
            previewPanel.getParent().repaint();
        });

        toggles.add(showClueOnPublic);
        toggles.add(showImagePreview);

        mainCard.add(toggles, BorderLayout.SOUTH);
        centerWrap.add(mainCard, BorderLayout.CENTER);

        // Image preview card (Presenter-only)
        JPanel previewCard = cardPanel();
        previewCard.setLayout(new BorderLayout(10, 10));
        previewCard.setPreferredSize(new Dimension(380, 10));

        JLabel previewTitle = new JLabel("Word Image (optional)", SwingConstants.CENTER);
        previewTitle.setForeground(INK);
        previewTitle.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));

        previewPanel.setBorder(new CompoundBorder(
                new LineBorder(new Color(210, 210, 210), 1, true),
                new EmptyBorder(6, 6, 6, 6)
        ));

        previewCard.add(previewTitle, BorderLayout.NORTH);
        previewCard.add(previewPanel, BorderLayout.CENTER);

        centerWrap.add(previewCard, BorderLayout.EAST);

        root.add(centerWrap, BorderLayout.CENTER);

        /* ----------------------------
           Bottom area: control buttons
           ---------------------------- */
        JPanel controlsCard = cardPanel();
        controlsCard.setLayout(new BorderLayout(10, 10));

        JPanel buttonRow = new JPanel(new GridLayout(1, 5, 10, 10));
        buttonRow.setOpaque(false);

        JButton prev = tealOutlineButton("◀ Prev");
        JButton next = tealOutlineButton("Next ▶");
        JButton reveal = tealOutlineButton("Reveal");
        JButton hide = tealOutlineButton("Hide");
        JButton shuffle = tealOutlineButton("Shuffle Deck");

        prev.addActionListener(e -> controller.prev());
        next.addActionListener(e -> controller.next());
        reveal.addActionListener(e -> controller.reveal());
        hide.addActionListener(e -> controller.hide());
        shuffle.addActionListener(e -> {
            int ans = JOptionPane.showConfirmDialog(this, "Shuffle the entire deck?", "Shuffle",
                    JOptionPane.OK_CANCEL_OPTION);
            if (ans == JOptionPane.OK_OPTION) controller.shuffle();
        });

        buttonRow.add(prev);
        buttonRow.add(next);
        buttonRow.add(reveal);
        buttonRow.add(hide);
        buttonRow.add(shuffle);

        controlsCard.add(buttonRow, BorderLayout.CENTER);

        JLabel hint = new JLabel("Tip: Double-click the Public screen to toggle fullscreen.", SwingConstants.CENTER);
        hint.setForeground(MUTED);
        hint.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        controlsCard.add(hint, BorderLayout.SOUTH);

        root.add(controlsCard, BorderLayout.SOUTH);
    }

    /* ============================================================
       Menu Bar
       Provides word list management and Public display/window options.
       ============================================================ */
    private JMenuBar buildMenuBarStyled() {
        JMenuBar mb = new JMenuBar();
        mb.setBorder(new MatteBorder(0, 0, 1, 0, CARD_BORDER));
        mb.setBackground(WHITE);

        JMenu words = new JMenu("Words");
        JMenuItem manage = new JMenuItem("Manage Word List…");
        JMenuItem clearAll = new JMenuItem("Clear All (Empty Database)");
        JMenuItem reset = new JMenuItem("Reset to Defaults");
        JMenuItem openFolder = new JMenuItem("Open Data Folder");

        manage.addActionListener(e -> {
            ManageWordsFrame dlg = new ManageWordsFrame(this, repo, controller::listChangedReload);
            dlg.setLocationRelativeTo(this);
            dlg.setVisible(true);
        });

        clearAll.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "This will DELETE all categories and words from your local database file.\n\n" +
                            "You can restore the preset lists using \"Reset to Defaults\".\n\n" +
                            "Are you sure you want to clear everything?",
                    "Confirm Clear All",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );
            if (confirm == JOptionPane.OK_OPTION) {
                try {
                    repo.clearAll();
                    controller.listChangedReload();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this,
                            "Clear failed:\n" + ex.getMessage(),
                            "Error",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        reset.addActionListener(e -> {
            int choice = JOptionPane.showConfirmDialog(this,
                    "Reset the local word list to the original defaults?\n(This overwrites your current list.)",
                    "Confirm Reset", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice == JOptionPane.OK_OPTION) {
                try {
                    repo.seedDefaultsFromSpec();
                    repo.save();
                    controller.listChangedReload();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Reset failed:\n" + ex.getMessage(),
                            "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        openFolder.addActionListener(e -> {
            try {
                DesktopUtil.openFolder(repo.getDataDir());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this,
                        "Couldn't open folder:\n" + repo.getDataDir(),
                        "Open Folder", JOptionPane.INFORMATION_MESSAGE);
            }
        });

        words.add(manage);
        words.addSeparator();
        words.add(clearAll);
        words.add(reset);
        words.addSeparator();
        words.add(openFolder);

        JMenu view = new JMenu("View");

        JMenu sendTo = new JMenu("Send Public Window to…");
        GraphicsDevice[] devices = ScreenUtil.devices();
        for (int i = 0; i < devices.length; i++) {
            final int idx = i;
            JMenuItem item = new JMenuItem("Screen " + i + (ScreenUtil.isPrimary(devices[i]) ? " (Primary)" : ""));
            item.addActionListener(e -> controller.sendPublicToScreen(idx, true));
            sendTo.add(item);
        }

        JMenuItem toggleFullscreen = new JMenuItem("Toggle Public Fullscreen");
        toggleFullscreen.addActionListener(e -> controller.togglePublicFullscreen());

        keepOnTopItem = new JCheckBoxMenuItem("Keep Public On Top", true);
        keepOnTopItem.addActionListener(e -> controller.setPublicAlwaysOnTop(keepOnTopItem.isSelected()));

        JMenu mode = new JMenu("Public Window Mode");
        ButtonGroup group = new ButtonGroup();
        borderlessItem = new JRadioButtonMenuItem("Borderless Fullscreen (Recommended)", true);
        exclusiveItem  = new JRadioButtonMenuItem("Exclusive Fullscreen", false);
        group.add(borderlessItem);
        group.add(exclusiveItem);
        mode.add(borderlessItem);
        mode.add(exclusiveItem);

        borderlessItem.addActionListener(e -> controller.setPublicExclusiveMode(false));
        exclusiveItem.addActionListener(e -> controller.setPublicExclusiveMode(true));

        view.add(sendTo);
        view.addSeparator();
        view.add(toggleFullscreen);
        view.add(keepOnTopItem);
        view.add(mode);

        mb.add(words);
        mb.add(view);
        return mb;
    }

    /* ============================================================
       Keyboard Bindings
       These allow the Presenter to control the deck without using the mouse.
       ============================================================ */
    private void installKeyBindings() {
        JComponent root = (JComponent) getContentPane();
        InputMap im = root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = root.getActionMap();

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0), "prev");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0), "next");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_UP, 0), "reveal");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, 0), "hide");

        am.put("prev", new AbstractAction() { public void actionPerformed(ActionEvent e) { controller.prev(); }});
        am.put("next", new AbstractAction() { public void actionPerformed(ActionEvent e) { controller.next(); }});
        am.put("reveal", new AbstractAction() { public void actionPerformed(ActionEvent e) { controller.reveal(); }});
        am.put("hide", new AbstractAction() { public void actionPerformed(ActionEvent e) { controller.hide(); }});
    }

    /* ============================================================
       Model Listener
       Called whenever the game model changes (navigation, reveal/hide, etc).
       ============================================================ */
    @Override
    public void onModelChanged() {
        WordCard cur = controller.current();
        if (cur == null) {
            wordLabel.setText("No words loaded");
            catLabel.setText("Add words using Words → Manage Word List…");
            setStatus(false, "Deck size: 0");
            previewPanel.setImage(null, "No image");
            return;
        }

        wordLabel.setText(cur.word);
        catLabel.setText("Category: " + cur.category);

        boolean revealed = controller.isRevealed();
        setStatus(revealed, "Deck size: " + controller.deckSize());

        if (keepOnTopItem != null) keepOnTopItem.setSelected(controller.isPublicAlwaysOnTop());
        if (borderlessItem != null && exclusiveItem != null) {
            boolean ex = controller.isPublicExclusiveMode();
            borderlessItem.setSelected(!ex);
            exclusiveItem.setSelected(ex);
        }

        // Load and show the word's optional image on the Presenter (if enabled)
        if (showImagePreview.isSelected() && cur.hasImage()) {
            try {
                var p = repo.resolveLocalAsset(cur.imageRelPath);
                if (p != null && Files.exists(p)) {
                    BufferedImage img = ImageIO.read(p.toFile());
                    previewPanel.setImage(img, null);
                } else {
                    previewPanel.setImage(null, "Image missing");
                }
            } catch (Exception ex) {
                previewPanel.setImage(null, "Failed to load image");
            }
        } else {
            previewPanel.setImage(null, "No image for this word");
        }
    }

    /* ============================================================
       Status badge formatting
       Uses color to communicate game state quickly.
       ============================================================ */
    private void setStatus(boolean revealed, String text) {
        statusBadge.setText((revealed ? "REVEALED" : "HIDDEN") + "  •  " + text);
        statusBadge.setForeground(WHITE);
        statusBadge.setBackground(revealed ? RED : TEAL);
    }

    /* ============================================================
       Card panel helper
       Provides consistent padding and border styling.
       ============================================================ */
    private JPanel cardPanel() {
        JPanel p = new JPanel();
        p.setBackground(WHITE);
        p.setBorder(new CompoundBorder(
                new LineBorder(CARD_BORDER, 1, true),
                new EmptyBorder(14, 14, 14, 14)
        ));
        return p;
    }

    private void styleCheckBox(JCheckBox cb) {
        cb.setOpaque(false);
        cb.setForeground(INK);
        cb.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        cb.setFocusPainted(false);
        cb.setIconTextGap(8);
    }

    /* ============================================================
       Teal Outline Button
       Fixes common Swing hover artifacts by explicitly painting a clean
       background on every repaint, then letting Swing draw the label.
       ============================================================ */
    private JButton tealOutlineButton(String text) {
        JButton b = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                    // Always clear and paint the background first (prevents ghosting)
                    g2.setColor(getBackground());
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                } finally {
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };

        b.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        b.setForeground(TEAL);
        b.setBackground(WHITE);

        b.setFocusPainted(false);
        b.setBorder(new CompoundBorder(
                new LineBorder(TEAL, 2, true),
                new EmptyBorder(10, 18, 10, 18)
        ));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        // Background is painted manually above, so these remain disabled for consistency
        b.setContentAreaFilled(false);
        b.setOpaque(false);

        b.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                b.setBackground(new Color(7, 143, 159, 20));
                b.repaint();
            }
            @Override public void mouseExited(MouseEvent e) {
                b.setBackground(WHITE);
                b.repaint();
            }
        });

        return b;
    }

    /* ============================================================
       ImagePreviewPanel
       Draws a preview image scaled to fit the available space.
       If no image is available, it displays a short message.
       ============================================================ */
    private static class ImagePreviewPanel extends JPanel {
        private BufferedImage image;
        private String message;

        public ImagePreviewPanel() {
            setOpaque(true);
            setBackground(new Color(245, 245, 245));
        }

        public void setImage(BufferedImage img, String msg) {
            this.image = img;
            this.message = msg;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();

                if (image == null) {
                    String text = (message == null) ? "No image" : message;
                    g2.setColor(new Color(90, 90, 90));
                    g2.setFont(getFont().deriveFont(Font.PLAIN, 13f));
                    FontMetrics fm = g2.getFontMetrics();
                    int tw = fm.stringWidth(text);
                    g2.drawString(text, (w - tw) / 2, h / 2);
                    return;
                }

                int imgW = image.getWidth();
                int imgH = image.getHeight();

                double scale = Math.min((w - 16) / (double) imgW, (h - 16) / (double) imgH);
                scale = Math.max(scale, 0.01);

                int drawW = (int) (imgW * scale);
                int drawH = (int) (imgH * scale);

                int x = (w - drawW) / 2;
                int y = (h - drawH) / 2;

                g2.drawImage(image, x, y, drawW, drawH, null);
            } finally {
                g2.dispose();
            }
        }
    }
}