package si.um.feri.coloring.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.ImageTextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;

import si.um.feri.coloring.ColoringGame;
import si.um.feri.coloring.assets.AssetDescriptors;

public class BottomNavBar extends Table {

    public enum Tab { GALLERY, LIBRARY, SETTINGS }
    private Tab currentTab;

    private static final int NAVBAR_HEIGHT = 200;

    private ImageTextButton galleryBtn;
    private ImageTextButton libraryBtn;
    private ImageTextButton settingsBtn;

    private final ColoringGame game;
    private final Skin skin;

    public BottomNavBar(ColoringGame game, Skin skin) {
        this.game = game;
        this.skin = skin;

        this.setFillParent(false);
        this.align(Align.bottom);
        this.setSize(Gdx.graphics.getWidth(), NAVBAR_HEIGHT);
        this.setPosition(0, 0);

        galleryBtn  = createNavButton("Gallery", "gallery", "gallery_selected");
        libraryBtn  = createNavButton("Library", "library", "library_selected");
        settingsBtn = createNavButton("Settings", "settings", "settings_selected");

        galleryBtn.addListener(new ChangeListener() {
            @Override public void changed(ChangeEvent event, Actor actor) {
                game.setScreen(new GalleryScreen(game));
            }
        });

        libraryBtn.addListener(new ChangeListener() {
            @Override public void changed(ChangeEvent event, Actor actor) {
                game.setScreen(new LibraryScreen(game));
            }
        });

        settingsBtn.addListener(new ChangeListener() {
            @Override public void changed(ChangeEvent event, Actor actor) {
                game.setScreen(new SettingsScreen(game));
            }
        });

        add(galleryBtn).expandX().fillX().pad(5);
        add(libraryBtn).expandX().fillX().pad(5);
        add(settingsBtn).expandX().fillX().pad(5);
    }


    // ------------------------------------------------------------------------
    // Creates an ImageTextButton with two icons: normal + selected
    // ------------------------------------------------------------------------
    private ImageTextButton createNavButton(String text, String iconName, String iconSelectedName) {

        ImageTextButton.ImageTextButtonStyle style = new ImageTextButton.ImageTextButtonStyle();
        style.font = game.getAssetManager().get(AssetDescriptors.FONT32);
        style.fontColor = Color.GRAY;

        style.imageUp    = new TextureRegionDrawable(new Texture("icons/" + iconName + ".png"));
        style.imageDown  = style.imageUp;
        style.imageChecked = new TextureRegionDrawable(new Texture("icons/" + iconSelectedName + ".png"));

        ImageTextButton btn = new ImageTextButton(text, style);
        btn.getLabelCell().padTop(4); // small space under icon
        btn.getImageCell().size(48, 48).padBottom(2);
        btn.getLabel().setAlignment(Align.center);

        return btn;
    }

    // ------------------------------------------------------------------------
    // Highlight selected tab (icon + text color changes)
    // ------------------------------------------------------------------------
    public void setTab(Tab tab) {
        this.currentTab = tab;

        // disable change events to avoid infinite recursion
        galleryBtn.setProgrammaticChangeEvents(false);
        libraryBtn.setProgrammaticChangeEvents(false);
        settingsBtn.setProgrammaticChangeEvents(false);

        updateButtonState(galleryBtn,  tab == Tab.GALLERY);
        updateButtonState(libraryBtn,  tab == Tab.LIBRARY);
        updateButtonState(settingsBtn, tab == Tab.SETTINGS);

        // re-enable
        galleryBtn.setProgrammaticChangeEvents(true);
        libraryBtn.setProgrammaticChangeEvents(true);
        settingsBtn.setProgrammaticChangeEvents(true);
    }


    private void updateButtonState(ImageTextButton btn, boolean selected) {
        btn.setChecked(selected);  // does NOT fire listeners now
        btn.getLabel().setColor(selected ? Color.BLACK : Color.GRAY);
    }

}


