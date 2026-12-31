package ksu.ui;

import ksu.model.Item;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.util.List;

/** Styled inputs and a simple grid form. */
public final class Forms {
    private Forms() {}

    private static CompoundBorder fieldBorder() {
        return new CompoundBorder(new LineBorder(new Color(0x9FB0E0), 1, true), new EmptyBorder(8, 10, 8, 10));
    }

    public static JTextField text() {
        JTextField f = new JTextField();
        f.setFont(Theme.lex(Theme.W.REGULAR, 13f));
        f.setBorder(fieldBorder());
        return f;
    }

    public static JPasswordField pass() {
        JPasswordField f = new JPasswordField();
        f.setFont(Theme.lex(Theme.W.REGULAR, 13f));
        f.setBorder(fieldBorder());
        return f;
    }

    public static JTextArea area(int rows) {
        JTextArea a = new JTextArea(rows, 20);
        a.setFont(Theme.lex(Theme.W.REGULAR, 13f));
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setBorder(fieldBorder());
        return a;
    }

    public static <T> JComboBox<T> combo(List<T> items) {
        JComboBox<T> c = new JComboBox<>(new DefaultComboBoxModel<>(new Vector<>(items)));
        c.setFont(Theme.lex(Theme.W.REGULAR, 13f));
        c.setBackground(Color.WHITE);
        c.setPreferredSize(new Dimension(180, 38));
        return c;
    }

    public static JComboBox<String> combo(String... items) { return combo(java.util.Arrays.asList(items)); }

    public static String selectedId(JComboBox<Item> c) {
        Item i = (Item) c.getSelectedItem();
        if (i == null) throw new IllegalArgumentException("Please choose an option in every list.");
        return i.strId();
    }

    public static int selectedInt(JComboBox<Item> c) {
        Item i = (Item) c.getSelectedItem();
        if (i == null) throw new IllegalArgumentException("Please choose an option in every list.");
        return i.intId();
    }

    /** Grid of label-over-field cells. */
    public static class Grid extends JPanel {
        private final int cols;
        private int n = 0;
        public Grid(int cols) {
            super(new GridBagLayout());
            this.cols = cols;
            setOpaque(false);
        }
        public Grid add(String label, JComponent field) { return place(label, field, 1); }
        public Grid addWide(String label, JComponent field) { return place(label, field, cols); }
        private Grid place(String label, JComponent field, int span) {
            if (span > 1 && n % cols != 0) n += cols - n % cols;
            JPanel cell = new JPanel(new BorderLayout(0, 4));
            cell.setOpaque(false);
            cell.add(Ui.label(label, Theme.lex(Theme.W.MEDIUM, 12f), Theme.MUTED), BorderLayout.NORTH);
            cell.add(field, BorderLayout.CENTER);
            GridBagConstraints g = new GridBagConstraints();
            g.gridx = n % cols; g.gridy = n / cols; g.gridwidth = span;
            g.weightx = 1; g.fill = GridBagConstraints.HORIZONTAL;
            g.insets = new Insets(5, 5, 5, 5);
            super.add(cell, g);
            n += span;
            return this;
        }
        @Override public Dimension getMaximumSize() { return new Dimension(super.getMaximumSize().width, getPreferredSize().height); }
    }

    private static class Vector<E> extends java.util.Vector<E> {
        Vector(java.util.Collection<? extends E> c) { super(c); }
    }
}
