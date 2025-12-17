package si.um.feri.coloring.screen;

import com.badlogic.gdx.*;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.Viewport;

import si.um.feri.coloring.ColoringGame;
import si.um.feri.coloring.assets.AssetDescriptors;

public class SettingsScreen extends ScreenAdapter {

    private static final String TAG = SettingsScreen.class.getSimpleName();

    private final ColoringGame game;
    private final Stage stage;
    private final AssetManager assetManager;
    private final Viewport viewport;

    private Preferences preferences;

    private Texture pillBackgroundTexture;
    private Texture containerBackgroundTexture;
    private Texture separatorTexture;

    // Preference keys
    private static final String PREF_MENU_MUSIC = "menu_music";
    private static final String PREF_GAMEPLAY_MUSIC = "gameplay_music";
    private static final String PREF_COMPLETION_SOUND = "completion_sound";

    // CheckBox references to save their state
    private CheckBox menuMusicCheckBox;
    private CheckBox gameplayMusicCheckBox;
    private CheckBox completionSoundCheckBox;

    public SettingsScreen(ColoringGame game) {
        this.game = game;
        this.assetManager = game.getAssetManager();
        this.viewport = game.getViewport();
        this.stage = new Stage(viewport, game.getBatch());

        // Initialize preferences
        preferences = Gdx.app.getPreferences("ColoringGameSettings");
        Gdx.app.log(TAG, "Preferences initialized");

        createPillBackground();
        createContainerBackground();
        createSeparator();
    }

    // ================= BACKGROUNDS =================

    private void createContainerBackground() {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        containerBackgroundTexture = new Texture(pixmap);
        pixmap.dispose();
    }

    private void createPillBackground() {
        int height = 110;
        int width = 350;
        int radius = height / 2;

        Pixmap pixmap = new Pixmap(width, height, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.CLEAR);
        pixmap.fill();

        pixmap.setColor(Color.WHITE);
        pixmap.fillRectangle(radius, 0, width - 2 * radius, height);
        pixmap.fillCircle(radius, radius, radius);
        pixmap.fillCircle(width - radius, radius, radius);

        pillBackgroundTexture = new Texture(pixmap);
        pixmap.dispose();
    }

    private void createSeparator() {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(new Color(0.85f, 0.85f, 0.88f, 1f));
        pixmap.fill();
        separatorTexture = new Texture(pixmap);
        pixmap.dispose();
    }

    // ================= LIFECYCLE =================

