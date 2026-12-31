package ksu.ui;

import ksu.db.Dao;
import ksu.model.Session;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.prefs.Preferences;

/** Split login screen (blue brand panel left, white form right) with four role paths. */
public class LoginPanel extends JPanel {
    private static final boolean SHOW_DEMO_HINT = true;   // set to false before real use
    private static final String[][] ROLES = {
            {"STUDENT", "Student", "Student number (e.g. ST001)", "ST001 / student123"},
            {"STAFF", "Staff", "Staff ID (e.g. STF001)", "STF001 / staff123"},
            {"HOD", "HoD", "Staff ID (e.g. STF003)", "STF003 / hod123"},
            {"ADMIN", "Admin", "Username (e.g. admin)", "admin / admin123"}};

    private final Preferences prefs = Preferences.userNodeForPackage(LoginPanel.class);
    private final JPanel content = new JPanel(new GridBagLayout());
    private final IconField user = new IconField("user", "", false);
    private final IconField pass = new IconField("lock", "Enter password", true);
    private final JLabel error = Ui.label(" ", Theme.lex(Theme.W.REGULAR, 12.5f), new Color(0xD93025));
    private final JLabel hint = Ui.note(" ");
    private final JCheckBox remember = new JCheckBox("Remember Me");
    private final Btn[] chips = new Btn[ROLES.length];
    private int roleIdx;
    private Rectangle card = new Rectangle();

    public LoginPanel(String role) {
        setLayout(null);
        for (int i = 0; i < ROLES.length; i++) if (ROLES[i][0].equals(role)) roleIdx = i;
        buildContent();
        add(content);
        selectRole(roleIdx);
        String saved = prefs.get("user", "");
        if (!saved.isEmpty() && prefs.get("role", "").equals(ROLES[roleIdx][0])) { user.setText(saved); remember.setSelected(true); }
    }

    private void buildContent() {
        content.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH; g.gridy = 0; g.weighty = 1;
        g.gridx = 0; g.weightx = 0.47; content.add(brandSide(), g);
        g.gridx = 1; g.weightx = 0.53; content.add(formSide(), g);
    }

