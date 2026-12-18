package si.um.feri.coloring.ui.gameplay;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;

/**
 * One square of the picture. It is plain data, not an actor: a picture can have 16 384 cells,
 * so GameScreen draws only the ones on screen and finds the touched cell from its row and column.
 */
public class Cell {
    private static final float POP_DURATION = 0.3f;
    private static final float FILL_DURATION = 0.22f;

    private final int row;
    private final int column;
    private final int colorId; // 0 is the background around the picture, nothing to paint
    private final float grey;  // shade of the empty cell, from the brightness of its color

    private Color paintColor;  // null while the cell is empty
    private float popTime;
    private float fillTime;    // counts down while the paint spreads over the cell

    public Cell(int row, int column, int colorId, Color targetColor) {
        this.row = row;
        this.column = column;
        this.colorId = colorId;

        if (targetColor != null) {
            // Dark colors get lifted, so every empty cell stays a readable light grey
            float luminance = 0.299f * targetColor.r + 0.587f * targetColor.g + 0.114f * targetColor.b;
            grey = Math.min(luminance * 0.5f + 0.3f, 0.85f);
        } else {
            grey = 1f;
        }
    }

    /** Moves the animations forward. Returns false once the cell has stopped animating. */
    public boolean update(float delta) {
        popTime = Math.max(0f, popTime - delta);
        fillTime = Math.max(0f, fillTime - delta);
        return popTime > 0 || fillTime > 0;
    }

    /** Paints the cell, the paint spreads from the middle. */
    public void fill(Color color) {
        paintColor = color;
        fillTime = FILL_DURATION;
    }

    /** Paints the cell without the animation, used when loading saved progress. */
    public void fillWithoutAnimation(Color color) {
        paintColor = color;
        fillTime = 0f;
    }

    public void clear() {
        paintColor = null;
        fillTime = 0f;
    }

    /** Pops the cell after a delay. Used for the wave that runs over a finished picture. */
    public void popAfter(float delay) {
        popTime = POP_DURATION + delay;
    }

    /** Scale for the "pop" of the wave over a finished picture. 1 when not popping. */
    public float getPopScale() {
        if (popTime <= 0 || popTime > POP_DURATION) {
            return 1f;
        }
        float progress = 1f - popTime / POP_DURATION;
        return 1f + 0.3f * MathUtils.sin(MathUtils.PI * progress);
    }

    /** True while the paint is still spreading over a freshly colored cell. */
    public boolean isFilling() {
        return fillTime > 0;
    }

    /** How far the paint has spread, from 0 (just tapped) to 1 (whole cell). Eases out, fast then slow. */
    public float getFillProgress() {
        if (fillTime <= 0) {
            return 1f;
        }
        float progress = 1f - fillTime / FILL_DURATION;
        return 1f - (1f - progress) * (1f - progress) * (1f - progress);
    }

    /** Size of the paint while it spreads, from a small dab in the middle to the full cell. */
    public float getFillScale() {
        return 0.2f + 0.8f * getFillProgress();
    }

    public boolean isEmpty() {
        return paintColor == null;
    }

    public Color getPaintColor() {
        return paintColor;
    }

    public float getGrey() {
        return grey;
    }

    public int getColorId() {
        return colorId;
    }

    public int getRow() {
        return row;
    }

    public int getColumn() {
        return column;
    }
}
