package ksu.ui;

import ksu.db.Dao;
import ksu.model.Item;

import javax.swing.*;
import java.awt.*;
import java.awt.print.PrinterException;
import java.util.ArrayList;
import java.util.List;

public class StudentDashboard extends DashBase {
    private int semId = Dao.currentSemester().intId();

    public StudentDashboard() {
        super("STUDENT PORTAL", "Dashboard", "Profile", "Results", "Timetable", "Complaints");
        start();
    }

    @Override protected JComponent buildTab(int i) {
        return switch (i) {
            case 0 -> dashboard();
            case 1 -> profile();
            case 2 -> results();
            case 3 -> timetable();
            default -> complaints();
        };
    }

    @Override protected List<String> announcements() {
        return List.of("Only results published by your lecturer appear in this portal.",
                "Seat numbers are assigned automatically for every test and examination. Check the Timetable tab for your room and seat.",
                "Disagree with a mark? Submit a complaint from the Complaints tab and track the lecturer's response.");
    }

    @Override protected List<String> notifications() {
        List<String> n = new ArrayList<>();
        for (Object[] r : Dao.myComplaints()) if (r[4].equals("RESPONDED")) n.add("Response received for " + r[1] + " complaint");
        return n;
    }

    @Override protected void quickActions(JPopupMenu m) {
        JMenuItem c = new JMenuItem("New complaint");
        c.addActionListener(e -> goTo(4));
        JMenuItem t = new JMenuItem("My timetable");
        t.addActionListener(e -> goTo(3));
        m.add(c);
        m.add(t);
    }

    // ------------------------------------------------------------------ tabs
    private JComponent dashboard() {
        Page p = new Page();
        List<Item> sems = Dao.semesters();
        JComboBox<Item> box = Forms.combo(sems);
        for (Item s : sems) if (s.intId() == semId) box.setSelectedItem(s);
        box.addActionListener(e -> { semId = ((Item) box.getSelectedItem()).intId(); refresh(); });
        JPanel pick = Ui.flow(8, Ui.note("Select Semester"), box);
        String semName = sems.stream().filter(s -> s.intId() == semId).map(Item::label).findFirst().orElse("");
        p.add(Ui.titleBar("RESULTS: " + semName.toUpperCase(), pick));
        p.gap(16);

        List<Object[]> cur = Dao.myResults(semId), all = Dao.myResults(0);
        double mean = avg(cur), overall = avg(all);
        p.add(Ui.row(18,
                new StatPanel("MEAN SCORE", cur.isEmpty() ? "-" : String.format("%.1f", mean), "Selected semester",
                        new RingGauge(mean / 100, null, false, 70)),
                new StatPanel("OVERALL MEAN", all.isEmpty() ? "-" : String.format("%.1f", overall), "All published results",
                        new RingGauge(overall / 100, all.isEmpty() ? "-" : Dao.letter(overall), true, 120))));
        p.gap(18);

        List<Object[]> rows = new ArrayList<>();
        for (Object[] r : cur) rows.add(java.util.Arrays.copyOf(r, 7));
        p.add(card("SUBJECT-WISE MARKS", Tables.view(
                new String[]{"Code", "Subject", "Credits", "Coursework (/40)", "Exam (/60)", "Total (/100)", "Grade"}, rows, 8)));
        p.gap(10);
        p.add(Ui.note("Grades: A 70+, B 60-69, C 50-59, D 40-49, E below 40."));
        return p;
    }

    private static double avg(List<Object[]> rows) {
        if (rows.isEmpty()) return 0;
        double t = 0;
        for (Object[] r : rows) t += ((Number) r[5]).doubleValue();
        return t / rows.size();
    }

    private JComponent profile() {
        Page p = new Page();
        p.add(Ui.titleBar("MY PROFILE", null));
        p.gap(16);
        Object[] s = Dao.myProfile();
        p.add(card("Student details", infoGrid(new String[][]{
                {"Student number", Tables.fmt(s[0])}, {"Registration number", Tables.fmt(s[1])}, {"Name", Tables.fmt(s[2])},
                {"Date of birth", Tables.fmt(s[3])}, {"Gender", Tables.fmt(s[4]).equals("F") ? "Female" : "Male"}, {"Nationality", Tables.fmt(s[5])}})));
        p.gap(18);
        p.add(card("Registered course units", Tables.view(new String[]{"Code", "Course unit", "Credits", "Semester", "Lecturer"}, Dao.myRegistrations(), 8)));
        p.gap(18);
        JPasswordField o = Forms.pass(), n = Forms.pass();
        Btn save = new Btn("Change password", Btn.Kind.PRIMARY);
        save.addActionListener(e -> Ui.run(this, () -> {
            Dao.changePassword(new String(o.getPassword()), new String(n.getPassword()));
            o.setText(""); n.setText("");
            Ui.info(this, "Password changed.");
        }));
        Forms.Grid g = new Forms.Grid(2);
        g.add("Current password", o).add("New password (min 6 characters)", n);
        JPanel body = new JPanel(new BorderLayout(0, 8));
        body.setOpaque(false);
        body.add(g, BorderLayout.CENTER);
        body.add(leftAligned(save), BorderLayout.SOUTH);
        p.add(card("Security", body));
        return p;
    }

