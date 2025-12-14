package si.um.feri.coloring.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.Viewport;

import si.um.feri.coloring.ColoringGame;
import si.um.feri.coloring.assets.AssetDescriptors;

public class SettingsScreen extends ScreenAdapter {

    private final ColoringGame game;
    private final Stage stage;
    private final AssetManager assetManager;
    private final Viewport viewport;

    private Texture pillBackgroundTexture;
    private Texture circularBackgroundTexture;

    public SettingsScreen(ColoringGame game) {
        this.game = game;
        this.assetManager = game.getAssetManager();
        this.viewport = game.getViewport();
        this.stage = new Stage(viewport, game.getBatch());

        createCircularBackground();
        createPillBackground();
    }

    // ================= BACKGROUNDS =================

    private void createCircularBackground() {
        int size = 90;
        Pixmap pixmap = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);

        pixmap.setColor(Color.CLEAR);
        pixmap.fill();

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
        pixmap.fillRectangle(radius, 0, width - 2 * radius, height);
        pixmap.fillCircle(radius, radius, radius);
        pixmap.fillCircle(width - radius, radius, radius);

        pillBackgroundTexture = new Texture(pixmap);
        pixmap.dispose();
    }

    // ================= LIFECYCLE =================

    @Override
    public void show() {
        game.getNavBar().setVisible(false);
        Gdx.input.setCatchKey(Input.Keys.BACK, true);

        setInput();
        buildUI();
    }

    private void setInput() {
        InputMultiplexer multiplexer = game.getMultiplexer();
        multiplexer.clear();
        multiplexer.addProcessor(stage);
        Gdx.input.setInputProcessor(multiplexer);
    }

    // ================= UI =================

    private void buildUI() {
        stage.clear();

        float screenW = stage.getViewport().getWorldWidth();
        float screenH = stage.getViewport().getWorldHeight();

        float horizontalPad = screenW * 0.03f;
        float verticalUnit = screenH * 0.015f;

        // HEADER (same style as Profile)
        Table header = createHeader(horizontalPad, verticalUnit);
        stage.addActor(header);

        // CONTENT
        Table content = new Table();
        content.setFillParent(true);
        content.padTop(verticalUnit * 6f);
        stage.addActor(content);

        BitmapFont font = assetManager.get(AssetDescriptors.FONT48);
        Label label = new Label("Settings content goes here", new Label.LabelStyle(font, Color.BLACK));
        content.add(label);

        // Android BACK
        stage.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (keycode == Input.Keys.BACK) {
                    game.setScreen(game.getProfileScreen());
                    return true;
                }
                return false;
            }
        });
    }

    private Table createHeader(float horizontalPad, float verticalUnit) {
        Table header = new Table();
        header.setFillParent(true);
        header.top();
        header.padTop(verticalUnit * 2.5f);
        header.padLeft(horizontalPad);
        header.padRight(horizontalPad);

        // ===== LEFT: BACK PILL =====
        BitmapFont font = assetManager.get(AssetDescriptors.FONT32);
        Label.LabelStyle style = new Label.LabelStyle(font, Color.BLACK);

        Label backLabel = new Label("< Back", style);
        backLabel.setColor(new Color(0.35f, 0.35f, 0.4f, 1f));

        Image pillBg = new Image(new TextureRegionDrawable(pillBackgroundTexture));

        Table backContainer = new Table();
        backContainer.add(backLabel).pad(verticalUnit * 0.8f);

        Table backStack = new Table();
        backStack.stack(pillBg, backContainer);

        backStack.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                game.setScreen(game.getProfileScreen());
            }
        });

        float pillHeight = verticalUnit * 3.5f;
        float pillWidth  = verticalUnit * 9f;

        // Right side intentionally empty (for symmetry)
        header.add(backStack)
            .size(pillWidth, pillHeight)
            .left()
            .expandX();

        header.add().size(pillHeight).right();

        return header;
    }

    // ================= RENDER =================

    @Override
    public void render(float delta) {
        ScreenUtils.clear(0.95f, 0.95f, 0.96f, 1f);
        stage.act(delta);
        stage.draw();
    }

    @Override
    public void hide() {
        game.getNavBar().setVisible(true);
        Gdx.input.setCatchKey(Input.Keys.BACK, false);
    }

    @Override
    public void dispose() {
        if (pillBackgroundTexture != null) pillBackgroundTexture.dispose();
        if (circularBackgroundTexture != null) circularBackgroundTexture.dispose();
        stage.dispose();
    }
}
