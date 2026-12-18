package si.um.feri.coloring.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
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
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ObjectMap;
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
import si.um.feri.coloring.controller.GameScreenGestureController;
import si.um.feri.coloring.model.PixelArtItem;
import si.um.feri.coloring.ui.gameplay.Cell;
import si.um.feri.coloring.controller.GameScreenHudController;
import si.um.feri.coloring.util.UiScale;

public class GameScreen extends ScreenAdapter {

    private static final String TAG = GameScreen.class.getSimpleName();

    // Zoom and visual constants
    private static final float MIN_CELL_SIZE = 60f;
    private static final float BORDER_WIDTH = 1f;
    private static final Color BORDER_COLOR = Color.BLACK;
    private static final float BORDER_VISIBLE_ZOOM = 0.7f;
    private static final Color COLOR_BACKGROUND = new Color(0.95f, 0.95f, 0.96f, 1f);

    private final ColoringGame game;
    private final AssetManager assetManager;
    private final PixelArtItem pixelArtItem;

    private Viewport gameplayViewport;
    private ScreenViewport hudViewport;

    private Stage gameplayStage;
    private Stage hudStage;
    private TextureRegion whitePixelRegion;

    private BitmapFont font16;
    private BitmapFont font32;
    private BitmapFont font48;
    private BitmapFont font64;
    private TextureAtlas gameplayAtlas;

    private Color selectedColor = Color.WHITE;
    private int selectedColorId = 0;

    private final float worldPaddingSides = 0.2f;
    private final float worldPaddingBottom = 0.4f;

    private int rows;
    private int columns;
    private float cellSize;

    private Table gridTable;
    private List<Cell> gameCells;

    private Texture borderTexture;
    private boolean showBorders = true;

    private GameScreenGestureController gestureController;
    private GameScreenHudController gameScreenHudController;

    private final Array<Cell> visibleCells = new Array<>(false, 256);
    private final ObjectMap<Color, Array<Cell>> cellsByColor = new ObjectMap<>();
    private final Array<Array<Cell>> cellArrayPool = new Array<>();

    public GameScreen(ColoringGame game, PixelArtItem pixelArtItem) {
        this.game = game;
        this.assetManager = game.getAssetManager();
        this.pixelArtItem = pixelArtItem;
        this.gameCells = new ArrayList<>();

        if (!pixelArtItem.isLoaded()) {
            throw new IllegalArgumentException("PixelArtItem must be loaded before creating GameScreen");
        }
    }

