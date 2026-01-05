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

import java.util.Map;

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
    private final ObjectMap<String, Texture> previewTextureCache;
    private final ObjectMap<String, Float> lastKnownProgress;

    // ==================== OTHER RESOURCES ====================
    private final ColoringGame game;
    private final Stage stage;
    private final AssetManager assetManager;
    private final TextureAtlas gameplayAtlas;

    // Pixel art items
    private final Array<PixelArtItem> pixelArtItems;
    private final Array<PixelArtItem> allPixelArtItems;
    private boolean pixelArtInitialized = false;

    // ==================== UI CACHING ====================
    private boolean uiBuilt = false;
    private final ObjectMap<String, Table> itemCellCache; // Cache item cells by ID
    private final ObjectMap<String, Label> statusLabelCache; // Cache status labels for updates

    public GalleryScreen(ColoringGame game) {
        this.game = game;
        assetManager = game.getAssetManager();
        stage = new Stage(game.getViewport(), game.getBatch());
        gameplayAtlas = assetManager.get(AssetDescriptors.GAMEPLAY);

        pixelArtItems = new Array<>();
        allPixelArtItems = new Array<>();
        previewTextureCache = new ObjectMap<>();
        lastKnownProgress = new ObjectMap<>();
        itemCellCache = new ObjectMap<>();
        statusLabelCache = new ObjectMap<>();

        createTextures();
    }

    // ==================== TEXTURE CREATION ====================

    private void createTextures() {
        containerBackgroundTexture = createSolidColorTexture();
    }

    private Texture createSolidColorTexture() {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(COLOR_WHITE);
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
            buildUI(); // Build UI for first time
            uiBuilt = true;
        } else {
            Gdx.app.log(TAG, "Refreshing gallery - checking for updates and new items");
            boolean hasChanges = refreshPixelArtProgress();

            // Only rebuild UI if there were actual changes
            if (hasChanges) {
                Gdx.app.log(TAG, "Changes detected - rebuilding UI");
                buildUI();
            } else {
                Gdx.app.log(TAG, "No changes - reusing cached UI");
                // Just update status labels without rebuilding everything
                updateStatusLabels();
            }
        }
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
        itemCellCache.clear();
        statusLabelCache.clear();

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
        itemCellCache.clear(); // Clear cell cache when rebuilding
        statusLabelCache.clear();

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

    /**
     * Update only status labels without rebuilding entire UI
     * Much faster than full rebuild
     */
    private void updateStatusLabels() {
        for (PixelArtItem item : pixelArtItems) {
            Label statusLabel = statusLabelCache.get(item.getId());
            if (statusLabel != null) {
                String status = getItemStatus(item);
                statusLabel.setText(status);
            }
        }
    }

    /**
     * Get status text for an item (extracted to avoid duplication)
     */
    private String getItemStatus(PixelArtItem item) {
        if (item.isLocked()) {
            return "Locked";
        } else if (item.isCompleted()) {
            return "Completed";
        } else if (item.isLoaded()) {
            return String.format("%.0f%%", item.getCompletionPercentage() * 100);
        } else {
            return "Error";
        }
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

        // Check if empty
        if (pixelArtItems.size == 0) {
            BitmapFont emptyFont = assetManager.get(AssetDescriptors.FONT48);
            Label.LabelStyle emptyStyle = new Label.LabelStyle(emptyFont, COLOR_TEXT_SECONDARY);
            Label emptyLabel = new Label("No artworks in progress\nStart coloring from the Library!", emptyStyle);
            emptyLabel.setAlignment(Align.center);

            container.add(emptyLabel).padTop(verticalUnit * 8).padBottom(verticalUnit * 8);
        } else {
            // Grid of pixel art items
            Table gridTable = createGridTable(verticalUnit);
            container.add(gridTable).fillX().padBottom(verticalUnit * SECTION_PAD);
        }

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

    private Table createItemCell(PixelArtItem item, int index, float verticalUnit) {
        Table cell = new Table();

        // Create container for image and checkmark overlay
        Table imageContainer = new Table();

        // Create lazy-loading image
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
        imageContainer.add(previewImage).size(PREVIEW_SIZE, PREVIEW_SIZE);

        // Add checkmark overlay if completed
        if (item.isCompleted()) {
            Image checkmark = createCheckmarkImage();
            imageContainer.addActor(checkmark);
            checkmark.setPosition(10, 10); // Bottom-left with 10px padding
        }

        cell.add(imageContainer).size(PREVIEW_SIZE, PREVIEW_SIZE).row();

        // Rest of your existing code...
        String status = getItemStatus(item);
        BitmapFont statusFont = assetManager.get(AssetDescriptors.FONT32);
        Label.LabelStyle statusStyle = new Label.LabelStyle(statusFont, COLOR_TEXT_SECONDARY);
        Label statusLabel = new Label(status, statusStyle);
        statusLabel.setAlignment(Align.center);

        statusLabelCache.put(item.getId(), statusLabel);

        // Add progress bar for items that are not completed
        if (!item.isCompleted() && item.getCompletionPercentage() > 0) {
            Table progressContainer = createProgressBar(item);
            cell.add(progressContainer).padTop(5).row();
        }

        cell.add(statusLabel).padTop(2);

        cell.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                handleItemClick(item);
            }
        });

        return cell;
    }

    /**
     * Create a visual progress bar for an item
     */
    private Table createProgressBar(PixelArtItem item) {
        Table progressContainer = new Table();

        float barWidth = PREVIEW_SIZE * 0.8f;
        float barHeight = 8f;

        // Background bar (gray)
        Pixmap bgPixmap = new Pixmap((int)barWidth, (int)barHeight, Pixmap.Format.RGBA8888);
        bgPixmap.setColor(0.85f, 0.85f, 0.85f, 1f);
        bgPixmap.fill();
        Texture bgTexture = new Texture(bgPixmap);
        bgPixmap.dispose();

        // Progress fill (green)
        float fillWidth = Math.max(1, barWidth * item.getCompletionPercentage()); // At least 1px
        Pixmap fillPixmap = new Pixmap((int)fillWidth, (int)barHeight, Pixmap.Format.RGBA8888);
        fillPixmap.setColor(0.3f, 0.7f, 0.4f, 1f); // Nice green color
        fillPixmap.fill();
        Texture fillTexture = new Texture(fillPixmap);
        fillPixmap.dispose();

        // Stack background and fill
        Image bgImage = new Image(bgTexture);
        Image fillImage = new Image(fillTexture);

        Table barContainer = new Table();
        barContainer.add(bgImage).size(barWidth, barHeight);
        barContainer.row();
        barContainer.add(fillImage).size(fillWidth, barHeight).left().top();
        barContainer.pack();

        progressContainer.add(barContainer);

        return progressContainer;
    }

    /**
     * Create a checkmark image with green fill and black outline
     */
    private Image createCheckmarkImage() {
        int size = 128; // Doubled size: 128 pixels

        Pixmap pixmap = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        pixmap.setColor(0, 0, 0, 0);
        pixmap.fill();

        // Define checkmark path (scaled 2x from original coordinates)
        // Short stroke (bottom-left to middle)
        int[] shortStroke = {
            24, 64,  // Start
            30, 70,
            36, 76,
            42, 82,
            48, 88,
            54, 94   // End at middle junction
        };

        // Long stroke (middle to top-right)
        int[] longStroke = {
            54, 94,  // Start at middle junction
            60, 88,
            72, 76,
            84, 64,
            96, 52,
            108, 40,
            114, 34  // End at top-right
        };

        // Draw black outline (thick)
        pixmap.setColor(Color.BLACK);
        int outlineThickness = 10;

        // Draw short stroke outline
        for (int i = 0; i < shortStroke.length - 2; i += 2) {
            drawThickLine(pixmap,
                shortStroke[i], shortStroke[i+1],
                shortStroke[i+2], shortStroke[i+3],
                outlineThickness);
        }

        // Draw long stroke outline
        for (int i = 0; i < longStroke.length - 2; i += 2) {
            drawThickLine(pixmap,
                longStroke[i], longStroke[i+1],
                longStroke[i+2], longStroke[i+3],
                outlineThickness);
        }

        // Draw green fill (slightly thinner to show black outline)
        pixmap.setColor(0.2f, 0.8f, 0.3f, 1.0f); // Bright green
        int fillThickness = 6;

        // Draw short stroke fill
        for (int i = 0; i < shortStroke.length - 2; i += 2) {
            drawThickLine(pixmap,
                shortStroke[i], shortStroke[i+1],
                shortStroke[i+2], shortStroke[i+3],
                fillThickness);
        }

        // Draw long stroke fill
        for (int i = 0; i < longStroke.length - 2; i += 2) {
            drawThickLine(pixmap,
                longStroke[i], longStroke[i+1],
                longStroke[i+2], longStroke[i+3],
                fillThickness);
        }

        Texture texture = new Texture(pixmap);
        pixmap.dispose();

        return new Image(texture);
    }

    /**
     * Draw a thick line using Bresenham's algorithm with thickness
     */
    private void drawThickLine(Pixmap pixmap, int x0, int y0, int x1, int y1, int thickness) {
        int dx = Math.abs(x1 - x0);
        int dy = Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;
        int err = dx - dy;

        while (true) {
            // Draw thick point
            for (int ty = -thickness/2; ty <= thickness/2; ty++) {
                for (int tx = -thickness/2; tx <= thickness/2; tx++) {
                    int px = x0 + tx;
                    int py = y0 + ty;
                    if (px >= 0 && px < pixmap.getWidth() && py >= 0 && py < pixmap.getHeight()) {
                        pixmap.drawPixel(px, py);
                    }
                }
            }

            if (x0 == x1 && y0 == y1) break;

            int e2 = 2 * err;
            if (e2 > -dy) {
                err -= dy;
                x0 += sx;
            }
            if (e2 < dx) {
                err += dx;
                y0 += sy;
            }
        }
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
        game.setScreen(new GameScreen(game, item));
    }

    // ==================== PIXEL ART LOADING ====================

    private void initializePixelArtItems() {
        allPixelArtItems.clear();

        Array<String> presetNames = si.um.feri.coloring.util.AtlasHelper.getRegionNamesWithPrefix(
            gameplayAtlas,
            "image_preset_"
        );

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

        allPixelArtItems.sort((a, b) -> a.getDisplayName().compareTo(b.getDisplayName()));
        Gdx.app.log(TAG, "Initialized " + allPixelArtItems.size + " pixel art items");
    }

    /**
     * Load all pixel art data - now uses shared cache!
     * Filter to ONLY show items with progress > 0% (started)
     * Sort by last modified (most recent first)
     */
    private void loadAllPixelArt() {
        Gdx.app.log(TAG, "=== Loading Pixel Art (Gallery - Started) ===");

        int loadedCount = 0;
        int cachedCount = 0;
        int failedCount = 0;
        Array<PixelArtItem> startedItems = new Array<>();

        // Get progress map with timestamps
        Map<String, ProgressManager.ProgressInfo> allProgress =
            ProgressManager.INSTANCE.getAllProgressWithTimestamps();

        for (PixelArtItem item : allPixelArtItems) {
            try {
                // Skip items with no progress
                ProgressManager.ProgressInfo progressInfo = allProgress.get(item.getId());
                if (progressInfo == null || progressInfo.completionPercentage <= 0f) {
                    continue;
                }

                // Load data (same as before)
                if (item.isLoaded()) {
                    Gdx.app.log(TAG, "⊙ ALREADY LOADED: " + item.getDisplayName());
                    cachedCount++;
                } else {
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

                // Load user progress
                ProgressManager.INSTANCE.loadProgress(item);

                // Add to started items
                startedItems.add(item);
                lastKnownProgress.put(item.getId(), item.getCompletionPercentage());

            } catch (Exception e) {
                Gdx.app.error(TAG, "Error loading " + item.getDisplayName() + ": " + e.getMessage(), e);
                failedCount++;
            }
        }

        // Sort by last modified (most recent first)
        startedItems.sort((a, b) -> {
            ProgressManager.ProgressInfo infoA = allProgress.get(a.getId());
            ProgressManager.ProgressInfo infoB = allProgress.get(b.getId());

            long timeA = infoA != null ? infoA.lastModified : 0;
            long timeB = infoB != null ? infoB.lastModified : 0;

            // Descending order (most recent first)
            return Long.compare(timeB, timeA);
        });

        pixelArtItems.clear();
        pixelArtItems.addAll(startedItems);

        Gdx.app.log(TAG, "=== Pixel Art Loading Complete ===");
        Gdx.app.log(TAG, "  Newly loaded from disk: " + loadedCount);
        Gdx.app.log(TAG, "  Loaded from cache: " + cachedCount);
        Gdx.app.log(TAG, "  Failed: " + failedCount);
        Gdx.app.log(TAG, "  Started (shown in Gallery, sorted by last modified): " + pixelArtItems.size);
        Gdx.app.log(TAG, "Cache: " + PixelArtDataCache.INSTANCE.getStats());
    }

    /**
     * Optimized refresh - returns true if changes were detected
     */
    private boolean refreshPixelArtProgress() {
        Gdx.app.log(TAG, "=== Refreshing Progress (Smart Check) ===");

        int refreshedCount = 0;
        int unchangedCount = 0;
        int newItemsCount = 0;
        boolean needsResort = false; // Track if we need to re-sort

        // Get current progress with timestamps
        Map<String, ProgressManager.ProgressInfo> currentProgress =
            ProgressManager.INSTANCE.getAllProgressWithTimestamps();

        // Check existing items - only reload if progress changed
        for (PixelArtItem item : pixelArtItems) {
            if (!item.isLoaded()) continue;

            ProgressManager.ProgressInfo diskInfo = currentProgress.get(item.getId());
            Float memoryProgress = lastKnownProgress.get(item.getId());

            if (diskInfo != null && memoryProgress != null &&
                Math.abs(diskInfo.completionPercentage - memoryProgress) > 0.001f) {

                Gdx.app.log(TAG, "↻ CHANGED: " + item.getDisplayName() +
                    " (" + String.format("%.1f", memoryProgress * 100) +
                    "% → " + String.format("%.1f", diskInfo.completionPercentage * 100) + "%)");

                ProgressManager.INSTANCE.loadProgress(item);

                // Invalidate cached preview texture
                Texture oldTexture = previewTextureCache.get(item.getId());
                if (oldTexture != null) {
                    oldTexture.dispose();
                    previewTextureCache.remove(item.getId());
                }

                lastKnownProgress.put(item.getId(), item.getCompletionPercentage());
                refreshedCount++;
                needsResort = true; // Progress change means timestamp changed
            } else {
                unchangedCount++;
            }
        }

        // Check for newly started items
        Array<PixelArtItem> newlyStartedItems = new Array<>();

        for (PixelArtItem item : allPixelArtItems) {
            if (pixelArtItems.contains(item, true)) {
                continue;
            }

            ProgressManager.ProgressInfo diskInfo = currentProgress.get(item.getId());

            if (diskInfo != null && diskInfo.completionPercentage > 0f) {
                Gdx.app.log(TAG, "★ NEW: " + item.getDisplayName() +
                    " (" + String.format("%.1f", diskInfo.completionPercentage * 100) + "%) - adding to gallery");

                if (!item.isLoaded()) {
                    try {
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
                        } else {
                            Gdx.app.error(TAG, "Error loading " + item.getDisplayName());
                            continue;
                        }
                    } catch (Exception e) {
                        Gdx.app.error(TAG, "Error loading " + item.getDisplayName() + ": " + e.getMessage());
                        continue;
                    }
                }

                ProgressManager.INSTANCE.loadProgress(item);

                newlyStartedItems.add(item);
                lastKnownProgress.put(item.getId(), item.getCompletionPercentage());
                newItemsCount++;
            }
        }

        // Add new items if any
        if (newlyStartedItems.size > 0) {
            pixelArtItems.addAll(newlyStartedItems);
            needsResort = true;
        }

        // Re-sort by last modified if needed
        if (needsResort) {
            Gdx.app.log(TAG, "Re-sorting gallery by last modified (most recent first)");

            pixelArtItems.sort((a, b) -> {
                ProgressManager.ProgressInfo infoA = currentProgress.get(a.getId());
                ProgressManager.ProgressInfo infoB = currentProgress.get(b.getId());

                long timeA = infoA != null ? infoA.lastModified : 0;
                long timeB = infoB != null ? infoB.lastModified : 0;

                return Long.compare(timeB, timeA); // Most recent first
            });
        }

        Gdx.app.log(TAG, "=== Progress Refresh Complete ===");
        Gdx.app.log(TAG, "  Changed (regenerated): " + refreshedCount);
        Gdx.app.log(TAG, "  Unchanged (cached): " + unchangedCount);
        Gdx.app.log(TAG, "  New items added: " + newItemsCount);
        Gdx.app.log(TAG, "  Re-sorted: " + needsResort);
        Gdx.app.log(TAG, "  Total in gallery: " + pixelArtItems.size);

        // Return true if there were changes that require UI rebuild
        return refreshedCount > 0 || newItemsCount > 0 || needsResort;
    }

    // ==================== PREVIEW GENERATION ====================

    private Texture getOrGeneratePreviewTexture(PixelArtItem item, int maxSize) {
        Texture cachedTexture = previewTextureCache.get(item.getId());
        if (cachedTexture != null) {
            return cachedTexture;
        }

        Texture newTexture = generatePreviewTexture(item, maxSize);
        if (newTexture != null) {
            previewTextureCache.put(item.getId(), newTexture);
        }

        return newTexture;
    }

    private Texture generatePreviewTexture(PixelArtItem item, int maxSize) {
        if (!item.isLoaded()) return null;

        try {
            float pixelSize = Math.min(
                (float)maxSize / item.getPixelArtData().width,
                (float)maxSize / item.getPixelArtData().height
            );

            Pixmap pixmap = new Pixmap(maxSize, maxSize, Pixmap.Format.RGBA8888);
            pixmap.setColor(0, 0, 0, 0);
            pixmap.fill();

            float totalWidth = item.getPixelArtData().width * pixelSize;
            float totalHeight = item.getPixelArtData().height * pixelSize;
            int offsetX = (int)((maxSize - totalWidth) / 2f);
            int offsetY = (int)((maxSize - totalHeight) / 2f);

            for (int y = 0; y < item.getPixelArtData().height; y++) {
                for (int x = 0; x < item.getPixelArtData().width; x++) {
                    int colorIndex = item.getPixelArtData().pixelData[y][x];

                    if (colorIndex <= 0) continue;

                    int pixelX = offsetX + (int)(x * pixelSize);
                    int pixelY = offsetY + (int)(y * pixelSize);

                    Color drawColor;

                    if (item.isPixelColored(y, x)) {
                        Integer userColorId = item.getPixelColorId(y, x);

                        if (userColorId != null && userColorId > 0 && userColorId < item.getPaletteColors().length) {
                            drawColor = item.getPaletteColors()[userColorId];
                        } else {
                            continue;
                        }
                    } else {
                        if (colorIndex > 0 && colorIndex < item.getPaletteColors().length) {
                            Color targetColor = item.getPaletteColors()[colorIndex];
                            if (targetColor != null) {
                                float luminance = 0.299f * targetColor.r + 0.587f * targetColor.g + 0.114f * targetColor.b;
                                drawColor = new Color(luminance, luminance, luminance, 1.0f);
                            } else {
                                continue;
                            }
                        } else {
                            continue;
                        }
                    }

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
