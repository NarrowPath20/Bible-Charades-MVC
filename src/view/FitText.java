package view;

import javax.swing.*;
import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.geom.Rectangle2D;
import java.util.*;

public class FitText extends JComponent {
    private String text = "";
    private Color color = Color.WHITE;
    private int fontStyle = Font.PLAIN;
    private float minPt = 12f;
    private float maxPt = 200f;
    private float cachedPt = -1f;
    private int offsetX = 0;

    public FitText withColor(Color c) { this.color = c; repaint(); return this; }
    public FitText withWeight(int style) { this.fontStyle = style; repaint(); return this; }
    public FitText withMinPt(float pt) { this.minPt = pt; invalidateSize(); return this; }
    public FitText withMaxPt(float pt) { this.maxPt = pt; invalidateSize(); return this; }

    public void setOffsetX(int px) { this.offsetX = px; repaint(); }
    public int getOffsetX() { return this.offsetX; }

    public void setText(String t) {
        if (t == null) t = "";
        if (!Objects.equals(this.text, t)) {
            this.text = t;
            invalidateSize();
        }
    }

    public String getText() { return text; }

    @Override
    public void setForeground(Color c) { this.color = c; repaint(); }

    private void invalidateSize() {
        cachedPt = -1f;
        revalidate();
        repaint();
    }

    @Override
    public Dimension getPreferredSize() { return new Dimension(800, 200); }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth() - getInsets().left - getInsets().right;
            int h = getHeight() - getInsets().top - getInsets().bottom;
            if (w <= 10 || h <= 10 || text == null || text.isEmpty()) return;

            float pt = (cachedPt > 0f) ? cachedPt : findBestPointSize(g2, text, w, h);
            cachedPt = pt;

            Font base = getFont();
            if (base == null) base = new Font(Font.SANS_SERIF, fontStyle, 12);
            Font use = base.deriveFont(fontStyle, pt);
            g2.setFont(use);
            g2.setColor(color);

            String[] lines = text.split("\n");
            FontRenderContext frc = g2.getFontRenderContext();

            double totalHeight = 0;
            java.util.List<Rectangle2D> bounds = new ArrayList<>();
            for (String line : lines) {
                Rectangle2D r = use.getStringBounds(line, frc);
                bounds.add(r);
                totalHeight += r.getHeight();
            }

            double y = (h - totalHeight) / 2.0 + bounds.get(0).getHeight() * 0.85;
            for (int i = 0; i < lines.length; i++) {
                String line = lines[i];
                Rectangle2D r = bounds.get(i);
                double x = (w - r.getWidth()) / 2.0;
                g2.translate(offsetX, 0);
                g2.drawString(line, (float) x + getInsets().left, (float) y + getInsets().top);
                g2.translate(-offsetX, 0);
                y += r.getHeight();
            }
        } finally {
            g2.dispose();
        }
    }

    private float findBestPointSize(Graphics2D g2, String text, int w, int h) {
        Font base = getFont();
        if (base == null) base = new Font(Font.SANS_SERIF, fontStyle, 12);

        float low = minPt, high = maxPt, best = minPt;
        while (high - low > 0.5f) {
            float mid = (low + high) / 2f;
            Font test = base.deriveFont(fontStyle, mid);
            if (fits(g2, test, text, w, h)) { best = mid; low = mid; }
            else high = mid;
        }
        return best;
    }

    private boolean fits(Graphics2D g2, Font f, String text, int w, int h) {
        FontRenderContext frc = g2.getFontRenderContext();
        String[] lines = text.split("\n");

        double totalHeight = 0;
        double maxLineWidth = 0;

        for (String line : lines) {
            Rectangle2D r = f.getStringBounds(line, frc);
            totalHeight += r.getHeight();
            maxLineWidth = Math.max(maxLineWidth, r.getWidth());
        }

        totalHeight *= 1.02;
        maxLineWidth *= 1.02;

        Insets in = getInsets();
        int availW = w - in.left - in.right;
        int availH = h - in.top - in.bottom;

        return (maxLineWidth <= availW) && (totalHeight <= availH);
    }
}

