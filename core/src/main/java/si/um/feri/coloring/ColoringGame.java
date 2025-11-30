package si.um.feri.coloring;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.utils.ScreenUtils;
import si.um.feri.coloring.assets.AssetDescriptors;
import si.um.feri.coloring.assets.RegionNames;

public class ColoringGame extends ApplicationAdapter {
    private SpriteBatch batch;
    private AssetManager assetManager;

    private BitmapFont font32;
    private BitmapFont font64;

    private TextureAtlas gameplayAtlas;
    private TextureAtlas introAtlas;

    private TextureRegion batPresetImage;
    private TextureRegion crystalPresetImage;
    private TextureRegion spiderPresetImage;
    private TextureRegion backArrow;
    private TextureRegion cellWhitePX;

    private static int width;
    private static int height;

    @Override
    public void create() {
        width = Gdx.graphics.getWidth();
        height = Gdx.graphics.getHeight();

        batch = new SpriteBatch();
        assetManager = new AssetManager();

        assetManager.load(AssetDescriptors.INTRO);
        assetManager.load(AssetDescriptors.GAMEPLAY);

        assetManager.load(AssetDescriptors.FONT16);
        assetManager.load(AssetDescriptors.FONT32);
        assetManager.load(AssetDescriptors.FONT48);
        assetManager.load(AssetDescriptors.FONT64);

        assetManager.finishLoading();

        gameplayAtlas = assetManager.get(AssetDescriptors.GAMEPLAY);
        introAtlas = assetManager.get(AssetDescriptors.INTRO);

        font32 = assetManager.get(AssetDescriptors.FONT32);
        font64 = assetManager.get(AssetDescriptors.FONT64);

        backArrow = gameplayAtlas.findRegion(RegionNames.ICON_ARROW_BACK);
        cellWhitePX = gameplayAtlas.findRegion(RegionNames.CELL_PIXEL_WHITE);

        batPresetImage = gameplayAtlas.findRegion(RegionNames.IMAGE_PRESET_BAT);
        crystalPresetImage = gameplayAtlas.findRegion(RegionNames.IMAGE_PRESET_CRYSTAL);
        spiderPresetImage = gameplayAtlas.findRegion(RegionNames.IMAGE_PRESET_SPIDER);
    }

    @Override
    public void render() {
        ScreenUtils.clear(0.15f, 0.15f, 0.2f, 1f);

        batch.begin();

        batch.draw(batPresetImage,
            width / 2f - batPresetImage.getRegionWidth() / 2f,
            height / 2f - batPresetImage.getRegionHeight() / 2f);

        GlyphLayout layout = new GlyphLayout(font64, "COLORING GAME");
        font64.draw(batch, layout, width / 2f - layout.width / 2f, height - 40f);

        batch.end();
    }

    @Override
    public void dispose() {
        batch.dispose();
        assetManager.dispose();
    }
}
