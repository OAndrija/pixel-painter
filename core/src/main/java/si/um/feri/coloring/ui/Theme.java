package si.um.feri.coloring.ui;

import com.badlogic.gdx.graphics.Color;

/**
 * Colors shared by all screens, so the app looks the same everywhere.
 * Don't change these objects, copy them first (new Color(Theme.ACCENT)).
 */
public class Theme {

    public static final Color BACKGROUND = Color.valueOf("F4F4F7");
    public static final Color SURFACE = Color.valueOf("FFFFFF");
    public static final Color BORDER = Color.valueOf("E4E5EA");

    public static final Color TEXT = Color.valueOf("1F2430");
    public static final Color TEXT_MUTED = Color.valueOf("9AA0A6");

    public static final Color ACCENT = Color.valueOf("4C6EF5");

    private Theme() {
    }
}
