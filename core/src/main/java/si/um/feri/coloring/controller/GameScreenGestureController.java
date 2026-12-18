package si.um.feri.coloring.controller;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.input.GestureDetector;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.utils.viewport.Viewport;

import si.um.feri.coloring.common.GameManager;
import si.um.feri.coloring.common.GameSettings;
import si.um.feri.coloring.model.PixelArtItem;
import si.um.feri.coloring.screen.GameScreen;
import si.um.feri.coloring.ui.gameplay.Cell;

import java.util.List;

public class GameScreenGestureController implements GestureDetector.GestureListener {

    private static final String TAG = GameScreenGestureController.class.getSimpleName();

    // Zoom constants
    private static final float ZOOM_MIN = 0.3f;
    private float ZOOM_MAX; // Will be calculated dynamically
    private static final float MIN_PINCH_DISTANCE = 20f;

    // Pan constants
    private static final float PAN_THRESHOLD = 10f;

    // Stroke constants
    private static final float STROKE_ACTIVATION_TIME = 0.2f;

    // Lerp speeds
    private static final float CAMERA_LERP_SPEED = 0.35f;
    private static final float ZOOM_LERP_SPEED = 0.30f;

    private final GameScreen gameScreen;
    private final Viewport gameplayViewport;
    private final Viewport hudViewport;
    private final Stage hudStage;
    private final List<Cell> gameCells;
    private final PixelArtItem pixelArtItem;

    private final int rows;
    private final int columns;
    private final float cellSize;
    private final float worldPaddingSides;
    private final float worldPaddingBottom;

    // Camera state
    private float currentZoom;
    private float targetZoom;
    private float targetCameraX;
    private float targetCameraY;
    private float initialPinchZoom = 1.0f;
    private float verticalOffsetPixels = 0f;
    private float fitZoom; // zoom where the whole picture fits on screen

    // Gesture state
    private boolean gestureStartedOnHud = false;
    private boolean isPanning = false;
    private boolean isStroking = false;
    private boolean strokeTimerActive = false;
    private float touchDownX = 0;
    private float touchDownY = 0;
    private float touchDownTime = 0;
    private int strokeStartPointerCount = 0;
    private Cell lastStrokedCell = null;

    public GameScreenGestureController(
        GameScreen gameScreen,
        Viewport gameplayViewport,
        Viewport hudViewport,
        Stage hudStage,
        List<Cell> gameCells,
        PixelArtItem pixelArtItem,
        int rows,
        int columns,
        float cellSize,
        float worldPaddingSides,
        float worldPaddingBottom) {

        this.gameScreen = gameScreen;
        this.gameplayViewport = gameplayViewport;
        this.hudViewport = hudViewport;
        this.hudStage = hudStage;
        this.gameCells = gameCells;
        this.pixelArtItem = pixelArtItem;
        this.rows = rows;
        this.columns = columns;
        this.cellSize = cellSize;
        this.worldPaddingSides = worldPaddingSides;
        this.worldPaddingBottom = worldPaddingBottom;

        // Calculate initial zoom to fit width with padding
        OrthographicCamera camera = (OrthographicCamera) gameplayViewport.getCamera();
        float pictureWidth = columns * cellSize;
        float totalWidth = pictureWidth * (1 + worldPaddingSides * 2);
        float initialZoom = totalWidth / camera.viewportWidth;

        // Max zoom is 10% more than initial (allows slight zoom in)
        ZOOM_MAX = initialZoom * 1.1f;
        fitZoom = initialZoom;

        // Initialize camera targets
        targetCameraX = camera.position.x;
        targetCameraY = camera.position.y;
        targetZoom = initialZoom;
        currentZoom = initialZoom;
        initialPinchZoom = initialZoom;

        // Apply initial zoom
        camera.zoom = initialZoom;
    }

    public void update(float delta) {
        updateCameraSmooth(delta);

        if (strokeTimerActive && !isStroking && !isPanning) {
            touchDownTime += delta;
            if (touchDownTime >= STROKE_ACTIVATION_TIME) {
                isStroking = true;
                strokeTimerActive = false;
                Gdx.app.log(TAG, "Stroke painting activated");
                handleStrokeMotion(touchDownX, touchDownY);
            }
        }
    }

