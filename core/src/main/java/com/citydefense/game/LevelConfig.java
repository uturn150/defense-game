package com.citydefense.game;

/**
 * Per-level configuration: enemy peak counts (14 types), economy settings,
 * multi-wave count, and unique enemy path waypoints.
 *
 * peakCounts indices match EnemyType.values() ordinals:
 *   0=PATROL_COP   1=SHERIFF_SUV  2=SWAT_OFFICER   3=RIOT_OFFICER
 *   4=K9_UNIT      5=ARMORED_VAN  6=BIKER_GANG      7=ELITE_SWAT
 *   8=MOTORCYCLE_COP 9=UNDERCOVER_COP 10=SWAT_SNIPER 11=FBI_AGENT
 *  12=NATIONAL_GUARD 13=MILITARY_HUMVEE
 */
public class LevelConfig {

    public final int[]     peakCounts; // enemy counts at max-intensity wave
    public final float     spawnGap;
    public final int       clearBonus;
    public final int       startCoins;
    public final String    title;
    public final String    subtitle;
    public final int       totalWaves; // number of waves per level (10 at L1 → 18 at L20)
    public final float[][] waypoints;  // unique road path for this level

    public LevelConfig(int[] peakCounts, float spawnGap, int clearBonus, int startCoins,
                       String title, String subtitle, int totalWaves, float[][] waypoints) {
        this.peakCounts = peakCounts;
        this.spawnGap   = spawnGap;
        this.clearBonus = clearBonus;
        this.startCoins = startCoins;
        this.title      = title;
        this.subtitle   = subtitle;
        this.totalWaves = totalWaves;
        this.waypoints  = waypoints;
    }

    // ── 20 unique road paths (horizontal/vertical segments only) ─────────────
    // All paths: enter from x<0 on left, exit at x>1280 on right.
    // Complexity increases with level (more turns = longer route = fewer build spots).

    private static final float[][] WP1 = {
        {-60,500},{240,500},{240,320},{560,320},{560,120},{960,120},{960,480},{1340,480}
    };
    private static final float[][] WP2 = {
        {-60,160},{320,160},{320,480},{680,480},{680,200},{960,200},{960,480},{1340,480}
    };
    private static final float[][] WP3 = {
        {-60,480},{160,480},{160,200},{480,200},{480,480},{800,480},{800,160},{1120,160},{1120,480},{1340,480}
    };
    private static final float[][] WP4 = {
        {-60,200},{240,200},{240,520},{520,520},{520,160},{800,160},{800,480},{1100,480},{1340,480}
    };
    private static final float[][] WP5 = {
        {-60,360},{200,360},{200,120},{560,120},{560,480},{880,480},{880,240},{1120,240},{1120,480},{1340,480}
    };
    private static final float[][] WP6 = {
        {-60,480},{120,480},{120,160},{360,160},{360,480},{640,480},{640,200},{880,200},{880,480},{1340,480}
    };
    private static final float[][] WP7 = {
        {-60,200},{160,200},{160,520},{440,520},{440,160},{720,160},{720,480},
        {960,480},{960,200},{1200,200},{1200,480},{1340,480}
    };
    private static final float[][] WP8 = {
        {-60,520},{240,520},{240,200},{480,200},{480,520},{720,520},{720,160},{1000,160},{1000,480},{1340,480}
    };
    private static final float[][] WP9 = {
        {-60,160},{160,160},{160,480},{400,480},{400,200},{640,200},{640,520},
        {880,520},{880,280},{1120,280},{1120,480},{1340,480}
    };
    private static final float[][] WP10 = {
        {-60,400},{120,400},{120,120},{400,120},{400,480},{640,480},{640,240},
        {880,240},{880,520},{1080,520},{1080,480},{1340,480}
    };
    private static final float[][] WP11 = {
        {-60,240},{160,240},{160,520},{400,520},{400,160},{640,160},{640,480},
        {880,480},{880,200},{1120,200},{1120,480},{1340,480}
    };
    private static final float[][] WP12 = {
        {-60,480},{120,480},{120,160},{320,160},{320,520},{560,520},{560,240},
        {800,240},{800,480},{1040,480},{1040,160},{1200,160},{1200,480},{1340,480}
    };
    private static final float[][] WP13 = {
        {-60,200},{160,200},{160,480},{360,480},{360,160},{600,160},{600,480},
        {840,480},{840,200},{1080,200},{1080,480},{1340,480}
    };
    private static final float[][] WP14 = {
        {-60,520},{120,520},{120,200},{320,200},{320,520},{560,520},{560,160},
        {800,160},{800,480},{1000,480},{1000,200},{1160,200},{1160,480},{1340,480}
    };
    private static final float[][] WP15 = {
        {-60,360},{120,360},{120,120},{320,120},{320,480},{560,480},{560,200},
        {800,200},{800,520},{1000,520},{1000,280},{1160,280},{1160,480},{1340,480}
    };
    private static final float[][] WP16 = {
        {-60,200},{120,200},{120,480},{320,480},{320,120},{560,120},{560,480},
        {760,480},{760,200},{1000,200},{1000,520},{1160,520},{1160,480},{1340,480}
    };
    private static final float[][] WP17 = {
        {-60,520},{120,520},{120,200},{280,200},{280,520},{480,520},{480,160},
        {720,160},{720,480},{960,480},{960,200},{1120,200},{1120,480},{1340,480}
    };
    private static final float[][] WP18 = {
        {-60,200},{120,200},{120,520},{360,520},{360,160},{600,160},{600,520},
        {840,520},{840,200},{1080,200},{1080,480},{1340,480}
    };
    private static final float[][] WP19 = {
        {-60,520},{120,520},{120,160},{280,160},{280,520},{480,520},{480,200},
        {680,200},{680,520},{880,520},{880,160},{1080,160},{1080,480},{1340,480}
    };
    private static final float[][] WP20 = {
        {-60,480},{80,480},{80,160},{240,160},{240,520},{440,520},{440,200},
        {640,200},{640,520},{840,520},{840,160},{1000,160},{1000,480},{1340,480}
    };

