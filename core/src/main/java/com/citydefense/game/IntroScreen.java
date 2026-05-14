package com.citydefense.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.viewport.FitViewport;

public class IntroScreen extends InputAdapter implements Screen {

    private static final float W = 1280f, H = 720f;
    private enum Phase { LOGO, TITLE }

    private final CityDefense game;
    private OrthographicCamera camera;
    private FitViewport        viewport;
    private ShapeRenderer      sr;
    private SpriteBatch        batch;
    private BitmapFont         titleFont, font, smallFont;
    private GlyphLayout        layout = new GlyphLayout();

    private Phase phase = Phase.LOGO;
    private float timer = 0f;

    // ── City buildings: {x, w, h}
    private static final float[][] BLDG = {
        {-15,50,170}, {30,40,220},  {65,55,185},  {115,38,260},
        {148,62,195}, {205,48,160}, {248,72,310},  {315,44,240},
        {354,58,175}, {406,88,400}, {488,52,280},  {534,95,450},
        {622,62,330}, {679,78,375}, {752,48,255},  {795,82,295},
        {870,54,215}, {918,68,350}, {980,92,410},  {1066,50,265},
        {1110,42,195},{1147,74,320},{1215,56,245}, {1265,48,185},
        {1308,60,215}
    };

    // ── Neon signs on select buildings: {bldgIndex, relY, w, h, r,g,b}
    // relY = height from bottom of that building where sign sits
    private static final float[][] NEONS = {
        {3,  245, 32, 6,  1.0f,0.15f,0.15f},  // red
        {7,  270, 40, 6,  0.10f,0.55f,1.00f}, // blue
        {9,  360, 50, 7,  1.00f,0.80f,0.10f}, // gold
        {11, 410, 60, 8,  1.00f,0.80f,0.10f}, // gold (tallest)
        {13, 320, 44, 6,  0.10f,0.90f,0.45f}, // green
        {18, 370, 52, 7,  1.00f,0.15f,0.55f}, // pink
        {21, 285, 38, 6,  0.15f,0.88f,1.00f}, // cyan
    };

    // ── Window lights pre-computed: {x, y, litness_seed}
    private static final float[][] WINS;
    static {
        java.util.ArrayList<float[]> list = new java.util.ArrayList<>();
        for (int bi = 0; bi < BLDG.length; bi++) {
            float bx = BLDG[bi][0], bw = BLDG[bi][1], bh = BLDG[bi][2];
            int cols = Math.max(1, (int)(bw / 14f));
            int rows = Math.max(1, (int)(bh / 14f));
            for (int c = 0; c < cols; c++) {
                for (int r = 1; r <= rows; r++) {
                    float wx = bx + 4f + c * (bw - 4f) / cols;
                    float wy = r * 14f;
                    if (wy > bh - 10f) continue;
                    float seed = (bi * 31 + c * 7 + r * 13) % 100f;
                    list.add(new float[]{wx, wy, seed});
                }
            }
        }
        WINS = list.toArray(new float[0][]);
    }

    // ── Stars: {x, y, size, twinkle_speed}
    private static final float[][] STARS;
    static {
        STARS = new float[140][4];
        long s = 0x5A9BL;
        for (int i = 0; i < STARS.length; i++) {
            s = s * 6364136223846793005L + 1442695040888963407L;
            STARS[i][0] = Math.abs(s % 1280);
            s = s * 6364136223846793005L + 1442695040888963407L;
            STARS[i][1] = 180f + Math.abs(s % 520);
            s = s * 6364136223846793005L + 1442695040888963407L;
            STARS[i][2] = 1f + (Math.abs(s % 30)) / 30f * 1.8f;
            s = s * 6364136223846793005L + 1442695040888963407L;
            STARS[i][3] = 0.8f + (Math.abs(s % 20)) / 20f * 1.6f;
        }
    }

    public IntroScreen(CityDefense game) { this.game = game; }

    @Override
    public void show() {
        camera   = new OrthographicCamera();
        viewport = new FitViewport(W, H, camera);
        sr       = new ShapeRenderer();
        batch    = new SpriteBatch();
        titleFont = new BitmapFont(); titleFont.getData().setScale(3.8f);
        font      = new BitmapFont(); font.getData().setScale(1.55f);
        smallFont = new BitmapFont(); smallFont.getData().setScale(0.98f);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        Gdx.input.setInputProcessor(this);
    }

    @Override
    public void render(float delta) {
        timer += delta;
        if (phase == Phase.LOGO && timer >= 2.8f) { phase = Phase.TITLE; timer = 0f; }
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        camera.update();
        sr.setProjectionMatrix(camera.combined);
        batch.setProjectionMatrix(camera.combined);
        if (phase == Phase.LOGO) drawLogo();
        else                     drawTitle();
    }

