package si.um.feri.coloring.util;

import com.badlogic.gdx.utils.viewport.ScreenViewport;

/**
 * Scales the UI so it looks the same on every screen size.
 * Fonts and layout sizes are made for a 1080 x 1920 phone screen,
 * so the world is always at least that big.
 */
public class UiScale {

    public static final float DESIGN_WIDTH = 1080f;
    public static final float DESIGN_HEIGHT = 1920f;

    private UiScale() {
    }

    public static float unitsPerPixel(int width, int height) {
        if (width <= 0 || height <= 0) {
            return 1f;
        }
        return Math.max(DESIGN_WIDTH / width, DESIGN_HEIGHT / height);
    }

    public static void update(ScreenViewport viewport, int width, int height) {
        viewport.setUnitsPerPixel(unitsPerPixel(width, height));
        viewport.update(width, height, true);
    }
}
