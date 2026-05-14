package com.citydefense.game;

public class FloatingText {
    public String  text;
    public float   x, y;
    public float   vy      = 48f;
    public float   life    = 1.1f;
    public float   maxLife = 1.1f;
    public float   r, g, b;
    public boolean dead    = false;

    public FloatingText(String text, float x, float y, float r, float g, float b) {
        this.text = text;
        this.x    = x;
        this.y    = y;
        this.r    = r;
        this.g    = g;
        this.b    = b;
    }

    public void update(float delta) {
        y    += vy * delta;
        life -= delta;
        if (life <= 0) dead = true;
    }
}
