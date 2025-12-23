package si.um.feri.coloring.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import si.um.feri.coloring.screen.GameScreen;

public class Cell extends Actor {
    private final GameScreen gameScreen;
    private final TextureRegionDrawable colorTexture;
    private final BitmapFont font;

    private Color currentColor = Color.WHITE;
    private Color grayscaleBackground = null; // Store the grayscale version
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
        // Skip culling for HUD cells - always draw them
        if (!isHudCell && !isVisibleInCamera()) {
            return;
        }

        Color batchColor = getColor();

        boolean shouldDim = colorId == gameScreen.getSelectedColorId();

        // Determine which color to use for the cell background
        Color displayColor;
        if (state == CellState.EMPTY && grayscaleBackground != null && !isHudCell) {
            // Interpolate between grayscale and white based on zoom level
            displayColor = getInterpolatedBackgroundColor();
        } else {
            // Show actual color for filled cells or HUD cells
            displayColor = batchColor;
        }

        if (shouldDim && state == CellState.EMPTY) {
            batch.setColor(displayColor.r * 0.8f, displayColor.g * 0.8f, displayColor.b * 0.8f, displayColor.a * 0.8f * parentAlpha);
        } else {
            batch.setColor(displayColor.r, displayColor.g, displayColor.b, displayColor.a * parentAlpha);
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

    /**
     * Check if this cell is visible in the camera's view with a buffer zone.
     * Buffer prevents pop-in by rendering cells slightly outside the visible area.
     */
    private boolean isVisibleInCamera() {
        com.badlogic.gdx.graphics.OrthographicCamera camera = gameScreen.getGameplayCamera();
        if (camera == null) {
            return true; // If no camera, render everything
        }

        // Cell bounds
        float cellX = getX();
        float cellY = getY();
        float cellWidth = getWidth();
        float cellHeight = getHeight();

        // Camera view bounds with buffer (1.5x to render cells outside visible area)
        float bufferMultiplier = 1.5f;
        float camHalfWidth = camera.viewportWidth * camera.zoom * bufferMultiplier / 2f;
        float camHalfHeight = camera.viewportHeight * camera.zoom * bufferMultiplier / 2f;

        float camLeft = camera.position.x - camHalfWidth;
        float camRight = camera.position.x + camHalfWidth;
        float camBottom = camera.position.y - camHalfHeight;
        float camTop = camera.position.y + camHalfHeight;

        // Check if cell intersects with buffered camera view
        return !(cellX + cellWidth < camLeft ||
            cellX > camRight ||
            cellY + cellHeight < camBottom ||
            cellY > camTop);
    }

    /**
     * Calculate the background color interpolated between grayscale and white based on zoom level.
     * At ZOOM_MIN/zoomed out (0.3-0.6f): pure white background
     * At ZOOM_MAX/zoomed in (1.5f): full grayscale (darkest)
     * Smoothly interpolates in between
     */
    private Color getInterpolatedBackgroundColor() {
        if (grayscaleBackground == null) {
            return Color.WHITE;
        }

        float ZOOM_MIN = 0.3f;
        float ZOOM_MAX = 1.5f;
        float WHITE_THRESHOLD = 0.6f; // At this zoom and below, show pure white

        float currentZoom = gameScreen.getCurrentZoom();

        // Calculate interpolation factor (0 = white, 1 = full grayscale)
        float interpolationFactor;

        if (currentZoom <= WHITE_THRESHOLD) {
            // At or below 0.6 zoom: pure white
            interpolationFactor = 0f;
        } else {
            // Between 0.6 and 1.5: interpolate from white to full grayscale
            float activeRange = ZOOM_MAX - WHITE_THRESHOLD;
            float zoomProgress = (currentZoom - WHITE_THRESHOLD) / activeRange;
            interpolationFactor = MathUtils.clamp(zoomProgress, 0f, 1f);
        }

        // Interpolate between white and grayscale
        // At interpolationFactor = 0: pure white (1, 1, 1)
        // At interpolationFactor = 1: full grayscale (dark based on target color)
        float r = MathUtils.lerp(1f, grayscaleBackground.r, interpolationFactor);
        float g = MathUtils.lerp(1f, grayscaleBackground.g, interpolationFactor);
        float b = MathUtils.lerp(1f, grayscaleBackground.b, interpolationFactor);

        return new Color(r, g, b, 1f);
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
        // When clearing, revert to grayscale background instead of white
        if (grayscaleBackground != null && !isHudCell) {
            setColor(grayscaleBackground);
        } else {
            setColor(Color.WHITE);
        }
    }

    /**
     * Set the target color for this cell and calculate its grayscale background.
     * This should be called during grid initialization with the actual color from the palette.
     *
     * @param targetColor The color this cell should eventually be filled with
     */
    public void setTargetColor(Color targetColor) {
        if (targetColor != null && !isHudCell) {
            // Calculate grayscale using luminance formula (perceived brightness)
            float luminance = 0.299f * targetColor.r + 0.587f * targetColor.g + 0.114f * targetColor.b;
            this.grayscaleBackground = new Color(luminance, luminance, luminance, 1.0f);

            // Set the initial color to grayscale for empty cells
            if (state == CellState.EMPTY) {
                setColor(grayscaleBackground);
            }
        }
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
