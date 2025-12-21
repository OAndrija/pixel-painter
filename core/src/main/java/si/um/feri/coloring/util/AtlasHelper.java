package si.um.feri.coloring.util;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.utils.Array;

/**
 * Helper class for working with TextureAtlas
 */
public class AtlasHelper {

    private static final String TAG = AtlasHelper.class.getSimpleName();

    /**
     * Get all region names from an atlas
     */
    public static Array<String> getAllRegionNames(TextureAtlas atlas) {
        Array<String> regionNames = new Array<>();

        for (TextureAtlas.AtlasRegion region : atlas.getRegions()) {
            String name = region.name;
            if (!regionNames.contains(name, false)) {
                regionNames.add(name);
            }
        }

        return regionNames;
    }

    /**
     * Get all regions from an atlas (including duplicates with different indices)
     */
    public static Array<TextureAtlas.AtlasRegion> getAllRegions(TextureAtlas atlas) {
        return atlas.getRegions();
    }

    /**
     * Get all region names that match a specific prefix
     * Useful for filtering, e.g., only get regions starting with "preset_"
     * Supports both underscores and hyphens (image_preset_ or image-preset-)
     */
    public static Array<String> getRegionNamesWithPrefix(TextureAtlas atlas, String prefix) {
        Array<String> filteredNames = new Array<>();

        // Normalize prefix to support both _ and - separators
        String normalizedPrefix = prefix.replace('_', '-').toLowerCase();
        String alternatePrefix = prefix.replace('-', '_').toLowerCase();

        for (TextureAtlas.AtlasRegion region : atlas.getRegions()) {
            String name = region.name.toLowerCase();
            if ((name.startsWith(normalizedPrefix) || name.startsWith(alternatePrefix))
                && !filteredNames.contains(region.name, false)) {
                filteredNames.add(region.name);
            }
        }

        return filteredNames;
    }

    /**
     * Get all region names that match a pattern
     * Useful for filtering, e.g., only get regions containing "image"
     */
    public static Array<String> getRegionNamesContaining(TextureAtlas atlas, String pattern) {
        Array<String> filteredNames = new Array<>();

        for (TextureAtlas.AtlasRegion region : atlas.getRegions()) {
            String name = region.name;
            if (name.contains(pattern) && !filteredNames.contains(name, false)) {
                filteredNames.add(name);
            }
        }

        return filteredNames;
    }

    /**
     * Print all region names in an atlas (for debugging)
     */
    public static void printAllRegionNames(TextureAtlas atlas, String atlasName) {
        Gdx.app.log(TAG, "=== Regions in " + atlasName + " ===");
        Array<String> names = getAllRegionNames(atlas);
        for (int i = 0; i < names.size; i++) {
            Gdx.app.log(TAG, "  [" + i + "] " + names.get(i));
        }
        Gdx.app.log(TAG, "Total: " + names.size + " regions");
    }

    /**
     * Convert region name to display name
     * e.g., "image_preset_bat" or "image-preset-bat" -> "Bat"
     */
    public static String regionNameToDisplayName(String regionName) {
        // Remove common prefixes (support both _ and - separators)
        String name = regionName;
        if (name.startsWith("image-preset-") || name.startsWith("image_preset_")) {
            // Remove either "image-preset-" or "image_preset_"
            int prefixLength = "image-preset-".length();
            name = name.substring(prefixLength);
        } else if (name.startsWith("preset-") || name.startsWith("preset_")) {
            int prefixLength = "preset-".length();
            name = name.substring(prefixLength);
        } else if (name.startsWith("image-") || name.startsWith("image_")) {
            int prefixLength = "image-".length();
            name = name.substring(prefixLength);
        }

        // Replace underscores and hyphens with spaces
        name = name.replace('_', ' ').replace('-', ' ');

        // Capitalize first letter of each word
        StringBuilder result = new StringBuilder();
        boolean capitalizeNext = true;

        for (char c : name.toCharArray()) {
            if (Character.isWhitespace(c)) {
                capitalizeNext = true;
                result.append(c);
            } else if (capitalizeNext) {
                result.append(Character.toUpperCase(c));
                capitalizeNext = false;
            } else {
                result.append(Character.toLowerCase(c));
            }
        }

        return result.toString();
    }
}
