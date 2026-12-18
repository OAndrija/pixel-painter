package si.um.feri.coloring.ui;

import com.badlogic.gdx.graphics.Color;

/**
 * Colors shared by all screens. Each accent color has one meaning:
 * lilac for actions and selection, peach for XP and rewards, mint for finished pictures.
 * Don't change these objects, copy them first (new Color(Theme.LILAC)).
 */
public class Theme {

    public static final Color INK = Color.valueOf("3B2F4A");
    public static final Color INK_SOFT = Color.valueOf("6E6280");

    public static final Color PAPER = Color.valueOf("F5F0FA");
    public static final Color PAPER_DOT = Color.valueOf("E6DDF1");
    public static final Color SURFACE = Color.valueOf("FFFFFF");
    public static final Color SURFACE_SOFT = Color.valueOf("F6F2FC");
    public static final Color LINE = Color.valueOf("EAE3F3");
    public static final Color SHADOW = Color.valueOf("DDD0ED");
    public static final Color DIM = new Color(0.23f, 0.18f, 0.29f, 0.5f);

    public static final Color LILAC = Color.valueOf("8A72EE");
    public static final Color LILAC_DEEP = Color.valueOf("6A54D4");
    public static final Color LILAC_SOFT = Color.valueOf("EEE9FD");
    public static final Color LILAC_SOFT_DEEP = Color.valueOf("D8CEF8");

    public static final Color PEACH = Color.valueOf("FFA97E");
    public static final Color PEACH_DEEP = Color.valueOf("D9784D");
    public static final Color PEACH_SOFT = Color.valueOf("FFEDE3");

    public static final Color MINT_DEEP = Color.valueOf("2F8F66");

    // Difficulty of a picture: mint for easy, amber for medium, rose for hard.
    // Each has a strong color, a light background and a color for the empty meter blocks.
    public static final Color EASY = Color.valueOf("2F8F66");
    public static final Color EASY_SOFT = Color.valueOf("DFF5EA");
    public static final Color EASY_EMPTY = Color.valueOf("B9E6D0");
    public static final Color MEDIUM = Color.valueOf("B8700F");
    public static final Color MEDIUM_SOFT = Color.valueOf("FFF1D9");
    public static final Color MEDIUM_EMPTY = Color.valueOf("F3D7A4");
    public static final Color HARD = Color.valueOf("C24561");
    public static final Color HARD_SOFT = Color.valueOf("FDE4EA");
    public static final Color HARD_EMPTY = Color.valueOf("F2BDCA");

    private Theme() {
    }
}
