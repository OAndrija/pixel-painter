package si.um.feri.coloring.ui.navigation;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.ui.Image;

public class BottomNavUnderline extends Image {

    private float xCurrent, xTarget;
    private float widthCurrent, widthTarget;

    private float alphaCurrent = 0f, alphaTarget = 1f;

    private float thickness = 6f; // animating
    private final float baseThickness = 6f;
    private float yOffset = 8f;

    private final float spring = 12f;
    private final float damping = 8f;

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

        // pop animation
        this.thickness = 8f;
    }

    @Override
    public void act(float delta) {
        super.act(delta);

        // Spring physics for X
        xCurrent += (xTarget - xCurrent) * spring * delta;
        xCurrent -= (xCurrent - xTarget) * damping * delta * 0.1f;

        // Spring physics for width
        widthCurrent += (widthTarget - widthCurrent) * spring * delta;

        // Alpha fade
        alphaCurrent += (alphaTarget - alphaCurrent) * 6f * delta;
        getColor().a = alphaCurrent;

        // Thickness pop recovery
        thickness += (baseThickness - thickness) * 10f * delta;

        // Apply geometry
        setBounds(xCurrent, yOffset, widthCurrent, thickness);
    }
}


