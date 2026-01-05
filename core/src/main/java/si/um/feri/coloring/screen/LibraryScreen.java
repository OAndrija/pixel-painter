package si.um.feri.coloring.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ObjectMap;
import com.badlogic.gdx.utils.ScreenUtils;

import si.um.feri.coloring.ColoringGame;
import si.um.feri.coloring.assets.AssetDescriptors;
import si.um.feri.coloring.common.ProgressManager;
import si.um.feri.coloring.model.PixelArtItem;
import si.um.feri.coloring.ui.navigation.BottomNavBar;
import si.um.feri.coloring.util.PixelArtDataCache;
import si.um.feri.coloring.util.PixelArtGenerator;
import si.um.feri.coloring.util.PixelArtLoader;

import java.util.Map;

public class LibraryScreen extends ScreenAdapter {

    private static final String TAG = LibraryScreen.class.getSimpleName();

    // ==================== COLOR CONSTANTS ====================
    private static final Color COLOR_BACKGROUND_CLEAR = new Color(0.95f, 0.95f, 0.96f, 1f);
    private static final Color COLOR_WHITE = Color.WHITE;
    private static final Color COLOR_TEXT_PRIMARY = new Color(0.25f, 0.25f, 0.25f, 1f);
    private static final Color COLOR_TEXT_SECONDARY = new Color(0.45f, 0.45f, 0.5f, 1f);

    // ==================== SIZE CONSTANTS ====================
    private static final float HORIZONTAL_PAD_MULTIPLIER = 0.02f;
    private static final float VERTICAL_UNIT_MULTIPLIER = 0.015f;
    private static final float HEADER_TOP_PAD = 2f;
    private static final float CONTAINER_TOP_PAD = 6f;
    private static final float SECTION_PAD = 2f;

    private static final int ITEMS_PER_ROW = 2;
    private static final float ITEM_PADDING = 10f;
    private static final float PREVIEW_SIZE = 480f;

    // ==================== TEXTURES ====================
    private Texture containerBackgroundTexture;
    private ObjectMap<String, Texture> previewTextureCache; // Cache by ID

    // ==================== OTHER RESOURCES ====================
    private final ColoringGame game;
    private final Stage stage;
    private final AssetManager assetManager;
    private final TextureAtlas gameplayAtlas;
    private final Skin skin;

    // Pixel art items
    private Array<PixelArtItem> pixelArtItems;
    private boolean pixelArtInitialized = false;

    public LibraryScreen(ColoringGame game) {
        this.game = game;
        assetManager = game.getAssetManager();
        stage = new Stage(game.getViewport(), game.getBatch());
        gameplayAtlas = assetManager.get(AssetDescriptors.GAMEPLAY);
        skin = assetManager.get(AssetDescriptors.SKIN);

        pixelArtItems = new Array<>();
        previewTextureCache = new ObjectMap<>();

        createTextures();
    }

    // ==================== TEXTURE CREATION ====================

    private void createTextures() {
        containerBackgroundTexture = createSolidColorTexture(COLOR_WHITE);
    }

    private Texture createSolidColorTexture(Color color) {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(color);
        pixmap.fill();
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        return texture;
    }

    // ==================== SCREEN LIFECYCLE ====================

    @Override
    public void show() {
        game.getNavBar().setTab(BottomNavBar.Tab.LIBRARY);

        setInput();

        // Initialize items only on first show
        if (!pixelArtInitialized) {
            Gdx.app.log(TAG, "First time initialization - loading all pixel art");
            initializePixelArtItems();
            loadAllPixelArt();
            pixelArtInitialized = true;
        } else {
            Gdx.app.log(TAG, "Refreshing library - checking for started items");
            refreshLibraryItems();
        }

        buildUI();
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(COLOR_BACKGROUND_CLEAR);

        stage.act(delta);
        stage.draw();

        game.getNavStage().act(delta);
        game.getNavStage().draw();
    }