    // ── 20 level definitions ──────────────────────────────────────────────────
    // peakCounts[14]: {PATROL_COP, SHERIFF_SUV, SWAT_OFFICER, RIOT_OFFICER,
    //                  K9_UNIT, ARMORED_VAN, BIKER_GANG, ELITE_SWAT,
    //                  MOTORCYCLE_COP, UNDERCOVER_COP, SWAT_SNIPER, FBI_AGENT,
    //                  NATIONAL_GUARD, MILITARY_HUMVEE}

    public static final LevelConfig[] LEVELS = {

        // ACT 1 — Getting Started
        new LevelConfig(
            new int[]{ 8, 0, 0, 0, 0, 0, 0, 0,  0, 0, 0, 0, 0, 0},
            1.50f,  75, 300, "First Spot",        "Just one place. Keep it quiet.",      10, WP1),

        new LevelConfig(
            new int[]{10, 0, 0, 0, 4, 0, 0, 0,  3, 0, 0, 0, 0, 0},
            1.40f,  85, 300, "Neighbors Talk",    "Too much noise. Keep it controlled.", 10, WP2),

        new LevelConfig(
            new int[]{12, 3, 0, 0, 5, 0, 0, 0,  4, 2, 0, 0, 0, 0},
            1.35f,  95, 300, "Late Night Traffic","More movement. Stay low.",            10, WP3),

        new LevelConfig(
            new int[]{14, 4, 2, 0, 6, 0, 0, 0,  5, 3, 0, 0, 0, 0},
            1.28f, 110, 320, "First Heat",        "They're watching now.",               11, WP4),

        new LevelConfig(
            new int[]{16, 5, 3, 0, 7, 1, 0, 0,  6, 4, 0, 0, 0, 0},
            1.20f, 130, 320, "Marked",            "You're on the radar.",                11, WP5),

        // ACT 2 — Expansion
        new LevelConfig(
            new int[]{18, 6, 4, 2, 8, 0, 5, 0,  7, 4, 0, 3, 0, 0},
            1.12f, 145, 330, "New Territory",     "Time to spread out.",                 12, WP6),

        new LevelConfig(
            new int[]{20, 7, 5, 3, 9, 1, 7, 0,  8, 5, 0, 4, 0, 0},
            1.05f, 160, 330, "Increased Patrols", "They doubled back.",                  12, WP7),

        new LevelConfig(
            new int[]{22, 8, 6, 4,10, 1, 8, 0,  9, 6, 2, 5, 0, 0},
            1.00f, 175, 340, "Street Pressure",   "They're testing your defenses.",      13, WP8),

        new LevelConfig(
            new int[]{24, 9, 7, 5,11, 2, 9, 0, 10, 7, 3, 5, 0, 0},
            0.95f, 190, 350, "Surveillance",      "They're watching everything.",         13, WP9),

        new LevelConfig(
            new int[]{26,10, 8, 6,12, 2,10, 0, 11, 8, 4, 6, 0, 0},
            0.90f, 250, 350, "First Raid",        "They're not playing anymore.",         14, WP10),

        // ACT 3 — Crackdown
        new LevelConfig(
            new int[]{28,11, 9, 7,13, 2,10, 3, 12, 9, 5, 7, 2, 0},
            0.87f, 200, 370, "Task Force",        "Special units deployed.",              14, WP11),

        new LevelConfig(
            new int[]{28,12,10, 8,13, 3,11, 4, 12,10, 6, 8, 3, 0},
            0.84f, 215, 380, "Tightening Net",    "They're closing in.",                 15, WP12),

        new LevelConfig(
            new int[]{30,12,11, 9,14, 3,12, 5, 13,10, 7, 9, 4, 0},
            0.81f, 230, 390, "Cut Off Routes",    "They're blocking movement.",           15, WP13),

        new LevelConfig(
            new int[]{30,13,12,10,14, 3,12, 6, 13,11, 8, 9, 5, 0},
            0.78f, 245, 400, "Heavy Presence",    "You pushed too far.",                  15, WP14),

        new LevelConfig(
            new int[]{32,14,12,11,15, 4,13, 7, 14,12, 9,10, 6, 0},
            0.75f, 265, 410, "Major Operation",   "Full operation underway.",             16, WP15),

        // ACT 4 — All-Out War
        new LevelConfig(
            new int[]{34,14,13,12,16, 4,13, 8, 14,13,10,11, 8, 2},
            0.72f, 280, 420, "No More Warnings",  "This is it.",                         16, WP16),

        new LevelConfig(
            new int[]{36,15,14,12,17, 4,14, 9, 15,14,11,12, 9, 3},
            0.70f, 300, 430, "Armored Response",  "They brought everything.",             17, WP17),

        new LevelConfig(
            new int[]{38,16,14,13,18, 5,15,10, 16,14,12,12,10, 4},
            0.67f, 320, 440, "City Lockdown",     "Nowhere to run.",                     17, WP18),

        new LevelConfig(
            new int[]{40,16,15,14,19, 5,15,11, 17,15,12,13,11, 5},
            0.64f, 350, 450, "Final Push",        "They're going all in.",                17, WP19),

        new LevelConfig(
            new int[]{45,18,16,15,20, 6,16,12, 18,16,13,14,12, 6},
            0.58f, 600, 450, "Last Stand",        "Hold your ground.",                   18, WP20),
    };
}