    private JComponent results() {
        Page p = new Page();
        List<Object[]> rows = Dao.myResults(0);
        JTable table = Tables.table(Tables.model(
                new String[]{"Code", "Subject", "Credits", "Coursework (/40)", "Exam (/60)", "Total (/100)", "Grade", "Semester"}, rows));
        Btn csv = new Btn("Download CSV", Btn.Kind.OUTLINE).small();
        csv.setIcon(Icons.get("download", 15));
        csv.addActionListener(e -> Tables.exportCsv(table, this, "my-results.csv"));
        Btn print = new Btn("Print", Btn.Kind.OUTLINE).small();
        print.setIcon(Icons.get("printer", 15));
        print.addActionListener(e -> {
            try { table.print(); } catch (PrinterException ex) { Ui.error(this, "Printing failed: " + ex.getMessage()); }
        });
        p.add(Ui.titleBar("MY EXAMINATION RESULTS", Ui.flow(8, csv, print)));
        p.gap(16);
        p.add(card("Published results (all semesters)", rows.isEmpty() ? Ui.note("No results have been published yet.") : Tables.scroll(table, 12)));
        return p;
    }

    private int selectedSession = 0;

    private JComponent timetable() {
        Page p = new Page();
        p.add(Ui.titleBar("MY TEST AND EXAMINATION TIMETABLE", null));
        p.gap(16);
        List<Object[]> full = Dao.myTimetable();
        List<Object[]> shown = new ArrayList<>();
        for (Object[] r : full) shown.add(java.util.Arrays.copyOf(r, r.length - 1));   // last column is the allocation id
        JTable table = Tables.table(Tables.model(new String[]{"Type", "Code", "Course unit", "Date", "Start", "End", "Room", "Seat"}, shown));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        if (full.isEmpty()) {
            p.add(card("Schedule, room and seat", Ui.note("Nothing to show yet.")));
            return p;
        }
        if (selectedSession >= full.size()) selectedSession = 0;
        p.add(card("Schedule, room and seat (click a row to see the room)", Tables.scroll(table, 8)));
        p.gap(18);

        JPanel mapHolder = new JPanel(new BorderLayout());
        mapHolder.setOpaque(false);
        RoundPanel mapCard = card("Room seating map", mapHolder);
        Runnable show = () -> {
            int allocId = ((Number) full.get(selectedSession)[8]).intValue();
            ksu.model.SeatInfo info = Dao.mySeatMap(allocId);
            JPanel body = new JPanel(new BorderLayout(0, 10));
            body.setOpaque(false);
            String msg = info.mySeat() != null
                    ? "Your seat for " + full.get(selectedSession)[1] + " " + full.get(selectedSession)[0] + " is number " + info.mySeat() + " in " + info.room() + "."
                    : "Seats for this paper have not been allocated yet. The examinations office will do this before the session.";
            body.add(Ui.label(msg, Theme.lex(Theme.W.MEDIUM, 14f), info.mySeat() != null ? Theme.ORANGE : Theme.MUTED), BorderLayout.NORTH);
            SeatMap map = new SeatMap(info);
            JPanel center = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
            center.setOpaque(false);
            center.add(map);
            body.add(center, BorderLayout.CENTER);
            mapHolder.removeAll();
            mapHolder.add(body, BorderLayout.CENTER);
            mapHolder.revalidate();
            mapHolder.repaint();
        };
        table.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || table.getSelectedRow() < 0) return;
            selectedSession = table.getSelectedRow();
            Ui.run(this, show);
        });
        table.setRowSelectionInterval(selectedSession, selectedSession);   // also draws the first map
        p.add(mapCard);
        p.gap(10);
        p.add(Ui.note("Seats are assigned automatically by the examinations office. You cannot choose or swap seats."));
        return p;
    }

    private JComponent complaints() {
        Page p = new Page();
        p.add(Ui.titleBar("RESULT COMPLAINTS", null));
        p.gap(16);
        List<Item> targets = Dao.myComplaintTargets();
        JComponent form;
        if (targets.isEmpty()) {
            form = Ui.note("You have no published results to complain about yet.");
        } else {
            JComboBox<Item> box = Forms.combo(targets);
            JTextArea msg = Forms.area(4);
            Btn send = new Btn("Send to lecturer", Btn.Kind.PRIMARY);
            send.setIcon(Icons.white("send", 16));
            send.addActionListener(e -> Ui.run(this, () -> {
                String[] key = ((Item) box.getSelectedItem()).strId().split("\\|");
                Dao.submitComplaint(key[0], Integer.parseInt(key[1]), msg.getText());
                Ui.info(this, "Your complaint was sent to the lecturer who teaches " + key[0] + ".");
                refresh();
            }));
            Forms.Grid g = new Forms.Grid(1);
            g.add("Result you are complaining about", box).add("What is wrong?", new JScrollPane(msg));
            JPanel body = new JPanel(new BorderLayout(0, 8));
            body.setOpaque(false);
            body.add(g, BorderLayout.CENTER);
            body.add(leftAligned(send), BorderLayout.SOUTH);
            form = body;
        }
        p.add(card("New complaint", form));
        p.gap(18);
        p.add(card("My complaints and responses", Tables.view(
                new String[]{"No.", "Unit", "Lecturer", "Complaint", "Status", "Submitted", "Lecturer response"}, Dao.myComplaints(), 8)));
        return p;
    }
}