    private void updateCameraSmooth(float delta) {
        OrthographicCamera camera = (OrthographicCamera) gameplayViewport.getCamera();

        // Interpolate zoom (frame-rate independent)
        float zoomLerpAlpha = 1f - (float) Math.pow(1f - ZOOM_LERP_SPEED, delta * 60f);
        currentZoom = MathUtils.lerp(currentZoom, targetZoom, zoomLerpAlpha);
        camera.zoom = currentZoom;

        // Interpolate position (frame-rate independent)
        float posLerpAlpha = 1f - (float) Math.pow(1f - CAMERA_LERP_SPEED, delta * 60f);
        camera.position.x = MathUtils.lerp(camera.position.x, targetCameraX, posLerpAlpha);
        camera.position.y = MathUtils.lerp(camera.position.y, targetCameraY, posLerpAlpha);

        camera.update();
    }

    @Override
    public boolean touchDown(float x, float y, int pointer, int button) {
        Vector2 hudCoords = hudViewport.getWorldWidth() > 0 ?
            hudViewport.unproject(new Vector2(x, y)) : new Vector2(x, y);
        gestureStartedOnHud = hudStage.hit(hudCoords.x, hudCoords.y, true) != null;

        isPanning = false;
        isStroking = false;
        touchDownX = x;
        touchDownY = y;
        touchDownTime = 0;
        lastStrokedCell = null;
        strokeStartPointerCount = pointer + 1;

        // Store initial zoom when starting a pinch (2 fingers)
        if (pointer >= 1) {
            initialPinchZoom = currentZoom;
        }

        // Start timer only if touching a cell
        if (!gestureStartedOnHud) {
            Vector2 stageCoords = gameplayViewport.unproject(new Vector2(x, y));
            Actor hitActor = gameScreen.getGameplayStage().hit(stageCoords.x, stageCoords.y, true);
            strokeTimerActive = (hitActor instanceof Cell);
        } else {
            strokeTimerActive = false;
        }

        return false;
    }

    @Override
    public boolean pan(float x, float y, float deltaX, float deltaY) {
        if (gestureStartedOnHud) {
            return false;
        }

        float totalMovement = Math.abs(x - touchDownX) + Math.abs(y - touchDownY);

        // Multitouch gestures (2+ fingers) are always panning
        if (strokeStartPointerCount >= 2) {
            if (totalMovement > PAN_THRESHOLD) {
                isPanning = true;
                isStroking = false;
                strokeTimerActive = false;
            }

            if (isPanning) {
                targetCameraX -= deltaX * currentZoom;
                targetCameraY += deltaY * currentZoom;
                clampTargetCamera();
            }
            return true;
        }

        // Single touch: if movement exceeds threshold, cancel stroke timer and start panning
        if (!isPanning && !isStroking && totalMovement > PAN_THRESHOLD) {
            isPanning = true;
            strokeTimerActive = false;
        }

        // Handle stroking (paint cells while moving)
        if (isStroking) {
            handleStrokeMotion(x, y);
        } else if (isPanning) {
            // Pan the camera
            targetCameraX -= deltaX * currentZoom;
            targetCameraY += deltaY * currentZoom;
            clampTargetCamera();
        }

        return true;
    }

