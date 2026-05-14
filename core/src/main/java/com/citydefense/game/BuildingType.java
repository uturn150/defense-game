package com.citydefense.game;

import com.badlogic.gdx.graphics.Color;

public enum BuildingType {
    //                        displayName          color                                baseRange  fireRate  dmg  cost  texFile
    CORNER_BOYS    ("Corner Boys",    new Color(0.85f, 0.80f, 0.15f, 1f),  155f, 1.40f,  18,  65, "corner_boys"),
    STASH_HOUSE    ("Stash House",    new Color(0.30f, 0.60f, 0.25f, 1f),  190f, 1.00f,  10,  50, "stash_house"),
    TRAP_HOUSE     ("Trap House",     new Color(0.55f, 0.20f, 0.65f, 1f),  240f, 0.75f,  25, 100, "trap_house"),
    MOLOTOV_CREW   ("Molotov Crew",   new Color(0.90f, 0.38f, 0.08f, 1f),  220f, 0.80f,  40, 120, "molotov_crew"),
    PIPE_BOMB      ("Pipe Bomb",      new Color(0.75f, 0.35f, 0.08f, 1f),  200f, 0.18f, 150, 110, "pipe_bomb"),
    DRUG_LAB       ("Drug Lab",       new Color(0.80f, 0.20f, 0.75f, 1f),  320f, 0.30f,  70, 200, "drug_lab"),
    SAFEHOUSE      ("Safehouse",      new Color(0.20f, 0.50f, 0.80f, 1f),  240f, 0.00f,   0,  75, "safehouse"),
    MONEY_LAUNDERER("Money Launderer",new Color(0.15f, 0.75f, 0.30f, 1f),  200f, 0.00f,   0, 125, "money_launderer"),
    FRONT_OPERATION("Front Operation",new Color(0.55f, 0.78f, 0.42f, 1f),  180f, 0.00f,   0, 160, "front_operation"),
    LOOKOUT_TOWER  ("Lookout Tower",  new Color(0.75f, 0.65f, 0.15f, 1f),  420f, 0.20f, 100, 150, "lookout_tower"),
    GANG_HQ        ("Gang HQ",        new Color(0.25f, 0.32f, 0.65f, 1f),  340f, 0.45f,  82, 200, "gang_hq"),
    ARTILLERY      ("Artillery",      new Color(0.30f, 0.32f, 0.42f, 1f),  480f, 0.10f, 250, 350, "artillery");

    // Per-level multipliers [Lv1, Lv2, Lv3]
    private static final float[] DMULT  = {1.00f, 1.50f, 2.20f};
    private static final float[] FRMULT = {1.00f, 1.30f, 1.70f};
    private static final float[] RMULT  = {1.00f, 1.20f, 1.40f};

    public final String displayName;
    public final Color  color;
    public final float  baseRange;
    public final float  baseFireRate;
    public final int    baseDamage;
    public final int    cost;
    public final String textureKey;

    BuildingType(String displayName, Color color, float baseRange, float baseFireRate,
                 int baseDamage, int cost, String textureKey) {
        this.displayName  = displayName;
        this.color        = color;
        this.baseRange    = baseRange;
        this.baseFireRate = baseFireRate;
        this.baseDamage   = baseDamage;
        this.cost         = cost;
        this.textureKey   = textureKey;
    }

    public float getRange(int lv)    { return baseRange    * RMULT [lv - 1]; }
    public float getFireRate(int lv) { return baseFireRate * FRMULT[lv - 1]; }
    public int   getDamage(int lv)   { return (int)(baseDamage * DMULT[lv - 1]); }

    public int getUpgradeCost(int currentLevel) { return cost * currentLevel; }

    public boolean isSupport()  { return this == SAFEHOUSE; }
    public boolean isEconomy()  { return this == MONEY_LAUNDERER || this == FRONT_OPERATION; }
    public boolean isAttacker() { return baseFireRate > 0; }
}
