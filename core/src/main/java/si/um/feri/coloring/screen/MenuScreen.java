package si.um.feri.coloring.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

import si.um.feri.coloring.ColoringGame;
import si.um.feri.coloring.assets.AssetDescriptors;

public class MenuScreen extends ScreenAdapter {

    private final ColoringGame game;
    private final AssetManager assetManager;

    private Viewport viewport;
    private Stage stage;

    private Skin skin;

    public MenuScreen(ColoringGame game) {
        this.game = game;
        assetManager = game.getAssetManager();
    }

    @Override
    public void show() {
        viewport = new ScreenViewport();
        stage = new Stage(viewport, game.getBatch());

        Gdx.input.setInputProcessor(stage);

        skin = assetManager.get(AssetDescriptors.SKIN);

        Actor table = createMenuTable();
        stage.addActor(table);
        stage.addActor(new BottomNavBar(game, skin));
    }
    @Override
    public void render(float delta) {
        ScreenUtils.clear(1f, 1f, 1f, 1f);

        stage.act(delta);
        stage.draw();
    }

    public Actor createMenuTable() {
        Table root = new Table();
        root.setFillParent(true);
        root.center();

        float w = viewport.getWorldWidth();
        float offset = 60f; // how much buttons extend off-screen

        // Make the column stretch across the entire screen width
        root.columnDefaults(0).growX();

        // Logo
        Image logo = new Image(new Texture("logo/libgdx128.png"));
        float logoHeight = logo.getImageHeight();
        // Buttons
        TextButton btnBig = new TextButton("Gallery", skin);
        TextButton btnMedium = new TextButton("Favorites", skin);
        TextButton btnSmall = new TextButton("Settings", skin);

        //----------------------------------------------------
        // Layout
        //----------------------------------------------------
        root.top().left();

        // LOGO
        root.add(logo)
            .width(256)
            .height(256)
            .padTop(200)
            .center()
            .row();

        // BIG BUTTON
        root.add(btnBig)
            .height(300)
            .width(w * 0.85f + offset)
            .padTop(150)
            .padRight(-offset)
            .right()
            .row();

        // MEDIUM BUTTON
        root.add(btnMedium)
            .height(300)
            .width(w * 0.70f + offset)
            .padTop(150)
            .padRight(-offset)
            .right()
            .row();

        // SMALL BUTTON
        root.add(btnSmall)
            .height(300)
            .width(w * 0.55f + offset)
            .padTop(150)
            .padRight(-offset)
            .right()
            .row();

        return root;
    }


    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void hide() {
        dispose();
    }

    @Override
    public void dispose() {
        stage.dispose();
    }

}
