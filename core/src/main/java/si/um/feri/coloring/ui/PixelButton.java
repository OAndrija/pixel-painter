package si.um.feri.coloring.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;

import si.um.feri.coloring.common.Sounds;

/**
 * Chunky button that stands on a darker edge. When pressed it sinks into the edge.
 */
public class PixelButton extends TextButton {

    private static final int PIXEL = 6;
    private static final float EDGE = 10f;
    private static final float PRESSED_EDGE = 3f;

    private PixelButton(String text, BitmapFont font, Color face, Color edge, Color textColor) {
        super(text, createStyle(font, face, edge, textColor));
        pad(22, 56, 22 + EDGE, 56);

        addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                Sounds.tap();
            }
        });
    }

    /** For the main action on a screen. */
    public static PixelButton primary(String text, BitmapFont font) {
        return new PixelButton(text, font, Theme.LILAC, Theme.LILAC_DEEP, Color.WHITE);
    }

    /** For a second, less important action next to a primary one. */
    public static PixelButton secondary(String text, BitmapFont font) {
        return new PixelButton(text, font, Theme.LILAC_SOFT, Theme.LILAC_SOFT_DEEP, Theme.LILAC_DEEP);
    }

    private static TextButtonStyle createStyle(BitmapFont font, Color face, Color edge, Color textColor) {
        TextButtonStyle style = new TextButtonStyle();
        style.font = font;
        style.fontColor = textColor;
        style.up = new RaisedBox(face, edge, EDGE);
        style.down = new RaisedBox(face, edge, PRESSED_EDGE);
        style.pressedOffsetY = -(EDGE - PRESSED_EDGE);
        return style;
    }

    /** Draws the edge at the bottom and the face lifted above it by the given height. */
    private static class RaisedBox extends BaseDrawable {
        private final Drawable face;
        private final Drawable edge;
        private final float lift;

        RaisedBox(Color faceColor, Color edgeColor, float lift) {
            this.face = UiDrawables.pixelBox(faceColor, PIXEL);
            this.edge = UiDrawables.pixelBox(edgeColor, PIXEL);
            this.lift = lift;
        }

        @Override
        public void draw(Batch batch, float x, float y, float width, float height) {
            edge.draw(batch, x, y, width, height - EDGE);
            face.draw(batch, x, y + lift, width, height - EDGE);
        }
    }
}
