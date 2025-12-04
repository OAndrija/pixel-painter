package si.um.feri.coloring.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.GL20;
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
    private static final float INTRO_DURATION_IN_SEC = 4f;

    private final ColoringGame game;
    private final AssetManager assetManager;
    private final TextureAtlas introAtlas;
    private final Viewport viewport;
    private final Stage stage;
    private float duration = 0f;

    public IntroScreen(ColoringGame game) {
        this.game = game;
        assetManager = game.getAssetManager();
        introAtlas = assetManager.get(AssetDescriptors.INTRO);

        viewport = new ScreenViewport();
        stage = new Stage(viewport, game.getBatch());
    }

    @Override
    public void show() {
        stage.addActor(createUncoloredImage());
        stage.addActor(createColoredImage());
        createColorFallingEffect();
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(1f, 1f, 1f, 1f);

        duration += delta;

        if (duration > INTRO_DURATION_IN_SEC) {
            stage.addAction(Actions.sequence(
                Actions.fadeOut(0.3f),
                Actions.run(() -> game.setScreen(new MenuScreen(game)))
            ));
        }


        stage.act(delta);
        stage.draw();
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
        uncolored.setPosition(
            viewport.getWorldWidth() / 2f - uncolored.getWidth() / 2f,
            viewport.getWorldHeight() / 2f - uncolored.getHeight() / 2f
        );
        return uncolored;
    }

    private void createColorFallingEffect() {
        float startX = 0;
        float startY = viewport.getWorldHeight();

        int numberOfOverlays = 5;
        float delayBetweenOverlays = 0.2f;

        float globalDelay = 2f;

        for (int i = 0; i < numberOfOverlays; i++) {
            Image colorOverlay = new Image(introAtlas.findRegion(RegionNames.INTRO_IMAGE_RAINBOW));

            float scaleX = viewport.getWorldWidth() / colorOverlay.getWidth();
            colorOverlay.setScale(scaleX, 6f);
            colorOverlay.setPosition(startX, startY);

            colorOverlay.addAction(
                Actions.sequence(
                    Actions.delay(globalDelay + i * delayBetweenOverlays),
                    Actions.moveTo(
                        startX,
                        -colorOverlay.getHeight() * colorOverlay.getScaleY(),
                        1f,
                        Interpolation.pow2Out
                    ),
                    Actions.fadeOut(0.3f),
                    Actions.removeActor()
                )
            );

            stage.addActor(colorOverlay);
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

        colored.setPosition(
            viewport.getWorldWidth() / 2f - colored.getWidth() / 2f,
            viewport.getWorldHeight() / 2f - colored.getHeight() / 2f
        );

        return colored;
    }
}
