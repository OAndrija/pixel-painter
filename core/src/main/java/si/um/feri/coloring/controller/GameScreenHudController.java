package si.um.feri.coloring.controller;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.viewport.Viewport;

import java.util.ArrayList;
import java.util.List;

import si.um.feri.coloring.model.PixelArtItem;
import si.um.feri.coloring.screen.GameScreen;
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
    private static final float SEPARATOR_BAR_HEIGHT = 4f;
    private static final float PAGE_INDICATOR_HEIGHT = 40f;
    private static final float DOT_SIZE = 12f;
    private static final float DOT_SPACING = 20f;
    private static final float SNAP_DURATION = 0.15f; // Faster snapping

    // Colors
    private static final Color SEPARATOR_COLOR = new Color(0.1f, 0.1f, 0.1f, 1f);
    private static final Color PAGE_INDICATOR_BG_COLOR = new Color(1f, 1f, 1f, 1f);
    private static final Color ACTIVE_DOT_COLOR = new Color(0.3f, 0.3f, 0.3f, 1f);
    private static final Color INACTIVE_DOT_COLOR = new Color(0.7f, 0.7f, 0.7f, 1f);

    private final GameScreen gameScreen;
    private final Viewport hudViewport;
    private final TextureRegion whitePixelTexture;
    private final BitmapFont font16;
    private final BitmapFont font32;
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
        TextureRegion whitePixelTexture,
        BitmapFont font16,
        BitmapFont font32,
        PixelArtItem pixelArtItem) {
        this.gameScreen = gameScreen;
        this.hudViewport = hudViewport;
        this.whitePixelTexture = whitePixelTexture;
        this.font16 = font16;
        this.font32 = font32;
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

        // Create separator bars
        Table topSeparatorBar = createSeparatorBar();
        Table bottomSeparatorBar = createSeparatorBar();

        // Create scrollable color pages
        Table pagesTable = createColorPages();

        // Create scroll pane
        float cellSize = hudViewport.getScreenWidth() / COLUMNS;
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
        pageIndicatorContainer.setBackground(new TextureRegionDrawable(new TextureRegion(whitePixelTexture)));
        pageIndicatorContainer.setColor(PAGE_INDICATOR_BG_COLOR);
        updatePageIndicator();

        // Assemble HUD
        root.add(topSeparatorBar)
            .height(SEPARATOR_BAR_HEIGHT)
            .expandX()
            .fillX()
            .row();

        root.add(hudScrollPane)
            .height(cellSize * ROWS)
            .expandX()
            .fillX()
            .row();

        root.add(bottomSeparatorBar)
            .height(SEPARATOR_BAR_HEIGHT)
            .expandX()
            .fillX()
            .row();

        root.add(pageIndicatorContainer)
            .height(PAGE_INDICATOR_HEIGHT)
            .expandX()
            .fillX();

        // Select first color by default
        selectInitialColor();

        return root;
    }

    private Table createSeparatorBar() {
        Table separatorBar = new Table();
        separatorBar.setBackground(new TextureRegionDrawable(new TextureRegion(whitePixelTexture)));
        separatorBar.setColor(SEPARATOR_COLOR);
        return separatorBar;
    }

    private Table createColorPages() {
        Table pagesTable = new Table();
        pagesTable.defaults().space(0);

        Color[] paletteColors = pixelArtItem.getPaletteColors();
        int numColors = paletteColors.length - 1; // Skip index 0

        float cellSize = hudViewport.getScreenWidth() / COLUMNS;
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
                    final Cell colorCell = new Cell(gameScreen, font16, font32, true);
                    colorCell.setSize(cellSize, cellSize);
                    colorCell.fill(cellColor, colorId);

                    colorCell.addListener(new ClickListener() {
                        @Override
                        public void clicked(InputEvent event, float x, float y) {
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

        for (int i = 0; i < totalPages; i++) {
            Table dot = new Table();
            dot.setBackground(new TextureRegionDrawable(new TextureRegion(whitePixelTexture)));

            boolean isCurrentPage = (i == currentPage);
            float dotSizeMultiplier = isCurrentPage ? 1.2f : 1.0f;
            Color dotColor = isCurrentPage ? ACTIVE_DOT_COLOR : INACTIVE_DOT_COLOR;

            dot.setColor(dotColor);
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
