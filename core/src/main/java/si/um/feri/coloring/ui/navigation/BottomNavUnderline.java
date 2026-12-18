package si.um.feri.coloring.ui.navigation;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.ui.Image;

public class BottomNavUnderline extends Image {

    private float xCurrent, xTarget;
    private float widthCurrent, widthTarget;

    private float alphaCurrent = 0f, alphaTarget = 1f;

    private float thickness = 6f;

    private boolean initialized = false;

    public BottomNavUnderline() {
        super(createTexture());
        setColor(1, 1, 1, 0); // start invisible
    }

    private static Texture createTexture() {
        Pixmap p = new Pixmap(20, 20, Pixmap.Format.RGBA8888);
        p.setColor(Color.WHITE);
        p.fill();
        Texture t = new Texture(p);
        p.dispose();
        return t;
    }

    /** Called by BottomNavBar to animate underline to a new position and size */
    public void moveTo(float x, float width, Color color) {
        this.xTarget = x;
        this.widthTarget = width;
        this.alphaTarget = 1f;

        setColor(color);

        // If this is the first time, snap to position instantly
        if (!initialized) {
            this.xCurrent = x;
            this.widthCurrent = width;
            this.alphaCurrent = 1f;
            this.initialized = true;
        }

        // Pop animation
        this.thickness = 8f;
    }

    @Override
    public void act(float delta) {
        super.act(delta);

        // Move a part of the way to the target each frame.
        // Capped at 1 so a slow frame can't overshoot the target.
        float move = Math.min(1f, 12f * delta);
        xCurrent += (xTarget - xCurrent) * move;
        widthCurrent += (widthTarget - widthCurrent) * move;

        alphaCurrent += (alphaTarget - alphaCurrent) * Math.min(1f, 6f * delta);
        getColor().a = alphaCurrent;

        // Thickness pop recovery
        float baseThickness = 6f;
        thickness += (baseThickness - thickness) * Math.min(1f, 10f * delta);

        // Apply geometry
        float yOffset = 8f;
        setBounds(xCurrent, yOffset, widthCurrent, thickness);
    }
}
