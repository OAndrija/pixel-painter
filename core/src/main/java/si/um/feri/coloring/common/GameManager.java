package si.um.feri.coloring.common;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Json;

import java.util.HashMap;
import java.util.Map;

public class GameManager {

    public static final GameManager INSTANCE = new GameManager();

    private static final String SAVE_FILE = "progress.json";

    private int pixelsColored;
    private int timeSpentColoring;
    private int imagesCompleted;
    private int customImagesCompleted;

    private GameManager() {
        loadProgress();
    }

    public int getPixelsColored() {
        return pixelsColored;
    }
    public void setPixelsColored(int pixelsColored) { this.pixelsColored = pixelsColored; }
    public void incrementPixelsColored() {
        pixelsColored++;
    }
    public void decrementPixelsColored() {
        pixelsColored--;
    }

    public int getTimeSpentColoring() { return timeSpentColoring; }
    public void setTimeSpentColoring(int timeSpentColoring) { this.timeSpentColoring = timeSpentColoring; }
    public void  incrementTimeSpentColoring() { timeSpentColoring++; }
    public void decrementTimeSpentColoring() { timeSpentColoring--; }


    public int getImagesCompleted() { return imagesCompleted; };
    public void setImagesCompleted(int imagesCompleted) { this.imagesCompleted = imagesCompleted; }
    public void incrementImagesCompleted() { imagesCompleted++; }
    public void decrementImagesCompleted() { imagesCompleted--; }

    public int getCustomImagesCompleted() { return customImagesCompleted; }
    public void setCustomImagesCompleted(int  customImagesCompleted) { this.customImagesCompleted = customImagesCompleted; }
    public void incrementCustomImagesCompleted() {
        customImagesCompleted++;
    }
    public void decrementCustomImagesCompleted() { customImagesCompleted--; }

    public void reloadProgress() {
        loadProgress();
    }

    public void saveProgress() {
        Map<String, Integer> progress = new HashMap<>();
        progress.put("pixelsColored", pixelsColored);
        progress.put("imagesCompleted", imagesCompleted);
        progress.put("customImagesCompleted", customImagesCompleted);
        progress.put("timeSpentColoring", timeSpentColoring);

        Json json = new Json();
        FileHandle file = Gdx.files.local(SAVE_FILE);
        file.writeString(json.prettyPrint(progress), false);
    }

    private void loadProgress() {
        FileHandle file = Gdx.files.local(SAVE_FILE);
        if (file.exists()) {
            Json json = new Json();
            Map<String, Integer> progress = json.fromJson(HashMap.class, file.readString());
            this.pixelsColored = progress.getOrDefault("pixelsColored", 0);
            this.customImagesCompleted = progress.getOrDefault("customImagesCompleted", 0);
            this.imagesCompleted = progress.getOrDefault("imagesCompleted", 0);
            this.timeSpentColoring = progress.getOrDefault("timeSpentColoring", 0);
        } else {
            this.pixelsColored = 0;
            this.customImagesCompleted = 0;
            this.imagesCompleted = 0;
            this.timeSpentColoring = 0;
        }
    }
}
