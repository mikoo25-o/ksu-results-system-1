package ksu.ui;

import javax.swing.*;
import java.awt.*;

/** Small layout and dialog helpers. */
public final class Ui {
    private Ui() {}

    /** Swing's HTML renderer draws CSS px about 1.33x wider than written; this converts a wanted pixel width. */
    public static int w(int px) { return (int) Math.round(px / 1.33); }

    public static JLabel label(String text, Font f, Color c) {
        JLabel l = new JLabel(text);
        l.setFont(f);
        l.setForeground(c);
        return l;
    }

    public static JPanel row(int gap, JComponent... cs) {
        JPanel p = new JPanel(new GridLayout(1, cs.length, gap, 0)) {
            @Override public Dimension getMaximumSize() { return new Dimension(super.getMaximumSize().width, getPreferredSize().height); }
        };
        p.setOpaque(false);
        for (JComponent c : cs) p.add(c);
        return p;
    }

    public static JPanel flow(int gap, Component... cs) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, gap, 0)) {
            @Override public Dimension getMaximumSize() { return new Dimension(super.getMaximumSize().width, getPreferredSize().height); }
        };
        p.setOpaque(false);
        for (Component c : cs) p.add(c);
        return p;
    }

    /** Page title on the left, optional control on the right (like "Select Semester" in the reference). */
    public static JPanel titleBar(String title, JComponent right) {
        JPanel p = new JPanel(new BorderLayout()) {
            @Override public Dimension getMaximumSize() { return new Dimension(super.getMaximumSize().width, getPreferredSize().height); }
        };
        p.setOpaque(false);
        p.add(label(title, Theme.lex(Theme.W.SEMIBOLD, 24f), Theme.TEXT), BorderLayout.WEST);
        if (right != null) p.add(right, BorderLayout.EAST);
        return p;
    }

    public static JLabel panelTitle(String text) {
        return label(text, Theme.lex(Theme.W.SEMIBOLD, 15f), Theme.TEXT);
    }

    public static JLabel note(String text) {
        return label(text, Theme.lex(Theme.W.REGULAR, 12.5f), Theme.MUTED);
    }

    public static void info(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "Kisii State University", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "Kisii State University", JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirm(Component parent, String msg) {
        return JOptionPane.showConfirmDialog(parent, msg, "Kisii State University", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    /** Runs a UI action and reports any failure in a dialog instead of crashing the window. */
    public static void run(Component parent, Runnable r) {
        try {
            r.run();
        } catch (SecurityException e) {
            error(parent, e.getMessage());
        } catch (IllegalArgumentException | IllegalStateException e) {
            error(parent, e.getMessage());
        } catch (RuntimeException e) {
            error(parent, e.getMessage() == null ? e.toString() : e.getMessage());
        }
    }
}
