package si.um.feri.coloring.ui.components;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;

/**
 * A container section with a white background and optional title.
 * Used to group related content with consistent styling.
 */
public class SectionContainer extends Table {
    private static final Color DEFAULT_BG_COLOR = Color.WHITE;
    private static final Color DEFAULT_TITLE_COLOR = new Color(0.25f, 0.25f, 0.25f, 1f);

    private Texture backgroundTexture;
    private Label titleLabel;
    private Table contentTable;

    /**
     * Creates a section container without a title.
     *
     * @param padding Vertical padding unit
     */
    public SectionContainer(float padding) {
        this(null, null, padding, DEFAULT_BG_COLOR, DEFAULT_TITLE_COLOR);
    }

    /**
     * Creates a section container with a title.
     *
     * @param title Title text (null for no title)
     * @param titleFont Font for the title
     * @param padding Vertical padding unit
     */
    public SectionContainer(String title, BitmapFont titleFont, float padding) {
        this(title, titleFont, padding, DEFAULT_BG_COLOR, DEFAULT_TITLE_COLOR);
    }

    /**
     * Creates a section container with custom colors.
     *
     * @param title Title text (null for no title)
     * @param titleFont Font for the title
     * @param padding Vertical padding unit
     * @param backgroundColor Background color
     * @param titleColor Title text color
     */
    public SectionContainer(String title, BitmapFont titleFont, float padding,
                            Color backgroundColor, Color titleColor) {
        backgroundTexture = createSolidTexture(backgroundColor);
        setBackground(new TextureRegionDrawable(new TextureRegion(backgroundTexture)));

        // Add title if provided
        if (title != null && titleFont != null) {
            Label.LabelStyle titleStyle = new Label.LabelStyle(titleFont, Color.BLACK);
            titleLabel = new Label(title, titleStyle);
            titleLabel.setColor(titleColor);
            add(titleLabel).padTop(padding * 2f).padBottom(padding);
            row();
        }

        // Create content table
        contentTable = new Table();
        add(contentTable).fillX().expandX();
    }

    /**
     * Gets the content table where you can add your content.
     *
     * @return The content table
     */
    public Table getContentTable() {
        return contentTable;
    }

    /**
     * Convenience method to add content directly.
     *
     * @param content The table to add as content
     * @return This container for chaining
     */
    public SectionContainer setContent(Table content) {
        contentTable.clear();
        contentTable.add(content).fillX().expandX();
        return this;
    }

    /**
     * Updates the title text.
     *
     * @param newTitle New title text
     */
    public void setTitle(String newTitle) {
        if (titleLabel != null) {
            titleLabel.setText(newTitle);
        }
    }

    /**
     * Gets the current title text.
     *
     * @return Current title (null if no title)
     */
    public String getTitle() {
        return titleLabel != null ? titleLabel.getText().toString() : null;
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
    }
}
