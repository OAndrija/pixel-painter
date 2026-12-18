package si.um.feri.coloring.assets;

import com.badlogic.gdx.assets.AssetDescriptor;
import com.badlogic.gdx.assets.loaders.BitmapFontLoader;
import com.badlogic.gdx.audio.Sound;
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
        new AssetDescriptor<>(AssetPaths.FONT16, BitmapFont.class, pixelFont());

    public static final AssetDescriptor<BitmapFont> FONT32 =
        new AssetDescriptor<>(AssetPaths.FONT32, BitmapFont.class, pixelFont());

    public static final AssetDescriptor<BitmapFont> FONT48 =
        new AssetDescriptor<>(AssetPaths.FONT48, BitmapFont.class, pixelFont());

    public static final AssetDescriptor<BitmapFont> FONT64 =
        new AssetDescriptor<>(AssetPaths.FONT64, BitmapFont.class, pixelFont());

    // Nunito fonts are drawn smaller than their size, so they use linear filtering to stay smooth
    public static final AssetDescriptor<BitmapFont> TEXT32 =
        new AssetDescriptor<>(AssetPaths.TEXT_FONT32, BitmapFont.class, smoothFont());

    public static final AssetDescriptor<BitmapFont> TEXT40 =
        new AssetDescriptor<>(AssetPaths.TEXT_FONT40, BitmapFont.class, smoothFont());

    public static final AssetDescriptor<BitmapFont> BOLD32 =
        new AssetDescriptor<>(AssetPaths.BOLD_FONT32, BitmapFont.class, smoothFont());

    public static final AssetDescriptor<BitmapFont> BOLD44 =
        new AssetDescriptor<>(AssetPaths.BOLD_FONT44, BitmapFont.class, smoothFont());

    public static final AssetDescriptor<BitmapFont> BOLD72 =
        new AssetDescriptor<>(AssetPaths.BOLD_FONT72, BitmapFont.class, smoothFont());

    public static final AssetDescriptor<Sound> SOUND_TAP =
        new AssetDescriptor<>(AssetPaths.SOUND_TAP, Sound.class);

    public static final AssetDescriptor<Sound> SOUND_COMPLETE =
        new AssetDescriptor<>(AssetPaths.SOUND_COMPLETE, Sound.class);

    public static final AssetDescriptor<Sound> SOUND_LEVEL_UP =
        new AssetDescriptor<>(AssetPaths.SOUND_LEVEL_UP, Sound.class);

    // The pixel font is used for numbers. Smooth when drawn smaller, but sharp pixels when drawn bigger
    // (like the numbers in the painting grid when you zoom in).
    private static BitmapFontLoader.BitmapFontParameter pixelFont() {
        BitmapFontLoader.BitmapFontParameter parameter = new BitmapFontLoader.BitmapFontParameter();
        parameter.minFilter = Texture.TextureFilter.Linear;
        parameter.magFilter = Texture.TextureFilter.Nearest;
        return parameter;
    }

    private static BitmapFontLoader.BitmapFontParameter smoothFont() {
        BitmapFontLoader.BitmapFontParameter parameter = new BitmapFontLoader.BitmapFontParameter();
        parameter.minFilter = Texture.TextureFilter.Linear;
        parameter.magFilter = Texture.TextureFilter.Linear;
        return parameter;
    }

    private AssetDescriptors() {
    }
}
