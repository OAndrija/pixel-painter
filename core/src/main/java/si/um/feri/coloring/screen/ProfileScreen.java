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

    private final ColoringGame game;
    private final Stage stage;
    private final AssetManager assetManager;
    private Texture rowBackgroundTexture;
    private Texture blueLineTexture;
    private Texture progressBarBackgroundTexture;
    private Texture progressBarFillTexture;
    private Texture levelCircleTexture;
    private Texture progressBarBorderTexture;
    private Texture containerBackgroundTexture;
    private Texture circularBackgroundTexture;

    private Texture pillBackgroundTexture;

    private TextureAtlas iconsAtlas;

    // Static values for now
    private int currentLevel = 5;
    private int currentXP = 350;
    private int xpForNextLevel = 500;

    public ProfileScreen(ColoringGame game) {
        this.game = game;
        assetManager = game.getAssetManager();
        iconsAtlas = assetManager.get(AssetDescriptors.ICONS_PROFILE);

        stage = new Stage(game.getViewport(), game.getBatch());

        createStatRowTextures();
        createProgressBarTextures();
        createLevelCircle();
        createContainerBackground();
        createCircularBackground();
        createPillBackground();

        Gdx.app.log(TAG, "ProfileScreen created");
    }

    private void createContainerBackground() {
        // Create white container background
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        containerBackgroundTexture = new Texture(pixmap);
        pixmap.dispose();
    }

    private void createCircularBackground() {
        // Create circular background for header elements
        int size = 90;
        Pixmap pixmap = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);

        pixmap.setColor(Color.CLEAR);
        pixmap.fill();

        // Draw white circle
        pixmap.setColor(Color.WHITE);
        pixmap.fillCircle(size / 2, size / 2, size / 2);

        circularBackgroundTexture = new Texture(pixmap);
        pixmap.dispose();
    }

    private void createPillBackground() {
        int height = 90;
        int width = 300;
        int radius = height / 2;

        Pixmap pixmap = new Pixmap(width, height, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);

        pixmap.setColor(Color.CLEAR);
        pixmap.fill();

        pixmap.setColor(Color.WHITE);

        // center rect
        pixmap.fillRectangle(radius, 0, width - 2 * radius, height);

        // left & right circles
        pixmap.fillCircle(radius, radius, radius);
        pixmap.fillCircle(width - radius, radius, radius);

        pillBackgroundTexture = new Texture(pixmap);
        pixmap.dispose();
    }


    private void createLevelCircle() {
        int size = 400;
        Pixmap pixmap = new Pixmap(size, size, Pixmap.Format.RGBA8888);

        // Enable blending for smoother edges
        pixmap.setBlending(Pixmap.Blending.None);

        // Clear background
        pixmap.setColor(Color.CLEAR);
        pixmap.fill();

        int centerX = size / 2;
        int centerY = size / 2;
        int outerRadius = size / 2 - 2;
        int borderWidth = 8;
        int innerRadius = outerRadius - borderWidth;

        // Draw outer circle (border) - black/dark gray
        pixmap.setColor(new Color(0.15f, 0.15f, 0.15f, 1f));
        pixmap.fillCircle(centerX, centerY, outerRadius);

        // Draw inner circle (blue fill) - this covers the center, leaving border
        pixmap.setColor(new Color(64/255f, 95/255f, 218/255f, 1f));
        pixmap.fillCircle(centerX, centerY, innerRadius);

        levelCircleTexture = new Texture(pixmap);
        pixmap.dispose();
    }

    private void createStatRowTextures() {
        // Create row background texture (light gray)
        Pixmap bgPixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        bgPixmap.setColor(new Color(0.96f, 0.96f, 0.97f, 1f));
        bgPixmap.fill();
        rowBackgroundTexture = new Texture(bgPixmap);
        bgPixmap.dispose();

        // Create blue line texture
        Pixmap linePixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        linePixmap.setColor(new Color(64/255f, 95/255f, 218/255f, 1f));
        linePixmap.fill();
        blueLineTexture = new Texture(linePixmap);
        linePixmap.dispose();
    }

    private void createProgressBarTextures() {
        // Create progress bar background (dark gray/black)
        Pixmap bgPixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        bgPixmap.setColor(new Color(0.2f, 0.2f, 0.22f, 1f));
        bgPixmap.fill();
        progressBarBackgroundTexture = new Texture(bgPixmap);
        bgPixmap.dispose();

        // Create progress bar fill (blue)
        Pixmap fillPixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        fillPixmap.setColor(new Color(64/255f, 95/255f, 218/255f, 1f));
        fillPixmap.fill();
        progressBarFillTexture = new Texture(fillPixmap);
        fillPixmap.dispose();

        // Create progress bar border (black)
        Pixmap borderPixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        borderPixmap.setColor(new Color(0.15f, 0.15f, 0.15f, 1f));
        borderPixmap.fill();
        progressBarBorderTexture = new Texture(borderPixmap);
        borderPixmap.dispose();
    }

    @Override
    public void show() {
        Gdx.app.log(TAG, "=== ProfileScreen shown - loading progress ===");

        // Reload progress from disk to ensure we have the latest data
        GameManager.INSTANCE.reloadProgress();

        // Log loaded values
        Gdx.app.log(TAG, "Pixels Colored: " + GameManager.INSTANCE.getPixelsColored());
        Gdx.app.log(TAG, "Time Coloring: " + GameManager.INSTANCE.getTimeSpentColoring() + " seconds");
        Gdx.app.log(TAG, "Images Completed: " + GameManager.INSTANCE.getImagesCompleted());
        Gdx.app.log(TAG, "Custom Images Completed: " + GameManager.INSTANCE.getCustomImagesCompleted());

        game.getNavBar().setTab(BottomNavBar.Tab.SETTINGS);
        setInput();
        buildUI();
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(0.95f, 0.95f, 0.96f, 1f);
        stage.act(delta);
        stage.draw();
        game.getNavStage().act(delta);
        game.getNavStage().draw();
    }

    @Override
    public void dispose() {
        Gdx.app.log(TAG, "ProfileScreen disposed");

        if (rowBackgroundTexture != null) {
            rowBackgroundTexture.dispose();
        }
        if (blueLineTexture != null) {
            blueLineTexture.dispose();
        }
        if (progressBarBackgroundTexture != null) {
            progressBarBackgroundTexture.dispose();
        }
        if (progressBarFillTexture != null) {
            progressBarFillTexture.dispose();
        }
        if (progressBarBorderTexture != null) {
            progressBarBorderTexture.dispose();
        }
        if (levelCircleTexture != null) {
            levelCircleTexture.dispose();
        }
        if (containerBackgroundTexture != null) {
            containerBackgroundTexture.dispose();
        }
        if (circularBackgroundTexture != null) {
            circularBackgroundTexture.dispose();
        }
        if (pillBackgroundTexture != null) {
            pillBackgroundTexture.dispose();
        }

        stage.dispose();
    }

    private void setInput() {
        InputMultiplexer multiplexer = game.getMultiplexer();
        multiplexer.clear();
        multiplexer.addProcessor(stage);
        multiplexer.addProcessor(game.getNavStage());
        Gdx.input.setInputProcessor(multiplexer);
    }

    private void buildUI() {
        stage.clear();

        float screenW = stage.getViewport().getWorldWidth();
        float screenH = stage.getViewport().getWorldHeight();

        float horizontalPad = screenW * 0.03f;
        float verticalUnit = screenH * 0.015f;

        // Create fixed header
        Table header = createHeader(screenW, horizontalPad, verticalUnit);
        stage.addActor(header);

        // Create content table (will be scrollable)
        Table content = new Table();
        content.top();

        // PROGRESS CONTAINER (white background)
        Table progressContainer = new Table();
        progressContainer.setBackground(new TextureRegionDrawable(new TextureRegion(containerBackgroundTexture)));

        // PROGRESS TITLE LABEL
        BitmapFont subtitleFont = assetManager.get(AssetDescriptors.FONT64);
        Label.LabelStyle statsStyle = new Label.LabelStyle(subtitleFont, Color.BLACK);
        Label progressTitle = new Label("Your progress", statsStyle);
        progressTitle.setColor(new Color(0.25f, 0.25f, 0.25f, 1f));
        progressContainer.add(progressTitle).padTop(verticalUnit * 2f).padBottom(verticalUnit * 2f);
        progressContainer.row();

        // LEVEL AND PROGRESS BAR
        Table progressSection = createProgressSection(screenW - horizontalPad * 2 - verticalUnit * 4, verticalUnit);
        progressContainer.add(progressSection).fillX().padBottom(verticalUnit * 2f);

        content.add(progressContainer).fillX().padBottom(verticalUnit);
        content.row();

        // NEXT REWARD CONTAINER (white background)
        Table rewardContainer = new Table();
        rewardContainer.setBackground(new TextureRegionDrawable(new TextureRegion(containerBackgroundTexture)));

        // Reward title
        Label rewardTitle = new Label("Next reward", statsStyle);
        rewardTitle.setColor(new Color(0.25f, 0.25f, 0.25f, 1f));
        rewardContainer.add(rewardTitle).padTop(verticalUnit * 2f).padBottom(verticalUnit * 2f);
        rewardContainer.row();

        // Placeholder for reward content
        BitmapFont placeholderFont = assetManager.get(AssetDescriptors.FONT32);
        Label.LabelStyle placeholderStyle = new Label.LabelStyle(placeholderFont, Color.BLACK);

        Label placeholder1 = new Label("Placeholder 1", placeholderStyle);
        placeholder1.setColor(new Color(0.45f, 0.45f, 0.5f, 1f));
        rewardContainer.add(placeholder1).padBottom(verticalUnit);
        rewardContainer.row();

        Label placeholder2 = new Label("Placeholder 2", placeholderStyle);
        placeholder2.setColor(new Color(0.45f, 0.45f, 0.5f, 1f));
        rewardContainer.add(placeholder2).padBottom(verticalUnit);
        rewardContainer.row();

        Label placeholder3 = new Label("Placeholder 3", placeholderStyle);
        placeholder3.setColor(new Color(0.45f, 0.45f, 0.5f, 1f));
        rewardContainer.add(placeholder3).padBottom(verticalUnit * 2f);
        rewardContainer.row();

        content.add(rewardContainer).fillX().padBottom(verticalUnit);
        content.row();

        // STATS CONTAINER (white background)
        Table statsOuterContainer = new Table();
        statsOuterContainer.setBackground(new TextureRegionDrawable(new TextureRegion(containerBackgroundTexture)));

        // Stats title
        Label statsTitle = new Label("Statistics", statsStyle);
        statsTitle.setColor(new Color(0.25f, 0.25f, 0.25f, 1f));
        statsOuterContainer.add(statsTitle).padTop(verticalUnit * 2f).padBottom(verticalUnit * 3f);
        statsOuterContainer.row();

        Table statsContainer = new Table();
        statsContainer.defaults().fillX();

        // Get values from GameManager
        int pixelsColored = GameManager.INSTANCE.getPixelsColored();
        int timeSpentSeconds = GameManager.INSTANCE.getTimeSpentColoring();
        int imagesCompleted = GameManager.INSTANCE.getImagesCompleted();
        int customImagesCompleted = GameManager.INSTANCE.getCustomImagesCompleted();

        // Format time as hours and minutes
        int hours = timeSpentSeconds / 3600;
        int minutes = (timeSpentSeconds % 3600) / 60;
        String timeString = hours + "h " + minutes + "m";

        Gdx.app.log(TAG, "Displaying stats in UI:");
        Gdx.app.log(TAG, "  Pixels: " + pixelsColored);
        Gdx.app.log(TAG, "  Time: " + timeString + " (" + timeSpentSeconds + " seconds)");
        Gdx.app.log(TAG, "  Images: " + imagesCompleted);
        Gdx.app.log(TAG, "  Custom: " + customImagesCompleted);

        addStatRow(statsContainer, "Pixels Colored", String.valueOf(pixelsColored),
            RegionNames.PALLETE_ICON, screenW - horizontalPad - verticalUnit * 3, verticalUnit);
        statsContainer.row();

        addStatRow(statsContainer, "Time Coloring", timeString,
            RegionNames.HOURGLASS_ICON, screenW - horizontalPad - verticalUnit * 3, verticalUnit);
        statsContainer.row();

        addStatRow(statsContainer, "Images Completed", String.valueOf(imagesCompleted),
            RegionNames.CHECKMARK_ICON, screenW - horizontalPad - verticalUnit * 3, verticalUnit);
        statsContainer.row();

        addStatRow(statsContainer, "Custom Images Completed", String.valueOf(customImagesCompleted),
            RegionNames.STAR_ICON, screenW - horizontalPad - verticalUnit * 3, verticalUnit);
        statsContainer.row();

        statsOuterContainer.add(statsContainer).fillX().padBottom(verticalUnit * 2f);

        content.add(statsOuterContainer).fillX().expand().top();

        // Create ScrollPane
        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setScrollingDisabled(true, false); // Only vertical scrolling
        scrollPane.setScrollBarPositions(false, false); // Hide scrollbars
        scrollPane.setFadeScrollBars(false); // Don't show scrollbars at all
        scrollPane.setOverscroll(false, true); // Smooth overscroll on vertical
        scrollPane.setSmoothScrolling(true);
        scrollPane.setFlickScroll(true); // Enable flick scrolling for mobile

        // Container for scrollPane with padding
        Table container = new Table();
        container.setFillParent(true);
        container.padBottom(game.getNavBar().getHeight() + verticalUnit);
        container.padTop(verticalUnit * 6f); // Space for header
        container.padLeft(horizontalPad);
        container.padRight(horizontalPad);
        container.add(scrollPane).expand().fill();

        stage.addActor(container);
    }

    private Table createHeader(float screenW, float horizontalPad, float verticalUnit) {
        Table header = new Table();
        header.setFillParent(true);
        header.top();
        header.padTop(verticalUnit * 2.5f);
        header.padLeft(horizontalPad);
        header.padRight(horizontalPad);

        // ================= LEFT: XP PILL =================
        BitmapFont xpFont = assetManager.get(AssetDescriptors.FONT32);
        Label.LabelStyle xpStyle = new Label.LabelStyle(xpFont, Color.BLACK);
        Label xpLabel = new Label(currentXP + " / " + xpForNextLevel + " XP", xpStyle);
        xpLabel.setColor(new Color(0.35f, 0.35f, 0.4f, 1f));

        Image xpBackground = new Image(
            new TextureRegionDrawable(new TextureRegion(pillBackgroundTexture))
        );

        float xpBackgroundHeight = verticalUnit * 3.5f;
        float xpBackgroundWidth  = verticalUnit * 9f;

        Table xpContainer = new Table();
        xpContainer.add(xpLabel).pad(verticalUnit * 0.8f);

        Table xpStack = new Table();
        xpStack.stack(xpBackground, xpContainer);

        TextureRegion settingsIcon = iconsAtlas.findRegion(RegionNames.SETTINGS_ICON);
        Image settingsImage = new Image(settingsIcon);

        float iconSize = verticalUnit * 2f;
        float settingsBackgroundSize = verticalUnit * 2.5f;

        TextureRegionDrawable settingsBgDrawable =
            new TextureRegionDrawable(new TextureRegion(circularBackgroundTexture));

        Button.ButtonStyle settingsStyle = new Button.ButtonStyle();
        settingsStyle.up   = settingsBgDrawable;
        settingsStyle.down = settingsBgDrawable;
        settingsStyle.over = settingsBgDrawable;

        Button settingsButton = new Button(settingsStyle);
        settingsButton.add(settingsImage).size(iconSize);

        settingsButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                Gdx.app.log(TAG, "Settings button clicked");
                game.setScreen(game.getSettingsScreen());
            }
        });

        // ================= ADD TO HEADER =================
        header.add(xpStack)
            .size(xpBackgroundWidth, xpBackgroundHeight)
            .left()
            .expandX();

        header.add(settingsButton)
            .size(settingsBackgroundSize)
            .right();

        return header;
    }


    private Table createProgressSection(float width, float verticalUnit) {
        float circleSize = verticalUnit * 6;
        float borderThickness = verticalUnit * 0.2f;
        float progressBarHeight = circleSize * 0.6f;
        float progressBarWidth = width - circleSize * 0.7f;

        // Main container
        Table mainContainer = new Table();

        // Calculate progress percentage
        float progressPercent = (float) currentXP / xpForNextLevel;
        float barInnerWidth = progressBarWidth - borderThickness * 2;
        float fillWidth = barInnerWidth * progressPercent;

        // Create the bordered progress bar
        Table borderedBar = new Table();
        borderedBar.setBackground(new TextureRegionDrawable(new TextureRegion(progressBarBorderTexture)));

        // Inner bar with background and fill
        Table innerBar = new Table();
        innerBar.setBackground(new TextureRegionDrawable(new TextureRegion(progressBarBackgroundTexture)));

        // Progress fill
        Table progressFill = new Table();
        progressFill.setBackground(new TextureRegionDrawable(new TextureRegion(progressBarFillTexture)));
        innerBar.add(progressFill).width(fillWidth).height(progressBarHeight - borderThickness * 2).left().expandX();

        // Add inner bar to bordered container
        borderedBar.add(innerBar).width(barInnerWidth).height(progressBarHeight - borderThickness * 2)
            .padLeft(borderThickness).padRight(borderThickness)
            .padTop(borderThickness).padBottom(borderThickness);

        // Circle with level number
        Image circleImage = new Image(new TextureRegionDrawable(new TextureRegion(levelCircleTexture)));

        BitmapFont levelFont = assetManager.get(AssetDescriptors.FONT48);
        Label.LabelStyle levelStyle = new Label.LabelStyle(levelFont, Color.WHITE);
        Label levelLabel = new Label(String.valueOf(currentLevel), levelStyle);

        Table circleWithLabel = new Table();
        circleWithLabel.add(levelLabel);

        Table circleStack = new Table();
        circleStack.stack(circleImage, circleWithLabel);

        Table visualStack = new Table();
        visualStack.left();

        Table barContainer = new Table();
        barContainer.left();
        barContainer.add(borderedBar).width(progressBarWidth).height(progressBarHeight).left()
            .padLeft(circleSize * 0.7f);

        Table circleContainer = new Table();
        circleContainer.left();
        circleContainer.add(circleStack).size(circleSize).left();

        visualStack.stack(barContainer, circleContainer);

        mainContainer.add(visualStack).left().fillX();
        mainContainer.row();

        return mainContainer;
    }

    private void addStatRow(Table table, String statName, String statValue, String iconRegionName, float width, float verticalUnit) {
        Table row = new Table();
        row.setBackground(new TextureRegionDrawable(new TextureRegion(rowBackgroundTexture)));

        Table blueLine = new Table();
        blueLine.setBackground(new TextureRegionDrawable(new TextureRegion(blueLineTexture)));
        row.add(blueLine).width(verticalUnit * 0.5f).fillY().expandY();

        float iconSize = 0f;
        // Add icon
        TextureRegion iconRegion = iconsAtlas.findRegion(iconRegionName);
        if (iconRegion != null) {
            Image icon = new Image(iconRegion);
            iconSize = verticalUnit * 4f;
            row.add(icon).size(iconSize).padLeft(verticalUnit).padRight(verticalUnit);
        }

        BitmapFont nameFont = assetManager.get(AssetDescriptors.FONT32);
        Label.LabelStyle nameStyle = new Label.LabelStyle(nameFont, Color.BLACK);

        Label nameLabel = new Label(statName, nameStyle);
        nameLabel.setColor(new Color(0.45f, 0.45f, 0.5f, 1f));
        row.add(nameLabel).expandX().expandY().left().padLeft(verticalUnit);

        BitmapFont valueFont = assetManager.get(AssetDescriptors.FONT48);
        Label.LabelStyle valueStyle = new Label.LabelStyle(valueFont, Color.BLACK);

        Label valueLabel = new Label(statValue, valueStyle);
        valueLabel.setColor(new Color(0.15f, 0.15f, 0.15f, 1f));
        row.add(valueLabel).expandY().right().padRight(verticalUnit * 2);

        table.add(row).fillX().fillY().expand().width(width).height(iconSize * 1.3f).padBottom(verticalUnit);
    }
}
