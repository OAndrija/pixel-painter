package si.um.feri.coloring.ui.gameplay;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;

import si.um.feri.coloring.model.PixelArtItem;
import si.um.feri.coloring.ui.Card;
import si.um.feri.coloring.ui.FillBar;
import si.um.feri.coloring.ui.PressEffect;
import si.um.feri.coloring.ui.Theme;

/**
 * Top of the painting screen: a back button and, if turned on in the settings, a slim progress bar.
 */
public class GameTopBar extends Table {

    private static final float BUTTON_SIZE = 120f;

    private final Card backButton;
    private final FillBar bar;
    private final Label percentLabel;

    public GameTopBar(TextureRegion backIcon, BitmapFont numberFont, boolean showProgress) {
        backButton = new Card();
        backButton.setOutlined(true);
        backButton.setTouchable(Touchable.enabled);
        backButton.add(new Image(backIcon)).size(52);
        backButton.addListener(new PressEffect());

        bar = new FillBar(0f, Theme.LILAC);
        percentLabel = new Label("", new Label.LabelStyle(numberFont, Theme.LILAC_DEEP));

        add(backButton).size(BUTTON_SIZE);

        if (showProgress) {
            Card progress = new Card();
            progress.setOutlined(true);
            progress.setTouchable(Touchable.enabled); // so taps on it don't paint the picture under it
            progress.pad(0, 32, 0, 28);
            progress.add(bar).expandX().fillX().height(16);
            progress.add(percentLabel).width(120).padLeft(20).right();
            add(progress).expandX().fillX().height(BUTTON_SIZE).padLeft(20);
        } else {
            add().expandX();
        }
    }

    /** Listen to this for taps on the back button. */
    public Card getBackButton() {
        return backButton;
    }

    public void setProgress(PixelArtItem item) {
        bar.setProgress(item.getCompletionPercentage());
        percentLabel.setText(item.isFullyColored() ? "100%" : item.getCompletionText());
    }
}
