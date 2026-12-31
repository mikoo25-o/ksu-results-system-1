package ksu.ui;

import ksu.db.Dao;
import ksu.model.Item;

import javax.swing.*;
import java.util.List;

public class StaffDashboard extends DashBase {
    private int semId = Dao.defaultStaffSemester();
    private int unitIdx = 0;
    private final int[] seatSel = {0};
    private int selectedComplaint = -1;

    public StaffDashboard() {
        super("STAFF PORTAL", "Dashboard", "Marks Entry", "Seating", "Complaints", "Timetable");
        start();
    }

    @Override protected JComponent buildTab(int i) {
        return switch (i) {
            case 0 -> dashboard();
            case 1 -> marks();
            case 2 -> seating();
            case 3 -> complaints();
            default -> timetable();
        };
    }

    @Override protected List<String> announcements() {
        return List.of("You can only see and edit marks for the course units assigned to you.",
                "Click a yellow cell to type a mark. Save as you go; students see results only after you press Publish.",
                "Publishing needs coursework and exam marks for every registered student.",
                "The Seating tab shows where every student of your papers will sit.");
    }

    @Override protected List<String> notifications() {
        int n = Dao.pendingComplaints();
        return n == 0 ? List.of() : List.of(n + " complaint(s) awaiting your response");
    }

    @Override protected void quickActions(JPopupMenu m) {
        String[] names = {"Enter marks", "Seating arrangement", "Review complaints"};
        int[] tabs = {1, 2, 3};
        for (int i = 0; i < names.length; i++) {
            final int t = tabs[i];
            JMenuItem it = new JMenuItem(names[i]);
            it.addActionListener(e -> goTo(t));
            m.add(it);
        }
    }

    /** Semester choice, shared by the Dashboard, Marks Entry and Seating tabs. */
    private JComponent semesterPicker() {
        List<Item> sems = Dao.staffSemesters();
        if (sems.isEmpty()) return Ui.note("");
        JComboBox<Item> box = Forms.combo(sems);
        for (Item s : sems) if (s.intId() == semId) box.setSelectedItem(s);
        box.addActionListener(e -> {
            semId = ((Item) box.getSelectedItem()).intId();
            unitIdx = 0;
            seatSel[0] = 0;
            refresh();
        });
        return Ui.flow(8, Ui.note("Semester"), box);
    }

    private String semesterName() {
        for (Item s : Dao.semesters()) if (s.intId() == semId) return s.label();
        return "";
    }

    private static final String NO_UNITS = "No course units are assigned to you in this semester. The System Administrator assigns lecturers "
            + "in Academics > Assign lecturer to course unit. If you teach in another semester, choose it from the Semester list.";

    private JComponent dashboard() {
        Page p = new Page();
        p.add(Ui.titleBar("MY COURSE UNITS: " + semesterName().toUpperCase(), semesterPicker()));
        p.gap(16);
        List<Object[]> units = Dao.myUnits(semId);
        int done = 0;
        for (Object[] u : units) {
            int reg = ((Number) u[3]).intValue(), pub = ((Number) u[5]).intValue();
            if (reg > 0 && pub == reg) done++;
        }
        List<Object[]> comps = Dao.lecturerComplaints();
        int pending = Dao.pendingComplaints();
        p.add(Ui.row(18,
                new StatPanel("COURSE UNITS", String.valueOf(units.size()), done + " fully published",
                        new RingGauge(units.isEmpty() ? 0 : done / (double) units.size(), done + "/" + units.size(), false, 76)),
                new StatPanel("PENDING COMPLAINTS", String.valueOf(pending), "Awaiting your response",
                        new RingGauge(comps.isEmpty() ? 1 : 1 - pending / (double) comps.size(), String.valueOf(pending), true, 120))));
        p.gap(18);
        p.add(card("COURSE UNITS I TEACH", units.isEmpty() ? Ui.note(NO_UNITS) : Tables.view(
                new String[]{"Code", "Course unit", "Credits", "Registered", "Marks entered", "Published"}, units, 8)));
        return p;
    }

