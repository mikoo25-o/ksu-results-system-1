package ksu.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

public class Btn extends JButton {
    public enum Kind { PRIMARY, OUTLINE, ORANGE, GHOST, WHITE_OUTLINE, DANGER }
    private final Kind kind;
    private boolean hover;
    private int radius = 8;
    private boolean active;

    public Btn(String text, Kind kind) {
        super(text);
        this.kind = kind;
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFont(Theme.lex(Theme.W.MEDIUM, 14f));
        setBorder(new EmptyBorder(11, 22, 11, 22));
        setIconTextGap(8);
        setForeground(switch (kind) {
            case PRIMARY, ORANGE, DANGER, WHITE_OUTLINE -> Color.WHITE;
            case OUTLINE -> Theme.BLUE;
            case GHOST -> Theme.TEXT;
        });
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
            @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
        });
    }

    /** Marks an OUTLINE button as the selected choice (solid fill). */
    public void setActive(boolean a) {
        active = a;
        if (kind == Kind.OUTLINE) setForeground(a ? Color.WHITE : Theme.BLUE);
        repaint();
    }

    public Btn radius(int r) { radius = r; return this; }
    public Btn small() { setBorder(new EmptyBorder(7, 14, 7, 14)); setFont(Theme.lex(Theme.W.MEDIUM, 12.5f)); return this; }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.aa(g2);
        RoundRectangle2D.Float shape = new RoundRectangle2D.Float(0.75f, 0.75f, getWidth() - 1.5f, getHeight() - 1.5f, radius * 2, radius * 2);
        boolean on = isEnabled();
        switch (kind) {
            case PRIMARY -> { g2.setColor(!on ? new Color(0x9AA6D6) : hover ? Theme.BLUE_HOVER : Theme.BLUE); g2.fill(shape); }
            case ORANGE -> { g2.setColor(hover ? Theme.ORANGE_DARK : Theme.ORANGE); g2.fill(shape); }
            case DANGER -> { g2.setColor(hover ? new Color(0xB3261E) : new Color(0xD93025)); g2.fill(shape); }
            case OUTLINE -> {
                g2.setColor(active ? (hover ? Theme.BLUE_HOVER : Theme.BLUE) : hover ? new Color(0xEEF1FF) : Color.WHITE); g2.fill(shape);
                g2.setColor(Theme.BLUE); g2.setStroke(new BasicStroke(1.4f)); g2.draw(shape);
            }
            case WHITE_OUTLINE -> {
                if (hover) { g2.setColor(new Color(255, 255, 255, 40)); g2.fill(shape); }
                g2.setColor(Color.WHITE); g2.setStroke(new BasicStroke(1.2f)); g2.draw(shape);
            }
            case GHOST -> { if (hover) { g2.setColor(new Color(0, 0, 0, 20)); g2.fill(shape); } }
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
