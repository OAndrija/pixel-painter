package si.um.feri.coloring.common;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Json;

import java.util.HashMap;
import java.util.Map;

public class GameManager {

    public static final GameManager INSTANCE = new GameManager();

    private static final String SAVE_FILE = "progress.json";

    // XP System Constants
    private static final int BASE_XP_PER_LEVEL = 100;
    private static final float LEVEL_SCALING_FACTOR = 1.5f;
    private static final int XP_PER_PIXEL = 1;
    private static final int XP_PER_IMAGE_COMPLETED = 50;
    private static final int XP_PER_CUSTOM_IMAGE_COMPLETED = 75;
    private static final int XP_PER_MINUTE_COLORING = 5;

    private int pixelsColored;
    private int timeSpentColoring;
    private int imagesCompleted;
    private int customImagesCompleted;

    // XP System Fields
    private int currentXP;
    private int level;
    private int totalXPEarned;

    private GameManager() {
        loadProgress();
    }

    // ========== Original Getters/Setters ==========

    public int getPixelsColored() {
        return pixelsColored;
    }

    public void setPixelsColored(int pixelsColored) {
        this.pixelsColored = pixelsColored;
    }

    public void incrementPixelsColored() {
        pixelsColored++;
        addXP(XP_PER_PIXEL);
    }

    public void decrementPixelsColored() {
        pixelsColored--;
    }

    public int getTimeSpentColoring() {
        return timeSpentColoring;
    }

    public void setTimeSpentColoring(int timeSpentColoring) {
        this.timeSpentColoring = timeSpentColoring;
    }

    public void incrementTimeSpentColoring() {
        timeSpentColoring++;
        // Award XP every minute (60 seconds)
        if (timeSpentColoring % 60 == 0) {
            addXP(XP_PER_MINUTE_COLORING);
        }
    }

    public void decrementTimeSpentColoring() {
        timeSpentColoring--;
    }

    public int getImagesCompleted() {
        return imagesCompleted;
    }

    public void setImagesCompleted(int imagesCompleted) {
        this.imagesCompleted = imagesCompleted;
    }

    public void incrementImagesCompleted() {
        imagesCompleted++;
        addXP(XP_PER_IMAGE_COMPLETED);
    }

    public void decrementImagesCompleted() {
        imagesCompleted--;
    }

    public int getCustomImagesCompleted() {
        return customImagesCompleted;
    }

    public void setCustomImagesCompleted(int customImagesCompleted) {
        this.customImagesCompleted = customImagesCompleted;
    }

    public void incrementCustomImagesCompleted() {
        customImagesCompleted++;
        addXP(XP_PER_CUSTOM_IMAGE_COMPLETED);
    }

    public void decrementCustomImagesCompleted() {
        customImagesCompleted--;
    }

    // ========== XP System Methods ==========

    public int getCurrentXP() {
        return currentXP;
    }

    public int getLevel() {
        return level;
    }

    public int getTotalXPEarned() {
        return totalXPEarned;
    }

    /**
     * Calculate XP required to reach the next level
     */
    public int getXPForNextLevel() {
        return (int) (BASE_XP_PER_LEVEL * Math.pow(LEVEL_SCALING_FACTOR, level));
    }

    /**
     * Calculate XP required for current level (used for progress calculation)
     */
    public int getXPForCurrentLevel() {
        if (level == 1) return 0;
        return (int) (BASE_XP_PER_LEVEL * Math.pow(LEVEL_SCALING_FACTOR, level - 1));
    }

    /**
     * Get progress to next level as a percentage (0.0 to 1.0)
     */
    public float getLevelProgress() {
        int xpForCurrentLevel = getXPForCurrentLevel();
        int xpForNextLevel = getXPForNextLevel();
        int xpNeeded = xpForNextLevel - xpForCurrentLevel;
        int xpProgress = currentXP - xpForCurrentLevel;
        return Math.max(0f, Math.min(1f, (float) xpProgress / xpNeeded));
    }

