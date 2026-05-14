package com.citydefense.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import java.util.List;
import java.util.Random;

public class Building {

    public static final int   MAX_LEVEL       = 3;
    public static final float CELL            = GameScreen.CELL;
    private static final float INCOME_INTERVAL = 5f;
    private static final int[] INCOME_AMOUNT   = {20, 35, 55};
    private static final Random RNG = new Random();

    // ── Smoke particle: [xOffset, yAboveRoof, life, maxLife] ──────────────────
    private static final int SMOKE_MAX = 5;
    private final float[][] smoke = new float[SMOKE_MAX][4];

    public BuildingType type;
    public int          col, row;
    public int          level            = 1;
    public float        fireCooldown     = 0f;
    public boolean      safehouseBoosted = false;
    public float        incomeTimer      = 0f;

    // Animation state
    private float flashTimer    = 0f;   // muzzle-flash / hit flash
    private float time          = 0f;   // global time for sin-based effects
    private float windowFlicker = 0.85f;
    private float flickerTimer  = 0f;
    private float smokeSpawnT   = 0f;
    private float bounceScale   = 1f;   // slight scale pop on income
    private float bounceTimer   = 0f;

    public Building(BuildingType type, int col, int row) {
        this.type = type;
        this.col  = col;
        this.row  = row;
    }

    // ── Stats ──────────────────────────────────────────────────────────────────

    public float getCX() { return col * CELL + CELL * 0.5f; }
    public float getCY() { return row * CELL + CELL * 0.5f; }

    public float getEffectiveRange()    { return type.getRange(level); }
    public float getEffectiveFireRate() {
        float r = type.getFireRate(level);
        if (safehouseBoosted && type != BuildingType.SAFEHOUSE) r *= 1.4f;
        return r;
    }
    public int   getEffectiveDamage()   { return type.getDamage(level); }

    public boolean canFire()    { return type.baseFireRate > 0 && fireCooldown <= 0; }
    public boolean canUpgrade() { return level < MAX_LEVEL; }
    public int     getUpgradeCost() { return type.getUpgradeCost(level); }
    public int     getSellValue()   { return type.cost / 2 + (level - 1) * type.cost / 2; }

    public void upgrade() {
        if (canUpgrade()) { level++; fireCooldown = 0; bounceTimer = 0.25f; }
    }

    public void resetCooldown() { fireCooldown = 1f / getEffectiveFireRate(); }

    /** Called externally to trigger an income pop animation. */
    public void triggerIncomePop() { bounceTimer = 0.22f; }

    // ── Logic ─────────────────────────────────────────────────────────────────

    public void update(float delta) {
        time         += delta;
        fireCooldown  = Math.max(0, fireCooldown - delta);
        flashTimer    = Math.max(0, flashTimer   - delta);

        // Window flicker (updates ~12 times/sec)
        flickerTimer += delta;
        if (flickerTimer > 0.085f) {
            flickerTimer = 0f;
            windowFlicker = 0.72f + RNG.nextFloat() * 0.28f;
            if (RNG.nextFloat() < 0.06f) windowFlicker = 0.15f; // occasional dim
        }

        // Bounce pop (income / upgrade)
        if (bounceTimer > 0) {
            bounceTimer -= delta;
            bounceScale = 1f + (float)Math.sin(bounceTimer * Math.PI / 0.25f) * 0.10f;
        } else {
            bounceScale = 1f;
        }

        // Money Launderer passive income
        if (type.isEconomy()) incomeTimer += delta;

        // Drug Lab smoke particles
        if (type == BuildingType.DRUG_LAB) {
            smokeSpawnT -= delta;
            if (smokeSpawnT <= 0) {
                smokeSpawnT = 0.35f + RNG.nextFloat() * 0.30f;
                for (float[] p : smoke) {
                    if (p[2] <= 0) {
                        p[0] = RNG.nextFloat() * 14f - 7f;
                        p[1] = 0f;
                        p[3] = 1.4f + RNG.nextFloat() * 0.8f;
                        p[2] = p[3];
                        break;
                    }
                }
            }
            for (float[] p : smoke) {
                if (p[2] > 0) {
                    p[1] += delta * 24f;
                    p[0] += (float)Math.sin(time * 2.8f + p[1] * 0.1f) * delta * 6f;
                    p[2] -= delta;
                }
            }
        }
    }

    /** Returns passive income if ready, 0 otherwise. Resets timer internally. */
    public int drainIncome() {
        if (!type.isEconomy() || incomeTimer < INCOME_INTERVAL) return 0;
        incomeTimer -= INCOME_INTERVAL;
        return INCOME_AMOUNT[level - 1];
    }

