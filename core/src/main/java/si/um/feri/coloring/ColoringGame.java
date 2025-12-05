package si.um.feri.coloring;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.g2d.*;

import si.um.feri.coloring.assets.AssetDescriptors;
import si.um.feri.coloring.screen.BottomNavBar;
import si.um.feri.coloring.screen.IntroScreen;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.utils.viewport.ScreenViewport;

public class ColoringGame extends Game {
    private SpriteBatch batch;
    private AssetManager assetManager;
    private Stage navStage;
    private BottomNavBar navBar;
    private InputMultiplexer multiplexer;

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

        navStage = new Stage(new ScreenViewport());
        navBar = new BottomNavBar(this, assetManager.get(AssetDescriptors.SKIN));
        navStage.addActor(navBar);
        multiplexer = new InputMultiplexer();
        Gdx.input.setInputProcessor(multiplexer);

        setScreen(new IntroScreen(this));
    }

    @Override
    public void dispose() {
        assetManager.dispose();
        batch.dispose();
    }

    @Override
    public void resize(int width, int height) {
        navStage.getViewport().update(width, height, true);
    }

    public BottomNavBar getNavBar() { return navBar; }

    public InputMultiplexer getMultiplexer() { return multiplexer; }

    public Stage getNavStage() { return navStage; }

    public AssetManager getAssetManager() {
        return assetManager;
    }

    public SpriteBatch getBatch() {
        return batch;
    }

}
