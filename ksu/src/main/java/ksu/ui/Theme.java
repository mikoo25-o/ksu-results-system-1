package ksu.ui;

import javax.swing.ImageIcon;
import java.awt.*;
import java.io.InputStream;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

/** Colours, bundled fonts (Montserrat for the website, Lexend for login and portals) and shared images. */
public final class Theme {
    public static final Color ORANGE = new Color(0xBF5700);
    public static final Color ORANGE_DARK = new Color(0x9E4700);
    public static final Color NAVY = new Color(0x2A3B8F);
    public static final Color BLUE = new Color(0x2E44B8);
    public static final Color BLUE_HOVER = new Color(0x2536A0);
    public static final Color NAV = new Color(0x1B5AAE);
    public static final Color NAV_DARK = new Color(0x164A8F);
    public static final Color NAV_ACTIVE = new Color(0x3B82D1);
    public static final Color BG_TOP = new Color(0xEEF6FE);
    public static final Color BG_BOTTOM = new Color(0xD3E5FA);
    public static final Color TEXT = new Color(0x16233B);
    public static final Color MUTED = new Color(0x66758C);
    public static final Color STRIPE = new Color(0xE8F2FC);
    public static final Color HEADER_ROW = new Color(0xE3ECF8);
    public static final Color LINE = new Color(0xCCD8EA);
    public static final Color WHITE = Color.WHITE;

    public enum W { REGULAR, MEDIUM, SEMIBOLD, BOLD, EXTRABOLD }

    private static final Map<String, Font> CACHE = new HashMap<>();
    private Theme() {}

    public static Font mont(W w, float size) {
        String n = switch (w) {
            case REGULAR, MEDIUM -> "Montserrat-Regular";
            case SEMIBOLD -> "Montserrat-SemiBold";
            case BOLD -> "Montserrat-Bold";
            case EXTRABOLD -> "Montserrat-ExtraBold";
        };
        return load(n, w == W.REGULAR || w == W.MEDIUM ? Font.PLAIN : Font.BOLD).deriveFont(size);
    }

    public static Font lex(W w, float size) {
        String n = switch (w) {
            case REGULAR -> "Lexend-Regular";
            case MEDIUM -> "Lexend-Medium";
            case SEMIBOLD, BOLD, EXTRABOLD -> "Lexend-SemiBold";
        };
        return load(n, w == W.REGULAR || w == W.MEDIUM ? Font.PLAIN : Font.BOLD).deriveFont(size);
    }

    private static Font load(String file, int fallbackStyle) {
        return CACHE.computeIfAbsent(file, f -> {
            try (InputStream in = Theme.class.getResourceAsStream("/fonts/" + f + ".ttf")) {
                if (in != null) {
                    Font font = Font.createFont(Font.TRUETYPE_FONT, in);
                    GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);   // lets HTML labels find it
                    return font;
                }
            } catch (Exception ignored) { }
            return new Font("SansSerif", fallbackStyle, 12);
        });
    }

    public static ImageIcon image(String name) {
        URL u = Theme.class.getResource("/images/" + name);
        if (u == null) throw new IllegalArgumentException("Missing image " + name);
        return new ImageIcon(u);
    }

    /** The crest scaled to a given height, keeping its proportions. */
    public static ImageIcon crest(int height) {
        ImageIcon src = image("crest.png");
        int w = Math.round(src.getIconWidth() * (height / (float) src.getIconHeight()));
        return new ImageIcon(src.getImage().getScaledInstance(w, height, Image.SCALE_SMOOTH));
    }

    public static void aa(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }
}
