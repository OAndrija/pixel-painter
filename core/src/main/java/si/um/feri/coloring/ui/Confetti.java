package si.um.feri.coloring.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.utils.Array;

/**
 * Square pixels that rain down from the top of the screen. Call burst() to start.
 */
public class Confetti extends Actor {

    private static final float GRAVITY = 900f;
    private static final float PIECE_SIZE = 22f;

    private static class Piece {
        float x, y;
        float velocityX, velocityY;
        float flip, flipSpeed; // makes the pixel look like it is tumbling
        Color color;
    }

    private final Array<Piece> pieces = new Array<>();
    private final TextureRegion pixel;

    public Confetti() {
        pixel = UiDrawables.solid(Color.WHITE).getRegion();
        setTouchable(Touchable.disabled);
    }

    /** Throws the given number of pixels in from above the screen, in random colors from the list. */
    public void burst(int count, float screenWidth, float screenHeight, Color[] colors) {
        for (int i = 0; i < count; i++) {
            Piece piece = new Piece();
            piece.x = MathUtils.random(0f, screenWidth);
            piece.y = screenHeight + MathUtils.random(0f, screenHeight * 0.3f);
            piece.velocityX = MathUtils.random(-160f, 160f);
            piece.velocityY = MathUtils.random(-500f, 200f);
            piece.flip = MathUtils.random(MathUtils.PI2);
            piece.flipSpeed = MathUtils.random(4f, 9f);
            piece.color = colors[MathUtils.random(colors.length - 1)];
            pieces.add(piece);
        }
    }

    @Override
    public void act(float delta) {
        super.act(delta);

        for (int i = pieces.size - 1; i >= 0; i--) {
            Piece piece = pieces.get(i);
            piece.velocityY -= GRAVITY * delta;
            piece.velocityY = Math.max(piece.velocityY, -700f); // air slows the paper down
            piece.x += piece.velocityX * delta;
            piece.y += piece.velocityY * delta;
            piece.flip += piece.flipSpeed * delta;

            if (piece.y < -PIECE_SIZE) {
                pieces.removeIndex(i);
            }
        }
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        for (Piece piece : pieces) {
            batch.setColor(piece.color.r, piece.color.g, piece.color.b, parentAlpha);
            // Squash the width back and forth so the pixel seems to flip as it falls
            float width = PIECE_SIZE * Math.abs(MathUtils.cos(piece.flip));
            batch.draw(pixel, piece.x + (PIECE_SIZE - width) / 2, piece.y, width, PIECE_SIZE);
        }
        batch.setColor(Color.WHITE);
    }
}
