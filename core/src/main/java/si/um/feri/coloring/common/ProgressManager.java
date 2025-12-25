package si.um.feri.coloring.common;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonWriter;
import si.um.feri.coloring.model.PixelArtItem;

import java.util.HashMap;
import java.util.Map;

/**
 * Manages saving and loading of pixel art coloring progress
 */
public class ProgressManager {

    public static final ProgressManager INSTANCE = new ProgressManager();

    private static final String TAG = ProgressManager.class.getSimpleName();
    private static final String PROGRESS_DIR = "progress/";

    private ProgressManager() {
        // Ensure progress directory exists
        FileHandle dir = Gdx.files.local(PROGRESS_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }

    /**
     * Data class for serialization
     */
    public static class PixelArtProgress {
        public String id;
        public Integer[][] userProgress;
        public boolean isCompleted;
        public float completionPercentage;

        // Optional field for backward compatibility - will be ignored if not present
        public Long lastModified;

        public PixelArtProgress() {}

        public PixelArtProgress(String id, Integer[][] userProgress, boolean isCompleted, float completionPercentage) {
            this.id = id;
            this.userProgress = userProgress;
            this.isCompleted = isCompleted;
            this.completionPercentage = completionPercentage;
        }
    }

    /**
     * Save progress for a specific pixel art item
     */
    public void saveProgress(PixelArtItem item) {
        if (item == null || item.getId() == null) {
            Gdx.app.error(TAG, "Cannot save progress: item or ID is null");
            return;
        }

        try {
            String fileName = PROGRESS_DIR + item.getId() + ".json";

            PixelArtProgress progress = new PixelArtProgress(
                item.getId(),
                item.getUserProgress(),
                item.isCompleted(),
                item.getCompletionPercentage()
            );

            // Add current timestamp
            progress.lastModified = System.currentTimeMillis();

            Json json = new Json();
            json.setOutputType(JsonWriter.OutputType.json);
            json.setUsePrototypes(false);
            json.setIgnoreUnknownFields(true);

            FileHandle file = Gdx.files.local(fileName);
            String jsonString = json.prettyPrint(progress);
            file.writeString(jsonString, false);

            Gdx.app.log(TAG, "Saved progress for: " + item.getDisplayName() +
                " (" + (int)(item.getCompletionPercentage() * 100) + "%)");

        } catch (Exception e) {
            Gdx.app.error(TAG, "Error saving progress for " + item.getId() + ": " + e.getMessage(), e);
        }
    }

    /**
     * Get all saved progress with last modified timestamps
     */
    public Map<String, ProgressInfo> getAllProgressWithTimestamps() {
        Map<String, ProgressInfo> progressMap = new HashMap<>();

        try {
            FileHandle dir = Gdx.files.local(PROGRESS_DIR);

            if (dir.exists() && dir.isDirectory()) {
                for (FileHandle file : dir.list(".json")) {
                    try {
                        Json json = new Json();
                        json.setIgnoreUnknownFields(true);

                        PixelArtProgress progress = json.fromJson(PixelArtProgress.class, file.readString());

                        if (progress != null && progress.id != null) {
                            long timestamp = progress.lastModified != null ?
                                progress.lastModified :
                                file.lastModified(); // Fallback to file system timestamp

                            progressMap.put(progress.id,
                                new ProgressInfo(progress.completionPercentage, timestamp));
                        }
                    } catch (Exception e) {
                        Gdx.app.error(TAG, "Error reading progress file: " + file.name() + " - " + e.getMessage());
                    }
                }
            }
        } catch (Exception e) {
            Gdx.app.error(TAG, "Error getting all progress: " + e.getMessage(), e);
        }

        return progressMap;
    }

    /**
     * Helper class to hold progress info with timestamp
     */
    public static class ProgressInfo {
        public final float completionPercentage;
        public final long lastModified;

        public ProgressInfo(float completionPercentage, long lastModified) {
            this.completionPercentage = completionPercentage;
            this.lastModified = lastModified;
        }
    }

    /**
     * Load progress for a specific pixel art item
     */
    public void loadProgress(PixelArtItem item) {
        if (item == null || item.getId() == null) {
            Gdx.app.error(TAG, "Cannot load progress: item or ID is null");
            return;
        }

        try {
            String fileName = PROGRESS_DIR + item.getId() + ".json";
            FileHandle file = Gdx.files.local(fileName);

            if (!file.exists()) {
                Gdx.app.log(TAG, "No saved progress found for: " + item.getDisplayName());
                return;
            }

            Json json = new Json();
            json.setIgnoreUnknownFields(true); // KEY FIX: Ignore unknown fields like 'lastModified'

            PixelArtProgress progress = json.fromJson(PixelArtProgress.class, file.readString());

            if (progress != null) {
                item.setUserProgress(progress.userProgress);
                item.setCompleted(progress.isCompleted);

                Gdx.app.log(TAG, "Loaded progress for: " + item.getDisplayName() +
                    " (" + (int)(item.getCompletionPercentage() * 100) + "%)");
            }

        } catch (Exception e) {
            Gdx.app.error(TAG, "Error loading progress for " + item.getId() + ": " + e.getMessage(), e);

            // Try to recover by deleting corrupted progress file
            try {
                String fileName = PROGRESS_DIR + item.getId() + ".json";
                FileHandle file = Gdx.files.local(fileName);
                if (file.exists()) {
                    Gdx.app.log(TAG, "Attempting to delete corrupted progress file for: " + item.getId());
                    file.delete();
                    Gdx.app.log(TAG, "Corrupted progress file deleted - item will appear as new");
                }
            } catch (Exception deleteError) {
                Gdx.app.error(TAG, "Failed to delete corrupted progress file: " + deleteError.getMessage());
            }
        }
    }

    /**
     * Check if progress exists for a specific item
     */
    public boolean hasProgress(String itemId) {
        if (itemId == null) return false;
        String fileName = PROGRESS_DIR + itemId + ".json";
        return Gdx.files.local(fileName).exists();
    }

    /**
     * Delete progress for a specific item (reset)
     */
    public void deleteProgress(String itemId) {
        if (itemId == null) return;

        try {
            String fileName = PROGRESS_DIR + itemId + ".json";
            FileHandle file = Gdx.files.local(fileName);

            if (file.exists()) {
                file.delete();
                Gdx.app.log(TAG, "Deleted progress for: " + itemId);
            }
        } catch (Exception e) {
            Gdx.app.error(TAG, "Error deleting progress for " + itemId + ": " + e.getMessage(), e);
        }
    }

    /**
     * Get all saved progress IDs
     */
    public Map<String, Float> getAllProgress() {
        Map<String, Float> progressMap = new HashMap<>();

        try {
            FileHandle dir = Gdx.files.local(PROGRESS_DIR);

            if (dir.exists() && dir.isDirectory()) {
                for (FileHandle file : dir.list(".json")) {
                    try {
                        Json json = new Json();
                        json.setIgnoreUnknownFields(true); // Ignore unknown fields

                        PixelArtProgress progress = json.fromJson(PixelArtProgress.class, file.readString());

                        if (progress != null && progress.id != null) {
                            progressMap.put(progress.id, progress.completionPercentage);
                        }
                    } catch (Exception e) {
                        Gdx.app.error(TAG, "Error reading progress file: " + file.name() + " - " + e.getMessage());
                        // Continue with other files even if one fails
                    }
                }
            }
        } catch (Exception e) {
            Gdx.app.error(TAG, "Error getting all progress: " + e.getMessage(), e);
        }

        return progressMap;
    }

    /**
     * Clear all progress (for testing or reset)
     */
    public void clearAllProgress() {
        try {
            FileHandle dir = Gdx.files.local(PROGRESS_DIR);

            if (dir.exists() && dir.isDirectory()) {
                for (FileHandle file : dir.list()) {
                    file.delete();
                }
                Gdx.app.log(TAG, "Cleared all progress");
            }
        } catch (Exception e) {
            Gdx.app.error(TAG, "Error clearing all progress: " + e.getMessage(), e);
        }
    }

    /**
     * Migrate old progress files by reloading and resaving them
     * Call this once on app startup to fix any compatibility issues
     */
    public void migrateOldProgressFiles() {
        try {
            FileHandle dir = Gdx.files.local(PROGRESS_DIR);

            if (!dir.exists() || !dir.isDirectory()) {
                return;
            }

            int migratedCount = 0;
            int failedCount = 0;

            for (FileHandle file : dir.list(".json")) {
                try {
                    // Try to read with lenient parsing
                    Json json = new Json();
                    json.setIgnoreUnknownFields(true);

                    PixelArtProgress progress = json.fromJson(PixelArtProgress.class, file.readString());

                    if (progress != null && progress.id != null) {
                        // Resave in new format (without lastModified)
                        Json saveJson = new Json();
                        saveJson.setOutputType(JsonWriter.OutputType.json);
                        saveJson.setUsePrototypes(false);
                        saveJson.setIgnoreUnknownFields(true);

                        String jsonString = saveJson.prettyPrint(progress);
                        file.writeString(jsonString, false);

                        migratedCount++;
                    }
                } catch (Exception e) {
                    Gdx.app.error(TAG, "Failed to migrate progress file: " + file.name() + " - " + e.getMessage());
                    failedCount++;
                }
            }

            if (migratedCount > 0) {
                Gdx.app.log(TAG, "Migrated " + migratedCount + " progress files to new format");
            }

            if (failedCount > 0) {
                Gdx.app.log(TAG, "Failed to migrate " + failedCount + " progress files (consider deleting manually)");
            }

        } catch (Exception e) {
            Gdx.app.error(TAG, "Error during progress file migration: " + e.getMessage(), e);
        }
    }
}
