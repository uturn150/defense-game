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
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.FitViewport;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

public class GameScreen extends InputAdapter implements Screen {

    // World / grid constants
    static final float W    = 1280f;
    static final float H    = 720f;
    static final float CELL = 80f;
    static final int   COLS = 16;
    static final int   ROWS = 8;
    static final float HUD_Y = ROWS * CELL;     // 640

    // Road geometry
    static final float ROAD_HW          = 36f;
    static final float ROAD_CELL_THRESH = ROAD_HW + CELL * 0.5f; // 76

    // Build-menu panel — 12-card layout (CARD_W=78, CARD_GAP=8 → total 1024 in MENU_W 1040)
    static final float MENU_X        = 120f;
    static final float MENU_Y        = 150f;
    static final float MENU_W        = 1040f;
    static final float MENU_H        = 370f;
    static final float CARD_W        = 78f;
    static final float CARD_H        = 285f;
    static final float CARD_GAP      = 8f;
    static final float CARD_START_X  = MENU_X + (MENU_W - (12 * CARD_W + 11 * CARD_GAP)) * 0.5f;
    static final float CARD_START_Y  = MENU_Y + 48f;

    private static final float WAVE_ANNOUNCE_DUR = 2.5f;

    // Game-over overlay buttons
    private static final float GO_BTN_W   = 200f, GO_BTN_H   = 56f;
    private static final float GO_RETRY_X = W * 0.5f - GO_BTN_W - 20f;
    private static final float GO_MENU_X  = W * 0.5f + 20f;
    private static final float GO_BTN_Y   = H * 0.5f - 155f;

    // Level-clear overlay buttons
    private static final float LC_BTN_W   = 200f, LC_BTN_H   = 52f;
    private static final float LC_NEXT_X  = W * 0.5f - LC_BTN_W - 20f;
    private static final float LC_MENU_X  = W * 0.5f + 20f;
    private static final float LC_BTN_Y   = H * 0.5f - 155f;

    // Between-wave "NEXT WAVE" button (centred)
    private static final float NW_BTN_W   = 260f, NW_BTN_H   = 48f;
    private static final float NW_BTN_X   = W * 0.5f - NW_BTN_W * 0.5f;
    private static final float NW_BTN_Y   = H * 0.5f - 90f;

    // In-game restart button (HUD bar)
    private static final float HUD_RESTART_X = 975f;
    private static final float HUD_RESTART_W = 110f;
    private static final float HUD_RESTART_H = 36f;

    // Precomputed road grid (uses per-level waypoints)
    private final boolean[] isRoad = new boolean[COLS * ROWS];

    // Rendering
    private OrthographicCamera camera;
    private FitViewport        viewport;
    private ShapeRenderer      sr;
    private SpriteBatch        batch;
    private BitmapFont         font;
    private BitmapFont         bigFont;
    private BitmapFont         cardFont;  // smaller font for card labels
    private GlyphLayout        layout = new GlyphLayout();

    // Level / progression
    private final CityDefense game;
    private final int         level;
    private final LevelConfig levelConfig;

    // Game state
    private int     coins         = 0;
    private boolean gameOver      = false;
    private boolean levelComplete = false;

    // Entities
    private Building[][]      grid          = new Building[COLS][ROWS];
    private List<Enemy>       enemies       = new ArrayList<>();
    private List<Bullet>      bullets       = new ArrayList<>();
    private List<FloatingText> floatingTexts = new ArrayList<>();
    private TrapBase          trapBase      = new TrapBase();

    // Wave state
    private WaveManager waveManager;
    private boolean     waitingToStart    = true;  // true before wave 1 and between waves
    private float       waveAnnounceTimer = 0f;
    private int         enemiesKilled     = 0;     // cumulative for the level

    // UI state
    private int           selCol        = -1, selRow = -1;
    private boolean       showBuildMenu = false;
    private boolean       fastMode      = false;
    private BuildingType  hoveredBuildType = null;  // card hovered in build menu

    // Sound one-shot flags
    private boolean gameOverSoundPlayed   = false;
    private boolean levelClearSoundPlayed = false;

    public GameScreen(CityDefense game, int level) {
        this.game        = game;
        this.level       = level;
        this.levelConfig = LevelConfig.LEVELS[level - 1];
    }

    // ── LIFECYCLE ──────────────────────────────────────────────────────────────

    @Override
    public void show() {
        camera   = new OrthographicCamera();
        viewport = new FitViewport(W, H, camera);
        sr       = new ShapeRenderer();
        batch    = new SpriteBatch();

        font = new BitmapFont();
        font.getData().setScale(1.25f);
        bigFont = new BitmapFont();
        bigFont.getData().setScale(2.6f);
        cardFont = new BitmapFont();
        cardFont.getData().setScale(0.88f);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        Gdx.input.setInputProcessor(this);

        coins       = levelConfig.startCoins;
        waveManager = new WaveManager(levelConfig.waypoints, levelConfig, level);
        precomputeRoad();
        SoundManager.get(); // initialise (generates WAV files on first call)
    }

    private void precomputeRoad() {
        float[][] wp = levelConfig.waypoints;
        for (int col = 0; col < COLS; col++) {
            for (int row = 0; row < ROWS; row++) {
                float cx = col * CELL + CELL * 0.5f;
                float cy = row * CELL + CELL * 0.5f;
                isRoad[col + row * COLS] = false;
                for (int i = 0; i < wp.length - 1; i++) {
                    if (distToSeg(cx, cy, wp[i][0], wp[i][1], wp[i+1][0], wp[i+1][1])
                            < ROAD_CELL_THRESH) {
                        isRoad[col + row * COLS] = true;
                        break;
                    }
                }
            }
        }
    }

    // ── UPDATE ─────────────────────────────────────────────────────────────────

    @Override
    public void render(float delta) {
        float dt = Math.min(delta, 0.033f);
        if (waveAnnounceTimer > 0) waveAnnounceTimer -= dt;
        SoundManager.get().update(dt);
        if (!gameOver && !waitingToStart && !levelComplete) update(fastMode ? dt * 2f : dt);
        draw();
    }

