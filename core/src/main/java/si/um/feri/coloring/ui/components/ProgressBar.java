package si.um.feri.coloring.ui.components;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;

/**
 * A horizontal progress bar with border, background, and fill.
 * Shows progress as a percentage from 0 to 100%.
 */
public class ProgressBar extends Table {
    private Texture backgroundTexture;
    private Texture fillTexture;
    private Texture borderTexture;

    private Table progressFill;
    private float currentValue;
    private float maxValue;
    private float width;
    private float height;
    private float borderThickness;

    /**
     * Creates a progress bar with default colors (dark background, blue fill, black border).
     *
     * @param currentValue Current progress value
     * @param maxValue Maximum progress value
     * @param width Width of the progress bar
     * @param height Height of the progress bar
     */
    public ProgressBar(float currentValue, float maxValue, float width, float height) {
        this(currentValue, maxValue, width, height,
            new Color(0.2f, 0.2f, 0.22f, 1f),      // Dark background
            new Color(64/255f, 95/255f, 218/255f, 1f), // Blue fill
            new Color(0.15f, 0.15f, 0.15f, 1f),    // Black border
            height * 0.05f);                        // Border thickness
    }

    /**
     * Creates a progress bar with custom colors.
     *
     * @param currentValue Current progress value
     * @param maxValue Maximum progress value
     * @param width Width of the progress bar
     * @param height Height of the progress bar
     * @param backgroundColor Background color
     * @param fillColor Fill/progress color
     * @param borderColor Border color
     * @param borderThickness Thickness of the border
     */
    public ProgressBar(float currentValue, float maxValue, float width, float height,
                       Color backgroundColor, Color fillColor, Color borderColor,
                       float borderThickness) {
        this.currentValue = currentValue;
        this.maxValue = maxValue;
        this.width = width;
        this.height = height;
        this.borderThickness = borderThickness;

        backgroundTexture = createSolidTexture(backgroundColor);
        fillTexture = createSolidTexture(fillColor);
        borderTexture = createSolidTexture(borderColor);

        buildProgressBar();
    }

    /**
     * Updates the progress value and refreshes the visual.
     *
     * @param currentValue New current value
     */
    public void setValue(float currentValue) {
        this.currentValue = Math.max(0, Math.min(currentValue, maxValue));
        updateProgressFill();
    }

    /**
     * Updates both current and max values.
     *
     * @param currentValue New current value
     * @param maxValue New maximum value
     */
    public void setValues(float currentValue, float maxValue) {
        this.maxValue = maxValue;
        this.currentValue = Math.max(0, Math.min(currentValue, maxValue));
        updateProgressFill();
    }

    /**
     * Gets the current progress percentage (0.0 to 1.0).
     *
     * @return Progress percentage
     */
    public float getProgressPercent() {
        if (maxValue == 0) return 0;
        return currentValue / maxValue;
    }

    /**
     * Gets the current value.
     *
     * @return Current value
     */
    public float getCurrentValue() {
        return currentValue;
    }

    /**
     * Gets the maximum value.
     *
     * @return Maximum value
     */
    public float getMaxValue() {
        return maxValue;
    }

    /**
     * Builds the visual structure of the progress bar.
     */
    private void buildProgressBar() {
        clear();

        // Outer border container
        Table borderedBar = new Table();
        borderedBar.setBackground(new TextureRegionDrawable(new TextureRegion(borderTexture)));

        // Inner bar with background
        Table innerBar = new Table();
        innerBar.setBackground(new TextureRegionDrawable(new TextureRegion(backgroundTexture)));

        // Progress fill
        progressFill = new Table();
        progressFill.setBackground(new TextureRegionDrawable(new TextureRegion(fillTexture)));

        float barInnerWidth = width - borderThickness * 2;
        float barInnerHeight = height - borderThickness * 2;
        float fillWidth = barInnerWidth * getProgressPercent();

        innerBar.add(progressFill).width(fillWidth).height(barInnerHeight).left().expandX();

        // Add inner bar to bordered container
        borderedBar.add(innerBar)
            .width(barInnerWidth)
            .height(barInnerHeight)
            .pad(borderThickness);

        add(borderedBar).width(width).height(height);
    }

    /**
     * Updates just the fill width without rebuilding everything.
     */
    private void updateProgressFill() {
        float barInnerWidth = width - borderThickness * 2;
        float barInnerHeight = height - borderThickness * 2;
        float fillWidth = barInnerWidth * getProgressPercent();

        // Update the fill width
        progressFill.clearChildren();
        progressFill.getCell(progressFill).width(fillWidth).height(barInnerHeight);

        // Force layout update
        invalidateHierarchy();
    }

    /**
     * Creates a 1x1 solid color texture.
     */
    private Texture createSolidTexture(Color color) {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(color);
        pixmap.fill();
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        return texture;
    }

    /**
     * Dispose of resources when no longer needed.
     */
    public void dispose() {
        if (backgroundTexture != null) {
            backgroundTexture.dispose();
        }
        if (fillTexture != null) {
            fillTexture.dispose();
        }
        if (borderTexture != null) {
            borderTexture.dispose();
        }
    }
}
