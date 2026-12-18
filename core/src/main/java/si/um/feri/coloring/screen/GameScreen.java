package si.um.feri.coloring.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.input.GestureDetector;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

import si.um.feri.coloring.ColoringGame;
import si.um.feri.coloring.assets.AssetDescriptors;
import si.um.feri.coloring.assets.RegionNames;
import si.um.feri.coloring.common.GameManager;
import si.um.feri.coloring.common.GameSettings;
import si.um.feri.coloring.common.ProgressManager;
import si.um.feri.coloring.controller.GameScreenGestureController;
import si.um.feri.coloring.model.PixelArtItem;
import si.um.feri.coloring.common.Sounds;
import si.um.feri.coloring.ui.Card;
import si.um.feri.coloring.ui.Confetti;
import si.um.feri.coloring.ui.PixelButton;
import si.um.feri.coloring.ui.Popup;
import si.um.feri.coloring.ui.Theme;
import si.um.feri.coloring.ui.UiDrawables;
import si.um.feri.coloring.ui.gameplay.Cell;
import si.um.feri.coloring.ui.gameplay.GameTopBar;
import si.um.feri.coloring.ui.gameplay.PaintSplash;
import si.um.feri.coloring.controller.GameScreenHudController;
import si.um.feri.coloring.util.UiScale;

public class GameScreen extends ScreenAdapter {

    private static final String TAG = GameScreen.class.getSimpleName();

    // Zoom and visual constants
    private static final float MIN_CELL_SIZE = 60f;
    private static final float BORDER_WIDTH = 1f;
    private static final Color BORDER_COLOR = new Color(0.42f, 0.31f, 0.55f, 0.25f);
    private static final Color NUMBER_COLOR = new Color(0.24f, 0.2f, 0.31f, 0.8f);
    private static final float NUMBERS_VISIBLE_ZOOM = 1.2f;
    private static final float TOP_BAR_MARGIN = 24f;
    private static final float WAVE_DURATION = 1.2f;
    private static final float POPUP_DELAY = 1.8f;
    private static final float BORDER_VISIBLE_ZOOM = 0.7f;

    private final ColoringGame game;
    private final AssetManager assetManager;
    private final PixelArtItem pixelArtItem;

    private Viewport gameplayViewport;
    private ScreenViewport hudViewport;

    private Stage hudStage;
    private TextureRegion whitePixelRegion;

    private BitmapFont cellFont;
    private TextureAtlas gameplayAtlas;

    private Color selectedColor = Color.WHITE;
    private int selectedColorId = 0;

    private final float worldPaddingSides = 0.08f;
    private final float worldPaddingBottom = 0.4f;

    private int rows;
    private int columns;
    private float cellSize;

    private Cell[] cells; // row by row, the cell at (row, column) is cells[row * columns + column]
    private final Array<Cell> animatingCells = new Array<>(false, 64);
    private float gridLeft;
    private float gridBottom;
    private GlyphLayout[] numberLayouts; // the number of each color, laid out once

    // Cells the camera can see, updated every frame before drawing
    private int firstVisibleRow;
    private int lastVisibleRow;
    private int firstVisibleColumn;
    private int lastVisibleColumn;
    private final Vector2 touchPoint = new Vector2();

    private boolean showBorders;

    private GameScreenGestureController gestureController;
    private GameScreenHudController gameScreenHudController;
    private GameTopBar topBar;
    private Confetti confetti;
    private final PaintSplash paintSplash = new PaintSplash();
    private Texture finishedPictureTexture;

    // How many cells of each palette color are still empty
    private int[] remainingByColor;
    private float secondsSinceLastTick;

