package si.um.feri.coloring.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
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
import si.um.feri.coloring.assets.RegionNames;

public class BottomNavBar extends Table {

    public enum Tab {GALLERY, LIBRARY, SETTINGS}

    private Tab currentTab;

    private static final int NAVBAR_HEIGHT = 160;
    private static final int ICON_UNSELECTED = 65;
    private static final int ICON_SELECTED = 77;

    private ImageTextButton galleryBtn;
    private ImageTextButton libraryBtn;
    private ImageTextButton settingsBtn;
    private Image borderLine;
    private Image underline;

    private final ColoringGame game;
    private final AssetManager assetManager;
    private final Skin skin;

    private float underlineX;       // current x position
    private float underlineTargetX; // where it should move
    private float underlineWidth;   // current width
    private float underlineTargetWidth;
    private float underlineAlpha = 0f;
    private float underlineAlphaTarget = 1f;

    private float thickness = 6f;  // underline thickness
    private float radius = 3f;     // roundness
    private float underlineY;      // dynamic y offset
    private final float spring = 12f;      // spring stiffness
    private final float damping = 8f;      // damping factor


    public BottomNavBar(ColoringGame game) {
        this.game = game;
        this.assetManager = game.getAssetManager();
        this.skin = assetManager.get(AssetDescriptors.SKIN);

        setupTable();
        createBorder();
        createButtons();
        attachListeners();
        buildUI();
        createUnderline();

        setTab(Tab.GALLERY);
    }

    private void setupTable() {
        setFillParent(false);
        align(Align.bottom);
        setSize(Gdx.graphics.getWidth(), NAVBAR_HEIGHT);
        setPosition(0, 0);
    }

    private void createBorder() {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.LIGHT_GRAY);
        pixmap.fill();
        Texture borderTexture = new Texture(pixmap);
        pixmap.dispose();

