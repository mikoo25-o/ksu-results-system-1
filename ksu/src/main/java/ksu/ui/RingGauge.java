package ksu.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Arc2D;

/** Ring or three-quarter gauge with a blue-to-purple arc, as in the reference stat panels. */
public class RingGauge extends JComponent {
    private final double fraction;
    private final String center;
    private final boolean threeQuarter;
    private final int size;

    public RingGauge(double fraction, String center, boolean threeQuarter, int size) {
        this.fraction = Math.max(0, Math.min(1, fraction));
        this.center = center;
        this.threeQuarter = threeQuarter;
        this.size = size;
        setPreferredSize(new Dimension(size, size));
        setOpaque(false);
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.aa(g2);
        float stroke = size * (threeQuarter ? 0.13f : 0.15f);
        float d = size - stroke - 4;
        float x = (getWidth() - d) / 2f, y = (getHeight() - d) / 2f;
        double start = threeQuarter ? 225 : 90, span = threeQuarter ? -270 : -360;
        g2.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(new Color(0xD3DAE6));
        g2.draw(new Arc2D.Double(x, y, d, d, start, span, Arc2D.OPEN));
        if (fraction > 0) {
            g2.setPaint(new GradientPaint(x, y + d, new Color(0x3C7BE0), x + d, y, new Color(0x9B7BEA)));
            g2.draw(new Arc2D.Double(x, y, d, d, start, span * fraction, Arc2D.OPEN));
        }
        if (center != null) {
            g2.setColor(Theme.TEXT);
            g2.setFont(Theme.lex(Theme.W.SEMIBOLD, threeQuarter ? size * 0.22f : size * 0.2f));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(center, (getWidth() - fm.stringWidth(center)) / 2, getHeight() / 2 + fm.getAscent() / 2 - 2);
        }
        g2.dispose();
    }
}
