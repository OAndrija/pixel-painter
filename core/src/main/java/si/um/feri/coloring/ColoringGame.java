package si.um.feri.coloring;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.viewport.Viewport;
import si.um.feri.coloring.assets.AssetDescriptors;
import si.um.feri.coloring.common.GameManager;
import si.um.feri.coloring.common.ProgressManager;
import si.um.feri.coloring.screen.*;
import si.um.feri.coloring.ui.navigation.BottomNavBar;
import si.um.feri.coloring.util.AtlasHelper;
import si.um.feri.coloring.util.PixelArtDataCache;
import si.um.feri.coloring.util.PixelArtGenerator;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import si.um.feri.coloring.util.PixelArtLoader;
import si.um.feri.coloring.util.UiScale;
import si.um.feri.coloring.common.Sounds;
import si.um.feri.coloring.ui.Theme;
import si.um.feri.coloring.ui.UiDrawables;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ColoringGame extends Game {

    private static final String TAG = ColoringGame.class.getSimpleName();
    private static final float FPS_MARGIN = 16f;
    private static final float FPS_PADDING = 12f;

    private SpriteBatch batch;
    private ScreenViewport viewport;
    private AssetManager assetManager;
    private Stage navStage;
    private BottomNavBar navBar;
    private InputMultiplexer multiplexer;

    private GalleryScreen galleryScreen;
    private LibraryScreen libraryScreen;
    private ProfileScreen profileScreen;
    private SettingsScreen settingsScreen;

    // Frames per second counter, only in debug builds
    private final boolean showFps;
    private final GlyphLayout fpsLayout = new GlyphLayout();
    private int shownFps = -1;

    // Difficulty settings
    private static class DifficultyLevel {
        String name;
        int numColors;
        int pixelSize;

        DifficultyLevel(String name, int numColors, int pixelSize) {
            this.name = name;
            this.numColors = numColors;
            this.pixelSize = pixelSize;
        }
    }

    private static final DifficultyLevel EASY = new DifficultyLevel("EASY", 10, 32);
    private static final DifficultyLevel MEDIUM = new DifficultyLevel("MEDIUM", 20, 64);
    private static final DifficultyLevel HARD = new DifficultyLevel("HARD", 30, 128);

    // Picture names as they are in the gameplay atlas (file name without the extension)
    private static final Array<String> EASY_PICTURES = Array.with(
        "image-preset-cat", "image-preset-palace", "image-preset-strawberry", "image-preset-watermelon",
        "image-preset-mushroom", "image-preset-cactus", "image-preset-rainbow", "image-preset-cherries",
        "image-preset-lady-beetle"
    );
    private static final Array<String> HARD_PICTURES = Array.with(
        "image-preset-coffee", "image-preset-flower", "image-preset-tropical-fish", "image-preset-parrot",
        "image-preset-frog", "image-preset-cupcake", "image-preset-peacock", "image-preset-hedgehog"
    );


    /** @param showFps shows a frames per second counter in the corner, for debug builds */
    public ColoringGame(boolean showFps) {
        this.showFps = showFps;
    }

    @Override
    public void create() {
        try {
            Gdx.app.log(TAG, "=== ColoringGame create() started ===");

            // 8191 sprites is the most one batch can hold. A big picture has thousands of cells,
            // and a bigger batch draws them with fewer draw calls.
            batch = new SpriteBatch(8191);
            viewport = new ScreenViewport();
            viewport.setUnitsPerPixel(UiScale.unitsPerPixel(Gdx.graphics.getWidth(), Gdx.graphics.getHeight()));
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
                assetManager.load(AssetDescriptors.TEXT32);
                assetManager.load(AssetDescriptors.TEXT40);
                assetManager.load(AssetDescriptors.BOLD32);
                assetManager.load(AssetDescriptors.BOLD44);
                assetManager.load(AssetDescriptors.BOLD72);

                assetManager.load(AssetDescriptors.SOUND_TAP);
                assetManager.load(AssetDescriptors.SOUND_COMPLETE);
                assetManager.load(AssetDescriptors.SOUND_LEVEL_UP);

                assetManager.finishLoading();
                Gdx.app.log(TAG, "Assets loaded successfully");
                Sounds.load(assetManager);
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

            // TEST PIXEL ART GENERATION WITH DIFFICULTY LEVELS
            testPixelArtGeneration();

            // NEW: Preload gallery items in background
            preloadGalleryItems();

            setScreen(new IntroScreen(this));
            Gdx.app.log(TAG, "=== ColoringGame create() completed ===");

        } catch (Exception e) {
            Gdx.app.error(TAG, "Fatal error during initialization: " + e.getMessage(), e);
            Gdx.app.exit();
        }
    }

    /**
     * Preload pixel art items that have progress (will appear in Gallery)
     * This runs during IntroScreen so Gallery loads instantly
     */
    private void preloadGalleryItems() {
        Gdx.app.log(TAG, "=== Preloading Gallery Items ===");

        try {
            // Get all progress from disk
            Map<String, Float> allProgress = ProgressManager.INSTANCE.getAllProgress();

            if (allProgress.isEmpty()) {
                Gdx.app.log(TAG, "No items with progress found - nothing to preload");
                return;
            }

            Gdx.app.log(TAG, "Found " + allProgress.size() + " items with progress");

            // Sort by progress (most complete first) and limit to 10
            List<Map.Entry<String, Float>> sortedProgress = new ArrayList<>(allProgress.entrySet());
            sortedProgress.sort((a, b) -> Float.compare(b.getValue(), a.getValue()));

            int preloadCount = Math.min(10, sortedProgress.size());
            int successCount = 0;

            for (int i = 0; i < preloadCount; i++) {
                String itemId = sortedProgress.get(i).getKey();
                String fileName = "pixelart/" + itemId + ".json";

                try {
                    // Use cache - this will load and cache the data
                    PixelArtDataCache.INSTANCE.preload(itemId, fileName);

                    if (PixelArtDataCache.INSTANCE.isCached(itemId)) {
                        Gdx.app.log(TAG, "  ✓ Preloaded: " + itemId);
                        successCount++;
                    } else {
                        Gdx.app.log(TAG, "  ✗ Failed: " + itemId);
                    }
                } catch (Exception e) {
                    Gdx.app.log(TAG, "  ✗ Error preloading " + itemId + ": " + e.getMessage());
                }
            }

            Gdx.app.log(TAG, "=== Preloading Complete: " + successCount + "/" + preloadCount + " items ===");
            Gdx.app.log(TAG, "Cache: " + PixelArtDataCache.INSTANCE.getStats());

        } catch (Exception e) {
            Gdx.app.error(TAG, "Error during preloading: " + e.getMessage(), e);
        }
    }

    /**
     * Turns every preset picture into pixel art, at the size of its difficulty:
     * - EASY: 10 colors, 32px
     * - MEDIUM: 20 colors, 64px
     * - HARD: 30 colors, 128px
     */
    private void testPixelArtGeneration() {
        Gdx.app.log(TAG, "=== Testing Pixel Art Generation (with difficulty levels) ===");

        try {
            TextureAtlas gameplayAtlas = assetManager.get(AssetDescriptors.GAMEPLAY);
            Array<String> presetImageNames = AtlasHelper.getRegionNamesWithPrefix(
                gameplayAtlas,
                "image_preset_"
            );

            Gdx.app.log(TAG, "Found " + presetImageNames.size + " preset images");

            int processedCount = 0;
            int skippedCount = 0;
            int failedCount = 0;

            // Process each image with appropriate difficulty
            for (String imageName : presetImageNames) {
                try {
                    // Determine difficulty level for this image
                    DifficultyLevel difficulty = getDifficultyForImage(imageName);

                    // Generate output filename (original naming - no difficulty suffix)
                    String outputPath = "pixelart/" + imageName + ".json";

                    // Check if file already exists
                    if (Gdx.files.local(outputPath).exists()) {
                        Gdx.app.log(TAG, "⊙ CACHED: " + imageName + " [" + difficulty.name + "]");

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

                    Gdx.app.log(TAG, "Processing: " + imageName + " [" + difficulty.name +
                        " - " + difficulty.numColors + " colors, " +
                        difficulty.pixelSize + "px]");

                    TextureAtlas.AtlasRegion region = gameplayAtlas.findRegion(imageName);

                    if (region == null) {
                        Gdx.app.error(TAG, "Image not found in atlas: " + imageName);
                        failedCount++;
                        continue;
                    }

                    Pixmap pixmap = getPixmapFromRegion(region);

                    if (pixmap == null) {
                        Gdx.app.error(TAG, "Failed to create Pixmap for: " + imageName);
                        failedCount++;
                        continue;
                    }

                    // Process with difficulty-specific parameters
                    PixelArtGenerator.processImage(
                        pixmap,
                        outputPath,
                        difficulty.numColors,
                        difficulty.pixelSize
                    );

                    Gdx.app.log(TAG, "✓ SUCCESS: " + imageName + " -> " + outputPath);

                    // Verify generated file
                    PixelArtGenerator.PixelArtData testData = PixelArtLoader.loadPixelArtData(outputPath);
                    if (testData != null) {
                        Gdx.app.log(TAG, "  Verified! Size: " + testData.width + "x" +
                            testData.height + ", Colors: " + difficulty.numColors);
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
     * Each picture gets the difficulty that suits it: simple pictures are easy, detailed ones are hard.
     * A picture that isn't in a list is medium.
     */
    private DifficultyLevel getDifficultyForImage(String imageName) {
        if (EASY_PICTURES.contains(imageName, false)) {
            return EASY;
        }
        if (HARD_PICTURES.contains(imageName, false)) {
            return HARD;
        }
        return MEDIUM;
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

        Gdx.app.log(TAG, "Saving final progress before exit...");
        GameManager.INSTANCE.saveProgress();
        Gdx.app.log(TAG, "Final progress saved");

        assetManager.dispose();
        batch.dispose();
        navStage.dispose();
        UiDrawables.dispose();

        galleryScreen.dispose();
        libraryScreen.dispose();
        profileScreen.dispose();
        settingsScreen.dispose();

        Gdx.app.log(TAG, "=== ColoringGame dispose() completed ===");
    }

    @Override
    public void render() {
        super.render();
        if (showFps && assetManager.isLoaded(AssetDescriptors.FONT32)) {
            drawFps();
        }
    }

    /** Draws the frames per second in the top left corner, over every screen. */
    private void drawFps() {
        BitmapFont font = assetManager.get(AssetDescriptors.FONT32);

        // The count changes once a second, so the text is only laid out again then
        int fps = Gdx.graphics.getFramesPerSecond();
        if (fps != shownFps) {
            shownFps = fps;
            font.setColor(Color.WHITE);
            fpsLayout.setText(font, fps + " FPS");
        }

        float boxWidth = fpsLayout.width + FPS_PADDING * 2;
        float boxHeight = fpsLayout.height + FPS_PADDING * 2;
        float x = FPS_MARGIN;
        float y = viewport.getWorldHeight() - UiScale.safeTop(viewport) - FPS_MARGIN - boxHeight;

        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        batch.setColor(Theme.INK.r, Theme.INK.g, Theme.INK.b, 0.75f);
        batch.draw(UiDrawables.solid(Color.WHITE).getRegion(), x, y, boxWidth, boxHeight);
        batch.setColor(Color.WHITE);
        font.setColor(Color.WHITE);
        font.draw(batch, fpsLayout, x + FPS_PADDING, y + FPS_PADDING + fpsLayout.height);
        batch.end();
    }

    @Override
    public void resize(int width, int height) {
        UiScale.update(viewport, width, height);
        super.resize(width, height);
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
