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
import si.um.feri.coloring.util.PixelArtLoader;

public class GalleryScreen extends ScreenAdapter {

    private static final String TAG = GalleryScreen.class.getSimpleName();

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
    private ObjectMap<String, Float> lastKnownProgress; // Track progress to detect changes

    // ==================== OTHER RESOURCES ====================
    private final ColoringGame game;
    private final Stage stage;
    private final AssetManager assetManager;
    private final TextureAtlas gameplayAtlas;
    private final Skin skin;

    // Pixel art items
    private Array<PixelArtItem> pixelArtItems;
    private Array<PixelArtItem> allPixelArtItems; // Keep reference to ALL items for checking new starts
    private boolean pixelArtInitialized = false;

    public GalleryScreen(ColoringGame game) {
        this.game = game;
        assetManager = game.getAssetManager();
        stage = new Stage(game.getViewport(), game.getBatch());
        gameplayAtlas = assetManager.get(AssetDescriptors.GAMEPLAY);
        skin = assetManager.get(AssetDescriptors.SKIN);

        pixelArtItems = new Array<>();
        allPixelArtItems = new Array<>();
        previewTextureCache = new ObjectMap<>();
        lastKnownProgress = new ObjectMap<>();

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
        game.getNavBar().setTab(BottomNavBar.Tab.GALLERY);

        setInput();

        // Initialize items only on first show
        if (!pixelArtInitialized) {
            Gdx.app.log(TAG, "First time initialization - loading all pixel art");
            initializePixelArtItems();
            loadAllPixelArt();
            pixelArtInitialized = true;
        } else {
            Gdx.app.log(TAG, "Refreshing gallery - checking for updates and new items");
            refreshPixelArtProgress();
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
        lastKnownProgress.clear();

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

        // Gallery container with all images
        content.add(createGalleryContainer(verticalUnit)).fillX().expand().top();

        return content;
    }

    private Table createGalleryContainer(float verticalUnit) {
        Table container = new Table();
        container.setBackground(new TextureRegionDrawable(new TextureRegion(containerBackgroundTexture)));

        // Title
        BitmapFont titleFont = assetManager.get(AssetDescriptors.FONT64);
        Label.LabelStyle titleStyle = new Label.LabelStyle(titleFont, COLOR_TEXT_PRIMARY);
        Label title = new Label("Gallery", titleStyle);

        container.add(title).padTop(verticalUnit * SECTION_PAD).padBottom(verticalUnit * SECTION_PAD);
        container.row();

        // Grid of pixel art items
        Table gridTable = createGridTable(verticalUnit);
        container.add(gridTable).fillX().padBottom(verticalUnit * SECTION_PAD);

        return container;
    }

    private Table createGridTable(float verticalUnit) {
        Table gridTable = new Table();
        gridTable.defaults().pad(ITEM_PADDING);

        // Add pixel art items in a grid
        int itemCount = 0;
        for (PixelArtItem item : pixelArtItems) {
            if (itemCount % ITEMS_PER_ROW == 0 && itemCount > 0) {
                gridTable.row();
            }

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

        // Get or generate preview texture
        Texture previewTexture = getOrGeneratePreviewTexture(item, (int)PREVIEW_SIZE);
        if (previewTexture != null) {
            Image previewImage = new Image(previewTexture);
            cell.add(previewImage).size(PREVIEW_SIZE, PREVIEW_SIZE).row();
        } else {
            // Fallback: empty space if texture generation failed
            Table placeholder = new Table();
            placeholder.setSize(PREVIEW_SIZE, PREVIEW_SIZE);
            cell.add(placeholder).size(PREVIEW_SIZE, PREVIEW_SIZE).row();
        }

        // Item name label
        BitmapFont nameFont = assetManager.get(AssetDescriptors.FONT48);
        Label.LabelStyle nameStyle = new Label.LabelStyle(nameFont, COLOR_TEXT_PRIMARY);
        Label nameLabel = new Label(item.getDisplayName(), nameStyle);
        nameLabel.setAlignment(Align.center);

        // Status label
        String status = "";
        if (item.isLocked()) {
            status = "Locked";
        } else if (item.isCompleted()) {
            status = "Completed";
        } else if (item.isLoaded()) {
            status = String.format("%.0f%%", item.getCompletionPercentage() * 100);
        } else {
            status = "Error";
        }

        BitmapFont statusFont = assetManager.get(AssetDescriptors.FONT32);
        Label.LabelStyle statusStyle = new Label.LabelStyle(statusFont, COLOR_TEXT_SECONDARY);
        Label statusLabel = new Label(status, statusStyle);
        statusLabel.setAlignment(Align.center);

        cell.add(nameLabel).padTop(5).row();
        cell.add(statusLabel).padTop(2);

        // ========== ADD CLICK LISTENER ==========
        cell.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                handleItemClick(item);
            }
        });

