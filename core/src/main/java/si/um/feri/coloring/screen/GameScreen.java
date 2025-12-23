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

public class GameScreen extends ScreenAdapter {

    private static final String TAG = GameScreen.class.getSimpleName();

    // Zoom and visual constants
    private static final float MIN_CELL_SIZE = 45f;
    private static final float BORDER_WIDTH = 1f;
    private static final Color BORDER_COLOR = Color.BLACK;
    private static final float BORDER_VISIBLE_ZOOM = 0.7f;
    private static final Color COLOR_BACKGROUND = new Color(0.95f, 0.95f, 0.96f, 1f);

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

    private float worldPaddingSides = 0.2f;
    private float worldPaddingBottom = 0.4f;

    private int rows;
    private int columns;
    private float cellSize;

    private Table gridTable;
    private ScrollPane hudScrollPane;
    private List<Cell> gameCells;
    private List<Cell> hudCells;

    private Texture borderTexture;
    private boolean showBorders = true;

    private float pageWidth;
    private boolean isSnapping = false;
    private Table pageIndicatorContainer;
    private int totalPages;
    private int currentPage = 0;

    private GameScreenGestureController gestureController;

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

        createBorderTexture();
        createWhitePixelTexture();

        // Get dimensions from pixel art data
        rows = pixelArtItem.getPixelArtData().height;
        columns = pixelArtItem.getPixelArtData().width;

        Gdx.app.log(TAG, "Grid dimensions: " + columns + "x" + rows);

        // Calculate cell size
        float screenFitCellSize = Math.min(
            gameplayStage.getWidth() / columns,
            gameplayStage.getHeight() / rows
        ) * 0.85f;

        cellSize = Math.max(MIN_CELL_SIZE, screenFitCellSize);

        // Calculate initial zoom
        float initialZoom = 1.0f;
        if (cellSize > screenFitCellSize) {
            float gridWidth = columns * cellSize;
            float gridHeight = rows * cellSize;

            float zoomX = gridWidth / (gameplayStage.getWidth() * 0.85f);
            float zoomY = gridHeight / (gameplayStage.getHeight() * 0.85f);

            initialZoom = Math.max(zoomX, zoomY);
            initialZoom = MathUtils.clamp(initialZoom, 0.3f, 5f);

            Gdx.app.log(TAG, "Initial zoom adjusted to: " + initialZoom);
        }

        OrthographicCamera camera = (OrthographicCamera) gameplayViewport.getCamera();
        camera.zoom = initialZoom;
        camera.position.set(gameplayStage.getWidth() / 2, gameplayStage.getHeight() / 2, 0);
        camera.update();

        // Initialize gesture controller
        gestureController = new GameScreenGestureController(
            this,
            gameplayViewport,
            hudViewport,
            null, // Will be set after HUD creation
            gameCells,
            pixelArtItem,
            rows,
            columns,
            cellSize,
            worldPaddingSides,
            worldPaddingBottom
        );

        gestureController.setInitialZoom(initialZoom);
        gestureController.setTargetCamera(camera.position.x, camera.position.y);

        // Create game grid
        gridTable = createGameGrid(cellSize);
        gameplayStage.addActor(gridTable);

        // Create HUD (color palette)
        Actor hudGrid = createHudGrid();
        hudStage.addActor(hudGrid);

        // Create back button
        ImageButton backButton = createBackButton();
        hudStage.addActor(backButton);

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

    private void createWhitePixelTexture() {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        whitePixelTexture = new Texture(pixmap);
        pixmap.dispose();
    }

