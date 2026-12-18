package si.um.feri.coloring.ui.gameplay;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;

import si.um.feri.coloring.ui.Theme;
import si.um.feri.coloring.ui.UiDrawables;

/** One color of the palette: a pixel swatch with its number, or a check mark once the color is done. */
public class PaletteSwatch extends Actor {
    private static final float SELECT_SPEED = 14f;
    private static final int SWATCH_PIXEL = 8;

    private final int colorId;
    private final BitmapFont font;
    private final BitmapFont selectedFont;
    private final TextureRegion checkIcon;
    private final Color textColor;
    private final GlyphLayout numberLayout = new GlyphLayout();
    private final GlyphLayout selectedNumberLayout = new GlyphLayout();
    private final NinePatchDrawable box = UiDrawables.pixelBox(Color.WHITE, SWATCH_PIXEL); // tinted when drawn

    private boolean selected = false;
    private boolean done = false;        // every cell of this color is colored
    private float selectAmount = 0f;     // 0 = not selected, 1 = fully selected, animated in between

    public PaletteSwatch(Color color, int colorId, BitmapFont font, BitmapFont selectedFont, TextureRegion checkIcon) {
        this.colorId = colorId;
        this.font = font;
        this.selectedFont = selectedFont;
        this.checkIcon = checkIcon;
        setColor(color);

        // Dark text on bright colors, white text on dark ones.
        // The threshold is a bit low, so warm colors like orange still get dark text.
        float brightness = 0.299f * color.r + 0.587f * color.g + 0.114f * color.b;
        textColor = brightness > 0.55f ? Theme.INK : Color.WHITE;

        // The text never changes, so it is laid out once
        String number = String.valueOf(colorId);
        font.setColor(textColor);
        numberLayout.setText(font, number);
        selectedFont.setColor(textColor);
        selectedNumberLayout.setText(selectedFont, number);
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        float target = selected ? 1f : 0f;
        selectAmount += (target - selectAmount) * Math.min(1f, SELECT_SPEED * delta);
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        // The selected color lifts a little and gets a lilac frame with a small white gap.
        // The frame grows out from behind the swatch and fades in.
        float lift = 1f + 0.05f * selectAmount;
        if (selectAmount > 0.01f) {
            float frameInset = MathUtils.lerp(34f, 14f, selectAmount);
            drawSwatch(batch, Theme.LILAC, frameInset, 1f, parentAlpha * selectAmount);
            drawSwatch(batch, Theme.SURFACE, frameInset + 8f, 1f, parentAlpha * selectAmount);
        }
        drawSwatch(batch, getColor(), 34, lift, parentAlpha);

        if (done) {
            float size = getWidth() * 0.32f;
            batch.setColor(textColor.r, textColor.g, textColor.b, parentAlpha);
            batch.draw(checkIcon, getX() + (getWidth() - size) / 2, getY() + (getHeight() - size) / 2, size, size);
        } else {
            BitmapFont numberFont = selected ? selectedFont : font;
            GlyphLayout layout = selected ? selectedNumberLayout : numberLayout;
            numberFont.setColor(textColor);
            numberFont.draw(batch, layout,
                getX() + (getWidth() - layout.width) / 2,
                getY() + (getHeight() + layout.height) / 2);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawSwatch(Batch batch, Color color, float inset, float scale, float alpha) {
        float size = (Math.min(getWidth(), getHeight()) - inset * 2) * scale;
        float x = getX() + (getWidth() - size) / 2;
        float y = getY() + (getHeight() - size) / 2;

        batch.setColor(color.r, color.g, color.b, color.a * alpha);
        box.draw(batch, x, y, size, size);
    }

    public int getColorId() {
        return colorId;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    public void setDone(boolean done) {
        this.done = done;
    }
}
