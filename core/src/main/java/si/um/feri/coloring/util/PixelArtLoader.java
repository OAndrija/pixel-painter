package si.um.feri.coloring.util;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonValue;
import si.um.feri.coloring.util.PixelArtGenerator.PixelArtData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PixelArtLoader {

    private static final String TAG = PixelArtLoader.class.getSimpleName();

    /**
     * Load complete pixel art data from JSON file
     * @param fileName Path to the JSON file
     * @return PixelArtData object or null if loading fails
     */
    public static PixelArtData loadPixelArtData(String fileName) {
        try {
            FileHandle file = Gdx.files.local(fileName);

            if (!file.exists()) {
                Gdx.app.error(TAG, "File not found: " + fileName);
                return null;
            }

            Json json = new Json();
            PixelArtData data = json.fromJson(PixelArtData.class, file.readString());

            Gdx.app.log(TAG, "Loaded pixel art: " + fileName + " (" + data.width + "x" + data.height + ")");
            return data;

        } catch (Exception e) {
            Gdx.app.error(TAG, "Error loading pixel art data: " + e.getMessage(), e);
            return null;
        }
    }

    /**
     * Load pixel data as a 2D list (bottom-to-top for rendering)
     * @param fileName Path to the JSON file
     * @return 2D list of color indices, reversed for bottom-up rendering
     */
    public static List<List<Integer>> loadPixelData(String fileName) {
        try {
            FileHandle file = Gdx.files.local(fileName);

            if (!file.exists()) {
                Gdx.app.error(TAG, "File not found: " + fileName);
                return null;
            }

            Json json = new Json();
            JsonValue root = json.fromJson(null, file);

            JsonValue pixelData = root.get("pixelData");
            List<List<Integer>> reversedPixelData = new ArrayList<>();

            // Loop through rows from bottom to top (for OpenGL coordinate system)
            for (int row = pixelData.size - 1; row >= 0; row--) {
                JsonValue rowData = pixelData.get(row);
                List<Integer> rowList = new ArrayList<>();
                for (JsonValue cell : rowData) {
                    rowList.add(cell.asInt());
                }
                reversedPixelData.add(rowList);
            }

            Gdx.app.log(TAG, "Loaded pixel data: " + fileName + " (" + pixelData.size + " rows)");
            return reversedPixelData;

        } catch (Exception e) {
            Gdx.app.error(TAG, "Error loading pixel data: " + e.getMessage(), e);
            return null;
        }
    }

    /**
     * Load pixel data as 2D array (top-to-bottom)
     * @param fileName Path to the JSON file
     * @return 2D array of color indices
     */
    public static int[][] loadPixelDataArray(String fileName) {
        try {
            PixelArtData data = loadPixelArtData(fileName);
            if (data == null) return null;

            return data.pixelData;

        } catch (Exception e) {
            Gdx.app.error(TAG, "Error loading pixel data array: " + e.getMessage(), e);
            return null;
        }
    }

    /**
     * Load the palette map (color string -> index)
     * @param fileName Path to the JSON file
     * @return Map of color strings to indices
     */
    public static Map<String, Integer> loadPaletteMap(String fileName) {
        try {
            FileHandle file = Gdx.files.local(fileName);

            if (!file.exists()) {
                Gdx.app.error(TAG, "File not found: " + fileName);
                return null;
            }

            // First try to load using PixelArtData class
            Json json = new Json();
            json.setIgnoreUnknownFields(true);
            PixelArtData data = json.fromJson(PixelArtData.class, file.readString());

            if (data != null && data.paletteMap != null) {
                Gdx.app.log(TAG, "Loaded palette map: " + fileName + " (" + data.paletteMap.size() + " colors)");
                return data.paletteMap;
            }

            // Fallback to manual parsing
            JsonValue root = json.fromJson(null, file);
            JsonValue paletteMapValue = root.get("paletteMap");

            if (paletteMapValue == null) {
                Gdx.app.error(TAG, "paletteMap not found in JSON");
                return null;
            }

            Map<String, Integer> palette = new HashMap<>();

            // Iterate through the palette map
            for (JsonValue entry = paletteMapValue.child; entry != null; entry = entry.next) {
                String key = entry.name;
                int value = entry.asInt();
                palette.put(key, value);
            }

            Gdx.app.log(TAG, "Loaded palette map (fallback): " + fileName + " (" + palette.size() + " colors)");
            return palette;

        } catch (Exception e) {
            Gdx.app.error(TAG, "Error loading palette map: " + e.getMessage(), e);
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Convert palette map to array of Color objects
     * Indices in the returned array correspond to the palette indices (1-based)
     * Index 0 will be null since palette indices start at 1
     *
     * @param fileName Path to the JSON file
     * @return Array of Color objects, index 0 is null, actual colors start at index 1
     */
    public static Color[] loadPaletteColors(String fileName) {
        try {
            Map<String, Integer> paletteMap = loadPaletteMap(fileName);
            if (paletteMap == null) return null;

            // Find the maximum index to size the array
            int maxIndex = 0;
            for (int index : paletteMap.values()) {
                if (index > maxIndex) maxIndex = index;
            }

            // Create array with size maxIndex + 1 (index 0 will be null)
            Color[] colors = new Color[maxIndex + 1];

            // Parse each color string and add to array
            for (Map.Entry<String, Integer> entry : paletteMap.entrySet()) {
                String colorStr = entry.getKey();
                int index = entry.getValue();

                // Parse "[R, G, B]" format
                colorStr = colorStr.replace("[", "").replace("]", "").trim();
                String[] rgb = colorStr.split(",");

                if (rgb.length == 3) {
                    int r = Integer.parseInt(rgb[0].trim());
                    int g = Integer.parseInt(rgb[1].trim());
                    int b = Integer.parseInt(rgb[2].trim());

                    colors[index] = new Color(r / 255f, g / 255f, b / 255f, 1f);
                }
            }

            Gdx.app.log(TAG, "Converted palette to " + maxIndex + " colors");
            return colors;

        } catch (Exception e) {
            Gdx.app.error(TAG, "Error loading palette colors: " + e.getMessage(), e);
            return null;
        }
    }

    /**
     * Get a specific color from the palette by index
     * @param fileName Path to the JSON file
     * @param index Color index (1-based)
     * @return Color object or null if not found
     */
    public static Color getColorByIndex(String fileName, int index) {
        Color[] colors = loadPaletteColors(fileName);
        if (colors == null || index < 1 || index >= colors.length) {
            return null;
        }
        return colors[index];
    }

    /**
     * Get dimensions of the pixel art
     * @param fileName Path to the JSON file
     * @return int array [width, height] or null if loading fails
     */
    public static int[] getDimensions(String fileName) {
        try {
            PixelArtData data = loadPixelArtData(fileName);
            if (data == null) return null;

            return new int[]{data.width, data.height};

        } catch (Exception e) {
            Gdx.app.error(TAG, "Error getting dimensions: " + e.getMessage(), e);
            return null;
        }
    }

    /**
     * Print palette information for debugging
     * @param fileName Path to the JSON file
     */
    public static void printPaletteInfo(String fileName) {
        Map<String, Integer> palette = loadPaletteMap(fileName);
        if (palette == null) return;

        Gdx.app.log(TAG, "=== Palette Info for " + fileName + " ===");
        Gdx.app.log(TAG, "Total colors: " + palette.size());

        for (Map.Entry<String, Integer> entry : palette.entrySet()) {
            Gdx.app.log(TAG, "  Index " + entry.getValue() + ": " + entry.getKey());
        }
    }
}
