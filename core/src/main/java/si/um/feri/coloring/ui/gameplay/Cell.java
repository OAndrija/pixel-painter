package si.um.feri.coloring.ui.gameplay;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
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

    // Cache for text rendering
    private GlyphLayout cachedTextLayout;
    private float cachedTextX;
    private float cachedTextY;
    private boolean textLayoutDirty = true;
    private String cachedColorIdString = "";

    // Cache for display color to avoid recalculation every frame
    private final Color cachedDisplayColor = new Color(Color.WHITE);
    private float lastZoomForCache = -1f;
    private int lastSelectedColorIdForCache = -1;

    // OPTIMIZATION: Reusable color for interpolation (no allocations)
    private final Color tempInterpolatedColor = new Color();

    public Cell(GameScreen gameScreen, BitmapFont font, boolean isHudCell) {
        this.gameScreen = gameScreen;
        this.font = font;
        this.isHudCell = isHudCell;
        setColor(Color.WHITE);
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        // HUD cells need to draw their own backgrounds (not optimized batching)
        if (isHudCell) {
            drawHudCell(batch, parentAlpha);
            return;
        }

        // Gameplay cells - skip culling check and background (handled by GameScreen)
        if (!isVisibleInCamera()) {
            return;
        }

        // Only draw text for gameplay cells
        if (isEmpty()) {
            drawCellNumber(batch);
        }
    }

    private void drawHudCell(Batch batch, float parentAlpha) {
        // Draw background for HUD cell
        TextureRegion whitePixel = gameScreen.getWhitePixelRegion();
        Color cellColor = getColor();
        batch.setColor(cellColor.r, cellColor.g, cellColor.b, cellColor.a * parentAlpha);
        batch.draw(whitePixel, getX(), getY(), getWidth(), getHeight());
        batch.setColor(Color.WHITE);

        // Draw number
        drawCellNumber(batch);
    }

    /**
     * Get the display color for this cell (called by GameScreen for batched rendering)
     * Only used for gameplay cells, not HUD cells
     * OPTIMIZATION: Returns the internal cached color - do not modify!
     */
    public Color getDisplayColor(float currentZoom, int selectedColorId) {
        // Check if cache is valid
        if (!isHudCell &&
            lastZoomForCache == currentZoom &&
            lastSelectedColorIdForCache == selectedColorId) {
            return cachedDisplayColor;
        }

        // Update cache
        lastZoomForCache = currentZoom;
        lastSelectedColorIdForCache = selectedColorId;

        Color batchColor = getColor();
        boolean shouldDim = colorId == selectedColorId;

        Color displayColor;
        if (state == CellState.EMPTY && grayscaleBackground != null && !isHudCell) {
            // OPTIMIZATION: Use reusable color object instead of creating new one
            displayColor = getInterpolatedBackgroundColor(currentZoom, tempInterpolatedColor);
        } else {
            displayColor = batchColor;
        }

        if (shouldDim && state == CellState.EMPTY) {
            cachedDisplayColor.set(
                displayColor.r * 0.8f,
                displayColor.g * 0.8f,
                displayColor.b * 0.8f,
                displayColor.a * 0.8f
            );
        } else {
            cachedDisplayColor.set(displayColor);
        }

        return cachedDisplayColor;
    }

    private void drawCellNumber(Batch batch) {
        if (!isHudCell && gameScreen.getCurrentZoom() > 1.2f) {
            return; // Don't draw numbers when zoomed out
        }

        if (textLayoutDirty || cachedTextLayout == null) {
            updateTextLayout();
        }

        float scale = isHudCell && isSelected ? 1.8f : 1.0f;
        font.getData().setScale(scale);

        // Use contrasting color only for HUD cells, black for game cells
        Color textColor = isHudCell ? getContrastingTextColor() : Color.BLACK;
        font.setColor(textColor);

        // Calculate text position (accounting for scale)
        float textX, textY;
        if (isHudCell && isSelected) {
            // For scaled text, recalculate centering with scaled dimensions
            float scaledWidth = cachedTextLayout.width * scale;
            float scaledHeight = cachedTextLayout.height * scale;
            textX = getX() + (getWidth() - scaledWidth) / 2;
            textY = getY() + (getHeight() + scaledHeight) / 2;
        } else {
            // Use cached positions for unscaled text
            textX = getX() + cachedTextX;
            textY = getY() + cachedTextY;
        }

        // Draw text
        font.draw(batch, cachedTextLayout, textX, textY);

        // Draw underline for selected HUD cells
        if (isHudCell && isSelected) {
            batch.setColor(textColor);
            TextureRegion whitePixel = gameScreen.getWhitePixelRegion();

            float scaledWidth = cachedTextLayout.width * scale;
            float underlineHeight = 5f; // Increased from implicit small value
            float underlineY = textY - cachedTextLayout.height * scale - 15; // Better positioning

            batch.draw(whitePixel, textX, underlineY, scaledWidth, underlineHeight);
            batch.setColor(Color.WHITE);
        }

        font.getData().setScale(1.0f);
    }

    private Color getContrastingTextColor() {
        Color bgColor = getColor();

        // Simple perceived brightness formula
        float brightness = (0.299f * bgColor.r + 0.587f * bgColor.g + 0.114f * bgColor.b);

        // Lower threshold works better for warm colors like orange/brown
        // If bright background, use black text. If dark background, use white text.
        return brightness > 0.4f ? Color.BLACK : Color.WHITE;
    }

    private void updateTextLayout() {
        if (cachedTextLayout == null) {
            cachedTextLayout = new GlyphLayout();
        }

        cachedTextLayout.setText(font, cachedColorIdString);
        cachedTextX = (getWidth() - cachedTextLayout.width) / 2;
        cachedTextY = (getHeight() + cachedTextLayout.height) / 2;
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

    private boolean isVisibleInCamera() {
        com.badlogic.gdx.graphics.OrthographicCamera camera = gameScreen.getGameplayCamera();
        if (camera == null) {
            return true;
        }

        float cellX = getX();
        float cellY = getY();
        float cellWidth = getWidth();
        float cellHeight = getHeight();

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
     * OPTIMIZATION: Uses provided Color object to avoid allocations
     * @param currentZoom current zoom level
     * @param resultColor color object to store result in
     * @return the resultColor with interpolated values
     */
    private Color getInterpolatedBackgroundColor(float currentZoom, Color resultColor) {
        if (grayscaleBackground == null) {
            return Color.WHITE;
        }

        float WHITE_THRESHOLD = 0.6f;
        float ZOOM_MAX = 1.5f;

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

        // OPTIMIZATION: Reuse provided color object instead of creating new one
        resultColor.set(r, g, b, 1f);
        return resultColor;
    }

    public void fill(Color color, int colorId) {
        this.currentColor = color;
        this.state = CellState.FILLED;
        setColor(color);
        lastZoomForCache = -1f; // Invalidate cache

        if (isHudCell) {
            this.colorId = colorId;
            cachedColorIdString = String.valueOf(colorId);
            textLayoutDirty = true;
        }
    }

    public void clear() {
        this.currentColor = Color.WHITE;
        this.state = CellState.EMPTY;
        lastZoomForCache = -1f; // Invalidate cache

        if (grayscaleBackground != null && !isHudCell) {
            setColor(grayscaleBackground);
        } else {
            setColor(Color.WHITE);
        }
    }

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
