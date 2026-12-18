package si.um.feri.coloring.common;

import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.audio.Sound;

import si.um.feri.coloring.assets.AssetDescriptors;

/**
 * Plays the game's sound effects, if sounds are turned on in the settings.
 */
public class Sounds {

    private static Sound tap;
    private static Sound complete;
    private static Sound levelUp;

    private Sounds() {
    }

    public static void load(AssetManager assetManager) {
        tap = assetManager.get(AssetDescriptors.SOUND_TAP);
        complete = assetManager.get(AssetDescriptors.SOUND_COMPLETE);
        levelUp = assetManager.get(AssetDescriptors.SOUND_LEVEL_UP);
    }

    public static void tap() {
        play(tap, 1f, 1f);
    }

    public static void complete() {
        play(complete, 1f, 1f);
    }

    public static void levelUp() {
        play(levelUp, 1f, 1f);
    }

    private static void play(Sound sound, float volume, float pitch) {
        if (sound != null && GameSettings.isSound()) {
            sound.play(volume, pitch, 0f);
        }
    }
}
