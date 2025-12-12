package si.um.feri.coloring.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.Viewport;
import si.um.feri.coloring.ColoringGame;
import si.um.feri.coloring.assets.AssetDescriptors;
import si.um.feri.coloring.ui.navigation.BottomNavBar;

public class ProfileScreen extends ScreenAdapter {
    private final ColoringGame game;
    private final Stage stage;
    private final Viewport viewport;
    private final AssetManager assetManager;
    private final Skin skin;
    private Texture profileTexture;

    public ProfileScreen(ColoringGame game) {
        this.game = game;
        assetManager = game.getAssetManager();
        viewport = game.getNavStage().getViewport();
        stage = new Stage(viewport, game.getBatch());
        skin = assetManager.get(AssetDescriptors.SKIN);
        createProfilePlaceholder();
    }

    private void createProfilePlaceholder() {
        int size = 500;
        Pixmap pixmap = new Pixmap(size, size, Pixmap.Format.RGBA8888);

        // Soft gradient background
        pixmap.setColor(new Color(0.88f, 0.88f, 0.92f, 1f));
        pixmap.fillCircle(size / 2, size / 2, size / 2);

        pixmap.setColor(new Color(0.92f, 0.92f, 0.95f, 1f));
        pixmap.fillCircle(size / 2, size / 2, size / 2 - 30);

        // Crisp border
        pixmap.setColor(new Color(0.65f, 0.65f, 0.7f, 1f));
        for (int i = 0; i < 12; i++) {
            pixmap.drawCircle(size / 2, size / 2, size / 2 - i);
        }

        profileTexture = new Texture(pixmap);
        pixmap.dispose();
    }

    @Override
    public void show() {
        game.getNavBar().setTab(BottomNavBar.Tab.SETTINGS);
        InputMultiplexer multiplexer = game.getMultiplexer();
        multiplexer.clear();
        multiplexer.addProcessor(stage);
        multiplexer.addProcessor(game.getNavStage());
        Gdx.input.setInputProcessor(multiplexer);

        Table content = new Table();
        content.setFillParent(true);
        content.padBottom(game.getNavBar().getHeight() + 50);
        content.padTop(100);
        content.padLeft(70);
        content.padRight(70);
        content.top();
        stage.addActor(content);

        // Profile Image
        Image profileImage = new Image(new TextureRegionDrawable(new TextureRegion(profileTexture)));
        content.add(profileImage).size(320, 320).padBottom(35);
        content.row();

        // Username
        Label username = new Label("Player Name", skin, "title");
        username.setColor(new Color(0.15f, 0.15f, 0.15f, 1f));
        username.setFontScale(3.2f);
        content.add(username).padBottom(100);
        content.row();

        // Stats Title
        Label statsTitle = new Label("Stats", skin, "title");
        statsTitle.setColor(new Color(0.25f, 0.25f, 0.25f, 1f));
        statsTitle.setFontScale(2.4f);
        content.add(statsTitle).padBottom(45);
        content.row();

        // Stats Container
        Table statsContainer = new Table();
        statsContainer.defaults().fillX().padBottom(30);

        addStatRow(statsContainer, "Total Pixels Colored", "0");
        addStatRow(statsContainer, "Time Spent Coloring", "0h 0m");
        addStatRow(statsContainer, "Images Completed", "0");
        addStatRow(statsContainer, "Custom Images Completed", "0");

        content.add(statsContainer).fillX().expandX();
    }

    private void addStatRow(Table table, String statName, String statValue) {
        Table row = new Table();
        row.setBackground(skin.newDrawable("white", new Color(0.96f, 0.96f, 0.97f, 1f)));
        row.pad(40, 45, 40, 45);

        // Stat name
        Label nameLabel = new Label(statName, skin, "default");
        nameLabel.setColor(new Color(0.45f, 0.45f, 0.5f, 1f));
        nameLabel.setFontScale(3f);
        row.add(nameLabel).expandX().left();

        // Stat value
        Label valueLabel = new Label(statValue, skin, "title");
        valueLabel.setColor(new Color(0.15f, 0.15f, 0.15f, 1f));
        row.add(valueLabel).right();

        table.add(row).fillX().width(Gdx.graphics.getWidth() - 140);
        table.row();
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
    public void resize(int width, int height) {
        viewport.update(width, height, true);
        game.getNavStage().getViewport().update(width, height, true);
    }

    @Override
    public void dispose() {
        if (profileTexture != null) {
            profileTexture.dispose();
        }
    }
}
