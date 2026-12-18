package si.um.feri.coloring.lwjgl3;

import com.badlogic.gdx.tools.texturepacker.TexturePacker;

public class AssetPacker {

    private static final boolean DRAW_DEBUG_OUTLINE = false;

    private static final String RAW_ASSETS_PATH = "lwjgl3/assets-raw";
    private static final String ASSETS_PATH = "assets";

    public static void main(String[] args) {
        TexturePacker.Settings settings = new TexturePacker.Settings();
        settings.debug = DRAW_DEBUG_OUTLINE;
        settings.maxWidth = 2048;
        settings.maxHeight = 2048;

        // Run from the project root. Packs every raw folder into its atlas.
        TexturePacker.process(settings, RAW_ASSETS_PATH + "/gameplay", ASSETS_PATH + "/gameplay", "gameplay");
        TexturePacker.process(settings, RAW_ASSETS_PATH + "/intro", ASSETS_PATH + "/intro", "intro");
        TexturePacker.process(settings, RAW_ASSETS_PATH + "/icons", ASSETS_PATH + "/icons", "icons");
        TexturePacker.process(settings, RAW_ASSETS_PATH + "/icons_profile", ASSETS_PATH + "/icons", "icons_profile");
    }
}
