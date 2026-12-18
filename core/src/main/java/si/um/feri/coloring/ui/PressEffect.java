package si.um.feri.coloring.ui;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;

import si.um.feri.coloring.common.Sounds;

/**
 * Squashes an actor a little while it is pressed and lets it bounce back when released.
 * Plays a soft tap sound on a real click (not when the touch turns into scrolling).
 * Add it to anything the player can tap.
 */
public class PressEffect extends ClickListener {

    private static final float PRESSED_SCALE = 0.94f;

    @Override
    public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
        Actor actor = event.getListenerActor();
        if (actor instanceof Group) {
            ((Group) actor).setTransform(true);
        }
        actor.setOrigin(Align.center);
        actor.addAction(Actions.scaleTo(PRESSED_SCALE, PRESSED_SCALE, 0.08f));
        return super.touchDown(event, x, y, pointer, button);
    }

    @Override
    public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
        event.getListenerActor().addAction(Actions.scaleTo(1f, 1f, 0.3f, Interpolation.swingOut));
        super.touchUp(event, x, y, pointer, button);
    }

    @Override
    public void clicked(InputEvent event, float x, float y) {
        Sounds.tap();
    }
}
