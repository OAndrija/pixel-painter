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
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ObjectMap;
import com.badlogic.gdx.utils.ScreenUtils;

import si.um.feri.coloring.util.UiScale;
import si.um.feri.coloring.ColoringGame;
import si.um.feri.coloring.assets.AssetDescriptors;
import si.um.feri.coloring.assets.RegionNames;
import si.um.feri.coloring.common.ProgressManager;
import si.um.feri.coloring.model.PixelArtItem;
import si.um.feri.coloring.ui.Card;
import si.um.feri.coloring.ui.PaperBackground;
import si.um.feri.coloring.ui.PixelButton;
import si.um.feri.coloring.ui.PressEffect;
import si.um.feri.coloring.ui.ScreenTitle;
import si.um.feri.coloring.ui.Theme;
import si.um.feri.coloring.ui.navigation.BottomNavBar;
import si.um.feri.coloring.util.PixelArtDataCache;
import si.um.feri.coloring.util.PixelArtGenerator;

import java.util.Map;

public class GalleryScreen extends ScreenAdapter {

    private static final String TAG = GalleryScreen.class.getSimpleName();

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

    // ==================== TEXTURES ====================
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

    public GalleryScreen(ColoringGame game) {
        this.game = game;
        assetManager = game.getAssetManager();
        stage = new Stage(game.getViewport(), game.getBatch());
        gameplayAtlas = assetManager.get(AssetDescriptors.GAMEPLAY);

        pixelArtItems = new Array<>();
        allPixelArtItems = new Array<>();
        previewTextureCache = new ObjectMap<>();
        lastKnownProgress = new ObjectMap<>();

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

        // Rebuilding is cheap, the preview textures are cached
        buildUI();
        fadeIn();
    }

    private void fadeIn() {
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
        lastKnownProgress.clear();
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

        float contentWidth = screenW - horizontalPad * 2;
        Table content = createContentTable(contentWidth, verticalUnit);
        ScrollPane scrollPane = createScrollPane(content);
        Table container = createScrollContainer(scrollPane, horizontalPad, verticalUnit);

        stage.addActor(new PaperBackground());
        stage.addActor(container);
    }

    // ==================== CONTENT ====================

    private Table createContentTable(float contentWidth, float verticalUnit) {
        Array<PixelArtItem> inProgress = new Array<>();
        Array<PixelArtItem> finished = new Array<>();
        for (PixelArtItem item : pixelArtItems) {
            if (item.isCompleted()) {
                finished.add(item);
            } else {
                inProgress.add(item);
            }
        }

        Table content = new Table();
        content.top();
        content.defaults().expandX().fillX();

        ScreenTitle title = new ScreenTitle("Gallery", getSubtitle(inProgress.size, finished.size),
            assetManager.get(AssetDescriptors.BOLD72), assetManager.get(AssetDescriptors.TEXT32));
        content.add(title).padBottom(verticalUnit * SECTION_PAD).row();

        if (pixelArtItems.size == 0) {
            content.add(createEmptyState()).row();
            return content;
        }

        // pixelArtItems is sorted with the most recently painted first,
        // so the first unfinished one is the picture to continue
        if (inProgress.size > 0) {
            Card continueCard = createContinueCard(inProgress.removeIndex(0), contentWidth);
            continueCard.popIn(0f);
            content.add(continueCard).padBottom(SECTION_GAP).row();
        }

        if (inProgress.size > 0) {
            content.add(createSectionTitle("In progress")).row();
            content.add(createGridTable(inProgress, contentWidth)).padBottom(SECTION_GAP - CARD_GAP).row();
        }

        if (finished.size > 0) {
            content.add(createSectionTitle("Finished")).row();
            content.add(createGridTable(finished, contentWidth)).row();
        }

        return content;
    }

    private String getSubtitle(int inProgress, int finished) {
        if (inProgress + finished == 0) {
            return "Pictures you start will show up here";
        }
        if (finished == 0) {
            return inProgress + " in progress";
        }
        if (inProgress == 0) {
            return finished + " finished";
        }
        return inProgress + " in progress, " + finished + " finished";
    }

    private Label createSectionTitle(String text) {
        Label label = new Label(text, new Label.LabelStyle(assetManager.get(AssetDescriptors.BOLD44), Theme.INK));
        label.setAlignment(Align.left);
        return label;
    }