    private JPanel brandSide() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(0, 60, 0, 40));
        JPanel logo = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        logo.setOpaque(false);
        JLabel badge = new JLabel(Theme.crest(54));
        badge.setOpaque(true);
        badge.setBackground(Color.WHITE);
        badge.setBorder(new EmptyBorder(8, 10, 8, 10));
        logo.add(badge);
        logo.add(Ui.label("KISII STATE", Theme.lex(Theme.W.SEMIBOLD, 26f), Color.WHITE));
        logo.setAlignmentX(LEFT_ALIGNMENT);
        JLabel head = Ui.label("<html><div style='width:" + Ui.w(360) + "px'>Your Results, Timetable and Seat in One Place</div></html>",
                Theme.lex(Theme.W.SEMIBOLD, 28f), Color.WHITE);
        JLabel body = Ui.label("<html><div style='width:" + Ui.w(380) + "px'>Sign in to view published results, test and examination timetables, "
                + "your allocated room and seat, and to follow up any complaint with your lecturer.</div></html>",
                Theme.lex(Theme.W.REGULAR, 15f), new Color(0xE3E8FA));
        head.setAlignmentX(LEFT_ALIGNMENT);
        body.setAlignmentX(LEFT_ALIGNMENT);
        p.add(Box.createVerticalGlue());
        p.add(logo);
        p.add(Box.createVerticalStrut(34));
        p.add(head);
        p.add(Box.createVerticalStrut(14));
        p.add(body);
        p.add(Box.createVerticalGlue());
        return p;
    }

    private JPanel formSide() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(0, 70, 0, 70));

        JPanel welcome = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        welcome.setOpaque(false);
        welcome.add(Ui.label("Welcome", Theme.lex(Theme.W.SEMIBOLD, 30f), Color.BLACK));
        welcome.add(new JLabel(Icons.get("hand", 28)));

        JPanel chipRow = new JPanel(new GridLayout(1, ROLES.length, 8, 0));
        chipRow.setOpaque(false);
        for (int i = 0; i < ROLES.length; i++) {
            final int idx = i;
            chips[i] = new Btn(ROLES[i][1], Btn.Kind.OUTLINE).small();
            chips[i].addActionListener(e -> selectRole(idx));
            chipRow.add(chips[i]);
        }

        remember.setOpaque(false);
        remember.setFont(Theme.lex(Theme.W.REGULAR, 13.5f));
        remember.setFocusPainted(false);
        remember.setIcon(new CheckIcon(false));
        remember.setSelectedIcon(new CheckIcon(true));
        JLabel forgot = Ui.label("Forgot Password?", Theme.lex(Theme.W.REGULAR, 13.5f), Theme.TEXT);
        forgot.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        forgot.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                Ui.info(LoginPanel.this, "Passwords are reset by the System Administrator. Please contact the examinations office.");
            }
        });
        JPanel rememberRow = new JPanel(new BorderLayout());
        rememberRow.setOpaque(false);
        rememberRow.add(remember, BorderLayout.WEST);
        rememberRow.add(forgot, BorderLayout.EAST);
        rememberRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));

        Btn login = new Btn("Login", Btn.Kind.PRIMARY);
        Btn back = new Btn("Back to Website", Btn.Kind.OUTLINE);
        login.addActionListener(e -> doLogin());
        back.addActionListener(e -> AppFrame.showLanding());
        user.addAction(e -> pass.focusInput());
        pass.addAction(e -> doLogin());

        welcome.setAlignmentX(LEFT_ALIGNMENT);
        JLabel sub = Ui.label("Let's Login To Your Account", Theme.lex(Theme.W.REGULAR, 13f), Theme.MUTED);
        p.add(Box.createVerticalGlue());
        p.add(wrap(welcome));
        p.add(wrap(sub));
        p.add(Box.createVerticalStrut(18));
        p.add(wrap(chipRow));
        p.add(Box.createVerticalStrut(18));
        p.add(wrap(Ui.label("Username", Theme.lex(Theme.W.REGULAR, 14f), Theme.TEXT)));
        p.add(Box.createVerticalStrut(6));
        p.add(wrap(user));
        p.add(Box.createVerticalStrut(14));
        p.add(wrap(Ui.label("Password", Theme.lex(Theme.W.REGULAR, 14f), Theme.TEXT)));
        p.add(Box.createVerticalStrut(6));
        p.add(wrap(pass));
        p.add(Box.createVerticalStrut(10));
        p.add(wrap(rememberRow));
        p.add(Box.createVerticalStrut(8));
        p.add(wrap(error));
        p.add(Box.createVerticalStrut(6));
        p.add(wrap(login));
        p.add(Box.createVerticalStrut(12));
        p.add(wrap(back));
        if (SHOW_DEMO_HINT) { p.add(Box.createVerticalStrut(14)); p.add(wrap(hint)); }
        p.add(Box.createVerticalGlue());
        return p;
    }

    private static JComponent wrap(JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        if (c instanceof Btn || c instanceof IconField) c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c instanceof Btn ? 50 : 48));
        return c;
    }

    private void selectRole(int i) {
        roleIdx = i;
        for (int k = 0; k < chips.length; k++) chips[k].setActive(k == i);
        user.setHint(ROLES[i][2]);
        hint.setText("Demo account: " + ROLES[i][3]);
        error.setText(" ");
        repaint();
    }

    private void doLogin() {
        String u = user.getText().trim(), pw = pass.getText();
        if (u.isEmpty() || pw.isEmpty()) { error.setText("Enter your username and password."); return; }
        try {
            setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
            Session.User found = Dao.login(u, pw, ROLES[roleIdx][0]);
            if (found == null) { error.setText("Incorrect credentials for the " + ROLES[roleIdx][1] + " login."); return; }
            if (remember.isSelected()) { prefs.put("user", u); prefs.put("role", ROLES[roleIdx][0]); }
            else { prefs.remove("user"); prefs.remove("role"); }
            AppFrame.showDashboard(found);
        } catch (RuntimeException e) {
            error.setText("<html>" + e.getMessage() + "</html>");
        } finally {
            setCursor(Cursor.getDefaultCursor());
        }
    }

    @Override public void doLayout() {
        int w = getWidth(), h = getHeight();
        int cw = Math.min(1200, w - 80), ch = Math.min(680, h - 80);
        card = new Rectangle((w - cw) / 2, (h - ch) / 2, cw, ch);
        content.setBounds(card);
        content.doLayout();
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.aa(g2);
        g2.setPaint(new GradientPaint(0, 0, new Color(0xD9DFF5), getWidth(), getHeight(), new Color(0xF4F6FC)));
        g2.fillRect(0, 0, getWidth(), getHeight());
        for (int i = 1; i <= 10; i++) {
            g2.setColor(new Color(40, 50, 120, 8));
            g2.fill(new RoundRectangle2D.Float(card.x - i + 6, card.y - i + 16, card.width + 2 * i - 12, card.height + 2 * i - 4, 44, 44));
        }
        Shape clip = new RoundRectangle2D.Float(card.x, card.y, card.width, card.height, 40, 40);
        g2.setClip(clip);
        g2.setColor(Color.WHITE);
        g2.fill(clip.getBounds());
        int leftW = Math.round(card.width * 0.47f);
        g2.setColor(new Color(0x2A3B8F));
        g2.fillRect(card.x, card.y, leftW, card.height);
        // wavy line pattern
        g2.setClip(new java.awt.geom.Area(clip) {{ intersect(new java.awt.geom.Area(new Rectangle(card.x, card.y, leftW, card.height))); }});
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(new Color(255, 255, 255, 26));
        for (int i = -4; i < 22; i++) {
            Path2D.Float path = new Path2D.Float();
            float x0 = card.x + i * 40f;
            path.moveTo(x0, card.y);
            for (int y = 0; y <= card.height; y += 6) {
                path.lineTo(x0 + Math.sin(y / 38.0 + i * 0.4) * 34 + y * 0.18, card.y + y);
            }
            g2.draw(path);
        }
        g2.dispose();
    }

    @Override protected void paintChildren(Graphics g) {
        super.paintChildren(g);
    }

    /** Draws Remember-Me box: white with blue outline, solid blue with white tick when checked. */
    private static class CheckIcon implements Icon {
        private final boolean on;
        CheckIcon(boolean on) { this.on = on; }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.aa(g2);
            g2.setColor(on ? Theme.BLUE : Color.WHITE);
            g2.fillRoundRect(x, y, 17, 17, 5, 5);
            g2.setColor(Theme.BLUE);
            g2.setStroke(new BasicStroke(1.4f));
            g2.drawRoundRect(x, y, 17, 17, 5, 5);
            if (on) {
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawPolyline(new int[]{x + 4, x + 7, x + 13}, new int[]{y + 9, y + 12, y + 5}, 3);
            }
            g2.dispose();
        }
        @Override public int getIconWidth() { return 20; }
        @Override public int getIconHeight() { return 18; }
    }
}
