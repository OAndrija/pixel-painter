package si.um.feri.coloring.ui.components;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;

/**
 * An icon button with a circular background.
 * Commonly used for settings, profile, and other icon-based actions.
 */
public class CircularIconButton extends Table {
    private Texture circleTexture;
    private ClickListener clickListener;

    /**
     * Creates a circular icon button with default white background.
     *
     * @param icon The icon to display
     * @param size Size of the circular button
     * @param iconScale Scale of the icon relative to the circle (0.5 = half size)
     */
    public CircularIconButton(TextureRegion icon, float size, float iconScale) {
        this(icon, size, iconScale, Color.WHITE);
    }

    /**
     * Creates a circular icon button with custom background color.
     *
     * @param icon The icon to display
     * @param size Size of the circular button
     * @param iconScale Scale of the icon relative to the circle (0.5 = half size)
     * @param backgroundColor Background color of the circle
     */
    public CircularIconButton(TextureRegion icon, float size, float iconScale, Color backgroundColor) {
        circleTexture = createCircleTexture((int)size, backgroundColor);

        Image background = new Image(new TextureRegionDrawable(new TextureRegion(circleTexture)));

        Image iconImage = new Image(icon);
        float iconSize = size * iconScale;

        Table iconContainer = new Table();
        iconContainer.add(iconImage).size(iconSize);

        stack(background, iconContainer);
    }

    /**
     * Sets a click listener for the button.
     *
     * @param listener The click listener
     */
    public void setClickListener(ClickListener listener) {
        if (clickListener != null) {
            removeListener(clickListener);
        }
        clickListener = listener;
        addListener(clickListener);
    }

    /**
     * Convenience method to set a simple click action.
     *
     * @param action Runnable to execute on click
     */
    public void onClick(final Runnable action) {
        setClickListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                action.run();
            }
        });
    }

    /**
     * Creates a circular texture.
     */
    private Texture createCircleTexture(int size, Color color) {
        Pixmap pixmap = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);

        pixmap.setColor(Color.CLEAR);
        pixmap.fill();

        pixmap.setColor(color);
        pixmap.fillCircle(size / 2, size / 2, size / 2);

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