    private Table createEmptyState() {
        Card empty = new Card();
        empty.pad(64, 40, 64, 40);
        empty.popIn(0.05f);

        TextureAtlas icons = assetManager.get(AssetDescriptors.ICON);
        empty.add(new Image(icons.findRegion(RegionNames.GALLERY_SELECTED_ICON))).size(128).row();

        Label title = new Label("Start your first picture",
            new Label.LabelStyle(assetManager.get(AssetDescriptors.BOLD44), Theme.INK));
        empty.add(title).padTop(32).row();

        Label hint = new Label("Pick one in the Library and color it number by number.",
            new Label.LabelStyle(assetManager.get(AssetDescriptors.TEXT32), Theme.INK_SOFT));
        hint.setWrap(true);
        hint.setAlignment(Align.center);
        empty.add(hint).width(640).padTop(8).row();

        PixelButton openLibrary = PixelButton.primary("Open Library", assetManager.get(AssetDescriptors.BOLD44));
        openLibrary.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                game.setScreen(game.getLibraryScreen());
            }
        });
        empty.add(openLibrary).padTop(48);

        return empty;
    }

    /** Big card for the picture painted last, so you can jump straight back in. */
    private Card createContinueCard(final PixelArtItem item, float contentWidth) {
        Card card = new Card();
        card.pad(CARD_PADDING);

        float imageSize = contentWidth * 0.44f;
        card.add(createPreviewImage(item)).size(imageSize);

        Table progress = new Table();
        progress.add(new Label(item.getCompletionText(),
            new Label.LabelStyle(assetManager.get(AssetDescriptors.FONT64), Theme.LILAC_DEEP)));
        progress.add(new Label("colored",
            new Label.LabelStyle(assetManager.get(AssetDescriptors.TEXT32), Theme.INK_SOFT))).padLeft(12);

        PixelButton continueButton = PixelButton.primary("Continue", assetManager.get(AssetDescriptors.BOLD44));
        continueButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                handleItemClick(item);
            }
        });

        Table info = new Table();
        info.left();
        info.add(new Label(item.getDisplayName(),
            new Label.LabelStyle(assetManager.get(AssetDescriptors.BOLD72), Theme.INK))).left().row();
        info.add(progress).left().padTop(8).row();
        info.add(continueButton).expandX().fillX().padTop(48);

        card.add(info).expand().fill().padLeft(32).padRight(12);
        return card;
    }

    private Table createGridTable(Array<PixelArtItem> items, float contentWidth) {
        float cardWidth = (contentWidth - CARD_GAP * (ITEMS_PER_ROW - 1)) / ITEMS_PER_ROW;

        Table gridTable = new Table();
        gridTable.top().left();
        gridTable.defaults().width(cardWidth).top().padBottom(CARD_GAP);

        for (int i = 0; i < items.size; i++) {
            if (i % ITEMS_PER_ROW == 0 && i > 0) {
                gridTable.row();
            }

            Card itemCell = createItemCell(items.get(i), cardWidth);
            itemCell.popIn(0.05f + i * 0.05f);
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

    private Card createItemCell(final PixelArtItem item, float cardWidth) {
        Card card = new Card();
        card.pad(CARD_PADDING);

        float imageSize = cardWidth - CARD_PADDING * 2;
        card.add(createPreviewImage(item)).size(imageSize).row();

        Label nameLabel = new Label(item.getDisplayName(),
            new Label.LabelStyle(assetManager.get(AssetDescriptors.BOLD44), Theme.INK));
        card.add(nameLabel).left().padTop(16).row();

        Table statusRow = new Table();
        if (item.isCompleted()) {
            TextureAtlas icons = assetManager.get(AssetDescriptors.ICON);
            Image check = new Image(icons.findRegion(RegionNames.CHECK_ICON));
            check.setColor(Theme.MINT_DEEP);
            statusRow.add(check).size(36);
            statusRow.add(new Label("Finished",
                new Label.LabelStyle(assetManager.get(AssetDescriptors.BOLD32), Theme.MINT_DEEP))).padLeft(6);
            statusRow.add().expandX();
        } else {
            statusRow.add(new Label(item.getCompletionText(),
                new Label.LabelStyle(assetManager.get(AssetDescriptors.FONT48), Theme.LILAC_DEEP)));
            statusRow.add(new Label("colored",
                new Label.LabelStyle(assetManager.get(AssetDescriptors.TEXT32), Theme.INK_SOFT))).padLeft(10);
            statusRow.add().expandX();
        }
        card.add(statusRow).expandX().fillX().padTop(8);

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

    /** Finished pictures, most recently painted first. The profile shows them on its shelf. */
    public Array<PixelArtItem> getFinishedItems() {
        Array<PixelArtItem> finished = new Array<>();
        for (PixelArtItem item : pixelArtItems) {
            if (item.isCompleted()) {
                finished.add(item);
            }
        }
        return finished;
    }

    public Texture getPreviewTexture(PixelArtItem item) {
        return getOrGeneratePreviewTexture(item, (int) PREVIEW_SIZE);
    }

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
