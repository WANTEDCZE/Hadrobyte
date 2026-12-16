package cz.belohoubek.hadrobyte;

import java.util.HashSet;
import java.util.Set;

/** Android-independent checks for stable theme preferences and text contrast. */
public final class PaletteTests {
    private static int assertions;
    private static void check(boolean value, String message) {
        assertions++;
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        check(GameTheme.values().length == 4, "Four palettes must be available");
        check(GameTheme.fromId("classic") == GameTheme.CLASSIC, "Original classic preference");
        check(GameTheme.fromId("amber") == GameTheme.AMBER, "Original amber preference");
        check(GameTheme.fromId("dark") == GameTheme.DARK, "Original dark preference");
        check(GameTheme.fromId("ice") == GameTheme.ICE, "Ice preference");
        check(GameTheme.fromId(null) == GameTheme.CLASSIC, "Missing preference fallback");
        check(GameTheme.fromId("unknown") == GameTheme.CLASSIC, "Unknown preference fallback");
        Set<String> ids = new HashSet<String>();
        for (GameTheme t : GameTheme.values()) {
            check(ids.add(t.id), "Duplicate theme ID");
            check(GameTheme.fromId(t.id) == t, "Theme ID round trip");
            text(t, t.paper, t.background); text(t, t.muted, t.background);
            text(t, t.paper, t.buttonTop); text(t, t.paper, t.buttonBottom);
            text(t, t.accent, t.buttonTop); text(t, t.accent, t.background);
            text(t, t.primaryText, t.primaryTop); text(t, t.primaryText, t.primaryBottom);
            text(t, t.lcdInk, t.lcdTop); text(t, t.lcdInk, t.lcdBottom);
            text(t, t.lcdMuted, t.lcdTop); text(t, t.lcdMuted, t.lcdBottom);
            System.out.println("  PASS " + t.id + " theme ID and text contrast");
        }
        System.out.println("PASS palettes: 4 themes; " + assertions + " assertions.");
    }
    private static void text(GameTheme t, int fg, int bg) {
        double a = luminance(fg), b = luminance(bg);
        double ratio = (Math.max(a,b) + .05) / (Math.min(a,b) + .05);
        check(ratio >= 4.5, t.id + " text contrast " + ratio);
    }
    private static double luminance(int color) {
        return .2126 * linear((color >>> 16) & 255) + .7152 * linear((color >>> 8) & 255) + .0722 * linear(color & 255);
    }
    private static double linear(int channel) {
        double v = channel / 255.0;
        return v <= .04045 ? v / 12.92 : Math.pow((v + .055) / 1.055, 2.4);
    }
}
