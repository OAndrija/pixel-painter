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
    private Texture profileTexture;
    private Texture rowBackgroundTexture;
    private Texture blueLineTexture;

    private TextureAtlas iconsAtlas;

    public ProfileScreen(ColoringGame game) {
        this.game = game;
        assetManager = game.getAssetManager();
        iconsAtlas = assetManager.get(AssetDescriptors.ICONS_PROFILE);

        stage = new Stage(game.getViewport(), game.getBatch());

        createProfilePlaceholder();
        createStatRowTextures();
    }

    private void createProfilePlaceholder() {
        int size = 500;
        Pixmap pixmap = new Pixmap(size, size, Pixmap.Format.RGBA8888);

        pixmap.setColor(new Color(0.88f, 0.88f, 0.92f, 1f));
        pixmap.fillCircle(size / 2, size / 2, size / 2);

        pixmap.setColor(new Color(0.92f, 0.92f, 0.95f, 1f));
        pixmap.fillCircle(size / 2, size / 2, size / 2 - 30);

        pixmap.setColor(new Color(0.65f, 0.65f, 0.7f, 1f));
        for (int i = 0; i < 12; i++) {
            pixmap.drawCircle(size / 2, size / 2, size / 2 - i);
        }

        profileTexture = new Texture(pixmap);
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
        if (profileTexture != null) {
            profileTexture.dispose();
        }
        if (rowBackgroundTexture != null) {
            rowBackgroundTexture.dispose();
        }
        if (blueLineTexture != null) {
            blueLineTexture.dispose();
        }
        if (iconsAtlas != null) {
            iconsAtlas.dispose();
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

        float profileSize = Math.min(screenW, screenH) * 0.32f;
        float horizontalPad = screenW * 0.05f;
        float verticalUnit = screenH * 0.015f;

        Table content = new Table();
        content.setFillParent(true);
        content.padBottom(game.getNavBar().getHeight() + verticalUnit);
        content.padTop(verticalUnit * 4);
        content.padLeft(horizontalPad);
        content.padRight(horizontalPad);
        content.top();
        stage.addActor(content);

        //PLAYER PROFILE IMAGE
        Image profileImage = new Image(new TextureRegionDrawable(new TextureRegion(profileTexture)));
        content.add(profileImage).size(profileSize).padBottom(verticalUnit * 2).padTop(verticalUnit);
        content.row();

        //PLAYER NAME LABEL
        BitmapFont titleFont = assetManager.get(AssetDescriptors.FONT64);
        Label.LabelStyle usernameStyle = new Label.LabelStyle(titleFont, Color.BLACK);
        Label username = new Label("Player Name", usernameStyle);
        username.setColor(new Color(0.15f, 0.15f, 0.15f, 1f));
        content.add(username).padBottom(verticalUnit * 4);
        content.row();

        // STATS TITLE LABEL
        BitmapFont subtitleFont = assetManager.get(AssetDescriptors.FONT64);
        Label.LabelStyle statsStyle = new Label.LabelStyle(subtitleFont, Color.BLACK);
        Label statsTitle = new Label("Your progress", statsStyle);
        statsTitle.setColor(new Color(0.25f, 0.25f, 0.25f, 1f));
        content.add(statsTitle).padBottom(verticalUnit * 2);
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
