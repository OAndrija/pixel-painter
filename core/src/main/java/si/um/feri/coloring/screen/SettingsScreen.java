package si.um.feri.coloring.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.ScreenUtils;

import si.um.feri.coloring.util.UiScale;
import si.um.feri.coloring.ColoringGame;
import si.um.feri.coloring.assets.AssetDescriptors;
import si.um.feri.coloring.assets.RegionNames;
import si.um.feri.coloring.common.GameSettings;
import si.um.feri.coloring.ui.Card;
import si.um.feri.coloring.ui.PaperBackground;
import si.um.feri.coloring.ui.PressEffect;
import si.um.feri.coloring.ui.Theme;
import si.um.feri.coloring.ui.Toggle;
import si.um.feri.coloring.ui.UiDrawables;

public class SettingsScreen extends ScreenAdapter {

    private static final float HORIZONTAL_PAD_MULTIPLIER = 0.04f;
    private static final float VERTICAL_UNIT_MULTIPLIER = 0.015f;
    private static final float CONTAINER_TOP_PAD = 3f;

    private static final float CARD_PADDING = 40f;
    private static final float CARD_GAP = 32f;
    private static final float BUTTON_SIZE = 96f;

    private final ColoringGame game;
    private final Stage stage;
    private final AssetManager assetManager;

    private BitmapFont titleFont;
    private BitmapFont textFont;
    private BitmapFont smallFont;

    public SettingsScreen(ColoringGame game) {
        this.game = game;
        this.assetManager = game.getAssetManager();
        this.stage = new Stage(game.getViewport(), game.getBatch());

        // Android back button returns to the profile
        stage.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (keycode == Input.Keys.BACK) {
                    goBack();
                    return true;
                }
                return false;
            }
        });
    }

    @Override
    public void show() {
        titleFont = assetManager.get(AssetDescriptors.BOLD72);
        textFont = assetManager.get(AssetDescriptors.BOLD44);
        smallFont = assetManager.get(AssetDescriptors.TEXT32);

        game.getNavBar().setVisible(false);
        Gdx.input.setCatchKey(Input.Keys.BACK, true);

        InputMultiplexer multiplexer = game.getMultiplexer();
        multiplexer.clear();
        multiplexer.addProcessor(stage);
        Gdx.input.setInputProcessor(multiplexer);

        buildUI();
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(Theme.PAPER);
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
        stage.dispose();
    }

    private void goBack() {
        game.setScreen(game.getProfileScreen());
    }

    // ==================== UI BUILDING ====================

    private void buildUI() {
        stage.clear();

        float screenW = stage.getViewport().getWorldWidth();
        float screenH = stage.getViewport().getWorldHeight();

        Table content = new Table();
        content.setFillParent(true);
        content.top();
        content.padTop(screenH * VERTICAL_UNIT_MULTIPLIER * CONTAINER_TOP_PAD + UiScale.safeTop(game.getViewport()));
        content.padLeft(screenW * HORIZONTAL_PAD_MULTIPLIER);
        content.padRight(screenW * HORIZONTAL_PAD_MULTIPLIER);
        content.defaults().expandX().fillX().padBottom(CARD_GAP);

        content.add(createHeader()).row();

        Card[] cards = {createGameCard(), createAboutCard()};
        for (int i = 0; i < cards.length; i++) {
            cards[i].popIn(i * 0.06f);
            content.add(cards[i]).row();
        }

        stage.addActor(new PaperBackground());
        stage.addActor(content);

        stage.getRoot().getColor().a = 0f;
        stage.getRoot().addAction(Actions.fadeIn(0.25f));
    }

    private Table createHeader() {
        TextureAtlas icons = assetManager.get(AssetDescriptors.ICON);

        ImageButton.ImageButtonStyle style = new ImageButton.ImageButtonStyle();
        style.up = UiDrawables.pixelBox(Theme.SURFACE, 6);
        style.down = UiDrawables.pixelBox(Theme.LINE, 6);
        style.imageUp = new TextureRegionDrawable(icons.findRegion(RegionNames.BACK_ICON));

        ImageButton backButton = new ImageButton(style);
        backButton.getImageCell().size(52);
        backButton.addListener(new PressEffect());
        backButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                goBack();
            }
        });

        Table header = new Table();
        header.left();
        header.add(backButton).size(BUTTON_SIZE);
        header.add(new Label("Settings", new Label.LabelStyle(titleFont, Theme.INK))).padLeft(32);
        return header;
    }

    private Card createCard() {
        Card card = new Card();
        card.pad(CARD_PADDING);
        return card;
    }

    private Card createGameCard() {
        Card card = createCard();
        card.add(new Label("Game", new Label.LabelStyle(smallFont, Theme.INK_SOFT))).left().colspan(2).row();

        final Toggle soundToggle = new Toggle(GameSettings.isSound());
        soundToggle.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                GameSettings.setSound(soundToggle.isChecked());
            }
        });
        addSettingRow(card, "Sounds", "Buttons and finished pictures", soundToggle);

        card.add(new Image(UiDrawables.solid(Theme.LINE))).colspan(2).expandX().fillX().height(2).row();

        final Toggle progressToggle = new Toggle(GameSettings.isShowProgress());
        progressToggle.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                GameSettings.setShowProgress(progressToggle.isChecked());
            }
        });
        addSettingRow(card, "Show progress bar", "How much of the picture is colored", progressToggle);

        card.add(new Image(UiDrawables.solid(Theme.LINE))).colspan(2).expandX().fillX().height(2).row();

        final Toggle gridToggle = new Toggle(GameSettings.isShowGrid());
        gridToggle.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                GameSettings.setShowGrid(gridToggle.isChecked());
            }
        });
        addSettingRow(card, "Show grid lines", "Lines between cells when zoomed in", gridToggle);

        card.add(new Image(UiDrawables.solid(Theme.LINE))).colspan(2).expandX().fillX().height(2).row();

        final Toggle vibrateToggle = new Toggle(GameSettings.isVibrate());
        vibrateToggle.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                GameSettings.setVibrate(vibrateToggle.isChecked());
            }
        });
        addSettingRow(card, "Vibrate", "Short buzz when you color a cell", vibrateToggle);

        return card;
    }

    private void addSettingRow(Table card, String name, String description, Toggle toggle) {
        Table text = new Table();
        text.left();
        text.add(new Label(name, new Label.LabelStyle(textFont, Theme.INK))).left().row();
        text.add(new Label(description, new Label.LabelStyle(smallFont, Theme.INK_SOFT))).left().padTop(4);

        card.add(text).expandX().fillX().padTop(24).padBottom(24);
        card.add(toggle).padLeft(24);
        card.row();
    }

    private Card createAboutCard() {
        Card card = createCard();
        card.left();
        card.add(new Label("About", new Label.LabelStyle(smallFont, Theme.INK_SOFT))).left().row();
        card.add(new Label("Pixel Painter", new Label.LabelStyle(textFont, Theme.INK))).left().padTop(16).row();
        card.add(new Label("Made by Andrija Obradovic", new Label.LabelStyle(smallFont, Theme.INK_SOFT))).left().padTop(4).row();
        card.add(new Label("github.com/OAndrija/pixel-painter", new Label.LabelStyle(smallFont, Theme.LILAC))).left().padTop(4);
        return card;
    }
}
