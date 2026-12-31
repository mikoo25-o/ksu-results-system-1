package ksu.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;

/** Rounded blue-outlined input with a leading icon and grey placeholder, like the reference login. */
public class IconField extends JPanel {
    private final JTextComponent input;
    private boolean focused;

    public IconField(String icon, String hint, boolean password) {
        setLayout(new BorderLayout(10, 0));
        setOpaque(false);
        setBorder(new EmptyBorder(0, 14, 0, 14));
        setPreferredSize(new Dimension(300, 48));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        add(new JLabel(Icons.get(icon, 18)), BorderLayout.WEST);
        input = password ? new HintPassword(hint) : new HintText(hint);
        input.setOpaque(false);
        input.setBorder(null);
        input.setFont(Theme.lex(Theme.W.REGULAR, 14f));
        input.setForeground(Theme.TEXT);
        input.setCaretColor(Theme.BLUE);
        add(input, BorderLayout.CENTER);
        input.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { focused = true; repaint(); }
            @Override public void focusLost(FocusEvent e) { focused = false; repaint(); }
        });
        if (password) {
            JPasswordField pf = (JPasswordField) input;
            JLabel eye = new JLabel(Icons.get("eye", 18));
            eye.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            eye.setToolTipText("Show or hide password");
            eye.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    boolean hidden = pf.getEchoChar() != 0;
                    pf.setEchoChar(hidden ? (char) 0 : '\u2022');
                    eye.setIcon(Icons.get(hidden ? "eye-off" : "eye", 18));
                }
            });
            add(eye, BorderLayout.EAST);
        }
    }

    public String getText() {
        return input instanceof JPasswordField pf ? new String(pf.getPassword()) : input.getText();
    }
    public void setText(String s) { input.setText(s); }
    public void addAction(ActionListener l) {
        if (input instanceof JTextField tf) tf.addActionListener(l);
    }
    public void focusInput() { input.requestFocusInWindow(); }
    public void setHint(String h) {
        if (input instanceof HintText t) t.hint = h;
        if (input instanceof HintPassword p) p.hint = h;
        repaint();
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.aa(g2);
        RoundRectangle2D.Float r = new RoundRectangle2D.Float(1, 1, getWidth() - 2, getHeight() - 2, 10, 10);
        g2.setColor(Color.WHITE);
        g2.fill(r);
        g2.setColor(focused ? Theme.BLUE : new Color(0x7F8FD6));
        g2.setStroke(new BasicStroke(focused ? 2f : 1.2f));
        g2.draw(r);
        g2.dispose();
    }

    private static void paintHint(Graphics g, JTextComponent c, String hint, boolean empty) {
        if (!empty) return;
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.aa(g2);
        g2.setColor(new Color(0xA3ABBA));
        g2.setFont(c.getFont());
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(hint, c.getInsets().left, (c.getHeight() + fm.getAscent() - fm.getDescent()) / 2);
        g2.dispose();
    }

    private static class HintText extends JTextField {
        String hint;
        HintText(String h) { hint = h; }
        @Override protected void paintComponent(Graphics g) { super.paintComponent(g); paintHint(g, this, hint, getText().isEmpty()); }
    }

    private static class HintPassword extends JPasswordField {
        String hint;
        HintPassword(String h) { hint = h; setEchoChar('\u2022'); }
        @Override protected void paintComponent(Graphics g) { super.paintComponent(g); paintHint(g, this, hint, getPassword().length == 0); }
    }
}
