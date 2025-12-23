package si.um.feri.coloring.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.input.GestureDetector;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

import java.util.ArrayList;
import java.util.List;

import si.um.feri.coloring.ColoringGame;
import si.um.feri.coloring.assets.AssetDescriptors;
import si.um.feri.coloring.assets.RegionNames;
import si.um.feri.coloring.common.GameManager;
import si.um.feri.coloring.common.ProgressManager;
import si.um.feri.coloring.model.PixelArtItem;
import si.um.feri.coloring.ui.Cell;

public class GameScreen extends ScreenAdapter implements GestureDetector.GestureListener {

    private static final String TAG = GameScreen.class.getSimpleName();

    // Zoom and pan constants
    private static final float ZOOM_MIN = 0.3f;
    private static final float ZOOM_MAX = 5f;
    private static final float ZOOM_DAMPING = 0.15f;
    private static final float MIN_CELL_SIZE = 45f;

    // Border constants
    private static final float BORDER_WIDTH = 1f;
    private static final Color BORDER_COLOR = Color.BLACK;
    private static final float BORDER_VISIBLE_ZOOM = 0.7f; // Only show borders when zoomed in closer

    // Background color
    private static final Color COLOR_BACKGROUND = new Color(0.95f, 0.95f, 0.96f, 1f);

    // Camera optimization
    private static final float CAMERA_UPDATE_THRESHOLD = 0.1f;
    private static final float ZOOM_UPDATE_THRESHOLD = 0.001f;

    private final ColoringGame game;
    private final AssetManager assetManager;
    private final PixelArtItem pixelArtItem;

    private Viewport gameplayViewport;
    private Viewport hudViewport;

    private Stage gameplayStage;
    private Stage hudStage;
    private Texture whitePixelTexture;

    private BitmapFont font16;
    private BitmapFont font32;
    private BitmapFont font48;
    private TextureAtlas gameplayAtlas;

    private Color selectedColor = Color.WHITE;
    private int selectedColorId = 0;

    private float worldWidth;
    private float worldHeight;
    private float worldPaddingSides = 0.2f;
    private float worldPaddingBottom = 0.4f;

    private int rows;
    private int columns;

    private float currentZoom = 1.0f;
    private float cellSize;

    private Table gridTable;
    private ScrollPane hudScrollPane;
    private List<Cell> gameCells;
    private List<Cell> hudCells;

    // Optimized border rendering
    private Texture borderTexture;
    private boolean showBorders = true;
    private boolean gestureStartedOnHud = false;

    private float targetCameraX;
    private float targetCameraY;
    private float targetZoom = 1.0f;

    private boolean isPanning = false;
    private static final float PAN_THRESHOLD = 10f; // pixels moved to consider it a pan
    private float touchDownX = 0;
    private float touchDownY = 0;

    // Lerp speeds (adjust these for responsiveness vs smoothness)
    private static final float CAMERA_LERP_SPEED = 0.35f;  // Higher = faster, more responsive
    private static final float ZOOM_LERP_SPEED = 0.30f;     // Slightly slower for zoom feels better

    private boolean isStroking = false;
    private static final float STROKE_THRESHOLD = 5f; // pixels moved to start stroke painting
    private Cell lastStrokedCell = null;
    private int strokeStartPointerCount = 0;

    private static final float STROKE_ACTIVATION_TIME = 0.2f; // seconds to hold before activating
    private float touchDownTime = 0;
    private boolean strokeTimerActive = false;

    private float pageWidth;
    private boolean isSnapping = false;
    private Table pageIndicatorContainer;
    private int totalPages;
    private int currentPage = 0;
    private List<CellRenderData> visibleCellsCache = new ArrayList<>();
    private static class CellRenderData {
        float x, y, width, height;
        Color color;
        int colorId;
        boolean isEmpty;
    }
    private float initialPinchZoom = 1.0f;  // Track zoom when pinch starts
    private static final float MIN_PINCH_DISTANCE = 20f; // Minimum distance to register pinch

    public GameScreen(ColoringGame game, PixelArtItem pixelArtItem) {
        this.game = game;
        this.assetManager = game.getAssetManager();
        this.pixelArtItem = pixelArtItem;
        this.gameCells = new ArrayList<>();
        this.hudCells = new ArrayList<>();

        if (!pixelArtItem.isLoaded()) {
            throw new IllegalArgumentException("PixelArtItem must be loaded before creating GameScreen");
        }
    }

