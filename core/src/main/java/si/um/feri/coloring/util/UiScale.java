package si.um.feri.coloring.util;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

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

    /** Height of the notch or camera cutout at the top of the screen, in the viewport's units. 0 on desktop. */
    public static float safeTop(Viewport viewport) {
        return Gdx.graphics.getSafeInsetTop() * unitsPerScreenPixel(viewport);
    }

    /** Height of anything covering the bottom edge of the screen, in the viewport's units. 0 on desktop. */
    public static float safeBottom(Viewport viewport) {
        return Gdx.graphics.getSafeInsetBottom() * unitsPerScreenPixel(viewport);
    }

    private static float unitsPerScreenPixel(Viewport viewport) {
        if (viewport.getScreenHeight() <= 0) {
            return 1f;
        }
        return viewport.getWorldHeight() / viewport.getScreenHeight();
    }

    public static void update(ScreenViewport viewport, int width, int height) {
        viewport.setUnitsPerPixel(unitsPerPixel(width, height));
        viewport.update(width, height, true);
    }
}
