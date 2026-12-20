package tv.dumbtv.home;

/** Small host-side checks for the pixel path, without a device or test framework. */
public final class FocusColorTest {
    private static void check(boolean ok, String name) {
        if (!ok) throw new AssertionError(name);
    }

    public static void main(String[] args) {
        int[] transparent = new int[100];
        check(FocusColor.representative(transparent) == FocusColor.FALLBACK, "transparent fallback");

        int[] icon = new int[100];
        for (int i = 0; i < icon.length; i++) icon[i] = i < 75 ? 0xFFFFFFFF : 0xFFFF3020;
        int color = FocusColor.representative(icon);
        int red = color >> 16 & 255, green = color >> 8 & 255, blue = color & 255;
        check(red > green * 2 && red > blue * 2, "colored logo beats white backdrop");
        check(red < 200, "bright art darkened");

        int[] blueIcon = new int[100];
        for (int i = 0; i < blueIcon.length; i++) blueIcon[i] = 0xFF2050E0;
        color = FocusColor.representative(blueIcon);
        check((color & 255) > (color >> 16 & 255), "blue stays blue");
        check((FocusColor.tint(color) >>> 24) == 61, "tint is 24 percent opaque");
        check((FocusColor.tint(color) & 0xFFFFFF) == (color & 0xFFFFFF), "tint keeps color");
        check("black".equals(Config.BACKGROUND.fallback), "default background unchanged");
        check("Adaptive wallpaper tint".equals(Config.BACKGROUND.name("adaptive-tint")),
                "tint is an Options choice");
        check("Amber".equals(Config.ACCENT.name("amber")), "amber accent unchanged");
        // edge(pixels, w, h): the colour around a picture's border, to fill the card beside it.
        int[] white = new int[16 * 16];
        for (int i = 0; i < white.length; i++) white[i] = 0xFFFFFFFF;
        white[8 * 16 + 8] = 0xFFFF0000; // a red logo in the middle does not count
        check(FocusColor.edge(white, 16, 16) == 0xFFFFFFFF, "white border fills white");
        int[] clear = new int[16 * 16];
        check(FocusColor.edge(clear, 16, 16) == 0, "see-through border fills nothing");
        int[] split = new int[16 * 16];
        for (int i = 0; i < split.length; i++) split[i] = (i % 16) < 8 ? 0xFF000000 : 0xFF0000FF;
        int mixed = FocusColor.edge(split, 16, 16);
        check((mixed >>> 24) == 255 && (mixed & 255) > 100 && (mixed >> 16 & 255) == 0, "border colours are averaged, opaque");
        System.out.println("FocusColorTest passed");
    }
}
