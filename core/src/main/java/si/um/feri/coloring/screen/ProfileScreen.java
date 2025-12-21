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
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.ScreenUtils;

import si.um.feri.coloring.ColoringGame;
import si.um.feri.coloring.assets.AssetDescriptors;
import si.um.feri.coloring.assets.RegionNames;
import si.um.feri.coloring.common.GameManager;
import si.um.feri.coloring.ui.navigation.BottomNavBar;

public class ProfileScreen extends ScreenAdapter {

    private static final String TAG = ProfileScreen.class.getSimpleName();

    // ==================== COLOR CONSTANTS ====================
    private static final Color COLOR_BACKGROUND_CLEAR = new Color(0.95f, 0.95f, 0.96f, 1f);
    private static final Color COLOR_WHITE = Color.WHITE;
    private static final Color COLOR_ROW_BACKGROUND = new Color(0.96f, 0.96f, 0.97f, 1f);
    private static final Color COLOR_ROW_PRESSED = new Color(0.88f, 0.92f, 0.98f, 1f);
    private static final Color COLOR_PRIMARY_BLUE = new Color(64 / 255f, 95 / 255f, 218 / 255f, 1f);
    private static final Color COLOR_DARK_GRAY = new Color(0.2f, 0.2f, 0.22f, 1f);
    private static final Color COLOR_BORDER_BLACK = new Color(0.15f, 0.15f, 0.15f, 1f);
    private static final Color COLOR_TEXT_PRIMARY = new Color(0.25f, 0.25f, 0.25f, 1f);
    private static final Color COLOR_TEXT_SECONDARY = new Color(0.45f, 0.45f, 0.5f, 1f);
    private static final Color COLOR_TEXT_DARK = new Color(0.15f, 0.15f, 0.15f, 1f);
    private static final Color COLOR_TEXT_MEDIUM = new Color(0.2f, 0.2f, 0.2f, 1f);
    private static final Color COLOR_TEXT_XP = new Color(0.35f, 0.35f, 0.4f, 1f);

    // ==================== SIZE CONSTANTS ====================
    // Circular backgrounds
    private static final int CIRCULAR_BACKGROUND_SIZE = 90;

    // Pill background
    private static final int PILL_HEIGHT = 110;
    private static final int PILL_WIDTH = 350;

    // Level circle
    private static final int LEVEL_CIRCLE_SIZE = 400;
    private static final int LEVEL_CIRCLE_BORDER_WIDTH = 8;

    // Multipliers for UI elements (relative to verticalUnit)
    private static final float HORIZONTAL_PAD_MULTIPLIER = 0.02f;
    private static final float VERTICAL_UNIT_MULTIPLIER = 0.015f;

    private static final float HEADER_TOP_PAD = 2f;
    private static final float HEADER_ICON_SIZE = 2f;
    private static final float HEADER_SETTINGS_BG_SIZE = 3.2f;
    private static final float HEADER_XP_BG_HEIGHT = 3.5f;
    private static final float HEADER_XP_BG_WIDTH = 9f;

    private static final float CONTAINER_TOP_PAD = 6f;
    private static final float SECTION_PAD = 2f;
    private static final float SECTION_BOTTOM_PAD = 3f;
    private static final float SUBSECTION_PAD = 0.5f;
    private static final float SUBSECTION_SMALL_PAD = 0.3f;

    private static final float PROGRESS_CIRCLE_SIZE = 6f;
    private static final float PROGRESS_BORDER_THICKNESS = 0.2f;
    private static final float PROGRESS_BAR_HEIGHT_MULTIPLIER = 0.6f;
    private static final float PROGRESS_CIRCLE_OVERLAP = 0.7f;

    private static final float STAT_ICON_SIZE = 4f;
    private static final float STAT_ROW_HEIGHT_MULTIPLIER = 2f;
    private static final float STAT_BLUE_LINE_WIDTH = 0.5f;
    private static final float STAT_VALUE_PAD_RIGHT = 2f;

    // ==================== TEXTURES ====================
    private Texture rowBackgroundTexture;
    private Texture rowPressedTexture;
    private Texture blueLineTexture;
    private Texture progressBarBackgroundTexture;
    private Texture progressBarFillTexture;
    private Texture levelCircleTexture;
    private Texture progressBarBorderTexture;
    private Texture containerBackgroundTexture;
    private Texture circularBackgroundTexture;
    private Texture pillBackgroundTexture;

