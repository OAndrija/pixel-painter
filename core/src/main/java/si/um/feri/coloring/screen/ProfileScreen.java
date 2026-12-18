package si.um.feri.coloring.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;

import si.um.feri.coloring.util.UiScale;
import si.um.feri.coloring.ColoringGame;
import si.um.feri.coloring.assets.AssetDescriptors;
import si.um.feri.coloring.assets.RegionNames;
import si.um.feri.coloring.common.GameManager;
import si.um.feri.coloring.model.PixelArtItem;
import si.um.feri.coloring.ui.Card;
import si.um.feri.coloring.ui.FillBar;
import si.um.feri.coloring.ui.PaperBackground;
import si.um.feri.coloring.ui.PressEffect;
import si.um.feri.coloring.ui.ScreenTitle;
import si.um.feri.coloring.ui.Theme;
import si.um.feri.coloring.ui.UiDrawables;
import si.um.feri.coloring.ui.navigation.BottomNavBar;

public class ProfileScreen extends ScreenAdapter {

    private static final float HORIZONTAL_PAD_MULTIPLIER = 0.04f;
    private static final float VERTICAL_UNIT_MULTIPLIER = 0.015f;
    private static final float CONTAINER_TOP_PAD = 3f;

    private static final float CARD_PADDING = 40f;
    private static final float SECTION_GAP = 56f;
    private static final float LEVEL_BOX_SIZE = 150f;
    private static final float BUTTON_SIZE = 96f;
    private static final float SHELF_PICTURE_SIZE = 220f;

    private final ColoringGame game;
    private final Stage stage;
    private final AssetManager assetManager;

    private BitmapFont titleFont;
    private BitmapFont headingFont;
    private BitmapFont textFont;
    private BitmapFont smallNumberFont;
    private BitmapFont bigNumberFont;

    public ProfileScreen(ColoringGame game) {
        this.game = game;
        this.assetManager = game.getAssetManager();
        this.stage = new Stage(game.getViewport(), game.getBatch());
    }

    @Override
    public void show() {
        titleFont = assetManager.get(AssetDescriptors.BOLD72);
        headingFont = assetManager.get(AssetDescriptors.BOLD44);
        textFont = assetManager.get(AssetDescriptors.TEXT32);
        smallNumberFont = assetManager.get(AssetDescriptors.FONT48);
        bigNumberFont = assetManager.get(AssetDescriptors.FONT64);

        GameManager.INSTANCE.reloadProgress();

        game.getNavBar().setTab(BottomNavBar.Tab.PROFILE);
        setInput();
        buildUI();
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(Theme.PAPER);
        stage.act(delta);
        stage.draw();
        game.getNavStage().act(delta);
        game.getNavStage().draw();
    }

    @Override
    public void dispose() {
        stage.dispose();
    }

    private void setInput() {
        InputMultiplexer multiplexer = game.getMultiplexer();
        multiplexer.clear();
        multiplexer.addProcessor(stage);
        multiplexer.addProcessor(game.getNavStage());
        Gdx.input.setInputProcessor(multiplexer);
    }

    // ==================== UI BUILDING ====================

    private void buildUI() {
        stage.clear();

        float screenW = stage.getViewport().getWorldWidth();
        float screenH = stage.getViewport().getWorldHeight();
        float horizontalPad = screenW * HORIZONTAL_PAD_MULTIPLIER;
        float verticalUnit = screenH * VERTICAL_UNIT_MULTIPLIER;

        Card levelCard = createLevelCard();
        Card statsCard = createStatsCard();
        levelCard.popIn(0f);
        statsCard.popIn(0.06f);

        Table content = new Table();
        content.top();
        content.defaults().expandX().fillX();
        content.add(createHeader()).padBottom(verticalUnit * 2).row();
        content.add(levelCard).padBottom(40).row();
        content.add(statsCard).padBottom(SECTION_GAP).row();
        content.add(new Label("Finished pictures", new Label.LabelStyle(headingFont, Theme.INK))).row();
        content.add(createShelf()).padBottom(24).row();

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setScrollingDisabled(true, false);
        scrollPane.setOverscroll(false, true);

        Table container = new Table();
        container.setFillParent(true);
        container.padTop(verticalUnit * CONTAINER_TOP_PAD + UiScale.safeTop(game.getViewport()));
        container.padBottom(game.getNavBar().getHeight());
        container.padLeft(horizontalPad);
        container.padRight(horizontalPad);
        container.add(scrollPane).expand().fill();

        stage.addActor(new PaperBackground());
        stage.addActor(container);

        stage.getRoot().getColor().a = 0f;
        stage.getRoot().addAction(Actions.fadeIn(0.25f));
    }