    // ── LOGO ───────────────────────────────────────────────────────────────────

    private void drawLogo() {
        float a = logoAlpha();
        sr.begin(ShapeRenderer.ShapeType.Filled);
        sr.setColor(0.02f, 0.02f, 0.04f, 1f); sr.rect(0, 0, W, H);

        float cx = W * 0.5f, cy = H * 0.5f + 20f;
        // Glow halos
        sr.setColor(0.90f, 0.72f, 0.08f, 0.04f * a); sr.circle(cx, cy, 260f);
        sr.setColor(0.90f, 0.72f, 0.08f, 0.08f * a); sr.circle(cx, cy, 190f);
        sr.setColor(0.90f, 0.72f, 0.08f, 0.14f * a); sr.circle(cx, cy, 130f);

        // Shield body
        float r = 88f;
        sr.setColor(0.85f * a, 0.68f * a, 0.10f * a, a); diamond(cx, cy, r + 5f);
        sr.setColor(0.10f, 0.08f, 0.03f, 1f);           diamond(cx, cy, r);
        // Inner detail ring
        sr.setColor(0.85f * a, 0.68f * a, 0.10f * a, a * 0.6f); diamond(cx, cy, r * 0.72f);
        sr.setColor(0.10f, 0.08f, 0.03f, 1f);                   diamond(cx, cy, r * 0.68f);

        sr.end();
        batch.begin();
        // Monogram "CD"
        titleFont.setColor(0.96f * a, 0.84f * a, 0.18f * a, a);
        layout.setText(titleFont, "CD");
        titleFont.draw(batch, "CD", cx - layout.width * 0.5f, cy + layout.height * 0.42f);

        font.setColor(0.70f * a, 0.70f * a, 0.72f * a, a);
        layout.setText(font, "TRAPHOUSE STUDIOS");
        font.draw(batch, "TRAPHOUSE STUDIOS", cx - layout.width * 0.5f, cy - r - 22f);

        smallFont.setColor(0.38f * a, 0.38f * a, 0.40f * a, a);
        layout.setText(smallFont, "presents");
        smallFont.draw(batch, "presents", cx - layout.width * 0.5f, cy - r - 48f);
        batch.end();
    }

    private float logoAlpha() {
        if (timer < 0.55f) return timer / 0.55f;
        if (timer > 2.25f) return Math.max(0f, 1f - (timer - 2.25f) / 0.55f);
        return 1f;
    }

    // ── TITLE ──────────────────────────────────────────────────────────────────

    private void drawTitle() {
        sr.begin(ShapeRenderer.ShapeType.Filled);
        drawSky();
        drawMoon();
        drawStars();
        drawCity();
        sr.end();

        batch.begin();
        drawTitleText();
        batch.end();
    }

    private void drawSky() {
        // Simulate gradient: 32 horizontal strips from deep navy (top) to dark indigo (horizon)
        int strips = 32;
        for (int i = 0; i < strips; i++) {
            float t  = (float)i / strips;          // 0=top,1=bottom
            float y  = H - (i + 1) * H / strips;
            float dh = H / strips + 1f;
            // top=very dark navy, horizon=dark blue-purple
            float rf = lerp(0.018f, 0.055f, t);
            float gf = lerp(0.015f, 0.040f, t);
            float bf = lerp(0.055f, 0.110f, t);
            sr.setColor(rf, gf, bf, 1f);
            sr.rect(0, y, W, dh);
        }
    }

    private void drawMoon() {
        float mx = 175f, my = H - 155f;
        // Glow rings
        sr.setColor(0.75f, 0.80f, 1.00f, 0.04f); sr.circle(mx, my, 120f);
        sr.setColor(0.75f, 0.80f, 1.00f, 0.07f); sr.circle(mx, my, 85f);
        sr.setColor(0.85f, 0.88f, 1.00f, 0.12f); sr.circle(mx, my, 60f);
        // Moon body
        sr.setColor(0.92f, 0.93f, 0.98f, 1.00f); sr.circle(mx, my, 42f);
        // Subtle shadow (gives crescent feel)
        sr.setColor(0.055f, 0.048f, 0.095f, 0.55f); sr.circle(mx + 14f, my + 6f, 38f);
        // Inner bright core
        sr.setColor(0.97f, 0.97f, 1.00f, 0.85f); sr.circle(mx - 6f, my + 4f, 24f);
    }

    private void drawStars() {
        for (float[] st : STARS) {
            float twinkle = 0.50f + (float)Math.sin(timer * st[3] + st[0] * 0.04f) * 0.38f;
            float sz = st[2];
            if (sz > 2.3f) {
                // Bright star: small cross-shaped glow
                sr.setColor(0.90f, 0.92f, 1.0f, twinkle * 0.25f);
                sr.rect(st[0] - sz * 2, st[1], sz * 4, sz * 0.6f);
                sr.rect(st[0], st[1] - sz * 2, sz * 0.6f, sz * 4);
            }
            sr.setColor(0.88f, 0.90f, 1.0f, twinkle);
            sr.rect(st[0], st[1], sz, sz);
        }
    }

