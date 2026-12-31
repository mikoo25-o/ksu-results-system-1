package ksu.ui;

import javax.swing.*;
import java.awt.*;

/** Vertical stack that follows the width of the scroll viewport. */
public class Page extends JPanel implements Scrollable {
    public Page() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setOpaque(false);
    }

    @Override public Component add(Component c) {
        if (c instanceof JComponent jc) jc.setAlignmentX(LEFT_ALIGNMENT);
        return super.add(c);
    }

    public Page gap(int h) { add(Box.createVerticalStrut(h)); return this; }

    @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 24; }
    @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 120; }
    @Override public boolean getScrollableTracksViewportWidth() { return true; }
    @Override public boolean getScrollableTracksViewportHeight() { return false; }
}
