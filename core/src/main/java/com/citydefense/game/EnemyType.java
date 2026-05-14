package com.citydefense.game;

import com.badlogic.gdx.graphics.Color;

public enum EnemyType {
    //                       displayName        color                               hp    spd  rew  size  atk  atkInterval  texKey
    PATROL_COP   ("Patrol Cop",   new Color(0.25f, 0.45f, 0.80f, 1f),  160,  90f,  7, 16f,  9,  2.0f, "patrol_cop"),
    SHERIFF_SUV  ("Sheriff SUV",  new Color(0.85f, 0.72f, 0.10f, 1f),  440,  55f, 14, 22f, 20,  1.4f, "sheriff_suv"),
    SWAT_OFFICER ("SWAT",         new Color(0.15f, 0.20f, 0.55f, 1f),  360,  65f, 13, 18f, 18,  1.8f, "swat_officer"),
    RIOT_OFFICER ("Riot Officer", new Color(0.50f, 0.50f, 0.55f, 1f),  600,  42f, 11, 20f, 26,  2.8f, "riot_officer"),
    K9_UNIT      ("K9 Unit",      new Color(0.65f, 0.48f, 0.28f, 1f),  110, 135f,  8, 13f,  5,  0.9f, "k9_unit"),
    ARMORED_VAN  ("Armored Van",  new Color(0.22f, 0.22f, 0.25f, 1f), 2000,  30f, 42, 32f, 70,  2.2f, "armored_van"),
    BIKER_GANG   ("Biker Gang",   new Color(0.65f, 0.28f, 0.10f, 1f),  280,  80f, 11, 15f, 12,  1.5f, "biker_gang"),
    ELITE_SWAT    ("Elite SWAT",    new Color(0.10f, 0.14f, 0.20f, 1f),  700,  55f, 22, 21f, 28, 1.6f, "elite_swat"),
    MOTORCYCLE_COP("Motorcycle Cop",new Color(0.30f, 0.45f, 0.75f, 1f),   90, 150f,  6, 12f,  6, 1.1f, "motorcycle_cop"),
    UNDERCOVER_COP("Undercover Cop",new Color(0.42f, 0.32f, 0.22f, 1f),  320,  80f, 15, 17f, 14, 1.8f, "undercover_cop"),
    SWAT_SNIPER   ("SWAT Sniper",   new Color(0.15f, 0.28f, 0.18f, 1f),  500,  30f, 20, 19f, 40, 3.0f, "swat_sniper"),
    FBI_AGENT     ("FBI Agent",     new Color(0.15f, 0.15f, 0.25f, 1f),  280,  88f, 22, 17f, 18, 1.7f, "fbi_agent"),
    NATIONAL_GUARD("National Guard",new Color(0.38f, 0.42f, 0.22f, 1f),  900,  48f, 25, 22f, 22, 2.2f, "national_guard"),
    MILITARY_HUMVEE("Military Humvee",new Color(0.25f,0.30f,0.15f, 1f), 3000,  25f, 55, 34f, 55, 2.5f, "military_humvee");

    public final String displayName;
    public final Color  color;
    public final int    maxHp;
    public final float  speed;
    public final int    reward;
    public final float  size;
    public final int    baseAttack;
    public final float  attackInterval; // seconds between attacks on TrapBase
    public final String textureKey;

    EnemyType(String displayName, Color color, int maxHp, float speed,
              int reward, float size, int baseAttack, float attackInterval, String textureKey) {
        this.displayName    = displayName;
        this.color          = color;
        this.maxHp          = maxHp;
        this.speed          = speed;
        this.reward         = reward;
        this.size           = size;
        this.baseAttack     = baseAttack;
        this.attackInterval = attackInterval;
        this.textureKey     = textureKey;
    }
}
