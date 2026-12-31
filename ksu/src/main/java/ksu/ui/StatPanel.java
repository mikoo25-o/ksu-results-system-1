package ksu.ui;

import javax.swing.*;
import java.awt.*;

/** Light-blue stat panel: big label and value on the left, gauge on the right. */
public class StatPanel extends RoundPanel {
    public StatPanel(String label, String value, String sub, JComponent gauge) {
        super(new BorderLayout(12, 0));
        fill(new Color(0xDDEBFB));
        pad(18, 22, 18, 22);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel a = Ui.label(label + ": " + value, Theme.lex(Theme.W.SEMIBOLD, 22f), Theme.TEXT);
        JLabel b = Ui.label("\u2022  " + sub, Theme.lex(Theme.W.REGULAR, 12.5f), Theme.MUTED);
        text.add(Box.createVerticalGlue());
        text.add(a);
        text.add(Box.createVerticalStrut(6));
        text.add(b);
        text.add(Box.createVerticalGlue());
        add(text, BorderLayout.CENTER);
        add(gauge, BorderLayout.EAST);
    }
}
