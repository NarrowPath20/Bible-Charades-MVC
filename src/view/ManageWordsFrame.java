package view;

import repo.WordRepository;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.util.Locale;

public class ManageWordsFrame extends JFrame {

    // Brand palette
    private static final Color WHITE = Color.decode("#FFFFFF");
    private static final Color TEAL  = Color.decode("#078F9F");

    // Neutrals
    private static final Color INK = new Color(22, 22, 22);
    private static final Color MUTED = new Color(85, 85, 85);
    private static final Color CARD_BORDER = new Color(225, 225, 225);
    private static final Color SOFT_BG = new Color(248, 248, 248);

    // Markers for word list display
    private static final String HAS_IMG = "✅ ";
    private static final String NO_IMG  = "⬜ ";

    private final WordRepository repo;
    private final Runnable onChange;

    private final DefaultListModel<String> catsModel = new DefaultListModel<>();
    private final JList<String> catsList = new JList<>(catsModel);

    private final DefaultListModel<String> wordsModel = new DefaultListModel<>();
    private final JList<String> wordsList = new JList<>(wordsModel);

    public ManageWordsFrame(Frame owner, WordRepository repo, Runnable onChange) {
        super("Manage Word List");
        this.repo = repo;
        this.onChange = onChange;

        applySystemLAF();

        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        setResizable(true);

        setMinimumSize(new Dimension(900, 520));
        setPreferredSize(new Dimension(1200, 720));

        buildUI();
        loadFromRepo();

        pack();
        setLocationRelativeTo(owner);
    }