        return cell;
    }

    // Add this new method to handle clicks
    private void handleItemClick(PixelArtItem item) {
        if (item.isLocked()) {
            Gdx.app.log(TAG, "Item is locked: " + item.getDisplayName());
            // TODO: Show locked dialog
            return;
        }

        if (!item.isLoaded()) {
            Gdx.app.error(TAG, "Item not loaded: " + item.getDisplayName());
            // TODO: Show error dialog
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
        allPixelArtItems.clear();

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

            allPixelArtItems.add(item);

            Gdx.app.log(TAG, "Added item: " + displayName + " (" + regionName + ")");
        }

        // Sort by display name for consistent ordering
        allPixelArtItems.sort((a, b) -> a.getDisplayName().compareTo(b.getDisplayName()));

        Gdx.app.log(TAG, "Initialized " + allPixelArtItems.size + " pixel art items");
    }

    /**
     * Load all pixel art data (only loads items that haven't been loaded yet)
     * Filter to ONLY show items with progress > 0% (started)
     */
    private void loadAllPixelArt() {
        Gdx.app.log(TAG, "=== Loading Pixel Art (Gallery - Started) ===");

        int loadedCount = 0;
        int cachedCount = 0;
        int failedCount = 0;
        Array<PixelArtItem> startedItems = new Array<>();

        for (PixelArtItem item : allPixelArtItems) {
            try {
                // Skip if already loaded
                if (item.isLoaded()) {
                    Gdx.app.log(TAG, "⊙ CACHED: " + item.getDisplayName() + " (already in memory)");
                    cachedCount++;
                } else {
                    Gdx.app.log(TAG, "Loading: " + item.getDisplayName() + " (" + item.getFileName() + ")");

                    // Load pixel art data
                    item.setPixelArtData(PixelArtLoader.loadPixelArtData(item.getFileName()));

                    // Load palette colors
                    item.setPaletteColors(PixelArtLoader.loadPaletteColors(item.getFileName()));

                    if (item.isLoaded()) {
                        Gdx.app.log(TAG, "✓ " + item.getDisplayName() + " loaded successfully");
                        loadedCount++;
                    } else {
                        Gdx.app.error(TAG, "✗ " + item.getDisplayName() + " failed to load");
                        failedCount++;
                        continue;
                    }
                }

                // Load user progress
                ProgressManager.INSTANCE.loadProgress(item);

                // Only include items that have been started (progress > 0%)
                if (item.getCompletionPercentage() > 0f) {
                    startedItems.add(item);
                    // Track initial progress
                    lastKnownProgress.put(item.getId(), item.getCompletionPercentage());
                }

            } catch (Exception e) {
                Gdx.app.error(TAG, "Error loading " + item.getDisplayName() + ": " + e.getMessage(), e);
                failedCount++;
            }
        }

        // Replace pixelArtItems with only started items
        pixelArtItems.clear();
        pixelArtItems.addAll(startedItems);

        Gdx.app.log(TAG, "=== Pixel Art Loading Complete ===");
        Gdx.app.log(TAG, "  Newly loaded: " + loadedCount);
        Gdx.app.log(TAG, "  Cached (in memory): " + cachedCount);
        Gdx.app.log(TAG, "  Failed: " + failedCount);
        Gdx.app.log(TAG, "  Started (shown in Gallery): " + pixelArtItems.size);
    }

    /**
     * Refresh progress for already-loaded items (called on subsequent show() calls)
     * Also checks for newly started items and adds them to the gallery
     */
    private void refreshPixelArtProgress() {
        Gdx.app.log(TAG, "=== Refreshing Progress (Checking Updates & New Items) ===");

        int refreshedCount = 0;
        int unchangedCount = 0;
        int newItemsCount = 0;

        // STEP 1: Check existing items for progress updates
        for (PixelArtItem item : pixelArtItems) {
            if (!item.isLoaded()) continue;

            // Reload progress from disk
            ProgressManager.INSTANCE.loadProgress(item);

            Float oldProgress = lastKnownProgress.get(item.getId());
            float currentProgress = item.getCompletionPercentage();

            // Check if progress changed
            if (oldProgress == null || Math.abs(currentProgress - oldProgress) > 0.001f) {
                Gdx.app.log(TAG, "↻ CHANGED: " + item.getDisplayName() +
                    " (" + (oldProgress != null ? String.format("%.1f", oldProgress * 100) : "0") +
                    "% → " + String.format("%.1f", currentProgress * 100) + "%)");

                // Invalidate cached preview texture
                Texture oldTexture = previewTextureCache.get(item.getId());
                if (oldTexture != null) {
                    oldTexture.dispose();
                    previewTextureCache.remove(item.getId());
                }

                // Update progress tracking
                lastKnownProgress.put(item.getId(), currentProgress);
                refreshedCount++;
            } else {
                unchangedCount++;
            }
        }

        // STEP 2: Check ALL items for newly started ones
        Array<PixelArtItem> newlyStartedItems = new Array<>();

        for (PixelArtItem item : allPixelArtItems) {
            // Skip if already in gallery
            if (pixelArtItems.contains(item, true)) {
                continue;
            }

            // Load or reload progress
            if (!item.isLoaded()) {
                try {
                    item.setPixelArtData(PixelArtLoader.loadPixelArtData(item.getFileName()));
                    item.setPaletteColors(PixelArtLoader.loadPaletteColors(item.getFileName()));
                } catch (Exception e) {
                    Gdx.app.error(TAG, "Error loading " + item.getDisplayName() + ": " + e.getMessage());
                    continue;
                }
            }

            ProgressManager.INSTANCE.loadProgress(item);

            // If item was just started (progress > 0%), add it to gallery
            if (item.getCompletionPercentage() > 0f) {
                Gdx.app.log(TAG, "★ NEW: " + item.getDisplayName() +
                    " (" + String.format("%.1f", item.getCompletionPercentage() * 100) + "%) - adding to gallery");

                newlyStartedItems.add(item);
                lastKnownProgress.put(item.getId(), item.getCompletionPercentage());
                newItemsCount++;
            }
        }

        // Add newly started items to gallery
        if (newlyStartedItems.size > 0) {
            pixelArtItems.addAll(newlyStartedItems);
            // Re-sort to maintain consistent ordering
            pixelArtItems.sort((a, b) -> a.getDisplayName().compareTo(b.getDisplayName()));
        }

        Gdx.app.log(TAG, "=== Progress Refresh Complete ===");
        Gdx.app.log(TAG, "  Changed (regenerated): " + refreshedCount);
        Gdx.app.log(TAG, "  Unchanged (cached): " + unchangedCount);
        Gdx.app.log(TAG, "  New items added: " + newItemsCount);
        Gdx.app.log(TAG, "  Total in gallery: " + pixelArtItems.size);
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
     * Generate a texture showing the pixel art preview with user progress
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

            // Draw pixels (flip Y coordinate for correct orientation)
            for (int y = 0; y < item.getPixelArtData().height; y++) {
                for (int x = 0; x < item.getPixelArtData().width; x++) {
                    int colorIndex = item.getPixelArtData().pixelData[y][x];

                    // Skip pixels that shouldn't be colored (colorId = 0)
                    if (colorIndex <= 0) continue;

                    int pixelX = offsetX + (int)(x * pixelSize);
                    // Flip Y: draw from top instead of bottom
                    int pixelY = offsetY + (int)(y * pixelSize);

                    Color drawColor;

                    // Check if user has colored this pixel
                    if (item.isPixelColored(y, x)) {
                        // Show user's color
                        Integer userColorId = item.getPixelColorId(y, x);

                        if (userColorId != null && userColorId > 0 && userColorId < item.getPaletteColors().length) {
                            drawColor = item.getPaletteColors()[userColorId];
                        } else {
                            continue; // Skip invalid colors
                        }
                    } else {
                        // Show grayscale background for uncolored pixels
                        if (colorIndex > 0 && colorIndex < item.getPaletteColors().length) {
                            Color targetColor = item.getPaletteColors()[colorIndex];
                            if (targetColor != null) {
                                // Calculate grayscale using luminance formula
                                float luminance = 0.299f * targetColor.r + 0.587f * targetColor.g + 0.114f * targetColor.b;
                                drawColor = new Color(luminance, luminance, luminance, 1.0f);
                            } else {
                                continue;
                            }
                        } else {
                            continue;
                        }
                    }

                    // Draw the pixel as a filled rectangle
                    pixmap.setColor(drawColor);
                    pixmap.fillRectangle(pixelX, pixelY, (int)Math.ceil(pixelSize), (int)Math.ceil(pixelSize));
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
