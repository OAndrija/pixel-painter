package si.um.feri.coloring.ui;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Table;

/**
 * A card in the middle of the screen with the rest of the screen dimmed behind it.
 * While it is open, taps don't reach anything under it.
 */
public class Popup extends Table {

    private final Card card;

    public Popup() {
        setFillParent(true);
        setBackground(UiDrawables.solid(Theme.DIM));
        setTouchable(Touchable.enabled);

        // Swallow all input so the picture under the popup can't be painted or zoomed
        addListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                return true;
            }

            @Override
            public boolean scrolled(InputEvent event, float x, float y, float amountX, float amountY) {
                return true;
            }
        });

        card = new Card();
        card.pad(56, 48, 64, 48);
        add(card).width(860);
    }

    /** The card to put the popup's content into. */
    public Card getCard() {
        return card;
    }

    public void show(Stage stage) {
        stage.addActor(this);
        getColor().a = 0f;
        addAction(Actions.fadeIn(0.2f));

        card.setScale(0.8f);
        card.addAction(Actions.scaleTo(1f, 1f, 0.4f, Interpolation.swingOut));
    }

    public void close() {
        setTouchable(Touchable.disabled);
        addAction(Actions.sequence(Actions.fadeOut(0.15f), Actions.removeActor()));
    }
}
