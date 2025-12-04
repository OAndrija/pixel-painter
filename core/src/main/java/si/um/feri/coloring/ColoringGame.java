package si.um.feri.coloring;

import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.g2d.*;

import si.um.feri.coloring.assets.AssetDescriptors;
import si.um.feri.coloring.screen.IntroScreen;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

public class ColoringGame extends Game {
    private SpriteBatch batch;
    private AssetManager assetManager;

    @Override
    public void create() {
        batch = new SpriteBatch();
        assetManager = new AssetManager();

        assetManager.load(AssetDescriptors.INTRO);
        assetManager.load(AssetDescriptors.GAMEPLAY);
        assetManager.load(AssetDescriptors.SKIN);

        assetManager.load(AssetDescriptors.FONT16);
        assetManager.load(AssetDescriptors.FONT32);
        assetManager.load(AssetDescriptors.FONT48);
        assetManager.load(AssetDescriptors.FONT64);

        assetManager.finishLoading();

        setScreen(new IntroScreen(this));
    }

    @Override
    public void dispose() {
        assetManager.dispose();
        batch.dispose();
    }

    public AssetManager getAssetManager() {
        return assetManager;
    }

    public SpriteBatch getBatch() {
        return batch;
    }

}
