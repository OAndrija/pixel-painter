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
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.input.GestureDetector;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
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
    private static final float TOP_BAR_MARGIN = 24f;
    private static final float WAVE_DURATION = 1.2f;
    private static final float POPUP_DELAY = 1.8f;
    private static final float BORDER_VISIBLE_ZOOM = 0.7f;

    private final ColoringGame game;
    private final AssetManager assetManager;
    private final PixelArtItem pixelArtItem;

    private Viewport gameplayViewport;
    private ScreenViewport hudViewport;

    private Stage gameplayStage;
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

    private Table gridTable;
    private List<Cell> gameCells;

    private Texture borderTexture;
    private boolean showBorders;

    private GameScreenGestureController gestureController;
    private GameScreenHudController gameScreenHudController;
    private GameTopBar topBar;
    private Confetti confetti;
    private final PaintSplash paintSplash = new PaintSplash();
    private final Color emptyColor = new Color();
    private Texture finishedPictureTexture;

    // How many cells of each palette color are still empty
    private int[] remainingByColor;
    private float secondsSinceLastTick;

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

        cellFont = assetManager.get(AssetDescriptors.FONT16);
        gameplayAtlas = assetManager.get(AssetDescriptors.GAMEPLAY);

        createBorderTexture();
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
        float screenFitCellSize = Math.min(
            gameplayStage.getWidth() / columns,
            gameplayStage.getHeight() / rows
        ) * 0.85f;

        cellSize = Math.max(MIN_CELL_SIZE, screenFitCellSize);

        OrthographicCamera camera = (OrthographicCamera) gameplayViewport.getCamera();
        camera.position.set(gameplayStage.getWidth() / 2, gameplayStage.getHeight() / 2, 0);
        camera.update();

        // Create game grid
        remainingByColor = new int[pixelArtItem.getPaletteColors().length];
        gridTable = createGameGrid(cellSize);
        gameplayStage.addActor(gridTable);

        // Create HUD (top bar and color palette), this also creates the gesture controller
        createTopBar();
        createHud();
        centerPictureBetweenHud();
        markFinishedColors();

        confetti = new Confetti();
        hudStage.addActor(confetti);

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

        // Mouse wheel zoom, for playing on desktop
        InputAdapter mouseWheel = new InputAdapter() {
            @Override
            public boolean scrolled(float amountX, float amountY) {
                gestureController.zoomAt(Gdx.input.getX(), Gdx.input.getY(), amountY);
                return true;
            }
        };

        InputMultiplexer multiplexer = new InputMultiplexer(
            hudStage,
            mouseWheel,
            gestureDetector,
            gameplayStage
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
        paintSplash.splash(cell.getX() + cell.getWidth() / 2, cell.getY() + cell.getHeight() / 2,
            cell.getWidth(), cell.getColor());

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

        for (int i = 0; i < gameCells.size(); i++) {
            int row = i / columns;
            int column = i % columns;
            float distance = (float) Math.hypot(row - centerRow, column - centerColumn);
            gameCells.get(i).popAfter(distance / maxDistance * WAVE_DURATION);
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

                final Cell cell = new Cell(this, cellFont, cellFont, false);
                cell.setSize(cellSize, cellSize);

                int colorId = pixelData[row][column];
                cell.setColorId(colorId);
                if (colorId > 0 && !pixelArtItem.isPixelColored(row, column)) {
                    remainingByColor[colorId]++;
                }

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
                            cell.fillWithoutPop(savedColor, savedColorId);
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
            assetManager.get(AssetDescriptors.BOLD44),
            assetManager.get(AssetDescriptors.BOLD44),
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
            if (cell.isEmpty() && cell.getColorId() > 0) {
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
        ScreenUtils.clear(Theme.PAPER);

        countTimeColoring(delta);
        gestureController.update(delta);

        gameplayStage.act(delta);
        gameplayStage.getViewport().apply();

        drawCellBackgroundsBatched();

        gameplayStage.draw();

        drawCellBorders();

        paintSplash.update(delta, cellSize);
        game.getBatch().setProjectionMatrix(gameplayStage.getCamera().combined);
        game.getBatch().begin();
        paintSplash.draw(game.getBatch(), whitePixelRegion);
        game.getBatch().end();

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
            if (cell.getColorId() == 0) {
                continue; // background around the picture, the paper shows through
            }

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

        // Cells that were just colored still show their old color under the spreading paint
        for (int i = 0, n = visibleCells.size; i < n; i++) {
            Cell cell = visibleCells.get(i);
            if (cell.isFilling()) {
                game.getBatch().setColor(cell.getEmptyColor(currentZoom, emptyColor));
                game.getBatch().draw(whitePixelRegion, cell.getX(), cell.getY(), cell.getWidth(), cell.getHeight());
            }
        }

        for (ObjectMap.Entry<Color, Array<Cell>> entry : cellsByColor) {
            Color color = entry.key;
            Array<Cell> cells = entry.value;

            game.getBatch().setColor(color);

            for (int i = 0, n = cells.size; i < n; i++) {
                Cell cell = cells.get(i);

                // Fresh paint spreads from the middle of the cell, and the finish wave pops cells
                float scale = cell.getPopScale() * cell.getFillScale();
                float width = cell.getWidth() * scale;
                float height = cell.getHeight() * scale;
                game.getBatch().draw(whitePixelRegion,
                    cell.getX() - (width - cell.getWidth()) / 2, cell.getY() - (height - cell.getHeight()) / 2,
                    width, height);
            }

            cellArrayPool.add(cells);
        }

        // Fresh paint shines a little and dries to its real color
        for (int i = 0, n = visibleCells.size; i < n; i++) {
            Cell cell = visibleCells.get(i);
            if (cell.isFilling()) {
                float shine = 0.35f * (1f - cell.getFillProgress());
                float size = cell.getWidth() * cell.getFillScale();
                float offset = (cell.getWidth() - size) / 2;
                game.getBatch().setColor(1f, 1f, 1f, shine);
                game.getBatch().draw(whitePixelRegion, cell.getX() + offset, cell.getY() + offset, size, size);
            }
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
        if (finishedPictureTexture != null) {
            finishedPictureTexture.dispose();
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

    public TextureRegion getCheckIcon() {
        return assetManager.get(AssetDescriptors.ICON).findRegion(RegionNames.CHECK_ICON);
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