        borderLine = new Image(borderTexture);
    }

    private void createUnderline() {
        Pixmap p = new Pixmap(20, 20, Pixmap.Format.RGBA8888);
        p.setBlending(Pixmap.Blending.SourceOver);

        p.setColor(Color.WHITE); // base color (will be tinted later)
        p.fill();

        Texture t = new Texture(p);
        p.dispose();

        underline = new Image(t);
        underline.setColor(1, 1, 1, 0); // starts invisible

        underlineY = 8f; // visually nicer
        underlineX = underlineTargetX = 0;
        underlineWidth = underlineTargetWidth = 0;

        addActor(underline);
        underline.toFront();
    }

    private void attachListeners() {

        galleryBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Gdx.app.log("NAV", "Switching to GALLERY — reused instance: "
                    + game.getGalleryScreen());
                game.setScreen(game.getGalleryScreen());
            }
        });

        libraryBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Gdx.app.log("NAV", "Switching to LIBRARY — reused instance: "
                    + game.getLibraryScreen());
                game.setScreen(game.getLibraryScreen());
            }
        });

        settingsBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Gdx.app.log("NAV", "Switching to SETTINGS — reused instance: "
                    + game.getSettingsScreen());
                game.setScreen(game.getSettingsScreen());
            }
        });
    }

    private void buildUI() {
        add(borderLine).expandX().fillX().height(2).colspan(3).row();

        add(galleryBtn).expandX().fillX().pad(5);
        add(libraryBtn).expandX().fillX().pad(5);
        add(settingsBtn).expandX().fillX().pad(5);
    }

    private void createButtons() {
        galleryBtn = createNavButton(
            "Gallery",
            RegionNames.GALLERY_ICON,
            RegionNames.GALLERY_SELECTED_ICON);

        libraryBtn = createNavButton(
            "Store",
            RegionNames.LIBRARY_ICON,
            RegionNames.LIBRARY_SELECTED_ICON);

        settingsBtn = createNavButton(
            "Profile",
            RegionNames.SETTINGS_ICON,
            RegionNames.SETTINGS_SELECTED_ICON);
    }


    private ImageTextButton createNavButton(String text, String iconUpName, String iconSelectedName) {
        ImageTextButton.ImageTextButtonStyle style = createButtonStyle(iconUpName, iconSelectedName);

        ImageTextButton btn = new ImageTextButton(text, style);

        btn.clearChildren();

        btn.add(btn.getImage())
            .size(ICON_UNSELECTED)
            .padTop(20)
            .padBottom(6)
            .row();

        btn.add(btn.getLabel())
            .padTop(6)
            .padBottom(55)
            .center();

        return btn;
    }

    private ImageTextButton.ImageTextButtonStyle createButtonStyle(String iconUp, String iconSelected) {
        TextureAtlas atlas = assetManager.get(AssetDescriptors.ICON);

        ImageTextButton.ImageTextButtonStyle style = new ImageTextButton.ImageTextButtonStyle();
        style.font = game.getAssetManager().get(AssetDescriptors.FONT32);
        style.fontColor = Color.LIGHT_GRAY;

        style.imageUp = new TextureRegionDrawable(atlas.findRegion(iconUp));
        style.imageDown = style.imageUp;
        style.imageChecked = new TextureRegionDrawable(atlas.findRegion(iconSelected));

        return style;
    }


    public void setTab(Tab tab) {
        currentTab = tab;

        disableButtonEvents();

        updateButton(galleryBtn, tab == Tab.GALLERY);
        updateButton(libraryBtn, tab == Tab.LIBRARY);
        updateButton(settingsBtn, tab == Tab.SETTINGS);

        enableButtonEvents();

        updateUnderlineTarget(tab);
    }

    private Color getTabColor(Tab tab) {
        switch (tab) {
            case GALLERY: return new Color(0.20f, 0.80f, 0.40f, 1f); // blue
            case LIBRARY: return new Color(1f, 0.40f, 0.20f, 1f);// green
            case SETTINGS: return new Color(0.10f, 0.60f, 1f, 1f); // orange
            default: return Color.WHITE;
        }
    }

    private void updateUnderlineTarget(Tab tab) {
        Cell<?> cell = null;

        switch (tab) {
            case GALLERY: cell = getCell(galleryBtn); break;
            case LIBRARY: cell = getCell(libraryBtn); break;
            case SETTINGS: cell = getCell(settingsBtn); break;
        }

        if (cell == null) return;

        float x = cell.getActorX();
        float w = cell.getActorWidth();

        underlineTargetX = x + w * 0.10f;
        underlineTargetWidth = w * 0.80f;

        underlineAlphaTarget = 1f;

        underline.setColor(getTabColor(tab));

        thickness = 8f;
    }

    private void disableButtonEvents() {
        galleryBtn.setProgrammaticChangeEvents(false);
        libraryBtn.setProgrammaticChangeEvents(false);
        settingsBtn.setProgrammaticChangeEvents(false);
    }

    private void enableButtonEvents() {
        galleryBtn.setProgrammaticChangeEvents(true);
        libraryBtn.setProgrammaticChangeEvents(true);
        settingsBtn.setProgrammaticChangeEvents(true);
    }

    private void updateButton(ImageTextButton btn, boolean selected) {
        btn.setChecked(selected);
        btn.getLabel().setColor(selected ? Color.BLACK : Color.LIGHT_GRAY);

        Cell<?> cell = btn.getCell(btn.getImage());
        if (cell != null) {
            int size = selected ? ICON_SELECTED : ICON_UNSELECTED;
            cell.size(size, size);
        }

        btn.invalidateHierarchy();
    }

    @Override
    public void act(float delta) {
        super.act(delta);

        // ✦ 1. Smooth spring horizontal motion
        underlineX += (underlineTargetX - underlineX) * spring * delta;
        underlineWidth += (underlineTargetWidth - underlineWidth) * spring * delta;

        underlineX -= (underlineX - underlineTargetX) * damping * delta * 0.1f;

        // ✦ 2. Fade in (opacity animation)
        underlineAlpha += (underlineAlphaTarget - underlineAlpha) * 6f * delta;
        underline.getColor().a = underlineAlpha;

        // ✦ 3. Pop animation → thickness shrinks back
        thickness += (6f - thickness) * 10f * delta;

        // ✦ 4. Apply position/size
        underline.setBounds(
            underlineX,
            underlineY,
            underlineWidth,
            thickness
        );
    }
}
