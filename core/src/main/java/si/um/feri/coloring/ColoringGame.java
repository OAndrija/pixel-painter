package si.um.feri.coloring;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.assets.AssetManager;

import com.badlogic.gdx.utils.viewport.Viewport;
import si.um.feri.coloring.assets.AssetDescriptors;
import si.um.feri.coloring.common.GameManager;
import si.um.feri.coloring.screen.*;
import si.um.feri.coloring.ui.navigation.BottomNavBar;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.utils.viewport.ScreenViewport;

public class ColoringGame extends Game {

    private static final String TAG = ColoringGame.class.getSimpleName();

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
            Gdx.app.log(TAG, "=== ColoringGame create() started ===");

            batch = new SpriteBatch();
            viewport = new ScreenViewport();
            assetManager = new AssetManager();

            try {
                Gdx.app.log(TAG, "Loading assets...");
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
                Gdx.app.log(TAG, "Assets loaded successfully");
            } catch (Exception e) {
                Gdx.app.error(TAG, "Error loading assets: " + e.getMessage(), e);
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

            Gdx.app.log(TAG, "All screens initialized");

            // Initialize GameManager and log initial progress
            Gdx.app.log(TAG, "=== Initial GameManager state ===");
            Gdx.app.log(TAG, "Pixels Colored: " + GameManager.INSTANCE.getPixelsColored());
            Gdx.app.log(TAG, "Time Coloring: " + GameManager.INSTANCE.getTimeSpentColoring() + " seconds");
            Gdx.app.log(TAG, "Images Completed: " + GameManager.INSTANCE.getImagesCompleted());
            Gdx.app.log(TAG, "Custom Images Completed: " + GameManager.INSTANCE.getCustomImagesCompleted());

            // FOR TESTING: Increment some values to see changes
            Gdx.app.log(TAG, "=== Testing: Incrementing values ===");
            GameManager.INSTANCE.incrementPixelsColored();
            GameManager.INSTANCE.incrementPixelsColored();
            GameManager.INSTANCE.incrementPixelsColored();
            GameManager.INSTANCE.incrementTimeSpentColoring();
            GameManager.INSTANCE.incrementImagesCompleted();
            GameManager.INSTANCE.incrementCustomImagesCompleted();
            GameManager.INSTANCE.saveProgress();

            Gdx.app.log(TAG, "After increment - Pixels: " + GameManager.INSTANCE.getPixelsColored());
            Gdx.app.log(TAG, "After increment - Time: " + GameManager.INSTANCE.getTimeSpentColoring());
            Gdx.app.log(TAG, "After increment - Images: " + GameManager.INSTANCE.getImagesCompleted());
            Gdx.app.log(TAG, "Progress saved");

            setScreen(new IntroScreen(this));
            Gdx.app.log(TAG, "=== ColoringGame create() completed ===");

        } catch (Exception e) {
            Gdx.app.error(TAG, "Fatal error during initialization: " + e.getMessage(), e);
            Gdx.app.exit();
        }
    }

    @Override
    public void dispose() {
        Gdx.app.log(TAG, "=== ColoringGame dispose() started ===");

        if (screen != null) screen.hide();

        // Save progress before disposing
        Gdx.app.log(TAG, "Saving final progress before exit...");
        GameManager.INSTANCE.saveProgress();
        Gdx.app.log(TAG, "Final progress saved");

        // Log final state
        Gdx.app.log(TAG, "=== Final GameManager state ===");
        Gdx.app.log(TAG, "Pixels Colored: " + GameManager.INSTANCE.getPixelsColored());
        Gdx.app.log(TAG, "Time Coloring: " + GameManager.INSTANCE.getTimeSpentColoring() + " seconds");
        Gdx.app.log(TAG, "Images Completed: " + GameManager.INSTANCE.getImagesCompleted());
        Gdx.app.log(TAG, "Custom Images Completed: " + GameManager.INSTANCE.getCustomImagesCompleted());

        assetManager.dispose();
        batch.dispose();
        navStage.dispose();

        galleryScreen.dispose();
        libraryScreen.dispose();
        profileScreen.dispose();
        settingsScreen.dispose();

        Gdx.app.log(TAG, "=== ColoringGame dispose() completed ===");
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void pause() {
        super.pause();
        Gdx.app.log(TAG, "Game paused - saving progress");
        GameManager.INSTANCE.saveProgress();
    }

    @Override
    public void resume() {
        super.resume();
        Gdx.app.log(TAG, "Game resumed - reloading progress");
        GameManager.INSTANCE.reloadProgress();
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
