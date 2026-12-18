package si.um.feri.coloring.ui.gameplay;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import si.um.feri.coloring.screen.GameScreen;
import si.um.feri.coloring.ui.Theme;
import si.um.feri.coloring.ui.UiDrawables;

public class Cell extends Actor {
    private static final float POP_DURATION = 0.3f;
    private static final float FILL_DURATION = 0.22f;
    private static final float SELECT_SPEED = 14f;
    private static final int SWATCH_PIXEL = 8;
    private static final Color NUMBER_COLOR = new Color(0.24f, 0.2f, 0.31f, 0.8f);

    private final GameScreen gameScreen;
    private final BitmapFont font;
    private final BitmapFont largeFont;

    private Color currentColor = Color.WHITE;
    private Color grayscaleBackground = null;
    private CellState state = CellState.EMPTY;

    private int colorId = 0;
    private final boolean isHudCell;
    private boolean isSelected = false;
    private boolean isDone = false; // palette color with every cell colored
    private float popTime = 0f;
    private float fillTime = 0f;     // counts down while the paint spreads over the cell
    private float selectAmount = 0f; // palette only: 0 = not selected, 1 = fully selected, animated in between

    // Cache for text rendering (gameplay cells only)
    private GlyphLayout cachedTextLayout;
    private float cachedTextX;
    private float cachedTextY;
    private boolean textLayoutDirty = true;
    private String cachedColorIdString = "";

    // Cache for display color to avoid recalculation every frame (gameplay cells only)
    private final Color cachedDisplayColor = new Color(Color.WHITE);
    private float lastZoomForCache = -1f;
    private int lastSelectedColorIdForCache = -1;

    // OPTIMIZATION: Reusable color for interpolation (no allocations)
    private final Color tempInterpolatedColor = new Color();

    public Cell(GameScreen gameScreen, BitmapFont font, BitmapFont largeFont, boolean isHudCell) {
        this.gameScreen = gameScreen;
        this.font = font;
        this.largeFont = largeFont;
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

    @Override
    public void act(float delta) {
        super.act(delta);
        if (popTime > 0) {
            popTime = Math.max(0f, popTime - delta);
        }
        if (fillTime > 0) {
            fillTime = Math.max(0f, fillTime - delta);
        }
        if (isHudCell) {
            float target = isSelected ? 1f : 0f;
            selectAmount += (target - selectAmount) * Math.min(1f, SELECT_SPEED * delta);
        }
    }

    /** Pops the cell after a delay. Used for the wave that runs over a finished picture. */
    public void popAfter(float delay) {
        popTime = POP_DURATION + delay;
    }

    /** Scale for the "pop" of the wave over a finished picture. 1 when not popping. */
    public float getPopScale() {
        if (popTime <= 0 || popTime > POP_DURATION) {
            return 1f;
        }
        float progress = 1f - popTime / POP_DURATION;
        return 1f + 0.3f * MathUtils.sin(MathUtils.PI * progress);
    }

    /** True while the paint is still spreading over a freshly colored cell. */
    public boolean isFilling() {
        return fillTime > 0;
    }

    /** How far the paint has spread, from 0 (just tapped) to 1 (whole cell). Eases out, fast then slow. */
    public float getFillProgress() {
        if (fillTime <= 0) {
            return 1f;
        }
        float progress = 1f - fillTime / FILL_DURATION;
        return 1f - (1f - progress) * (1f - progress) * (1f - progress);
    }

    /** Size of the paint while it spreads, from a small dab in the middle to the full cell. */
    public float getFillScale() {
        return 0.2f + 0.8f * getFillProgress();
    }

    /** The color the cell had before it was painted, drawn under the spreading paint. */
    public Color getEmptyColor(float currentZoom, Color result) {
        return getInterpolatedBackgroundColor(currentZoom, result);
    }

    private void drawHudCell(Batch batch, float parentAlpha) {
        // The selected color lifts a little and gets a lilac frame with a small white gap.
        // The frame grows out from behind the swatch and fades in.
        float lift = 1f + 0.05f * selectAmount;
        if (selectAmount > 0.01f) {
            float frameInset = MathUtils.lerp(34f, 14f, selectAmount);
            drawSwatch(batch, Theme.LILAC, frameInset, 1f, parentAlpha * selectAmount);
            drawSwatch(batch, Theme.SURFACE, frameInset + 8f, 1f, parentAlpha * selectAmount);
        }
        drawSwatch(batch, getColor(), 34, lift, parentAlpha);
        batch.setColor(Color.WHITE);

        if (isDone) {
            drawDoneIcon(batch, parentAlpha);
        } else {
            drawHudCellNumber(batch);
        }
    }

    private void drawSwatch(Batch batch, Color color, float inset, float scale, float parentAlpha) {
        float size = (Math.min(getWidth(), getHeight()) - inset * 2) * scale;
        float x = getX() + (getWidth() - size) / 2;
        float y = getY() + (getHeight() - size) / 2;

        batch.setColor(color.r, color.g, color.b, color.a * parentAlpha);
        UiDrawables.pixelBox(Color.WHITE, SWATCH_PIXEL).draw(batch, x, y, size, size);
    }

    private void drawDoneIcon(Batch batch, float parentAlpha) {
        TextureRegion check = gameScreen.getCheckIcon();
        float size = getWidth() * 0.32f;
        Color iconColor = getContrastingTextColor();
        batch.setColor(iconColor.r, iconColor.g, iconColor.b, parentAlpha);
        batch.draw(check, getX() + (getWidth() - size) / 2, getY() + (getHeight() - size) / 2, size, size);
        batch.setColor(Color.WHITE);
    }

    private void drawHudCellNumber(Batch batch) {
        // Use appropriate font based on selection state
        BitmapFont fontToUse = isSelected ? largeFont : font;

        // Calculate contrasting text color fresh each time (no caching)
        Color textColor = getContrastingTextColor();
        fontToUse.setColor(textColor);

        // Create layout fresh each time
        GlyphLayout layout = new GlyphLayout();
        layout.setText(fontToUse, String.valueOf(colorId));

        // Calculate centered position
        float textX = getX() + (getWidth() - layout.width) / 2;
        float textY = getY() + (getHeight() + layout.height) / 2;

        // Draw text
        fontToUse.draw(batch, layout, textX, textY);
    }

    private Color getContrastingTextColor() {
        Color bgColor = getColor();

        // Simple perceived brightness formula
        float brightness = (0.299f * bgColor.r + 0.587f * bgColor.g + 0.114f * bgColor.b);

        // Lower threshold works better for warm colors like orange/brown
        // If bright background, use dark text. If dark background, use white text.
        return brightness > 0.55f ? Theme.INK : Color.WHITE;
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
            // Cells of the selected color are a bit darker, so they are easy to find
            cachedDisplayColor.set(displayColor.r * 0.8f, displayColor.g * 0.8f, displayColor.b * 0.8f, displayColor.a);
        } else {
            cachedDisplayColor.set(displayColor);
        }

        return cachedDisplayColor;
    }