    /**
     * Get XP remaining until next level
     */
    public int getXPUntilNextLevel() {
        return getXPForNextLevel() - currentXP;
    }

    /**
     * Add XP and handle level ups
     * @param xp Amount of XP to add
     * @return Number of levels gained (0 if no level up)
     */
    public int addXP(int xp) {
        if (xp <= 0) return 0;

        currentXP += xp;
        totalXPEarned += xp;

        int levelsGained = 0;

        // Check for level ups (handle multiple level ups at once)
        while (currentXP >= getXPForNextLevel()) {
            level++;
            levelsGained++;
            Gdx.app.log("GameManager", "Level up! New level: " + level);
        }

        saveProgress();
        return levelsGained;
    }

    /**
     * Award XP with a custom multiplier (e.g., for special events or bonuses)
     */
    public int addXPWithMultiplier(int baseXP, float multiplier) {
        return addXP((int) (baseXP * multiplier));
    }

    /**
     * Get reward information for current level
     */
    public String getLevelReward() {
        // You can customize this based on your game's reward system
        if (level % 10 == 0) {
            return "Legendary Reward!";
        } else if (level % 5 == 0) {
            return "Epic Color Palette Unlocked!";
        } else {
            return "New Color Unlocked!";
        }
    }

    /**
     * Check if a specific level has been reached
     */
    public boolean hasReachedLevel(int targetLevel) {
        return level >= targetLevel;
    }

    // ========== Save/Load Methods ==========

    public void reloadProgress() {
        loadProgress();
    }

    public void saveProgress() {
        Map<String, Object> progress = new HashMap<>();
        progress.put("pixelsColored", pixelsColored);
        progress.put("imagesCompleted", imagesCompleted);
        progress.put("customImagesCompleted", customImagesCompleted);
        progress.put("timeSpentColoring", timeSpentColoring);
        progress.put("currentXP", currentXP);
        progress.put("level", level);
        progress.put("totalXPEarned", totalXPEarned);

        Json json = new Json();
        FileHandle file = Gdx.files.local(SAVE_FILE);
        file.writeString(json.prettyPrint(progress), false);
    }

    private void loadProgress() {
        FileHandle file = Gdx.files.local(SAVE_FILE);
        if (file.exists()) {
            Json json = new Json();
            Map<String, Object> progress = json.fromJson(HashMap.class, file.readString());
            this.pixelsColored = getIntValue(progress, "pixelsColored", 0);
            this.customImagesCompleted = getIntValue(progress, "customImagesCompleted", 0);
            this.imagesCompleted = getIntValue(progress, "imagesCompleted", 0);
            this.timeSpentColoring = getIntValue(progress, "timeSpentColoring", 0);
            this.currentXP = getIntValue(progress, "currentXP", 0);
            this.level = getIntValue(progress, "level", 1);
            this.totalXPEarned = getIntValue(progress, "totalXPEarned", 0);
        } else {
            // Initialize with default values
            this.pixelsColored = 0;
            this.customImagesCompleted = 0;
            this.imagesCompleted = 0;
            this.timeSpentColoring = 0;
            this.currentXP = 0;
            this.level = 1;
            this.totalXPEarned = 0;
        }
    }

    /**
     * Helper method to safely extract integer values from the loaded map
     */
    private int getIntValue(Map<String, Object> map, String key, int defaultValue) {
        Object value = map.get(key);
        if (value == null) return defaultValue;
        if (value instanceof Integer) return (Integer) value;
        if (value instanceof Float) return ((Float) value).intValue();
        if (value instanceof Double) return ((Double) value).intValue();
        return defaultValue;
    }

    /**
     * Reset all progress (useful for testing or profile reset)
     */
    public void resetProgress() {
        this.pixelsColored = 0;
        this.customImagesCompleted = 0;
        this.imagesCompleted = 0;
        this.timeSpentColoring = 0;
        this.currentXP = 0;
        this.level = 1;
        this.totalXPEarned = 0;
        saveProgress();
    }
}
