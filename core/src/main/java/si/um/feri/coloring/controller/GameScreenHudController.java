package si.um.feri.coloring.controller;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.viewport.Viewport;

import java.util.ArrayList;
import java.util.List;

import si.um.feri.coloring.util.UiScale;
import si.um.feri.coloring.common.Sounds;
import si.um.feri.coloring.model.PixelArtItem;
import si.um.feri.coloring.screen.GameScreen;
import si.um.feri.coloring.ui.Card;
import si.um.feri.coloring.ui.Theme;
import si.um.feri.coloring.ui.UiDrawables;
import si.um.feri.coloring.ui.gameplay.Cell;

/**
 * Manages the color palette HUD at the bottom of the game screen.
 * Handles color selection, page scrolling, and page indicators.
 */
public class GameScreenHudController {

    private static final String TAG = GameScreenHudController.class.getSimpleName();

    // Layout constants
    private static final int COLORS_PER_PAGE = 10;
    private static final int COLUMNS = 5;
    private static final int ROWS = 2;
    private static final float PANEL_TOP_PAD = 28f;
    private static final float PANEL_HIDDEN_PART = 48f;
    private static final float PAGE_INDICATOR_HEIGHT = 48f;
    private static final float DOT_SIZE = 12f;
    private static final float DOT_SPACING = 20f;
    private static final float SNAP_DURATION = 0.15f; // Faster snapping

    private final GameScreen gameScreen;
    private final Viewport hudViewport;
    private final BitmapFont font;
    private final BitmapFont selectedFont;
    private final PixelArtItem pixelArtItem;

    private ScrollPane hudScrollPane;
    private Table pageIndicatorContainer;
    private List<Cell> hudCells;

    private float pageWidth;
    private int totalPages;
    private int currentPage = 0;
    private int targetPage = 0;
    private boolean isSnapping = false;
    private float lastScrollX = 0f;

    // Callbacks
    private ColorSelectionListener colorSelectionListener;

    public interface ColorSelectionListener {
        void onColorSelected(Color color, int colorId);
    }

    public GameScreenHudController(
        GameScreen gameScreen,
        Viewport hudViewport,
        BitmapFont font,
        BitmapFont selectedFont,
        PixelArtItem pixelArtItem) {
        this.gameScreen = gameScreen;
        this.hudViewport = hudViewport;
        this.font = font;
        this.selectedFont = selectedFont;
        this.pixelArtItem = pixelArtItem;
        this.hudCells = new ArrayList<>();
    }

    /**
     * Creates the complete HUD layout with color palette, scroll pane, and page indicators.
     * @return The root Actor containing all HUD elements
     */
    public Actor createHud() {
        // Root container at bottom
        Table root = new Table();
        root.setFillParent(true);
        root.bottom();

        // Create scrollable color pages
        Table pagesTable = createColorPages();

        // Create scroll pane
        float cellSize = hudViewport.getWorldWidth() / COLUMNS;
        hudScrollPane = new ScrollPane(pagesTable);
        hudScrollPane.setScrollingDisabled(false, true);
        hudScrollPane.setFadeScrollBars(false);
        hudScrollPane.setOverscroll(false, false);
        hudScrollPane.setScrollbarsVisible(false);
        hudScrollPane.setFlickScroll(true);
        hudScrollPane.setFlingTime(0.3f); // Shorter fling time
        hudScrollPane.setVelocityX(0.6f); // Less resistance for easier scrolling

        // Create page indicator
        pageIndicatorContainer = new Table();
        pageIndicatorContainer.setTouchable(Touchable.enabled);
        updatePageIndicator();

        // White sheet with pixel corners at the top. It reaches below the screen,
        // so the bottom corners are hidden.
        Card panel = new Card();
        panel.setTouchable(Touchable.enabled);
        panel.padTop(PANEL_TOP_PAD);
        panel.padBottom(PANEL_HIDDEN_PART + UiScale.safeBottom(hudViewport));
        panel.add(hudScrollPane).height(cellSize * ROWS).expandX().fillX().row();
        panel.add(pageIndicatorContainer).height(PAGE_INDICATOR_HEIGHT).expandX().fillX();

        root.add(panel).expandX().fillX().padBottom(-PANEL_HIDDEN_PART);

        // Select first color by default
        selectInitialColor();

        return root;
    }