    public GameScreen(ColoringGame game, PixelArtItem pixelArtItem) {
        this.game = game;
        this.assetManager = game.getAssetManager();
        this.pixelArtItem = pixelArtItem;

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
        gameplayViewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
        hudViewport = new ScreenViewport();
        hudViewport.setUnitsPerPixel(UiScale.unitsPerPixel(Gdx.graphics.getWidth(), Gdx.graphics.getHeight()));

        hudStage = new Stage(hudViewport, game.getBatch());

        cellFont = assetManager.get(AssetDescriptors.FONT16);
        gameplayAtlas = assetManager.get(AssetDescriptors.GAMEPLAY);

        showBorders = GameSettings.isShowGrid();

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
        float worldWidth = gameplayViewport.getWorldWidth();
        float worldHeight = gameplayViewport.getWorldHeight();
        float screenFitCellSize = Math.min(worldWidth / columns, worldHeight / rows) * 0.85f;

        cellSize = Math.max(MIN_CELL_SIZE, screenFitCellSize);

        OrthographicCamera camera = (OrthographicCamera) gameplayViewport.getCamera();
        camera.position.set(worldWidth / 2, worldHeight / 2, 0);
        camera.update();

        // The picture is centered in the world
        gridLeft = (worldWidth - columns * cellSize) / 2f;
        gridBottom = (worldHeight - rows * cellSize) / 2f;

        remainingByColor = new int[pixelArtItem.getPaletteColors().length];
        createCells();
        createNumberLayouts();

        // Create HUD (top bar and color palette), this also creates the gesture controller
        createTopBar();
        createHud();
        centerPictureBetweenHud();
        markFinishedColors();

        confetti = new Confetti();
        hudStage.addActor(confetti);

        // Set up input processing
        setupInput();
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

        // Android back button, and mouse wheel zoom for playing on desktop
        InputAdapter keysAndWheel = new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                if (keycode == Input.Keys.BACK) {
                    handleBackButton();
                    return true;
                }
                return false;
            }