    @Override
    public void show() {
        Gdx.app.log(TAG, "Showing GameScreen for: " + pixelArtItem.getDisplayName());

        // Enable catching the Android back button
        Gdx.input.setCatchKey(Input.Keys.BACK, true);

        gameplayViewport = new ScreenViewport();
        hudViewport = new ScreenViewport();
        hudViewport.setUnitsPerPixel(UiScale.unitsPerPixel(Gdx.graphics.getWidth(), Gdx.graphics.getHeight()));

        gameplayStage = new Stage(gameplayViewport, game.getBatch());
        hudStage = new Stage(hudViewport, game.getBatch());

        font16 = assetManager.get(AssetDescriptors.FONT16);
        font32 = assetManager.get(AssetDescriptors.FONT32);
        font48 = assetManager.get(AssetDescriptors.FONT48);
        font64 = assetManager.get(AssetDescriptors.FONT64);
        gameplayAtlas = assetManager.get(AssetDescriptors.GAMEPLAY);

        createBorderTexture();

        whitePixelRegion = gameplayAtlas.findRegion(RegionNames.CELL_PIXEL_WHITE);
        if (whitePixelRegion == null) {
            Gdx.app.error(TAG, "CELL_PIXEL_WHITE not found in atlas, creating fallback");
            createWhitePixelTextureFallback();
        }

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
        float initialZoom = calculateInitialZoom(screenFitCellSize);

        OrthographicCamera camera = (OrthographicCamera) gameplayViewport.getCamera();
        camera.zoom = initialZoom;
        camera.position.set(gameplayStage.getWidth() / 2, gameplayStage.getHeight() / 2, 0);
        camera.update();

        // Initialize gesture controller
        gestureController = new GameScreenGestureController(
            this,
            gameplayViewport,
            hudViewport,
            null,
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
        createHud();

        // Create back button
        ImageButton backButton = createBackButton();
        hudStage.addActor(backButton);

        // Set up input processing
        setupInput();

        // Add Android BACK button listener to gameplay stage
        gameplayStage.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (keycode == Input.Keys.BACK) {
                    Gdx.app.log(TAG, "Android BACK pressed - saving and returning to gallery");
                    handleBackButton();
                    return true;
                }
                return false;
            }
        });
    }

    private float calculateInitialZoom(float screenFitCellSize) {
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

        return initialZoom;
    }

    private void createBorderTexture() {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(BORDER_COLOR);
        pixmap.fill();
        borderTexture = new Texture(pixmap);
        pixmap.dispose();
    }

    private void createWhitePixelTextureFallback() {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        Texture fallbackTexture = new Texture(pixmap);
        pixmap.dispose();
        whitePixelRegion = new TextureRegion(fallbackTexture);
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
        backButton.setPosition(20, hudViewport.getWorldHeight() - backButton.getHeight() - 20);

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
            if (Gdx.app.getLogLevel() >= Gdx.app.LOG_DEBUG) {
                Gdx.app.log(TAG, "Returning to Gallery (progress: " + pixelArtItem.getCompletionPercentage() + "%)");
            }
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

        int[][] pixelData = pixelArtItem.getPixelArtData().pixelData;
        Color[] paletteColors = pixelArtItem.getPaletteColors();
        Integer[][] userProgress = pixelArtItem.getUserProgress();

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                final int finalRow = row;
                final int finalCol = column;

                final Cell cell = new Cell(this, font16, font32, false);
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

    private void createHud() {
        gameScreenHudController = new GameScreenHudController(
            this,
            hudViewport,
            whitePixelRegion,
            font48,
            font64,
            pixelArtItem
        );

        gameScreenHudController.setColorSelectionListener(new GameScreenHudController.ColorSelectionListener() {
            @Override
            public void onColorSelected(Color color, int colorId) {
                selectedColor = color;
                selectedColorId = colorId;
            }
        });

        Actor hudActor = gameScreenHudController.createHud();
        hudStage.addActor(hudActor);

        gestureController = new GameScreenGestureController(
            this,
            gameplayViewport,
            hudViewport,
            gameScreenHudController.getScrollPane(),
            gameCells,
            pixelArtItem,
            this.rows,
            this.columns,
            this.cellSize,
            worldPaddingSides,
            worldPaddingBottom
        );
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
        UiScale.update(hudViewport, width, height);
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

        if (gameScreenHudController != null) {
            gameScreenHudController.update(delta);
        }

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

        visibleCells.clear();
        cellsByColor.clear();

        float currentZoom = gestureController.getCurrentZoom();

        for (int i = 0, n = gameCells.size(); i < n; i++) {
            Cell cell = gameCells.get(i);
            float x = cell.getX();
            float y = cell.getY();
            float width = cell.getWidth();
            float height = cell.getHeight();

            if (x + width < camLeft || x > camRight ||
                y + height < camBottom || y > camTop) {
                continue;
            }

            visibleCells.add(cell);

            Color cellColor = cell.getDisplayColor(currentZoom, selectedColorId);
            Array<Cell> colorGroup = cellsByColor.get(cellColor);

            if (colorGroup == null) {
                if (cellArrayPool.size > 0) {
                    colorGroup = cellArrayPool.pop();
                    colorGroup.clear();
                } else {
                    colorGroup = new Array<>(false, 64);
                }
                cellsByColor.put(cellColor, colorGroup);
            }

            colorGroup.add(cell);
        }

        game.getBatch().setProjectionMatrix(gameplayStage.getCamera().combined);
        game.getBatch().begin();

        for (ObjectMap.Entry<Color, Array<Cell>> entry : cellsByColor) {
            Color color = entry.key;
            Array<Cell> cells = entry.value;

            game.getBatch().setColor(color);

            for (int i = 0, n = cells.size; i < n; i++) {
                Cell cell = cells.get(i);
                game.getBatch().draw(whitePixelRegion,
                    cell.getX(), cell.getY(),
                    cell.getWidth(), cell.getHeight());
            }

            cellArrayPool.add(cells);
        }

        game.getBatch().setColor(Color.WHITE);
        game.getBatch().end();
    }

    @Override
    public void hide() {
        Gdx.app.log(TAG, "Screen hidden - disabling back button catch");
        Gdx.input.setCatchKey(Input.Keys.BACK, false);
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

    public TextureRegion getWhitePixelRegion() {
        return whitePixelRegion;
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
