package ksu.ui;

import javax.swing.ImageIcon;
import java.awt.Image;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

/** Loads the bundled Lucide / Simple Icons PNGs from /icons. Usage: Icons.get("search", 20) or Icons.white("bell", 20). */
public final class Icons {
    private static final Map<String, ImageIcon> CACHE = new HashMap<>();
    private Icons() {}

    public static ImageIcon get(String name, int size)   { return load(name, size); }
    public static ImageIcon white(String name, int size) { return load(name + "-white", size); }

    private static ImageIcon load(String file, int size) {
        String key = file + "@" + size;
        return CACHE.computeIfAbsent(key, k -> {
            URL url = Icons.class.getResource("/icons/" + file + ".png");
            if (url == null) throw new IllegalArgumentException("Missing icon: " + file);
            Image img = new ImageIcon(url).getImage().getScaledInstance(size, size, Image.SCALE_SMOOTH);
            return new ImageIcon(img);
        });
    }
}
