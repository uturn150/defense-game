package com.citydefense.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import java.util.HashMap;
import java.util.Map;

public class TextureManager {

    private final Map<String, Texture> buildings = new HashMap<>();
    private final Map<String, Texture> enemies   = new HashMap<>();

    public void load() {
        for (BuildingType bt : BuildingType.values())
            tryLoad(buildings, "images/buildings/" + bt.textureKey + ".png", bt.textureKey);
        for (EnemyType et : EnemyType.values())
            tryLoad(enemies, "images/enemies/" + et.textureKey + ".png", et.textureKey);
    }

    private void tryLoad(Map<String, Texture> map, String path, String key) {
        try {
            FileHandle fh = Gdx.files.internal(path);
            if (fh.exists()) {
                Texture t = new Texture(fh);
                t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
                map.put(key, t);
            }
        } catch (Exception ignored) {}
    }

    /** Returns texture for a building, or null if not loaded. */
    public Texture getBuilding(String key) { return buildings.get(key); }

    /** Returns texture for an enemy, or null if not loaded. */
    public Texture getEnemy(String key) { return enemies.get(key); }

    public void dispose() {
        buildings.values().forEach(Texture::dispose);
        enemies.values().forEach(Texture::dispose);
    }
}