    private void drawCity() {
        // ── 1. Atmosphere / light-pollution haze above buildings ────────────────
        for (int i = 0; i < 5; i++) {
            float hazeH = 22f + i * 20f;
            sr.setColor(0.55f, 0.32f, 0.05f, 0.05f - i * 0.008f);
            sr.rect(0, 0, W, hazeH);
        }

        // ── 2. Building fill (slightly varied shade per building) ────────────────
        for (int bi = 0; bi < BLDG.length; bi++) {
            float bx = BLDG[bi][0], bw = BLDG[bi][1], bh = BLDG[bi][2];
            // Base shade alternates slightly for depth
            float shade = 0.055f + (bi % 3) * 0.010f;
            sr.setColor(shade, shade * 0.85f, shade * 1.35f, 1f);
            sr.rect(bx, 0, bw, bh);

            // Floor bands (subtle horizontal lines every 16px)
            sr.setColor(0f, 0f, 0f, 0.22f);
            for (float fy = 16f; fy < bh - 4f; fy += 16f) {
                sr.rect(bx, fy, bw, 1.5f);
            }

            // Rooftop ledge (brighter top edge)
            sr.setColor(0.13f, 0.11f, 0.22f, 1f);
            sr.rect(bx, bh - 3f, bw, 3f);

            // Antenna on tall buildings
            if (bh > 350f) {
                float ax = bx + bw * 0.5f;
                sr.setColor(0.12f, 0.10f, 0.20f, 1f);
                sr.rect(ax - 1.5f, bh, 3f, 28f);
                // blinking light at tip
                float blink = (float)Math.sin(timer * 2.5f + bi) > 0.3f ? 1f : 0f;
                sr.setColor(1f, 0.25f, 0.25f, blink * 0.90f);
                sr.circle(ax, bh + 28f, 3.5f);
            }
        }

        // ── 3. Window lights ────────────────────────────────────────────────────
        for (float[] win : WINS) {
            float seed = win[2];
            // About 35% of windows are lit
            if (seed > 65f) continue;
            float flicker = 0.70f + (float)Math.sin(timer * 1.4f + seed * 0.3f) * 0.18f;
            // Colour: warm yellow, cool blue, or soft white
            if (seed < 20f) {
                sr.setColor(1.0f, 0.82f, 0.35f, 0.72f * flicker); // warm yellow
            } else if (seed < 42f) {
                sr.setColor(0.65f, 0.80f, 1.00f, 0.60f * flicker); // cool blue
            } else {
                sr.setColor(0.90f, 0.92f, 0.88f, 0.55f * flicker); // white
            }
            sr.rect(win[0], win[1], 5f, 3.5f);
        }

        // ── 4. Neon signs ────────────────────────────────────────────────────────
        for (float[] n : NEONS) {
            int bi = (int)n[0];
            float bx = BLDG[bi][0], bw = BLDG[bi][1];
            float nx = bx + (bw - n[2]) * 0.5f;
            float ny = n[1];
            float nr = n[4], ng = n[5], nb = n[6];
            float pulse = 0.82f + (float)Math.sin(timer * 2.8f + bi * 0.9f) * 0.18f;
            // Bloom rings
            sr.setColor(nr, ng, nb, 0.06f * pulse); sr.rect(nx - 10f, ny - 8f,  n[2] + 20f, n[3] + 16f);
            sr.setColor(nr, ng, nb, 0.12f * pulse); sr.rect(nx - 5f,  ny - 4f,  n[2] + 10f, n[3] + 8f);
            // Sign body
            sr.setColor(nr * 0.5f, ng * 0.5f, nb * 0.5f, 1f);
            sr.rect(nx, ny, n[2], n[3]);
            sr.setColor(nr, ng, nb, pulse);
            sr.rect(nx + 1f, ny + 1f, n[2] - 2f, n[3] - 2f);
        }

        // ── 5. Street glow ───────────────────────────────────────────────────────
        sr.setColor(0.70f, 0.45f, 0.05f, 0.30f); sr.rect(0, 0, W, 6f);
        sr.setColor(0.60f, 0.35f, 0.04f, 0.16f); sr.rect(0, 0, W, 18f);
        sr.setColor(0.50f, 0.28f, 0.03f, 0.08f); sr.rect(0, 0, W, 40f);

        // ── 6. Horizon fog strip ─────────────────────────────────────────────────
        sr.setColor(0.08f, 0.06f, 0.16f, 0.55f); sr.rect(0, 390f, W, 20f);
        sr.setColor(0.06f, 0.05f, 0.12f, 0.30f); sr.rect(0, 410f, W, 25f);
    }

