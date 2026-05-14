package com.citydefense.game;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class WaveManager {

    private static class SpawnEntry {
        EnemyType type;
        float     delay;
        SpawnEntry(EnemyType t, float d) { type = t; delay = d; }
    }

    public int     currentWave      = 0;
    public int     totalWaves;
    public boolean waveActive       = false;
    public boolean allWavesComplete = false;
    public int     totalEnemies     = 0;  // total enemies in current wave

    private final LevelConfig  config;
    private final int          level;
    private final float[][]    waypoints;

    private List<SpawnEntry> queue    = new ArrayList<>();
    private int              spawnIdx = 0;
    private float            elapsed  = 0f;

    public WaveManager(float[][] waypoints, LevelConfig config, int level) {
        this.waypoints   = waypoints;
        this.config      = config;
        this.level       = level;
        this.totalWaves  = config.totalWaves;
    }

    /** Returns true when a wave just ended but more waves remain. */
    public boolean isBetweenWaves() {
        return !waveActive && !allWavesComplete && currentWave > 0;
    }

    public void startNextWave() {
        currentWave++;
        queue        = buildWave(currentWave);
        totalEnemies = queue.size();
        spawnIdx     = 0;
        elapsed      = 0f;
        waveActive   = true;
    }

    /** Returns a newly spawned Enemy this frame, or null. */
    public Enemy update(float delta, List<Enemy> activeEnemies) {
        if (!waveActive) return null;

        Enemy spawned = null;
        if (spawnIdx < queue.size()) {
            elapsed += delta;
            if (elapsed >= queue.get(spawnIdx).delay) {
                spawned = new Enemy(queue.get(spawnIdx).type, waypoints);
                spawnIdx++;
            }
        } else {
            boolean anyAlive = false;
            for (Enemy e : activeEnemies) if (!e.dead) { anyAlive = true; break; }
            if (!anyAlive) {
                waveActive = false;
                if (currentWave >= totalWaves) allWavesComplete = true;
            }
        }
        return spawned;
    }

    /**
     * Builds a single wave's spawn list.
     * Wave 1 spawns 25% of peak counts; final wave spawns 100%.
     */
    private List<SpawnEntry> buildWave(int waveNum) {
        float scale = totalWaves <= 1 ? 1f
                : 0.25f + 0.75f * (waveNum - 1f) / (totalWaves - 1f);

        List<SpawnEntry> q   = new ArrayList<>();
        float            gap = config.spawnGap;
        float            t   = 0f;

        EnemyType[] types = EnemyType.values();
        for (int i = 0; i < types.length && i < config.peakCounts.length; i++) {
            int peak  = config.peakCounts[i];
            int count = (peak == 0) ? 0 : Math.max(1, Math.round(peak * scale));
            float mult = gapMultiplier(types[i]);
            for (int k = 0; k < count; k++) {
                q.add(new SpawnEntry(types[i], t));
                t += gap * mult;
            }
        }
        return q;
    }

    private float gapMultiplier(EnemyType type) {
        switch (type) {
            case K9_UNIT:        return 0.55f;
            case MOTORCYCLE_COP: return 0.50f;
            case BIKER_GANG:     return 0.85f;
            case SWAT_OFFICER:   return 1.20f;
            case ELITE_SWAT:     return 1.40f;
            case SHERIFF_SUV:    return 1.50f;
            case RIOT_OFFICER:   return 1.80f;
            case FBI_AGENT:      return 1.20f;
            case UNDERCOVER_COP: return 1.30f;
            case SWAT_SNIPER:    return 2.00f;
            case NATIONAL_GUARD: return 1.80f;
            case ARMORED_VAN:    return 3.00f;
            case MILITARY_HUMVEE:return 3.50f;
            default:             return 1.00f;
        }
    }

    /** Returns which building types are unlocked at this level. */
    public Set<BuildingType> getUnlocked() {
        Set<BuildingType> u = new HashSet<>();
        // Always available from level 1
        u.add(BuildingType.CORNER_BOYS);
        u.add(BuildingType.STASH_HOUSE);
        u.add(BuildingType.TRAP_HOUSE);
        if (level >= 2)  { u.add(BuildingType.MOLOTOV_CREW); u.add(BuildingType.PIPE_BOMB); }
        if (level >= 3)  { u.add(BuildingType.DRUG_LAB);     u.add(BuildingType.SAFEHOUSE); }
        if (level >= 4)  { u.add(BuildingType.MONEY_LAUNDERER); u.add(BuildingType.FRONT_OPERATION); }
        if (level >= 5)  u.add(BuildingType.LOOKOUT_TOWER);
        if (level >= 6)  u.add(BuildingType.GANG_HQ);
        if (level >= 14) u.add(BuildingType.ARTILLERY);
        return u;
    }
}