    @Override
    public boolean pinch(Vector2 initialPointer1, Vector2 initialPointer2,
                         Vector2 pointer1, Vector2 pointer2) {
        if (gestureStartedOnHud) {
            return false;
        }

        // Calculate distances
        float initialDistance = initialPointer1.dst(initialPointer2);
        float currentDistance = pointer1.dst(pointer2);

        // Ignore very small pinch distances to prevent erratic behavior
        if (initialDistance < MIN_PINCH_DISTANCE || currentDistance < MIN_PINCH_DISTANCE) {
            return false;
        }

        // Calculate scale factor from initial distance to current
        float scaleFactor = initialDistance / currentDistance;

        // Add a small dead zone around 1.0 to prevent micro-jitters
        if (Math.abs(scaleFactor - 1.0f) < 0.01f) {
            return true;
        }

        // Apply scale to the INITIAL zoom (not current), to prevent compounding
        float newZoom = initialPinchZoom * scaleFactor;

        // Clamp to limits
        targetZoom = MathUtils.clamp(newZoom, ZOOM_MIN, ZOOM_MAX);

        // Calculate pinch center in screen space
        Vector2 pinchCenter = new Vector2(
            (pointer1.x + pointer2.x) / 2f,
            (pointer1.y + pointer2.y) / 2f
        );

        OrthographicCamera camera = (OrthographicCamera) gameplayViewport.getCamera();

        // Convert pinch center to world coordinates
        com.badlogic.gdx.math.Vector3 worldPinchCenter = camera.unproject(
            new com.badlogic.gdx.math.Vector3(pinchCenter.x, pinchCenter.y, 0)
        );

        // Calculate zoom change
        float zoomChange = targetZoom - currentZoom;

        // Very gentle camera adjustment
        float adjustmentFactor = 0.1f;
        targetCameraX += (camera.position.x - worldPinchCenter.x) * zoomChange * adjustmentFactor;
        targetCameraY += (camera.position.y - worldPinchCenter.y) * zoomChange * adjustmentFactor;

        clampTargetCamera();

        return true;
    }

    @Override
    public boolean panStop(float x, float y, int pointer, int button) {
        gestureStartedOnHud = false;
        isStroking = false;
        strokeTimerActive = false;
        lastStrokedCell = null;

        com.badlogic.gdx.utils.Timer.schedule(new com.badlogic.gdx.utils.Timer.Task() {
            @Override
            public void run() {
                isPanning = false;
            }
        }, 0.1f);
        return false;
    }

    private void handleStrokeMotion(float screenX, float screenY) {
        // Convert screen coordinates to gameplay stage coordinates
        Vector2 stageCoords = gameplayViewport.unproject(new Vector2(screenX, screenY));

        // Hit test to find which cell is under the touch
        Actor hitActor = gameScreen.getGameplayStage().hit(stageCoords.x, stageCoords.y, true);

        if (hitActor instanceof Cell) {
            Cell cell = (Cell) hitActor;

            int selectedColorId = gameScreen.getSelectedColorId();

            // Only color if:
            // 1. It's a different cell than last stroked
            // 2. The cell is empty
            // 3. The cell's colorId matches selected color
            if (cell != lastStrokedCell &&
                cell.isEmpty() &&
                cell.getColorId() == selectedColorId) {

                // Find the cell's row and column
                int cellIndex = gameCells.indexOf(cell);
                if (cellIndex >= 0) {
                    int row = cellIndex / columns;
                    int col = cellIndex % columns;

                    // Fill the cell
                    cell.fill(gameScreen.getSelectedColor(), selectedColorId);
                    pixelArtItem.setPixelColored(row, col, selectedColorId);
                    GameManager.INSTANCE.incrementPixelsColored();
                    gameScreen.onCellFilled(cell, selectedColorId);
                    vibrate();

                    lastStrokedCell = cell;
                }
            }
        }
    }

    /** Short buzz when a cell gets colored. Does nothing on desktop. */
    private void vibrate() {
        if (GameSettings.isVibrate()) {
            Gdx.input.vibrate(15);
        }
    }

    private void clampTargetCamera() {
        OrthographicCamera camera = (OrthographicCamera) gameplayViewport.getCamera();

        float effectiveViewportWidth = camera.viewportWidth * targetZoom;
        float effectiveViewportHeight = camera.viewportHeight * targetZoom;

        float camHalfWidth = effectiveViewportWidth / 2f;
        float camHalfHeight = effectiveViewportHeight / 2f;

        float stageCenterX = camera.viewportWidth / 2f;
        float stageCenterY = camera.viewportHeight / 2f;

        float paddingLeft = (columns * cellSize * worldPaddingSides);
        float paddingRight = (columns * cellSize * worldPaddingSides);
        float paddingTop = (rows * cellSize * worldPaddingSides);
        float paddingBottom = (rows * cellSize * worldPaddingBottom);

        float worldLeft = stageCenterX - (columns * cellSize) / 2f - paddingLeft;
        float worldRight = stageCenterX + (columns * cellSize) / 2f + paddingRight;
        float worldBottom = stageCenterY - (rows * cellSize) / 2f - paddingBottom;
        float worldTop = stageCenterY + (rows * cellSize) / 2f + paddingTop;

        float worldWidth = columns * cellSize * (1 + worldPaddingSides * 2);
        float worldHeight = rows * cellSize * (1 + worldPaddingSides + worldPaddingBottom);

        if (worldWidth > effectiveViewportWidth) {
            targetCameraX = MathUtils.clamp(
                targetCameraX,
                worldLeft + camHalfWidth,
                worldRight - camHalfWidth
            );
        } else {
            targetCameraX = stageCenterX;
        }

        if (worldHeight > effectiveViewportHeight) {
            targetCameraY = MathUtils.clamp(
                targetCameraY,
                worldBottom + camHalfHeight,
                worldTop - camHalfHeight
            );
        } else {
            targetCameraY = stageCenterY - verticalOffsetPixels * targetZoom;
        }
    }

