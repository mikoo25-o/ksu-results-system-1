package ksu.ui;

import javax.swing.*;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * The lecturer's marks grid. Coursework and Exam cells (yellow) open for typing with a single click, the total and
 * grade update as you type, and an edit in progress is kept when you click Save or leave the cell.
 */
public final class MarksTable {
    public static final int COL_NO = 0, COL_CW = 2, COL_EXAM = 3, COL_TOTAL = 4, COL_GRADE = 5;
    private MarksTable() {}

    /** @param data rows of: studentNo, name, courseWork, exam, total, grade, status (values may be null) */
    public static JTable build(List<Object[]> data) {
        DefaultTableModel m = new DefaultTableModel(
                new String[]{"Student No", "Name", "Coursework (/40)", "Exam (/60)", "Total (/100)", "Grade", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return c == COL_CW || c == COL_EXAM; }
        };
        for (Object[] r : data)
            m.addRow(new Object[]{Tables.fmt(r[0]), Tables.fmt(r[1]), Tables.fmt(r[2]), Tables.fmt(r[3]), Tables.fmt(r[4]), Tables.fmt(r[5]), Tables.fmt(r[6])});
        JTable table = Tables.table(m);
        table.setSurrendersFocusOnKeystroke(true);
        table.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        table.setCellSelectionEnabled(true);

        JTextField tf = Forms.text();
        tf.setBorder(new LineBorder(Theme.BLUE, 2));
        DefaultCellEditor editor = new DefaultCellEditor(tf) {
            @Override public Component getTableCellEditorComponent(JTable t, Object v, boolean sel, int r, int c) {
                Component comp = super.getTableCellEditorComponent(t, v, sel, r, c);
                SwingUtilities.invokeLater(tf::selectAll);
                return comp;
            }
        };
        editor.setClickCountToStart(1);
        table.setDefaultEditor(Object.class, editor);

        boolean[] busy = {false};
        m.addTableModelListener(ev -> {
            int c = ev.getColumn(), r = ev.getFirstRow();
            if (busy[0] || r < 0 || (c != COL_CW && c != COL_EXAM)) return;
            busy[0] = true;
            try { recompute(m, r); } finally { busy[0] = false; }
        });
        return table;
    }

    private static void recompute(DefaultTableModel m, int r) {
        double cw = num(m.getValueAt(r, COL_CW)), ex = num(m.getValueAt(r, COL_EXAM));
        if (Double.isNaN(cw) || Double.isNaN(ex)) {
            m.setValueAt("", r, COL_TOTAL);
            m.setValueAt("", r, COL_GRADE);
        } else {
            double t = cw + ex;
            m.setValueAt(Tables.fmt(BigDecimal.valueOf(t)), r, COL_TOTAL);
            m.setValueAt(ksu.db.Dao.letter(t), r, COL_GRADE);
        }
    }

    private static double num(Object v) {
        String s = v == null ? "" : v.toString().trim();
        if (s.isEmpty()) return Double.NaN;
        try { return Double.parseDouble(s); } catch (NumberFormatException e) { return Double.NaN; }
    }

    /** Every row that has at least one mark typed: {studentNo, Double coursework or null, Double exam or null}. */
    public static List<Object[]> entries(JTable table) {
        if (table.isEditing()) table.getCellEditor().stopCellEditing();
        DefaultTableModel m = (DefaultTableModel) table.getModel();
        List<Object[]> out = new ArrayList<>();
        for (int r = 0; r < m.getRowCount(); r++) {
            String no = String.valueOf(m.getValueAt(r, COL_NO));
            Double cw = parse(m.getValueAt(r, COL_CW), "coursework", no), ex = parse(m.getValueAt(r, COL_EXAM), "exam", no);
            if (cw != null || ex != null) out.add(new Object[]{no, cw, ex});
        }
        return out;
    }

    private static Double parse(Object v, String what, String studentNo) {
        String s = v == null ? "" : v.toString().trim();
        if (s.isEmpty()) return null;
        try { return Double.valueOf(s); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Invalid " + what + " mark for " + studentNo + ": '" + s + "'. Use numbers only."); }
    }
}