    private JComponent marks() {
        Page p = new Page();
        List<Item> units = Dao.myUnitItems(semId);
        if (units.isEmpty()) {
            p.add(Ui.titleBar("MARKS ENTRY", semesterPicker()));
            p.gap(16);
            p.add(card("No course units", Ui.note(NO_UNITS)));
            return p;
        }
        if (unitIdx >= units.size()) unitIdx = 0;
        JComboBox<Item> box = Forms.combo(units);
        box.setPreferredSize(new java.awt.Dimension(260, 38));
        box.setSelectedIndex(unitIdx);
        box.addActionListener(e -> { unitIdx = box.getSelectedIndex(); refresh(); });
        String code = units.get(unitIdx).strId();
        p.add(Ui.titleBar("MARKS ENTRY", Ui.flow(14, semesterPicker(), Ui.flow(8, Ui.note("Course unit"), box))));
        p.gap(16);

        List<Object[]> data = Dao.marks(code, semId);
        if (data.isEmpty()) {
            p.add(card(code + ": no students", Ui.note("No students are registered for " + code + " in this semester yet. "
                    + "The System Administrator registers students in the Registration tab. They then appear here and you can enter their marks.")));
            return p;
        }
        JTable table = MarksTable.build(data);
        Btn save = new Btn("Save marks", Btn.Kind.OUTLINE).small();
        save.setIcon(Icons.get("save", 15));
        save.addActionListener(e -> Ui.run(this, () -> { int n = saveAll(table, code); Ui.info(this, n + " record(s) saved."); refresh(); }));
        Btn publish = new Btn("Publish results", Btn.Kind.PRIMARY).small();
        publish.setIcon(Icons.white("send", 15));
        publish.addActionListener(e -> Ui.run(this, () -> {
            saveAll(table, code);
            if (!Ui.confirm(this, "Publish " + code + " results? Students will be able to see them immediately.")) { refresh(); return; }
            int n = Dao.publish(code, semId);
            Ui.info(this, n + " result(s) published for " + code + ".");
            refresh();
        }));
        p.add(card(code + ": registered students (click a yellow cell and type the mark)", Tables.scroll(table, 12)));
        p.gap(12);
        p.add(Ui.flow(10, save, publish));
        p.gap(8);
        p.add(Ui.note("Coursework is out of 40 and the exam out of 60. Press Enter or click another cell to confirm a mark, then Save marks. "
                + "You may correct marks again after publishing."));
        return p;
    }

    private int saveAll(JTable table, String code) {
        List<Object[]> work = MarksTable.entries(table);
        for (Object[] w : work) Dao.saveMark(code, semId, (String) w[0], (Double) w[1], (Double) w[2]);
        return work.size();
    }

    private JComponent seating() {
        return seatingTab("SEATING ARRANGEMENT", Dao.staffSessions(semId), seatSel, Dao::staffSeatMap, Dao::staffSeating,
                "No tests or examinations are scheduled yet for the course units you teach.");
    }

    private JComponent complaints() {
        Page p = new Page();
        p.add(Ui.titleBar("STUDENT COMPLAINTS", null));
        p.gap(16);
        List<Object[]> rows = Dao.lecturerComplaints();
        JTable table = Tables.table(Tables.model(
                new String[]{"No.", "Student", "Name", "Unit", "Complaint", "Status", "Submitted", "Your response"}, rows));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            int r = table.getSelectedRow();
            selectedComplaint = r < 0 ? -1 : Integer.parseInt(table.getValueAt(r, 0).toString());
        });
        selectedComplaint = -1;
        p.add(card("Complaints about my course units", rows.isEmpty() ? Ui.note("No complaints so far.") : Tables.scroll(table, 8)));
        p.gap(18);
        JTextArea reply = Forms.area(4);
        Btn send = new Btn("Send response", Btn.Kind.PRIMARY);
        send.setIcon(Icons.white("corner-up-left", 16));
        send.addActionListener(e -> Ui.run(this, () -> {
            if (selectedComplaint < 0) throw new IllegalArgumentException("Select a complaint in the table first.");
            Dao.respond(selectedComplaint, reply.getText());
            Ui.info(this, "Response sent to the student.");
            refresh();
        }));
        JPanel body = new JPanel(new java.awt.BorderLayout(0, 8));
        body.setOpaque(false);
        body.add(new JScrollPane(reply), java.awt.BorderLayout.CENTER);
        body.add(leftAligned(send), java.awt.BorderLayout.SOUTH);
        p.add(card("Respond to the selected complaint", body));
        return p;
    }

    private JComponent timetable() {
        Page p = new Page();
        p.add(Ui.titleBar("FACULTY TEST AND EXAMINATION TIMETABLE", null));
        p.gap(16);
        p.add(card("All scheduled tests and examinations", Tables.view(
                new String[]{"Type", "Code", "Course unit", "Department", "Date", "Start", "End", "Room", "Capacity"}, Dao.facultyTimetable(), 12)));
        return p;
    }
}