    private Table createColorPages() {
        Table pagesTable = new Table();
        pagesTable.defaults().space(0);

        Color[] paletteColors = pixelArtItem.getPaletteColors();
        int numColors = paletteColors.length - 1; // Skip index 0

        float cellSize = hudViewport.getWorldWidth() / COLUMNS;
        pageWidth = cellSize * COLUMNS;

        int colorIndex = 1;
        int pageCount = 0;

        // Create pages (each page is 2x5 grid)
        while (colorIndex <= numColors) {
            Table page = createColorPage(paletteColors, colorIndex, cellSize);
            pagesTable.add(page);
            pageCount++;
            colorIndex += COLORS_PER_PAGE;
        }

        totalPages = pageCount;
        return pagesTable;
    }

    private Table createColorPage(Color[] paletteColors, int startColorIndex, float cellSize) {
        Table page = new Table();
        page.defaults().space(0);

        int numColors = paletteColors.length - 1;
        int colorIndex = startColorIndex;

        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLUMNS; c++) {
                if (colorIndex > numColors) break;

                final Color cellColor = paletteColors[colorIndex];
                final int colorId = colorIndex;

                if (cellColor != null) {
                    final Cell colorCell = new Cell(gameScreen, font, selectedFont, true);
                    colorCell.setSize(cellSize, cellSize);
                    colorCell.fillWithoutPop(cellColor, colorId);

                    colorCell.addListener(new ClickListener() {
                        @Override
                        public void clicked(InputEvent event, float x, float y) {
                            Sounds.tap();
                            handleColorSelection(colorCell, cellColor, colorId);
                        }
                    });

                    page.add(colorCell).size(cellSize, cellSize);
                    hudCells.add(colorCell);
                }

                colorIndex++;
            }
            page.row();
        }

        return page;
    }

    private void updatePageIndicator() {
        if (pageIndicatorContainer == null) {
            return;
        }

        pageIndicatorContainer.clear();
        pageIndicatorContainer.center();

        // One page needs no dots
        if (totalPages <= 1) {
            return;
        }

        for (int i = 0; i < totalPages; i++) {
            boolean isCurrentPage = (i == currentPage);
            float dotSizeMultiplier = isCurrentPage ? 1.2f : 1.0f;
            Color dotColor = isCurrentPage ? Theme.LILAC : Theme.LINE;

            Image dot = new Image(UiDrawables.solid(dotColor));
            pageIndicatorContainer.add(dot)
                .size(DOT_SIZE * dotSizeMultiplier, DOT_SIZE * dotSizeMultiplier)
                .padLeft(i == 0 ? 0 : DOT_SPACING / 2)
                .padRight(DOT_SPACING / 2);
        }
    }

    private void handleColorSelection(Cell colorCell, Color color, int colorId) {
        // Deselect all cells
        for (Cell cell : hudCells) {
            cell.setSelected(false);
        }

        // Select the clicked cell
        colorCell.setSelected(true);

        // Notify listener
        if (colorSelectionListener != null) {
            colorSelectionListener.onColorSelected(color, colorId);
        }

        Gdx.app.log(TAG, "Selected color: " + colorId);
    }

    private void selectInitialColor() {
        if (!hudCells.isEmpty()) {
            Color[] paletteColors = pixelArtItem.getPaletteColors();
            handleColorSelection(hudCells.get(0), paletteColors[1], 1);
        }
    }

    /** Shows a check mark instead of the number on a color whose cells are all colored. */
    public void setColorDone(int colorId, boolean done) {
        Cell cell = findHudCell(colorId);
        if (cell != null) {
            cell.setDone(done);
        }
    }

    /** Selects a color and scrolls the palette to the page it is on. */
    public void selectColor(int colorId) {
        Cell cell = findHudCell(colorId);
        if (cell == null) {
            return;
        }
        handleColorSelection(cell, pixelArtItem.getPaletteColors()[colorId], colorId);

        int page = hudCells.indexOf(cell) / COLORS_PER_PAGE;
        if (page != currentPage && !isSnapping) {
            isSnapping = true;
            snapToPosition(page * pageWidth, page);
        }
    }

    private Cell findHudCell(int colorId) {
        for (Cell cell : hudCells) {
            if (cell.getColorId() == colorId) {
                return cell;
            }
        }
        return null;
    }

    /**
     * Updates scroll snapping behavior. Should be called every frame.
     * @param delta Time since last frame
     */
    public void update(float delta) {
        updateScrollSnapping(delta);
    }

    private void updateScrollSnapping(float delta) {
        if (hudScrollPane == null) {
            return;
        }

        float currentScrollX = hudScrollPane.getScrollX();

        // During snapping, enforce the target
        if (isSnapping) {
            return;
        }

        // Detect when scrolling is active
        if (hudScrollPane.isPanning() || hudScrollPane.isFlinging()) {
            lastScrollX = currentScrollX;

            // Cancel any ongoing fling if we're too far from a page boundary
            if (hudScrollPane.isFlinging()) {
                float distanceFromPage = currentScrollX % pageWidth;
                float normalizedDistance = Math.min(distanceFromPage, pageWidth - distanceFromPage);

                // If flinging would skip pages, cancel it early
                if (normalizedDistance > pageWidth * 0.4f) {
                    hudScrollPane.cancel();
                }
            }
            return;
        }

        // User has stopped interacting - snap to nearest page
        int nearestPage = Math.round(currentScrollX / pageWidth);
        nearestPage = Math.max(0, Math.min(nearestPage, totalPages - 1));

        // Determine target page based on swipe direction
        float swipeDistance = currentScrollX - (currentPage * pageWidth);

        if (Math.abs(swipeDistance) > pageWidth * 0.25f) {
            // Swipe was significant - move one page in that direction
            if (swipeDistance > 0) {
                targetPage = Math.min(currentPage + 1, totalPages - 1);
            } else {
                targetPage = Math.max(currentPage - 1, 0);
            }
        } else {
            // Small swipe or just a tap - snap to nearest
            targetPage = nearestPage;
        }

        float targetScrollX = targetPage * pageWidth;
        float distance = Math.abs(currentScrollX - targetScrollX);

        // Snap if not already at target
        if (distance > 1f) {
            isSnapping = true;
            snapToPosition(targetScrollX, targetPage);
        }
    }

    private void snapToPosition(final float targetX, final int newPage) {
        final float startX = hudScrollPane.getScrollX();
        final float distance = targetX - startX;
        final float[] elapsed = {0f};

        com.badlogic.gdx.utils.Timer.schedule(new com.badlogic.gdx.utils.Timer.Task() {
            @Override
            public void run() {
                elapsed[0] += 0.016f;
                float progress = Math.min(elapsed[0] / SNAP_DURATION, 1f);

                // Quartic ease-out for more aggressive snapping
                float easedProgress = 1f - (float) Math.pow(1f - progress, 4);
                float newScrollX = startX + (distance * easedProgress);

                hudScrollPane.setScrollX(newScrollX);

                if (progress >= 1f) {
                    hudScrollPane.setScrollX(targetX);
                    currentPage = newPage;
                    updatePageIndicator();
                    isSnapping = false;
                    this.cancel();
                }
            }
        }, 0f, 0.016f);
    }

    // Getters and setters

    public ScrollPane getScrollPane() {
        return hudScrollPane;
    }

    /** Height of the whole palette area, in HUD units. */
    public float getHeight() {
        float cellSize = hudViewport.getWorldWidth() / COLUMNS;
        return PANEL_TOP_PAD + cellSize * ROWS + PAGE_INDICATOR_HEIGHT + UiScale.safeBottom(hudViewport);
    }

    public List<Cell> getHudCells() {
        return hudCells;
    }

    public void setColorSelectionListener(ColorSelectionListener listener) {
        this.colorSelectionListener = listener;
    }

    public int getCurrentPage() {
        return currentPage;
    }

    public int getTotalPages() {
        return totalPages;
    }
}
