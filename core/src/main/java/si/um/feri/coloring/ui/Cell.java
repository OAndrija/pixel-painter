package si.um.feri.coloring.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import si.um.feri.coloring.screen.GameScreen;

public class Cell extends Actor {
    private final GameScreen gameScreen;
    private final TextureRegionDrawable colorTexture;
    private final BitmapFont font;

    private Color currentColor = Color.WHITE;
    private CellState state = CellState.EMPTY;

    private int colorId = 0;
    private final boolean isHudCell;
    private boolean isSelected = false;

    public Cell(GameScreen gameScreen, BitmapFont font, boolean isHudCell) {
        this.gameScreen = gameScreen;
        this.colorTexture = new TextureRegionDrawable(new TextureRegion(new Texture("images/cell-pixel-white.png")));
        this.font = font;
        this.isHudCell = isHudCell;
        setColor(Color.WHITE);
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        Color batchColor = getColor();

        boolean shouldDim = colorId == gameScreen.getSelectedColorId();

        if (shouldDim && state == CellState.EMPTY) {
            batch.setColor(batchColor.r * 0.8f, batchColor.g * 0.8f, batchColor.b * 0.8f, batchColor.a * 0.8f * parentAlpha);
        } else {
            batch.setColor(batchColor.r, batchColor.g, batchColor.b, batchColor.a * parentAlpha);
        }

        colorTexture.draw(batch, getX(), getY(), getWidth(), getHeight());
        batch.setColor(Color.WHITE);

        if (isHudCell || isEmpty()) {
            float scale = isHudCell && isSelected ? 1.8f : 1.0f;
            font.getData().setScale(scale);
            font.setColor(Color.BLACK);

            GlyphLayout layout = new GlyphLayout(font, String.valueOf(colorId));
            float textX = getX() + (getWidth() - layout.width) / 2;
            float textY = getY() + (getHeight() + layout.height) / 2;

            font.draw(batch, layout, textX, textY);

            if (isHudCell && isSelected) {
                batch.setColor(Color.BLACK);
                batch.draw(colorTexture.getRegion(), textX, textY - layout.height - 30, layout.width, 10);
                batch.setColor(Color.WHITE);
            }

            font.getData().setScale(1.0f);
        }
    }

    public void fill(Color color, int colorId) {
        this.currentColor = color;
        this.state = CellState.FILLED;
        setColor(color);

        if (isHudCell) {
            this.colorId = colorId;
        }
    }

    public void clear() {
        this.currentColor = Color.WHITE;
        this.state = CellState.EMPTY;
        setColor(Color.WHITE);
    }

    public int getColorId() {
        return colorId;
    }

    public void setColorId(int colorId) {
        this.colorId = colorId;
    }

    public CellState getState() {
        return state;
    }

    public boolean isEmpty() {
        return state == CellState.EMPTY;
    }

    public void setSelected(boolean selected) {
        this.isSelected = selected;
    }

    public boolean isSelected() {
        return isSelected;
    }
}