    private void applySystemLAF() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}
    }

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(new EmptyBorder(12, 12, 12, 12));
        root.setBackground(SOFT_BG);
        setContentPane(root);

        // ---- Header ----
        JLabel title = new JLabel("Manage Word List", SwingConstants.LEFT);
        title.setForeground(INK);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));

        JLabel subtitle = new JLabel(
                "Add categories and words. Optionally attach images to reveal on the Public screen.",
                SwingConstants.LEFT
        );
        subtitle.setForeground(MUTED);
        subtitle.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.SOUTH);
        root.add(header, BorderLayout.NORTH);

        // ---- Left card: Categories ----
        JPanel leftCard = cardPanel();
        leftCard.setLayout(new BorderLayout(8, 8));

        JLabel catTitle = new JLabel("Categories");
        catTitle.setForeground(INK);
        catTitle.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        leftCard.add(catTitle, BorderLayout.NORTH);

        styleList(catsList);
        catsList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        leftCard.add(new JScrollPane(catsList), BorderLayout.CENTER);

        JButton addCat = tealOutlineButton("Add");
        JButton renCat = tealOutlineButton("Rename");
        JButton delCat = tealOutlineButton("Delete");

        JPanel catBtns = new JPanel(new GridLayout(1, 3, 10, 10));
        catBtns.setOpaque(false);
        catBtns.add(addCat);
        catBtns.add(renCat);
        catBtns.add(delCat);
        leftCard.add(catBtns, BorderLayout.SOUTH);

        // ---- Right card: Words + Controls (50/50 vertical split) ----
        JPanel rightCard = cardPanel();
        rightCard.setLayout(new BorderLayout(8, 8));

        JLabel wordTitle = new JLabel("Words in Category");
        wordTitle.setForeground(INK);
        wordTitle.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        rightCard.add(wordTitle, BorderLayout.NORTH);

        // Word list panel (top 50%)
        styleList(wordsList);
        wordsList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        wordsList.setCellRenderer(new WordCellRenderer());
        wordsList.setFixedCellHeight(28);

        JScrollPane wordsScroll = new JScrollPane(wordsList);
        wordsScroll.setBorder(new LineBorder(new Color(210, 210, 210), 1, true));

        JPanel wordListPanel = new JPanel(new BorderLayout());
        wordListPanel.setOpaque(false);
        wordListPanel.add(wordsScroll, BorderLayout.CENTER);

        // Buttons panel (bottom 50%) — GRID THAT EXPANDS FIRST, SCROLLS ONLY IF NEEDED
        ButtonsGrid buttonsGrid = new ButtonsGrid();
        buttonsGrid.setOpaque(false);

        JButton addWord   = tealOutlineButton("Add");
        JButton delWord   = tealOutlineButton("Delete");
        JButton setImg    = tealOutlineButton("Set Image");
        JButton clrImg    = tealOutlineButton("Clear Image");
        JButton refresh   = tealOutlineButton("Refresh");
        JButton close     = tealOutlineButton("Close");

        JButton setCatImg = tealOutlineButton("Set Category Image");
        JButton clrCatImg = tealOutlineButton("Clear Category Images");

        JLabel legend = new JLabel(HAS_IMG + "has image    " + NO_IMG + "no image");
        legend.setForeground(MUTED);
        legend.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));

        // Grid layout: 3 columns, 3 rows (uses space cleanly)
        buttonsGrid.setGrid(new Component[][]{
                { addWord, delWord, setImg },
                { clrImg,  refresh, close },
                { setCatImg, clrCatImg, legend }
        });

        JScrollPane buttonsScroll = new JScrollPane(
                buttonsGrid,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER
        );
        buttonsScroll.setBorder(null);
        buttonsScroll.getVerticalScrollBar().setUnitIncrement(16);

        // Keep viewport background consistent
        buttonsScroll.getViewport().setOpaque(false);
        buttonsScroll.setOpaque(false);

        JPanel buttonsPanel = new JPanel(new BorderLayout());
        buttonsPanel.setOpaque(false);
        buttonsPanel.add(buttonsScroll, BorderLayout.CENTER);

        // Split right side 50/50 (word list vs buttons)
        JSplitPane rightSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, wordListPanel, buttonsPanel);
        rightSplit.setResizeWeight(0.5);
        rightSplit.setBorder(null);
        SwingUtilities.invokeLater(() -> rightSplit.setDividerLocation(0.5));

        rightCard.add(rightSplit, BorderLayout.CENTER);

        // ---- Main split 50/50 between categories and words ----
        JSplitPane mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftCard, rightCard);
        mainSplit.setResizeWeight(0.5);
        mainSplit.setBorder(null);
        SwingUtilities.invokeLater(() -> mainSplit.setDividerLocation(0.5));

        root.add(mainSplit, BorderLayout.CENTER);

        /* ============================================================
           Listeners / Actions
           ============================================================ */

        catsList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) loadWordsForSelectedCat();
        });

        // Category actions
        addCat.addActionListener(e -> {
            String name = JOptionPane.showInputDialog(this, "New category name:");
            if (name != null) try {
                repo.addCategory(name);
                loadFromRepo();
                selectCategory(name);
                onChange.run();
            } catch (IOException ex) { showError(ex); }
        });

        renCat.addActionListener(e -> {
            String oldName = catsList.getSelectedValue();
            if (oldName == null) return;
            String newName = JOptionPane.showInputDialog(this, "Rename category:", oldName);
            if (newName != null) try {
                repo.renameCategory(oldName, newName);
                loadFromRepo();
                selectCategory(newName);
                onChange.run();
            } catch (IOException ex) { showError(ex); }
        });

        delCat.addActionListener(e -> {
            String name = catsList.getSelectedValue();
            if (name == null) return;
            int confirm = JOptionPane.showConfirmDialog(this,
                    "Delete category \"" + name + "\" and all its words?",
                    "Confirm Delete", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
            if (confirm == JOptionPane.OK_OPTION) try {
                repo.removeCategory(name);
                loadFromRepo();
                onChange.run();
            } catch (IOException ex) { showError(ex); }
        });

        // Word actions
        addWord.addActionListener(e -> {
            String cat = catsList.getSelectedValue();
            if (cat == null) {
                JOptionPane.showMessageDialog(this, "Select a category first.");
                return;
            }
            String word = JOptionPane.showInputDialog(this, "Add word to \"" + cat + "\":");
            if (word != null) try {
                repo.addWord(cat, word);
                loadWordsForSelectedCat();
                onChange.run();
            } catch (IOException ex) { showError(ex); }
        });

        delWord.addActionListener(e -> {
            String cat = catsList.getSelectedValue();
            String word = wordsList.getSelectedValue();
            if (cat == null || word == null) return;
            int confirm = JOptionPane.showConfirmDialog(this,
                    "Remove \"" + word + "\" from \"" + cat + "\"?",
                    "Confirm Remove", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
            if (confirm == JOptionPane.OK_OPTION) try {
                repo.removeWord(cat, word);
                loadWordsForSelectedCat();
                onChange.run();
            } catch (IOException ex) { showError(ex); }
        });

        // Single word: set image
        setImg.addActionListener(e -> {
            String cat = catsList.getSelectedValue();
            String word = wordsList.getSelectedValue();
            if (cat == null || word == null) {
                JOptionPane.showMessageDialog(this, "Select a word first.");
                return;
            }

            File chosen = pickImageFileNative("Choose an image for: " + word);
            if (chosen != null) {
                try {
                    repo.setWordImage(cat, word, chosen);
                    loadWordsForSelectedCat();
                    onChange.run();
                } catch (IOException ex) {
                    showError(ex);
                }
            }
        });

        // Single word: clear image
        clrImg.addActionListener(e -> {
            String cat = catsList.getSelectedValue();
            String word = wordsList.getSelectedValue();
            if (cat == null || word == null) {
                JOptionPane.showMessageDialog(this, "Select a word first.");
                return;
            }

            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Remove the image association from:\n\n\"" + word + "\"?",
                    "Confirm Clear Image",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );

            if (confirm == JOptionPane.OK_OPTION) {
                try {
                    repo.clearWordImage(cat, word);
                    loadWordsForSelectedCat();
                    onChange.run();
                } catch (IOException ex) {
                    showError(ex);
                }
            }
        });

        // Category: set image for all words
        setCatImg.addActionListener(e -> {
            String cat = catsList.getSelectedValue();
            if (cat == null) {
                JOptionPane.showMessageDialog(this, "Select a category first.");
                return;
            }

            File chosen = pickImageFileNative("Choose a category image for: " + cat);
            if (chosen != null) {
                int confirm = JOptionPane.showConfirmDialog(
                        this,
                        "Apply this image to ALL words in:\n\n" + cat + "\n\nThis can be changed per-word later.",
                        "Confirm Category Image",
                        JOptionPane.OK_CANCEL_OPTION,
                        JOptionPane.WARNING_MESSAGE
                );

                if (confirm == JOptionPane.OK_OPTION) {
                    try {
                        repo.setCategoryImage(cat, chosen);
                        loadWordsForSelectedCat();
                        onChange.run();
                    } catch (IOException ex) {
                        showError(ex);
                    }
                }
            }
        });

        // Category: clear images for all words
        clrCatImg.addActionListener(e -> {
            String cat = catsList.getSelectedValue();
            if (cat == null) {
                JOptionPane.showMessageDialog(this, "Select a category first.");
                return;
            }

            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Remove image associations from ALL words in:\n\n" + cat + "?",
                    "Confirm Clear Category Images",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );

            if (confirm == JOptionPane.OK_OPTION) {
                try {
                    repo.clearCategoryImages(cat);
                    loadWordsForSelectedCat();
                    onChange.run();
                } catch (IOException ex) {
                    showError(ex);
                }
            }
        });

        refresh.addActionListener(e -> loadWordsForSelectedCat());
        close.addActionListener(e -> dispose());
    }

    /**
     * Native OS picker (Explorer/Finder style) with image-only validation.
     * Returns null if user cancels or selects a non-image.
     */
    private File pickImageFileNative(String title) {
        FileDialog fd = new FileDialog(this, title, FileDialog.LOAD);

        // Best-effort extension filter (Windows honors; macOS behavior may vary)
        fd.setFilenameFilter((dir, name) -> {
            String n = name.toLowerCase(Locale.ROOT);
            return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".gif");
        });

        fd.setVisible(true);

        String file = fd.getFile();
        String dir = fd.getDirectory();
        if (file == null || dir == null) return null;

        File chosen = new File(dir, file);
        String n = chosen.getName().toLowerCase(Locale.ROOT);
        if (!(n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".gif"))) {
            JOptionPane.showMessageDialog(this,
                    "Please choose a valid image file (.png, .jpg, .jpeg, .gif).",
                    "Invalid File Type",
                    JOptionPane.WARNING_MESSAGE);
            return null;
        }
        return chosen;
    }

    private void loadFromRepo() {
        catsModel.clear();
        for (String c : repo.categories()) catsModel.addElement(c);
        if (!catsModel.isEmpty()) catsList.setSelectedIndex(0);
        loadWordsForSelectedCat();
    }

    private void loadWordsForSelectedCat() {
        wordsModel.clear();
        String cat = catsList.getSelectedValue();
        if (cat == null) return;

        for (String w : repo.wordsIn(cat)) wordsModel.addElement(w);
        wordsList.repaint();
    }

    private void selectCategory(String name) {
        for (int i = 0; i < catsModel.size(); i++) {
            if (catsModel.get(i).equals(name)) {
                catsList.setSelectedIndex(i);
                break;
            }
        }
    }

    private void showError(Exception ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }

    private JPanel cardPanel() {
        JPanel p = new JPanel();
        p.setBackground(WHITE);
        p.setBorder(new CompoundBorder(
                new LineBorder(CARD_BORDER, 1, true),
                new EmptyBorder(12, 12, 12, 12)
        ));
        return p;
    }

    private void styleList(JList<String> list) {
        list.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        list.setForeground(INK);
        list.setSelectionBackground(new Color(7, 143, 159, 40));
        list.setSelectionForeground(INK);
    }

    /**
     * Renderer:
     * - Shows ✅ / ⬜ marker depending on image association
     * - Makes image words slightly bolder
     */
    private class WordCellRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);

            String word = (value == null) ? "" : value.toString();
            String cat = catsList.getSelectedValue();

            boolean hasImage = false;
            if (cat != null && !word.isBlank()) {
                try {
                    hasImage = repo.wordHasImage(cat, word);
                } catch (Exception ignored) {
                    hasImage = false;
                }
            }

            lbl.setText((hasImage ? HAS_IMG : NO_IMG) + word);
            lbl.setFont(lbl.getFont().deriveFont(hasImage ? Font.BOLD : Font.PLAIN));

            if (!isSelected) {
                lbl.setForeground(hasImage ? TEAL.darker() : INK);
            }
            return lbl;
        }
    }

    /**
     * Buttons grid that:
     * - expands to fill available space
     * - only scrolls when content cannot fit
     */
    private static class ButtonsGrid extends JPanel implements Scrollable {
        private Component[][] grid;

        public ButtonsGrid() {
            super(new GridBagLayout());
        }

        public void setGrid(Component[][] grid) {
            this.grid = grid;
            rebuild();
        }

        private void rebuild() {
            removeAll();
            if (grid == null) return;

            GridBagConstraints gc = new GridBagConstraints();
            gc.insets = new Insets(10, 10, 10, 10);
            gc.fill = GridBagConstraints.BOTH;
            gc.weightx = 1.0;
            gc.weighty = 1.0;

            for (int r = 0; r < grid.length; r++) {
                for (int c = 0; c < grid[r].length; c++) {
                    Component comp = grid[r][c];
                    if (comp == null) comp = Box.createGlue();

                    gc.gridx = c;
                    gc.gridy = r;

                    // Make legend look good in a cell
                    if (comp instanceof JLabel) {
                        ((JLabel) comp).setBorder(new EmptyBorder(0, 6, 0, 0));
                    }

                    add(comp, gc);
                }
            }
            revalidate();
            repaint();
        }

        @Override public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 64;
        }

        @Override public boolean getScrollableTracksViewportWidth() {
            return true; // always use full width
        }

        @Override public boolean getScrollableTracksViewportHeight() {
            // Expand to fill height when there is room; scroll only when needed.
            Container parent = getParent();
            if (parent instanceof JViewport) {
                int viewportH = ((JViewport) parent).getHeight();
                return getPreferredSize().height <= viewportH;
            }
            return true;
        }
    }

    /**
     * Teal outline button with clean hover repaint (prevents overlay artifacts).
     */
    private JButton tealOutlineButton(String text) {
        JButton b = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(getBackground());
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                } finally {
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };

        b.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        b.setForeground(TEAL);
        b.setBackground(WHITE);
        b.setFocusPainted(false);

        b.setBorder(new CompoundBorder(
                new LineBorder(TEAL, 2, true),
                new EmptyBorder(10, 14, 10, 14)
        ));

        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setContentAreaFilled(false);
        b.setOpaque(false);

        b.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseEntered(java.awt.event.MouseEvent e) {
                b.setBackground(new Color(7, 143, 159, 20));
                b.repaint();
            }
            @Override public void mouseExited(java.awt.event.MouseEvent e) {
                b.setBackground(WHITE);
                b.repaint();
            }
        });

        return b;
    }
}