    private void update(float delta) {
        Enemy spawned = waveManager.update(delta, enemies);
        if (spawned != null) enemies.add(spawned);

        for (Enemy e : enemies) e.update(delta);

        // Siege attacks
        for (Enemy e : enemies) {
            if (!e.sieging || e.dead) continue;
            if (e.sAttackCooldown <= 0) {
                e.sAttackCooldown = e.type.attackInterval;
                e.attackFlash     = 0.20f;
                trapBase.takeDamage(e.type.baseAttack);
                SoundManager.get().playBaseHit();
                if (trapBase.destroyed) { gameOver = true; }
                floatingTexts.add(new FloatingText(
                    "-" + e.type.baseAttack + " HP",
                    TrapBase.CX - 15f + (float)(Math.random() * 30 - 15),
                    TrapBase.CY + 50f, 1f, 0.22f, 0.22f));
            }
        }

        // Kill rewards
        for (Enemy e : enemies) {
            if (!e.dead) continue;
            if (e.killedByPlayer) {
                coins += e.type.reward;
                enemiesKilled++;
                SoundManager.get().playEnemyDie();
                floatingTexts.add(new FloatingText("+$" + e.type.reward,
                        e.x - 12f, e.y + 10f, 1f, 0.88f, 0.10f));
            }
        }
        enemies.removeIf(e -> e.dead);

        Bullet baseBullet = trapBase.update(delta, enemies);
        if (baseBullet != null) {
            bullets.add(baseBullet);
            SoundManager.get().playBaseShoot();
        }
        applySafehouseBoosts();

        for (int col = 0; col < COLS; col++) {
            for (int row = 0; row < ROWS; row++) {
                Building b = grid[col][row];
                if (b == null) continue;
                b.update(delta);

                int income = b.drainIncome();
                if (income > 0) {
                    coins += income;
                    SoundManager.get().playCoin();
                    floatingTexts.add(new FloatingText("+$" + income,
                            b.getCX() - 12f, b.getCY() + 20f, 0.15f, 0.88f, 0.20f));
                }

                if (b.canFire()) {
                    Enemy target = b.findTarget(enemies);
                    if (target != null) {
                        float[] fp = b.getFirePosition(target);
                        bullets.add(makeBullet(b, fp[0], fp[1], target));
                        b.resetCooldown();
                        SoundManager.get().playShoot(b.type);
                    }
                }
            }
        }

        for (Bullet blt : bullets) blt.update(delta);
        bullets.removeIf(blt -> blt.dead);

        for (FloatingText ft : floatingTexts) ft.update(delta);
        floatingTexts.removeIf(ft -> ft.dead);

        // Between-wave: flip back to waiting state + play clear sound
        if (waveManager.isBetweenWaves() && !waitingToStart) {
            waitingToStart = true;
            SoundManager.get().playWaveClear();
        }

        // Game over sound (one-shot)
        if (gameOver && !gameOverSoundPlayed) {
            gameOverSoundPlayed = true;
            SoundManager.get().playGameOver();
        }

        // All waves cleared → level complete
        if (waveManager.allWavesComplete && !levelComplete) {
            levelComplete = true;
            coins += levelConfig.clearBonus;
            LevelProgress.markComplete(level);
            if (!levelClearSoundPlayed) {
                levelClearSoundPlayed = true;
                SoundManager.get().playLevelClear();
            }
        }
    }

    private Bullet makeBullet(Building b, float fx, float fy, Enemy target) {
        Color c; float r;
        switch (b.type) {
            case CORNER_BOYS:    c = new Color(1.00f, 0.90f, 0.20f, 1f); r = 3f; break;
            case STASH_HOUSE:    c = new Color(0.55f, 1.00f, 0.40f, 1f); r = 3f; break;
            case TRAP_HOUSE:     c = new Color(0.85f, 0.30f, 1.00f, 1f); r = 4f; break;
            case MOLOTOV_CREW:   c = new Color(1.00f, 0.45f, 0.05f, 1f); r = 5f; break;
            case PIPE_BOMB:      c = new Color(1.00f, 0.35f, 0.10f, 1f); r = 7f; break;
            case DRUG_LAB:       c = new Color(1.00f, 0.20f, 0.90f, 1f); r = 6f; break;
            case LOOKOUT_TOWER:  c = new Color(1.00f, 0.90f, 0.20f, 1f); r = 5f; break;
            case GANG_HQ:        c = new Color(0.55f, 0.70f, 1.00f, 1f); r = 5f; break;
            case ARTILLERY:      c = new Color(0.70f, 0.70f, 0.80f, 1f); r = 8f; break;
            default:             c = Color.WHITE;                          r = 3f;
        }
        return new Bullet(fx, fy, target, b.getEffectiveDamage(), c, r, b.type);
    }

    private void applySafehouseBoosts() {
        for (int col = 0; col < COLS; col++)
            for (int row = 0; row < ROWS; row++)
                if (grid[col][row] != null) grid[col][row].safehouseBoosted = false;

        for (int sc = 0; sc < COLS; sc++) {
            for (int sr2 = 0; sr2 < ROWS; sr2++) {
                Building sh = grid[sc][sr2];
                if (sh == null || sh.type != BuildingType.SAFEHOUSE) continue;
                float hx = sh.getCX(), hy = sh.getCY(), range = sh.getEffectiveRange();
                for (int col = 0; col < COLS; col++) {
                    for (int row = 0; row < ROWS; row++) {
                        Building b = grid[col][row];
                        if (b == null || b == sh) continue;
                        float dx = b.getCX() - hx, dy = b.getCY() - hy;
                        if (dx * dx + dy * dy <= range * range) b.safehouseBoosted = true;
                    }
                }
            }
        }
    }

    // ── DRAW ───────────────────────────────────────────────────────────────────