    private Table createHeader() {
        ScreenTitle title = new ScreenTitle("Profile", "Your painting so far", titleFont, textFont);

        TextureAtlas icons = assetManager.get(AssetDescriptors.ICONS_PROFILE);
        ImageButton.ImageButtonStyle style = new ImageButton.ImageButtonStyle();
        style.up = UiDrawables.pixelBox(Theme.SURFACE, 6);
        style.down = UiDrawables.pixelBox(Theme.LINE, 6);
        style.imageUp = new TextureRegionDrawable(icons.findRegion(RegionNames.SETTINGS_ICON));

        ImageButton settingsButton = new ImageButton(style);
        settingsButton.getImageCell().size(56);
        settingsButton.addListener(new PressEffect());
        settingsButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                game.setScreen(game.getSettingsScreen());
            }
        });

        Table header = new Table();
        header.add(title).expandX().fillX();
        header.add(settingsButton).size(BUTTON_SIZE).top();
        return header;
    }

    /** Level in a big peach box, with the XP bar towards the next level. */
    private Card createLevelCard() {
        GameManager manager = GameManager.INSTANCE;
        int level = manager.getLevel();
        int xpInLevel = manager.getCurrentXP() - manager.getXPForCurrentLevel();
        int xpForLevel = manager.getXPForNextLevel() - manager.getXPForCurrentLevel();

        Table levelBox = new Table();
        levelBox.setBackground(UiDrawables.pixelBox(Theme.PEACH, 10));
        levelBox.add(new Label(String.valueOf(level), new Label.LabelStyle(assetManager.get(AssetDescriptors.FONT64), Color.WHITE)));

        Table info = new Table();
        info.left();
        info.add(new Label("Level " + level, new Label.LabelStyle(headingFont, Theme.INK))).left().row();
        info.add(new FillBar(manager.getLevelProgress(), Theme.PEACH)).expandX().fillX().height(14).padTop(12).row();
        info.add(new Label(xpInLevel + "/" + xpForLevel + " XP", new Label.LabelStyle(smallNumberFont, Theme.PEACH_DEEP)))
            .left().padTop(12).row();
        info.add(new Label(manager.getXPUntilNextLevel() + " XP more to reach level " + (level + 1),
            new Label.LabelStyle(textFont, Theme.INK_SOFT))).left().padTop(4);

        Card card = new Card();
        card.pad(CARD_PADDING);
        card.add(levelBox).size(LEVEL_BOX_SIZE);
        card.add(info).expandX().fillX().padLeft(36);
        return card;
    }

    private Card createStatsCard() {
        GameManager manager = GameManager.INSTANCE;

        Card card = new Card();
        card.pad(CARD_PADDING, CARD_PADDING, CARD_PADDING - 32, CARD_PADDING);
        card.defaults().expandX().fillX().left().padBottom(32);

        int pixels = manager.getPixelsColored();
        int pictures = manager.getImagesCompleted();
        card.add(createStat(String.valueOf(pixels), pixels == 1 ? "pixel colored" : "pixels colored"));
        card.add(createStat(String.valueOf(pictures), pictures == 1 ? "picture finished" : "pictures finished")).row();
        card.add(createStat(formatTime(manager.getTimeSpentColoring()), "spent painting"));
        card.add(createStat(String.valueOf(manager.getTotalXPEarned()), "XP earned"));
        return card;
    }

    private Table createStat(String value, String name) {
        Table stat = new Table();
        stat.left();
        stat.add(new Label(value, new Label.LabelStyle(bigNumberFont, Theme.INK))).left().row();
        stat.add(new Label(name, new Label.LabelStyle(textFont, Theme.INK_SOFT))).left().padTop(8);
        return stat;
    }

    /** A row of finished pictures that scrolls sideways. Tap one to look at it again. */
    private Table createShelf() {
        Array<PixelArtItem> finished = game.getGalleryScreen().getFinishedItems();

        if (finished.size == 0) {
            Card empty = new Card();
            empty.pad(36, CARD_PADDING, 40, CARD_PADDING);
            Label hint = new Label("Pictures you finish will show up here.", new Label.LabelStyle(textFont, Theme.INK_SOFT));
            hint.setWrap(true);
            empty.add(hint).expandX().fillX();
            Table wrapper = new Table();
            wrapper.add(empty).expandX().fillX().padTop(24);
            return wrapper;
        }

        Table row = new Table();
        row.left();
        for (int i = 0; i < finished.size; i++) {
            row.add(createShelfPicture(finished.get(i))).padRight(28).padTop(24).padBottom(16);
        }

        ScrollPane shelf = new ScrollPane(row);
        shelf.setScrollingDisabled(false, true);
        shelf.setOverscroll(true, false);

        Table wrapper = new Table();
        wrapper.add(shelf).expandX().fillX();
        return wrapper;
    }

    private Card createShelfPicture(final PixelArtItem item) {
        Texture preview = game.getGalleryScreen().getPreviewTexture(item);

        Card frame = new Card();
        frame.pad(16);
        if (preview != null) {
            frame.add(new Image(preview)).size(SHELF_PICTURE_SIZE);
        }

        frame.addListener(new PressEffect());
        frame.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                game.setScreen(new GameScreen(game, item));
            }
        });
        return frame;
    }

    private String formatTime(int seconds) {
        int hours = seconds / 3600;
        int minutes = (seconds % 3600) / 60;
        if (hours == 0) {
            return minutes + "m";
        }
        return hours + "h " + minutes + "m";
    }
}
