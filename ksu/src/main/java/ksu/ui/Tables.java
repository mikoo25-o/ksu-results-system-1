package ksu.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.List;

/** Striped, borderless tables that match the reference portal. */
public final class Tables {
    private Tables() {}

    public static String fmt(Object o) {
        if (o == null) return "";
        if (o instanceof Time t) return t.toString().substring(0, 5);
        if (o instanceof Timestamp ts) return ts.toString().substring(0, 16);
        if (o instanceof BigDecimal b) return b.stripTrailingZeros().toPlainString();
        return String.valueOf(o);
    }

    public static DefaultTableModel model(String[] cols, List<Object[]> rows) {
        DefaultTableModel m = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (Object[] r : rows) {
            Object[] out = new Object[r.length];
            for (int i = 0; i < r.length; i++) out[i] = fmt(r[i]);
            m.addRow(out);
        }
        return m;
    }

    public static JTable table(DefaultTableModel m) {
        JTable t = new JTable(m);
        t.setRowHeight(40);
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 0));
        t.setFont(Theme.lex(Theme.W.REGULAR, 13f));
        t.setForeground(Theme.TEXT);
        t.setSelectionBackground(new Color(0xCFE2F7));
        t.setSelectionForeground(Theme.TEXT);
        t.setFillsViewportHeight(true);
        t.setBackground(Color.WHITE);
        t.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        t.getTableHeader().setReorderingAllowed(false);
        t.getTableHeader().setPreferredSize(new Dimension(100, 40));
        DefaultTableCellRenderer cell = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(tb, v, sel, false, r, c);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                if (!sel) {
                    boolean editable = tb.isCellEditable(r, c);
                    setBackground(editable ? new Color(0xFFF1B5) : r % 2 == 0 ? Color.WHITE : STRIPE_ROW);
                }
                return this;
            }
        };
        t.setDefaultRenderer(Object.class, cell);
        DefaultTableCellRenderer head = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(tb, v, false, false, r, c);
                setBackground(Theme.HEADER_ROW);
                setForeground(Theme.TEXT);
                setFont(Theme.lex(Theme.W.SEMIBOLD, 12f));
                setBorder(new EmptyBorder(0, 10, 0, 10));
                return this;
            }
        };
        t.getTableHeader().setDefaultRenderer(head);
        fitColumns(t);
        return t;
    }

    /** Gives wider columns to longer content so names are not cut off. */
    private static void fitColumns(JTable t) {
        TableModel m = t.getModel();
        for (int c = 0; c < m.getColumnCount(); c++) {
            int max = m.getColumnName(c).length() + 2;
            for (int r = 0; r < Math.min(m.getRowCount(), 60); r++) {
                Object v = m.getValueAt(r, c);
                if (v != null) max = Math.max(max, Math.min(v.toString().length(), 70));
            }
            t.getColumnModel().getColumn(c).setPreferredWidth(28 + max * 8);
        }
    }

    private static final Color STRIPE_ROW = Theme.STRIPE;

    public static JScrollPane scroll(JTable t, int maxVisibleRows) {
        JScrollPane sp = new JScrollPane(t);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(Color.WHITE);
        int rows = Math.max(1, Math.min(t.getRowCount(), maxVisibleRows));
        sp.setPreferredSize(new Dimension(100, rows * t.getRowHeight() + 42));
        return sp;
    }

    /** Read-only table with an empty-state message. */
    public static JComponent view(String[] cols, List<Object[]> rows, int maxVisibleRows) {
        if (rows.isEmpty()) {
            JLabel l = Ui.note("Nothing to show yet.");
            l.setBorder(new EmptyBorder(8, 2, 8, 2));
            return l;
        }
        return scroll(table(model(cols, rows)), maxVisibleRows);
    }

    public static void exportCsv(JTable t, Component parent, String suggestedName) {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new java.io.File(suggestedName));
        if (fc.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) return;
        try (PrintWriter w = new PrintWriter(fc.getSelectedFile(), "UTF-8")) {
            TableModel m = t.getModel();
            StringBuilder sb = new StringBuilder();
            for (int c = 0; c < m.getColumnCount(); c++) sb.append(c > 0 ? "," : "").append(q(m.getColumnName(c)));
            w.println(sb);
            for (int r = 0; r < m.getRowCount(); r++) {
                sb.setLength(0);
                for (int c = 0; c < m.getColumnCount(); c++) sb.append(c > 0 ? "," : "").append(q(String.valueOf(m.getValueAt(r, c))));
                w.println(sb);
            }
        } catch (IOException e) {
            Ui.error(parent, "Could not save the file: " + e.getMessage());
        }
    }

    private static String q(String s) { return "\"" + s.replace("\"", "\"\"") + "\""; }
}