    /** Returns enemy furthest along path within range. */
    public Enemy findTarget(List<Enemy> enemies) {
        float  range = getEffectiveRange();
        float  cx    = getCX(), cy = getCY();
        Enemy  best  = null;
        for (Enemy e : enemies) {
            if (e.dead) continue;
            float dx = e.x - cx, dy = e.y - cy;
            if (dx * dx + dy * dy <= range * range) {
                if (best == null || e.distanceTraveled > best.distanceTraveled) best = e;
            }
        }
        return best;
    }

    public float[] getFirePosition(Enemy target) {
        flashTimer = 0.18f;
        float cx = getCX(), cy = getCY();
        float dx = target.x - cx, dy = target.y - cy;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        float footprint = getFootprintHalf();
        if (len > 0) {
            return new float[]{cx + dx / len * footprint, cy + dy / len * footprint};
        }
        return new float[]{cx, cy};
    }

    private float getFootprintHalf() {
        return 20f + level * 5f;
    }

    // ── Rendering ─────────────────────────────────────────────────────────────

    public void render(ShapeRenderer sr) {
        float cx  = getCX(), cy = getCY();
        float fpH = getFootprintHalf() * bounceScale;
        float fp  = fpH * 2f;
        float r   = type.color.r, g = type.color.g, b = type.color.b;

        // ── 1. Neon glow ring — intensity scales with level ───────────────────
        float glowScale = 1f + (level - 1) * 0.40f;
        float glowA1 = Math.min(0.55f,
                (0.13f + (float)Math.sin(time * 6.3f) * 0.07f
                       + (float)Math.sin(time * 18.7f) * 0.025f) * glowScale);
        float glowA2 = glowA1 * 0.45f;
        sr.setColor(r, g, b, glowA1);
        sr.circle(cx, cy, fpH * (1.80f + (level - 1) * 0.15f));
        sr.setColor(r, g, b, glowA2);
        sr.circle(cx, cy, fpH * (2.60f + (level - 1) * 0.20f));

        // ── 2. Shadow ─────────────────────────────────────────────────────────
        sr.setColor(0f, 0f, 0f, 0.30f);
        sr.rect(cx - fpH + 3f, cy - fpH + 3f, fp, fp);

        // ── 2b. Level 3: Foundation ring (drawn behind body) ──────────────────
        if (level >= 3) {
            float ext = 5f;
            sr.setColor(r * 0.35f, g * 0.35f, b * 0.35f, 1f);
            sr.rect(cx - fpH - ext, cy - fpH - ext, fp + ext * 2f, ext);
            sr.rect(cx - fpH - ext, cy + fpH,       fp + ext * 2f, ext);
            sr.rect(cx - fpH - ext, cy - fpH,       ext,           fp);
            sr.rect(cx + fpH,       cy - fpH,       ext,           fp);
        }

        // ── 3. Rooftop body ───────────────────────────────────────────────────
        sr.setColor(type.color);
        sr.rect(cx - fpH, cy - fpH, fp, fp);

        // ── 4. Wall border ────────────────────────────────────────────────────
        sr.setColor(r * 0.60f, g * 0.60f, b * 0.60f, 1f);
        float bw = 4f;
        sr.rect(cx - fpH,       cy - fpH,       fp, bw);
        sr.rect(cx - fpH,       cy + fpH - bw,  fp, bw);
        sr.rect(cx - fpH,       cy - fpH,       bw, fp);
        sr.rect(cx + fpH - bw,  cy - fpH,       bw, fp);

        // ── 4b. Level 2+: Corner pillbox turrets ──────────────────────────────
        if (level >= 2) {
            float ps  = 9f;
            float pOff = fpH - 1f;
            sr.setColor(r * 0.72f, g * 0.72f, b * 0.72f, 1f);
            sr.rect(cx - pOff - ps, cy - pOff - ps, ps, ps);
            sr.rect(cx + pOff,      cy - pOff - ps, ps, ps);
            sr.rect(cx - pOff - ps, cy + pOff,      ps, ps);
            sr.rect(cx + pOff,      cy + pOff,      ps, ps);
            // Darker cap on each pillbox
            sr.setColor(r * 0.42f, g * 0.42f, b * 0.42f, 1f);
            float capH = 3f;
            sr.rect(cx - pOff - ps, cy - pOff - capH, ps, capH);
            sr.rect(cx + pOff,      cy - pOff - capH, ps, capH);
            sr.rect(cx - pOff - ps, cy + pOff + ps - capH, ps, capH);
            sr.rect(cx + pOff,      cy + pOff + ps - capH, ps, capH);
        }

        // ── 4c. Level 3: Crenellations ────────────────────────────────────────
        if (level >= 3) {
            float mW = 6f, mH = 5f;
            sr.setColor(r * 0.52f, g * 0.52f, b * 0.52f, 1f);
            for (float mx = cx - fpH + 2f; mx < cx + fpH - mW; mx += 13f) {
                sr.rect(mx, cy + fpH,       mW, mH);
                sr.rect(mx, cy - fpH - mH,  mW, mH);
            }
            for (float my = cy - fpH + 2f; my < cy + fpH - mW; my += 13f) {
                sr.rect(cx - fpH - mH, my, mH, mW);
                sr.rect(cx + fpH,      my, mH, mW);
            }
        }

        // ── 5. Type-specific interior detail ─────────────────────────────────
        float is = fpH * 0.45f;
        switch (type) {
            case SAFEHOUSE:
                sr.setColor(0.88f, 0.96f, 1f, 1f);
                sr.rect(cx - is * 0.25f, cy - is,         is * 0.5f, is * 2f);
                sr.rect(cx - is,         cy - is * 0.25f, is * 2f,   is * 0.5f);
                break;

            case MONEY_LAUNDERER:
                // Pulsing gold coin
                float coinPulse = 0.85f + (float)Math.sin(time * 4f) * 0.15f;
                sr.setColor(1f, 0.92f * coinPulse, 0.10f, 1f);
                sr.circle(cx, cy, is * 0.72f);
                sr.setColor(r * 0.55f, g * 0.55f, b * 0.55f, 1f);
                sr.circle(cx, cy, is * 0.42f);
                break;

            case LOOKOUT_TOWER:
                sr.setColor(r * 0.45f, g * 0.45f, b * 0.45f, 1f);
                sr.circle(cx, cy, is);
                sr.setColor(0.88f, 0.88f, 0.88f, 1f);
                sr.rect(cx - 3f, cy, 6f, is);
                break;

            case DRUG_LAB:
                sr.setColor(1f, 0.38f, 0.95f, 1f);
                sr.circle(cx, cy - is * 0.15f, is * 0.55f);
                sr.rect(cx - is * 0.18f, cy - is * 0.15f, is * 0.36f, is * 0.85f);
                break;

            default:
                // Flickering windows
                float ww = is * 0.45f;
                sr.setColor(0.85f, 0.92f, 1f, flashTimer > 0 ? 1f : windowFlicker);
                sr.rect(cx - is,        cy - ww * 0.5f, ww, ww);
                sr.rect(cx + is - ww,   cy - ww * 0.5f, ww, ww);
                sr.rect(cx - ww * 0.5f, cy - is,        ww, ww);
                sr.rect(cx - ww * 0.5f, cy + is - ww,   ww, ww);
                // Warm interior light bleed
                sr.setColor(1f, 0.85f, 0.40f, windowFlicker * 0.18f);
                sr.rect(cx - is + 1f, cy - is + 1f, is * 2f - 2f, is * 2f - 2f);
                break;
        }

        // ── 6. Muzzle flash ───────────────────────────────────────────────────
        if (flashTimer > 0) {
            float frac = flashTimer / 0.18f;
            // Bright core
            sr.setColor(1f, 0.98f, 0.55f, frac * 0.95f);
            sr.circle(cx, cy, fpH * 0.42f * frac);
            // Outer bloom
            sr.setColor(r, g, b, frac * 0.40f);
            sr.circle(cx, cy, fpH * 0.85f * frac);
        }

        // ── 7. Drug Lab smoke ─────────────────────────────────────────────────
        if (type == BuildingType.DRUG_LAB) {
            for (float[] p : smoke) {
                if (p[2] > 0) {
                    float lifeF  = p[2] / p[3];
                    float smokeSz = 3.5f + (1f - lifeF) * 9f;
                    sr.setColor(0.58f, 0.58f, 0.62f, lifeF * 0.40f);
                    sr.circle(cx + p[0], cy + fpH + p[1], smokeSz);
                }
            }
        }

        // ── 8. Level pips ─────────────────────────────────────────────────────
        float pipX = col * CELL + 6f;
        float pipY = row * CELL + 6f;
        for (int lv = 1; lv <= MAX_LEVEL; lv++) {
            sr.setColor(lv <= level ? Color.GOLD : new Color(0.3f, 0.3f, 0.3f, 1f));
            sr.circle(pipX + (lv - 1) * 10f, pipY, 3.5f);
        }

        // ── 9. Safehouse boost bar ────────────────────────────────────────────
        if (safehouseBoosted && type != BuildingType.SAFEHOUSE) {
            float barAlpha = 0.6f + (float)Math.sin(time * 5f) * 0.2f;
            sr.setColor(0.20f, 0.55f, 0.90f, barAlpha);
            sr.rect(col * CELL + 4f, row * CELL + CELL - 7f, CELL - 8f, 5f);
        }
    }

    public void renderRangeCircle(ShapeRenderer sr) {
        sr.setColor(1f, 1f, 0.3f, 0.10f);
        sr.circle(getCX(), getCY(), getEffectiveRange());
    }
}