    // ==================== OTHER RESOURCES ====================
    private final ColoringGame game;
    private final Stage stage;
    private final AssetManager assetManager;
    private final TextureAtlas iconsAtlas;

    public ProfileScreen(ColoringGame game) {
        this.game = game;
        this.assetManager = game.getAssetManager();
        this.iconsAtlas = assetManager.get(AssetDescriptors.ICONS_PROFILE);
        this.stage = new Stage(game.getViewport(), game.getBatch());

        createAllTextures();

        Gdx.app.log(TAG, "ProfileScreen created");
    }

    // ==================== TEXTURE CREATION ====================

    private void createAllTextures() {
        createStatRowTextures();
        createProgressBarTextures();
        createLevelCircle();
        createContainerBackground();
        createCircularBackground();
        createPillBackground();
    }

    private void createContainerBackground() {
        containerBackgroundTexture = createSolidColorTexture(COLOR_WHITE);
    }

    private void createCircularBackground() {
        Pixmap pixmap = new Pixmap(CIRCULAR_BACKGROUND_SIZE, CIRCULAR_BACKGROUND_SIZE, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);
        pixmap.setColor(Color.CLEAR);
        pixmap.fill();

        pixmap.setColor(COLOR_WHITE);
        pixmap.fillCircle(CIRCULAR_BACKGROUND_SIZE / 2, CIRCULAR_BACKGROUND_SIZE / 2, CIRCULAR_BACKGROUND_SIZE / 2);

        circularBackgroundTexture = new Texture(pixmap);
        pixmap.dispose();
    }

    private void createPillBackground() {
        int radius = PILL_HEIGHT / 2;

        Pixmap pixmap = new Pixmap(PILL_WIDTH, PILL_HEIGHT, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);
        pixmap.setColor(Color.CLEAR);
        pixmap.fill();

        pixmap.setColor(COLOR_WHITE);
        pixmap.fillRectangle(radius, 0, PILL_WIDTH - 2 * radius, PILL_HEIGHT);
        pixmap.fillCircle(radius, radius, radius);
        pixmap.fillCircle(PILL_WIDTH - radius, radius, radius);

        pillBackgroundTexture = new Texture(pixmap);
        pixmap.dispose();
    }

    private void createLevelCircle() {
        Pixmap pixmap = new Pixmap(LEVEL_CIRCLE_SIZE, LEVEL_CIRCLE_SIZE, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);
        pixmap.setColor(Color.CLEAR);
        pixmap.fill();

        int centerX = LEVEL_CIRCLE_SIZE / 2;
        int centerY = LEVEL_CIRCLE_SIZE / 2;
        int outerRadius = LEVEL_CIRCLE_SIZE / 2 - 2;
        int innerRadius = outerRadius - LEVEL_CIRCLE_BORDER_WIDTH;

        pixmap.setColor(COLOR_BORDER_BLACK);
        pixmap.fillCircle(centerX, centerY, outerRadius);

        pixmap.setColor(COLOR_PRIMARY_BLUE);
        pixmap.fillCircle(centerX, centerY, innerRadius);

        levelCircleTexture = new Texture(pixmap);
        pixmap.dispose();
    }

    private void createStatRowTextures() {
        rowBackgroundTexture = createSolidColorTexture(COLOR_ROW_BACKGROUND);
        rowPressedTexture = createSolidColorTexture(COLOR_ROW_PRESSED);
        blueLineTexture = createSolidColorTexture(COLOR_PRIMARY_BLUE);
    }

    private void createProgressBarTextures() {
        progressBarBackgroundTexture = createSolidColorTexture(COLOR_BACKGROUND_CLEAR);
        progressBarFillTexture = createSolidColorTexture(COLOR_PRIMARY_BLUE);
        progressBarBorderTexture = createSolidColorTexture(COLOR_BORDER_BLACK);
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
        Gdx.app.log(TAG, "=== ProfileScreen shown - loading progress ===");

        GameManager.INSTANCE.reloadProgress();
        logGameManagerStats();

        game.getNavBar().setTab(BottomNavBar.Tab.SETTINGS);
        setInput();
        buildUI();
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
        Gdx.app.log(TAG, "ProfileScreen disposed");

        disposeTexture(rowBackgroundTexture);
        disposeTexture(rowPressedTexture);
        disposeTexture(blueLineTexture);
        disposeTexture(progressBarBackgroundTexture);
        disposeTexture(progressBarFillTexture);
        disposeTexture(progressBarBorderTexture);
        disposeTexture(levelCircleTexture);
        disposeTexture(containerBackgroundTexture);
        disposeTexture(circularBackgroundTexture);
        disposeTexture(pillBackgroundTexture);

        stage.dispose();
    }

