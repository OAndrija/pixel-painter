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
 * A statistics row displaying an icon, name, and value.
 * Features a colored accent line on the left side.
 */
public class StatRow extends Table {
    private static final Color DEFAULT_BG_COLOR = new Color(0.96f, 0.96f, 0.97f, 1f);
    private static final Color DEFAULT_LINE_COLOR = new Color(64/255f, 95/255f, 218/255f, 1f);
    private static final Color DEFAULT_NAME_COLOR = new Color(0.45f, 0.45f, 0.5f, 1f);
    private static final Color DEFAULT_VALUE_COLOR = new Color(0.15f, 0.15f, 0.15f, 1f);

    private Texture rowBackgroundTexture;
    private Texture lineTexture;
    private Label valueLabel;

    /**
     * Creates a stat row with default colors.
     *
     * @param statName Name of the statistic
     * @param statValue Value to display
     * @param icon Icon representing the statistic
     * @param nameFont Font for the stat name
     * @param valueFont Font for the stat value
     * @param iconSize Size of the icon
     * @param padding General padding unit
     */
    public StatRow(String statName, String statValue, TextureRegion icon,
                   BitmapFont nameFont, BitmapFont valueFont,
                   float iconSize, float padding) {
        this(statName, statValue, icon, nameFont, valueFont, iconSize, padding,
            DEFAULT_BG_COLOR, DEFAULT_LINE_COLOR, DEFAULT_NAME_COLOR, DEFAULT_VALUE_COLOR);
    }

    /**
     * Creates a stat row with custom colors.
     *
     * @param statName Name of the statistic
     * @param statValue Value to display
     * @param icon Icon representing the statistic
     * @param nameFont Font for the stat name
     * @param valueFont Font for the stat value
     * @param iconSize Size of the icon
     * @param padding General padding unit
     * @param backgroundColor Background color of the row
     * @param lineColor Color of the accent line
     * @param nameColor Color of the stat name text
     * @param valueColor Color of the stat value text
     */
    public StatRow(String statName, String statValue, TextureRegion icon,
                   BitmapFont nameFont, BitmapFont valueFont,
                   float iconSize, float padding,
                   Color backgroundColor, Color lineColor,
                   Color nameColor, Color valueColor) {

        rowBackgroundTexture = createSolidTexture(backgroundColor);
        lineTexture = createSolidTexture(lineColor);

        setBackground(new TextureRegionDrawable(new TextureRegion(rowBackgroundTexture)));

        // Blue accent line
        Table blueLine = new Table();
        blueLine.setBackground(new TextureRegionDrawable(new TextureRegion(lineTexture)));
        add(blueLine).width(padding * 0.5f).fillY().expandY();

        // Icon
        if (icon != null) {
            Image iconImage = new Image(icon);
            add(iconImage).size(iconSize).padLeft(padding).padRight(padding);
        }

        // Name label
        Label.LabelStyle nameStyle = new Label.LabelStyle(nameFont, Color.BLACK);
        Label nameLabel = new Label(statName, nameStyle);
        nameLabel.setColor(nameColor);
        add(nameLabel).expandX().expandY().left().padLeft(padding);

        // Value label
        Label.LabelStyle valueStyle = new Label.LabelStyle(valueFont, Color.BLACK);
        valueLabel = new Label(statValue, valueStyle);
        valueLabel.setColor(valueColor);
        add(valueLabel).expandY().right().padRight(padding * 2);
    }

    /**
     * Updates the displayed value.
     *
     * @param newValue New value to display
     */
    public void setValue(String newValue) {
        valueLabel.setText(newValue);
    }

    /**
     * Gets the current value text.
     *
     * @return Current value
     */
    public String getValue() {
        return valueLabel.getText().toString();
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
        if (rowBackgroundTexture != null) {
            rowBackgroundTexture.dispose();
        }
        if (lineTexture != null) {
            lineTexture.dispose();
        }
    }
}
