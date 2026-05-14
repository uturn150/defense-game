package com.citydefense.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

public class LevelProgress {

    private static final String PREF  = "CityDefense";
    private static final String FIELD = "highestUnlocked";

    public static int getHighestUnlocked() {
        return prefs().getInteger(FIELD, 1);
    }

    public static boolean isUnlocked(int level) {
        return level <= getHighestUnlocked();
    }

    public static void markComplete(int level) {
        int current = getHighestUnlocked();
        if (level >= current && level < 20) {
            Preferences p = prefs();
            p.putInteger(FIELD, level + 1);
            p.flush();
        }
    }

    public static void resetProgress() {
        Preferences p = prefs();
        p.putInteger(FIELD, 1);
        p.flush();
    }

    private static Preferences prefs() {
        return Gdx.app.getPreferences(PREF);
    }
}
