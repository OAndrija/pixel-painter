package si.um.feri.coloring.util;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.ObjectMap;
import si.um.feri.coloring.util.PixelArtGenerator.PixelArtData;

/**
 * Global cache for pixel art data to avoid redundant loading
 * Shared between preloading and screen initialization
 */
public class PixelArtDataCache {

    private static final String TAG = PixelArtDataCache.class.getSimpleName();

    public static final PixelArtDataCache INSTANCE = new PixelArtDataCache();

    // Cache data by item ID (e.g., "image-preset-cat1")
    private final ObjectMap<String, PixelArtData> dataCache = new ObjectMap<>();
    private final ObjectMap<String, Color[]> colorCache = new ObjectMap<>();

    private PixelArtDataCache() {}

    /**
     * Get cached pixel art data, or load and cache it if not present
     */
    public PixelArtData getData(String itemId, String fileName) {
        PixelArtData cached = dataCache.get(itemId);

        if (cached != null) {
            Gdx.app.log(TAG, "⊙ Cache HIT: " + itemId + " (data)");
            return cached;
        }

        // Not in cache, load it
        Gdx.app.log(TAG, "⊗ Cache MISS: " + itemId + " (data) - loading...");
        PixelArtData data = PixelArtLoader.loadPixelArtData(fileName);

        if (data != null) {
            dataCache.put(itemId, data);
        }

        return data;
    }

    /**
     * Get cached palette colors, or load and cache if not present
     */
    public Color[] getColors(String itemId, String fileName) {
        Color[] cached = colorCache.get(itemId);

        if (cached != null) {
            Gdx.app.log(TAG, "⊙ Cache HIT: " + itemId + " (colors)");
            return cached;
        }

        // Not in cache, load it
        Gdx.app.log(TAG, "⊗ Cache MISS: " + itemId + " (colors) - loading...");
        Color[] colors = PixelArtLoader.loadPaletteColors(fileName);

        if (colors != null) {
            colorCache.put(itemId, colors);
        }

        return colors;
    }

    /**
     * Preload data into cache (used during app initialization)
     */
    public void preload(String itemId, String fileName) {
        // Check if already cached
        if (dataCache.containsKey(itemId) && colorCache.containsKey(itemId)) {
            Gdx.app.log(TAG, "Already cached: " + itemId);
            return;
        }

        // Load and cache
        getData(itemId, fileName);
        getColors(itemId, fileName);
    }

    /**
     * Check if item is fully cached
     */
    public boolean isCached(String itemId) {
        return dataCache.containsKey(itemId) && colorCache.containsKey(itemId);
    }

    /**
     * Clear all cached data (use carefully - for memory management)
     */
    public void clearAll() {
        dataCache.clear();
        colorCache.clear();
        Gdx.app.log(TAG, "Cache cleared");
    }

    /**
     * Get cache statistics
     */
    public String getStats() {
        return "Data cache: " + dataCache.size + " items, Color cache: " + colorCache.size + " items";
    }
}