    private void draw() {
        Gdx.gl.glClearColor(0.06f, 0.08f, 0.06f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        camera.update();
        sr.setProjectionMatrix(camera.combined);
        batch.setProjectionMatrix(camera.combined);

        sr.begin(ShapeRenderer.ShapeType.Filled);
        drawGrid();
        drawRoad();
        trapBase.render(sr);
        drawBuildings();
        drawEnemies();
        drawBullets();
        drawHUDBar();
        if (waitingToStart && !gameOver && !levelComplete) drawStartButton();
        if (showBuildMenu)                                  drawMenuShapes();
        if (showBuildMenu && hoveredBuildType != null && selCol >= 0 && selRow >= 0) drawBuildPreview();
        if (gameOver)                                       drawGameOverShapes();
        if (levelComplete)                                  drawLevelClearShapes();
        if (waveAnnounceTimer > 0)                          drawWaveAnnounceBg();
        sr.end();

        if (showBuildMenu && hoveredBuildType != null && selCol >= 0 && selRow >= 0) {
            sr.begin(ShapeRenderer.ShapeType.Line);
            drawBuildPreviewRing();
            sr.end();
        }

        batch.begin();
        drawHUDText();
        if (!showBuildMenu) drawCellLabels();
        if (waitingToStart && !gameOver && !levelComplete) drawStartButtonText();
        if (showBuildMenu)                                  drawMenuText();
        if (gameOver)                                       drawGameOverText();
        if (levelComplete)                                  drawLevelClearText();
        if (waveAnnounceTimer > 0)                          drawWaveAnnounceText();
        drawFloatingTexts();
        drawTrapBaseLabel();
        batch.end();
    }

    private void drawGrid() {
        for (int col = 0; col < COLS; col++) {
            for (int row = 0; row < ROWS; row++) {
                float x = col * CELL, y = row * CELL;
                if (isRoad[col + row * COLS]) continue;
                boolean sel = (col == selCol && row == selRow);
                if (grid[col][row] != null) {
                    sr.setColor(0.20f, 0.22f, 0.20f, 1f);
                } else {
                    sr.setColor(sel ? 0.22f : 0.13f, sel ? 0.26f : 0.17f, sel ? 0.22f : 0.13f, 1f);
                }
                sr.rect(x + 1f, y + 1f, CELL - 2f, CELL - 2f);
            }
        }
    }

    private void drawRoad() {
        float[][] wp = levelConfig.waypoints;
        sr.setColor(0.36f, 0.33f, 0.30f, 1f);
        for (int i = 0; i < wp.length - 1; i++) {
            float x1 = wp[i][0],   y1 = wp[i][1];
            float x2 = wp[i+1][0], y2 = wp[i+1][1];
            if (Math.abs(y2 - y1) < 1f) {
                float minX = Math.min(x1, x2) - 1f, maxX = Math.max(x1, x2) + 1f;
                sr.rect(minX, y1 - ROAD_HW, maxX - minX, ROAD_HW * 2f);
            } else {
                float minY = Math.min(y1, y2) - 1f, maxY = Math.max(y1, y2) + 1f;
                sr.rect(x1 - ROAD_HW, minY, ROAD_HW * 2f, maxY - minY);
            }
        }
        for (float[] pt : wp) {
            if (pt[0] < 0 || pt[0] > W || pt[1] < 0 || pt[1] > HUD_Y) continue;
            sr.circle(pt[0], pt[1], ROAD_HW + 1f);
        }

        // Edge markings
        sr.setColor(0.28f, 0.25f, 0.22f, 1f);
        for (int i = 0; i < wp.length - 1; i++) {
            float x1 = wp[i][0], y1 = wp[i][1];
            float x2 = wp[i+1][0], y2 = wp[i+1][1];
            float ew = 3f;
            if (Math.abs(y2 - y1) < 1f) {
                float minX = Math.min(x1, x2), maxX = Math.max(x1, x2);
                sr.rect(minX, y1 - ROAD_HW,      maxX - minX, ew);
                sr.rect(minX, y1 + ROAD_HW - ew, maxX - minX, ew);
            } else {
                float minY = Math.min(y1, y2), maxY = Math.max(y1, y2);
                sr.rect(x1 - ROAD_HW,      minY, ew, maxY - minY);
                sr.rect(x1 + ROAD_HW - ew, minY, ew, maxY - minY);
            }
        }

        // Dashed centre line
        sr.setColor(0.80f, 0.72f, 0.16f, 0.75f);
        for (int i = 0; i < wp.length - 1; i++) {
            float x1 = wp[i][0], y1 = wp[i][1];
            float x2 = wp[i+1][0], y2 = wp[i+1][1];
            if (Math.abs(y2 - y1) < 1f) {
                for (float dx = Math.min(x1,x2)+30f; dx < Math.max(x1,x2)-30f; dx += 50f)
                    sr.rect(dx, y1 - 2.5f, 28f, 5f);
            } else {
                for (float dy = Math.min(y1,y2)+30f; dy < Math.max(y1,y2)-30f; dy += 50f)
                    sr.rect(x1 - 2.5f, dy, 5f, 28f);
            }
        }
    }

    private void drawBuildings() {
        for (int col = 0; col < COLS; col++)
            for (int row = 0; row < ROWS; row++)
                if (grid[col][row] != null) grid[col][row].render(sr);

        if (selCol >= 0 && selRow >= 0) {
            float bx = selCol * CELL, by = selRow * CELL;
            sr.setColor(1f, 1f, 0.3f, 0.5f);
            float bw = 4f;
            sr.rect(bx, by, CELL, bw);
            sr.rect(bx, by + CELL - bw, CELL, bw);
            sr.rect(bx, by, bw, CELL);
            sr.rect(bx + CELL - bw, by, bw, CELL);
        }
    }

    private void drawEnemies()  { for (Enemy e : enemies) e.render(sr); }
    private void drawBullets()  { for (Bullet b : bullets) b.render(sr); }

    private void drawHUDBar() {
        sr.setColor(0.07f, 0.07f, 0.16f, 0.97f);
        sr.rect(0, HUD_Y, W, H - HUD_Y);
        sr.setColor(0.25f, 0.25f, 0.45f, 1f);
        sr.rect(0, HUD_Y, W, 2f);
        // Restart
        sr.setColor(0.50f, 0.15f, 0.15f, 1f);
        sr.rect(HUD_RESTART_X, HUD_Y + 8f, HUD_RESTART_W, HUD_RESTART_H);
        // Mute toggle
        boolean muted = SoundManager.get().isMuted();
        sr.setColor(muted ? 0.55f : 0.15f, muted ? 0.15f : 0.45f, 0.25f, 1f);
        sr.rect(W - 260f, HUD_Y + 8f, 110f, 36f);
        // Speed toggle
        sr.setColor(fastMode ? 0.85f : 0.30f, 0.35f, 0.10f, 1f);
        sr.rect(W - 130f, HUD_Y + 8f, 120f, 36f);
        // Upgrade / Sell
        Building sel = selectedBuilding();
        if (sel != null && sel.canUpgrade()) {
            sr.setColor(0.15f, 0.55f, 0.20f, 1f);
            sr.rect(650f, HUD_Y + 8f, 180f, 36f);
        }
        if (sel != null) {
            sr.setColor(0.60f, 0.10f, 0.10f, 1f);
            sr.rect(840f, HUD_Y + 8f, 120f, 36f);
        }
    }

    private void drawStartButton() {
        // Dark story card
        sr.setColor(0f, 0f, 0f, 0.85f);
        sr.rect(W * 0.5f - 300f, H * 0.5f - 130f, 600f, 270f);
        // Tier accent bar at top
        Color accent = tierAccent(level);
        sr.setColor(accent.r, accent.g, accent.b, 0.9f);
        sr.rect(W * 0.5f - 300f, H * 0.5f + 138f, 600f, 4f);

        if (waveManager.currentWave == 0) {
            // Initial: green START button
            sr.setColor(0.12f, 0.60f, 0.12f, 1f);
            sr.rect(W * 0.5f - 130f, H * 0.5f - 115f, 260f, 48f);
        } else {
            // Between waves: gold NEXT WAVE button
            sr.setColor(0.70f, 0.55f, 0.10f, 1f);
            sr.rect(NW_BTN_X, NW_BTN_Y, NW_BTN_W, NW_BTN_H);
        }
    }

    private Color tierAccent(int lvl) {
        if (lvl <= 5)  return new Color(0.20f, 0.80f, 0.25f, 1f);
        if (lvl <= 10) return new Color(0.85f, 0.78f, 0.08f, 1f);
        if (lvl <= 15) return new Color(0.90f, 0.45f, 0.08f, 1f);
        return               new Color(0.85f, 0.12f, 0.12f, 1f);
    }

    private void drawMenuShapes() {
        sr.setColor(0f, 0f, 0f, 0.65f);
        sr.rect(0, 0, W, H);
        sr.setColor(0.07f, 0.07f, 0.20f, 1f);
        sr.rect(MENU_X, MENU_Y, MENU_W, MENU_H);
        sr.setColor(0.30f, 0.30f, 0.55f, 1f);
        sr.rect(MENU_X, MENU_Y, MENU_W, 3f);
        sr.rect(MENU_X, MENU_Y + MENU_H - 3f, MENU_W, 3f);
        sr.rect(MENU_X, MENU_Y, 3f, MENU_H);
        sr.rect(MENU_X + MENU_W - 3f, MENU_Y, 3f, MENU_H);

        Set<BuildingType> unlocked = waveManager.getUnlocked();
        BuildingType[]    types    = BuildingType.values();
        for (int i = 0; i < types.length; i++) {
            BuildingType bt    = types[i];
            float        cx    = CARD_START_X + i * (CARD_W + CARD_GAP);
            boolean      locked  = !unlocked.contains(bt);
            boolean      afford  = coins >= bt.cost;

            if      (locked)  sr.setColor(0.17f, 0.17f, 0.17f, 1f);
            else if (!afford) sr.setColor(0.25f, 0.08f, 0.08f, 1f);
            else              sr.setColor(bt.color.r * 0.40f, bt.color.g * 0.40f, bt.color.b * 0.40f, 1f);
            sr.rect(cx, CARD_START_Y, CARD_W, CARD_H);

            if (!locked) {
                float bw = 44f, bh = 64f;
                float bx = cx + (CARD_W - bw) * 0.5f;
                float by = CARD_START_Y + 48f;
                sr.setColor(bt.color);
                sr.rect(bx, by, bw, bh);
                sr.setColor(bt.color.r * 0.50f, bt.color.g * 0.50f, bt.color.b * 0.50f, 1f);
                sr.rect(bx - 3f, by + bh - 8f, bw + 6f, 8f);
                sr.setColor(0.85f, 0.93f, 1f, 0.85f);
                sr.rect(bx + 6f,  by + 14f, 9f, 8f);
                sr.rect(bx + 28f, by + 14f, 9f, 8f);
                sr.rect(bx + 6f,  by + 36f, 9f, 8f);
                sr.rect(bx + 28f, by + 36f, 9f, 8f);
            }
        }
    }

    private void drawGameOverShapes() {
        sr.setColor(0f, 0f, 0f, 0.76f);
        sr.rect(0, 0, W, H);
        sr.setColor(0.60f, 0.07f, 0.07f, 1f);
        sr.rect(W * 0.5f - 220f, H * 0.5f - 68f, 440f, 115f);
        sr.setColor(0.12f, 0.55f, 0.18f, 1f);
        sr.rect(GO_RETRY_X, GO_BTN_Y, GO_BTN_W, GO_BTN_H);
        sr.setColor(0.15f, 0.25f, 0.55f, 1f);
        sr.rect(GO_MENU_X,  GO_BTN_Y, GO_BTN_W, GO_BTN_H);
    }

    private void drawLevelClearShapes() {
        sr.setColor(0f, 0f, 0f, 0.70f);
        sr.rect(0, 0, W, H);
        sr.setColor(0.10f, 0.50f, 0.12f, 1f);
        sr.rect(W * 0.5f - 240f, H * 0.5f - 68f, 480f, 120f);
        sr.setColor(0.12f, 0.55f, 0.18f, 1f);
        sr.rect(LC_NEXT_X, LC_BTN_Y, LC_BTN_W, LC_BTN_H);
        sr.setColor(0.15f, 0.25f, 0.55f, 1f);
        sr.rect(LC_MENU_X, LC_BTN_Y, LC_BTN_W, LC_BTN_H);
    }

    private void drawBuildPreview() {
        float cx = selCol * CELL + CELL * 0.5f;
        float cy = selRow * CELL + CELL * 0.5f;
        float range = hoveredBuildType.getRange(1);
        Color c = hoveredBuildType.color;

        // Filled range area
        sr.setColor(c.r, c.g, c.b, 0.10f);
        sr.circle(cx, cy, range);

        // Ghost building body
        float fpH = 25f;
        float fp  = fpH * 2f;
        sr.setColor(c.r, c.g, c.b, 0.55f);
        sr.rect(cx - fpH, cy - fpH, fp, fp);
        sr.setColor(c.r * 0.60f, c.g * 0.60f, c.b * 0.60f, 0.55f);
        float bw = 4f;
        sr.rect(cx - fpH,       cy - fpH,      fp, bw);
        sr.rect(cx - fpH,       cy + fpH - bw, fp, bw);
        sr.rect(cx - fpH,       cy - fpH,      bw, fp);
        sr.rect(cx + fpH - bw,  cy - fpH,      bw, fp);
    }

    private void drawBuildPreviewRing() {
        float cx = selCol * CELL + CELL * 0.5f;
        float cy = selRow * CELL + CELL * 0.5f;
        Color c = hoveredBuildType.color;
        sr.setColor(c.r, c.g, c.b, 0.80f);
        sr.circle(cx, cy, hoveredBuildType.getRange(1));
    }

    private void drawWaveAnnounceBg() {
        float alpha = Math.min(1f, waveAnnounceTimer * 1.5f);
        sr.setColor(0f, 0f, 0f, 0.55f * alpha);
        sr.rect(W * 0.5f - 300f, H * 0.5f - 35f, 600f, 62f);
    }

    private void drawHUDText() {
        float ty = HUD_Y + 36f;
        font.setColor(Color.WHITE);
        font.draw(batch, "Level: " + level, 18f, ty);

        font.setColor(Color.YELLOW);
        font.draw(batch, "$" + coins, 190f, ty);

        float hpPct = trapBase.getHpPercent();
        if      (hpPct > 0.6f) font.setColor(0.20f, 0.85f, 0.20f, 1f);
        else if (hpPct > 0.3f) font.setColor(0.90f, 0.75f, 0.10f, 1f);
        else                   font.setColor(0.90f, 0.15f, 0.15f, 1f);
        font.draw(batch, "Base: " + trapBase.hp + "/" + TrapBase.MAX_HP, 330f, ty);

        // Wave counter
        if (waveManager.currentWave > 0) {
            font.setColor(new Color(0.80f, 0.80f, 1.00f, 1f));
            font.draw(batch, "Wave: " + waveManager.currentWave + "/" + waveManager.totalWaves,
                    18f, ty - 22f);
            font.setColor(new Color(0.75f, 0.75f, 0.75f, 1f));
            font.draw(batch, "Killed: " + enemiesKilled, 190f, ty - 22f);
        }

        Building sel = selectedBuilding();
        if (sel != null && !showBuildMenu) {
            font.setColor(sel.type.color);
            font.draw(batch, sel.type.displayName + "  Lv." + sel.level, 560f, ty);
            font.setColor(Color.LIGHT_GRAY);
            if (sel.type.isAttacker()) {
                font.draw(batch, "DMG:" + sel.getEffectiveDamage()
                        + " RNG:" + (int)sel.getEffectiveRange()
                        + " FR:"  + String.format("%.2f", sel.getEffectiveFireRate()) + "/s",
                        560f, ty - 22f);
            } else if (sel.type.isSupport()) {
                font.draw(batch, "Aura RNG:" + (int)sel.getEffectiveRange() + "  (+40% fire rate)", 560f, ty - 22f);
            } else if (sel.type.isEconomy()) {
                font.draw(batch, "Income: $20/$35/$55 per 5s", 560f, ty - 22f);
            }
            if (sel.canUpgrade()) {
                font.setColor(Color.GREEN);
                font.draw(batch, "Upgrade  $" + sel.getUpgradeCost(), 658f, ty);
            }
            font.setColor(new Color(1f, 0.4f, 0.4f, 1f));
            font.draw(batch, "Sell $" + sel.getSellValue(), 848f, ty);
        } else if (!showBuildMenu) {
            font.setColor(new Color(0.55f, 0.55f, 0.65f, 1f));
            font.draw(batch, "Tap a block to build", 560f, ty);
        }

        font.setColor(new Color(1f, 0.55f, 0.55f, 1f));
        font.draw(batch, "Restart", HUD_RESTART_X + 14f, ty);

        boolean muted = SoundManager.get().isMuted();
        font.setColor(muted ? new Color(1f, 0.4f, 0.4f, 1f) : new Color(0.4f, 1f, 0.6f, 1f));
        font.draw(batch, muted ? "SFX OFF" : "SFX ON", W - 252f, ty);

        font.setColor(fastMode ? Color.ORANGE : Color.LIGHT_GRAY);
        font.draw(batch, fastMode ? ">> 2x" : "1x", W - 122f, ty);
    }

    private void drawTrapBaseLabel() {
        font.setColor(new Color(1f, 0.80f, 0.20f, 0.85f));
        layout.setText(font, "TRAP BASE");
        font.draw(batch, "TRAP BASE", TrapBase.CX - layout.width * 0.5f, TrapBase.CY + 60f);
    }

    private void drawCellLabels() {
        font.setColor(new Color(0.40f, 0.45f, 0.40f, 1f));
        for (int col = 0; col < COLS; col++) {
            for (int row = 0; row < ROWS; row++) {
                if (isRoad[col + row * COLS] || grid[col][row] != null) continue;
                float cx = col * CELL + CELL * 0.5f;
                float cy = row * CELL + CELL * 0.5f;
                font.draw(batch, "+", cx - 6f, cy + 8f);
            }
        }
        font.setColor(Color.WHITE);
        for (int col = 0; col < COLS; col++) {
            for (int row = 0; row < ROWS; row++) {
                Building b = grid[col][row];
                if (b == null) continue;
                layout.setText(font, b.type.displayName);
                float lx = b.getCX() - layout.width * 0.5f;
                float ly = (row + 1) * CELL + 14f;
                if (ly < HUD_Y) font.draw(batch, b.type.displayName, lx, ly);
            }
        }
    }

    private void drawStartButtonText() {
        float cx = W * 0.5f;

        if (waveManager.currentWave == 0) {
            // Level intro card
            String actLabel = actName(level);
            font.setColor(new Color(0.55f, 0.80f, 0.55f, 1f));
            layout.setText(font, actLabel);
            font.draw(batch, actLabel, cx - layout.width * 0.5f, H * 0.5f + 120f);

            String title = "Level " + level + ":  " + levelConfig.title;
            bigFont.setColor(Color.WHITE);
            layout.setText(bigFont, title);
            bigFont.draw(batch, title, cx - layout.width * 0.5f, H * 0.5f + 82f);

            String quote = "\"" + levelConfig.subtitle + "\"";
            font.setColor(new Color(0.75f, 0.75f, 0.75f, 1f));
            layout.setText(font, quote);
            font.draw(batch, quote, cx - layout.width * 0.5f, H * 0.5f + 30f);

            String waves = levelConfig.totalWaves + " waves";
            font.setColor(new Color(0.60f, 0.80f, 1.00f, 1f));
            layout.setText(font, waves);
            font.draw(batch, waves, cx - layout.width * 0.5f, H * 0.5f - 56f);

            // START button text
            font.setColor(Color.WHITE);
            layout.setText(font, "START");
            font.draw(batch, "START",
                    cx - layout.width * 0.5f,
                    H * 0.5f - 91f + layout.height * 0.5f);
        } else {
            // Between-wave card
            String waveDone = "WAVE " + waveManager.currentWave + " CLEARED";
            bigFont.setColor(new Color(1f, 0.85f, 0.20f, 1f));
            layout.setText(bigFont, waveDone);
            bigFont.draw(batch, waveDone, cx - layout.width * 0.5f, H * 0.5f + 90f);

            int remaining = waveManager.totalWaves - waveManager.currentWave;
            String sub = remaining + " wave" + (remaining == 1 ? "" : "s") + " remaining";
            font.setColor(new Color(0.75f, 0.75f, 0.75f, 1f));
            layout.setText(font, sub);
            font.draw(batch, sub, cx - layout.width * 0.5f, H * 0.5f + 34f);

            String next = "WAVE " + (waveManager.currentWave + 1) + " / " + waveManager.totalWaves;
            font.setColor(new Color(0.60f, 0.80f, 1.00f, 1f));
            layout.setText(font, next);
            font.draw(batch, next, cx - layout.width * 0.5f, H * 0.5f - 42f);

            // NEXT WAVE button text
            font.setColor(Color.WHITE);
            String btnTxt = "LAUNCH WAVE " + (waveManager.currentWave + 1);
            layout.setText(font, btnTxt);
            font.draw(batch, btnTxt,
                    NW_BTN_X + (NW_BTN_W - layout.width) * 0.5f,
                    NW_BTN_Y + NW_BTN_H * 0.5f + layout.height * 0.5f);
        }
    }

    private String actName(int lvl) {
        if (lvl <= 5)  return "ACT 1 - GETTING STARTED";
        if (lvl <= 10) return "ACT 2 - EXPANSION";
        if (lvl <= 15) return "ACT 3 - CRACKDOWN";
        return                "ACT 4 - ALL-OUT WAR";
    }

    private void drawMenuText() {
        Set<BuildingType> unlocked = waveManager.getUnlocked();
        BuildingType[]    types    = BuildingType.values();

        font.setColor(Color.WHITE);
        font.draw(batch, "Build  (tap outside to close)", MENU_X + 18f, MENU_Y + MENU_H - 12f);

        for (int i = 0; i < types.length; i++) {
            BuildingType bt     = types[i];
            float        cx     = CARD_START_X + i * (CARD_W + CARD_GAP);
            boolean      locked  = !unlocked.contains(bt);
            boolean      afford  = coins >= bt.cost;

            // Name (abbreviated to fit card)
            cardFont.setColor(locked ? Color.GRAY : Color.WHITE);
            String name = shortCardName(bt);
            layout.setText(cardFont, name);
            cardFont.draw(batch, name, cx + (CARD_W - layout.width) * 0.5f, CARD_START_Y + CARD_H - 6f);

            // Cost
            cardFont.setColor((!locked && afford) ? Color.YELLOW : new Color(1f, 0.35f, 0.35f, 1f));
            String costStr = "$" + bt.cost;
            layout.setText(cardFont, costStr);
            cardFont.draw(batch, costStr, cx + (CARD_W - layout.width) * 0.5f, CARD_START_Y + 24f);

            if (locked) {
                cardFont.setColor(new Color(1f, 0.28f, 0.28f, 1f));
                layout.setText(cardFont, "LOCKED");
                cardFont.draw(batch, "LOCKED",
                        cx + (CARD_W - layout.width) * 0.5f, CARD_START_Y + CARD_H * 0.5f + 6f);
            } else {
                cardFont.setColor(Color.LIGHT_GRAY);
                cardFont.draw(batch, "D " + bt.baseDamage,     cx + 4f, CARD_START_Y + 162f);
                cardFont.draw(batch, "R " + (int)bt.baseRange, cx + 4f, CARD_START_Y + 147f);
                String fr = bt.baseFireRate == 0
                        ? (bt.isEconomy() ? "Income" : "Aura")
                        : bt.baseFireRate + "/s";
                cardFont.draw(batch, fr, cx + 4f, CARD_START_Y + 132f);
            }
        }
    }

    private String shortCardName(BuildingType bt) {
        switch (bt) {
            case CORNER_BOYS:     return "Corner Boys";
            case STASH_HOUSE:     return "Stash House";
            case TRAP_HOUSE:      return "Trap House";
            case MOLOTOV_CREW:    return "Molotov";
            case PIPE_BOMB:       return "Pipe Bomb";
            case DRUG_LAB:        return "Drug Lab";
            case SAFEHOUSE:       return "Safehouse";
            case MONEY_LAUNDERER: return "Launderer";
            case FRONT_OPERATION: return "Front Op.";
            case LOOKOUT_TOWER:   return "Lookout";
            case GANG_HQ:         return "Gang HQ";
            case ARTILLERY:       return "Artillery";
            default:              return bt.displayName;
        }
    }

    private void drawGameOverText() {
        bigFont.setColor(Color.WHITE);
        layout.setText(bigFont, "BUSTED");
        bigFont.draw(batch, "BUSTED", W * 0.5f - layout.width * 0.5f, H * 0.5f + 30f);
        font.setColor(Color.LIGHT_GRAY);
        String s = "Level " + level + "  |  Wave " + waveManager.currentWave
                + "/" + waveManager.totalWaves + "  |  $" + coins;
        layout.setText(font, s);
        font.draw(batch, s, W * 0.5f - layout.width * 0.5f, H * 0.5f - 32f);
        font.setColor(Color.WHITE);
        centreBtn(font, "RETRY", GO_RETRY_X, GO_BTN_Y, GO_BTN_W, GO_BTN_H);
        centreBtn(font, "MENU",  GO_MENU_X,  GO_BTN_Y, GO_BTN_W, GO_BTN_H);
    }

    private void drawLevelClearText() {
        String title = level == 20 ? "YOU WIN!" : "LEVEL CLEAR!";
        bigFont.setColor(Color.WHITE);
        layout.setText(bigFont, title);
        bigFont.draw(batch, title, W * 0.5f - layout.width * 0.5f, H * 0.5f + 32f);
        font.setColor(Color.YELLOW);
        String bonus = "Clear bonus: +$" + levelConfig.clearBonus + "   Cash: $" + coins;
        layout.setText(font, bonus);
        font.draw(batch, bonus, W * 0.5f - layout.width * 0.5f, H * 0.5f - 28f);
        font.setColor(Color.WHITE);
        String nextLbl = level == 20 ? "FINISH" : "NEXT LEVEL";
        centreBtn(font, nextLbl, LC_NEXT_X, LC_BTN_Y, LC_BTN_W, LC_BTN_H);
        centreBtn(font, "MENU",  LC_MENU_X, LC_BTN_Y, LC_BTN_W, LC_BTN_H);
    }

    private void centreBtn(BitmapFont f, String text, float bx, float by, float bw, float bh) {
        layout.setText(f, text);
        f.draw(batch, text, bx + (bw - layout.width) * 0.5f, by + bh * 0.5f + layout.height * 0.5f);
    }

    private void drawWaveAnnounceText() {
        float alpha = Math.min(1f, waveAnnounceTimer * 1.5f);
        bigFont.setColor(1f, 0.22f, 0.22f, alpha);
        String wt = (waveManager.currentWave == 1)
                ? "LEVEL " + level + "  -  WAVE 1 / " + waveManager.totalWaves
                : "WAVE " + waveManager.currentWave + " / " + waveManager.totalWaves + "  -  INCOMING";
        layout.setText(bigFont, wt);
        bigFont.draw(batch, wt, W * 0.5f - layout.width * 0.5f, H * 0.5f + 18f);
    }

    private void drawFloatingTexts() {
        for (FloatingText ft : floatingTexts) {
            float alpha = ft.life / ft.maxLife;
            font.setColor(ft.r, ft.g, ft.b, alpha);
            font.draw(batch, ft.text, ft.x, ft.y);
        }
    }

    // ── INPUT ──────────────────────────────────────────────────────────────────

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        Vector2 wp = viewport.unproject(new Vector2(screenX, screenY));
        float wx = wp.x, wy = wp.y;

        // Level clear
        if (levelComplete) {
            if (wx >= LC_NEXT_X && wx <= LC_NEXT_X + LC_BTN_W
             && wy >= LC_BTN_Y  && wy <= LC_BTN_Y  + LC_BTN_H) {
                if (level < 20) game.setScreen(new GameScreen(game, level + 1));
                else            game.setScreen(new LevelSelectScreen(game));
            } else if (wx >= LC_MENU_X && wx <= LC_MENU_X + LC_BTN_W
                    && wy >= LC_BTN_Y  && wy <= LC_BTN_Y  + LC_BTN_H) {
                game.setScreen(new LevelSelectScreen(game));
            }
            return true;
        }

        // Game over
        if (gameOver) {
            if (wx >= GO_RETRY_X && wx <= GO_RETRY_X + GO_BTN_W
             && wy >= GO_BTN_Y   && wy <= GO_BTN_Y   + GO_BTN_H) {
                resetGame();
            } else if (wx >= GO_MENU_X && wx <= GO_MENU_X + GO_BTN_W
                    && wy >= GO_BTN_Y  && wy <= GO_BTN_Y  + GO_BTN_H) {
                game.setScreen(new LevelSelectScreen(game));
            }
            return true;
        }

        // HUD restart
        if (wx >= HUD_RESTART_X && wx <= HUD_RESTART_X + HUD_RESTART_W
         && wy >= HUD_Y + 8f    && wy <= HUD_Y + 8f + HUD_RESTART_H) {
            resetGame();
            return true;
        }

        // Mute toggle
        if (wx >= W - 260f && wx <= W - 150f && wy >= HUD_Y + 8f && wy <= HUD_Y + 44f) {
            SoundManager.get().toggleMute();
            return true;
        }
        // Speed toggle
        if (wx > W - 130f && wy > HUD_Y + 8f) { fastMode = !fastMode; return true; }

        // HUD upgrade / sell
        if (wy > HUD_Y && !showBuildMenu) {
            Building sel = selectedBuilding();
            if (sel != null) {
                if (sel.canUpgrade() && wx >= 650f && wx <= 830f) {
                    int cost = sel.getUpgradeCost();
                    if (coins >= cost) { coins -= cost; sel.upgrade(); }
                    return true;
                }
                if (wx >= 840f && wx <= 960f) {
                    coins += sel.getSellValue();
                    grid[sel.col][sel.row] = null;
                    selCol = -1; selRow = -1;
                    return true;
                }
            }
        }

        // Start / next-wave button
        if (waitingToStart && !gameOver && !levelComplete) {
            if (waveManager.currentWave == 0) {
                // Initial START button
                float bx = W * 0.5f - 130f, by = H * 0.5f - 115f;
                if (wx >= bx && wx <= bx + 260f && wy >= by && wy <= by + 48f) {
                    waitingToStart = false;
                    waveManager.startNextWave();
                    waveAnnounceTimer = WAVE_ANNOUNCE_DUR;
                    SoundManager.get().playWaveIncoming();
                    return true;
                }
            } else {
                // NEXT WAVE button
                if (wx >= NW_BTN_X && wx <= NW_BTN_X + NW_BTN_W
                 && wy >= NW_BTN_Y && wy <= NW_BTN_Y + NW_BTN_H) {
                    waitingToStart = false;
                    waveManager.startNextWave();
                    waveAnnounceTimer = WAVE_ANNOUNCE_DUR;
                    SoundManager.get().playWaveIncoming();
                    return true;
                }
            }
        }

        // Build menu card tap
        if (showBuildMenu) {
            Set<BuildingType> unlocked = waveManager.getUnlocked();
            BuildingType[]    types    = BuildingType.values();
            for (int i = 0; i < types.length; i++) {
                float cx = CARD_START_X + i * (CARD_W + CARD_GAP);
                if (wx >= cx && wx <= cx + CARD_W && wy >= CARD_START_Y && wy <= CARD_START_Y + CARD_H) {
                    BuildingType bt = types[i];
                    if (unlocked.contains(bt) && coins >= bt.cost && selCol >= 0) {
                        coins -= bt.cost;
                        grid[selCol][selRow] = new Building(bt, selCol, selRow);
                        SoundManager.get().playClick();
                    }
                    showBuildMenu = false; hoveredBuildType = null;
                    selCol = -1; selRow = -1;
                    return true;
                }
            }
            showBuildMenu = false; hoveredBuildType = null;
            selCol = -1; selRow = -1;
            return true;
        }

        // Tap a grid cell (allowed even while waiting to start — enables pre-wave building)
        if (wy < HUD_Y) {
            int col = (int)(wx / CELL);
            int row = (int)(wy / CELL);
            if (col >= 0 && col < COLS && row >= 0 && row < ROWS) {
                if (isRoad[col + row * COLS]) { selCol = -1; selRow = -1; return false; }
                selCol = col; selRow = row;
                if (grid[col][row] == null) showBuildMenu = true;
                return true;
            }
        }

        selCol = -1; selRow = -1;
        return false;
    }

