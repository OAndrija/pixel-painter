package si.um.feri.coloring.ui.navigation;

import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.ImageTextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;

import si.um.feri.coloring.ColoringGame;
import si.um.feri.coloring.assets.AssetDescriptors;
import si.um.feri.coloring.assets.RegionNames;
import si.um.feri.coloring.ui.Theme;

public class BottomNavBar extends Table {

    public enum Tab {GALLERY, LIBRARY, PROFILE}

    private ImageTextButton galleryBtn;
    private ImageTextButton libraryBtn;
    private ImageTextButton profileBtn;
    private Image borderLine;

    private BottomNavUnderline underline;

    private final ColoringGame game;
    private final AssetManager assetManager;

    // Responsive sizes
    private final float navbarHeight;
    private final float iconUnselected;
    private final float iconSelected;
    private final float verticalPad;

    public BottomNavBar(ColoringGame game) {
        this.game = game;
        this.assetManager = game.getAssetManager();

        // Calculate responsive sizes based on screen height
        float screenH = game.getViewport().getWorldHeight();
        this.navbarHeight = screenH * 0.08f;
        this.iconUnselected = navbarHeight * 0.32f;
        this.iconSelected = navbarHeight * 0.38f;
        this.verticalPad = navbarHeight * 0.025f;

        setupTable();
        createBorder();
        createButtons();
        attachListeners();
        buildUI();
        createUnderline();

        // The icons and labels can need a bit more than navbarHeight. Make the bar as tall as its content,
        // otherwise the content sticks out above the white background and leaves a gap under the top line.
        setSize(game.getViewport().getWorldWidth(), Math.max(navbarHeight, getPrefHeight()));
        setPosition(0, 0);

        invalidateHierarchy();
        validate();

        setTab(Tab.GALLERY);
    }

    private void setupTable() {
        setFillParent(false);
        // Content starts at the top, so the top line always sits on the edge of the white background
        align(Align.top);

        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE);
        pm.fill();
        Texture bg = new Texture(pm);
        pm.dispose();

        setBackground(new TextureRegionDrawable(bg));
    }

    private void createBorder() {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Theme.LINE);
        pixmap.fill();
        Texture borderTexture = new Texture(pixmap);
        pixmap.dispose();
        borderLine = new Image(borderTexture);
    }

    private void createUnderline() {
        underline = new BottomNavUnderline();
        addActor(underline);
        underline.toFront();
    }

    private void attachListeners() {
        galleryBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                game.setScreen(game.getGalleryScreen());
            }
        });

        libraryBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                game.setScreen(game.getLibraryScreen());
            }
        });

        profileBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                game.setScreen(game.getProfileScreen());
            }
        });
    }

    private void buildUI() {
        add(borderLine)
            .expandX()
            .fillX()
            .height(2)
            .colspan(3)
            .row();

        add(galleryBtn).expandX().expandY().fillX().bottom().pad(verticalPad);
        add(libraryBtn).expandX().expandY().fillX().bottom().pad(verticalPad);
        add(profileBtn).expandX().expandY().fillX().bottom().pad(verticalPad);
    }

    private void createButtons() {
        galleryBtn = createNavButton("Gallery", RegionNames.GALLERY_ICON, RegionNames.GALLERY_SELECTED_ICON);
        libraryBtn = createNavButton("Library", RegionNames.LIBRARY_ICON, RegionNames.LIBRARY_SELECTED_ICON);
        profileBtn = createNavButton("Profile", RegionNames.PROFILE_ICON, RegionNames.PROFILE_SELECTED_ICON);
    }

    private ImageTextButton createNavButton(String text, String iconUpName, String iconSelectedName) {
        ImageTextButton.ImageTextButtonStyle style = createButtonStyle(iconUpName, iconSelectedName);
        ImageTextButton btn = new ImageTextButton(text, style);

        btn.clearChildren();

        float iconTopPad = navbarHeight * 0.10f;
        float iconBottomPad = navbarHeight * 0.03f;
        float labelTopPad = navbarHeight * 0.03f;
        float labelBottomPad = navbarHeight * 0.27f;

        btn.add(btn.getImage())
            .size(iconUnselected)
            .padTop(iconTopPad)
            .padBottom(iconBottomPad)
            .row();

        btn.add(btn.getLabel())
            .padTop(labelTopPad)
            .padBottom(labelBottomPad)
            .center();

        return btn;
    }

    private ImageTextButton.ImageTextButtonStyle createButtonStyle(String iconUp, String iconSelected) {
        TextureAtlas atlas = assetManager.get(AssetDescriptors.ICON);
        ImageTextButton.ImageTextButtonStyle style = new ImageTextButton.ImageTextButtonStyle();

        style.font = game.getAssetManager().get(AssetDescriptors.BOLD32);
        style.fontColor = Theme.INK_SOFT;
        style.imageUp = new TextureRegionDrawable(atlas.findRegion(iconUp));
        style.imageDown = style.imageUp;
        style.imageChecked = new TextureRegionDrawable(atlas.findRegion(iconSelected));

        return style;
    }

    private Tab pendingTab = null;
    private int frameDelay = 0;

    public void setTab(Tab tab) {
        disableButtonEvents();

        updateButton(galleryBtn, tab == Tab.GALLERY);
        updateButton(libraryBtn, tab == Tab.LIBRARY);
        updateButton(profileBtn, tab == Tab.PROFILE);

        enableButtonEvents();

        // CRITICAL FIX: Delay underline update by 2 frames to ensure layout is complete
        pendingTab = tab;
        frameDelay = 2;
    }

    @Override
    public void act(float delta) {
        super.act(delta);

        // Handle delayed underline update
        if (pendingTab != null && frameDelay > 0) {
            frameDelay--;
            if (frameDelay == 0) {
                invalidateHierarchy();
                validate();
                updateUnderline(pendingTab);
                pendingTab = null;
            }
        }
    }

    private void updateUnderline(Tab tab) {
        Cell<?> cell = null;

        switch (tab) {
            case GALLERY: cell = getCell(galleryBtn); break;
            case LIBRARY: cell = getCell(libraryBtn); break;
            case PROFILE: cell = getCell(profileBtn); break;
        }

        if (cell == null) return;

        float x = cell.getActorX();
        float w = cell.getActorWidth();

        underline.moveTo(x + w * 0.25f, w * 0.50f, Theme.LILAC);
    }

    private void disableButtonEvents() {
        galleryBtn.setProgrammaticChangeEvents(false);
        libraryBtn.setProgrammaticChangeEvents(false);
        profileBtn.setProgrammaticChangeEvents(false);
    }

    private void enableButtonEvents() {
        galleryBtn.setProgrammaticChangeEvents(true);
        libraryBtn.setProgrammaticChangeEvents(true);
        profileBtn.setProgrammaticChangeEvents(true);
    }

    private void updateButton(ImageTextButton btn, boolean selected) {
        btn.setChecked(selected);
        btn.getLabel().setColor(selected ? Theme.LILAC : Theme.INK_SOFT);

        Cell<?> cell = btn.getCell(btn.getImage());
        if (cell != null) {
            float size = selected ? iconSelected : iconUnselected;
            cell.size(size, size);
        }

        btn.invalidateHierarchy();
    }
}
