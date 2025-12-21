package si.um.feri.coloring.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.input.GestureDetector;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton;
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
import si.um.feri.coloring.model.PixelArtItem;
import si.um.feri.coloring.ui.Cell;

public class GameScreen extends ScreenAdapter implements GestureDetector.GestureListener {

    private static final String TAG = GameScreen.class.getSimpleName();

    // Zoom and pan constants
    private static final float ZOOM_MIN = 0.3f;
    private static final float ZOOM_MAX = 1.5f;
    private static final float PAN_SPEED = 0.3f;
    private static final float ZOOM_SPEED = 0.1f;

    // Border constants
    private static final float BORDER_WIDTH = 0.5f;
    private static final Color BORDER_COLOR = new Color(0.3f, 0.3f, 0.3f, 1f);

    // Background color
    private static final Color COLOR_BACKGROUND = new Color(0.95f, 0.95f, 0.96f, 1f);

    private final ColoringGame game;
    private final AssetManager assetManager;
    private final PixelArtItem pixelArtItem;

    private Viewport gameplayViewport;
    private Viewport hudViewport;

    private Stage gameplayStage;
    private Stage hudStage;

    private BitmapFont font16;
    private TextureAtlas gameplayAtlas;

    private Color selectedColor = Color.WHITE;
    private int selectedColorId = 0;

    private int rows;
    private int columns;

    private float currentZoom = 1.0f;
    private float cellSize;

    private Table gridTable;
    private List<Cell> gameCells;
    private List<Cell> hudCells;

    private ShapeRenderer shapeRenderer;
    private boolean showBorders = true;

    /**
     * Create a new GameScreen for a specific pixel art item
     * @param game The main game instance
     * @param pixelArtItem The pixel art item to render (must be loaded)
     */
    public GameScreen(ColoringGame game, PixelArtItem pixelArtItem) {
        this.game = game;
        this.assetManager = game.getAssetManager();
        this.pixelArtItem = pixelArtItem;
        this.gameCells = new ArrayList<>();
        this.hudCells = new ArrayList<>();
        this.shapeRenderer = new ShapeRenderer();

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
        gameplayAtlas = assetManager.get(AssetDescriptors.GAMEPLAY);

        // Get dimensions from pixel art data
        rows = pixelArtItem.getPixelArtData().height;
        columns = pixelArtItem.getPixelArtData().width;

        Gdx.app.log(TAG, "Grid dimensions: " + columns + "x" + rows);

        // Create game grid
        cellSize = Math.min(
            gameplayStage.getWidth() / columns,
            gameplayStage.getHeight() / rows
        ) * 0.9f; // 90% to leave some margin

        gridTable = createGameGrid(cellSize);
        gameplayStage.addActor(gridTable);

        // Create HUD (color palette)
        Actor hudGrid = createHudGrid();
        hudStage.addActor(hudGrid);

        // Create back button
        ImageButton backButton = createBackButton();
        hudStage.addActor(backButton);

        // Create border toggle button
        ImageButton borderToggleButton = createBorderToggleButton();
        hudStage.addActor(borderToggleButton);

        // Set up input processing
        setupInput();
    }

    private void setupInput() {
        GestureDetector gestureDetector = new GestureDetector(this);
        InputMultiplexer multiplexer = new InputMultiplexer(
            gestureDetector,
            hudStage,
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
        // Try to find a grid icon in the atlas, or create a simple texture
        TextureRegion gridIconRegion = gameplayAtlas.findRegion(RegionNames.ICON_ARROW_BACK);
        if (gridIconRegion == null) {
            gridIconRegion = new TextureRegion(new Texture("images/icon-back-arrow.jpg"));
        }

        TextureRegionDrawable gridIconDrawable = new TextureRegionDrawable(gridIconRegion);
        ImageButton borderToggleButton = new ImageButton(gridIconDrawable);

        // Position it next to the back button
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
        // Check if all cells are filled
        boolean allCellsFilled = true;
        for (Cell cell : gameCells) {
            if (cell.isEmpty()) {
                allCellsFilled = false;
                break;
            }
        }

        if (allCellsFilled) {
            Gdx.app.log(TAG, "Pixel art completed!");
            pixelArtItem.setCompleted(true);
            // TODO: Check if its regular or custom image
            GameManager.INSTANCE.incrementImagesCompleted();
        }

        // Return to gallery
        game.setScreen(new GalleryScreen(game));
    }

    private Table createGameGrid(float cellSize) {
        Table grid = new Table();
        grid.defaults().size(cellSize);
        grid.setFillParent(true);

        // Choose font based on grid size
        BitmapFont chosenFont = font16;

        int[][] pixelData = pixelArtItem.getPixelArtData().pixelData;
        Color[] paletteColors = pixelArtItem.getPaletteColors();

        // Create grid from bottom to top (for proper rendering)
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                final Cell cell = new Cell(this, chosenFont, false);
                cell.setSize(cellSize, cellSize);

                int colorId = pixelData[row][column];
                cell.setColorId(colorId);

                // Set the target color for grayscale background
                if (colorId > 0 && colorId < paletteColors.length) {
                    Color targetColor = paletteColors[colorId];
                    if (targetColor != null) {
                        cell.setTargetColor(targetColor);
                    }
                }

                cell.addListener(new ClickListener() {
                    @Override
                    public void clicked(InputEvent event, float x, float y) {
                        handleCellClick(cell);
                    }
                });

                grid.add(cell).size(cellSize, cellSize);
                gameCells.add(cell);
            }
            grid.row();
        }

