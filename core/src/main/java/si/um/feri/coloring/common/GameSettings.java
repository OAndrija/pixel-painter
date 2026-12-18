package si.um.feri.coloring.common;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/**
 * Options from the settings screen, saved in the game's preferences.
 */
public class GameSettings {

    private static final String PREFERENCES_NAME = "ColoringGameSettings";
    private static final String SHOW_GRID = "show_grid";
    private static final String VIBRATE = "vibrate";
    private static final String SOUND = "sound";
    private static final String SHOW_PROGRESS = "show_progress";

    private GameSettings() {
    }

    public static boolean isShowGrid() {
        return getPreferences().getBoolean(SHOW_GRID, true);
    }

    public static void setShowGrid(boolean showGrid) {
        getPreferences().putBoolean(SHOW_GRID, showGrid).flush();
    }

    public static boolean isVibrate() {
        return getPreferences().getBoolean(VIBRATE, true);
    }

    public static void setVibrate(boolean vibrate) {
        getPreferences().putBoolean(VIBRATE, vibrate).flush();
    }

    public static boolean isSound() {
        return getPreferences().getBoolean(SOUND, true);
    }

    public static void setSound(boolean sound) {
        getPreferences().putBoolean(SOUND, sound).flush();
    }

    public static boolean isShowProgress() {
        return getPreferences().getBoolean(SHOW_PROGRESS, true);
    }

    public static void setShowProgress(boolean showProgress) {
        getPreferences().putBoolean(SHOW_PROGRESS, showProgress).flush();
    }

    private static Preferences getPreferences() {
        return Gdx.app.getPreferences(PREFERENCES_NAME);
    }
}
