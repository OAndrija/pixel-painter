package si.um.feri.coloring.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Pools;

import si.um.feri.coloring.common.Sounds;

/**
 * On/off switch with a sliding knob. Fires a ChangeEvent when it is tapped.
 */
public class Toggle extends Widget {

    private static final float WIDTH = 112f;
    private static final float HEIGHT = 60f;
    private static final float KNOB_PADDING = 8f;
    private static final int PIXEL = 4;
    private static final float SLIDE_SPEED = 14f;

    private boolean checked;
    private float knobPosition; // 0 = off (left), 1 = on (right)
    private final Color trackColor = new Color();
    private final NinePatchDrawable track = UiDrawables.pixelBox(Color.WHITE, PIXEL); // tinted when drawn
    private final NinePatchDrawable knob = UiDrawables.pixelBox(Theme.SURFACE, PIXEL);

    public Toggle(boolean checked) {
        this.checked = checked;
        this.knobPosition = checked ? 1f : 0f;
        setSize(WIDTH, HEIGHT);

        addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                Toggle.this.checked = !Toggle.this.checked;
                Sounds.tap();

                ChangeListener.ChangeEvent changeEvent = Pools.obtain(ChangeListener.ChangeEvent.class);
                fire(changeEvent);
                Pools.free(changeEvent);
            }
        });
    }

    public boolean isChecked() {
        return checked;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        float target = checked ? 1f : 0f;
        knobPosition += (target - knobPosition) * Math.min(1f, SLIDE_SPEED * delta);
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        // The track color fades from gray to the accent while the knob slides
        trackColor.set(Theme.LINE).lerp(Theme.LILAC, knobPosition);
        trackColor.a *= parentAlpha * getColor().a;
        batch.setColor(trackColor);
        track.draw(batch, getX(), getY(), getWidth(), getHeight());

        float knobSize = getHeight() - KNOB_PADDING * 2;
        float knobTravel = getWidth() - KNOB_PADDING * 2 - knobSize;
        float knobX = getX() + KNOB_PADDING + knobTravel * knobPosition;
        batch.setColor(1f, 1f, 1f, parentAlpha * getColor().a);
        knob.draw(batch, knobX, getY() + KNOB_PADDING, knobSize, knobSize);
    }

    @Override
    public float getPrefWidth() {
        return WIDTH;
    }

    @Override
    public float getPrefHeight() {
        return HEIGHT;
    }
}
