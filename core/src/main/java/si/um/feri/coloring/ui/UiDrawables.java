package si.um.feri.coloring.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.TiledDrawable;
import com.badlogic.gdx.utils.ObjectMap;

/**
 * Boxes and backgrounds drawn in code, so the UI doesn't need extra images.
 * Each one is made once and reused. Call dispose() when the game closes.
 */
public class UiDrawables {

    // How many pixels are cut away in each row of a corner, from the outer edge inwards.
    // This gives the rounded "8-bit" corner.
    private static final int[] CORNER_CUTS = {3, 1, 1};
    private static final int CORNER = CORNER_CUTS.length;

    private static final ObjectMap<String, Texture> textures = new ObjectMap<>();
    private static final ObjectMap<String, NinePatchDrawable> pixelBoxes = new ObjectMap<>();
    private static final ObjectMap<String, TextureRegionDrawable> solidBoxes = new ObjectMap<>();
    private static TiledDrawable paper;

    private UiDrawables() {
    }

    /**
     * Box with stepped pixel corners. One pixel of the corner is drawn as pixelSize units,
     * so a bigger pixelSize gives bigger steps. It can be stretched to any size.
     */
    public static NinePatchDrawable pixelBox(Color color, int pixelSize) {
        String key = color + "_" + pixelSize;
        NinePatchDrawable box = pixelBoxes.get(key);
        if (box == null) {
            Texture texture = createPixelBoxTexture(color);
            textures.put(key, texture);

            NinePatch patch = new NinePatch(texture, CORNER, CORNER, CORNER, CORNER);
            patch.scale(pixelSize, pixelSize);
            box = new NinePatchDrawable(patch);

            // Tables set their own padding and size, so the box shouldn't add any
            box.setLeftWidth(0);
            box.setRightWidth(0);
            box.setTopHeight(0);
            box.setBottomHeight(0);
            box.setMinWidth(0);
            box.setMinHeight(0);
            pixelBoxes.put(key, box);
        }
        return box;
    }

    /** A plain box in one color. */
    public static TextureRegionDrawable solid(Color color) {
        String key = color + "_solid";
        TextureRegionDrawable box = solidBoxes.get(key);
        if (box == null) {
            Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
            pixmap.setColor(color);
            pixmap.fill();
            Texture texture = new Texture(pixmap);
            pixmap.dispose();
            textures.put(key, texture);
            box = new TextureRegionDrawable(new TextureRegion(texture));
            solidBoxes.put(key, box);
        }
        return box;
    }

    /** Light paper with a faint grid of dots, like an empty pixel canvas. */
    public static TiledDrawable paper() {
        if (paper == null) {
            int size = 40;
            int dot = 4;
            Pixmap pixmap = new Pixmap(size, size, Pixmap.Format.RGBA8888);
            pixmap.setColor(Theme.PAPER);
            pixmap.fill();
            pixmap.setColor(Theme.PAPER_DOT);
            pixmap.fillRectangle(0, 0, dot, dot);
            Texture texture = new Texture(pixmap);
            pixmap.dispose();
            textures.put("paper", texture);
            paper = new TiledDrawable(new TextureRegion(texture));
        }
        return paper;
    }

    private static Texture createPixelBoxTexture(Color color) {
        int size = CORNER * 2 + 1;
        Pixmap pixmap = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);
        pixmap.setColor(color);
        pixmap.fill();

        // Cut the steps out of all four corners
        pixmap.setColor(0, 0, 0, 0);
        for (int row = 0; row < CORNER; row++) {
            int cut = CORNER_CUTS[row];
            for (int i = 0; i < cut; i++) {
                pixmap.drawPixel(i, row);
                pixmap.drawPixel(size - 1 - i, row);
                pixmap.drawPixel(i, size - 1 - row);
                pixmap.drawPixel(size - 1 - i, size - 1 - row);
            }
        }

        Texture texture = new Texture(pixmap);
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pixmap.dispose();
        return texture;
    }

    public static void dispose() {
        for (Texture texture : textures.values()) {
            texture.dispose();
        }
        textures.clear();
        pixelBoxes.clear();
        solidBoxes.clear();
        paper = null;
    }
}