    private void setupInput() {
        GestureDetector gestureDetector = new GestureDetector(gestureController);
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
                        gestureController.handleCellClick(cell, finalRow, finalCol);
                    }
                });

                grid.add(cell).size(cellSize, cellSize);
                gameCells.add(cell);
            }
            grid.row();
        }

        return grid;
    }

    private Actor createHudGrid() {
        // Root container at bottom
        Table root = new Table();
        root.setFillParent(true);
        root.bottom();

        // Create black separator bar for depth (top of HUD)
        Table topSeparatorBar = new Table();
        topSeparatorBar.setBackground(new TextureRegionDrawable(new TextureRegion(whitePixelTexture)));
        topSeparatorBar.setColor(0.1f, 0.1f, 0.1f, 1f);

        // Create separator bar between scroll pane and page indicator
        Table bottomSeparatorBar = new Table();
        bottomSeparatorBar.setBackground(new TextureRegionDrawable(new TextureRegion(whitePixelTexture)));
        bottomSeparatorBar.setColor(0.1f, 0.1f, 0.1f, 1f);

        // This table will scroll horizontally
        Table pagesTable = new Table();
        pagesTable.defaults().space(0);

        Color[] paletteColors = pixelArtItem.getPaletteColors();
        int numColors = paletteColors.length - 1;
        int colorsPerPage = 10;
        int columns = 5;
        int rows = 2;

        float cellSize = hudViewport.getScreenWidth() / columns;
        pageWidth = cellSize * columns;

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

        // Update gesture controller with scroll pane reference
        gestureController = new GameScreenGestureController(
            this,
            gameplayViewport,
            hudViewport,
            hudScrollPane,
            gameCells,
            pixelArtItem,
            this.rows,
            this.columns,
            this.cellSize,
            worldPaddingSides,
            worldPaddingBottom
        );

        // Create page indicator
        pageIndicatorContainer = new Table();
        pageIndicatorContainer.setBackground(new TextureRegionDrawable(new TextureRegion(whitePixelTexture)));
        pageIndicatorContainer.setColor(1f, 1f, 1f, 1f);
        updatePageIndicator();

        // Add all elements with separator bars
        root.add(topSeparatorBar)
            .height(4)
            .expandX()
            .fillX()
            .row();

        root.add(hudScrollPane)
            .height(cellSize * rows)
            .expandX()
            .fillX()
            .row();

        root.add(bottomSeparatorBar)
            .height(4)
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

    private void updateHudScrollSnapping(float delta) {
        if (hudScrollPane == null || isSnapping) {
            return;
        }

        float currentScrollX = hudScrollPane.getScrollX();
        int newPage = Math.round(currentScrollX / pageWidth);
        if (newPage != currentPage && newPage >= 0 && newPage < totalPages) {
            currentPage = newPage;
            updatePageIndicator();
        }

        if (!hudScrollPane.isPanning() && !hudScrollPane.isFlinging()) {
            int nearestPage = Math.round(currentScrollX / pageWidth);
            float targetScrollX = nearestPage * pageWidth;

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

    private void snapToPosition(final float targetX) {
        final float startX = hudScrollPane.getScrollX();
        final float distance = targetX - startX;

        final float snapDuration = 0.2f;
        final float[] elapsed = {0f};

        com.badlogic.gdx.utils.Timer.schedule(new com.badlogic.gdx.utils.Timer.Task() {
            @Override
            public void run() {
                elapsed[0] += 0.016f;
                float progress = Math.min(elapsed[0] / snapDuration, 1f);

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
        if (!showBorders || borderTexture == null || gestureController.getCurrentZoom() > BORDER_VISIBLE_ZOOM) {
            return;
        }

        float zoomProgress = (BORDER_VISIBLE_ZOOM - gestureController.getCurrentZoom()) / BORDER_VISIBLE_ZOOM;
        float dynamicBorderWidth = BORDER_WIDTH * MathUtils.clamp(zoomProgress, 0.3f, 1f);

        float MIN_BORDER_WIDTH = 0.8f;
        if (dynamicBorderWidth < MIN_BORDER_WIDTH) {
            dynamicBorderWidth = MIN_BORDER_WIDTH;
        }

        game.getBatch().setProjectionMatrix(gameplayStage.getCamera().combined);
        game.getBatch().begin();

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

                if (x + width < camLeft || x > camRight ||
                    y + height < camBottom || y > camTop) {
                    continue;
                }

                game.getBatch().draw(borderTexture, x, y + height - dynamicBorderWidth,
                    width, dynamicBorderWidth);
                game.getBatch().draw(borderTexture, x, y, width, dynamicBorderWidth);
                game.getBatch().draw(borderTexture, x, y, dynamicBorderWidth, height);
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

        gestureController.update(delta);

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

    private void drawCellBackgroundsBatched() {
        OrthographicCamera camera = (OrthographicCamera) gameplayViewport.getCamera();

        float bufferMultiplier = 1.5f;
        float camHalfWidth = camera.viewportWidth * camera.zoom * bufferMultiplier / 2f;
        float camHalfHeight = camera.viewportHeight * camera.zoom * bufferMultiplier / 2f;

        float camLeft = camera.position.x - camHalfWidth;
        float camRight = camera.position.x + camHalfWidth;
        float camBottom = camera.position.y - camHalfHeight;
        float camTop = camera.position.y + camHalfHeight;

        game.getBatch().setProjectionMatrix(gameplayStage.getCamera().combined);
        game.getBatch().begin();

        for (Cell cell : gameCells) {
            float x = cell.getX();
            float y = cell.getY();
            float width = cell.getWidth();
            float height = cell.getHeight();

            if (x + width < camLeft || x > camRight ||
                y + height < camBottom || y > camTop) {
                continue;
            }

            Color cellColor = cell.getDisplayColor(gestureController.getCurrentZoom(), selectedColorId);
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

    // Public API for gesture controller
    public Stage getGameplayStage() {
        return gameplayStage;
    }

    public Color getSelectedColor() {
        return selectedColor;
    }

    public int getSelectedColorId() {
        return selectedColorId;
    }

    public float getCurrentZoom() {
        return gestureController != null ? gestureController.getCurrentZoom() : 1.0f;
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

    public Texture getWhitePixelTexture() {
        return whitePixelTexture;
    }

    public boolean isPanning() {
        return gestureController != null && gestureController.isPanning();
    }

    public OrthographicCamera getGameplayCamera() {
        if (gameplayViewport != null) {
            return (OrthographicCamera) gameplayViewport.getCamera();
        }
        return null;
    }
}
