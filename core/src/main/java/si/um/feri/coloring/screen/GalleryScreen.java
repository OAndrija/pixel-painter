package si.um.feri.coloring.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

import si.um.feri.coloring.ColoringGame;
import si.um.feri.coloring.assets.AssetDescriptors;

public class GalleryScreen extends ScreenAdapter {

    private final ColoringGame game;
    private final Stage stage;
    private final AssetManager assetManager;
    private final TextureAtlas gameplayAtlas;
    private final InputMultiplexer multiplexer;
    private final Viewport viewport;
    private final Skin skin;

    public GalleryScreen(ColoringGame game) {
        this.game = game;
        multiplexer = game.getMultiplexer();
        assetManager = game.getAssetManager();
        gameplayAtlas = assetManager.get(AssetDescriptors.GAMEPLAY);
        viewport = new ScreenViewport();
        stage = new Stage(viewport, game.getBatch());
        skin = assetManager.get(AssetDescriptors.SKIN);
    }

    @Override
    public void show() {
        game.getNavBar().setTab(BottomNavBar.Tab.GALLERY);

        multiplexer.clear();
        multiplexer.addProcessor(stage);
        multiplexer.addProcessor(game.getNavStage());
        Gdx.input.setInputProcessor(multiplexer);

        Table content = new Table();
        content.setFillParent(true);
        content.padBottom(game.getNavBar().getHeight());
        content.center();

        stage.addActor(content);

        Label title = new Label("Gallery", skin);
        title.setColor(Color.BLACK);
        content.add(title).expand().center();
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(1, 1, 1, 1);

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
