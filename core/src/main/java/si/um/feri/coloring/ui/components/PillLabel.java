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
 * A label with a pill-shaped background (rounded rectangle).
 * Commonly used for displaying information like XP, scores, or status.
 */
public class PillLabel extends Table {
    private Texture pillTexture;
    private Label label;

    /**
     * Creates a pill label with default white background and dark gray text.
     *
     * @param text The text to display
     * @param font The font to use
     * @param width Width of the pill
     * @param height Height of the pill
     */
    public PillLabel(String text, BitmapFont font, float width, float height) {
        this(text, font, width, height, Color.WHITE, new Color(0.35f, 0.35f, 0.4f, 1f));
    }

    /**
     * Creates a pill label with custom colors.
     *
     * @param text The text to display
     * @param font The font to use
     * @param width Width of the pill
     * @param height Height of the pill
     * @param backgroundColor Background color of the pill
     * @param textColor Color of the text
     */
    public PillLabel(String text, BitmapFont font, float width, float height,
                     Color backgroundColor, Color textColor) {
        pillTexture = createPillTexture((int)width, (int)height, backgroundColor);

        Image background = new Image(new TextureRegionDrawable(new TextureRegion(pillTexture)));

        Label.LabelStyle labelStyle = new Label.LabelStyle(font, textColor);
        label = new Label(text, labelStyle);

        Table labelContainer = new Table();
        labelContainer.add(label).pad(height * 0.2f);

        stack(background, labelContainer);
    }

    /**
     * Updates the text displayed in the pill.
     *
     * @param text New text to display
     */
    public void setText(String text) {
        label.setText(text);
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
     * Creates a pill-shaped texture (rounded rectangle).
     */
    private Texture createPillTexture(int width, int height, Color color) {
        int radius = height / 2;

        Pixmap pixmap = new Pixmap(width, height, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);

        pixmap.setColor(Color.CLEAR);
        pixmap.fill();

        pixmap.setColor(color);

        // Center rectangle
        pixmap.fillRectangle(radius, 0, width - 2 * radius, height);

        // Left and right circles
        pixmap.fillCircle(radius, radius, radius);
        pixmap.fillCircle(width - radius, radius, radius);

        Texture texture = new Texture(pixmap);
        pixmap.dispose();

        return texture;
    }

    /**
     * Dispose of resources when no longer needed.
     */
    public void dispose() {
        if (pillTexture != null) {
            pillTexture.dispose();
        }
    }
}
