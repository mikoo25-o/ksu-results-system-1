package ksu.ui;

import ksu.db.Dao;
import ksu.model.Item;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

public class AdminDashboard extends DashBase {
    public AdminDashboard() {
        super("SYSTEM ADMINISTRATOR PORTAL", "Dashboard", "Accounts", "People", "Academics", "Registration", "Rooms & Exams", "Seating Plan", "Audit Log");
        start();
    }

    @Override protected JComponent buildTab(int i) {
        return switch (i) {
            case 0 -> dashboard();
            case 1 -> accounts();
            case 2 -> people();
            case 3 -> academics();
            case 4 -> registration();
            case 5 -> roomsAndExams();
            case 6 -> seatingPlan();
            default -> audit();
        };
    }

    @Override protected List<String> announcements() {
        return List.of("You maintain the foundation data: accounts, departments, course units, registrations, rooms and schedules.",
                "Lecturers enter results for their own papers. Administrators do not edit marks.",
                "Run automatic seating after registrations and room bookings are final.");
    }

    @Override protected void quickActions(JPopupMenu m) {
        String[] names = {"Create account", "Register student", "Schedule a test or exam"};
        int[] tabs = {1, 4, 5};
        for (int i = 0; i < names.length; i++) {
            final int t = tabs[i];
            JMenuItem it = new JMenuItem(names[i]);
            it.addActionListener(e -> goTo(t));
            m.add(it);
        }
    }

    // ------------------------------------------------------------------ helpers
    private Btn action(String text, Runnable work) {
        Btn b = new Btn(text, Btn.Kind.PRIMARY);
        b.addActionListener(e -> Ui.run(this, () -> { work.run(); refresh(); }));
        return b;
    }

    private JPanel formCard(String title, Forms.Grid grid, Btn... buttons) {
        JPanel body = new JPanel(new BorderLayout(0, 8));
        body.setOpaque(false);
        body.add(grid, BorderLayout.CENTER);
        body.add(Ui.flow(10, buttons), BorderLayout.SOUTH);
        return card(title, body);
    }

    private static LocalDate date(JTextField f, String label) {
        try { return LocalDate.parse(f.getText().trim()); }
        catch (DateTimeParseException e) { throw new IllegalArgumentException(label + " must be a date written as YYYY-MM-DD."); }
    }

    private static LocalTime time(JTextField f, String label) {
        try { return LocalTime.parse(f.getText().trim()); }
        catch (DateTimeParseException e) { throw new IllegalArgumentException(label + " must be a time written as HH:MM (24-hour)."); }
    }

    private static int number(JTextField f, String label) {
        try { return Integer.parseInt(f.getText().trim()); }
        catch (NumberFormatException e) { throw new IllegalArgumentException(label + " must be a whole number."); }
    }

    private void done(String msg) { Ui.info(this, msg); }

    // ------------------------------------------------------------------ tabs
    private JComponent dashboard() {
        Page p = new Page();
        p.add(Ui.titleBar("SYSTEM OVERVIEW", null));
        p.gap(16);
        Map<String, Integer> c = Dao.adminCounts();
        int seats = c.get("Seats allocated");
        p.add(Ui.row(18,
                new StatPanel("STUDENTS", String.valueOf(c.get("Students")), c.get("Registrations") + " course registrations",
                        new RingGauge(1, String.valueOf(c.get("Students")), false, 76)),
                new StatPanel("OPEN COMPLAINTS", String.valueOf(c.get("Open complaints")), seats + " seats allocated so far",
                        new RingGauge(c.get("Published results") / (double) Math.max(1, c.get("Published results") + c.get("Open complaints")),
                                String.valueOf(c.get("Published results")), true, 120))));
        p.gap(18);
        JPanel list = new JPanel(new GridLayout(0, 2, 30, 0));
        list.setOpaque(false);
        for (Map.Entry<String, Integer> e : c.entrySet()) {
            JPanel row = new JPanel(new BorderLayout());
            row.setOpaque(false);
            row.setBorder(BorderFactory.createEmptyBorder(7, 0, 7, 0));
            row.add(Ui.label(e.getKey(), Theme.lex(Theme.W.REGULAR, 13.5f), Theme.TEXT), BorderLayout.WEST);
            row.add(Ui.label(String.valueOf(e.getValue()), Theme.lex(Theme.W.SEMIBOLD, 14f), Theme.NAVY), BorderLayout.EAST);
            list.add(row);
        }
        p.add(card("RECORDS IN THE CENTRAL DATABASE", list));
        return p;
    }

