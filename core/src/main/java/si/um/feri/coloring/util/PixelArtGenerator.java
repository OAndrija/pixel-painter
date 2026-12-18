package si.um.feri.coloring.util;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonWriter;
import java.util.*;

public class PixelArtGenerator {

    private static final String TAG = PixelArtGenerator.class.getSimpleName();

    public static class PixelArtData {
        public int[][] pixelData;
        public Map<String, Integer> paletteMap;
        public int width;
        public int height;

        public PixelArtData() {}
    }

    /**
     * Process a Pixmap into pixel art format and save as JSON
     * @param pixmap Input Pixmap (will not be disposed by this method)
     * @param outputPath Path to output JSON file
     * @param numColors Number of colors to reduce to
     * @param pixelSize Size of the pixelated output (width and height)
     */
    public static void processImage(Pixmap pixmap, String outputPath, int numColors, int pixelSize) {
        try {
            Gdx.app.log(TAG, "Starting pixelation: " + pixelSize + "x" + pixelSize + " with " + numColors + " colors");

            // Resize to pixel_size x pixel_size
            Pixmap smallPixmap = resizePixmap(pixmap, pixelSize, pixelSize);

            // Extract colors and perform k-means clustering
            List<int[]> colors = extractColors(smallPixmap);
            Gdx.app.log(TAG, "Extracted " + colors.size() + " pixels");

            List<int[]> palette = kMeansClustering(colors, numColors);
            Gdx.app.log(TAG, "Generated palette with " + palette.size() + " colors");

            // Map each pixel to nearest palette color
            int[][] pixelData = new int[pixelSize][pixelSize];
            Map<String, Integer> paletteMap = new HashMap<>();

            // Simple pictures can have fewer colors than asked for, then k-means returns the same color
            // more than once. Every color gets a number only once, so the numbers stay 1, 2, 3, ...
            int nextNumber = 1;
            for (int[] color : palette) {
                String key = String.format("[%d, %d, %d]", color[0], color[1], color[2]);
                if (!paletteMap.containsKey(key)) {
                    paletteMap.put(key, nextNumber);
                    nextNumber++;
                }
            }

            for (int y = 0; y < pixelSize; y++) {
                for (int x = 0; x < pixelSize; x++) {
                    int pixel = smallPixmap.getPixel(x, y);

                    // Transparent pixels are background: 0 means "nothing to paint here"
                    if (isTransparent(pixel)) {
                        pixelData[y][x] = 0;
                        continue;
                    }

                    int r = (pixel >> 24) & 0xFF;
                    int g = (pixel >> 16) & 0xFF;
                    int b = (pixel >> 8) & 0xFF;

                    int[] nearestColor = findNearestColor(new int[]{r, g, b}, palette);
                    String key = String.format("[%d, %d, %d]", nearestColor[0], nearestColor[1], nearestColor[2]);
                    pixelData[y][x] = paletteMap.get(key);
                }
            }

            // Save to JSON
            PixelArtData data = new PixelArtData();
            data.pixelData = pixelData;
            data.paletteMap = paletteMap;
            data.width = pixelSize;
            data.height = pixelSize;

            saveToJson(outputPath, data);

            smallPixmap.dispose();

            Gdx.app.log(TAG, "Processing complete. Data saved to " + outputPath);

        } catch (Exception e) {
            Gdx.app.error(TAG, "Error processing image: " + e.getMessage(), e);
            throw new RuntimeException("Failed to process image", e);
        }
    }

    /**
     * Process an image file into pixel art format and save as JSON
     * @param imagePath Path to input image file
     * @param outputPath Path to output JSON file
     * @param numColors Number of colors to reduce to
     * @param pixelSize Size of the pixelated output (width and height)
     */
    public static void processImageFile(String imagePath, String outputPath, int numColors, int pixelSize) {
        FileHandle imageFile = Gdx.files.internal(imagePath);
        Pixmap pixmap = new Pixmap(imageFile);

        try {
            processImage(pixmap, outputPath, numColors, pixelSize);
        } finally {
            pixmap.dispose();
        }
    }

    /**
     * Makes the image smaller by averaging every block of source pixels into one pixel.
     * Averaging keeps thin details and smooth edges better than picking single pixels.
     * Colors are weighted by alpha, so transparent pixels don't darken the edges.
     */
    private static Pixmap resizePixmap(Pixmap original, int newWidth, int newHeight) {
        Pixmap resized = new Pixmap(newWidth, newHeight, Pixmap.Format.RGBA8888);
        resized.setBlending(Pixmap.Blending.None);

        float xRatio = (float) original.getWidth() / newWidth;
        float yRatio = (float) original.getHeight() / newHeight;

        for (int y = 0; y < newHeight; y++) {
            for (int x = 0; x < newWidth; x++) {
                int startX = (int) (x * xRatio);
                int startY = (int) (y * yRatio);
                int endX = Math.max(startX + 1, Math.min(original.getWidth(), (int) ((x + 1) * xRatio)));
                int endY = Math.max(startY + 1, Math.min(original.getHeight(), (int) ((y + 1) * yRatio)));

                float red = 0;
                float green = 0;
                float blue = 0;
                float alpha = 0;
                int count = 0;

                for (int sy = startY; sy < endY; sy++) {
                    for (int sx = startX; sx < endX; sx++) {
                        int pixel = original.getPixel(sx, sy);
                        float a = (pixel & 0xFF) / 255f;
                        red += ((pixel >> 24) & 0xFF) * a;
                        green += ((pixel >> 16) & 0xFF) * a;
                        blue += ((pixel >> 8) & 0xFF) * a;
                        alpha += a;
                        count++;
                    }
                }

                int r = 0;
                int g = 0;
                int b = 0;
                if (alpha > 0) {
                    r = Math.round(red / alpha);
                    g = Math.round(green / alpha);
                    b = Math.round(blue / alpha);
                }
                int a = Math.round(alpha / count * 255);
                resized.drawPixel(x, y, (r << 24) | (g << 16) | (b << 8) | a);
            }
        }

        return resized;
    }

