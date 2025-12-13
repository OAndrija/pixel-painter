package si.um.feri.coloring.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.utils.ScreenUtils;

import si.um.feri.coloring.ColoringGame;
import si.um.feri.coloring.assets.AssetDescriptors;
import si.um.feri.coloring.assets.RegionNames;

public class IntroScreen extends ScreenAdapter {
    private static final float INTRO_DURATION_IN_SEC = 4f;
    private static final float FADE_OUT_DURATION = 0.4f;

    private final ColoringGame game;
    private final TextureAtlas introAtlas;
    private final Stage stage;
    private boolean transitioning = false;

    public IntroScreen(ColoringGame game) {
        this.game = game;
        AssetManager assetManager = game.getAssetManager();
        introAtlas = assetManager.get(AssetDescriptors.INTRO);
        stage = new Stage(game.getViewport(), game.getBatch());
    }

    @Override
    public void show() {
        stage.clear();
        stage.getRoot().clearActions();
        transitioning = false;

        Gdx.input.setInputProcessor(stage);

        stage.addListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                skipToGallery();
                return true;
            }
        });

        stage.addActor(createUncoloredImage());
        stage.addActor(createColoredImage());
        createColorFallingEffect();

        stage.addAction(Actions.sequence(
            Actions.delay(INTRO_DURATION_IN_SEC),
            Actions.run(this::transitionToGallery)
        ));
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(1f, 1f, 1f, 1f);

        stage.act(delta);
        stage.draw();
    }

    @Override
    public void dispose() {
        stage.dispose();
    }

    private void skipToGallery() {
        if (transitioning) return;
        transitioning = true;

        stage.getRoot().clearActions();
        game.setScreen(game.getGalleryScreen());
    }

    private void transitionToGallery() {
        if (transitioning) return;
        transitioning = true;

        stage.getRoot().clearActions();
        stage.addAction(Actions.sequence(
            Actions.fadeOut(FADE_OUT_DURATION),
            Actions.run(() -> game.setScreen(game.getGalleryScreen()))
        ));
    }

    private Actor createUncoloredImage() {
        Image uncolored = new Image(introAtlas.findRegion(RegionNames.INTRO_LOGO_BW));
        centerActor(uncolored);
        return uncolored;
    }

    private void createColorFallingEffect() {
        final float screenW = stage.getViewport().getWorldWidth();
        final float screenH = stage.getViewport().getWorldHeight();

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
                Actions.fadeIn(0.1f)
            )
        );

        centerActor(colored);
        return colored;
    }

    private void centerActor(Actor actor) {
        float x = (stage.getViewport().getWorldWidth() - actor.getWidth()) / 2f;
        float y = (stage.getViewport().getWorldHeight() - actor.getHeight()) / 2f;
        actor.setPosition(x, y);
    }
}