    private void disposeTexture(Texture texture) {
        if (texture != null) {
            texture.dispose();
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

        float screenW = stage.getViewport().getWorldWidth();
        float screenH = stage.getViewport().getWorldHeight();
        float horizontalPad = screenW * HORIZONTAL_PAD_MULTIPLIER;
        float verticalUnit = screenH * VERTICAL_UNIT_MULTIPLIER;

        Table header = createHeader(screenW, horizontalPad, verticalUnit);
        stage.addActor(header);

        Table content = createContentTable(screenW, horizontalPad, verticalUnit);
        ScrollPane scrollPane = createScrollPane(content);
        Table container = createScrollContainer(scrollPane, horizontalPad, verticalUnit);

        stage.addActor(container);
    }

    private Table createContentTable(float screenW, float horizontalPad, float verticalUnit) {
        Table content = new Table();
        content.top();

        content.add(createProgressContainer(screenW, horizontalPad, verticalUnit)).fillX().padBottom(verticalUnit * 0.5f);
        content.row();

        content.add(createRewardContainer(verticalUnit)).fillX().padBottom(verticalUnit * 0.5f);
        content.row();

        content.add(createStatsContainer(screenW, horizontalPad, verticalUnit)).fillX().expand().top();

        return content;
    }

    private Table createProgressContainer(float screenW, float horizontalPad, float verticalUnit) {
        Table container = new Table();
        container.setBackground(new TextureRegionDrawable(new TextureRegion(containerBackgroundTexture)));

        BitmapFont subtitleFont = assetManager.get(AssetDescriptors.FONT64);
        Label.LabelStyle statsStyle = new Label.LabelStyle(subtitleFont, COLOR_TEXT_PRIMARY);
        Label title = new Label("Your progress", statsStyle);

        container.add(title).padTop(verticalUnit * SECTION_PAD).padBottom(verticalUnit * SECTION_PAD);
        container.row();

        Table progressSection = createProgressSection(screenW - horizontalPad * 2 - verticalUnit * 4, verticalUnit);
        container.add(progressSection).fillX().padBottom(verticalUnit * SECTION_PAD);

        return container;
    }

    private Table createRewardContainer(float verticalUnit) {
        Table container = new Table();
        container.setBackground(new TextureRegionDrawable(new TextureRegion(containerBackgroundTexture)));

        BitmapFont subtitleFont = assetManager.get(AssetDescriptors.FONT64);
        Label.LabelStyle titleStyle = new Label.LabelStyle(subtitleFont, COLOR_TEXT_PRIMARY);
        Label title = new Label("Next reward", titleStyle);

        container.add(title).padTop(verticalUnit * SECTION_PAD).padBottom(verticalUnit * SECTION_PAD);
        container.row();

        String nextReward = GameManager.INSTANCE.getLevelReward();
        int nextLevel = GameManager.INSTANCE.getLevel() + 1;
        int xpNeeded = GameManager.INSTANCE.getXPUntilNextLevel();

        BitmapFont rewardFont = assetManager.get(AssetDescriptors.FONT48);
        Label.LabelStyle rewardStyle = new Label.LabelStyle(rewardFont, COLOR_TEXT_MEDIUM);
        Label rewardLabel = new Label(nextReward, rewardStyle);
        container.add(rewardLabel).padBottom(verticalUnit * SUBSECTION_PAD);
        container.row();

        BitmapFont smallFont = assetManager.get(AssetDescriptors.FONT32);
        Label.LabelStyle smallStyle = new Label.LabelStyle(smallFont, COLOR_TEXT_SECONDARY);
        Label levelLabel = new Label("Reach Level " + nextLevel, smallStyle);
        container.add(levelLabel).padBottom(verticalUnit * SUBSECTION_SMALL_PAD);
        container.row();

        Label.LabelStyle xpStyle = new Label.LabelStyle(smallFont, COLOR_PRIMARY_BLUE);
        Label xpLabel = new Label(xpNeeded + " XP to go", xpStyle);
        container.add(xpLabel).padBottom(verticalUnit * SECTION_PAD);

        return container;
    }

    private Table createStatsContainer(float screenW, float horizontalPad, float verticalUnit) {
        Table outerContainer = new Table();
        outerContainer.setBackground(new TextureRegionDrawable(new TextureRegion(containerBackgroundTexture)));

        BitmapFont subtitleFont = assetManager.get(AssetDescriptors.FONT64);
        Label.LabelStyle titleStyle = new Label.LabelStyle(subtitleFont, COLOR_TEXT_PRIMARY);
        Label title = new Label("Statistics", titleStyle);

        outerContainer.add(title).padTop(verticalUnit * SECTION_PAD).padBottom(verticalUnit * SECTION_BOTTOM_PAD);
        outerContainer.row();

        Table statsContainer = createStatsRows(screenW, horizontalPad, verticalUnit);
        outerContainer.add(statsContainer).fillX().padBottom(verticalUnit * SECTION_PAD);

        return outerContainer;
    }

    private Table createStatsRows(float screenW, float horizontalPad, float verticalUnit) {
        Table container = new Table();
        container.defaults().fillX();

        int pixelsColored = GameManager.INSTANCE.getPixelsColored();
        int timeSpentSeconds = GameManager.INSTANCE.getTimeSpentColoring();
        int imagesCompleted = GameManager.INSTANCE.getImagesCompleted();
        int customImagesCompleted = GameManager.INSTANCE.getCustomImagesCompleted();
        int totalXP = GameManager.INSTANCE.getTotalXPEarned();

        String timeString = formatTime(timeSpentSeconds);
        logDisplayStats(pixelsColored, timeString, timeSpentSeconds, imagesCompleted, customImagesCompleted, totalXP);

        float rowWidth = screenW - horizontalPad - verticalUnit * 3;

        addStatRow(container, "Total XP Earned", String.valueOf(totalXP), RegionNames.STAR_ICON, rowWidth, verticalUnit);
        container.row();
        addStatRow(container, "Pixels Colored", String.valueOf(pixelsColored), RegionNames.PALLETE_ICON, rowWidth, verticalUnit);
        container.row();
        addStatRow(container, "Time Coloring", timeString, RegionNames.HOURGLASS_ICON, rowWidth, verticalUnit);
        container.row();
        addStatRow(container, "Images Completed", String.valueOf(imagesCompleted), RegionNames.CHECKMARK_ICON, rowWidth, verticalUnit);
        container.row();
        addStatRow(container, "Custom Images Completed", String.valueOf(customImagesCompleted), RegionNames.STAR_ICON, rowWidth, verticalUnit);

        return container;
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

    // ==================== HEADER ====================

    private Table createHeader(float screenW, float horizontalPad, float verticalUnit) {
        Table header = new Table();
        header.setFillParent(true);
        header.top();
        header.padTop(verticalUnit * HEADER_TOP_PAD);

        Table xpStack = createXPDisplay(verticalUnit);
        Button settingsButton = createSettingsButton(verticalUnit);

        header.add(xpStack)
            .size(verticalUnit * HEADER_XP_BG_WIDTH, verticalUnit * HEADER_XP_BG_HEIGHT)
            .left()
            .expandX();
        header.add(settingsButton)
            .size(verticalUnit * HEADER_SETTINGS_BG_SIZE)
            .right();

        header.padLeft(horizontalPad);
        header.padRight(horizontalPad);

        return header;
    }

    private Table createXPDisplay(float verticalUnit) {
        int currentXP = GameManager.INSTANCE.getCurrentXP();
        int xpForCurrentLevel = GameManager.INSTANCE.getXPForCurrentLevel();
        int xpForNextLevel = GameManager.INSTANCE.getXPForNextLevel();

        int xpInCurrentLevel = currentXP - xpForCurrentLevel;
        int xpNeededForLevel = xpForNextLevel - xpForCurrentLevel;

        BitmapFont xpFont = assetManager.get(AssetDescriptors.FONT32);
        Label.LabelStyle xpStyle = new Label.LabelStyle(xpFont, COLOR_TEXT_XP);
        Label xpLabel = new Label(xpInCurrentLevel + " / " + xpNeededForLevel + " XP", xpStyle);

        Image xpBackground = new Image(new TextureRegionDrawable(new TextureRegion(pillBackgroundTexture)));

        Table xpContainer = new Table();
        xpContainer.add(xpLabel);

        Table xpStack = new Table();
        xpStack.stack(xpBackground, xpContainer);

        return xpStack;
    }

    private Button createSettingsButton(float verticalUnit) {
        TextureRegion settingsIcon = iconsAtlas.findRegion(RegionNames.SETTINGS_ICON);
        Image settingsImage = new Image(settingsIcon);

        TextureRegionDrawable settingsBgDrawable =
            new TextureRegionDrawable(new TextureRegion(circularBackgroundTexture));

        Button.ButtonStyle settingsStyle = new Button.ButtonStyle();
        settingsStyle.up = settingsBgDrawable;
        settingsStyle.down = settingsBgDrawable;
        settingsStyle.over = settingsBgDrawable;

        Button settingsButton = new Button(settingsStyle);
        settingsButton.add(settingsImage).size(verticalUnit * HEADER_ICON_SIZE);

        // Enable transformation for scaling effects
        settingsButton.setTransform(true);

        settingsButton.addListener(new ClickListener() {
            private boolean wasPressed = false;

            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                Gdx.app.log(TAG, "Settings button touchDown");
                wasPressed = true;

                // Cancel any ongoing animations
                settingsButton.clearActions();

                // Scale down smoothly when pressed
                settingsButton.addAction(Actions.scaleTo(0.90f, 0.90f, 0.1f));

                return true;
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                Gdx.app.log(TAG, "Settings button touchUp");

                // Cancel any ongoing animations
                settingsButton.clearActions();

                // Bounce back with overshoot effect
                settingsButton.addAction(Actions.sequence(
                    Actions.scaleTo(1.08f, 1.08f, 0.12f),
                    Actions.scaleTo(1.0f, 1.0f, 0.1f)
                ));

                // Navigate to settings screen if it was a valid press
                if (wasPressed) {
                    Gdx.app.log(TAG, "Settings button clicked - navigating to settings");
                    game.setScreen(game.getSettingsScreen());
                    wasPressed = false;
                }

                super.touchUp(event, x, y, pointer, button);
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, com.badlogic.gdx.scenes.scene2d.Actor toActor) {
                // If mouse exits while pressed, animate back to normal
                if (wasPressed && pointer == -1) {
                    settingsButton.clearActions();
                    settingsButton.addAction(Actions.sequence(
                        Actions.scaleTo(1.08f, 1.08f, 0.12f),
                        Actions.scaleTo(1.0f, 1.0f, 0.1f)
                    ));
                }
                super.exit(event, x, y, pointer, toActor);
            }
        });

        return settingsButton;
    }

    // ==================== PROGRESS SECTION ====================

    private Table createProgressSection(float width, float verticalUnit) {
        float circleSize = verticalUnit * PROGRESS_CIRCLE_SIZE;
        float borderThickness = verticalUnit * PROGRESS_BORDER_THICKNESS;
        float progressBarHeight = circleSize * PROGRESS_BAR_HEIGHT_MULTIPLIER;
        float progressBarWidth = width - circleSize * PROGRESS_CIRCLE_OVERLAP;

        float progressPercent = GameManager.INSTANCE.getLevelProgress();
        int currentLevel = GameManager.INSTANCE.getLevel();

        Table mainContainer = new Table();
        Table visualStack = createProgressVisual(progressBarWidth, progressBarHeight, borderThickness,
            progressPercent, currentLevel, circleSize, verticalUnit);

        mainContainer.add(visualStack).left().fillX();
        mainContainer.row();

        return mainContainer;
    }

    private Table createProgressVisual(float barWidth, float barHeight, float borderThickness,
                                       float progressPercent, int level, float circleSize, float verticalUnit) {
        float barInnerWidth = barWidth - borderThickness * 2;
        float fillWidth = barInnerWidth * progressPercent;

        Table borderedBar = new Table();
        borderedBar.setBackground(new TextureRegionDrawable(new TextureRegion(progressBarBorderTexture)));

        Table innerBar = new Table();
        innerBar.setBackground(new TextureRegionDrawable(new TextureRegion(progressBarBackgroundTexture)));

        Table progressFill = new Table();
        progressFill.setBackground(new TextureRegionDrawable(new TextureRegion(progressBarFillTexture)));
        innerBar.add(progressFill).width(fillWidth).height(barHeight - borderThickness * 2).left().expandX();

        borderedBar.add(innerBar).width(barInnerWidth).height(barHeight - borderThickness * 2)
            .pad(borderThickness);

        Image circleImage = new Image(new TextureRegionDrawable(new TextureRegion(levelCircleTexture)));

        BitmapFont levelFont = assetManager.get(AssetDescriptors.FONT48);
        Label.LabelStyle levelStyle = new Label.LabelStyle(levelFont, COLOR_WHITE);
        Label levelLabel = new Label(String.valueOf(level), levelStyle);

        Table circleWithLabel = new Table();
        circleWithLabel.add(levelLabel);

        Table circleStack = new Table();
        circleStack.stack(circleImage, circleWithLabel);

        Table visualStack = new Table();
        visualStack.left();

        Table barContainer = new Table();
        barContainer.left();
        barContainer.add(borderedBar).width(barWidth).height(barHeight).left()
            .padLeft(circleSize * PROGRESS_CIRCLE_OVERLAP);

        Table circleContainer = new Table();
        circleContainer.left();
        circleContainer.add(circleStack).size(circleSize).left();

        visualStack.stack(barContainer, circleContainer);

        return visualStack;
    }

    // ==================== STAT ROW ====================

    private void addStatRow(Table table, String statName, String statValue,
                            String iconRegionName, float width, float verticalUnit) {
        Table row = new Table();

        // Create drawables for normal and pressed states
        TextureRegionDrawable normalDrawable = new TextureRegionDrawable(new TextureRegion(rowBackgroundTexture));
        TextureRegionDrawable pressedDrawable = new TextureRegionDrawable(new TextureRegion(rowPressedTexture));

        row.setBackground(normalDrawable);
        row.setTransform(true); // Enable transformation for scaling

        // Make the row touchable so it captures all clicks
        row.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.enabled);

        Table blueLine = new Table();
        blueLine.setBackground(new TextureRegionDrawable(new TextureRegion(blueLineTexture)));
        row.add(blueLine).width(verticalUnit * STAT_BLUE_LINE_WIDTH).fillY().expandY();

        float iconSize = addIconToRow(row, iconRegionName, verticalUnit);
        addLabelsToRow(row, statName, statValue, verticalUnit);

        // Add click listener with premium visual feedback
        ClickListener clickListener = new ClickListener() {
            private boolean wasPressed = false;

            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                Gdx.app.log(TAG, "touchDown - Stat row: " + statName + " = " + statValue + " at x=" + x + ", y=" + y);

                wasPressed = true;

                // Cancel any ongoing animations
                row.clearActions();

                // Smooth scale down with elastic feel + background change
                row.addAction(Actions.sequence(
                    Actions.parallel(
                        Actions.scaleTo(0.96f, 0.96f, 0.08f),
                        Actions.run(() -> row.setBackground(pressedDrawable))
                    )
                ));

                return true; // Return true to indicate we handled the event
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                Gdx.app.log(TAG, "touchUp - Stat row: " + statName + " at x=" + x + ", y=" + y);

                // Cancel any ongoing animations
                row.clearActions();

                // Smooth bounce back with overshoot effect
                row.addAction(Actions.sequence(
                    Actions.parallel(
                        Actions.sequence(
                            Actions.scaleTo(1.03f, 1.03f, 0.1f),
                            Actions.scaleTo(1.0f, 1.0f, 0.1f)
                        ),
                        Actions.run(() -> row.setBackground(normalDrawable))
                    )
                ));

                // Always trigger the action if we had a valid touchDown, regardless of where touchUp happens
                if (wasPressed) {
                    Gdx.app.log(TAG, "STAT ROW ACTIVATED: " + statName + " = " + statValue);
                    // TODO: Add XP claim logic here with animation
                    wasPressed = false;
                }

                super.touchUp(event, x, y, pointer, button);
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, com.badlogic.gdx.scenes.scene2d.Actor toActor) {
                // If mouse exits while pressed, still animate back
                if (wasPressed && pointer == -1) {
                    row.clearActions();
                    row.addAction(Actions.sequence(
                        Actions.parallel(
                            Actions.sequence(
                                Actions.scaleTo(1.03f, 1.03f, 0.1f),
                                Actions.scaleTo(1.0f, 1.0f, 0.1f)
                            ),
                            Actions.run(() -> row.setBackground(normalDrawable))
                        )
                    ));
                }
                super.exit(event, x, y, pointer, toActor);
            }
        };