    private JTable selectedAccountTable;

    private JComponent accounts() {
        Page p = new Page();
        p.add(Ui.titleBar("USER ACCOUNTS AND ACCESS RIGHTS", null));
        p.gap(16);
        JTextField user = Forms.text(), name = Forms.text(), ref = Forms.text();
        JPasswordField pw = Forms.pass();
        JComboBox<String> role = Forms.combo("STUDENT", "STAFF", "HOD", "ADMIN");
        Forms.Grid g = new Forms.Grid(3);
        g.add("Username", user).add("Initial password", pw).add("Role", role)
         .add("Student no. / Staff ID (blank for admin)", ref).addWide("Full name", name);
        p.add(formCard("Create account", g, action("Create account", () -> {
            Dao.createAccount(user.getText(), new String(pw.getPassword()), (String) role.getSelectedItem(), ref.getText(), name.getText());
            done("Account created.");
        })));
        p.gap(18);

        List<Object[]> rows = Dao.listAccounts();
        selectedAccountTable = Tables.table(Tables.model(new String[]{"Id", "Username", "Name", "Role", "Linked record", "Status"}, rows));
        selectedAccountTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Btn off = new Btn("Deactivate", Btn.Kind.DANGER).small();
        Btn on = new Btn("Activate", Btn.Kind.OUTLINE).small();
        Btn reset = new Btn("Reset password", Btn.Kind.OUTLINE).small();
        off.addActionListener(e -> Ui.run(this, () -> { Dao.setAccountActive(selectedUserId(), false); refresh(); }));
        on.addActionListener(e -> Ui.run(this, () -> { Dao.setAccountActive(selectedUserId(), true); refresh(); }));
        reset.addActionListener(e -> Ui.run(this, () -> {
            int id = selectedUserId();
            String np = JOptionPane.showInputDialog(this, "New password for the selected account (min 6 characters):");
            if (np == null) return;
            Dao.resetPassword(id, np);
            done("Password reset.");
        }));
        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.setOpaque(false);
        body.add(Tables.scroll(selectedAccountTable, 10), BorderLayout.CENTER);
        body.add(Ui.flow(10, on, off, reset), BorderLayout.SOUTH);
        p.add(card("All accounts (select a row to change access)", body));
        return p;
    }

    private int selectedUserId() {
        int r = selectedAccountTable.getSelectedRow();
        if (r < 0) throw new IllegalArgumentException("Select an account in the table first.");
        return Integer.parseInt(selectedAccountTable.getValueAt(r, 0).toString());
    }

    private JComponent people() {
        Page p = new Page();
        p.add(Ui.titleBar("STUDENTS AND STAFF", null));
        p.gap(16);
        JTextField no = Forms.text(), reg = Forms.text(), sname = Forms.text(), dob = Forms.text(), nat = Forms.text();
        nat.setText("Kenyan");
        JPasswordField spw = Forms.pass();
        JComboBox<String> sg = Forms.combo("F", "M");
        Forms.Grid g1 = new Forms.Grid(3);
        g1.add("Student number", no).add("Registration number (e.g. KSU/CS/005/2025)", reg).add("Full name", sname)
          .add("Date of birth (YYYY-MM-DD)", dob).add("Gender", sg).add("Nationality", nat).add("Initial password", spw);
        p.add(formCard("Register student (also creates the login)", g1, action("Register student", () -> {
            Dao.createStudent(no.getText(), reg.getText(), sname.getText(), date(dob, "Date of birth"), (String) sg.getSelectedItem(),
                    nat.getText(), new String(spw.getPassword()));
            done("Student registered.");
        })));
        p.gap(18);

        JTextField sid = Forms.text(), name = Forms.text(), rank = Forms.text(), sdob = Forms.text();
        JPasswordField tpw = Forms.pass();
        JComboBox<String> tg = Forms.combo("F", "M");
        JComboBox<Item> dept = Forms.combo(Dao.deptItems());
        Forms.Grid g2 = new Forms.Grid(3);
        g2.add("Staff ID (e.g. STF008)", sid).add("Full name", name).add("Rank (e.g. Lecturer)", rank)
          .add("Date of birth (YYYY-MM-DD)", sdob).add("Gender", tg).add("Department", dept).add("Initial password", tpw);
        p.add(formCard("Add staff member (also creates the login)", g2, action("Add staff", () -> {
            Dao.createStaff(sid.getText(), name.getText(), rank.getText(), date(sdob, "Date of birth"), (String) tg.getSelectedItem(),
                    Forms.selectedInt(dept), new String(tpw.getPassword()));
            done("Staff member added.");
        })));
        p.gap(18);
        p.add(card("Students", Tables.view(new String[]{"Student no.", "Registration no.", "Name", "Date of birth", "Gender", "Nationality"}, Dao.listStudents(), 8)));
        p.gap(18);
        p.add(card("Staff", Tables.view(new String[]{"Staff ID", "Name", "Rank", "Department", "Gender"}, Dao.listStaff(), 8)));
        return p;
    }

