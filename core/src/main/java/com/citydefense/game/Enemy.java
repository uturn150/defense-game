package com.citydefense.game;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

public class Enemy {

    public EnemyType type;
    public float     x, y;
    public int       hp;
    public boolean   dead             = false;
    public boolean   reachedEnd       = false;  // unused now — siege replaces this
    public boolean   killedByPlayer   = false;
    public float     distanceTraveled = 0f;

    // Siege state — enemy stops at base perimeter and attacks
    public boolean sieging         = false;
    public float   sAttackCooldown = 0f;
    public float   attackFlash     = 0f;   // visual muzzle pop when firing at base

    private float[][] waypoints;
    private int       wpIdx = 1;

    public Enemy(EnemyType type, float[][] waypoints) {
        this.type      = type;
        this.waypoints = waypoints;
        this.x         = waypoints[0][0];
        this.y         = waypoints[0][1];
        this.hp        = type.maxHp;
        // stagger initial cooldown so enemies don't all fire at once
        this.sAttackCooldown = (float)(Math.random() * type.attackInterval);
    }

    public void update(float delta) {
        if (dead) return;
        if (attackFlash > 0) attackFlash -= delta;

        // Enter siege mode when close enough to TrapBase
        if (!sieging) {
            float dxB = TrapBase.CX - x;
            float dyB = TrapBase.CY - y;
            float stopDist = TrapBase.SIZE + type.size + 32f;
            if (dxB * dxB + dyB * dyB <= stopDist * stopDist) {
                sieging = true;
            }
        }

        if (sieging) {
            if (sAttackCooldown > 0) sAttackCooldown -= delta;
            return; // hold position, attack handled in GameScreen
        }

        // ── Normal path following ──────────────────────────────────────────────
        if (wpIdx >= waypoints.length) { reachedEnd = true; dead = true; return; }

        float tx   = waypoints[wpIdx][0];
        float ty   = waypoints[wpIdx][1];
        float dx   = tx - x;
        float dy   = ty - y;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);
        float move = type.speed * delta;

