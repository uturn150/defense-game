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

public class LevelSelectScreen extends InputAdapter implements Screen {

    private static final float W = 1280f, H = 720f;

    // Snake-path grid: 5 per row, 4 rows
    private static final int   PER_ROW  = 5;
    private static final float NODE_R   = 34f;
    private static final float H_SPACE  = 200f;
    private static final float V_SPACE  = 155f;
    private static final float START_X  = 190f;
    private static final float START_Y  = 115f;

    // Reset button (bottom-right corner)
    private static final float RESET_W = 140f, RESET_H = 32f;
    private static final float RESET_X = W - RESET_W - 12f, RESET_Y = 10f;

    private final CityDefense game;
    private OrthographicCamera camera;
    private FitViewport        viewport;
    private ShapeRenderer      sr;
    private SpriteBatch        batch;
    private BitmapFont         bigFont, font, smallFont;
    private GlyphLayout        layout = new GlyphLayout();

    public LevelSelectScreen(CityDefense game) {
        this.game = game;
    }

    @Override
    public void show() {
        camera   = new OrthographicCamera();
        viewport = new FitViewport(W, H, camera);
        sr       = new ShapeRenderer();
        batch    = new SpriteBatch();

        bigFont = new BitmapFont();
        bigFont.getData().setScale(2.8f);

        font = new BitmapFont();
        font.getData().setScale(1.4f);

        smallFont = new BitmapFont();
        smallFont.getData().setScale(1.0f);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        Gdx.input.setInputProcessor(this);
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0.05f, 0.07f, 0.05f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        camera.update();
        sr.setProjectionMatrix(camera.combined);
        batch.setProjectionMatrix(camera.combined);

        int highest = LevelProgress.getHighestUnlocked();

        sr.begin(ShapeRenderer.ShapeType.Filled);
        drawPaths(highest);
        drawNodes(highest);
        // Reset button
        sr.setColor(0.25f, 0.10f, 0.10f, 1f);
        sr.rect(RESET_X, RESET_Y, RESET_W, RESET_H);
        sr.end();

        batch.begin();
        drawTitle();
        drawNodeLabels(highest);
        smallFont.setColor(new Color(0.75f, 0.40f, 0.40f, 1f));
        layout.setText(smallFont, "Reset Progress");
        smallFont.draw(batch, "Reset Progress",
                RESET_X + (RESET_W - layout.width) * 0.5f,
                RESET_Y + RESET_H * 0.5f + layout.height * 0.5f);
        batch.end();
    }

    private void drawTitle() {
        bigFont.setColor(new Color(1f, 0.85f, 0.20f, 1f));
        layout.setText(bigFont, "CITY DEFENSE");
        bigFont.draw(batch, "CITY DEFENSE", W * 0.5f - layout.width * 0.5f, H - 18f);

        font.setColor(new Color(0.65f, 0.75f, 0.65f, 1f));
        layout.setText(font, "SELECT LEVEL");
        font.draw(batch, "SELECT LEVEL", W * 0.5f - layout.width * 0.5f, H - 68f);
    }

    private void drawPaths(int highest) {
        for (int lvl = 1; lvl < 20; lvl++) {
            float x1 = nodeX(lvl),     y1 = nodeY(lvl);
            float x2 = nodeX(lvl + 1), y2 = nodeY(lvl + 1);
            if (lvl < highest) {
                sr.setColor(0.30f, 0.55f, 0.30f, 1f);
            } else {
                sr.setColor(0.20f, 0.22f, 0.20f, 1f);
            }
            // Draw thick line as a series of rectangles approximation
            float dx = x2 - x1, dy = y2 - y1;
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            int   steps = (int)(len / 6f);
            for (int s = 0; s <= steps; s++) {
                float t = (float) s / steps;
                float px = x1 + t * dx, py = y1 + t * dy;
                sr.rect(px - 3f, py - 3f, 6f, 6f);
            }
        }
    }

