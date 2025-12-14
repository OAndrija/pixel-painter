package si.um.feri.coloring;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.assets.AssetManager;

import com.badlogic.gdx.utils.viewport.Viewport;
import si.um.feri.coloring.assets.AssetDescriptors;
import si.um.feri.coloring.screen.*;
import si.um.feri.coloring.ui.navigation.BottomNavBar;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.utils.viewport.ScreenViewport;

public class ColoringGame extends Game {
    private SpriteBatch batch;

    private Viewport viewport;
    private AssetManager assetManager;
    private Stage navStage;
    private BottomNavBar navBar;
    private InputMultiplexer multiplexer;

    private GalleryScreen galleryScreen;
    private LibraryScreen libraryScreen;
    private ProfileScreen profileScreen;

    private SettingsScreen settingsScreen;


    @Override
    public void create() {
        try {
            batch = new SpriteBatch();
            viewport = new ScreenViewport();
            assetManager = new AssetManager();

            try {
                assetManager.load(AssetDescriptors.INTRO);
                assetManager.load(AssetDescriptors.GAMEPLAY);
                assetManager.load(AssetDescriptors.SKIN);
                assetManager.load(AssetDescriptors.ICON);
                assetManager.load(AssetDescriptors.ICONS_PROFILE);

                assetManager.load(AssetDescriptors.FONT16);
                assetManager.load(AssetDescriptors.FONT32);
                assetManager.load(AssetDescriptors.FONT48);
                assetManager.load(AssetDescriptors.FONT64);

                assetManager.finishLoading();
            } catch (Exception e) {
                Gdx.app.error("ColoringGame", "Error loading assets: " + e.getMessage(), e);

                return;
            }

            navStage = new Stage(viewport, batch);
            navBar = new BottomNavBar(this);
            navStage.addActor(navBar);

            multiplexer = new InputMultiplexer();
            Gdx.input.setInputProcessor(multiplexer);

            galleryScreen = new GalleryScreen(this);
            libraryScreen = new LibraryScreen(this);
            profileScreen = new ProfileScreen(this);
            settingsScreen = new SettingsScreen(this);

            setScreen(new IntroScreen(this));

        } catch (Exception e) {
            Gdx.app.error("ColoringGame", "Fatal error during initialization: " + e.getMessage(), e);
            Gdx.app.exit();
        }
    }

    @Override
    public void dispose() {
        if (screen != null) screen.hide();

        assetManager.dispose();
        batch.dispose();
        navStage.dispose();

        galleryScreen.dispose();
        libraryScreen.dispose();
        profileScreen.dispose();
        settingsScreen.dispose();
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    public GalleryScreen getGalleryScreen() { return galleryScreen; }
    public LibraryScreen getLibraryScreen() { return libraryScreen; }
    public ProfileScreen getProfileScreen() { return profileScreen; }

    public SettingsScreen getSettingsScreen() { return settingsScreen; }
    public BottomNavBar getNavBar() { return navBar; }
    public InputMultiplexer getMultiplexer() { return multiplexer; }
    public Viewport getViewport() { return viewport; }
    public Stage getNavStage() { return navStage; }
    public AssetManager getAssetManager() { return assetManager; }
    public SpriteBatch getBatch() { return batch; }
}