        return grid;
    }

    private void handleCellClick(Cell cell) {
        if (cell.isEmpty() && cell.getColorId() == selectedColorId) {
            // Fill the cell
            cell.fill(selectedColor, selectedColorId);
            Gdx.app.log(TAG, "Cell filled with color " + selectedColorId);
        } else if (!cell.isEmpty() && cell.getColorId() == selectedColorId) {
            // Clear the cell
            cell.clear();
            Gdx.app.log(TAG, "Cell cleared");
        }
    }

    private Actor createHudGrid() {
        Table hudGrid = new Table();
        hudGrid.defaults().size(hudViewport.getScreenWidth() / 5f);
        hudGrid.setFillParent(true);
        hudGrid.bottom();

        Color[] paletteColors = pixelArtItem.getPaletteColors();

        // Calculate grid dimensions for palette
        int numColors = paletteColors.length - 1; // Exclude index 0 (null)
        int columns = 5;
        int rows = (int) Math.ceil((double) numColors / columns);

        // Cell size to fit exactly across the width
        float cellSize = hudViewport.getScreenWidth() / columns;

        int colorIndex = 1; // Start from 1 (palette indices are 1-based)

        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < columns; col++) {
                if (colorIndex >= paletteColors.length) {
                    break;
                }

                final Color cellColor = paletteColors[colorIndex];
                final int colorId = colorIndex;

                if (cellColor != null) {
                    final Cell colorCell = new Cell(this, font16, true);
                    colorCell.setSize(cellSize, cellSize);
                    colorCell.fill(cellColor, colorId);

                    colorCell.addListener(new ClickListener() {
                        @Override
                        public void clicked(InputEvent event, float x, float y) {
                            handleColorSelection(colorCell, cellColor, colorId);
                        }
                    });

                    // No padding - cells fit exactly
                    hudGrid.add(colorCell).size(cellSize, cellSize);
                    hudCells.add(colorCell);
                }

                colorIndex++;
            }
            hudGrid.row();
        }

        // Select first color by default
        if (!hudCells.isEmpty()) {
            Cell firstCell = hudCells.get(0);
            handleColorSelection(firstCell, paletteColors[1], 1);
        }

        return hudGrid;
    }

    private void handleColorSelection(Cell colorCell, Color color, int colorId) {
        // Deselect all HUD cells
        for (Cell cell : hudCells) {
            cell.setSelected(false);
        }

        // Select the clicked cell
        selectedColor = color;
        selectedColorId = colorId;
        colorCell.setSelected(true);

        Gdx.app.log(TAG, "Selected color: " + colorId);
    }

    // Updated drawCellBorders with dynamic border width based on zoom
    private void drawCellBorders() {
        if (!showBorders) {
            return;
        }

        // Calculate dynamic border width based on zoom
        // At ZOOM_MAX (1.5f), no borders (0)
        // At ZOOM_MIN (0.3f), full BORDER_WIDTH
        float zoomRange = ZOOM_MAX - ZOOM_MIN;
        float zoomProgress = (ZOOM_MAX - currentZoom) / zoomRange;
        float dynamicBorderWidth = BORDER_WIDTH * MathUtils.clamp(zoomProgress, 0f, 1f);

        // Don't draw if border would be invisible
        if (dynamicBorderWidth < 0.05f) {
            return;
        }

        shapeRenderer.setProjectionMatrix(gameplayStage.getCamera().combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(BORDER_COLOR);

        for (Cell cell : gameCells) {
            if (cell.isEmpty()) {
                float x = cell.getX();
                float y = cell.getY();
                float width = cell.getWidth();
                float height = cell.getHeight();

                // Draw borders with dynamic width
                // Top border
                shapeRenderer.rect(x, y + height - dynamicBorderWidth, width, dynamicBorderWidth);
                // Bottom border
                shapeRenderer.rect(x, y, width, dynamicBorderWidth);
                // Left border
                shapeRenderer.rect(x, y, dynamicBorderWidth, height);
                // Right border
                shapeRenderer.rect(x + width - dynamicBorderWidth, y, dynamicBorderWidth, height);
            }
        }

        shapeRenderer.end();
    }

    @Override
    public void resize(int width, int height) {
        gameplayViewport.update(width, height, true);
        hudViewport.update(width, height, true);
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(COLOR_BACKGROUND);

        // Update and draw gameplay stage
        gameplayStage.act(delta);
        gameplayStage.getViewport().apply();
        gameplayStage.draw();

        // Draw borders for empty cells (if enabled)
        drawCellBorders();

        // Update and draw HUD stage
        hudStage.act(delta);
        hudStage.getViewport().apply();
        hudStage.draw();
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
        if (shapeRenderer != null) {
            shapeRenderer.dispose();
        }
    }

    // ==================== GESTURE DETECTION ====================

    @Override
    public boolean pinch(Vector2 initialPointer1, Vector2 initialPointer2, Vector2 pointer1, Vector2 pointer2) {
        float initialDistance = initialPointer1.dst(initialPointer2);
        float currentDistance = pointer1.dst(pointer2);

        float zoomFactor = 1 + (currentDistance - initialDistance) / initialDistance * ZOOM_SPEED;
        currentZoom = Math.max(ZOOM_MIN, Math.min(ZOOM_MAX, currentZoom / zoomFactor));

        ((OrthographicCamera) gameplayViewport.getCamera()).zoom = currentZoom;
        gameplayViewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), false);

        return true;
    }

    @Override
    public boolean pan(float x, float y, float deltaX, float deltaY) {
        OrthographicCamera camera = (OrthographicCamera) gameplayViewport.getCamera();

        camera.translate(-deltaX * PAN_SPEED / camera.zoom, deltaY * PAN_SPEED / camera.zoom);

        // Get the actual grid bounds from the gridTable
        float gridWidth = gridTable.getWidth();
        float gridHeight = gridTable.getHeight();
        float gridX = gridTable.getX();
        float gridY = gridTable.getY();

        // Calculate camera's visible area
        float cameraHalfWidth = camera.viewportWidth * camera.zoom / 2;
        float cameraHalfHeight = camera.viewportHeight * camera.zoom / 2;

        // Calculate grid center
        float gridCenterX = gridX + gridWidth / 2;
        float gridCenterY = gridY + gridHeight / 2;

        // Only clamp if zoomed in enough that panning makes sense
        if (cameraHalfWidth * 2 < gridWidth) {
            // Clamp relative to grid position
            float minX = gridX + cameraHalfWidth;
            float maxX = gridX + gridWidth - cameraHalfWidth;
            camera.position.x = MathUtils.clamp(camera.position.x, minX, maxX);
        } else {
            // Center on grid when zoomed out
            camera.position.x = gridCenterX;
        }

        if (cameraHalfHeight * 2 < gridHeight) {
            // Clamp relative to grid position
            float minY = gridY + cameraHalfHeight;
            float maxY = gridY + gridHeight - cameraHalfHeight;
            camera.position.y = MathUtils.clamp(camera.position.y, minY, maxY);
        } else {
            // Center on grid when zoomed out
            camera.position.y = gridCenterY;
        }

        camera.update();
        return true;
    }

    // Unused GestureListener methods
    @Override
    public boolean zoom(float initialDistance, float distance) { return false; }

    @Override
    public boolean touchDown(float x, float y, int pointer, int button) { return false; }

    @Override
    public boolean tap(float x, float y, int count, int button) { return false; }

    @Override
    public boolean longPress(float x, float y) { return false; }

    @Override
    public boolean fling(float velocityX, float velocityY, int button) { return false; }

    @Override
    public boolean panStop(float x, float y, int pointer, int button) { return false; }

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
}
