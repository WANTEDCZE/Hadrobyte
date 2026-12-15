package cz.belohoubek.hadrobyte;

/** Complete palettes shared by the game, settings and isolated control preview. */
public enum GameTheme {
    CLASSIC("classic",
            0xffe8ede0, 0xff9aa7ac, 0xffbdda86, 0xff101923,
            0xff2f3e4c, 0xff212e3a, 0xff44545f,
            0xffcbe29e, 0xffa9c573, 0xff1d2f1c,
            0xffaec37e, 0xff233522, 0x1a233522,
            0xffb9cc8b, 0xffa1b974, 0xff495e31, 0xff040a0e, 0xefb1c681),
    AMBER("amber",
            0xfffff2d8, 0xffc1aa8c, 0xfff0bc65, 0xff211a14,
            0xff493b2d, 0xff30261e, 0xff6d553c,
            0xffffd18a, 0xffd99b46, 0xff39250f,
            0xffdeb16c, 0xff4c2b0d, 0x1a4c2b0d,
            0xffedc786, 0xffcca05e, 0xff76542f, 0xff100c08, 0xefe7ba77),
    DARK("dark",
            0xfff0f5f7, 0xffa4b5c0, 0xff9eeccb, 0xff080d12,
            0xff1d2b35, 0xff111c25, 0xff3e5767,
            0xffb3f0da, 0xff80d9ba, 0xff0b2820,
            0xff101b24, 0xffe0f6ec, 0x1fc5e2da,
            0xff15242f, 0xff0d1820, 0xff9fbcad, 0xff020609, 0xf2111d26);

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
