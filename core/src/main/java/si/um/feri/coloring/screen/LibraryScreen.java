package si.um.feri.coloring.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ObjectMap;
import com.badlogic.gdx.utils.ScreenUtils;

import si.um.feri.coloring.util.UiScale;
import si.um.feri.coloring.ColoringGame;
import si.um.feri.coloring.assets.AssetDescriptors;
import si.um.feri.coloring.common.ProgressManager;
import si.um.feri.coloring.model.PixelArtItem;
import si.um.feri.coloring.ui.ScreenTitle;
import si.um.feri.coloring.ui.Card;
import si.um.feri.coloring.ui.DifficultyTag;
import si.um.feri.coloring.ui.PaperBackground;
import si.um.feri.coloring.ui.PixelButton;
import si.um.feri.coloring.ui.PressEffect;
import si.um.feri.coloring.ui.Theme;
import si.um.feri.coloring.ui.navigation.BottomNavBar;
import si.um.feri.coloring.util.PixelArtDataCache;
import si.um.feri.coloring.util.PixelArtGenerator;
import si.um.feri.coloring.util.PixelArtLoader;

import java.util.Map;

public class LibraryScreen extends ScreenAdapter {

    private static final String TAG = LibraryScreen.class.getSimpleName();

    // ==================== SIZE CONSTANTS ====================
    private static final float HORIZONTAL_PAD_MULTIPLIER = 0.04f;
    private static final float VERTICAL_UNIT_MULTIPLIER = 0.015f;
    private static final float CONTAINER_TOP_PAD = 3f;
    private static final float SECTION_PAD = 2f;

    private static final int ITEMS_PER_ROW = 2;
    private static final float CARD_GAP = 32f;
    private static final float CARD_PADDING = 20f;
    private static final float PREVIEW_SIZE = 480f;
    private static final float SECTION_GAP = 56f;

    // Pictures are grouped by the size of their grid
    private static final int[] GROUP_GRID_SIZES = {32, 64, 128};
    private static final int[] GROUP_DIFFICULTIES = {DifficultyTag.EASY, DifficultyTag.MEDIUM, DifficultyTag.HARD};

    // ==================== TEXTURES ====================
    private ObjectMap<String, Texture> previewTextureCache; // Cache by ID

    // ==================== OTHER RESOURCES ====================
    private final ColoringGame game;
    private final Stage stage;
    private final AssetManager assetManager;
    private final TextureAtlas gameplayAtlas;

    // Pixel art items
    private Array<PixelArtItem> pixelArtItems;
    private boolean pixelArtInitialized = false;

    public LibraryScreen(ColoringGame game) {
        this.game = game;
        assetManager = game.getAssetManager();
        stage = new Stage(game.getViewport(), game.getBatch());
        gameplayAtlas = assetManager.get(AssetDescriptors.GAMEPLAY);

        pixelArtItems = new Array<>();
        previewTextureCache = new ObjectMap<>();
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

        // buildUI clears the stage, so the fade has to start after it
        stage.getRoot().getColor().a = 0f;
        stage.getRoot().addAction(Actions.fadeIn(0.25f));
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(Theme.PAPER);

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

        float cardWidth = (screenW - horizontalPad * 2 - CARD_GAP * (ITEMS_PER_ROW - 1)) / ITEMS_PER_ROW;
        Table content = createContentTable(cardWidth, verticalUnit);
        ScrollPane scrollPane = createScrollPane(content);
        Table container = createScrollContainer(scrollPane, horizontalPad, verticalUnit);

        stage.addActor(new PaperBackground());
        stage.addActor(container);
    }

    // ==================== CONTENT ====================

    private Table createContentTable(float cardWidth, float verticalUnit) {
        Table content = new Table();
        content.top();
        content.defaults().expandX().fillX();

        String subtitle = pixelArtItems.size == 1 ? "1 picture to color" : pixelArtItems.size + " pictures to color";
        if (pixelArtItems.size == 0) {
            subtitle = "You've started every picture";
        }
        ScreenTitle title = new ScreenTitle("Library", subtitle,
            assetManager.get(AssetDescriptors.BOLD72), assetManager.get(AssetDescriptors.TEXT32));
        content.add(title).padBottom(verticalUnit * SECTION_PAD).row();

        if (pixelArtItems.size == 0) {
            content.add(createEmptyState()).row();
            return content;
        }

        int cardIndex = 0;
        for (int group = 0; group < GROUP_GRID_SIZES.length; group++) {
            Array<PixelArtItem> items = getItemsInGroup(group);
            if (items.size == 0) {
                continue;
            }

            content.add(createSectionTitle(GROUP_DIFFICULTIES[group], GROUP_GRID_SIZES[group])).padBottom(20).row();
            content.add(createGridTable(items, cardWidth, cardIndex)).padBottom(SECTION_GAP - CARD_GAP).row();
            cardIndex += items.size;
        }

        return content;
    }

