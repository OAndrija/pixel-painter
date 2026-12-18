package si.um.feri.coloring.ui;

import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;

/**
 * The dotted paper behind every screen. Add it to the stage first.
 */
public class PaperBackground extends Image {

    public PaperBackground() {
        super(UiDrawables.paper());
        setFillParent(true);
        setTouchable(Touchable.disabled);
    }
}