    private JComponent academics() {
        Page p = new Page();
        p.add(Ui.titleBar("SEMESTERS, DEPARTMENTS AND COURSE UNITS", null));
        p.gap(16);
        JTextField semName = Forms.text(), semStart = Forms.text(), semEnd = Forms.text();
        semStart.setText(LocalDate.now().toString());
        semEnd.setText(LocalDate.now().plusMonths(4).toString());
        JCheckBox makeCurrent = new JCheckBox("Make this the current semester", true);
        makeCurrent.setOpaque(false);
        makeCurrent.setFont(Theme.lex(Theme.W.REGULAR, 13f));
        Forms.Grid gs = new Forms.Grid(2);
        gs.addWide("Semester name (e.g. 2026/2027 Semester 1)", semName).add("Start (YYYY-MM-DD)", semStart).add("End (YYYY-MM-DD)", semEnd).addWide("", makeCurrent);
        JComboBox<Item> curBox = Forms.combo(Dao.semesters());
        Forms.Grid gc = new Forms.Grid(1);
        gc.add("Semester", curBox);
        p.add(Ui.row(18,
                formCard("Create semester", gs, action("Create semester", () -> {
                    Dao.createSemester(semName.getText(), date(semStart, "Start date"), date(semEnd, "End date"), makeCurrent.isSelected());
                    done("Semester created.");
                })),
                formCard("Change the current semester", gc, action("Set as current", () -> {
                    Dao.setCurrentSemester(Forms.selectedInt(curBox));
                    done("Current semester updated. Lecturers and students now see this semester by default.");
                }))));
        p.gap(18);
        p.add(card("Semesters", Tables.view(new String[]{"Id", "Semester", "Start", "End", "Status"}, Dao.listSemesters(), 5)));
        p.gap(18);
        JTextField dname = Forms.text();
        Forms.Grid g1 = new Forms.Grid(1);
        g1.add("Department name", dname);
        JComboBox<Item> hodDept = Forms.combo(Dao.deptItems()), hodStaff = Forms.combo(Dao.staffItems());
        Forms.Grid g2 = new Forms.Grid(2);
        g2.add("Department", hodDept).add("Head of Department", hodStaff);
        p.add(Ui.row(18,
                formCard("Create department", g1, action("Create department", () -> { Dao.createDepartment(dname.getText()); done("Department created."); })),
                formCard("Assign Head of Department", g2, action("Assign HoD", () -> {
                    Dao.assignHod(Forms.selectedInt(hodDept), Forms.selectedId(hodStaff));
                    done("Head of Department assigned. Their login now opens the HoD portal.");
                }))));
        p.gap(18);
        JTextField code = Forms.text(), cname = Forms.text(), credits = Forms.text();
        credits.setText("3");
        JComboBox<Item> home = Forms.combo(Dao.deptItems());
        Forms.Grid g3 = new Forms.Grid(2);
        g3.add("Course code (e.g. CSC104)", code).add("Course name", cname).add("Credit units", credits).add("Home department", home);
        JComboBox<Item> lec = Forms.combo(Dao.staffItems()), course = Forms.combo(Dao.courseItems()), sem = Forms.combo(Dao.semesters());
        Forms.Grid g4 = new Forms.Grid(1);
        g4.add("Lecturer", lec).add("Course unit", course).add("Semester", sem);
        p.add(Ui.row(18,
                formCard("Create course unit", g3, action("Create course unit", () -> {
                    Dao.createCourseUnit(code.getText(), cname.getText(), number(credits, "Credit units"), Forms.selectedInt(home));
                    done("Course unit created.");
                })),
                formCard("Assign lecturer to course unit", g4, action("Assign lecturer", () -> {
                    Dao.assignLecturer(Forms.selectedId(lec), Forms.selectedId(course), Forms.selectedInt(sem));
                    done("Lecturer assigned.");
                }))));
        p.gap(18);
        p.add(card("Departments", Tables.view(new String[]{"Id", "Department", "Head of Department"}, Dao.listDepartments(), 6)));
        p.gap(18);
        p.add(card("Course units", Tables.view(new String[]{"Code", "Course unit", "Credits", "Home department", "Lecturer"}, Dao.listCourseUnits(), 8)));
        return p;
    }

