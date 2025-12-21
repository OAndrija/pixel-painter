package si.um.feri.coloring.model;

import com.badlogic.gdx.graphics.Color;
import si.um.feri.coloring.util.PixelArtGenerator.PixelArtData;

/**
 * Represents a pixel art item in the gallery
 */
public class PixelArtItem {

    private String id;
    private String displayName;
    private String fileName;
    private PixelArtData pixelArtData;
    private Color[] paletteColors;
    private boolean isCompleted;
    private boolean isLocked;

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

    // Getters and setters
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

    @Override
    public String toString() {
        return "PixelArtItem{" +
            "id='" + id + '\'' +
            ", displayName='" + displayName + '\'' +
            ", fileName='" + fileName + '\'' +
            ", isCompleted=" + isCompleted +
            ", isLocked=" + isLocked +
            ", isLoaded=" + isLoaded() +
            '}';
    }
}