    @Override
    public void show() {
        Gdx.app.log(TAG, "Showing GameScreen for: " + pixelArtItem.getDisplayName());

        // Create viewports
        gameplayViewport = new ScreenViewport();
        hudViewport = new ScreenViewport();

        // Create stages
        gameplayStage = new Stage(gameplayViewport, game.getBatch());
        hudStage = new Stage(hudViewport, game.getBatch());

        // Load assets
        font16 = assetManager.get(AssetDescriptors.FONT16);
        font32 = assetManager.get(AssetDescriptors.FONT32);
        font48 = assetManager.get(AssetDescriptors.FONT48);
        gameplayAtlas = assetManager.get(AssetDescriptors.GAMEPLAY);

        // Create optimized border texture (replaces ShapeRenderer)
        createBorderTexture();
        createWhitePixelTexture();
        // Get dimensions from pixel art data
        rows = pixelArtItem.getPixelArtData().height;
        columns = pixelArtItem.getPixelArtData().width;

        Gdx.app.log(TAG, "Grid dimensions: " + columns + "x" + rows);

        // Calculate what cell size would fit the screen
        float screenFitCellSize = Math.min(
            gameplayStage.getWidth() / columns,
            gameplayStage.getHeight() / rows
        ) * 0.85f;

        // Use the larger of minimum size or screen-fit size
        cellSize = Math.max(MIN_CELL_SIZE, screenFitCellSize);

        // Calculate world dimensions (grid + padding)
        worldWidth = columns * cellSize * (1 + worldPaddingSides * 2);
        worldHeight = rows * cellSize * (1 + worldPaddingSides + worldPaddingBottom);

        // Calculate initial zoom to fit the whole picture on screen
        if (cellSize > screenFitCellSize) {
            float gridWidth = columns * cellSize;
            float gridHeight = rows * cellSize;

            float zoomX = gridWidth / (gameplayStage.getWidth() * 0.85f);
            float zoomY = gridHeight / (gameplayStage.getHeight() * 0.85f);

            currentZoom = Math.max(zoomX, zoomY);
            currentZoom = MathUtils.clamp(currentZoom, ZOOM_MIN, ZOOM_MAX);

            Gdx.app.log(TAG, "Initial zoom adjusted to: " + currentZoom);
        } else {
            currentZoom = 1.0f;
        }

        OrthographicCamera camera = (OrthographicCamera) gameplayViewport.getCamera();
        camera.zoom = currentZoom;
        camera.position.set(gameplayStage.getWidth() / 2, gameplayStage.getHeight() / 2, 0);

        // Initialize target values to current camera state
        targetCameraX = camera.position.x;
        targetCameraY = camera.position.y;
        targetZoom = currentZoom;

        camera.update();

        // Create game grid
        gridTable = createGameGrid(cellSize);
        gameplayStage.addActor(gridTable);

        // Create HUD (color palette)
        Actor hudGrid = createHudGrid();
        hudStage.addActor(hudGrid);

        // Create back button
        ImageButton backButton = createBackButton();
        hudStage.addActor(backButton);

        // Create border toggle button
//        ImageButton borderToggleButton = createBorderToggleButton();
//        hudStage.addActor(borderToggleButton);

        // Set up input processing
        setupInput();
    }

    private void createBorderTexture() {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(BORDER_COLOR);
        pixmap.fill();
        borderTexture = new Texture(pixmap);
        pixmap.dispose();
    }

    private void setupInput() {
        GestureDetector gestureDetector = new GestureDetector(this);
        InputMultiplexer multiplexer = new InputMultiplexer(
            hudStage,
            gestureDetector,
            gameplayStage
        );
        Gdx.input.setInputProcessor(multiplexer);
    }

