package si.um.feri.coloring.model;

import com.badlogic.gdx.graphics.Color;
import si.um.feri.coloring.util.PixelArtGenerator.PixelArtData;

/**
 * Represents a pixel art item in the gallery with progress tracking
 */
public class PixelArtItem {

    private String id;
    private String displayName;
    private String fileName;
    private PixelArtData pixelArtData;
    private Color[] paletteColors;
    private boolean isCompleted;
    private boolean isLocked;

    // Progress tracking: stores which pixels have been colored by the user
    // null = not colored yet, otherwise stores the color ID
    private Integer[][] userProgress;

    public PixelArtItem(String id, String displayName, String fileName) {
        this.id = id;
        this.displayName = displayName;
        this.fileName = fileName;
        this.isCompleted = false;
        this.isLocked = false;
    }

    public PixelArtItem(String id, String displayName, String fileName, boolean isLocked) {
        this(id, displayName, fileName);
        this.isLocked = isLocked;
    }

    // ==================== GETTERS & SETTERS ====================

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getFileName() {
        return fileName;
    }

    public PixelArtData getPixelArtData() {
        return pixelArtData;
    }

    public void setPixelArtData(PixelArtData pixelArtData) {
        this.pixelArtData = pixelArtData;

        // Initialize progress array when pixel art data is loaded
        if (pixelArtData != null && userProgress == null) {
            initializeProgress();
        }
    }

    public Color[] getPaletteColors() {
        return paletteColors;
    }

    public void setPaletteColors(Color[] paletteColors) {
        this.paletteColors = paletteColors;
    }

    public boolean isCompleted() {
        return isCompleted;
    }

    public void setCompleted(boolean completed) {
        isCompleted = completed;
    }

    public boolean isLocked() {
        return isLocked;
    }

    public void setLocked(boolean locked) {
        isLocked = locked;
    }

    public boolean isLoaded() {
        return pixelArtData != null && paletteColors != null;
    }

    // ==================== PROGRESS TRACKING ====================

    /**
     * Initialize the progress tracking array
     */
    private void initializeProgress() {
        if (pixelArtData != null) {
            userProgress = new Integer[pixelArtData.height][pixelArtData.width];
            // All cells start as null (not colored)
        }
    }

    /**
     * Get user progress array (which pixels have been colored)
     */
    public Integer[][] getUserProgress() {
        if (userProgress == null && pixelArtData != null) {
            initializeProgress();
        }
        return userProgress;
    }

    /**
     * Set user progress (when loading from save file)
     */
    public void setUserProgress(Integer[][] progress) {
        this.userProgress = progress;
    }

    /**
     * Mark a pixel as colored by the user
     */
    public void setPixelColored(int row, int col, int colorId) {
        if (userProgress == null) {
            initializeProgress();
        }

        if (row >= 0 && row < userProgress.length &&
            col >= 0 && col < userProgress[0].length) {
            userProgress[row][col] = colorId;
        }
    }

    /**
     * Clear a pixel (user uncolored it)
     */
    public void clearPixel(int row, int col) {
        if (userProgress != null &&
            row >= 0 && row < userProgress.length &&
            col >= 0 && col < userProgress[0].length) {
            userProgress[row][col] = null;
        }
    }

    /**
     * Check if a specific pixel has been colored by the user
     */
    public boolean isPixelColored(int row, int col) {
        if (userProgress == null) return false;
        if (row < 0 || row >= userProgress.length) return false;
        if (col < 0 || col >= userProgress[0].length) return false;
        return userProgress[row][col] != null;
    }

    /**
     * Get the color ID the user colored this pixel with
     */
    public Integer getPixelColorId(int row, int col) {
        if (userProgress == null) return null;
        if (row < 0 || row >= userProgress.length) return null;
        if (col < 0 || col >= userProgress[0].length) return null;
        return userProgress[row][col];
    }

    /**
     * Calculate completion percentage (0.0 to 1.0)
     */
    public float getCompletionPercentage() {
        if (userProgress == null || pixelArtData == null) return 0f;

        int totalPixels = 0;
        int coloredPixels = 0;

        for (int row = 0; row < pixelArtData.height; row++) {
            for (int col = 0; col < pixelArtData.width; col++) {
                // Only count pixels that should be colored (colorId > 0)
                if (pixelArtData.pixelData[row][col] > 0) {
                    totalPixels++;
                    if (isPixelColored(row, col)) {
                        coloredPixels++;
                    }
                }
            }
        }

        return totalPixels > 0 ? (float) coloredPixels / totalPixels : 0f;
    }

    /**
     * Progress as text, like "42%". Rounds up, so one colored pixel shows 1% instead of 0%,
     * but never shows 100% before the picture is really done.
     */
    public String getCompletionText() {
        float progress = getCompletionPercentage();
        int percent = (int) Math.ceil(progress * 100);
        if (progress < 1f) {
            percent = Math.min(percent, 99);
        }
        return percent + "%";
    }

    /**
     * Check if all pixels are colored (100% complete)
     */
    public boolean isFullyColored() {
        return getCompletionPercentage() >= 1.0f;
    }

    /**
     * Clear all progress (reset the image)
     */
    public void resetProgress() {
        if (userProgress != null) {
            for (int row = 0; row < userProgress.length; row++) {
                for (int col = 0; col < userProgress[0].length; col++) {
                    userProgress[row][col] = null;
                }
            }
        }
        isCompleted = false;
    }

    @Override
    public String toString() {
        return "PixelArtItem{" +
            "id='" + id + '\'' +
            ", displayName='" + displayName + '\'' +
            ", fileName='" + fileName + '\'' +
            ", isCompleted=" + isCompleted +
            ", isLocked=" + isLocked +
            ", isLoaded=" + isLoaded() +
            ", completion=" + (int)(getCompletionPercentage() * 100) + "%" +
            '}';
    }
}