    private JComponent registration() {
        Page p = new Page();
        p.add(Ui.titleBar("COURSE REGISTRATION", null));
        p.gap(16);
        JComboBox<Item> st = Forms.combo(Dao.studentItems()), co = Forms.combo(Dao.courseItems()), se = Forms.combo(Dao.semesters());
        st.setPreferredSize(new Dimension(220, 38));
        Forms.Grid g = new Forms.Grid(3);
        g.add("Student", st).add("Course unit", co).add("Semester", se);
        p.add(formCard("Register a student for a course unit", g, action("Register", () -> {
            done(Dao.registerStudent(Forms.selectedId(st), Forms.selectedId(co), Forms.selectedInt(se)));
        })));
        p.gap(18);
        p.add(card("Registrations", Tables.view(new String[]{"Student no.", "Name", "Code", "Course unit", "Semester"}, Dao.listRegistrations(), 12)));
        return p;
    }

    private JComponent roomsAndExams() {
        Page p = new Page();
        p.add(Ui.titleBar("ROOMS, SCHEDULES AND SEATING", null));
        p.gap(16);
        JTextField rn = Forms.text(), cap = Forms.text();
        Forms.Grid g1 = new Forms.Grid(2);
        g1.add("Room name", rn).add("Capacity (seats)", cap);

        JComboBox<Item> sessions = Forms.combo(Dao.sessions());
        sessions.setPreferredSize(new Dimension(260, 38));
        Forms.Grid g2 = new Forms.Grid(1);
        g2.add("Test / exam session", sessions);
        Btn run = new Btn("Run automatic seating", Btn.Kind.ORANGE);
        run.setIcon(Icons.white("shuffle", 16));
        run.addActionListener(e -> Ui.run(this, () -> {
            String msg = Dao.runSeating(Forms.selectedInt(sessions));
            done(msg);
            refresh();
        }));
        p.add(Ui.row(18,
                formCard("Create room", g1, action("Create room", () -> { Dao.createRoom(rn.getText(), number(cap, "Capacity")); done("Room created."); })),
                formCard("Re-shuffle seats for a session (seats are normally assigned automatically)", g2, run)));
        p.gap(18);

        JComboBox<Item> room = Forms.combo(Dao.roomItems()), course = Forms.combo(Dao.courseItems()), sem = Forms.combo(Dao.semesters());
        JComboBox<String> type = Forms.combo("TEST", "EXAM");
        JTextField d = Forms.text(), s = Forms.text(), e = Forms.text();
        d.setText(LocalDate.now().plusDays(14).toString());
        s.setText("09:00");
        e.setText("12:00");
        Forms.Grid g3 = new Forms.Grid(4);
        g3.add("Course unit", course).add("Room", room).add("Semester", sem).add("Type", type)
          .add("Date (YYYY-MM-DD)", d).add("Start (HH:MM)", s).add("End (HH:MM)", e);
        p.add(formCard("Schedule a test or examination (add one row per room for large papers)", g3, action("Schedule", () -> {
            done(Dao.createAllocation(Forms.selectedInt(room), Forms.selectedId(course), Forms.selectedInt(sem), (String) type.getSelectedItem(),
                    date(d, "Date"), time(s, "Start time"), time(e, "End time")));
        })));
        p.gap(18);
        p.add(card("Rooms", Tables.view(new String[]{"Id", "Room", "Capacity"}, Dao.listRooms(), 6)));
        p.gap(18);
        p.add(card("Schedule and room allocations", Tables.view(
                new String[]{"Id", "Type", "Course", "Date", "Start", "End", "Room", "Seated", "Capacity"}, Dao.listSchedule(), 10)));
        return p;
    }

    private final int[] seatSel = {0};

    private JComponent seatingPlan() {
        return seatingTab("SEATING PLAN", Dao.adminSessionRooms(), seatSel, Dao::adminSeatMap, Dao::adminSeating,
                "No tests or examinations are scheduled yet. Use Rooms & Exams to schedule one.");
    }

    private JComponent audit() {
        Page p = new Page();
        p.add(Ui.titleBar("AUDIT LOG", null));
        p.gap(16);
        p.add(card("Latest 200 recorded changes", Tables.view(new String[]{"No.", "User", "Action", "Details", "Time"}, Dao.auditLog(), 14)));
        return p;
    }
}
