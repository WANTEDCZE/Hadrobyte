package cz.belohoubek.hadrobyte;

/** Complete palettes shared by the game, settings and isolated control preview. */
public enum GameTheme {
    CLASSIC("classic",
            0xffedf5e6, 0xffa6bba0, 0xffb9dc95, 0xff121c17,
            0xff2b4032, 0xff203027, 0xff4a6550,
            0xffcbe7aa, 0xff9ac776, 0xff172d19,
            0xffa8c486, 0xff263d26, 0x1b263d26,
            0xffb5cc90, 0xff96b876, 0xff293c24, 0xff09120c, 0xefb0c88a),
    AMBER("amber",
            0xfffff2d8, 0xffc1aa8c, 0xfff0bc65, 0xff211a14,
            0xff493b2d, 0xff30261e, 0xff6d553c,
            0xffffd18a, 0xffd99b46, 0xff39250f,
            0xffdeb16c, 0xff4c2b0d, 0x1a4c2b0d,
            0xffedc786, 0xffcca05e, 0xff4b2d0f, 0xff100c08, 0xefe7ba77),
    DARK("dark",
            0xffe8fff3, 0xff9cbcae, 0xff71e9ae, 0xff070e0d,
            0xff1d3029, 0xff10231d, 0xff385a49,
            0xffa8f4ce, 0xff61dca0, 0xff0b2820,
            0xff080e0c, 0xffaef8cb, 0x286be6a2,
            0xff10201a, 0xff070f0b, 0xff86bf9e, 0xff030706, 0xf20c1913),
    ICE("ice",
            0xffeffaff, 0xffa4c4d6, 0xff8fe4ff, 0xff101f2c,
            0xff284659, 0xff192f40, 0xff496a80,
            0xffa6eaff, 0xff64c6ea, 0xff102f40,
            0xff173347, 0xffd0f4ff, 0x2466c6e8,
            0xff204456, 0xff142e40, 0xffa2d4e5, 0xff07121c, 0xf1173446);

    public final String id;
    public final int paper, muted, accent, background;
    public final int buttonTop, buttonBottom, buttonStroke;
    public final int primaryTop, primaryBottom, primaryText;
    public final int lcdBackground, lcdInk, lcdGrid;
    public final int lcdTop, lcdBottom, lcdMuted, lcdRim, lcdOverlay;

    GameTheme(String id, int paper, int muted, int accent, int background,
              int buttonTop, int buttonBottom, int buttonStroke,
              int primaryTop, int primaryBottom, int primaryText,
              int lcdBackground, int lcdInk, int lcdGrid,
              int lcdTop, int lcdBottom, int lcdMuted, int lcdRim, int lcdOverlay) {
        this.id = id;
        this.paper = paper;
        this.muted = muted;
        this.accent = accent;
        this.background = background;
        this.buttonTop = buttonTop;
        this.buttonBottom = buttonBottom;
        this.buttonStroke = buttonStroke;
        this.primaryTop = primaryTop;
        this.primaryBottom = primaryBottom;
        this.primaryText = primaryText;
        this.lcdBackground = lcdBackground;
        this.lcdInk = lcdInk;
        this.lcdGrid = lcdGrid;
        this.lcdTop = lcdTop;
        this.lcdBottom = lcdBottom;
        this.lcdMuted = lcdMuted;
        this.lcdRim = lcdRim;
        this.lcdOverlay = lcdOverlay;
    }

    /** Unknown or older saved values keep the original green appearance. */
    public static GameTheme fromId(String id) {
        for (GameTheme value : values()) if (value.id.equalsIgnoreCase(id)) return value;
        return CLASSIC;
    }
}
