package com.citydefense.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

public class Bullet {

    private static final float SPEED = 400f;

    public  boolean      dead = false;
    public  float        x, y;
    private float        vx, vy;
    private int          damage;
    private Color        color;
    private float        radius;
    private Enemy        target;
    private BuildingType sourceType;

    public Bullet(float x, float y, Enemy target, int damage,
                  Color color, float radius, BuildingType sourceType) {
        this.x          = x;
        this.y          = y;
        this.target     = target;
        this.damage     = damage;
        this.color      = color;
        this.radius     = radius;
        this.sourceType = sourceType;
        aim();
    }

    private void aim() {
        float dx  = target.x - x;
        float dy  = target.y - y;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len > 0.01f) { vx = dx / len * SPEED; vy = dy / len * SPEED; }
    }

    public void update(float delta) {
        if (target.dead && !target.killedByPlayer) { dead = true; return; }
        if (!target.dead) aim();
        x += vx * delta;
        y += vy * delta;

        if (!target.dead) {
            float dx = target.x - x;
            float dy = target.y - y;
            if (dx * dx + dy * dy < (target.type.size + radius) * (target.type.size + radius)) {
                target.takeDamage(damage);
                dead = true;
            }
        }
        if (x < -100f || x > 1400f || y < -100f || y > 820f) dead = true;
    }

    public void render(ShapeRenderer sr) {
        sr.setColor(color);
        if (sourceType == BuildingType.DRUG_LAB) {
            // Toxic square pellet
            sr.rect(x - radius, y - radius, radius * 2f, radius * 2f);
        } else if (sourceType == BuildingType.LOOKOUT_TOWER) {
            // Sniper round with tracer glow
            sr.circle(x, y, radius);
            sr.setColor(1f, 0.85f, 0.2f, 1f);
            float tx = x - vx / SPEED * radius * 2.5f;
            float ty = y - vy / SPEED * radius * 2.5f;
            sr.circle(tx, ty, radius * 0.5f);
        } else {
            sr.circle(x, y, radius);
        }
    }
}