    // ── TITLE TEXT ─────────────────────────────────────────────────────────────

    private void drawTitleText() {
        float cx = W * 0.5f;
        float fadeIn = Math.min(1f, timer / 1.0f);

        // ── Title panel (subtle dark glass behind text area) ──────────────────
        // (drawn in shapes pass but easier here with batch disabled alpha)

        // ── "TRAP CITY" main title ────────────────────────────────────────────
        String title = "TRAP CITY";

        // Drop shadow layer
        titleFont.setColor(0.05f, 0.03f, 0.01f, 0.85f * fadeIn);
        layout.setText(titleFont, title);
        float tx = cx - layout.width * 0.5f;
        float ty = H - 90f;
        titleFont.draw(batch, title, tx + 4f, ty - 4f);

        // Warm glow layer (slightly larger, amber)
        titleFont.setColor(0.95f, 0.62f, 0.05f, 0.28f * fadeIn);
        titleFont.draw(batch, title, tx - 1f, ty + 1f);
        titleFont.draw(batch, title, tx + 1f, ty + 1f);

        // Main gold text
        titleFont.setColor(1.00f, 0.88f, 0.22f, fadeIn);
        titleFont.draw(batch, title, tx, ty);

        // Bright highlight streak on top half of letters
        titleFont.setColor(1.00f, 0.98f, 0.75f, 0.30f * fadeIn);
        titleFont.draw(batch, title, tx, ty + 1f);

        // ── Thin gold accent line under title ────────────────────────────────
        // (would normally use ShapeRenderer but we're in batch — skip, or draw via batch approach)

        // ── Subtitle ─────────────────────────────────────────────────────────
        String sub = "D E F E N D  Y O U R  B L O C K";
        font.setColor(0.55f, 0.68f, 0.55f, 0.90f * fadeIn);
        layout.setText(font, sub);
        font.draw(batch, sub, cx - layout.width * 0.5f, H - 162f);

        // ── Divider dots ─────────────────────────────────────────────────────
        font.setColor(0.80f, 0.62f, 0.08f, 0.55f * fadeIn);
        String div = "* * * * * * * * * * * * * * *";
        layout.setText(font, div);
        font.draw(batch, div, cx - layout.width * 0.5f, H - 200f);

        // ── TAP TO START (pulsing) ────────────────────────────────────────────
        float pulse = (0.55f + (float)Math.sin(timer * 2.8f) * 0.45f) * fadeIn;
        String tap = "TAP  TO  START";

        // Glow behind tap text
        font.setColor(1.00f, 0.90f, 0.20f, pulse * 0.25f);
        layout.setText(font, tap);
        float tapX = cx - layout.width * 0.5f;
        float tapY = H * 0.5f - 20f;
        font.draw(batch, tap, tapX - 1f, tapY + 1f);
        font.draw(batch, tap, tapX + 1f, tapY + 1f);

        // Main tap text
        font.setColor(0.98f, 0.96f, 0.88f, pulse);
        font.draw(batch, tap, tapX, tapY);

        // ── Bottom info bar ───────────────────────────────────────────────────
        smallFont.setColor(0.28f, 0.28f, 0.32f, 0.85f * fadeIn);
        String info = "20 LEVELS    14 ENEMIES    12 TOWERS    4 ACTS";
        layout.setText(smallFont, info);
        smallFont.draw(batch, info, cx - layout.width * 0.5f, 26f);

        // Studio credit
        smallFont.setColor(0.22f, 0.22f, 0.25f, 0.70f * fadeIn);
        layout.setText(smallFont, "TRAPHOUSE STUDIOS");
        smallFont.draw(batch, "TRAPHOUSE STUDIOS", cx - layout.width * 0.5f, 48f);
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private void diamond(float cx, float cy, float r) {
        sr.triangle(cx, cy + r, cx + r, cy, cx, cy - r);
        sr.triangle(cx, cy + r, cx, cy - r, cx - r, cy);
    }

    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    // ── Input ──────────────────────────────────────────────────────────────────

    @Override
    public boolean touchDown(int sx, int sy, int pointer, int button) {
        if (phase == Phase.LOGO) { phase = Phase.TITLE; timer = 0f; }
        else                     game.setScreen(new LevelSelectScreen(game));
        return true;
    }

    @Override public void resize(int w, int h) { viewport.update(w, h, true); }
    @Override public void pause()  {}
    @Override public void resume() {}
    @Override public void hide()   { Gdx.input.setInputProcessor(null); }

    @Override
    public void dispose() {
        sr.dispose(); batch.dispose();
        titleFont.dispose(); font.dispose(); smallFont.dispose();
    }
}