    /** Pictures whose grid is at most the group's size, but bigger than the group before. */
    private Array<PixelArtItem> getItemsInGroup(int group) {
        int maxSize = GROUP_GRID_SIZES[group];
        int minSize = group == 0 ? 0 : GROUP_GRID_SIZES[group - 1];
        boolean lastGroup = group == GROUP_GRID_SIZES.length - 1;

        Array<PixelArtItem> items = new Array<>();
        for (PixelArtItem item : pixelArtItems) {
            int size = item.isLoaded() ? item.getPixelArtData().width : 0;
            if (size > minSize && (size <= maxSize || lastGroup)) {
                items.add(item);
            }
        }
        return items;
    }

    private Table createSectionTitle(int difficulty, int gridSize) {
        Table title = new Table();
        title.add(new DifficultyTag(difficulty, assetManager.get(AssetDescriptors.BOLD32))).expandX().left();
        title.add(new Label(gridSize + "x" + gridSize,
            new Label.LabelStyle(assetManager.get(AssetDescriptors.FONT32), Theme.INK_SOFT))).right();
        return title;
    }

    private Table createEmptyState() {
        Card empty = new Card();
        empty.pad(64, 40, 64, 40);
        empty.popIn(0.05f);

        Label title = new Label("Every picture is in your Gallery",
            new Label.LabelStyle(assetManager.get(AssetDescriptors.BOLD44), Theme.INK));
        title.setWrap(true);
        title.setAlignment(Align.center);
        empty.add(title).width(700).row();

        PixelButton openGallery = PixelButton.primary("Open Gallery", assetManager.get(AssetDescriptors.BOLD44));
        openGallery.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                game.setScreen(game.getGalleryScreen());
            }
        });
        empty.add(openGallery).padTop(48);

        return empty;
    }

    private Table createGridTable(Array<PixelArtItem> items, float cardWidth, int firstCardIndex) {
        Table gridTable = new Table();
        gridTable.top().left();
        gridTable.defaults().width(cardWidth).top().padBottom(CARD_GAP);

        for (int i = 0; i < items.size; i++) {
            if (i % ITEMS_PER_ROW == 0 && i > 0) {
                gridTable.row();
            }

            Card itemCell = createItemCell(items.get(i), cardWidth);
            itemCell.popIn((firstCardIndex + i) * 0.05f);
            if (i % ITEMS_PER_ROW != 0) {
                gridTable.add(itemCell).padLeft(CARD_GAP);
            } else {
                gridTable.add(itemCell);
            }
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
        container.padTop(verticalUnit * CONTAINER_TOP_PAD + UiScale.safeTop(game.getViewport()));
        container.padLeft(horizontalPad);
        container.padRight(horizontalPad);
        container.add(scrollPane).expand().fill();
        return container;
    }

    // ==================== ITEM CELL ====================

    private Card createItemCell(PixelArtItem item, float cardWidth) {
        Card card = new Card();
        card.pad(CARD_PADDING);

        float imageSize = cardWidth - CARD_PADDING * 2;
        card.add(createPreviewImage(item)).size(imageSize).row();

        Label nameLabel = new Label(item.getDisplayName(),
            new Label.LabelStyle(assetManager.get(AssetDescriptors.BOLD44), Theme.INK));
        card.add(nameLabel).left().padTop(16).row();

        Table infoRow = new Table();
        infoRow.left();
        if (item.isLoaded()) {
            // Index 0 of the palette is the empty background, not a color to paint
            int colorCount = item.getPaletteColors().length - 1;
            infoRow.add(new Label(String.valueOf(colorCount),
                new Label.LabelStyle(assetManager.get(AssetDescriptors.FONT48), Theme.LILAC_DEEP)));
            infoRow.add(new Label("colors",
                new Label.LabelStyle(assetManager.get(AssetDescriptors.TEXT32), Theme.INK_SOFT))).padLeft(10);
        }
        card.add(infoRow).expandX().fillX().padTop(8);

        card.addListener(new PressEffect());
        card.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                handleItemClick(item);
            }
        });

        return card;
    }

    /** Preview that only generates its texture once it scrolls into view. */
    private Image createPreviewImage(final PixelArtItem item) {
        return new Image() {
            private boolean textureLoaded = false;

            @Override
            public void act(float delta) {
                super.act(delta);

                if (!textureLoaded && isVisible() && getStage() != null) {
                    float y = localToStageCoordinates(new Vector2()).y;
                    if (y + getHeight() > 0 && y < getStage().getHeight()) {
                        loadTexture();
                    }
                }
            }

            private void loadTexture() {
                Texture texture = getOrGeneratePreviewTexture(item, (int) PREVIEW_SIZE);
                if (texture != null) {
                    setDrawable(new TextureRegionDrawable(new TextureRegion(texture)));
                    textureLoaded = true;
                }
            }
        };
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
