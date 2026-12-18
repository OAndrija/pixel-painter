package si.um.feri.coloring.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Value;

/**
 * Flat bar filled up to the given progress (0 to 1). The height comes from the cell it's added to.
 */
public class FillBar extends Table {

    private final Image fill;
    private final Cell<Image> fillCell;

    public FillBar(float progress, Color color) {
        setBackground(UiDrawables.solid(Theme.LINE));
        left();

        fill = new Image(UiDrawables.solid(color));
        fillCell = add(fill).expandY().fillY();
        setProgress(progress);
    }

    public void setProgress(float progress) {
        float clamped = Math.max(0f, Math.min(progress, 1f));
        fill.setVisible(clamped > 0);
        fillCell.width(Value.percentWidth(clamped, this));
        invalidate();
    }
}
