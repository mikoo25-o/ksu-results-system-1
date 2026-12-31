package ksu.ui;

import ksu.model.SeatInfo;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Draws a room as a grid of desk-chair icons: empty seats blue, taken seats grey and the signed-in
 * student's own seat red (with a soft halo and the label YOU).
 */
public class SeatMap extends JComponent {
    private static final int CW = 64, CH = 82, GAP = 10, TOP = 70, LEGEND = 56, ICON = 50;
    private static final Color RED = new Color(0xD93025), BLUE = new Color(0x2E44B8);
    private final SeatInfo info;
    private final int cols, rows;

    public SeatMap(SeatInfo info) {
        this.info = info;
        int cap = info.capacity();
        this.cols = cap <= 8 ? 4 : cap <= 30 ? 6 : 10;
        this.rows = (cap + cols - 1) / cols;
        setOpaque(false);
        setToolTipText("");
        addMouseMotionListener(new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                int s = seatAt(e.getX(), e.getY());
                setToolTipText(s < 0 ? null : "Seat " + s + (info.seats().containsKey(s) ? ": " + info.seats().get(s) : ": empty"));
            }
        });
    }

    private int originX() { return Math.max(0, (getWidth() - (cols * (CW + GAP) - GAP)) / 2); }

    private int seatAt(int x, int y) {
        if (x < originX() || y < TOP) return -1;
        int c = (x - originX()) / (CW + GAP), r = (y - TOP) / (CH + GAP);
        if (c >= cols || r >= rows) return -1;
        if (x > originX() + c * (CW + GAP) + CW || y > TOP + r * (CH + GAP) + CH) return -1;
        int seat = r * cols + c + 1;
        return seat <= info.capacity() ? seat : -1;
    }

    @Override public Dimension getPreferredSize() {
        return new Dimension(cols * (CW + GAP) + 40, TOP + rows * (CH + GAP) + LEGEND);
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.aa(g2);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        int ox = originX(), width = cols * (CW + GAP) - GAP;

        g2.setFont(Theme.lex(Theme.W.SEMIBOLD, 14f));
        g2.setColor(Theme.TEXT);
        String title = info.room() + "  (" + info.capacity() + " seats)";
        g2.drawString(title, ox + (width - g2.getFontMetrics().stringWidth(title)) / 2, 18);
        g2.setColor(new Color(0xC9D3E4));
        g2.fill(new RoundRectangle2D.Float(ox, 28, width, 26, 10, 10));
        g2.setColor(Theme.MUTED);
        g2.setFont(Theme.lex(Theme.W.MEDIUM, 11.5f));
        String front = "FRONT: INVIGILATOR";
        g2.drawString(front, ox + (width - g2.getFontMetrics().stringWidth(front)) / 2, 45);

        for (int seat = 1; seat <= info.capacity(); seat++) {
            int c = (seat - 1) % cols, r = (seat - 1) / cols;
            int x = ox + c * (CW + GAP), y = TOP + r * (CH + GAP);
            boolean mine = info.mySeat() != null && info.mySeat() == seat;
            boolean taken = info.seats().containsKey(seat);
            if (mine) {
                g2.setColor(new Color(0xD9, 0x30, 0x25, 38));
                g2.fill(new RoundRectangle2D.Float(x - 4, y - 4, CW + 8, CH + 8, 18, 18));
                g2.setColor(RED);
                g2.setStroke(new BasicStroke(1.6f));
                g2.draw(new RoundRectangle2D.Float(x - 4, y - 4, CW + 8, CH + 8, 18, 18));
            }
            String icon = mine ? "chair-red" : taken ? "chair-grey" : "chair-blue";
            int size = mine ? ICON + 4 : ICON;
            g2.drawImage(Icons.get(icon, size).getImage(), x + (CW - size) / 2, y + 2, null);
            g2.setFont(Theme.lex(mine ? Theme.W.SEMIBOLD : Theme.W.MEDIUM, 12f));
            g2.setColor(mine ? RED : taken ? new Color(0x7A8496) : BLUE);
            String n = mine ? seat + " YOU" : String.valueOf(seat);
            g2.drawString(n, x + (CW - g2.getFontMetrics().stringWidth(n)) / 2, y + CH - 8);
        }

        int ly = TOP + rows * (CH + GAP) + 14;
        int lx = legend(g2, ox, ly, "chair-blue", "Empty");
        lx = legend(g2, lx + 20, ly, "chair-grey", "Taken");
        if (info.mySeat() != null) legend(g2, lx + 20, ly, "chair-red", "Your seat");
        g2.dispose();
    }

    private static int legend(Graphics2D g2, int x, int y, String icon, String text) {
        g2.drawImage(Icons.get(icon, 24).getImage(), x, y, null);
        g2.setColor(Theme.TEXT);
        g2.setFont(Theme.lex(Theme.W.REGULAR, 12f));
        g2.drawString(text, x + 30, y + 17);
        return x + 30 + g2.getFontMetrics().stringWidth(text);
    }
}
