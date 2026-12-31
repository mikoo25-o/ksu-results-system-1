package ksu.ui;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.Set;

/** Month grid; days that have a test or exam are circled. */
public class MiniCalendar extends JComponent {
    private final Set<LocalDate> marked;
    private final LocalDate today = LocalDate.now();

    public MiniCalendar(Set<LocalDate> marked) {
        this.marked = marked;
        setPreferredSize(new Dimension(220, 190));
        setOpaque(false);
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.aa(g2);
        int w = getWidth();
        g2.setFont(Theme.lex(Theme.W.SEMIBOLD, 13f));
        g2.setColor(Theme.TEXT);
        g2.drawString(today.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + today.getYear(), 4, 14);
        String[] days = {"Su", "Mo", "Tu", "We", "Th", "Fr", "Sa"};
        float cw = (w - 8) / 7f;
        g2.setFont(Theme.lex(Theme.W.REGULAR, 11f));
        g2.setColor(Theme.MUTED);
        for (int i = 0; i < 7; i++) center(g2, days[i], 4 + cw * i + cw / 2, 38);
        LocalDate first = today.withDayOfMonth(1);
        int offset = first.getDayOfWeek().getValue() % 7;
        for (int d = 1; d <= today.lengthOfMonth(); d++) {
            int idx = offset + d - 1;
            float cx = 4 + cw * (idx % 7) + cw / 2, cy = 62 + (idx / 7) * 24;
            LocalDate date = first.withDayOfMonth(d);
            if (marked.contains(date)) {
                g2.setColor(new Color(0xBFD9F6));
                g2.fillOval(Math.round(cx - 11), Math.round(cy - 15), 22, 22);
            }
            boolean isToday = date.equals(today);
            g2.setFont(Theme.lex(isToday ? Theme.W.SEMIBOLD : Theme.W.REGULAR, 11.5f));
            g2.setColor(isToday ? Theme.BLUE : Theme.TEXT);
            center(g2, String.valueOf(d), cx, cy);
        }
        g2.dispose();
    }

    private static void center(Graphics2D g2, String s, float cx, float baseline) {
        g2.drawString(s, cx - g2.getFontMetrics().stringWidth(s) / 2f, baseline);
    }

    @Override public Dimension getPreferredSize() {
        LocalDate first = today.withDayOfMonth(1);
        int rows = (first.getDayOfWeek().getValue() % 7 + today.lengthOfMonth() + 6) / 7;
        return new Dimension(220, 62 + rows * 24 + 4);
    }
}