    public boolean handleCellClick(Cell cell, int row, int col) {
        // Ignore clicks if panning or stroking was activated, or the touch was on the HUD
        if (isPanning || isStroking || gestureStartedOnHud) {
            return false;
        }

        // Cancel stroke timer since this is a quick tap
        strokeTimerActive = false;

        int selectedColorId = gameScreen.getSelectedColorId();

        if (cell.isEmpty() && cell.getColorId() == selectedColorId) {
            cell.fill(gameScreen.getSelectedColor(), selectedColorId);
            pixelArtItem.setPixelColored(row, col, selectedColorId);
            GameManager.INSTANCE.incrementPixelsColored();
            gameScreen.onCellFilled(cell, selectedColorId);
            vibrate();
            Gdx.app.log(TAG, "Cell filled with color " + selectedColorId);
            return true;
        } else if (!cell.isEmpty() && cell.getColorId() == selectedColorId) {
            cell.clear();
            pixelArtItem.clearPixel(row, col);
            GameManager.INSTANCE.decrementPixelsColored();
            gameScreen.onCellCleared(selectedColorId);
            Gdx.app.log(TAG, "Cell cleared");
            return true;
        }

        return false;
    }

    /**
     * Zooms with the mouse wheel. The point under the cursor stays in place,
     * like in image editors.
     */
    public void zoomAt(float screenX, float screenY, float amount) {
        OrthographicCamera camera = (OrthographicCamera) gameplayViewport.getCamera();
        Vector3 pointUnderCursor = camera.unproject(new Vector3(screenX, screenY, 0));

        float oldZoom = targetZoom;
        targetZoom = MathUtils.clamp(targetZoom * (1f + amount * 0.15f), ZOOM_MIN, ZOOM_MAX);

        float ratio = targetZoom / oldZoom;
        targetCameraX = pointUnderCursor.x + (targetCameraX - pointUnderCursor.x) * ratio;
        targetCameraY = pointUnderCursor.y + (targetCameraY - pointUnderCursor.y) * ratio;
        clampTargetCamera();
    }

    // Unused GestureListener methods
    @Override
    public boolean zoom(float initialDistance, float distance) {
        return false;
    }

    @Override
    public boolean tap(float x, float y, int count, int button) {
        return false;
    }

    @Override
    public boolean longPress(float x, float y) {
        return false;
    }

    @Override
    public boolean fling(float velocityX, float velocityY, int button) {
        return false;
    }

    @Override
    public void pinchStop() {}

    // Getters
    public float getCurrentZoom() {
        return currentZoom;
    }

    public boolean isPanning() {
        return isPanning;
    }

    public void setInitialZoom(float zoom) {
        this.currentZoom = zoom;
        this.targetZoom = zoom;
        this.initialPinchZoom = zoom;
    }

    /**
     * Moves the picture up by this many screen pixels when it fits on screen.
     * Used to center it between the top bar and the palette.
     */
    public void setVerticalOffset(float pixels) {
        verticalOffsetPixels = pixels;
        clampTargetCamera();
    }

    /** Smoothly zooms out so the whole picture is visible, used when it is finished. */
    public void zoomToFit() {
        targetZoom = fitZoom;
        clampTargetCamera();
    }

    public void setTargetCamera(float x, float y) {
        this.targetCameraX = x;
        this.targetCameraY = y;
    }
}