    private ImageButton createBackButton() {
        TextureRegion backArrowRegion = gameplayAtlas.findRegion(RegionNames.ICON_ARROW_BACK);
        if (backArrowRegion == null) {
            Gdx.app.error(TAG, "back_arrow not found in atlas");
            backArrowRegion = new TextureRegion(new Texture("images/icon-back-arrow.jpg"));
        }

        TextureRegionDrawable backArrowDrawable = new TextureRegionDrawable(backArrowRegion);
        ImageButton backButton = new ImageButton(backArrowDrawable);
        backButton.setPosition(20, hudViewport.getScreenHeight() - backButton.getHeight() - 20);

        backButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                handleBackButton();
            }
        });

        return backButton;
    }

    private ImageButton createBorderToggleButton() {
        TextureRegion gridIconRegion = gameplayAtlas.findRegion(RegionNames.ICON_ARROW_BACK);
        if (gridIconRegion == null) {
            gridIconRegion = new TextureRegion(new Texture("images/icon-back-arrow.jpg"));
        }

        TextureRegionDrawable gridIconDrawable = new TextureRegionDrawable(gridIconRegion);
        ImageButton borderToggleButton = new ImageButton(gridIconDrawable);

        borderToggleButton.setPosition(120, hudViewport.getScreenHeight() - borderToggleButton.getHeight() - 20);

        borderToggleButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                toggleBorders();
            }
        });

        return borderToggleButton;
    }

    private void toggleBorders() {
        showBorders = !showBorders;
        Gdx.app.log(TAG, "Borders " + (showBorders ? "enabled" : "disabled"));
    }

    private void handleBackButton() {
        // Save progress before leaving
        ProgressManager.INSTANCE.saveProgress(pixelArtItem);

        // Check if completed
        if (pixelArtItem.isFullyColored()) {
            Gdx.app.log(TAG, "Pixel art completed!");
            pixelArtItem.setCompleted(true);
            GameManager.INSTANCE.incrementImagesCompleted();
            ProgressManager.INSTANCE.saveProgress(pixelArtItem);
        }

        // Navigate based on completion percentage
        if (pixelArtItem.getCompletionPercentage() > 0f) {
            Gdx.app.log(TAG, "Returning to Gallery (progress: " + pixelArtItem.getCompletionPercentage() + "%)");
            game.setScreen(game.getGalleryScreen());
        } else {
            Gdx.app.log(TAG, "Returning to Library (no progress made)");
            game.setScreen(game.getLibraryScreen());
        }
    }

    private Table createGameGrid(float cellSize) {
        Table grid = new Table();
        grid.defaults().size(cellSize);
        grid.setFillParent(true);

        BitmapFont chosenFont = font16;

        int[][] pixelData = pixelArtItem.getPixelArtData().pixelData;
        Color[] paletteColors = pixelArtItem.getPaletteColors();
        Integer[][] userProgress = pixelArtItem.getUserProgress();

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                final int finalRow = row;
                final int finalCol = column;

                final Cell cell = new Cell(this, chosenFont, false);
                cell.setSize(cellSize, cellSize);

                int colorId = pixelData[row][column];
                cell.setColorId(colorId);

                if (colorId > 0 && colorId < paletteColors.length) {
                    Color targetColor = paletteColors[colorId];
                    if (targetColor != null) {
                        cell.setTargetColor(targetColor);
                    }
                }

                // Restore user progress
                if (userProgress != null && pixelArtItem.isPixelColored(row, column)) {
                    Integer savedColorId = pixelArtItem.getPixelColorId(row, column);
                    if (savedColorId != null && savedColorId < paletteColors.length) {
                        Color savedColor = paletteColors[savedColorId];
                        if (savedColor != null) {
                            cell.fill(savedColor, savedColorId);
                        }
                    }
                }

                cell.addListener(new ClickListener() {
                    @Override
                    public void clicked(InputEvent event, float x, float y) {
                        handleCellClick(cell, finalRow, finalCol);
                    }
                });

                grid.add(cell).size(cellSize, cellSize);
                gameCells.add(cell);
            }
            grid.row();
        }

        return grid;
    }

    private void handleCellClick(Cell cell, int row, int col) {
        // Ignore clicks if panning or stroking was activated
        if (isPanning || isStroking) {
            return;
        }

        // Cancel stroke timer since this is a quick tap
        strokeTimerActive = false;

        if (cell.isEmpty() && cell.getColorId() == selectedColorId) {
            cell.fill(selectedColor, selectedColorId);

            // Save progress
            pixelArtItem.setPixelColored(row, col, selectedColorId);
            GameManager.INSTANCE.incrementPixelsColored();

            Gdx.app.log(TAG, "Cell filled with color " + selectedColorId);
        } else if (!cell.isEmpty() && cell.getColorId() == selectedColorId) {
            cell.clear();

            // Save progress
            pixelArtItem.clearPixel(row, col);
            GameManager.INSTANCE.decrementPixelsColored();

            Gdx.app.log(TAG, "Cell cleared");
        }
    }

    private Actor createHudGrid() {
        // Root container at bottom
        Table root = new Table();
        root.setFillParent(true);
        root.bottom();

        // Create black separator bar for depth (top of HUD)
        Table topSeparatorBar = new Table();
        topSeparatorBar.setBackground(new TextureRegionDrawable(new TextureRegion(whitePixelTexture)));
        topSeparatorBar.setColor(0.1f, 0.1f, 0.1f, 1f); // Dark gray/black color

        // Create separator bar between scroll pane and page indicator
        Table bottomSeparatorBar = new Table();
        bottomSeparatorBar.setBackground(new TextureRegionDrawable(new TextureRegion(whitePixelTexture)));
        bottomSeparatorBar.setColor(0.1f, 0.1f, 0.1f, 1f); // Dark gray/black color

        // This table will scroll horizontally
        Table pagesTable = new Table();
        pagesTable.defaults().space(0);

        Color[] paletteColors = pixelArtItem.getPaletteColors();
        int numColors = paletteColors.length - 1;
        int colorsPerPage = 10;
        int columns = 5;
        int rows = 2;

        float cellSize = hudViewport.getScreenWidth() / columns;
        pageWidth = cellSize * columns; // Store page width for snapping

        int colorIndex = 1;
        int pageCount = 0;

        while (colorIndex <= numColors) {
            // One "page" = 2x5
            Table page = new Table();
            page.defaults().space(0);

            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < columns; c++) {
                    if (colorIndex > numColors) break;

                    final Color cellColor = paletteColors[colorIndex];
                    final int colorId = colorIndex;

                    if (cellColor != null) {
                        final Cell colorCell = new Cell(this, font48, true);
                        colorCell.setSize(cellSize, cellSize);
                        colorCell.fill(cellColor, colorId);

                        colorCell.addListener(new ClickListener() {
                            @Override
                            public void clicked(InputEvent event, float x, float y) {
                                handleColorSelection(colorCell, cellColor, colorId);
                            }
                        });

                        page.add(colorCell).size(cellSize, cellSize);
                        hudCells.add(colorCell);
                    }

                    colorIndex++;
                }
                page.row();
            }

            pagesTable.add(page);
            pageCount++;
        }

        totalPages = pageCount;

        hudScrollPane = new ScrollPane(pagesTable);
        hudScrollPane.setScrollingDisabled(false, true);
        hudScrollPane.setFadeScrollBars(false);
        hudScrollPane.setOverscroll(false, false);
        hudScrollPane.setScrollbarsVisible(false);

        // Create page indicator
        pageIndicatorContainer = new Table();
        pageIndicatorContainer.setBackground(new TextureRegionDrawable(new TextureRegion(whitePixelTexture)));
        pageIndicatorContainer.setColor(1f, 1f, 1f, 1f);
        updatePageIndicator();

        // Add all elements with separator bars
        root.add(topSeparatorBar)
            .height(4) // Height of the top separator bar
            .expandX()
            .fillX()
            .row();

        root.add(hudScrollPane)
            .height(cellSize * rows)
            .expandX()
            .fillX()
            .row();

        root.add(bottomSeparatorBar)
            .height(4) // Height of the middle separator bar (thinner)
            .expandX()
            .fillX()
            .row();

        root.add(pageIndicatorContainer)
            .height(40)
            .expandX()
            .fillX();

        // Select first color by default
        if (!hudCells.isEmpty()) {
            handleColorSelection(hudCells.get(0), paletteColors[1], 1);
        }

        return root;
    }
    // Add this new method to create/update the page indicator dots:
    private void updatePageIndicator() {
        if (pageIndicatorContainer == null) {
            return;
        }

        pageIndicatorContainer.clear();
        pageIndicatorContainer.center();

        float dotSize = 12f;
        float dotSpacing = 20f;

        for (int i = 0; i < totalPages; i++) {
            Table dot = new Table();
            dot.setBackground(new TextureRegionDrawable(new TextureRegion(whitePixelTexture)));

            // Active page: larger and darker, Inactive: smaller and lighter
            if (i == currentPage) {
                dot.setColor(0.3f, 0.3f, 0.3f, 1f);
                pageIndicatorContainer.add(dot)
                    .size(dotSize * 1.2f, dotSize * 1.2f)
                    .padLeft(i == 0 ? 0 : dotSpacing / 2)
                    .padRight(dotSpacing / 2);
            } else {
                dot.setColor(0.7f, 0.7f, 0.7f, 1f);
                pageIndicatorContainer.add(dot)
                    .size(dotSize, dotSize)
                    .padLeft(i == 0 ? 0 : dotSpacing / 2)
                    .padRight(dotSpacing / 2);
            }
        }
    }

    // Add this method to jump to a specific page:
    private void jumpToPage(int pageIndex) {
        if (hudScrollPane == null || pageIndex < 0 || pageIndex >= totalPages) {
            return;
        }

        float targetScrollX = pageIndex * pageWidth;
        snapToPosition(targetScrollX);
        currentPage = pageIndex;
        updatePageIndicator();
    }

    // Update your updateHudScrollSnapping method to also update the indicator:
    private void updateHudScrollSnapping(float delta) {
        if (hudScrollPane == null || isSnapping) {
            return;
        }

        // Update current page based on scroll position
        float currentScrollX = hudScrollPane.getScrollX();
        int newPage = Math.round(currentScrollX / pageWidth);
        if (newPage != currentPage && newPage >= 0 && newPage < totalPages) {
            currentPage = newPage;
            updatePageIndicator();
        }

        // Check if scrolling has stopped (velocity near zero)
        if (!hudScrollPane.isPanning() && !hudScrollPane.isFlinging()) {
            // Calculate which page we're closest to
            int nearestPage = Math.round(currentScrollX / pageWidth);
            float targetScrollX = nearestPage * pageWidth;

            // Only snap if we're not already at the target
            float distance = Math.abs(currentScrollX - targetScrollX);
            if (distance > 1f) {
                isSnapping = true;
                snapToPosition(targetScrollX);
                if (nearestPage != currentPage) {
                    currentPage = nearestPage;
                    updatePageIndicator();
                }
            }
        }
    }


    // Add this helper method for smooth snapping animation:
    private void snapToPosition(final float targetX) {
        final float startX = hudScrollPane.getScrollX();
        final float distance = targetX - startX;

        // Use a timer to animate the snap
        final float snapDuration = 0.2f; // 200ms snap animation
        final float[] elapsed = {0f};

        com.badlogic.gdx.utils.Timer.schedule(new com.badlogic.gdx.utils.Timer.Task() {
            @Override
            public void run() {
                elapsed[0] += 0.016f; // Roughly 60fps
                float progress = Math.min(elapsed[0] / snapDuration, 1f);

                // Ease-out interpolation for smooth deceleration
                float easedProgress = 1f - (float) Math.pow(1f - progress, 3);
                float newScrollX = startX + (distance * easedProgress);

                hudScrollPane.setScrollX(newScrollX);

                if (progress >= 1f) {
                    hudScrollPane.setScrollX(targetX);
                    isSnapping = false;
                    this.cancel();
                }
            }
        }, 0f, 0.016f);
    }

    private void handleColorSelection(Cell colorCell, Color color, int colorId) {
        for (Cell cell : hudCells) {
            cell.setSelected(false);
        }

        selectedColor = color;
        selectedColorId = colorId;
        colorCell.setSelected(true);

        Gdx.app.log(TAG, "Selected color: " + colorId);
    }

    private void drawCellBorders() {
        // Only show borders when enabled and zoomed in closer (higher zoom = more zoomed in)
        if (!showBorders || borderTexture == null || currentZoom > BORDER_VISIBLE_ZOOM) {
            return;
        }

        // Calculate dynamic border width with minimum threshold
        float zoomProgress = (BORDER_VISIBLE_ZOOM - currentZoom) / BORDER_VISIBLE_ZOOM;
        float dynamicBorderWidth = BORDER_WIDTH * MathUtils.clamp(zoomProgress, 0.3f, 1f);

        // Set a minimum visible border width to prevent flickering
        float MIN_BORDER_WIDTH = 0.8f;
        if (dynamicBorderWidth < MIN_BORDER_WIDTH) {
            dynamicBorderWidth = MIN_BORDER_WIDTH;
        }

        // Use SpriteBatch instead of ShapeRenderer for much better performance
        game.getBatch().setProjectionMatrix(gameplayStage.getCamera().combined);
        game.getBatch().begin();

        // Camera culling optimization
        OrthographicCamera camera = (OrthographicCamera) gameplayViewport.getCamera();
        float camLeft = camera.position.x - camera.viewportWidth * camera.zoom / 2;
        float camRight = camera.position.x + camera.viewportWidth * camera.zoom / 2;
        float camBottom = camera.position.y - camera.viewportHeight * camera.zoom / 2;
        float camTop = camera.position.y + camera.viewportHeight * camera.zoom / 2;

        for (Cell cell : gameCells) {
            if (cell.isEmpty()) {
                float x = cell.getX();
                float y = cell.getY();
                float width = cell.getWidth();
                float height = cell.getHeight();

                // Skip cells outside camera view
                if (x + width < camLeft || x > camRight ||
                    y + height < camBottom || y > camTop) {
                    continue;
                }

                // Top border
                game.getBatch().draw(borderTexture, x, y + height - dynamicBorderWidth,
                    width, dynamicBorderWidth);
                // Bottom border
                game.getBatch().draw(borderTexture, x, y, width, dynamicBorderWidth);
                // Left border
                game.getBatch().draw(borderTexture, x, y, dynamicBorderWidth, height);
                // Right border
                game.getBatch().draw(borderTexture, x + width - dynamicBorderWidth, y,
                    dynamicBorderWidth, height);
            }
        }

        game.getBatch().end();
    }

    @Override
    public void resize(int width, int height) {
        gameplayViewport.update(width, height, true);
        hudViewport.update(width, height, true);
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(COLOR_BACKGROUND);

        updateCameraSmooth(delta);

        if (strokeTimerActive && !isStroking && !isPanning) {
            touchDownTime += delta;
            if (touchDownTime >= STROKE_ACTIVATION_TIME) {
                isStroking = true;
                strokeTimerActive = false;
                Gdx.app.log(TAG, "Stroke painting activated");
                handleStrokeMotion(touchDownX, touchDownY);
            }
        }

        gameplayStage.act(delta);
        gameplayStage.getViewport().apply();

        drawCellBackgroundsBatched();

        gameplayStage.draw();

        drawCellBorders();

        updateHudScrollSnapping(delta);
        hudStage.act(delta);
        hudStage.getViewport().apply();
        hudStage.draw();
    }

    // NEW: Batched cell background rendering
    private void drawCellBackgroundsBatched() {
        OrthographicCamera camera = (OrthographicCamera) gameplayViewport.getCamera();

        // Calculate visible bounds with buffer
        float bufferMultiplier = 1.5f;
        float camHalfWidth = camera.viewportWidth * camera.zoom * bufferMultiplier / 2f;
        float camHalfHeight = camera.viewportHeight * camera.zoom * bufferMultiplier / 2f;

        float camLeft = camera.position.x - camHalfWidth;
        float camRight = camera.position.x + camHalfWidth;
        float camBottom = camera.position.y - camHalfHeight;
        float camTop = camera.position.y + camHalfHeight;

        game.getBatch().setProjectionMatrix(gameplayStage.getCamera().combined);
        game.getBatch().begin();

        // Draw all visible cell backgrounds in a single batch
        for (Cell cell : gameCells) {
            float x = cell.getX();
            float y = cell.getY();
            float width = cell.getWidth();
            float height = cell.getHeight();

            // Culling check
            if (x + width < camLeft || x > camRight ||
                y + height < camBottom || y > camTop) {
                continue;
            }

            // Get the appropriate color for this cell
            Color cellColor = cell.getDisplayColor(currentZoom, selectedColorId);
            game.getBatch().setColor(cellColor);
            game.getBatch().draw(whitePixelTexture, x, y, width, height);
        }

        game.getBatch().setColor(Color.WHITE);
        game.getBatch().end();
    }

    @Override
    public void hide() {
        dispose();
    }

    @Override
    public void dispose() {
        if (gameplayStage != null) {
            gameplayStage.dispose();
        }
        if (hudStage != null) {
            hudStage.dispose();
        }
        if (borderTexture != null) {
            borderTexture.dispose();
        }
        if (whitePixelTexture != null) {
            whitePixelTexture.dispose();
        }
    }

    // ==================== OPTIMIZED GESTURE DETECTION ====================

    private void updateCameraSmooth(float delta) {
        OrthographicCamera camera = (OrthographicCamera) gameplayViewport.getCamera();

        // Interpolate zoom (frame-rate independent)
        float zoomLerpAlpha = 1f - (float) Math.pow(1f - ZOOM_LERP_SPEED, delta * 60f);
        currentZoom = MathUtils.lerp(currentZoom, targetZoom, zoomLerpAlpha);
        camera.zoom = currentZoom;

        // Interpolate position (frame-rate independent)
        float posLerpAlpha = 1f - (float) Math.pow(1f - CAMERA_LERP_SPEED, delta * 60f);
        camera.position.x = MathUtils.lerp(camera.position.x, targetCameraX, posLerpAlpha);
        camera.position.y = MathUtils.lerp(camera.position.y, targetCameraY, posLerpAlpha);

        // Always update camera (no threshold checks)
        camera.update();
    }

    @Override
    public boolean pinch(Vector2 initialPointer1, Vector2 initialPointer2,
                         Vector2 pointer1, Vector2 pointer2) {
        if (gestureStartedOnHud) {
            return false;
        }

        // Calculate distances
        float initialDistance = initialPointer1.dst(initialPointer2);
        float currentDistance = pointer1.dst(pointer2);

        // Ignore very small pinch distances to prevent erratic behavior
        if (initialDistance < MIN_PINCH_DISTANCE || currentDistance < MIN_PINCH_DISTANCE) {
            return false;
        }

        // Calculate scale factor from initial distance to current
        float scaleFactor = initialDistance / currentDistance;

        // Add a small deadzone around 1.0 to prevent micro-jitters
        if (Math.abs(scaleFactor - 1.0f) < 0.01f) {
            return true;
        }

        // Apply scale to the INITIAL zoom (not current), to prevent compounding
        float newZoom = initialPinchZoom * scaleFactor;

        // Clamp to limits
        targetZoom = MathUtils.clamp(newZoom, ZOOM_MIN, ZOOM_MAX);

        // Calculate pinch center in screen space
        Vector2 pinchCenter = new Vector2(
            (pointer1.x + pointer2.x) / 2f,
            (pointer1.y + pointer2.y) / 2f
        );

        OrthographicCamera camera = (OrthographicCamera) gameplayViewport.getCamera();

        // Convert pinch center to world coordinates
        com.badlogic.gdx.math.Vector3 worldPinchCenter = camera.unproject(
            new com.badlogic.gdx.math.Vector3(pinchCenter.x, pinchCenter.y, 0)
        );

        // Calculate zoom change
        float zoomChange = targetZoom - currentZoom;

        // MUCH gentler camera adjustment - barely noticeable
        // Only adjust slightly to keep content from drifting too much
        float adjustmentFactor = 0.1f; // Very subtle (was 0.5, now 0.15)
        targetCameraX += (camera.position.x - worldPinchCenter.x) * zoomChange * adjustmentFactor;
        targetCameraY += (camera.position.y - worldPinchCenter.y) * zoomChange * adjustmentFactor;

        clampTargetCamera();

        return true;
    }

    @Override
    public boolean pan(float x, float y, float deltaX, float deltaY) {
        if (gestureStartedOnHud) {
            return false;
        }

        float totalMovement = Math.abs(x - touchDownX) + Math.abs(y - touchDownY);

        // Multi-touch gestures (2+ fingers) are always panning
        if (strokeStartPointerCount >= 2) {
            if (totalMovement > PAN_THRESHOLD) {
                isPanning = true;
                isStroking = false;
                strokeTimerActive = false;
            }

            if (isPanning) {
                targetCameraX -= deltaX * currentZoom;
                targetCameraY += deltaY * currentZoom;
                clampTargetCamera();
            }
            return true;
        }

        // Single touch: if movement exceeds threshold, cancel stroke timer and start panning
        if (!isPanning && !isStroking && totalMovement > PAN_THRESHOLD) {
            isPanning = true;
            strokeTimerActive = false;
        }

        // Handle stroking (paint cells while moving)
        if (isStroking) {
            handleStrokeMotion(x, y);
        } else if (isPanning) {
            // Pan the camera
            targetCameraX -= deltaX * currentZoom;
            targetCameraY += deltaY * currentZoom;
            clampTargetCamera();
        }

        return true;
    }

    // REPLACE your clampCamera method with this version that clamps targets:
    private void clampTargetCamera() {
        OrthographicCamera camera = (OrthographicCamera) gameplayViewport.getCamera();

        float effectiveViewportWidth = camera.viewportWidth * targetZoom;
        float effectiveViewportHeight = camera.viewportHeight * targetZoom;

        float camHalfWidth = effectiveViewportWidth / 2f;
        float camHalfHeight = effectiveViewportHeight / 2f;

        float stageCenterX = camera.viewportWidth / 2f;
        float stageCenterY = camera.viewportHeight / 2f;

        float paddingLeft = (columns * cellSize * worldPaddingSides);
        float paddingRight = (columns * cellSize * worldPaddingSides);
        float paddingTop = (rows * cellSize * worldPaddingSides);
        float paddingBottom = (rows * cellSize * worldPaddingBottom);

        float worldLeft = stageCenterX - (columns * cellSize) / 2f - paddingLeft;
        float worldRight = stageCenterX + (columns * cellSize) / 2f + paddingRight;
        float worldBottom = stageCenterY - (rows * cellSize) / 2f - paddingBottom;
        float worldTop = stageCenterY + (rows * cellSize) / 2f + paddingTop;

        if (worldWidth > effectiveViewportWidth) {
            targetCameraX = MathUtils.clamp(
                targetCameraX,
                worldLeft + camHalfWidth,
                worldRight - camHalfWidth
            );
        } else {
            targetCameraX = stageCenterX;
        }

        if (worldHeight > effectiveViewportHeight) {
            targetCameraY = MathUtils.clamp(
                targetCameraY,
                worldBottom + camHalfHeight,
                worldTop - camHalfHeight
            );
        } else {
            targetCameraY = stageCenterY;
        }
    }

    // Add stroke motion handler:
    private void handleStrokeMotion(float screenX, float screenY) {
        // Convert screen coordinates to gameplay stage coordinates
        Vector2 stageCoords = gameplayStage.screenToStageCoordinates(new Vector2(screenX, screenY));

        // Hit test to find which cell is under the touch
        Actor hitActor = gameplayStage.hit(stageCoords.x, stageCoords.y, true);

        if (hitActor instanceof Cell) {
            Cell cell = (Cell) hitActor;

            // Only color if:
            // 1. It's a different cell than last stroked (prevent repeated fills)
            // 2. The cell is empty
            // 3. The cell's colorId matches selected color
            if (cell != lastStrokedCell &&
                cell.isEmpty() &&
                cell.getColorId() == selectedColorId) {

                // Find the cell's row and column
                int cellIndex = gameCells.indexOf(cell);
                if (cellIndex >= 0) {
                    int row = cellIndex / columns;
                    int col = cellIndex % columns;

                    // Fill the cell
                    cell.fill(selectedColor, selectedColorId);
                    pixelArtItem.setPixelColored(row, col, selectedColorId);
                    GameManager.INSTANCE.incrementPixelsColored();

                    lastStrokedCell = cell;
                }
            }
        }
    }

    // Unused GestureListener methods
    @Override
    public boolean zoom(float initialDistance, float distance) {
        return false;
    }

    @Override
    public boolean touchDown(float x, float y, int pointer, int button) {
        Vector2 hudCoords = hudStage.screenToStageCoordinates(new Vector2(x, y));
        gestureStartedOnHud = hudScrollPane.hit(hudCoords.x, hudCoords.y, true) != null;

        isPanning = false;
        isStroking = false;
        touchDownX = x;
        touchDownY = y;
        touchDownTime = 0;
        lastStrokedCell = null;
        strokeStartPointerCount = pointer + 1;

        // NEW: Store initial zoom when starting a pinch (2 fingers)
        if (pointer >= 1) {
            initialPinchZoom = currentZoom;
        }

        // Start timer only if touching a cell
        if (!gestureStartedOnHud) {
            Vector2 stageCoords = gameplayStage.screenToStageCoordinates(new Vector2(x, y));
            Actor hitActor = gameplayStage.hit(stageCoords.x, stageCoords.y, true);
            strokeTimerActive = (hitActor instanceof Cell);
        } else {
            strokeTimerActive = false;
        }

        return false;
    }


    @Override
    public boolean tap(float x, float y, int count, int button) {
        return false;
    }

    @Override
    public boolean longPress(float x, float y) {
        return false;
    }

    @Override
    public boolean fling(float velocityX, float velocityY, int button) {
        return false;
    }

    @Override
    public boolean panStop(float x, float y, int pointer, int button) {
        gestureStartedOnHud = false;
        isStroking = false;
        strokeTimerActive = false;
        lastStrokedCell = null;

        com.badlogic.gdx.utils.Timer.schedule(new com.badlogic.gdx.utils.Timer.Task() {
            @Override
            public void run() {
                isPanning = false;
            }
        }, 0.1f);
        return false;
    }

    @Override
    public void pinchStop() {}

    // ==================== PUBLIC API ====================

    public int getSelectedColorId() {
        return selectedColorId;
    }

    public float getCurrentZoom() {
        return currentZoom;
    }

    public PixelArtItem getPixelArtItem() {
        return pixelArtItem;
    }

    public boolean isShowBorders() {
        return showBorders;
    }

    public void setShowBorders(boolean showBorders) {
        this.showBorders = showBorders;
    }

    private void createWhitePixelTexture() {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        whitePixelTexture = new Texture(pixmap);
        pixmap.dispose();
    }

    public Texture getWhitePixelTexture() {
        return whitePixelTexture;
    }
    public boolean isPanning() {
        return isPanning;
    }


    /**
     * Get the gameplay camera for culling calculations
     */
    public OrthographicCamera getGameplayCamera() {
        if (gameplayViewport != null) {
            return (OrthographicCamera) gameplayViewport.getCamera();
        }
        return null;
    }
}
