package si.um.feri.coloring.ui.gameplay;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Pool;

/**
 * Little drops of paint that splash out of a cell when it gets colored.
 * Coordinates are in the painting grid's world units.
 */
public class PaintSplash {

    private static final int DROPS_PER_SPLASH = 8;
    private static final int MAX_DROPS = 300; // painting a long stroke shouldn't pile up thousands
    private static final float LIFE = 0.5f;

    private static class Drop {
        float x, y;
        float velocityX, velocityY;
        float size;
        float life;
        final Color color = new Color();
    }

    private final Array<Drop> drops = new Array<>(false, 64);
    private final Pool<Drop> pool = new Pool<Drop>() {
        @Override
        protected Drop newObject() {
            return new Drop();
        }
    };

    public void splash(float centerX, float centerY, float cellSize, Color color) {
        for (int i = 0; i < DROPS_PER_SPLASH && drops.size < MAX_DROPS; i++) {
            Drop drop = pool.obtain();
            float angle = MathUtils.random(MathUtils.PI2);
            float speed = cellSize * MathUtils.random(6f, 10f);

            drop.x = centerX;
            drop.y = centerY;
            drop.velocityX = MathUtils.cos(angle) * speed;
            drop.velocityY = MathUtils.sin(angle) * speed + cellSize * 1.5f; // a bit upwards, then gravity pulls it down
            drop.size = cellSize * MathUtils.random(0.16f, 0.3f);
            drop.life = LIFE * MathUtils.random(0.7f, 1f);
            drop.color.set(color);
            drops.add(drop);
        }
    }

    public void update(float delta, float cellSize) {
        float gravity = cellSize * 8f;
        float drag = Math.max(0f, 1f - 6f * delta);

        for (int i = drops.size - 1; i >= 0; i--) {
            Drop drop = drops.get(i);
            drop.velocityX *= drag;
            drop.velocityY = drop.velocityY * drag - gravity * delta;
            drop.x += drop.velocityX * delta;
            drop.y += drop.velocityY * delta;
            drop.life -= delta;

            if (drop.life <= 0) {
                drops.removeIndex(i);
                pool.free(drop);
            }
        }
    }

    public void draw(Batch batch, TextureRegion pixel) {
        for (Drop drop : drops) {
            // Drops shrink and fade out as they dry
            float left = drop.life / LIFE;
            float size = drop.size * (0.5f + 0.5f * left);
            batch.setColor(drop.color.r, drop.color.g, drop.color.b, Math.min(1f, left * 2.5f));
            batch.draw(pixel, drop.x - size / 2, drop.y - size / 2, size, size);
        }
        batch.setColor(Color.WHITE);
    }
}
