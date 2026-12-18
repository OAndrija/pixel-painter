package si.um.feri.coloring.android;

import android.content.pm.ApplicationInfo;
import android.os.Build;
import android.os.Bundle;
import android.view.Display;
import android.view.WindowManager;

import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import si.um.feri.coloring.ColoringGame;

/** Launches the Android application. */
public class AndroidLauncher extends AndroidApplication {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AndroidApplicationConfiguration configuration = new AndroidApplicationConfiguration();
        // Debug builds (the ones Android Studio runs) show an FPS counter, release builds don't
        boolean debugBuild = (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        initialize(new ColoringGame(debugBuild), configuration);
        useFastestRefreshRate();
    }

    /**
     * Asks for the screen's fastest refresh rate, like 90 or 120 Hz. Without this, some phones
     * keep games at 60 Hz, and scrolling and painting look less smooth.
     */
    @SuppressWarnings("deprecation") // getDefaultDisplay still works, its replacement needs Android 11
    private void useFastestRefreshRate() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return; // older Android versions can't choose a display mode
        }

        Display display = getWindowManager().getDefaultDisplay();
        Display.Mode current = display.getMode();
        Display.Mode fastest = current;
        for (Display.Mode mode : display.getSupportedModes()) {
            // Keep the resolution, only the refresh rate should change
            boolean sameSize = mode.getPhysicalWidth() == current.getPhysicalWidth()
                && mode.getPhysicalHeight() == current.getPhysicalHeight();
            if (sameSize && mode.getRefreshRate() > fastest.getRefreshRate()) {
                fastest = mode;
            }
        }

        WindowManager.LayoutParams params = getWindow().getAttributes();
        params.preferredDisplayModeId = fastest.getModeId();
        getWindow().setAttributes(params);
    }
}