        if (dist <= move + 1f) {
            distanceTraveled += dist;
            x = tx; y = ty;
            wpIdx++;
            if (wpIdx >= waypoints.length) { reachedEnd = true; dead = true; }
        } else {
            x += dx / dist * move;
            y += dy / dist * move;
            distanceTraveled += move;
        }
    }

    public void takeDamage(int damage) {
        if (dead) return;
        hp -= damage;
        if (hp <= 0) { hp = 0; dead = true; killedByPlayer = true; }
    }

    /** Direction arrow — faces TrapBase when sieging, next waypoint otherwise. */
    private float[] dir() {
        float tx, ty;
        if (sieging) {
            tx = TrapBase.CX; ty = TrapBase.CY;
        } else if (wpIdx < waypoints.length) {
            tx = waypoints[wpIdx][0]; ty = waypoints[wpIdx][1];
        } else {
            return new float[]{1, 0};
        }
        float dx = tx - x, dy = ty - y;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        return len > 0 ? new float[]{dx / len, dy / len} : new float[]{1, 0};
    }

    public void render(ShapeRenderer sr) {
        float s = type.size;
        sr.setColor(type.color);

        switch (type) {
            case PATROL_COP:
                sr.circle(x, y, s);
                sr.setColor(1f, 1f, 1f, 0.9f);
                sr.circle(x - s * 0.28f, y + s * 0.28f, 2.5f);
                sr.circle(x + s * 0.28f, y + s * 0.28f, 2.5f);
                break;

            case SHERIFF_SUV:
                sr.rect(x - s, y - s * 0.65f, s * 2f, s * 1.45f);
                sr.setColor(1f, 0.15f, 0.15f, 1f);
                sr.rect(x - s * 0.75f, y + s * 0.50f, s * 0.65f, s * 0.35f);
                sr.setColor(0.15f, 0.28f, 1f, 1f);
                sr.rect(x + s * 0.10f, y + s * 0.50f, s * 0.65f, s * 0.35f);
                break;

            case SWAT_OFFICER:
                sr.rect(x - s, y - s, s * 2f, s * 2f);
                sr.setColor(type.color.r * 0.50f, type.color.g * 0.50f, type.color.b * 0.50f, 1f);
                sr.rect(x - s * 0.8f, y + s * 0.28f, s * 1.6f, s * 0.45f);
                sr.setColor(0.50f, 0.72f, 1f, 0.85f);
                sr.rect(x - s * 0.55f, y + s * 0.30f, s * 1.1f, s * 0.38f);
                break;

            case RIOT_OFFICER:
                sr.rect(x - s, y - s * 0.7f, s * 2f, s * 1.8f);
                sr.setColor(type.color.r * 0.55f, type.color.g * 0.55f, type.color.b * 0.55f, 1f);
                sr.rect(x - s * 0.85f, y - s * 0.30f, s * 1.7f, 4f);
                sr.rect(x - s * 0.85f, y + s * 0.35f, s * 1.7f, 4f);
                sr.setColor(0.70f, 0.85f, 1f, 0.80f);
                sr.rect(x - s * 0.68f, y - s * 0.10f, s * 1.36f, s * 0.62f);
                break;

            case K9_UNIT:
                sr.circle(x, y, s);
                sr.setColor(type.color.r * 0.70f, type.color.g * 0.70f, type.color.b * 0.70f, 1f);
                sr.triangle(x - s, y + s * 0.4f, x - s * 1.35f, y + s * 0.95f, x - s * 0.5f, y + s * 0.95f);
                sr.triangle(x + s, y + s * 0.4f, x + s * 0.5f,  y + s * 0.95f, x + s * 1.35f, y + s * 0.95f);
                break;

            case ARMORED_VAN:
                sr.rect(x - s, y - s, s * 2f, s * 2f);
                sr.setColor(type.color.r * 0.55f, type.color.g * 0.55f, type.color.b * 0.55f, 1f);
                sr.rect(x - s * 0.55f, y - s * 0.55f, s * 1.1f, s * 1.1f);
                sr.setColor(0.85f, 0.15f, 0.15f, 1f);
                sr.circle(x - s * 0.28f, y + s * 0.60f, 4.5f);
                sr.setColor(0.15f, 0.28f, 1f, 1f);
                sr.circle(x + s * 0.28f, y + s * 0.60f, 4.5f);
                break;
        }

        // Direction arrow (faces base when sieging)
        float[] d = dir();
        sr.setColor(1f, 1f, 1f, 0.55f);
        float arrowLen = s + 6f;
        sr.triangle(
            x + d[0] * arrowLen,  y + d[1] * arrowLen,
            x - d[1] * s * 0.4f, y + d[0] * s * 0.4f,
            x + d[1] * s * 0.4f, y - d[0] * s * 0.4f
        );

        // Muzzle flash when attacking base
        if (attackFlash > 0) {
            float frac = attackFlash / 0.20f;
            sr.setColor(1f, 0.55f, 0.10f, frac * 0.95f);
            sr.circle(x + d[0] * (s + 5f), y + d[1] * (s + 5f), 6f * frac);
            sr.setColor(1f, 0.90f, 0.30f, frac * 0.50f);
            sr.circle(x + d[0] * (s + 5f), y + d[1] * (s + 5f), 11f * frac);
        }

        // Siege indicator ring (pulsing red when locked on base)
        if (sieging) {
            sr.setColor(1f, 0.15f, 0.15f, 0.30f);
            sr.circle(x, y, s + 5f);
        }

        // HP bar
        float barW  = Math.max(s * 2.6f, 36f);
        float barH  = 5f;
        float barX  = x - barW * 0.5f;
        float barY  = y + s + 6f;
        float frac  = (float) hp / type.maxHp;

        sr.setColor(0.18f, 0.18f, 0.18f, 1f);
        sr.rect(barX, barY, barW, barH);
        if      (frac > 0.6f) sr.setColor(0.20f, 0.85f, 0.20f, 1f);
        else if (frac > 0.3f) sr.setColor(0.90f, 0.75f, 0.10f, 1f);
        else                  sr.setColor(0.90f, 0.15f, 0.15f, 1f);
        sr.rect(barX, barY, barW * frac, barH);
    }
}
