package ksu.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** White rounded panel with a soft shadow, used for every dashboard panel. */
public class RoundPanel extends JPanel {
    private int radius = 18;
    private Color fill = Color.WHITE;
    private boolean shadow = true;

    public RoundPanel() { this(new BorderLayout()); }

    public RoundPanel(LayoutManager lm) {
        super(lm);
        setOpaque(false);
        pad(16, 18, 16, 18);
    }

    public RoundPanel pad(int t, int l, int b, int r) {
        setBorder(new EmptyBorder(t, l, b + (shadow ? 5 : 0), r + (shadow ? 4 : 0)));
        return this;
    }
    public RoundPanel fill(Color c) { fill = c; return this; }
    public RoundPanel radius(int r) { radius = r; return this; }

    @Override public Dimension getMaximumSize() {
        return new Dimension(super.getMaximumSize().width, getPreferredSize().height);
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.aa(g2);
        int w = getWidth() - (shadow ? 4 : 0), h = getHeight() - (shadow ? 5 : 0);
        if (shadow) {
            g2.setColor(new Color(40, 80, 150, 12));
            for (int i = 1; i <= 4; i++) g2.fill(new RoundRectangle2D.Float(i, i + 1, w, h, radius, radius));
        }
        g2.setColor(fill);
        g2.fill(new RoundRectangle2D.Float(0, 0, w, h, radius, radius));
        g2.dispose();
        super.paintComponent(g);
    }
}
