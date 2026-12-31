package ksu.ui;

import ksu.db.Dao;
import ksu.model.Item;
import ksu.model.SeatInfo;
import ksu.model.Session;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.Date;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import java.util.function.IntFunction;

/**
 * Shared portal shell that mirrors the reference: header with crest, blue tab bar, light-blue gradient body,
 * white rounded panels, and a right sidebar (announcements, important dates, calendar).
 */
public abstract class DashBase extends JPanel {
    protected final Session.User user = Session.user();
    private final String portal;
    private final String[] tabs;
    private final NavTab[] navButtons;
    private final JPanel contentHolder = new JPanel(new BorderLayout());
    private final JPanel sidebar = new JPanel();
    private int active = 0;

    protected DashBase(String portal, String... tabs) {
        super(new BorderLayout());
        this.portal = portal;
        this.tabs = tabs;
        this.navButtons = new NavTab[tabs.length];
    }

    protected abstract JComponent buildTab(int index);
    protected abstract List<String> announcements();
    protected List<String> notifications() { return List.of(); }
    protected void quickActions(JPopupMenu menu) { }

    /** Call at the end of the subclass constructor. */
    protected final void start() {
        add(header(), BorderLayout.NORTH);
        GradientPanel body = new GradientPanel(new BorderLayout(20, 0), Theme.BG_TOP, Theme.BG_BOTTOM);
        body.setBorder(new EmptyBorder(22, 26, 14, 26));
        contentHolder.setOpaque(false);
        body.add(contentHolder, BorderLayout.CENTER);
        sidebar.setOpaque(false);
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setPreferredSize(new Dimension(272, 100));
        JScrollPane sideScroll = new JScrollPane(sidebar, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sideScroll.setBorder(null);
        sideScroll.setOpaque(false);
        sideScroll.getViewport().setOpaque(false);
        sideScroll.setPreferredSize(new Dimension(280, 100));
        body.add(sideScroll, BorderLayout.EAST);
        add(body, BorderLayout.CENTER);
        add(footer(), BorderLayout.SOUTH);
        select(0);
    }

    protected final void select(int i) {
        active = i;
        for (int k = 0; k < navButtons.length; k++) { navButtons[k].setActiveTab(k == i); }
        JComponent c;
        try {
            c = buildTab(i);
        } catch (RuntimeException e) {
            Page p = new Page();
            p.add(Ui.titleBar(tabs[i], null));
            p.gap(14);
            p.add(card("Something went wrong", Ui.label("<html><div style='width:" + Ui.w(520) + "px'>" + e.getMessage() + "</div></html>",
                    Theme.lex(Theme.W.REGULAR, 13.5f), new Color(0xB3261E))));
            c = p;
        }
        JScrollPane sp = new JScrollPane(c, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(18);
        contentHolder.removeAll();
        contentHolder.add(sp, BorderLayout.CENTER);
        rebuildSidebar();
        revalidate();
        repaint();
    }

    protected final void refresh() { select(active); }
    protected final void goTo(int i) { select(i); }

    // ------------------------------------------------------------------ pieces
    private JComponent header() {
        JPanel wrap = new JPanel(new BorderLayout());
        JPanel head = new JPanel(new BorderLayout());
        head.setBackground(new Color(0xF7FAFF));
        head.setBorder(new EmptyBorder(10, 26, 10, 26));
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        left.setOpaque(false);
        left.add(new JLabel(Theme.crest(50)));
        JPanel names = new JPanel();
        names.setOpaque(false);
        names.setLayout(new BoxLayout(names, BoxLayout.Y_AXIS));
        names.add(Ui.label("KISII STATE UNIVERSITY", Theme.lex(Theme.W.SEMIBOLD, 19f), new Color(0x1B2E78)));
        names.add(Ui.label(portal, Theme.lex(Theme.W.REGULAR, 12.5f), Theme.TEXT));
        left.add(names);
        head.add(left, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 6));
        right.setOpaque(false);
        CircleBtn plus = new CircleBtn("plus", "Quick actions");
        CircleBtn bell = new CircleBtn("bell", "Notifications");
        plus.addActionListener(e -> {
            JPopupMenu m = new JPopupMenu();
            quickActions(m);
            if (m.getComponentCount() == 0) m.add(menuItem("Go to " + tabs[0], () -> goTo(0)));
            m.show(plus, 0, plus.getHeight());
        });
        bell.addActionListener(e -> {
            JPopupMenu m = new JPopupMenu();
            List<String> n = new ArrayList<>(notifications());
            if (n.isEmpty()) n.add("No new notifications");
            for (String s : n) { JMenuItem it = new JMenuItem(s); it.setFont(Theme.lex(Theme.W.REGULAR, 13f)); m.add(it); }
            m.show(bell, -180, bell.getHeight());
        });
        Avatar avatar = new Avatar(user.fullName());
        avatar.addActionListener(e -> {
            JPopupMenu m = new JPopupMenu();
            JMenuItem who = new JMenuItem(user.fullName() + "  (" + user.role() + ")");
            who.setEnabled(false);
            m.add(who);
            m.addSeparator();
            m.add(menuItem("Change password", this::changePasswordDialog));
            m.add(menuItem("Sign out", AppFrame::showLanding));
            m.show(avatar, -120, avatar.getHeight());
        });
        right.add(plus);
        right.add(bell);
        right.add(avatar);
        right.add(Ui.label(firstName(user.fullName()), Theme.lex(Theme.W.MEDIUM, 13f), Theme.TEXT));
        Btn out = new Btn("Sign out", Btn.Kind.OUTLINE).small();
        out.setIcon(Icons.get("log-out", 15));
        out.addActionListener(e -> AppFrame.showLanding());
        right.add(out);
        head.add(right, BorderLayout.EAST);

        JPanel nav = new GradientPanel(new FlowLayout(FlowLayout.LEFT, 0, 0), Theme.NAV, Theme.NAV_DARK);
        nav.setBorder(new EmptyBorder(0, 14, 0, 14));
        for (int i = 0; i < tabs.length; i++) {
            final int idx = i;
            navButtons[i] = new NavTab(tabs[i]);
            navButtons[i].addActionListener(e -> select(idx));
            nav.add(navButtons[i]);
        }
        wrap.add(head, BorderLayout.NORTH);
        wrap.add(nav, BorderLayout.SOUTH);
        return wrap;
    }

    private static String firstName(String full) { return full.contains(" ") ? full.substring(0, full.indexOf(' ')) : full; }

    private JMenuItem menuItem(String text, Runnable r) {
        JMenuItem it = new JMenuItem(text);
        it.setFont(Theme.lex(Theme.W.REGULAR, 13f));
        it.addActionListener(e -> r.run());
        return it;
    }

    private void changePasswordDialog() {
        JPasswordField oldPw = Forms.pass(), n1 = Forms.pass(), n2 = Forms.pass();
        Forms.Grid g = new Forms.Grid(1);
        g.add("Current password", oldPw).add("New password (min 6 characters)", n1).add("Repeat new password", n2);
        g.setPreferredSize(new Dimension(340, g.getPreferredSize().height));
        if (JOptionPane.showConfirmDialog(this, g, "Change password", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        Ui.run(this, () -> {
            if (!new String(n1.getPassword()).equals(new String(n2.getPassword()))) throw new IllegalArgumentException("The new passwords do not match.");
            Dao.changePassword(new String(oldPw.getPassword()), new String(n1.getPassword()));
            Ui.info(this, "Password changed.");
        });
    }

    private JComponent footer() {
        JPanel f = new JPanel(new BorderLayout());
        f.setBackground(new Color(0xC6DBF3));
        f.setBorder(new EmptyBorder(9, 26, 9, 26));
        f.add(Ui.label("\u00A9 Copyright - Kisii States University", Theme.lex(Theme.W.REGULAR, 12f), Theme.TEXT), BorderLayout.WEST);
        f.add(Ui.label("Kisii State University  |  Results Portal", Theme.lex(Theme.W.REGULAR, 12f), Theme.TEXT), BorderLayout.EAST);
        return f;
    }

    private void rebuildSidebar() {
        sidebar.removeAll();
        List<Object[]> sessions = new ArrayList<>();
        try { sessions = Dao.upcoming(); } catch (RuntimeException ignored) { }

        JPanel notes = new JPanel();
        notes.setOpaque(false);
        notes.setLayout(new BoxLayout(notes, BoxLayout.Y_AXIS));
        for (String a : announcements()) {
            JLabel l = Ui.label("<html><div style='width:" + Ui.w(210) + "px'>" + a + "</div></html>", Theme.lex(Theme.W.REGULAR, 12.5f), Theme.TEXT);
            l.setBorder(new EmptyBorder(0, 0, 8, 0));
            notes.add(l);
        }
        sidebar.add(card("Announcements", notes));
        sidebar.add(Box.createVerticalStrut(16));

        JPanel dates = new JPanel();
        dates.setOpaque(false);
        dates.setLayout(new BoxLayout(dates, BoxLayout.Y_AXIS));
        LocalDate today = LocalDate.now();
        int shown = 0;
        Set<LocalDate> marked = new HashSet<>();
        for (Object[] r : sessions) {
            LocalDate d = ((Date) r[0]).toLocalDate();
            marked.add(d);
            if (!d.isBefore(today) && shown < 4) {
                JLabel l = Ui.label(String.format("%02d %s   %s", d.getDayOfMonth(), d.getMonth().getDisplayName(java.time.format.TextStyle.SHORT, Locale.ENGLISH), r[1]),
                        Theme.lex(Theme.W.REGULAR, 12.5f), Theme.TEXT);
                l.setIcon(Icons.get("calendar", 15));
                l.setIconTextGap(8);
                l.setBorder(new EmptyBorder(0, 0, 8, 0));
                dates.add(l);
                shown++;
            }
        }
        if (shown == 0) dates.add(Ui.note("No upcoming tests or exams"));
        sidebar.add(card("Important Dates", dates));
        sidebar.add(Box.createVerticalStrut(16));
        sidebar.add(card("Academic Calendar", new MiniCalendar(marked)));
    }

    // ------------------------------------------------------------------ shared builders for subclasses
    /** Seating-arrangement page used by every role that may see a whole room: room map plus the seat list. */
    protected final JComponent seatingTab(String title, List<Item> sessions, int[] sel,
                                          IntFunction<SeatInfo> mapFn, IntFunction<List<Object[]>> rowsFn, String emptyMessage) {
        Page p = new Page();
        if (sessions.isEmpty()) {
            p.add(Ui.titleBar(title, null));
            p.gap(16);
            p.add(card("No sessions", Ui.note(emptyMessage)));
            return p;
        }
        if (sel[0] >= sessions.size()) sel[0] = 0;
        JComboBox<Item> box = Forms.combo(sessions);
        box.setPreferredSize(new Dimension(420, 38));
        box.setSelectedIndex(sel[0]);
        box.addActionListener(e -> { sel[0] = box.getSelectedIndex(); refresh(); });
        p.add(Ui.titleBar(title, Ui.flow(8, Ui.note("Session and room"), box)));
        p.gap(16);
        int allocId = sessions.get(sel[0]).intId();
        SeatInfo info = mapFn.apply(allocId);
        List<Object[]> seats = rowsFn.apply(allocId);
        JPanel center = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        center.setOpaque(false);
        center.add(new SeatMap(info));
        p.add(card("Room map: hover a seat to see the student (" + seats.size() + " of " + info.capacity() + " seats used)", center));
        p.gap(18);
        p.add(card(sessions.get(sel[0]).label(), seats.isEmpty()
                ? Ui.note("No seats have been allocated in this room yet. Seats are allocated automatically once students are registered for the paper.")
                : Tables.view(new String[]{"Seat", "Student No", "Registration No", "Name"}, seats, 14)));
        return p;
    }


    protected static RoundPanel card(String title, JComponent body) {
        RoundPanel p = new RoundPanel(new BorderLayout(0, 12));
        p.add(Ui.panelTitle(title), BorderLayout.NORTH);
        p.add(body, BorderLayout.CENTER);
        return p;
    }

    protected static JComponent infoGrid(String[][] pairs) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.anchor = GridBagConstraints.WEST;
        g.insets = new Insets(5, 0, 5, 30);
        for (int i = 0; i < pairs.length; i++) {
            g.gridy = i;
            g.gridx = 0; g.weightx = 0;
            p.add(Ui.label(pairs[i][0], Theme.lex(Theme.W.MEDIUM, 13f), Theme.MUTED), g);
            g.gridx = 1; g.weightx = 1;
            p.add(Ui.label(pairs[i][1], Theme.lex(Theme.W.REGULAR, 14f), Theme.TEXT), g);
        }
        return p;
    }

    protected static JPanel leftAligned(JComponent c) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        p.setOpaque(false);
        p.add(c);
        return p;
    }

    // ------------------------------------------------------------------ widgets
    private static class NavTab extends JButton {
        private boolean on, hover;
        NavTab(String text) {
            super(text);
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false); setOpaque(false);
            setFont(Theme.lex(Theme.W.MEDIUM, 14.5f));
            setForeground(Color.WHITE);
            setBorder(new EmptyBorder(14, 26, 14, 26));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }
        void setActiveTab(boolean a) { on = a; repaint(); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            if (on) { g2.setColor(Theme.NAV_ACTIVE); g2.fillRect(0, 0, getWidth(), getHeight()); g2.setColor(Color.WHITE); g2.fillRect(0, getHeight() - 3, getWidth(), 3); }
            else if (hover) { g2.setColor(new Color(255, 255, 255, 30)); g2.fillRect(0, 0, getWidth(), getHeight()); }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class CircleBtn extends JButton {
        CircleBtn(String icon, String tip) {
            setIcon(Icons.white(icon, 18));
            setToolTipText(tip);
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false); setOpaque(false);
            setPreferredSize(new Dimension(38, 38));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.aa(g2);
            g2.setColor(new Color(0x39424F));
            g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class Avatar extends JButton {
        private final String initials;
        Avatar(String name) {
            String[] parts = name.trim().split("\\s+");
            initials = ("" + parts[0].charAt(0) + (parts.length > 1 ? parts[parts.length - 1].charAt(0) : "")).toUpperCase();
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false); setOpaque(false);
            setPreferredSize(new Dimension(40, 40));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Account");
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.aa(g2);
            g2.setPaint(new GradientPaint(0, 0, new Color(0x6FA8E8), getWidth(), getHeight(), Theme.NAVY));
            g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
            g2.setColor(Color.WHITE);
            g2.setFont(Theme.lex(Theme.W.SEMIBOLD, 13f));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(initials, (getWidth() - fm.stringWidth(initials)) / 2, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }
}
