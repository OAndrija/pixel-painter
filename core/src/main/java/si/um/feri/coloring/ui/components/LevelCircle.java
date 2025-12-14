package si.um.feri.coloring.ui.components;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;

/**
 * A circular badge displaying a level number or other text.
 * Features a colored circle with a border and centered text.
 */
public class LevelCircle extends Table {
    private Texture circleTexture;
    private Label label;

    /**
     * Creates a level circle with default colors (blue fill, dark border, white text).
     *
     * @param level The level number to display
     * @param font The font to use for the level number
     * @param size Size of the circle
     */
    public LevelCircle(int level, BitmapFont font, float size) {
        this(String.valueOf(level), font, size,
            new Color(64/255f, 95/255f, 218/255f, 1f),  // Blue fill
            new Color(0.15f, 0.15f, 0.15f, 1f),         // Dark border
            Color.WHITE);                                // White text
    }

    /**
     * Creates a level circle with custom colors.
     *
     * @param text The text to display (level number, rank, etc.)
     * @param font The font to use
     * @param size Size of the circle
     * @param fillColor Inner circle color
     * @param borderColor Outer border color
     * @param textColor Text color
     */
    public LevelCircle(String text, BitmapFont font, float size,
                       Color fillColor, Color borderColor, Color textColor) {
        circleTexture = createLevelCircleTexture((int)size, fillColor, borderColor);

        Image circleImage = new Image(new TextureRegionDrawable(new TextureRegion(circleTexture)));

        Label.LabelStyle labelStyle = new Label.LabelStyle(font, textColor);
        label = new Label(text, labelStyle);

        Table labelContainer = new Table();
        labelContainer.add(label);

        stack(circleImage, labelContainer);
    }

    /**
     * Updates the displayed text (level number).
     *
     * @param text New text to display
     */
    public void setText(String text) {
        label.setText(text);
    }

    /**
     * Updates the displayed level number.
     *
     * @param level New level number
     */
    public void setLevel(int level) {
        label.setText(String.valueOf(level));
    }

    /**
     * Gets the current text.
     *
     * @return Current text
     */
    public String getText() {
        return label.getText().toString();
    }

    /**
     * Creates a circular texture with border.
     */
    private Texture createLevelCircleTexture(int size, Color fillColor, Color borderColor) {
        Pixmap pixmap = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);

        pixmap.setColor(Color.CLEAR);
        pixmap.fill();

        int centerX = size / 2;
        int centerY = size / 2;
        int outerRadius = size / 2 - 2;
        int borderWidth = Math.max(2, size / 50); // Scale border with size
        int innerRadius = outerRadius - borderWidth;

        // Draw outer circle (border)
        pixmap.setColor(borderColor);
        pixmap.fillCircle(centerX, centerY, outerRadius);

        // Draw inner circle (fill)
        pixmap.setColor(fillColor);
        pixmap.fillCircle(centerX, centerY, innerRadius);

        Texture texture = new Texture(pixmap);
        pixmap.dispose();

        return texture;
    }

    /**
     * Dispose of resources when no longer needed.
     */
    public void dispose() {
        if (circleTexture != null) {
            circleTexture.dispose();
        }
    }
}