    @Override
    public boolean mouseMoved(int screenX, int screenY) {
        if (!showBuildMenu) { hoveredBuildType = null; return false; }
        Vector2 wp = viewport.unproject(new Vector2(screenX, screenY));
        float wx = wp.x, wy = wp.y;
        hoveredBuildType = null;
        Set<BuildingType> unlocked = waveManager.getUnlocked();
        BuildingType[] types = BuildingType.values();
        for (int i = 0; i < types.length; i++) {
            float cx = CARD_START_X + i * (CARD_W + CARD_GAP);
            if (wx >= cx && wx <= cx + CARD_W && wy >= CARD_START_Y && wy <= CARD_START_Y + CARD_H) {
                if (unlocked.contains(types[i])) hoveredBuildType = types[i];
                break;
            }
        }
        return false;
    }

    private Building selectedBuilding() {
        if (selCol < 0 || selRow < 0) return null;
        return grid[selCol][selRow];
    }

    private void resetGame() {
        coins                 = levelConfig.startCoins;
        gameOver              = false;
        levelComplete         = false;
        gameOverSoundPlayed   = false;
        levelClearSoundPlayed = false;
        grid              = new Building[COLS][ROWS];
        enemies.clear();
        bullets.clear();
        floatingTexts.clear();
        trapBase          = new TrapBase();
        waveManager       = new WaveManager(levelConfig.waypoints, levelConfig, level);
        waitingToStart    = true;
        enemiesKilled     = 0;
        waveAnnounceTimer = 0f;
        selCol = -1; selRow = -1;
        showBuildMenu    = false;
        hoveredBuildType = null;
        fastMode         = false;
    }

    // ── HELPERS ───────────────────────────────────────────────────────────────

    private static float distToSeg(float px, float py,
                                    float x1, float y1, float x2, float y2) {
        float dx = x2 - x1, dy = y2 - y1;
        float lenSq = dx * dx + dy * dy;
        float t = lenSq == 0 ? 0 : Math.max(0, Math.min(1, ((px-x1)*dx + (py-y1)*dy) / lenSq));
        float ex = px - (x1 + t * dx), ey = py - (y1 + t * dy);
        return (float) Math.sqrt(ex * ex + ey * ey);
    }

    // ── SCREEN BOILERPLATE ────────────────────────────────────────────────────

    @Override public void resize(int w, int h) { viewport.update(w, h, true); }
    @Override public void pause()  {}
    @Override public void resume() {}
    @Override public void hide()   { Gdx.input.setInputProcessor(null); }
    @Override public void dispose() {
        sr.dispose(); batch.dispose();
        font.dispose(); bigFont.dispose(); cardFont.dispose();
    }
}
