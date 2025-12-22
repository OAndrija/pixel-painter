package si.um.feri.coloring;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.viewport.Viewport;
import si.um.feri.coloring.assets.AssetDescriptors;
import si.um.feri.coloring.assets.RegionNames;
import si.um.feri.coloring.common.GameManager;
import si.um.feri.coloring.screen.*;
import si.um.feri.coloring.ui.navigation.BottomNavBar;
import si.um.feri.coloring.util.AtlasHelper;
import si.um.feri.coloring.util.PixelArtGenerator;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import si.um.feri.coloring.util.PixelArtLoader;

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

            // TEST PIXEL ART GENERATION
            testPixelArtGeneration();

            setScreen(new IntroScreen(this));
            Gdx.app.log(TAG, "=== ColoringGame create() completed ===");

        } catch (Exception e) {
            Gdx.app.error(TAG, "Fatal error during initialization: " + e.getMessage(), e);
            Gdx.app.exit();
        }
    }

    /**
     * Test pixel art generation with ALL preset images from the atlas
     * Only generates pixel art JSON files if they don't already exist
     */
    private void testPixelArtGeneration() {
        Gdx.app.log(TAG, "=== Testing Pixel Art Generation (with caching) ===");

        try {
            // Get the GAMEPLAY atlas
            TextureAtlas gameplayAtlas = assetManager.get(AssetDescriptors.GAMEPLAY);

            // Print all regions in the atlas for debugging
//            AtlasHelper.printAllRegionNames(gameplayAtlas, "GAMEPLAY");

            // Get all regions that match preset images
            Array<String> presetImageNames = AtlasHelper.getRegionNamesWithPrefix(
                gameplayAtlas,
                "image_preset_"
            );

            Gdx.app.log(TAG, "Found " + presetImageNames.size + " preset images");

            int processedCount = 0;
            int skippedCount = 0;
            int failedCount = 0;

            // Process each image
            for (String imageName : presetImageNames) {
                try {
                    // Generate output filename
                    String outputPath = "pixelart/" + imageName + ".json";

                    // Check if file already exists
                    if (Gdx.files.local(outputPath).exists()) {
                        Gdx.app.log(TAG, "⊙ CACHED: " + imageName + " (already exists)");

                        // Verify the cached file is valid
                        try {
                            PixelArtGenerator.PixelArtData testData = PixelArtLoader.loadPixelArtData(outputPath);
                            if (testData != null) {
                                skippedCount++;
                                continue;
                            } else {
                                Gdx.app.log(TAG, "  Invalid cached file, regenerating...");
                            }
                        } catch (Exception e) {
                            Gdx.app.log(TAG, "  Error loading cached file, regenerating...");
                        }
                    }

                    Gdx.app.log(TAG, "Processing: " + imageName);

                    // Get the texture region from atlas
                    TextureAtlas.AtlasRegion region = gameplayAtlas.findRegion(imageName);

                    if (region == null) {
                        Gdx.app.error(TAG, "Image not found in atlas: " + imageName);
                        failedCount++;
                        continue;
                    }

                    // Convert TextureRegion to Pixmap
                    Pixmap pixmap = getPixmapFromRegion(region);

                    if (pixmap == null) {
                        Gdx.app.error(TAG, "Failed to create Pixmap for: " + imageName);
                        failedCount++;
                        continue;
                    }

                    // Process the image
                    // Parameters: numColors=8, pixelSize=32
                    PixelArtGenerator.processImage(pixmap, outputPath, 20, 64);

                    Gdx.app.log(TAG, "✓ SUCCESS: " + imageName + " -> " + outputPath);

                    // Test loading it back immediately
                    PixelArtGenerator.PixelArtData testData = PixelArtLoader.loadPixelArtData(outputPath);
                    if (testData != null) {
                        Gdx.app.log(TAG, "  Verified! Size: " + testData.width + "x" + testData.height);
                        processedCount++;
                    } else {
                        Gdx.app.error(TAG, "  Failed to verify generated file");
                        failedCount++;
                    }

                    pixmap.dispose();

                } catch (Exception e) {
                    Gdx.app.error(TAG, "✗ FAILED: " + imageName + " - " + e.getMessage(), e);
                    failedCount++;
                }
            }

            Gdx.app.log(TAG, "=== Pixel Art Generation Complete ===");
            Gdx.app.log(TAG, "  Newly processed: " + processedCount);
            Gdx.app.log(TAG, "  Cached (skipped): " + skippedCount);
            Gdx.app.log(TAG, "  Failed: " + failedCount);
            Gdx.app.log(TAG, "  Total: " + presetImageNames.size);

        } catch (Exception e) {
            Gdx.app.error(TAG, "Error during pixel art generation test: " + e.getMessage(), e);
        }
    }

    /**
     * Extract Pixmap from TextureRegion
     */
    private Pixmap getPixmapFromRegion(TextureRegion region) {
        try {
            Texture texture = region.getTexture();

            if (!texture.getTextureData().isPrepared()) {
                texture.getTextureData().prepare();
            }

            Pixmap fullPixmap = texture.getTextureData().consumePixmap();

            // Extract the region
            Pixmap regionPixmap = new Pixmap(
                region.getRegionWidth(),
                region.getRegionHeight(),
                fullPixmap.getFormat()
            );

            regionPixmap.drawPixmap(
                fullPixmap,
                0, 0,
                region.getRegionX(),
                region.getRegionY(),
                region.getRegionWidth(),
                region.getRegionHeight()
            );

            fullPixmap.dispose();

            return regionPixmap;

        } catch (Exception e) {
            Gdx.app.error(TAG, "Error extracting pixmap from region: " + e.getMessage(), e);
            return null;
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
