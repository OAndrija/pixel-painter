package si.um.feri.coloring.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

import si.um.feri.coloring.ColoringGame;
import si.um.feri.coloring.assets.AssetDescriptors;
import si.um.feri.coloring.ui.navigation.BottomNavBar;

public class LibraryScreen extends ScreenAdapter {

    private final ColoringGame game;
    private final Stage stage;
    private final AssetManager assetManager;
    private final Viewport viewport;
    private final Skin skin;

    public LibraryScreen(ColoringGame game) {
        this.game = game;
        assetManager = game.getAssetManager();
        viewport = new ScreenViewport();
        stage = new Stage(viewport, game.getBatch());
        skin = assetManager.get(AssetDescriptors.SKIN);
    }

    @Override
    public void show() {
        // Highlight correct tab
        game.getNavBar().setTab(BottomNavBar.Tab.LIBRARY);

        // Input routing
        InputMultiplexer multiplexer = game.getMultiplexer();
        multiplexer.clear();
        multiplexer.addProcessor(stage);
        multiplexer.addProcessor(game.getNavStage());
        Gdx.input.setInputProcessor(multiplexer);

        // Main UI layout
        Table content = new Table();
        content.setFillParent(true);
        content.padBottom(game.getNavBar().getHeight());
        stage.addActor(content);

        Label label = new Label("Library", skin);
        label.setColor(Color.BLACK);

        content.add(label).center();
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
}
