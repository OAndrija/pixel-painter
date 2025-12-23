package si.um.feri.coloring.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import si.um.feri.coloring.screen.GameScreen;

public class Cell extends Actor {
    private final GameScreen gameScreen;
    private final BitmapFont font;

    private Color currentColor = Color.WHITE;
    private Color grayscaleBackground = null;
    private CellState state = CellState.EMPTY;

    private int colorId = 0;
    private final boolean isHudCell;
    private boolean isSelected = false;

    // Cache for text rendering to avoid recreating GlyphLayout every frame
    private GlyphLayout cachedTextLayout;
    private float cachedTextX;
    private float cachedTextY;
    private boolean textLayoutDirty = true;
    private String cachedColorIdString = ""; // Track what we last rendered

    public Cell(GameScreen gameScreen, BitmapFont font, boolean isHudCell) {
        this.gameScreen = gameScreen;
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
            displayColor = getInterpolatedBackgroundColor();
        } else {
            displayColor = batchColor;
        }

        // Set batch color and draw cell background using shared white pixel texture
        if (shouldDim && state == CellState.EMPTY) {
            batch.setColor(displayColor.r * 0.8f, displayColor.g * 0.8f,
                displayColor.b * 0.8f, displayColor.a * 0.8f * parentAlpha);
        } else {
            batch.setColor(displayColor.r, displayColor.g, displayColor.b,
                displayColor.a * parentAlpha);
        }

        // Draw cell using shared white pixel texture (1 texture bind for all cells)
        Texture whitePixel = gameScreen.getWhitePixelTexture();
        batch.draw(whitePixel, getX(), getY(), getWidth(), getHeight());

        // Reset batch color
        batch.setColor(Color.WHITE);

        // Draw text (number) for HUD cells or empty game cells
        if (isHudCell || isEmpty()) {
            drawCellNumber(batch);
        }
    }

    private void drawCellNumber(Batch batch) {
        // Check if colorId changed and invalidate cache
        String currentColorIdString = String.valueOf(colorId);
        if (!currentColorIdString.equals(cachedColorIdString)) {
            textLayoutDirty = true;
            cachedColorIdString = currentColorIdString;
        }

        // Update cached text layout if needed
        if (textLayoutDirty || cachedTextLayout == null) {
            updateTextLayout();
        }

        // Apply scale for selected HUD cells
        float scale = isHudCell && isSelected ? 1.8f : 1.0f;
        font.getData().setScale(scale);
        font.setColor(Color.BLACK);

        // Draw the cached text
        font.draw(batch, cachedTextLayout, cachedTextX, cachedTextY);

        // Draw selection indicator for HUD cells
        if (isHudCell && isSelected) {
            batch.setColor(Color.BLACK);
            Texture whitePixel = gameScreen.getWhitePixelTexture();
            batch.draw(whitePixel, cachedTextX, cachedTextY - cachedTextLayout.height - 30,
                cachedTextLayout.width, 10);
            batch.setColor(Color.WHITE);
        }

        // Reset font scale
        font.getData().setScale(1.0f);
    }

    private void updateTextLayout() {
        if (cachedTextLayout == null) {
            cachedTextLayout = new GlyphLayout();
        }

        cachedTextLayout.setText(font, cachedColorIdString);
        cachedTextX = getX() + (getWidth() - cachedTextLayout.width) / 2;
        cachedTextY = getY() + (getHeight() + cachedTextLayout.height) / 2;
        textLayoutDirty = false;
    }

    @Override
    protected void positionChanged() {
        super.positionChanged();
        textLayoutDirty = true;
    }

    @Override
    protected void sizeChanged() {
        super.sizeChanged();
        textLayoutDirty = true;
    }

    /**
     * Check if this cell is visible in the camera's view with a buffer zone.
     * Buffer prevents pop-in by rendering cells slightly outside the visible area.
     */
    private boolean isVisibleInCamera() {
        com.badlogic.gdx.graphics.OrthographicCamera camera = gameScreen.getGameplayCamera();
        if (camera == null) {
            return true;
        }

        float cellX = getX();
        float cellY = getY();
        float cellWidth = getWidth();
        float cellHeight = getHeight();

        // Camera view bounds with buffer
        float bufferMultiplier = 1.5f;
        float camHalfWidth = camera.viewportWidth * camera.zoom * bufferMultiplier / 2f;
        float camHalfHeight = camera.viewportHeight * camera.zoom * bufferMultiplier / 2f;

        float camLeft = camera.position.x - camHalfWidth;
        float camRight = camera.position.x + camHalfWidth;
        float camBottom = camera.position.y - camHalfHeight;
        float camTop = camera.position.y + camHalfHeight;

        return !(cellX + cellWidth < camLeft ||
            cellX > camRight ||
            cellY + cellHeight < camBottom ||
            cellY > camTop);
    }

    /**
     * Calculate the background color interpolated between grayscale and white based on zoom level.
     * At ZOOM_MIN/zoomed out (0.3-0.6f): pure white background
     * At ZOOM_MAX/zoomed in (1.5f): full grayscale (darkest)
     */
    private Color getInterpolatedBackgroundColor() {
        if (grayscaleBackground == null) {
            return Color.WHITE;
        }

        float ZOOM_MIN = 0.3f;
        float ZOOM_MAX = 1.5f;
        float WHITE_THRESHOLD = 0.6f;

        float currentZoom = gameScreen.getCurrentZoom();
        float interpolationFactor;

        if (currentZoom <= WHITE_THRESHOLD) {
            interpolationFactor = 0f;
        } else {
            float activeRange = ZOOM_MAX - WHITE_THRESHOLD;
            float zoomProgress = (currentZoom - WHITE_THRESHOLD) / activeRange;
            interpolationFactor = MathUtils.clamp(zoomProgress, 0f, 1f);
        }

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
            cachedColorIdString = String.valueOf(colorId);
            textLayoutDirty = true;
        }
    }

    public void clear() {
        this.currentColor = Color.WHITE;
        this.state = CellState.EMPTY;

        if (grayscaleBackground != null && !isHudCell) {
            setColor(grayscaleBackground);
        } else {
            setColor(Color.WHITE);
        }
    }

    /**
     * Set the target color for this cell and calculate its grayscale background.
     */
    public void setTargetColor(Color targetColor) {
        if (targetColor != null && !isHudCell) {
            float luminance = 0.299f * targetColor.r + 0.587f * targetColor.g + 0.114f * targetColor.b;
            this.grayscaleBackground = new Color(luminance, luminance, luminance, 1.0f);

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
        cachedColorIdString = String.valueOf(colorId);
        textLayoutDirty = true;
    }

    public CellState getState() {
        return state;
    }

    public boolean isEmpty() {
        return state == CellState.EMPTY;
    }

    public void setSelected(boolean selected) {
        this.isSelected = selected;
        textLayoutDirty = true;
    }

    public boolean isSelected() {
        return isSelected;
    }
}