            @Override
            public boolean scrolled(float amountX, float amountY) {
                gestureController.zoomAt(Gdx.input.getX(), Gdx.input.getY(), amountY);
                return true;
            }
        };

        InputMultiplexer multiplexer = new InputMultiplexer(
            hudStage,
            keysAndWheel,
            gestureDetector
        );
        Gdx.input.setInputProcessor(multiplexer);
    }

    private void createTopBar() {
        TextureAtlas icons = assetManager.get(AssetDescriptors.ICON);
        topBar = new GameTopBar(
            icons.findRegion(RegionNames.BACK_ICON),
            assetManager.get(AssetDescriptors.FONT48),
            GameSettings.isShowProgress()
        );
        topBar.setProgress(pixelArtItem);

        topBar.getBackButton().addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                handleBackButton();
            }
        });

        Table root = new Table();
        root.setFillParent(true);
        root.top().pad(TOP_BAR_MARGIN);
        root.padTop(TOP_BAR_MARGIN + UiScale.safeTop(hudViewport)); // stay below the notch
        root.add(topBar).expandX().fillX();
        hudStage.addActor(root);
    }

    /**
     * The palette is taller than the top bar, so a picture in the middle of the screen would sit too low.
     * Move it up so it is centered in the free space between them.
     */
    private void centerPictureBetweenHud() {
        float paletteHeight = gameScreenHudController.getHeight();
        float topBarHeight = topBar.getPrefHeight() + TOP_BAR_MARGIN * 2 + UiScale.safeTop(hudViewport);
        float offsetInPixels = (paletteHeight - topBarHeight) / 2f / hudViewport.getUnitsPerPixel();
        gestureController.setVerticalOffset(offsetInPixels);
    }

    /** Called by the gesture controller when the player colors a cell. */
    public void onCellFilled(Cell cell, int colorId) {
        paintSplash.splash(getCellX(cell) + cellSize / 2, getCellY(cell) + cellSize / 2,
            cellSize, cell.getPaintColor());
        if (!animatingCells.contains(cell, true)) {
            animatingCells.add(cell);
        }

        remainingByColor[colorId]--;
        topBar.setProgress(pixelArtItem);

        if (remainingByColor[colorId] == 0) {
            gameScreenHudController.setColorDone(colorId, true);
            selectNextUnfinishedColor(colorId);
        }

        if (!pixelArtItem.isCompleted() && pixelArtItem.isFullyColored()) {
            completePicture();
        }
    }

    /** Called by the gesture controller when the player clears a cell. */
    public void onCellCleared(int colorId) {
        remainingByColor[colorId]++;
        gameScreenHudController.setColorDone(colorId, false);
        topBar.setProgress(pixelArtItem);
    }

    /** Count the empty cells of each color and mark the colors that are already finished. */
    private void markFinishedColors() {
        for (int colorId = 1; colorId < remainingByColor.length; colorId++) {
            if (remainingByColor[colorId] == 0) {
                gameScreenHudController.setColorDone(colorId, true);
            }
        }
        if (remainingByColor[selectedColorId] == 0) {
            selectNextUnfinishedColor(selectedColorId);
        }
    }

    /** When a color is finished, jump to the next color that still has empty cells. */
    private void selectNextUnfinishedColor(int finishedColorId) {
        for (int i = 1; i < remainingByColor.length; i++) {
            int colorId = (finishedColorId + i - 1) % (remainingByColor.length - 1) + 1;
            if (remainingByColor[colorId] > 0) {
                gameScreenHudController.selectColor(colorId);
                return;
            }
        }
    }

    private void markCompleted() {
        pixelArtItem.setCompleted(true);
        GameManager.INSTANCE.incrementImagesCompleted();
        ProgressManager.INSTANCE.saveProgress(pixelArtItem);
    }

    private void completePicture() {
        int levelBefore = GameManager.INSTANCE.getLevel();
        int xpBefore = GameManager.INSTANCE.getTotalXPEarned();
        markCompleted();
        final int xpEarned = GameManager.INSTANCE.getTotalXPEarned() - xpBefore;
        final boolean leveledUp = GameManager.INSTANCE.getLevel() > levelBefore;

        topBar.setProgress(pixelArtItem);
        gestureController.zoomToFit();
        Sounds.complete();
        startFinishWave();
        confetti.burst(120, hudViewport.getWorldWidth(), hudViewport.getWorldHeight(), getPictureColors());

        hudStage.addAction(Actions.delay(POPUP_DELAY, Actions.run(new Runnable() {
            @Override
            public void run() {
                showCompletionPopup(xpEarned, leveledUp);
            }
        })));
    }

    /** Every cell pops, one ring after another, starting from the middle of the picture. */
    private void startFinishWave() {
        float centerRow = (rows - 1) / 2f;
        float centerColumn = (columns - 1) / 2f;
        float maxDistance = (float) Math.hypot(centerRow, centerColumn);

        animatingCells.clear();
        for (Cell cell : cells) {
            float distance = (float) Math.hypot(cell.getRow() - centerRow, cell.getColumn() - centerColumn);
            cell.popAfter(distance / maxDistance * WAVE_DURATION);
            animatingCells.add(cell);
        }
    }

    /** The picture's own colors, for the confetti. Index 0 of the palette is the empty background. */
    private Color[] getPictureColors() {
        Color[] palette = pixelArtItem.getPaletteColors();
        Color[] colors = new Color[palette.length - 1];
        System.arraycopy(palette, 1, colors, 0, colors.length);
        return colors;
    }

    private void showCompletionPopup(int xpEarned, boolean leveledUp) {
        final Popup popup = new Popup();
        Card card = popup.getCard();

        Image picture = new Image(getFinishedPictureTexture());
        Table frame = new Table();
        frame.setBackground(UiDrawables.pixelBox(Theme.SURFACE_SOFT, 8));
        frame.add(picture).size(440).pad(24);
        card.add(frame).row();

        card.add(new Label("Picture finished!", new Label.LabelStyle(assetManager.get(AssetDescriptors.BOLD72), Theme.INK)))
            .padTop(40).row();

        Table reward = new Table();
        reward.setBackground(UiDrawables.pixelBox(Theme.PEACH_SOFT, 6));
        reward.add(new Label("+" + xpEarned + " XP", new Label.LabelStyle(assetManager.get(AssetDescriptors.FONT48), Theme.PEACH_DEEP)))
            .pad(16, 36, 18, 36);
        card.add(reward).padTop(24).row();

        if (leveledUp) {
            Sounds.levelUp();
            String text = "You reached level " + GameManager.INSTANCE.getLevel() + "!";
            card.add(new Label(text, new Label.LabelStyle(assetManager.get(AssetDescriptors.TEXT40), Theme.INK_SOFT)))
                .padTop(16).row();
        }

        PixelButton backToGallery = PixelButton.primary("Back to Gallery", assetManager.get(AssetDescriptors.BOLD44));
        backToGallery.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                handleBackButton();
            }
        });
        PixelButton keepLooking = PixelButton.secondary("Keep looking", assetManager.get(AssetDescriptors.BOLD44));
        keepLooking.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                popup.close();
            }
        });

        card.add(backToGallery).expandX().fillX().padTop(44).row();
        card.add(keepLooking).expandX().fillX().padTop(16);

        popup.show(hudStage);
        confetti.toFront();
    }

    /** The finished picture in full color, for the completion popup. */
    private Texture getFinishedPictureTexture() {
        if (finishedPictureTexture == null) {
            int[][] pixelData = pixelArtItem.getPixelArtData().pixelData;
            Color[] palette = pixelArtItem.getPaletteColors();

            Pixmap pixmap = new Pixmap(columns, rows, Pixmap.Format.RGBA8888);
            pixmap.setBlending(Pixmap.Blending.None);
            for (int row = 0; row < rows; row++) {
                for (int column = 0; column < columns; column++) {
                    int colorId = pixelData[row][column];
                    pixmap.setColor(colorId > 0 ? palette[colorId] : Color.CLEAR);
                    pixmap.drawPixel(column, row);
                }
            }
            finishedPictureTexture = new Texture(pixmap);
            pixmap.dispose();
        }
        return finishedPictureTexture;
    }

    private void handleBackButton() {
        // An old save can be fully colored without being marked as completed
        if (!pixelArtItem.isCompleted() && pixelArtItem.isFullyColored()) {
            markCompleted();
        }

        // Save progress before leaving
        ProgressManager.INSTANCE.saveProgress(pixelArtItem);
        GameManager.INSTANCE.saveProgress();

        // Navigate based on completion percentage
        if (pixelArtItem.getCompletionPercentage() > 0f) {
            game.setScreen(game.getGalleryScreen());
        } else {
            Gdx.app.log(TAG, "Returning to Library (no progress made)");
            game.setScreen(game.getLibraryScreen());
        }
    }

    private void createCells() {
        int[][] pixelData = pixelArtItem.getPixelArtData().pixelData;
        Color[] paletteColors = pixelArtItem.getPaletteColors();

        cells = new Cell[rows * columns];
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                int colorId = pixelData[row][column];
                Color targetColor = colorId > 0 && colorId < paletteColors.length ? paletteColors[colorId] : null;
                Cell cell = new Cell(row, column, colorId, targetColor);

                // Restore user progress
                if (pixelArtItem.isPixelColored(row, column)) {
                    Integer savedColorId = pixelArtItem.getPixelColorId(row, column);
                    if (savedColorId != null && savedColorId < paletteColors.length && paletteColors[savedColorId] != null) {
                        cell.fillWithoutAnimation(paletteColors[savedColorId]);
                    }
                }

                if (colorId > 0 && cell.isEmpty()) {
                    remainingByColor[colorId]++;
                }
                cells[row * columns + column] = cell;
            }
        }
    }

    private void createNumberLayouts() {
        cellFont.setColor(NUMBER_COLOR);
        numberLayouts = new GlyphLayout[pixelArtItem.getPaletteColors().length];
        for (int colorId = 1; colorId < numberLayouts.length; colorId++) {
            numberLayouts[colorId] = new GlyphLayout(cellFont, String.valueOf(colorId));
        }
    }

    /** The cell under a point on the screen, or null if the point is outside the picture. */
    public Cell findCellAt(float screenX, float screenY) {
        gameplayViewport.unproject(touchPoint.set(screenX, screenY));
        int column = (int) Math.floor((touchPoint.x - gridLeft) / cellSize);
        int rowFromBottom = (int) Math.floor((touchPoint.y - gridBottom) / cellSize);
        if (column < 0 || column >= columns || rowFromBottom < 0 || rowFromBottom >= rows) {
            return null;
        }
        return cells[(rows - 1 - rowFromBottom) * columns + column];
    }

    // Row 0 is the top row of the picture
    private float getCellX(Cell cell) {
        return gridLeft + cell.getColumn() * cellSize;
    }

    private float getCellY(Cell cell) {
        return gridBottom + (rows - 1 - cell.getRow()) * cellSize;
    }

    private void createHud() {
        gameScreenHudController = new GameScreenHudController(
            hudViewport,
            assetManager.get(AssetDescriptors.BOLD44),
            assetManager.get(AssetDescriptors.BOLD44),
            assetManager.get(AssetDescriptors.ICON).findRegion(RegionNames.CHECK_ICON),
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
            hudStage,
            pixelArtItem,
            this.rows,
            this.columns,
            this.cellSize,
            worldPaddingSides,
            worldPaddingBottom
        );
    }

    @Override
    public void resize(int width, int height) {
        gameplayViewport.update(width, height, true);
        UiScale.update(hudViewport, width, height);
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(Theme.PAPER);

        countTimeColoring(delta);
        gestureController.update(delta);
        updateAnimatingCells(delta);
        paintSplash.update(delta, cellSize);

        gameplayViewport.apply();
        Batch batch = game.getBatch();
        batch.setProjectionMatrix(gameplayViewport.getCamera().combined);
        batch.begin();
        findVisibleCells();
        drawCells(batch);
        drawNumbers(batch);
        drawCellBorders(batch);
        paintSplash.draw(batch, whitePixelRegion);
        batch.setColor(Color.WHITE);
        batch.end();

        if (gameScreenHudController != null) {
            gameScreenHudController.update(delta);
        }

        hudStage.act(delta);
        hudStage.getViewport().apply();
        hudStage.draw();
    }

    /** Adds one second to the "time coloring" stat for every second spent on this screen. */
    private void countTimeColoring(float delta) {
        secondsSinceLastTick += delta;
        while (secondsSinceLastTick >= 1f) {
            secondsSinceLastTick -= 1f;
            GameManager.INSTANCE.incrementTimeSpentColoring();
        }
    }

    /** Only the few cells that were just painted, or are in the finish wave, need updating. */
    private void updateAnimatingCells(float delta) {
        for (int i = animatingCells.size - 1; i >= 0; i--) {
            if (!animatingCells.get(i).update(delta)) {
                animatingCells.removeIndex(i);
            }
        }
    }

    /** Works out which rows and columns are on screen, so only those get drawn. */
    private void findVisibleCells() {
        OrthographicCamera camera = (OrthographicCamera) gameplayViewport.getCamera();
        float halfWidth = camera.viewportWidth * camera.zoom / 2f;
        float halfHeight = camera.viewportHeight * camera.zoom / 2f;

        // One extra cell on each side, the finish wave makes cells a bit bigger than they are
        firstVisibleColumn = (int) Math.floor((camera.position.x - halfWidth - gridLeft) / cellSize) - 1;
        lastVisibleColumn = (int) Math.floor((camera.position.x + halfWidth - gridLeft) / cellSize) + 1;
        int bottomRow = (int) Math.floor((camera.position.y - halfHeight - gridBottom) / cellSize) - 1;
        int topRow = (int) Math.floor((camera.position.y + halfHeight - gridBottom) / cellSize) + 1;

        firstVisibleColumn = MathUtils.clamp(firstVisibleColumn, 0, columns - 1);
        lastVisibleColumn = MathUtils.clamp(lastVisibleColumn, 0, columns - 1);
        // Rows count from the top of the picture
        firstVisibleRow = MathUtils.clamp(rows - 1 - topRow, 0, rows - 1);
        lastVisibleRow = MathUtils.clamp(rows - 1 - bottomRow, 0, rows - 1);
    }

    private void drawCells(Batch batch) {
        // Empty cells are white when zoomed in and fade to their grey shade when zoomed out
        float greyAmount = MathUtils.clamp((getCurrentZoom() - 0.6f) / 0.9f, 0f, 1f);

        for (int row = firstVisibleRow; row <= lastVisibleRow; row++) {
            for (int column = firstVisibleColumn; column <= lastVisibleColumn; column++) {
                Cell cell = cells[row * columns + column];
                if (cell.getColorId() == 0) {
                    continue; // background around the picture, the paper shows through
                }

                float x = getCellX(cell);
                float y = getCellY(cell);

                // Fresh paint spreads over the empty cell, so the empty cell is drawn under it
                if (cell.isEmpty() || cell.isFilling()) {
                    float shade = MathUtils.lerp(1f, cell.getGrey(), greyAmount);
                    if (cell.getColorId() == selectedColorId) {
                        shade *= 0.8f; // cells of the selected color are a bit darker, so they are easy to find
                    }
                    batch.setColor(shade, shade, shade, 1f);
                    batch.draw(whitePixelRegion, x, y, cellSize, cellSize);
                }

                if (!cell.isEmpty()) {
                    // Fresh paint spreads from the middle of the cell, and the finish wave pops cells
                    float size = cellSize * cell.getPopScale() * cell.getFillScale();
                    float offset = (cellSize - size) / 2;
                    batch.setColor(cell.getPaintColor());
                    batch.draw(whitePixelRegion, x + offset, y + offset, size, size);

                    // Fresh paint shines a little and dries to its real color
                    if (cell.isFilling()) {
                        batch.setColor(1f, 1f, 1f, 0.35f * (1f - cell.getFillProgress()));
                        batch.draw(whitePixelRegion, x + offset, y + offset, size, size);
                    }
                }
            }
        }
    }

    private void drawNumbers(Batch batch) {
        if (getCurrentZoom() > NUMBERS_VISIBLE_ZOOM) {
            return; // too small to read when zoomed out
        }

        cellFont.setColor(NUMBER_COLOR);
        for (int row = firstVisibleRow; row <= lastVisibleRow; row++) {
            for (int column = firstVisibleColumn; column <= lastVisibleColumn; column++) {
                Cell cell = cells[row * columns + column];
                if (cell.getColorId() > 0 && cell.isEmpty()) {
                    GlyphLayout layout = numberLayouts[cell.getColorId()];
                    cellFont.draw(batch, layout,
                        getCellX(cell) + (cellSize - layout.width) / 2,
                        getCellY(cell) + (cellSize + layout.height) / 2);
                }
            }
        }
    }

    private void drawCellBorders(Batch batch) {
        if (!showBorders || getCurrentZoom() > BORDER_VISIBLE_ZOOM) {
            return;
        }

        float zoomProgress = (BORDER_VISIBLE_ZOOM - getCurrentZoom()) / BORDER_VISIBLE_ZOOM;
        float width = Math.max(0.8f, BORDER_WIDTH * MathUtils.clamp(zoomProgress, 0.3f, 1f));

        batch.setColor(BORDER_COLOR);
        for (int row = firstVisibleRow; row <= lastVisibleRow; row++) {
            for (int column = firstVisibleColumn; column <= lastVisibleColumn; column++) {
                Cell cell = cells[row * columns + column];
                if (cell.getColorId() > 0 && cell.isEmpty()) {
                    float x = getCellX(cell);
                    float y = getCellY(cell);
                    batch.draw(whitePixelRegion, x, y + cellSize - width, cellSize, width);
                    batch.draw(whitePixelRegion, x, y, cellSize, width);
                    batch.draw(whitePixelRegion, x, y, width, cellSize);
                    batch.draw(whitePixelRegion, x + cellSize - width, y, width, cellSize);
                }
            }
        }
    }

    @Override
    public void hide() {
        Gdx.app.log(TAG, "Screen hidden - disabling back button catch");
        Gdx.input.setCatchKey(Input.Keys.BACK, false);
        dispose();
    }

    @Override
    public void dispose() {
        if (hudStage != null) {
            hudStage.dispose();
        }
        if (finishedPictureTexture != null) {
            finishedPictureTexture.dispose();
        }
    }

    // Public API for gesture controller
    public Color getSelectedColor() {
        return selectedColor;
    }

    public int getSelectedColorId() {
        return selectedColorId;
    }

    public float getCurrentZoom() {
        return gestureController != null ? gestureController.getCurrentZoom() : 1.0f;
    }
}