    private void drawCellNumber(Batch batch) {
        if (!isHudCell && gameScreen.getCurrentZoom() > 1.2f) {
            return; // Don't draw numbers when zoomed out
        }
        if (colorId == 0) {
            return; // background, nothing to paint
        }

        if (textLayoutDirty || cachedTextLayout == null) {
            updateTextLayout();
        }

        font.setColor(NUMBER_COLOR);

        // Calculate text position
        float textX = getX() + cachedTextX;
        float textY = getY() + cachedTextY;

        // Draw text
        font.draw(batch, cachedTextLayout, textX, textY);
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
        if (!isHudCell) {
            textLayoutDirty = true;
        }
    }

    @Override
    protected void sizeChanged() {
        super.sizeChanged();
        if (!isHudCell) {
            textLayoutDirty = true;
        }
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
        fillTime = FILL_DURATION;
        setColor(color);
        lastZoomForCache = -1f; // Invalidate cache

        if (isHudCell) {
            this.colorId = colorId;
            cachedColorIdString = String.valueOf(colorId);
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

            // Brighten dark colors to make them more visible when unfilled
            // Apply a curve that lifts dark values more than bright ones
            float adjustedLuminance = luminance * 0.5f + 0.30f; // Shifts range from [0,1] to [0.35, 0.85]
            adjustedLuminance = Math.min(adjustedLuminance, 0.85f); // Cap at 85% brightness

            this.grayscaleBackground = new Color(adjustedLuminance, adjustedLuminance, adjustedLuminance, 1.0f);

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
        if (!isHudCell) {
            textLayoutDirty = true;
        }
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

    public void setDone(boolean done) {
        this.isDone = done;
    }

    /** Fill the cell without the paint animation, used when loading saved progress. */
    public void fillWithoutPop(Color color, int colorId) {
        fill(color, colorId);
        fillTime = 0f;
    }

    public boolean isSelected() {
        return isSelected;
    }
}