    @Override
    public void show() {
        Gdx.app.log(TAG, "Screen shown - loading preferences");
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

        float horizontalPad = screenW * 0.02f;
        float verticalUnit = screenH * 0.015f;

        float sectionWidth = screenW - (horizontalPad * 2f);

        // HEADER
        Table header = createHeader(horizontalPad, verticalUnit);
        stage.addActor(header);

        // ================= SCROLL CONTENT =================
        Table content = new Table();
        content.top();
        content.defaults().expandX().fillX();

        Skin skin = assetManager.get(AssetDescriptors.SKIN);

        // Create Sounds section
        addSettingsSection(content, "Sounds", sectionWidth, verticalUnit, skin, new SettingItem[]{
            new SettingItem("Play menu music", PREF_MENU_MUSIC, cb -> menuMusicCheckBox = cb),
            new SettingItem("Play gameplay music", PREF_GAMEPLAY_MUSIC, cb -> gameplayMusicCheckBox = cb),
            new SettingItem("Sound effect when complete", PREF_COMPLETION_SOUND, cb -> completionSoundCheckBox = cb)
        });
        content.row();

        // Create Vibrations section
        addSettingsSection(content, "Vibrations", sectionWidth, verticalUnit, skin, new SettingItem[]{
            new SettingItem("Vibrate on tap", "vibrate_tap", null),
            new SettingItem("Vibrate on complete", "vibrate_complete", null)
        });
        content.row();

        // Create Gameplay section
        addSettingsSection(content, "Gameplay", sectionWidth, verticalUnit, skin, new SettingItem[]{
            new SettingItem("Show hints", "show_hints", null),
            new SettingItem("Auto-save progress", "auto_save", null)
        });

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setScrollingDisabled(true, false);
        scrollPane.setFadeScrollBars(false);
        scrollPane.setOverscroll(false, true);
        scrollPane.setSmoothScrolling(true);

        Table container = new Table();
        container.setFillParent(true);
        container.padTop(verticalUnit * 6f);
        container.padLeft(horizontalPad);
        container.padRight(horizontalPad);
        container.add(scrollPane).expand().fill();

        stage.addActor(container);

        // Android BACK
        stage.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (keycode == Input.Keys.BACK) {
                    Gdx.app.log(TAG, "Android BACK pressed - saving preferences");
                    savePreferences();
                    game.setScreen(game.getProfileScreen());
                    return true;
                }
                return false;
            }
        });
    }

    // Helper class to define setting items
    private static class SettingItem {
        String label;
        String prefKey;
        CheckBoxCallback callback;

        SettingItem(String label, String prefKey, CheckBoxCallback callback) {
            this.label = label;
            this.prefKey = prefKey;
            this.callback = callback;
        }
    }

    // Functional interface for checkbox callbacks
    private interface CheckBoxCallback {
        void onCheckBoxCreated(CheckBox checkBox);
    }

    private void addSettingsSection(Table parent, String title, float width, float verticalUnit,
                                    Skin skin, SettingItem[] items) {
        BitmapFont titleFont = assetManager.get(AssetDescriptors.FONT64);
        Label.LabelStyle titleStyle = new Label.LabelStyle(titleFont, Color.BLACK);

        Table container = new Table();
        container.setBackground(new TextureRegionDrawable(containerBackgroundTexture));

        Label titleLabel = new Label(title, titleStyle);
        titleLabel.setColor(new Color(0.25f, 0.25f, 0.25f, 1f));

        container.add(titleLabel)
            .expandX()
            .center()
            .padTop(verticalUnit * 2f)
            .padBottom(verticalUnit * 2f);
        container.row();

        // Add separator after title
        Image separator1 = new Image(separatorTexture);
        container.add(separator1).height(1).fillX().padLeft(verticalUnit * 2f).padRight(verticalUnit * 2f);
        container.row();

        // Set defaults AFTER adding the title
        container.defaults().fillX();

        // Add all setting items
        for (int i = 0; i < items.length; i++) {
            SettingItem item = items[i];
            CheckBox checkBox = addSettingRow(container, skin, item.label, verticalUnit, item.prefKey);

            // Call the callback if provided to store the checkbox reference
            if (item.callback != null) {
                item.callback.onCheckBoxCreated(checkBox);
            }

            // Add separator between items (but not after the last one)
            if (i < items.length - 1) {
                addSeparator(container, verticalUnit);
            }
        }

        parent.add(container)
            .width(width)
            .expandX()
            .fillX()
            .padBottom(verticalUnit);
    }

    private CheckBox addSettingRow(Table parent, Skin skin, String text, float verticalUnit, String prefKey) {
        Table row = new Table();

        // LABEL
        BitmapFont font = assetManager.get(AssetDescriptors.FONT48);
        Label.LabelStyle labelStyle = new Label.LabelStyle(font, Color.BLACK);
        Label label = new Label(text, labelStyle);
        label.setColor(new Color(0.35f, 0.35f, 0.4f, 1f));

        // CHECKBOX
        CheckBox checkBox = new CheckBox("", skin);
        // Load saved preference (default to true if not set)
        boolean isChecked = preferences.getBoolean(prefKey, true);
        checkBox.setChecked(isChecked);
        Gdx.app.log(TAG, "Loaded preference: " + prefKey + " = " + isChecked);

        // Make checkbox bigger by scaling the entire widget
        float checkboxScale = 3.0f;
        checkBox.setTransform(true);
        checkBox.setScale(checkboxScale);

        row.add(label)
            .expandX()
            .left()
            .padLeft(verticalUnit * 2f);

        row.add(checkBox)
            .padRight(verticalUnit * 2f);

        parent.add(row)
            .expandX()
            .fillX()
            .height(verticalUnit * 5f);

        parent.row();

        return checkBox;
    }

    private void addSeparator(Table parent, float verticalUnit) {
        Image separator = new Image(separatorTexture);
        parent.add(separator)
            .height(2)
            .fillX()
            .padLeft(verticalUnit * 2f)
            .padRight(verticalUnit * 2f)
            .padTop(verticalUnit)
            .padBottom(verticalUnit);
        parent.row();
    }

    private Table createHeader(float horizontalPad, float verticalUnit) {
        Table header = new Table();
        header.setFillParent(true);
        header.top();
        header.padTop(verticalUnit * 2f);
        header.padLeft(horizontalPad);
        header.padRight(horizontalPad);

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

        header.add(backStack)
            .size(verticalUnit * 9f, verticalUnit * 3.5f)
            .left()
            .expandX();

        header.add().size(verticalUnit * 3.5f).right();

        return header;
    }

    // ================= PREFERENCES =================

    private void savePreferences() {
        Gdx.app.log(TAG, "=== Saving preferences ===");

        if (menuMusicCheckBox != null) {
            boolean value = menuMusicCheckBox.isChecked();
            preferences.putBoolean(PREF_MENU_MUSIC, value);
            Gdx.app.log(TAG, "Saved: " + PREF_MENU_MUSIC + " = " + value);
        }

        if (gameplayMusicCheckBox != null) {
            boolean value = gameplayMusicCheckBox.isChecked();
            preferences.putBoolean(PREF_GAMEPLAY_MUSIC, value);
            Gdx.app.log(TAG, "Saved: " + PREF_GAMEPLAY_MUSIC + " = " + value);
        }

        if (completionSoundCheckBox != null) {
            boolean value = completionSoundCheckBox.isChecked();
            preferences.putBoolean(PREF_COMPLETION_SOUND, value);
            Gdx.app.log(TAG, "Saved: " + PREF_COMPLETION_SOUND + " = " + value);
        }

        preferences.flush();
        Gdx.app.log(TAG, "Preferences flushed to disk");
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
        Gdx.app.log(TAG, "Screen hidden - saving preferences");
        savePreferences();
        game.getNavBar().setVisible(true);
        Gdx.input.setCatchKey(Input.Keys.BACK, false);
    }

    @Override
    public void dispose() {
        Gdx.app.log(TAG, "Screen disposed");
        if (pillBackgroundTexture != null) pillBackgroundTexture.dispose();
        if (containerBackgroundTexture != null) containerBackgroundTexture.dispose();
        if (separatorTexture != null) separatorTexture.dispose();
        stage.dispose();
    }
}