    /** A pixel that is mostly see-through counts as background. */
    private static boolean isTransparent(int pixel) {
        return (pixel & 0xFF) < 128;
    }

    /**
     * Extract all colors from a Pixmap
     */
    private static List<int[]> extractColors(Pixmap pixmap) {
        List<int[]> colors = new ArrayList<>();

        for (int y = 0; y < pixmap.getHeight(); y++) {
            for (int x = 0; x < pixmap.getWidth(); x++) {
                int pixel = pixmap.getPixel(x, y);
                if (isTransparent(pixel)) {
                    continue; // the background doesn't get a color in the palette
                }
                int r = (pixel >> 24) & 0xFF;
                int g = (pixel >> 16) & 0xFF;
                int b = (pixel >> 8) & 0xFF;
                colors.add(new int[]{r, g, b});
            }
        }

        return colors;
    }

    /**
     * K-Means clustering algorithm to reduce colors
     */
    private static List<int[]> kMeansClustering(List<int[]> colors, int k) {
        Random random = new Random(42);
        List<int[]> centroids = new ArrayList<>();

        // Initialize centroids randomly from existing colors
        List<int[]> shuffled = new ArrayList<>(colors);
        Collections.shuffle(shuffled, random);
        for (int i = 0; i < k && i < shuffled.size(); i++) {
            centroids.add(shuffled.get(i).clone());
        }

        // Run k-means for max 100 iterations
        for (int iter = 0; iter < 100; iter++) {
            List<List<int[]>> clusters = new ArrayList<>();
            for (int i = 0; i < k; i++) {
                clusters.add(new ArrayList<>());
            }

            // Assign each color to nearest centroid
            for (int[] color : colors) {
                int nearest = findNearestCentroidIndex(color, centroids);
                clusters.get(nearest).add(color);
            }

            // Update centroids
            boolean changed = false;
            for (int i = 0; i < k; i++) {
                if (clusters.get(i).isEmpty()) continue;

                int[] newCentroid = calculateMean(clusters.get(i));
                if (!Arrays.equals(centroids.get(i), newCentroid)) {
                    centroids.set(i, newCentroid);
                    changed = true;
                }
            }

            if (!changed) break;
        }

        return centroids;
    }

    /**
     * Find the nearest centroid index for a color
     */
    private static int findNearestCentroidIndex(int[] color, List<int[]> centroids) {
        int nearest = 0;
        double minDist = Double.MAX_VALUE;

        for (int i = 0; i < centroids.size(); i++) {
            double dist = colorDistance(color, centroids.get(i));
            if (dist < minDist) {
                minDist = dist;
                nearest = i;
            }
        }

        return nearest;
    }

    /**
     * Find the nearest color from palette
     */
    private static int[] findNearestColor(int[] color, List<int[]> palette) {
        int[] nearest = palette.get(0);
        double minDist = Double.MAX_VALUE;

        for (int[] paletteColor : palette) {
            double dist = colorDistance(color, paletteColor);
            if (dist < minDist) {
                minDist = dist;
                nearest = paletteColor;
            }
        }

        return nearest;
    }

    /**
     * Calculate Euclidean distance between two colors
     */
    private static double colorDistance(int[] c1, int[] c2) {
        int dr = c1[0] - c2[0];
        int dg = c1[1] - c2[1];
        int db = c1[2] - c2[2];
        return Math.sqrt(dr * dr + dg * dg + db * db);
    }

    /**
     * Calculate mean color from a list of colors
     */
    private static int[] calculateMean(List<int[]> colors) {
        long sumR = 0, sumG = 0, sumB = 0;

        for (int[] color : colors) {
            sumR += color[0];
            sumG += color[1];
            sumB += color[2];
        }

        int size = colors.size();
        return new int[]{
            (int) (sumR / size),
            (int) (sumG / size),
            (int) (sumB / size)
        };
    }

    /**
     * Save pixel art data to JSON file
     */
    private static void saveToJson(String outputPath, PixelArtData data) {
        try {
            Json json = new Json();
            json.setOutputType(JsonWriter.OutputType.json);
            json.setUsePrototypes(false);

            FileHandle file = Gdx.files.local(outputPath);
            String jsonString = json.prettyPrint(data);
            file.writeString(jsonString, false);

            Gdx.app.log(TAG, "JSON saved to: " + file.file().getAbsolutePath());

            // Log a sample of what was saved for debugging
            Gdx.app.log(TAG, "Sample JSON: " + jsonString.substring(0, Math.min(200, jsonString.length())) + "...");

        } catch (Exception e) {
            Gdx.app.error(TAG, "Error saving JSON: " + e.getMessage(), e);
            throw new RuntimeException("Failed to save JSON", e);
        }
    }

    /**
     * Load pixel art data from JSON file
     */
    public static PixelArtData loadFromJson(String inputPath) {
        try {
            Json json = new Json();
            FileHandle file = Gdx.files.internal(inputPath);
            PixelArtData data = json.fromJson(PixelArtData.class, file.readString());
            Gdx.app.log(TAG, "JSON loaded from: " + inputPath);
            return data;
        } catch (Exception e) {
            Gdx.app.error(TAG, "Error loading JSON: " + e.getMessage(), e);
            throw new RuntimeException("Failed to load JSON", e);
        }
    }
}