    @Override
    public void dispose() {
        stage.dispose();

        // Dispose all cached preview textures
        for (Texture texture : previewTextureCache.values()) {
            if (texture != null) {
                texture.dispose();
            }
        }
        previewTextureCache.clear();

        if (containerBackgroundTexture != null) {
            containerBackgroundTexture.dispose();
        }
    }

    // ==================== INPUT ====================

    private void setInput() {
        InputMultiplexer multiplexer = game.getMultiplexer();
        multiplexer.clear();
        multiplexer.addProcessor(stage);
        multiplexer.addProcessor(game.getNavStage());
        Gdx.input.setInputProcessor(multiplexer);
    }

    // ==================== UI BUILDING ====================

    private void buildUI() {
        stage.clear();

        float screenW = stage.getViewport().getWorldWidth();
        float screenH = stage.getViewport().getWorldHeight();
        float horizontalPad = screenW * HORIZONTAL_PAD_MULTIPLIER;
        float verticalUnit = screenH * VERTICAL_UNIT_MULTIPLIER;

        // Create header
        Table header = createHeader(screenW, horizontalPad, verticalUnit);
        stage.addActor(header);

        // Create content
        Table content = createContentTable(horizontalPad, verticalUnit);
        ScrollPane scrollPane = createScrollPane(content);
        Table container = createScrollContainer(scrollPane, horizontalPad, verticalUnit);

        stage.addActor(container);
    }

    // ==================== HEADER ====================

    private Table createHeader(float screenW, float horizontalPad, float verticalUnit) {
        Table header = new Table();
        header.setFillParent(true);
        header.top();
        header.padTop(verticalUnit * HEADER_TOP_PAD);
        header.padLeft(horizontalPad);
        header.padRight(horizontalPad);

        // Empty header for now - can add components later

        return header;
    }

    // ==================== CONTENT ====================

    private Table createContentTable(float horizontalPad, float verticalUnit) {
        Table content = new Table();
        content.top();

        // Library container with all images - fill and expand
        content.add(createLibraryContainer(verticalUnit)).fill().expand().top();

        return content;
    }

    private Table createLibraryContainer(float verticalUnit) {
        Table container = new Table();
        container.setBackground(new TextureRegionDrawable(new TextureRegion(containerBackgroundTexture)));
        container.top();

        // Title
        BitmapFont titleFont = assetManager.get(AssetDescriptors.FONT64);
        Label.LabelStyle titleStyle = new Label.LabelStyle(titleFont, COLOR_TEXT_PRIMARY);
        Label title = new Label("Library", titleStyle);

        container.add(title).padTop(verticalUnit * SECTION_PAD).padBottom(verticalUnit * SECTION_PAD).center().expandX();
        container.row();

        // Grid of pixel art items
        Table gridTable = createGridTable(verticalUnit);
        container.add(gridTable).expandX().fillX().expandY().top().padBottom(verticalUnit * SECTION_PAD);

        return container;
    }

    private Table createGridTable(float verticalUnit) {
        Table gridTable = new Table();
        gridTable.defaults().pad(ITEM_PADDING);

        int itemCount = 0;
        for (PixelArtItem item : pixelArtItems) {
            if (itemCount % ITEMS_PER_ROW == 0 && itemCount > 0) {
                gridTable.row();
            }

            // Pass null initially - textures generated on-demand
            Table itemCell = createItemCell(item, itemCount, verticalUnit);
            gridTable.add(itemCell).size(PREVIEW_SIZE + ITEM_PADDING * 2, PREVIEW_SIZE + 80);

            itemCount++;
        }

        return gridTable;
    }

    private ScrollPane createScrollPane(Table content) {
        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setScrollingDisabled(true, false);
        scrollPane.setScrollBarPositions(false, false);
        scrollPane.setFadeScrollBars(false);
        scrollPane.setOverscroll(false, true);
        scrollPane.setSmoothScrolling(true);
        scrollPane.setFlickScroll(true);
        return scrollPane;
    }

