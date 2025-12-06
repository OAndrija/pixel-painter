package si.um.feri.coloring.screen;

import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

import si.um.feri.coloring.ColoringGame;
import si.um.feri.coloring.assets.AssetDescriptors;
import si.um.feri.coloring.assets.RegionNames;

public class IntroScreen extends ScreenAdapter {
    private static final float INTRO_DURATION_IN_SEC = 4.3f;

    private final ColoringGame game;
    private final AssetManager assetManager;
    private final TextureAtlas introAtlas;
    private final Viewport viewport;
    private final Stage stage;
    private float duration = 0f;
    private boolean finished;

    public IntroScreen(ColoringGame game) {
        this.game = game;
        assetManager = game.getAssetManager();
        introAtlas = assetManager.get(AssetDescriptors.INTRO);

        viewport = new ScreenViewport();
        stage = new Stage(viewport, game.getBatch());
    }

    @Override
    public void show() {
        duration = 0f;
        stage.clear();
        stage.getRoot().clearActions();

        stage.addActor(createUncoloredImage());
        stage.addActor(createColoredImage());
        createColorFallingEffect();
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(1f, 1f, 1f, 1f);

        duration += delta;

        if (!finished && duration > INTRO_DURATION_IN_SEC) {
            finished = true;

            stage.getRoot().addAction(Actions.sequence(
                Actions.fadeOut(0.4f),
                Actions.run(() -> game.setScreen(new GalleryScreen(game)))
            ));
        }


        stage.act(delta);
        stage.draw();
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void hide() {
//        dispose();
    }

    @Override
    public void dispose() {
        stage.dispose();
    }

    private Actor createUncoloredImage() {
        Image uncolored = new Image(introAtlas.findRegion(RegionNames.INTRO_LOGO_BW));
        centerActor(uncolored);

        return uncolored;
    }

    private void createColorFallingEffect() {

        final float screenW = viewport.getWorldWidth();
        final float screenH = viewport.getWorldHeight();

        float globalDelay = 1.5f;
        float delayStep = 0.2f;

        for (int i = 0; i < 5; i++) {

            Image overlay = new Image(introAtlas.findRegion(RegionNames.INTRO_IMAGE_RAINBOW));

            float scaleX = screenW / overlay.getWidth();

            overlay.setScale(scaleX, 6f);
            overlay.setPosition(0, screenH);

            overlay.addAction(Actions.sequence(
                Actions.delay(globalDelay + i * delayStep),
                Actions.moveTo(0, -overlay.getHeight() * overlay.getScaleY(), 1f, Interpolation.pow2Out),
                Actions.fadeOut(0.3f),
                Actions.removeActor()
            ));

            stage.addActor(overlay);
        }
    }


    private Actor createColoredImage() {
        Image colored = new Image(introAtlas.findRegion(RegionNames.INTRO_LOGO_COLORED));
        colored.getColor().a = 0f;

        colored.addAction(
            Actions.sequence(
                Actions.delay(2.2f),
                Actions.fadeIn(0.2f)
            )
        );

        centerActor(colored);

        return colored;
    }

    private void centerActor(Actor actor) {
        float x = (viewport.getWorldWidth() - actor.getWidth()) / 2f;
        float y = (viewport.getWorldHeight() - actor.getHeight()) / 2f;
        actor.setPosition(x, y);
    }
}
