package ksu.ui;

import javax.swing.*;
import java.awt.*;

public class GradientPanel extends JPanel {
    private final Color top, bottom;
    public GradientPanel(LayoutManager lm, Color top, Color bottom) { super(lm); this.top = top; this.bottom = bottom; }
    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setPaint(new GradientPaint(0, 0, top, 0, getHeight(), bottom));
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.dispose();
    }
}
