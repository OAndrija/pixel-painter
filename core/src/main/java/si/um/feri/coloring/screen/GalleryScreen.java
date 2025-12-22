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
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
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

    // ==================== OTHER RESOURCES ====================
    private final ColoringGame game;
    private final Stage stage;
    private final AssetManager assetManager;
    private final TextureAtlas gameplayAtlas;
    private final Skin skin;

    // Pixel art rendering
    private ShapeRenderer shapeRenderer;
    private Array<PixelArtItem> pixelArtItems;
    private Array<Table> itemCells;
    private boolean pixelArtInitialized = false;

    public GalleryScreen(ColoringGame game) {
        this.game = game;
        assetManager = game.getAssetManager();
        stage = new Stage(game.getViewport(), game.getBatch());
        gameplayAtlas = assetManager.get(AssetDescriptors.GAMEPLAY);
        skin = assetManager.get(AssetDescriptors.SKIN);

        shapeRenderer = new ShapeRenderer();
        shapeRenderer.setAutoShapeType(true);

        pixelArtItems = new Array<>();
        itemCells = new Array<>();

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

        // Always reinitialize to get fresh list of all items
        Gdx.app.log(TAG, "Reloading gallery - reinitializing pixel art...");
        initializePixelArtItems();
        loadAllPixelArt();
        pixelArtInitialized = true;

        buildUI();
    }
    @Override
    public void render(float delta) {
        ScreenUtils.clear(COLOR_BACKGROUND_CLEAR);

        stage.act(delta);
        stage.draw();

        // Draw pixel art previews AFTER the stage
        renderAllPreviews();

        game.getNavStage().act(delta);
        game.getNavStage().draw();
    }

    @Override
    public void dispose() {
        stage.dispose();
        if (shapeRenderer != null) {
            shapeRenderer.dispose();
        }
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
        itemCells.clear();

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

            // Store cell reference for rendering
            itemCells.add(itemCell);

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
            status = "Ready";
        } else {
            status = "Error";
        }

        BitmapFont statusFont = assetManager.get(AssetDescriptors.FONT32);
        Label.LabelStyle statusStyle = new Label.LabelStyle(statusFont, COLOR_TEXT_SECONDARY);
        Label statusLabel = new Label(status, statusStyle);
        statusLabel.setAlignment(Align.center);

        // Add placeholder for preview (actual rendering happens in renderAllPreviews)
        Table previewArea = new Table();
        previewArea.setSize(PREVIEW_SIZE, PREVIEW_SIZE);

        cell.add(previewArea).size(PREVIEW_SIZE, PREVIEW_SIZE).row();
        cell.add(nameLabel).padTop(5).row();
        cell.add(statusLabel).padTop(2);

        // Store the index for rendering
        cell.setUserObject(index);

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
        // ALWAYS reinitialize to pick up fresh progress data
        // Removed the check: if (pixelArtItems.size > 0) return;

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
     * Load all pixel art data (only loads items that haven't been loaded yet)
     * Filter to ONLY show items with progress > 0% (started)
     */
    private void loadAllPixelArt() {
        Gdx.app.log(TAG, "=== Loading Pixel Art (Gallery - Started) ===");

        int loadedCount = 0;
        int cachedCount = 0;
        int failedCount = 0;
        Array<PixelArtItem> startedItems = new Array<>();

        for (PixelArtItem item : pixelArtItems) {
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
    // ==================== RENDERING ====================

    /**
     * Render all pixel art previews using Stage coordinates
     */
    private void renderAllPreviews() {
        shapeRenderer.setProjectionMatrix(stage.getCamera().combined);

        for (int i = 0; i < pixelArtItems.size && i < itemCells.size; i++) {
            PixelArtItem item = pixelArtItems.get(i);
            Table cell = itemCells.get(i);

            if (!item.isLoaded()) continue;

            // Check if cell is visible on screen
            if (!cell.isVisible()) continue;

            // Get the cell's position in stage coordinates
            com.badlogic.gdx.math.Vector2 pos = cell.localToStageCoordinates(new com.badlogic.gdx.math.Vector2(0, 0));

            // Check if the cell is within visible bounds (with some margin)
            float screenHeight = stage.getViewport().getWorldHeight();
            float navBarHeight = game.getNavBar().getHeight();

            // Only render if within screen bounds
            if (pos.y + PREVIEW_SIZE > 0 && pos.y < screenHeight - navBarHeight) {
                shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
                // Render at the cell's position with padding
                renderPreview(item, pos.x + ITEM_PADDING, pos.y + 30, PREVIEW_SIZE);
                shapeRenderer.end();
            }
        }
    }

    /**
     * Render a single pixel art preview showing user progress
     */
    private void renderPreview(PixelArtItem item, float startX, float startY, float maxSize) {
        if (!item.isLoaded()) return;

        // Calculate pixel size to fit within preview area
        float pixelSize = Math.min(
            maxSize / item.getPixelArtData().width,
            maxSize / item.getPixelArtData().height
        );

        // Center the preview
        float totalWidth = item.getPixelArtData().width * pixelSize;
        float totalHeight = item.getPixelArtData().height * pixelSize;
        float offsetX = (maxSize - totalWidth) / 2f;
        float offsetY = (maxSize - totalHeight) / 2f;

        // Draw pixels
        for (int y = 0; y < item.getPixelArtData().height; y++) {
            for (int x = 0; x < item.getPixelArtData().width; x++) {
                int colorIndex = item.getPixelArtData().pixelData[y][x];

                // Skip pixels that shouldn't be colored (colorId = 0)
                if (colorIndex <= 0) continue;

                float pixelX = startX + offsetX + (x * pixelSize);
                float pixelY = startY + offsetY + ((item.getPixelArtData().height - 1 - y) * pixelSize);

                // Check if user has colored this pixel
                if (item.isPixelColored(y, x)) {
                    // Show user's color
                    Integer userColorId = item.getPixelColorId(y, x);

                    if (userColorId != null && userColorId > 0 && userColorId < item.getPaletteColors().length) {
                        Color color = item.getPaletteColors()[userColorId];
                        if (color != null) {
                            shapeRenderer.setColor(color);
                            shapeRenderer.rect(pixelX, pixelY, pixelSize, pixelSize);
                        }
                    }
                } else {
                    // Show grayscale background for uncolored pixels
                    if (colorIndex > 0 && colorIndex < item.getPaletteColors().length) {
                        Color targetColor = item.getPaletteColors()[colorIndex];
                        if (targetColor != null) {
                            // Calculate grayscale using luminance formula (same as Cell class)
                            float luminance = 0.299f * targetColor.r + 0.587f * targetColor.g + 0.114f * targetColor.b;
                            shapeRenderer.setColor(luminance, luminance, luminance, 1.0f);
                            shapeRenderer.rect(pixelX, pixelY, pixelSize, pixelSize);
                        }
                    }
                }
            }
        }
    }
}