    private Table createScrollContainer(ScrollPane scrollPane, float horizontalPad, float verticalUnit) {
        Table container = new Table();
        container.setFillParent(true);
        container.padBottom(game.getNavBar().getHeight() + verticalUnit);
        container.padTop(verticalUnit * CONTAINER_TOP_PAD);
        container.padLeft(horizontalPad);
        container.padRight(horizontalPad);
        container.add(scrollPane).expand().fill();
        return container;
    }

    // ==================== ITEM CELL ====================

    /**
     * Create a cell for a single pixel art item
     */
    private Table createItemCell(PixelArtItem item, int index, float verticalUnit) {
        Table cell = new Table();

        // Create placeholder image that loads texture on first visibility
        Image previewImage = new Image() {
            private boolean textureLoaded = false;

            @Override
            public void act(float delta) {
                super.act(delta);

                // Check if visible on screen
                if (!textureLoaded && isVisible() && getStage() != null) {
                    float y = getY();
                    float height = getHeight();
                    Stage stage = getStage();

                    // Simple visibility check
                    if (y + height > 0 && y < stage.getHeight()) {
                        loadTexture();
                    }
                }
            }

            private void loadTexture() {
                Texture texture = getOrGeneratePreviewTexture(item, (int)PREVIEW_SIZE);
                if (texture != null) {
                    setDrawable(new TextureRegionDrawable(new TextureRegion(texture)));
                    textureLoaded = true;
                }
            }
        };

        previewImage.setSize(PREVIEW_SIZE, PREVIEW_SIZE);
        cell.add(previewImage).size(PREVIEW_SIZE, PREVIEW_SIZE).row();

        // Rest of your code...
        BitmapFont nameFont = assetManager.get(AssetDescriptors.FONT48);
        Label.LabelStyle nameStyle = new Label.LabelStyle(nameFont, COLOR_TEXT_PRIMARY);
        Label nameLabel = new Label(item.getDisplayName(), nameStyle);
        nameLabel.setAlignment(Align.center);

        BitmapFont statusFont = assetManager.get(AssetDescriptors.FONT32);
        Label.LabelStyle statusStyle = new Label.LabelStyle(statusFont, COLOR_TEXT_SECONDARY);
        Label statusLabel = new Label("New", statusStyle);
        statusLabel.setAlignment(Align.center);

        cell.add(nameLabel).padTop(5).row();
        cell.add(statusLabel).padTop(2);

        cell.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                handleItemClick(item);
            }
        });

        return cell;
    }

    private void handleItemClick(PixelArtItem item) {
        if (item.isLocked()) {
            Gdx.app.log(TAG, "Item is locked: " + item.getDisplayName());
            return;
        }

        if (!item.isLoaded()) {
            Gdx.app.error(TAG, "Item not loaded: " + item.getDisplayName());
            return;
        }

        Gdx.app.log(TAG, "Starting game for: " + item.getDisplayName());

        // Launch the game screen with this pixel art item
        game.setScreen(new GameScreen(game, item));
    }

    // ==================== PIXEL ART LOADING ====================

    /**
     * Initialize the list of pixel art items by discovering all preset images from atlas
     */
    private void initializePixelArtItems() {
        pixelArtItems.clear();

        // Get all preset image names from the atlas
        Array<String> presetNames = si.um.feri.coloring.util.AtlasHelper.getRegionNamesWithPrefix(
            gameplayAtlas,
            "image_preset_"
        );

        // Create PixelArtItem for each preset
        for (String regionName : presetNames) {
            String displayName = si.um.feri.coloring.util.AtlasHelper.regionNameToDisplayName(regionName);
            String fileName = "pixelart/" + regionName + ".json";

            PixelArtItem item = new PixelArtItem(
                regionName,
                displayName,
                fileName
            );

            pixelArtItems.add(item);

            Gdx.app.log(TAG, "Added item: " + displayName + " (" + regionName + ")");
        }

        // Sort by display name for consistent ordering
        pixelArtItems.sort((a, b) -> a.getDisplayName().compareTo(b.getDisplayName()));

        Gdx.app.log(TAG, "Initialized " + pixelArtItems.size + " pixel art items");
    }

    /**
     * Load all pixel art data using cache (benefits from any Gallery preloading)
     * Filter to ONLY show items with 0% progress (not started)
     * Uses lazy loading - only loads data when needed
     */
    private void loadAllPixelArt() {
        Gdx.app.log(TAG, "=== Loading Pixel Art (Library - Not Started) ===");

        int loadedCount = 0;
        int cachedCount = 0;
        int skippedCount = 0; // Items we don't need to load yet
        int failedCount = 0;
        Array<PixelArtItem> notStartedItems = new Array<>();

        // Get progress map once to filter efficiently
        Map<String, Float> allProgress = ProgressManager.INSTANCE.getAllProgress();

        for (PixelArtItem item : pixelArtItems) {
            try {
                // Skip loading if item has progress (not in library)
                Float diskProgress = allProgress.get(item.getId());
                if (diskProgress != null && diskProgress > 0f) {
                    skippedCount++;
                    continue; // Don't load data for items not in library
                }

                // Check if data is already loaded (from cache or previous load)
                if (item.isLoaded()) {
                    Gdx.app.log(TAG, "⊙ ALREADY LOADED: " + item.getDisplayName());
                    cachedCount++;
                } else {
                    // Use cache - benefits from Gallery preloading if item was there
                    PixelArtGenerator.PixelArtData data = PixelArtDataCache.INSTANCE.getData(
                        item.getId(),
                        item.getFileName()
                    );
                    Color[] colors = PixelArtDataCache.INSTANCE.getColors(
                        item.getId(),
                        item.getFileName()
                    );

                    if (data != null && colors != null) {
                        item.setPixelArtData(data);
                        item.setPaletteColors(colors);

                        if (PixelArtDataCache.INSTANCE.isCached(item.getId())) {
                            Gdx.app.log(TAG, "✓ " + item.getDisplayName() + " loaded from cache");
                            cachedCount++;
                        } else {
                            Gdx.app.log(TAG, "✓ " + item.getDisplayName() + " loaded from disk");
                            loadedCount++;
                        }
                    } else {
                        Gdx.app.error(TAG, "✗ " + item.getDisplayName() + " failed to load");
                        failedCount++;
                        continue;
                    }
                }

                // Double-check progress (in case file was just created)
                ProgressManager.INSTANCE.loadProgress(item);

                // Only include items that have NOT been started
                if (item.getCompletionPercentage() == 0f) {
                    notStartedItems.add(item);
                }

            } catch (Exception e) {
                Gdx.app.error(TAG, "Error loading " + item.getDisplayName() + ": " + e.getMessage(), e);
                failedCount++;
            }
        }

        // Replace pixelArtItems with only not-started items
        pixelArtItems.clear();
        pixelArtItems.addAll(notStartedItems);

        Gdx.app.log(TAG, "=== Pixel Art Loading Complete ===");
        Gdx.app.log(TAG, "  Newly loaded from disk: " + loadedCount);
        Gdx.app.log(TAG, "  Loaded from cache: " + cachedCount);
        Gdx.app.log(TAG, "  Skipped (has progress): " + skippedCount);
        Gdx.app.log(TAG, "  Failed: " + failedCount);
        Gdx.app.log(TAG, "  Not Started (shown in Library): " + pixelArtItems.size);
        Gdx.app.log(TAG, "Cache: " + PixelArtDataCache.INSTANCE.getStats());
    }

    /**
     * Refresh library items - optimized version
     * Only checks progress, doesn't reload data
     */
    private void refreshLibraryItems() {
        Gdx.app.log(TAG, "=== Refreshing Library (Smart Check) ===");

        // Get progress map once
        Map<String, Float> currentProgress = ProgressManager.INSTANCE.getAllProgress();

        Array<PixelArtItem> itemsToRemove = new Array<>();
        int removedCount = 0;

        for (PixelArtItem item : pixelArtItems) {
            // Check if item now has progress (was started)
            Float diskProgress = currentProgress.get(item.getId());

            if (diskProgress != null && diskProgress > 0f) {
                Gdx.app.log(TAG, "✗ STARTED: " + item.getDisplayName() +
                    " (" + String.format("%.1f", diskProgress * 100) + "%) - removing from library");

                itemsToRemove.add(item);

                // Dispose cached preview texture
                Texture oldTexture = previewTextureCache.get(item.getId());
                if (oldTexture != null) {
                    oldTexture.dispose();
                    previewTextureCache.remove(item.getId());
                }

                removedCount++;
            }
        }

        // Remove started items from the list
        for (PixelArtItem item : itemsToRemove) {
            pixelArtItems.removeValue(item, true);
        }

        Gdx.app.log(TAG, "=== Library Refresh Complete ===");
        Gdx.app.log(TAG, "  Items removed (started): " + removedCount);
        Gdx.app.log(TAG, "  Items remaining (not started): " + pixelArtItems.size);
    }

    // ==================== PREVIEW GENERATION ====================

    /**
     * Get cached preview texture or generate a new one if needed
     */
    private Texture getOrGeneratePreviewTexture(PixelArtItem item, int maxSize) {
        // Check cache first
        Texture cachedTexture = previewTextureCache.get(item.getId());
        if (cachedTexture != null) {
            return cachedTexture;
        }

        // Generate new texture
        Texture newTexture = generatePreviewTexture(item, maxSize);
        if (newTexture != null) {
            previewTextureCache.put(item.getId(), newTexture);
        }

        return newTexture;
    }

    /**
     * Generate a texture showing the pixel art preview in grayscale (not started)
     */
    private Texture generatePreviewTexture(PixelArtItem item, int maxSize) {
        if (!item.isLoaded()) return null;

        try {
            // Calculate pixel size to fit within preview area
            float pixelSize = Math.min(
                (float)maxSize / item.getPixelArtData().width,
                (float)maxSize / item.getPixelArtData().height
            );

            // Create pixmap for the preview
            Pixmap pixmap = new Pixmap(maxSize, maxSize, Pixmap.Format.RGBA8888);

            // Fill with transparent background
            pixmap.setColor(0, 0, 0, 0);
            pixmap.fill();

            // Center the preview
            float totalWidth = item.getPixelArtData().width * pixelSize;
            float totalHeight = item.getPixelArtData().height * pixelSize;
            int offsetX = (int)((maxSize - totalWidth) / 2f);
            int offsetY = (int)((maxSize - totalHeight) / 2f);

            // Draw all pixels in grayscale (showing the full outline)
            for (int y = 0; y < item.getPixelArtData().height; y++) {
                for (int x = 0; x < item.getPixelArtData().width; x++) {
                    int colorIndex = item.getPixelArtData().pixelData[y][x];

                    // Skip pixels that shouldn't be colored (colorId = 0)
                    if (colorIndex <= 0) continue;

                    int pixelX = offsetX + (int)(x * pixelSize);
                    int pixelY = offsetY + (int)(y * pixelSize);

                    // Show grayscale for all pixels (nothing colored yet)
                    if (colorIndex > 0 && colorIndex < item.getPaletteColors().length) {
                        Color targetColor = item.getPaletteColors()[colorIndex];
                        if (targetColor != null) {
                            // Calculate grayscale using luminance formula
                            float luminance = 0.299f * targetColor.r + 0.587f * targetColor.g + 0.114f * targetColor.b;
                            Color drawColor = new Color(luminance, luminance, luminance, 1.0f);

                            // Draw the pixel
                            pixmap.setColor(drawColor);
                            pixmap.fillRectangle(pixelX, pixelY, (int)Math.ceil(pixelSize), (int)Math.ceil(pixelSize));
                        }
                    }
                }
            }

            Texture texture = new Texture(pixmap);
            pixmap.dispose();

            return texture;

        } catch (Exception e) {
            Gdx.app.error(TAG, "Error generating preview for " + item.getDisplayName(), e);
            return null;
        }
    }
}