        row.addListener(clickListener);

        float rowHeight = iconSize > 0 ? iconSize * STAT_ROW_HEIGHT_MULTIPLIER : verticalUnit * STAT_ICON_SIZE;

        // Set fixed size for the row
        row.setSize(width, rowHeight);

        table.add(row).size(width, rowHeight).padBottom(verticalUnit);

        Gdx.app.log(TAG, "Added stat row: " + statName + " with width=" + width + ", height=" + rowHeight);
    }

    private float addIconToRow(Table row, String iconRegionName, float verticalUnit) {
        TextureRegion iconRegion = iconsAtlas.findRegion(iconRegionName);
        if (iconRegion != null) {
            Image icon = new Image(iconRegion);
            float iconSize = verticalUnit * STAT_ICON_SIZE;
            row.add(icon).size(iconSize).padLeft(verticalUnit).padRight(verticalUnit);
            return iconSize;
        }
        return 0f;
    }

    private void addLabelsToRow(Table row, String statName, String statValue, float verticalUnit) {
        BitmapFont nameFont = assetManager.get(AssetDescriptors.FONT32);
        Label.LabelStyle nameStyle = new Label.LabelStyle(nameFont, COLOR_TEXT_SECONDARY);
        Label nameLabel = new Label(statName, nameStyle);
        row.add(nameLabel).expandX().expandY().left().padLeft(verticalUnit);

        BitmapFont valueFont = assetManager.get(AssetDescriptors.FONT48);
        Label.LabelStyle valueStyle = new Label.LabelStyle(valueFont, COLOR_TEXT_DARK);
        Label valueLabel = new Label(statValue, valueStyle);
        row.add(valueLabel).expandY().right().padRight(verticalUnit * STAT_VALUE_PAD_RIGHT);
    }

    // ==================== UTILITY METHODS ====================

    private String formatTime(int seconds) {
        int hours = seconds / 3600;
        int minutes = (seconds % 3600) / 60;
        return hours + "h " + minutes + "m";
    }

    private void logGameManagerStats() {
        Gdx.app.log(TAG, "Level: " + GameManager.INSTANCE.getLevel());
        Gdx.app.log(TAG, "Current XP: " + GameManager.INSTANCE.getCurrentXP());
        Gdx.app.log(TAG, "XP for Next Level: " + GameManager.INSTANCE.getXPForNextLevel());
        Gdx.app.log(TAG, "XP Until Next Level: " + GameManager.INSTANCE.getXPUntilNextLevel());
        Gdx.app.log(TAG, "Total XP Earned: " + GameManager.INSTANCE.getTotalXPEarned());
        Gdx.app.log(TAG, "Pixels Colored: " + GameManager.INSTANCE.getPixelsColored());
        Gdx.app.log(TAG, "Time Coloring: " + GameManager.INSTANCE.getTimeSpentColoring() + " seconds");
        Gdx.app.log(TAG, "Images Completed: " + GameManager.INSTANCE.getImagesCompleted());
        Gdx.app.log(TAG, "Custom Images Completed: " + GameManager.INSTANCE.getCustomImagesCompleted());
    }

    private void logDisplayStats(int pixels, String timeString, int timeSeconds,
                                 int images, int custom, int xp) {
        Gdx.app.log(TAG, "Displaying stats in UI:");
        Gdx.app.log(TAG, "  Pixels: " + pixels);
        Gdx.app.log(TAG, "  Time: " + timeString + " (" + timeSeconds + " seconds)");
        Gdx.app.log(TAG, "  Images: " + images);
        Gdx.app.log(TAG, "  Custom: " + custom);
        Gdx.app.log(TAG, "  Total XP: " + xp);
    }
}
