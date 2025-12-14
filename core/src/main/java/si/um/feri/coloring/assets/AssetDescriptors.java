package si.um.feri.coloring.assets;

import com.badlogic.gdx.assets.AssetDescriptor;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;

public class AssetDescriptors {
    public static final AssetDescriptor<TextureAtlas> GAMEPLAY =
        new AssetDescriptor<>(AssetPaths.GAMEPLAY_SPRITESHEET, TextureAtlas.class);

    public static final AssetDescriptor<TextureAtlas> INTRO =
        new AssetDescriptor<>(AssetPaths.INTRO_SPRITESHEET, TextureAtlas.class);

    public static final AssetDescriptor<TextureAtlas> ICON =
        new AssetDescriptor<>(AssetPaths.ICONS_SPRITESHEET, TextureAtlas.class);

    public static final AssetDescriptor<TextureAtlas> ICONS_PROFILE =
        new AssetDescriptor<>(AssetPaths.ICONS_PROFILE_SPRITESHEET, TextureAtlas.class);

    public static final AssetDescriptor<Skin> SKIN =
        new AssetDescriptor<>(AssetPaths.SKIN, Skin.class);

    public static final AssetDescriptor<BitmapFont> FONT16 =
        new AssetDescriptor<>(AssetPaths.FONT16, BitmapFont.class);

    public static final AssetDescriptor<BitmapFont> FONT32 =
        new AssetDescriptor<>(AssetPaths.FONT32, BitmapFont.class);

    public static final AssetDescriptor<BitmapFont> FONT48 =
        new AssetDescriptor<>(AssetPaths.FONT48, BitmapFont.class);

    public static final AssetDescriptor<BitmapFont> FONT64 =
        new AssetDescriptor<>(AssetPaths.FONT64, BitmapFont.class);

    private AssetDescriptors() {
    }
}
