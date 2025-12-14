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
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.ScreenUtils;

import si.um.feri.coloring.ColoringGame;
import si.um.feri.coloring.assets.AssetDescriptors;
import si.um.feri.coloring.assets.RegionNames;
import si.um.feri.coloring.ui.navigation.BottomNavBar;

public class ProfileScreen extends ScreenAdapter {
    private final ColoringGame game;
    private final Stage stage;
    private final AssetManager assetManager;
    private Texture rowBackgroundTexture;
    private Texture blueLineTexture;
    private Texture progressBarBackgroundTexture;
    private Texture progressBarFillTexture;
    private Texture levelCircleTexture;
    private Texture progressBarBorderTexture;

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
        // Create row background texture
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
        game.getNavBar().setTab(BottomNavBar.Tab.SETTINGS);
        setInput();
        buildUI();
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(1f, 1f, 1f, 1f);
        stage.act(delta);
        stage.draw();
        game.getNavStage().act(delta);
        game.getNavStage().draw();
    }

    @Override
    public void dispose() {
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

        float horizontalPad = screenW * 0.05f;
        float verticalUnit = screenH * 0.015f;

        Table content = new Table();
        content.setFillParent(true);
        content.padBottom(game.getNavBar().getHeight() + verticalUnit);
        content.padTop(verticalUnit * 6f);
        content.padLeft(horizontalPad);
        content.padRight(horizontalPad);
        content.top();
        stage.addActor(content);

        // PROGRESS TITLE LABEL
        BitmapFont subtitleFont = assetManager.get(AssetDescriptors.FONT64);
        Label.LabelStyle statsStyle = new Label.LabelStyle(subtitleFont, Color.BLACK);
        Label statsTitle = new Label("Your progress", statsStyle);
        statsTitle.setColor(new Color(0.25f, 0.25f, 0.25f, 1f));
        content.add(statsTitle).padBottom(verticalUnit * 5f);
        content.row();

        // LEVEL AND PROGRESS BAR
        Table progressSection = createProgressSection(screenW - horizontalPad * 2, verticalUnit);
        content.add(progressSection).fillX().padBottom(verticalUnit * 4f);
        content.row();

        // STATS CONTAINER
        Table statsContainer = new Table();
        statsContainer.defaults().fillX().expandY();

        addStatRow(statsContainer, "Pixels Colored", "0", RegionNames.PALLETE_ICON, screenW - horizontalPad * 2, verticalUnit);
        statsContainer.row();
        addStatRow(statsContainer, "Time Coloring", "0h 0m", RegionNames.HOURGLASS_ICON, screenW - horizontalPad * 2, verticalUnit);
        statsContainer.row();
        addStatRow(statsContainer, "Images Completed", "0", RegionNames.CHECKMARK_ICON, screenW - horizontalPad * 2, verticalUnit);
        statsContainer.row();
        addStatRow(statsContainer, "Custom Images Completed", "0", RegionNames.STAR_ICON, screenW - horizontalPad * 2, verticalUnit);

        content.add(statsContainer).fillX().fillY().expand();
    }

    private Table createProgressSection(float width, float verticalUnit) {
        float circleSize = verticalUnit * 6;
        float borderThickness = verticalUnit * 0.2f; // Thinner border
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

        // XP label below
        BitmapFont xpFont = assetManager.get(AssetDescriptors.FONT32);
        Label.LabelStyle xpStyle = new Label.LabelStyle(xpFont, Color.BLACK);
        Label xpLabel = new Label(currentXP + " / " + xpForNextLevel + " XP", xpStyle);
        xpLabel.setColor(new Color(0.45f, 0.45f, 0.5f, 1f));
        mainContainer.add(xpLabel).right().padRight(progressBarWidth * 0.01f).padTop(0f);

        return mainContainer;
    }

    private void addStatRow(Table table, String statName, String statValue, String iconRegionName, float width, float verticalUnit) {
        Table row = new Table();
        row.setBackground(new TextureRegionDrawable(new TextureRegion(rowBackgroundTexture)));

        Table blueLine = new Table();
        blueLine.setBackground(new TextureRegionDrawable(new TextureRegion(blueLineTexture)));
        row.add(blueLine).width(verticalUnit * 0.5f).fillY().expandY();

        // Add icon
        TextureRegion iconRegion = iconsAtlas.findRegion(iconRegionName);
        if (iconRegion != null) {
            Image icon = new Image(iconRegion);
            float iconSize = verticalUnit * 3f;
            row.add(icon).size(iconSize).padLeft(verticalUnit * 2).padRight(verticalUnit);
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

        table.add(row).fillX().fillY().expand().width(width).padBottom(verticalUnit);
    }
}
