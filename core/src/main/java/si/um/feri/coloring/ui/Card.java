package si.um.feri.coloring.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;

/**
 * Box with pixel corners and a solid pastel shadow under it, like a paper cut-out.
 */
public class Card extends Table {

    public static final int PIXEL = 12;
    private static final float SHADOW_OFFSET = 14f;

    private static final float OUTLINE = 4f;

    private final Color shadowColor;
    private boolean outlined;

    public Card() {
        this(Theme.SURFACE, Theme.SHADOW);
    }

    public Card(Color color, Color shadowColor) {
        this.shadowColor = shadowColor;
        setBackground(UiDrawables.pixelBox(color, PIXEL));
        setTransform(true); // needed for the scale animations
    }

    /** Adds a thin outline, so the card stands out on a busy background like the picture being painted. */
    public void setOutlined(boolean outlined) {
        this.outlined = outlined;
    }

    /** Makes the card fade in and grow a little, after the given delay. */
    public void popIn(float delay) {
        getColor().a = 0f;
        setScale(0.94f);
        addAction(Actions.delay(delay, Actions.parallel(
            Actions.fadeIn(0.2f),
            Actions.scaleTo(1f, 1f, 0.3f, Interpolation.swingOut)
        )));
    }

    @Override
    protected void drawBackground(Batch batch, float parentAlpha, float x, float y) {
        if (shadowColor != null) {
            batch.setColor(1f, 1f, 1f, getColor().a * parentAlpha);
            UiDrawables.pixelBox(shadowColor, PIXEL).draw(batch, x, y - SHADOW_OFFSET, getWidth(), getHeight());
        }
        if (outlined) {
            batch.setColor(1f, 1f, 1f, getColor().a * parentAlpha);
            UiDrawables.pixelBox(Theme.SHADOW, PIXEL).draw(batch,
                x - OUTLINE, y - OUTLINE, getWidth() + OUTLINE * 2, getHeight() + OUTLINE * 2);
        }
        super.drawBackground(batch, parentAlpha, x, y);
    }

    @Override
    protected void sizeChanged() {
        super.sizeChanged();
        setOrigin(Align.center);
    }
}
