package si.um.feri.coloring.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;

/**
 * Colored tag with a three block meter, so you can see how hard a picture is at a glance:
 * one green block for easy, two amber blocks for medium, three red blocks for hard.
 */
public class DifficultyTag extends Table {

    public static final int EASY = 1;
    public static final int MEDIUM = 2;
    public static final int HARD = 3;

    private static final float BLOCK_SIZE = 20f;
    private static final float BLOCK_GAP = 6f;

    public DifficultyTag(int level, BitmapFont font) {
        String name;
        Color color;
        Color background;
        Color empty;

        if (level == EASY) {
            name = "Easy";
            color = Theme.EASY;
            background = Theme.EASY_SOFT;
            empty = Theme.EASY_EMPTY;
        } else if (level == MEDIUM) {
            name = "Medium";
            color = Theme.MEDIUM;
            background = Theme.MEDIUM_SOFT;
            empty = Theme.MEDIUM_EMPTY;
        } else {
            name = "Hard";
            color = Theme.HARD;
            background = Theme.HARD_SOFT;
            empty = Theme.HARD_EMPTY;
        }

        setBackground(UiDrawables.pixelBox(background, 6));
        pad(14, 22, 16, 26);

        Table meter = new Table();
        for (int i = 1; i <= HARD; i++) {
            Image block = new Image(UiDrawables.solid(i <= level ? color : empty));
            meter.add(block).size(BLOCK_SIZE).padRight(i < HARD ? BLOCK_GAP : 0);
        }

        add(meter);
        add(new Label(name, new Label.LabelStyle(font, color))).padLeft(16);
    }
}
