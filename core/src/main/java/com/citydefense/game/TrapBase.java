package com.citydefense.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import java.util.List;

public class TrapBase {

    public static final int   MAX_HP = 300;
    public static final float CX     = 1210f;
    public static final float CY     = 480f;
    public static final float SIZE   = 36f;

    private static final float BASE_FIRE_RATE = 1.5f;  // shots per second
    private static final int   BASE_DAMAGE    = 20;
    private static final float RANGE          = 230f;

    public int     hp        = MAX_HP;
    public boolean destroyed = false;

    private float flashTimer   = 0f;
    private float fireCooldown = 0f;
    private float turretAngle  = 180f; // degrees, points left (toward road) by default
    private float barrelFlash  = 0f;

    public void takeDamage(int dmg) {
        hp -= dmg;
        if (hp <= 0) { hp = 0; destroyed = true; }
        flashTimer = 0.22f;
    }

    public float getHpPercent() { return (float) hp / MAX_HP; }

    /** Finds the best target: prefers sieging enemies, then closest within range. */
    public Enemy findTarget(List<Enemy> enemies) {
        Enemy best     = null;
        float bestDist = RANGE * RANGE;
        for (Enemy e : enemies) {
            if (e.dead) continue;
            float dx = e.x - CX, dy = e.y - CY;
            float dSq = dx * dx + dy * dy;
            if (dSq > RANGE * RANGE) continue;
            // Prefer sieging enemies; among equal preference pick closest
            boolean preferThis = best == null
                    || (e.sieging && !best.sieging)
                    || (e.sieging == best.sieging && dSq < bestDist);
            if (preferThis) { best = e; bestDist = dSq; }
        }
        return best;
    }

    /**
     * Updates TrapBase logic. Fires a bullet at the nearest enemy if ready.
     * Returns the spawned Bullet, or null.
     */
    public Bullet update(float delta, List<Enemy> enemies) {
        if (flashTimer   > 0) flashTimer   -= delta;
        if (barrelFlash  > 0) barrelFlash  -= delta;
        if (destroyed) return null;

        // Fire rate scales up when HP is critical (last-stand desperation)
        float effectiveRate = getHpPercent() < 0.30f ? BASE_FIRE_RATE * 1.8f : BASE_FIRE_RATE;

        if (fireCooldown > 0) { fireCooldown -= delta; return null; }

        Enemy target = findTarget(enemies);
        if (target == null) return null;

        fireCooldown = 1f / effectiveRate;
        barrelFlash  = 0.15f;

        // Aim turret toward target
        float dx = target.x - CX, dy = target.y - CY;
        turretAngle = (float) Math.toDegrees(Math.atan2(dy, dx));

        // Gold bullet from TrapBase
        return new Bullet(CX, CY, target, BASE_DAMAGE,
                new Color(1f, 0.88f, 0.10f, 1f), 5f, BuildingType.STASH_HOUSE);
    }

    public void render(ShapeRenderer sr) {
        float cx = CX, cy = CY;

        // ── Shadow ────────────────────────────────────────────────────────────
        sr.setColor(0f, 0f, 0f, 0.38f);
        sr.rect(cx - SIZE + 4f, cy - SIZE + 4f, SIZE * 2f, SIZE * 2f);

        // ── Main body (flashes red when hit) ──────────────────────────────────
        if (flashTimer > 0) sr.setColor(1f, 0.28f, 0.28f, 1f);
        else                sr.setColor(0.48f, 0.26f, 0.07f, 1f);
        sr.rect(cx - SIZE, cy - SIZE, SIZE * 2f, SIZE * 2f);

        // ── Wall border ───────────────────────────────────────────────────────
        sr.setColor(0.30f, 0.15f, 0.04f, 1f);
        float bw = 5f;
        sr.rect(cx - SIZE,       cy - SIZE,       SIZE * 2f, bw);
        sr.rect(cx - SIZE,       cy + SIZE - bw,  SIZE * 2f, bw);
        sr.rect(cx - SIZE,       cy - SIZE,       bw, SIZE * 2f);
        sr.rect(cx + SIZE - bw,  cy - SIZE,       bw, SIZE * 2f);

        // ── Gold cross detail ─────────────────────────────────────────────────
        sr.setColor(1f, 0.82f, 0.08f, 0.9f);
        float cs = SIZE * 0.52f;
        sr.rect(cx - SIZE * 0.17f, cy - cs, SIZE * 0.34f, cs * 2f);
        sr.rect(cx - cs,           cy - SIZE * 0.17f, cs * 2f, SIZE * 0.34f);

        // ── Turret base ───────────────────────────────────────────────────────
        sr.setColor(0.35f, 0.35f, 0.38f, 1f);
        sr.circle(cx, cy, SIZE * 0.38f);
        sr.setColor(0.55f, 0.55f, 0.58f, 1f);
        sr.circle(cx, cy, SIZE * 0.26f);

        // ── Turret barrel (points toward last target / road by default) ───────
        float rad    = (float) Math.toRadians(turretAngle);
        float bLen   = SIZE * 0.80f;
        float bx2    = cx + (float) Math.cos(rad) * bLen;
        float by2    = cy + (float) Math.sin(rad) * bLen;
        sr.setColor(0.28f, 0.28f, 0.30f, 1f);
        sr.rectLine(cx, cy, bx2, by2, 7f);

        // Barrel tip flash when firing
        if (barrelFlash > 0) {
            float frac = barrelFlash / 0.15f;
            sr.setColor(1f, 0.92f, 0.30f, frac * 0.95f);
            sr.circle(bx2, by2, 7f * frac);
            sr.setColor(1f, 0.60f, 0.10f, frac * 0.45f);
            sr.circle(bx2, by2, 13f * frac);
        }

        // ── HP bar (below the base) ───────────────────────────────────────────
        float barW = SIZE * 2.8f;
        float barH = 7f;
        float barX = cx - barW * 0.5f;
        float barY = cy - SIZE - 14f;
        float frac = getHpPercent();

        sr.setColor(0.15f, 0.15f, 0.15f, 1f);
        sr.rect(barX, barY, barW, barH);
        if      (frac > 0.6f) sr.setColor(0.20f, 0.85f, 0.20f, 1f);
        else if (frac > 0.3f) sr.setColor(0.90f, 0.75f, 0.10f, 1f);
        else                  sr.setColor(0.90f, 0.15f, 0.15f, 1f);
        sr.rect(barX, barY, barW * frac, barH);
    }
}