    private void drawNodes(int highest) {
        for (int lvl = 1; lvl <= 20; lvl++) {
            float cx = nodeX(lvl), cy = nodeY(lvl);
            boolean unlocked  = lvl <= highest;
            boolean completed = lvl < highest;

            Color fill;
            if (!unlocked) {
                fill = new Color(0.15f, 0.15f, 0.15f, 1f);
            } else if (completed) {
                fill = tierColor(lvl, 0.6f);
            } else {
                fill = tierColor(lvl, 1.0f);
            }
            sr.setColor(fill);
            sr.circle(cx, cy, NODE_R, 24);

            // Border
            if (unlocked && !completed) {
                sr.setColor(1f, 1f, 1f, 0.8f);
            } else {
                sr.setColor(0f, 0f, 0f, 0.4f);
            }
            sr.circle(cx, cy, NODE_R + 2f, 24);
            sr.setColor(fill);
            sr.circle(cx, cy, NODE_R, 24);

            // Completed star dot
            if (completed) {
                sr.setColor(1f, 0.95f, 0.20f, 1f);
                sr.circle(cx, cy + NODE_R + 8f, 6f, 8);
            }
        }
    }

    private void drawNodeLabels(int highest) {
        for (int lvl = 1; lvl <= 20; lvl++) {
            float cx = nodeX(lvl), cy = nodeY(lvl);
            boolean unlocked = lvl <= highest;

            if (!unlocked) {
                font.setColor(0.35f, 0.35f, 0.35f, 1f);
                layout.setText(font, "?");
                font.draw(batch, "?", cx - layout.width * 0.5f, cy + layout.height * 0.5f);
            } else {
                font.setColor(Color.WHITE);
                String lbl = String.valueOf(lvl);
                layout.setText(font, lbl);
                font.draw(batch, lbl, cx - layout.width * 0.5f, cy + layout.height * 0.5f);

                // Level title below node
                LevelConfig cfg = LevelConfig.LEVELS[lvl - 1];
                smallFont.setColor(new Color(0.75f, 0.75f, 0.75f, 1f));
                layout.setText(smallFont, cfg.title);
                float tx = cx - layout.width * 0.5f;
                float ty = cy - NODE_R - 6f;
                smallFont.draw(batch, cfg.title, tx, ty);
            }
        }
    }

    private Color tierColor(int lvl, float brightness) {
        float b = brightness;
        if      (lvl <= 5)  return new Color(0.15f * b, 0.80f * b, 0.20f * b, 1f);
        else if (lvl <= 10) return new Color(0.85f * b, 0.78f * b, 0.08f * b, 1f);
        else if (lvl <= 15) return new Color(0.90f * b, 0.45f * b, 0.08f * b, 1f);
        else                return new Color(0.85f * b, 0.12f * b, 0.12f * b, 1f);
    }

    private static float nodeX(int lvl) {
        int idx = lvl - 1;
        int row = idx / PER_ROW;
        int col = idx % PER_ROW;
        return (row % 2 == 0)
                ? START_X + col * H_SPACE
                : START_X + (PER_ROW - 1 - col) * H_SPACE;
    }

    private static float nodeY(int lvl) {
        int row = (lvl - 1) / PER_ROW;
        return START_Y + row * V_SPACE;
    }

    @Override
    public boolean touchDown(int sx, int sy, int pointer, int button) {
        Vector2 wp = viewport.unproject(new Vector2(sx, sy));
        float wx = wp.x, wy = wp.y;

        // Reset progress button
        if (wx >= RESET_X && wx <= RESET_X + RESET_W && wy >= RESET_Y && wy <= RESET_Y + RESET_H) {
            LevelProgress.resetProgress();
            return true;
        }

        // Level nodes
        int highest = LevelProgress.getHighestUnlocked();
        for (int lvl = 1; lvl <= 20; lvl++) {
            if (!LevelProgress.isUnlocked(lvl)) continue;
            float dx = wx - nodeX(lvl), dy = wy - nodeY(lvl);
            if (dx * dx + dy * dy <= NODE_R * NODE_R) {
                game.setScreen(new GameScreen(game, lvl));
                return true;
            }
        }
        return false;
    }

    @Override public void resize(int w, int h) { viewport.update(w, h, true); }
    @Override public void pause()   {}
    @Override public void resume()  {}
    @Override public void hide()    {}

    @Override
    public void dispose() {
        sr.dispose();
        batch.dispose();
        bigFont.dispose();
        font.dispose();
        smallFont.dispose();
    }
}
