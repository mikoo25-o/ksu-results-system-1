package ksu.ui;

import ksu.model.Session;

import javax.swing.*;
import java.awt.*;

/** The single application window; screens are swapped in and out. */
public final class AppFrame {
    private static JFrame frame;
    private AppFrame() {}

    public static void open() {
        frame = new JFrame("Kisii State University - Results Portal");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setIconImage(Theme.crest(64).getImage());
        frame.setMinimumSize(new Dimension(1100, 700));
        frame.setSize(1280, 820);
        frame.setLocationRelativeTo(null);
        showLanding();
        frame.setVisible(true);
    }

    public static JFrame frame() { return frame; }

    private static void show(JComponent c) {
        frame.setContentPane(c);
        frame.revalidate();
        frame.repaint();
    }

    public static void showLanding() { Session.clear(); show(new LandingPanel()); }
    public static void showLogin(String role) { Session.clear(); show(new LoginPanel(role)); }

    public static void showDashboard(Session.User u) {
        Session.set(u);
        JComponent d = switch (u.role()) {
            case "STUDENT" -> new StudentDashboard();
            case "STAFF" -> new StaffDashboard();
            case "HOD" -> new HodDashboard();
            default -> new AdminDashboard();
        };
        show(d);
    }
}
