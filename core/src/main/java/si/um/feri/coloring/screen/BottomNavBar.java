package si.um.feri.coloring.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.ImageTextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;

import si.um.feri.coloring.ColoringGame;
import si.um.feri.coloring.assets.AssetDescriptors;

public class BottomNavBar extends Table {

    public enum Tab { GALLERY, LIBRARY, SETTINGS }
    private Tab currentTab;

    private static final int NAVBAR_HEIGHT = 160;
    private static final int ICON_UNSELECTED = 65;
    private static final int ICON_SELECTED = 77;

    private ImageTextButton galleryBtn;
    private ImageTextButton libraryBtn;
    private ImageTextButton settingsBtn;

    private final ColoringGame game;
    private final AssetManager assetManager;
    private final Skin skin;

    public BottomNavBar(ColoringGame game) {
        this.game = game;
        assetManager = game.getAssetManager();
        skin = assetManager.get(AssetDescriptors.SKIN);

        this.setFillParent(false);
        this.align(Align.bottom);
        this.setSize(Gdx.graphics.getWidth(), NAVBAR_HEIGHT);
        this.setPosition(0, 0);

//        this.setDebug(true);
//        this.debugAll();

        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.LIGHT_GRAY);
        pixmap.fill();
        Texture borderTexture = new Texture(pixmap);
        pixmap.dispose();

        Image borderLine = new Image(borderTexture);

        galleryBtn  = createNavButton("Gallery", "gallery", "gallery_selected");
        libraryBtn  = createNavButton("Store", "library", "library_selected");
        settingsBtn = createNavButton("Profile", "settings", "settings_selected");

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

        add(borderLine).expandX().fillX().height(2).colspan(3).row();

        add(galleryBtn).expandX().fillX().pad(5);
        add(libraryBtn).expandX().fillX().pad(5);
        add(settingsBtn).expandX().fillX().pad(5);
    }

    private ImageTextButton createNavButton(String text, String iconName, String iconSelectedName) {
        ImageTextButton.ImageTextButtonStyle style = new ImageTextButton.ImageTextButtonStyle();
        style.font = game.getAssetManager().get(AssetDescriptors.FONT32);
        style.fontColor = Color.LIGHT_GRAY;

        style.imageUp       = new TextureRegionDrawable(new Texture("icons/" + iconName + ".png"));
        style.imageDown     = style.imageUp;
        style.imageChecked  = new TextureRegionDrawable(new Texture("icons/" + iconSelectedName + ".png"));

        ImageTextButton btn = new ImageTextButton(text, style);

        btn.clearChildren();

        btn.add(btn.getImage())
            .size(ICON_UNSELECTED, ICON_UNSELECTED)
            .padBottom(6)
            .padTop(20)
            .row();

        btn.add(btn.getLabel())
            .padBottom(55)
            .padTop(6);

        btn.getLabel().setAlignment(Align.center);

        return btn;
    }

    public void setTab(Tab tab) {
        this.currentTab = tab;

        galleryBtn.setProgrammaticChangeEvents(false);
        libraryBtn.setProgrammaticChangeEvents(false);
        settingsBtn.setProgrammaticChangeEvents(false);

        updateButton(galleryBtn,  tab == Tab.GALLERY);
        updateButton(libraryBtn,  tab == Tab.LIBRARY);
        updateButton(settingsBtn, tab == Tab.SETTINGS);

        galleryBtn.setProgrammaticChangeEvents(true);
        libraryBtn.setProgrammaticChangeEvents(true);
        settingsBtn.setProgrammaticChangeEvents(true);
    }

    private void updateButton(ImageTextButton btn, boolean selected) {
        btn.setChecked(selected);
        btn.getLabel().setColor(selected ? Color.BLACK : Color.LIGHT_GRAY);

        Cell imageCell = btn.getCell(btn.getImage());

        if (imageCell != null) {
            if (selected) {
                imageCell.size(ICON_SELECTED, ICON_SELECTED);
            } else {
                imageCell.size(ICON_UNSELECTED, ICON_UNSELECTED);
            }
        }
        btn.invalidateHierarchy();
    }
}
