package si.um.feri.coloring.ui;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;

/**
 * Big title with a smaller line of text under it, used at the top of the main screens.
 */
public class ScreenTitle extends Table {

    public ScreenTitle(String title, String subtitle, BitmapFont titleFont, BitmapFont subtitleFont) {
        left();

        Label titleLabel = new Label(title, new Label.LabelStyle(titleFont, Theme.INK));
        Label subtitleLabel = new Label(subtitle, new Label.LabelStyle(subtitleFont, Theme.INK_SOFT));

        add(titleLabel).left().row();
        add(subtitleLabel).left().padTop(2);
    }
}
