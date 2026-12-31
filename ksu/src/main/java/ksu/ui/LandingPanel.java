package ksu.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Public landing page. Layout follows the reference (orange utility bar, white header with logo and navigation,
 * full-bleed hero with large uppercase text). Content is plain text over the page and the two photographs: no cards.
 */
public class LandingPanel extends JPanel {
    private final Map<String, JComponent> sections = new LinkedHashMap<>();
    private final JScrollPane scroll;
    private final Page page = new Page();
    private final JTextField search = new JTextField();

    public LandingPanel() {
        super(new BorderLayout());
        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(utilityBar());
        top.add(header());
        add(top, BorderLayout.NORTH);

        page.setOpaque(true);
        page.setBackground(Color.WHITE);
        page.add(new Hero());
        addSection("about", aboutSection());
        addSection("academics", academicsSection());
        addSection("portal", portalSection());
        addSection("steps", stepsSection());
        addSection("exams", examsSection());
        addSection("contact", contactSection());
        scroll = new JScrollPane(page, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(22);
        add(scroll, BorderLayout.CENTER);
    }

    private void addSection(String key, JComponent c) { sections.put(key, c); page.add(c); }

    // ------------------------------------------------------------------ top bar and header
    private JComponent utilityBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.ORANGE);
        bar.setBorder(new EmptyBorder(0, 52, 0, 40));
        bar.setPreferredSize(new Dimension(100, 42));
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 26, 9));
        left.setOpaque(false);
        left.add(link("Students", () -> AppFrame.showLogin("STUDENT")));
        left.add(link("Lecturers & Staff", () -> AppFrame.showLogin("STAFF")));
        left.add(link("Heads of Department", () -> AppFrame.showLogin("HOD")));
        left.add(link("Administrators", () -> AppFrame.showLogin("ADMIN")));
        bar.add(left, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 18, 6));
        right.setOpaque(false);
        right.add(link("Timetables", () -> scrollTo("exams")));
        right.add(link("Contact", () -> scrollTo("contact")));
        Btn signIn = new Btn("Sign in", Btn.Kind.WHITE_OUTLINE).small();
        signIn.setIcon(Icons.white("log-in", 14));
        signIn.setFont(Theme.mont(Theme.W.SEMIBOLD, 12f));
        signIn.addActionListener(e -> AppFrame.showLogin("STUDENT"));
        right.add(signIn);
        right.add(searchBox());
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private JComponent searchBox() {
        JPanel box = new JPanel(new BorderLayout(4, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.aa(g2);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                g2.dispose();
            }
        };
        box.setOpaque(false);
        box.setBorder(new EmptyBorder(0, 10, 0, 8));
        box.setPreferredSize(new Dimension(190, 28));
        search.setBorder(null);
        search.setOpaque(false);
        search.setFont(Theme.mont(Theme.W.REGULAR, 12f));
        search.setToolTipText("Type a topic such as exams, seating, complaints or contact, then press Enter");
        search.addActionListener(e -> doSearch(search.getText().trim().toLowerCase()));
        box.add(search, BorderLayout.CENTER);
        box.add(new JLabel(Icons.get("search", 16)), BorderLayout.EAST);
        return box;
    }

    private void doSearch(String q) {
        if (q.isEmpty()) return;
        String[][] map = {{"about", "about"}, {"universit", "about"}, {"academ", "academics"}, {"depart", "academics"}, {"course", "academics"},
                {"computer", "academics"}, {"business", "academics"}, {"engineer", "academics"}, {"portal", "portal"}, {"student", "portal"},
                {"lecturer", "portal"}, {"staff", "portal"}, {"hod", "portal"}, {"admin", "portal"}, {"result", "steps"}, {"mark", "steps"},
                {"publish", "steps"}, {"exam", "exams"}, {"test", "exams"}, {"timetable", "exams"}, {"seat", "exams"}, {"complaint", "exams"},
                {"contact", "contact"}, {"phone", "contact"}, {"email", "contact"}, {"address", "contact"}};
        for (String[] m : map) if (q.contains(m[0])) { scrollTo(m[1]); return; }
        Ui.info(this, "No section matches \"" + q + "\". Try: about, academics, portal, results, exams, seating, complaints or contact.");
    }

    private JComponent header() {
        JPanel h = new JPanel(new BorderLayout());
        h.setBackground(Color.WHITE);
        h.setBorder(new EmptyBorder(14, 52, 14, 40));
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        brand.setOpaque(false);
        brand.add(new JLabel(Theme.crest(58)));
        JPanel words = new JPanel();
        words.setOpaque(false);
        words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
        JLabel big = Ui.label("KISII STATE", new Font(Font.SERIF, Font.BOLD, 36), Theme.ORANGE);
        words.add(big);
        words.add(Ui.label("University  |  Fons Scientiae", Theme.mont(Theme.W.REGULAR, 11.5f), Theme.ORANGE));
        brand.add(words);
        brand.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        brand.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent e) { scrollTo("top"); } });
        h.add(brand, BorderLayout.WEST);

        JPanel nav = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 18));
        nav.setOpaque(false);
        nav.add(new NavItem("About", false, () -> scrollTo("about")));
        nav.add(new NavItem("Academics", true, null, "Computer Science", "Business Studies", "Electrical Engineering"));
        nav.add(new NavItem("Results Portal", true, null, "Student login", "Staff login", "Head of Department login", "Administrator login"));
        nav.add(new NavItem("Examinations", true, null, "Timetables", "Automatic seating", "Complaints", "How results are published"));
        nav.add(new NavItem("Contact", false, () -> scrollTo("contact")));
        h.add(nav, BorderLayout.EAST);
        return h;
    }

    private JComponent link(String text, Runnable r) {
        JLabel l = Ui.label(text, Theme.mont(Theme.W.SEMIBOLD, 12f), Color.WHITE);
        l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        l.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { r.run(); }
            @Override public void mouseEntered(MouseEvent e) { l.setText("<html><u>" + text + "</u></html>"); }
            @Override public void mouseExited(MouseEvent e) { l.setText(text); }
        });
        return l;
    }

    private class NavItem extends JButton {
        private final String[] choices;
        NavItem(String text, boolean chevron, Runnable action, String... choices) {
            super(text.toUpperCase());
            this.choices = choices;
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false);
            setFont(Theme.mont(Theme.W.SEMIBOLD, 12.5f));
            setForeground(new Color(0x333333));
            setBorder(new EmptyBorder(8, 12, 8, 12));
            setHorizontalTextPosition(SwingConstants.LEFT);
            setIconTextGap(5);
            if (chevron) setIcon(Icons.get("chevron-down", 12));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { setForeground(Theme.ORANGE); }
                @Override public void mouseExited(MouseEvent e) { setForeground(new Color(0x333333)); }
            });
            addActionListener(e -> { if (action != null) action.run(); else popup(); });
        }
        private void popup() {
            JPopupMenu m = new JPopupMenu();
            for (String c : choices) {
                JMenuItem it = new JMenuItem(c);
                it.setFont(Theme.mont(Theme.W.REGULAR, 13f));
                it.addActionListener(e -> choose(c));
                m.add(it);
            }
            m.show(this, 0, getHeight());
        }
    }

    private void choose(String c) {
        switch (c) {
            case "Computer Science", "Business Studies", "Electrical Engineering" -> scrollTo("academics");
            case "Student login" -> AppFrame.showLogin("STUDENT");
            case "Staff login" -> AppFrame.showLogin("STAFF");
            case "Head of Department login" -> AppFrame.showLogin("HOD");
            case "Administrator login" -> AppFrame.showLogin("ADMIN");
            case "How results are published" -> scrollTo("steps");
            default -> scrollTo("exams");
        }
    }

    private void scrollTo(String key) {
        JComponent target = key.equals("top") ? null : sections.get(key);
        JViewport vp = scroll.getViewport();
        int max = Math.max(0, page.getHeight() - vp.getHeight());
        int dest = target == null ? 0 : Math.max(0, Math.min(target.getY(), max));
        Timer t = new Timer(12, null);
        t.addActionListener(e -> {
            Point p = vp.getViewPosition();
            int diff = dest - p.y;
            if (Math.abs(diff) < 6) { vp.setViewPosition(new Point(0, dest)); t.stop(); }
            else vp.setViewPosition(new Point(0, p.y + diff / 6 + (diff > 0 ? 1 : -1)));
        });
        t.start();
    }

    // ------------------------------------------------------------------ hero
    private class Hero extends JPanel {
        private final Image[] slides = {Theme.image("graduation.png").getImage(), Theme.image("campus.png").getImage()};
        private int idx = 0;
        private final Timer timer = new Timer(6500, e -> { idx = (idx + 1) % slides.length; repaint(); });
        private final JButton pause = new JButton(Icons.white("pause", 22));
        private final JButton tab = new JButton();

        Hero() {
            setLayout(null);
            setPreferredSize(new Dimension(100, 560));
            pause.setContentAreaFilled(false); pause.setBorderPainted(false); pause.setFocusPainted(false);
            pause.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            pause.setToolTipText("Pause or play the slideshow");
            pause.addActionListener(e -> {
                if (timer.isRunning()) { timer.stop(); pause.setIcon(Icons.white("play", 22)); }
                else { timer.start(); pause.setIcon(Icons.white("pause", 22)); }
            });
            tab.setContentAreaFilled(false); tab.setBorderPainted(false); tab.setFocusPainted(false);
            tab.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            tab.addActionListener(e -> AppFrame.showLogin("STUDENT"));
            add(pause);
            add(tab);
            timer.start();
        }

        @Override public void removeNotify() { timer.stop(); super.removeNotify(); }

        @Override public void doLayout() {
            pause.setBounds(getWidth() - 100, getHeight() - 90, 52, 52);
            tab.setBounds(getWidth() - 200, getHeight() / 2 - 20, 200, 92);
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.aa(g2);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            drawCover(g2, slides[idx], getWidth(), getHeight());
            g2.setPaint(new GradientPaint(0, 0, new Color(0, 0, 0, 170), getWidth() * 0.65f, 0, new Color(0, 0, 0, 0)));
            g2.fillRect(0, 0, getWidth(), getHeight());
            String[] lines = {"THE SOURCE", "OF KNOWLEDGE", "SHAPES THE", "FUTURE"};
            g2.setFont(Theme.mont(Theme.W.EXTRABOLD, 66f));
            g2.setColor(Color.WHITE);
            int y = 150;
            for (String l : lines) { g2.drawString(l, 62, y); y += 76; }
            // right-hand tab (like the UT "Our Tower" tab)
            int tx = getWidth() - 200, ty = getHeight() / 2 - 20;
            g2.setColor(Theme.ORANGE);
            g2.fillRect(tx, ty, 200, 92);
            g2.drawImage(Icons.white("graduation-cap", 48).getImage(), tx + 14, ty + 22, 44, 44, null);
            g2.setColor(Color.WHITE);
            g2.setFont(Theme.mont(Theme.W.EXTRABOLD, 15f));
            g2.drawString("RESULTS", tx + 68, ty + 40);
            g2.drawString("PORTAL", tx + 68, ty + 58);
            g2.setFont(Theme.mont(Theme.W.SEMIBOLD, 10.5f));
            g2.drawString("SIGN IN \u2192", tx + 68, ty + 76);
            // pause button disc
            g2.setColor(new Color(60, 60, 60, 190));
            g2.fillOval(getWidth() - 100, getHeight() - 90, 52, 52);
            g2.dispose();
        }
    }

    private static void drawCover(Graphics2D g2, Image img, int w, int h) {
        int iw = img.getWidth(null), ih = img.getHeight(null);
        double s = Math.max(w / (double) iw, h / (double) ih);
        int dw = (int) Math.ceil(iw * s), dh = (int) Math.ceil(ih * s);
        g2.drawImage(img, (w - dw) / 2, (h - dh) / 2, dw, dh, null);
    }

    // ------------------------------------------------------------------ sections (text only)
    private static class Section extends JPanel {
        Section(Color bg) { super(new GridBagLayout()); setBackground(bg); setOpaque(true); }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
    }

    private static class ImageSection extends Section {
        private final Image img;
        ImageSection(String file) { super(new Color(0x222222)); img = Theme.image(file).getImage(); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            drawCover(g2, img, getWidth(), getHeight());
            g2.setColor(new Color(0, 0, 0, 165));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
        }
    }

    private static JPanel column(int pad, JComponent... items) {
        JPanel c = new JPanel();
        c.setOpaque(false);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.setBorder(new EmptyBorder(pad, 0, pad, 0));
        for (JComponent i : items) { i.setAlignmentX(LEFT_ALIGNMENT); c.add(i); }
        return c;
    }

    private static JLabel kicker(String t, Color c) { return Ui.label(t.toUpperCase(), Theme.mont(Theme.W.BOLD, 12.5f), c); }
    private static JLabel title(String t, int width, Color c) {
        JLabel l = Ui.label("<html><div style='width:" + Ui.w(width) + "px'>" + t + "</div></html>", Theme.mont(Theme.W.EXTRABOLD, 34f), c);
        l.setBorder(new EmptyBorder(6, 0, 18, 0));
        return l;
    }
    private static JLabel head(String t, Color c) {
        JLabel l = Ui.label(t, Theme.mont(Theme.W.BOLD, 18f), c);
        l.setBorder(new EmptyBorder(22, 0, 6, 0));
        return l;
    }
    private static JLabel para(String t, int width, Color c) {
        JLabel l = Ui.label("<html><div style='width:" + Ui.w(width) + "px'>" + t + "</div></html>", Theme.mont(Theme.W.REGULAR, 15.5f), c);
        l.setBorder(new EmptyBorder(0, 0, 10, 0));
        return l;
    }

    private JComponent centered(Section s, JComponent content) { s.add(content); return s; }

    private JComponent aboutSection() {
        Color t = new Color(0x2B2B2B);
        return centered(new Section(Color.WHITE), column(70,
                kicker("About the university", Theme.ORANGE),
                title("A university built around its students", 880, t),
                para("Kisii State University exists to turn curiosity into skill and skill into service. Our motto, <i>Fons Scientiae</i>, "
                        + "means the source of knowledge, and it describes how we teach: from first principles, in the lecture hall, "
                        + "the laboratory and the field.", 880, t),
                para("This website and the Results Portal behind it were built for the people who make the university run: students who "
                        + "want to see their results without queuing at a notice board, lecturers who want their students' marks in one "
                        + "reliable place, heads of department who need a clear view of their timetables and rooms, and the administrators "
                        + "who keep all of it accurate.", 880, t),
                para("Everything is kept in one central database, so a mark entered by a lecturer, a room booked by the examinations "
                        + "office and a complaint raised by a student are always the same record for everyone who is allowed to see it.", 880, t)));
    }

    private JComponent academicsSection() {
        Color w = Color.WHITE;
        Color soft = new Color(0xECECEC);
        return centered(new ImageSection("campus.png"), column(80,
                kicker("Academics", new Color(0xFFB27A)),
                title("Three departments, one academic record", 880, w),
                head("Computer Science", w),
                para("Programming I (CSC101), Database Systems (CSC102) and Computer Networks (CSC103) lay the foundation for software, "
                        + "data and network careers. Lecturers enter coursework and examination marks for these papers directly in the portal.", 880, soft),
                head("Business Studies", w),
                para("Principles of Management (BUS101) and Financial Accounting (BUS102) prepare students to manage organisations and "
                        + "read the numbers that drive them.", 880, soft),
                head("Electrical Engineering", w),
                para("Circuit Theory (EEE101) begins the engineering sequence with the analysis of electrical circuits, taught and "
                        + "examined with the same transparent process as every other paper.", 880, soft),
                para("Each course unit belongs to a home department, is taught by an assigned lecturer, and is marked out of 100: "
                        + "40 for coursework and 60 for the examination. Grades are A (70 and above), B (60 to 69), C (50 to 59), "
                        + "D (40 to 49) and E (below 40).", 880, soft)));
    }

    private JComponent portalSection() {
        Color t = new Color(0x2B2B2B);
        JPanel intro = column(0, kicker("The Results Portal", Theme.ORANGE), title("One system, four roles", 1000, t),
                para("Every person signs in with their own credentials and sees only what their role allows. The four portals share one "
                        + "database but never share responsibilities.", 900, t));
        JPanel cols = new JPanel(new GridLayout(1, 4, 34, 0));
        cols.setOpaque(false);
        cols.add(role("Students", "STUDENT", "View your published results, your test and examination timetable, and the room and seat "
                + "you have been given. Send a complaint about a result to the lecturer concerned and follow the reply."));
        cols.add(role("Lecturers & Staff", "STAFF", "See only the course units assigned to you and the students registered for them. "
                + "Enter and edit coursework and exam marks, publish results when they are complete, answer student complaints and view "
                + "the faculty timetable."));
        cols.add(role("Heads of Department", "HOD", "Oversee your own department: its course units and lecturers, the test and "
                + "examination timetable, the rooms in use, and the students seated in each room."));
        cols.add(role("Administrators", "ADMIN", "Create accounts and control access, enter student and staff records, set up "
                + "departments, course units, registrations and teaching assignments, book rooms, schedule papers and run automatic seating."));
        JPanel all = column(70, intro, cols);
        return centered(new Section(new Color(0xF6F3EF)), all);
    }

    private JComponent role(String name, String roleKey, String text) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JPanel rule = new JPanel();
        rule.setBackground(Theme.ORANGE);
        rule.setMaximumSize(new Dimension(Integer.MAX_VALUE, 3));
        rule.setPreferredSize(new Dimension(40, 3));
        JLabel h = Ui.label(name, Theme.mont(Theme.W.BOLD, 17f), new Color(0x2B2B2B));
        h.setBorder(new EmptyBorder(14, 0, 8, 0));
        JLabel body = Ui.label("<html><div style='width:" + Ui.w(205) + "px'>" + text + "</div></html>", Theme.mont(Theme.W.REGULAR, 14f), new Color(0x444444));
        body.setBorder(new EmptyBorder(0, 0, 14, 0));
        JButton go = new JButton("Sign in");
        go.setIcon(Icons.get("arrow-right", 15));
        go.setHorizontalTextPosition(SwingConstants.LEFT);
        go.setContentAreaFilled(false); go.setBorderPainted(false); go.setFocusPainted(false);
        go.setFont(Theme.mont(Theme.W.BOLD, 13f));
        go.setForeground(Theme.ORANGE);
        go.setBorder(null);
        go.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        go.addActionListener(e -> AppFrame.showLogin(roleKey));
        for (JComponent c : new JComponent[]{rule, h, body, go}) { c.setAlignmentX(LEFT_ALIGNMENT); p.add(c); }
        rule.setAlignmentX(LEFT_ALIGNMENT);
        return p;
    }

    private JComponent stepsSection() {
        Color t = new Color(0x2B2B2B);
        return centered(new Section(Color.WHITE), column(70,
                kicker("From marks to your screen", Theme.ORANGE),
                title("How results are published", 880, t),
                step("1", "The administrator registers students, creates course units and registers each student for the units they take.", t),
                step("2", "The administrator assigns a lecturer to every course unit.", t),
                step("3", "The lecturer signs in and sees only their own papers and the students registered for them.", t),
                step("4", "The lecturer enters coursework (out of 40) and examination (out of 60) marks, and may correct them at any time.", t),
                step("5", "When every registered student has marks, the lecturer publishes the results. Until then students see nothing, so incomplete marks are never shown.", t),
                step("6", "Students sign in and see their own published results. Nobody can view another student's marks, and students cannot change their own.", t)));
    }

    private JComponent step(String n, String text, Color c) {
        JPanel row = new JPanel(new BorderLayout(18, 0));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(0, 0, 10, 0));
        row.add(Ui.label(n, Theme.mont(Theme.W.EXTRABOLD, 26f), Theme.ORANGE), BorderLayout.WEST);
        row.add(Ui.label("<html><div style='width:" + Ui.w(800) + "px'>" + text + "</div></html>", Theme.mont(Theme.W.REGULAR, 15.5f), c), BorderLayout.CENTER);
        return row;
    }

    private JComponent examsSection() {
        Color w = Color.WHITE, soft = new Color(0xECECEC);
        return centered(new ImageSection("graduation.png"), column(80,
                kicker("Tests and examinations", new Color(0xFFB27A)),
                title("Fair seating, clear timetables, open complaints", 880, w),
                head("Timetables", w),
                para("Every test and examination is scheduled against a real room, date and time. Students see their own timetable, "
                        + "heads of department see their department's, and lecturers see the faculty timetable. The system refuses to "
                        + "book the same room twice at overlapping times.", 880, soft),
                head("Automatic seating", w),
                para("Students no longer choose where they sit. When a paper is ready, the examinations office runs automatic seating: "
                        + "every registered student is given a random seat, spread across the rooms booked for that paper, so friends "
                        + "cannot arrange to sit together. Each student sees their room and seat number in their timetable.", 880, soft),
                head("Complaints", w),
                para("If a published mark looks wrong, the student sends a complaint to the lecturer who teaches that paper, from "
                        + "inside the portal. The lecturer reads it, checks the records and replies, and the student can follow the status "
                        + "and read the response. No more searching through hard copy files.", 880, soft)));
    }

    private JComponent contactSection() {
        Color w = Color.WHITE;
        JPanel cols = new JPanel(new GridLayout(1, 3, 40, 0));
        cols.setOpaque(false);
        cols.add(contactCol("Visit", "Kisii State University<br>Kisii Town, Kisii County<br>Kenya"));
        cols.add(contactCol("Examinations office", "Results and timetable queries<br>results@ksu.example<br>+254 700 000 000"));
        JPanel soc = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        soc.setOpaque(false);
        String[][] nets = {{"facebook", "https://www.facebook.com"}, {"x", "https://x.com"}, {"instagram", "https://www.instagram.com"}, {"youtube", "https://www.youtube.com"}};
        for (String[] n : nets) {
            JLabel l = new JLabel(Icons.white("brand-" + n[0], 22));
            l.setToolTipText(n[0]);
            l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            l.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    try { Desktop.getDesktop().browse(new URI(n[1])); } catch (Exception ex) { Ui.info(LandingPanel.this, "Open " + n[1] + " in your browser."); }
                }
            });
            soc.add(l);
        }
        JPanel s = new JPanel();
        s.setOpaque(false);
        s.setLayout(new BoxLayout(s, BoxLayout.Y_AXIS));
        JLabel hh = Ui.label("Follow us", Theme.mont(Theme.W.BOLD, 16f), w);
        hh.setBorder(new EmptyBorder(0, 0, 10, 0));
        hh.setAlignmentX(LEFT_ALIGNMENT);
        soc.setAlignmentX(LEFT_ALIGNMENT);
        s.add(hh);
        s.add(soc);
        cols.add(s);
        JLabel copy = Ui.label("\u00A9 Kisii State University. Fons Scientiae.", Theme.mont(Theme.W.REGULAR, 12f), new Color(0xFFE2CC));
        copy.setBorder(new EmptyBorder(26, 0, 0, 0));
        JPanel col = column(50, cols, copy);
        col.setPreferredSize(new Dimension(1000, col.getPreferredSize().height));
        return centered(new Section(Theme.ORANGE), col);
    }

    private JComponent contactCol(String h, String text) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel a = Ui.label(h, Theme.mont(Theme.W.BOLD, 16f), Color.WHITE);
        a.setBorder(new EmptyBorder(0, 0, 10, 0));
        JLabel b = Ui.label("<html>" + text + "</html>", Theme.mont(Theme.W.REGULAR, 14f), Color.WHITE);
        a.setAlignmentX(LEFT_ALIGNMENT);
        b.setAlignmentX(LEFT_ALIGNMENT);
        p.add(a);
        p.add(b);
        return p;
    }
}
