package com.citydefense.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Procedurally generates and caches all game sounds as WAV files in the system
 * temp directory, then loads them through LibGDX's audio system.
 * No external audio assets required.
 */
public class SoundManager {

    private static SoundManager instance;

    private static final int SR = 22050; // sample rate
    private static final double PI2 = Math.PI * 2;

    // Sounds
    private Sound sShootLight;
    private Sound sShootMed;
    private Sound sShootHeavy;
    private Sound sShootFire;
    private Sound sEnemyDie;
    private Sound sBaseHit;
    private Sound sWaveIncoming;
    private Sound sWaveClear;
    private Sound sLevelClear;
    private Sound sGameOver;
    private Sound sCoin;
    private Sound sClick;

    // Throttle cooldowns (seconds)
    private float shootCooldown     = 0f;
    private float dieCooldown       = 0f;
    private float hitCooldown       = 0f;
    private float baseShootCooldown = 0f;

    private boolean muted = false;

    private SoundManager() {}

    public static SoundManager get() {
        if (instance == null) {
            instance = new SoundManager();
            instance.load();
        }
        return instance;
    }

    /** Call once per frame with game delta to keep throttle timers ticking. */
    public void update(float delta) {
        shootCooldown     = Math.max(0f, shootCooldown     - delta);
        dieCooldown       = Math.max(0f, dieCooldown       - delta);
        hitCooldown       = Math.max(0f, hitCooldown       - delta);
        baseShootCooldown = Math.max(0f, baseShootCooldown - delta);
    }

    public boolean isMuted() { return muted; }
    public void toggleMute() { muted = !muted; }

    // ── Playback API ──────────────────────────────────────────────────────────

    public void playShoot(BuildingType type) {
        if (muted || shootCooldown > 0) return;
        shootCooldown = 0.055f;
        float vol = 0.45f;
        switch (type) {
            case CORNER_BOYS:
            case STASH_HOUSE:    play(sShootLight, vol); break;
            case TRAP_HOUSE:
            case LOOKOUT_TOWER:
            case GANG_HQ:
            case DRUG_LAB:       play(sShootMed, vol);   break;
            case MOLOTOV_CREW:   play(sShootFire, vol);  break;
            case ARTILLERY:
            case PIPE_BOMB:      play(sShootHeavy, vol); break;
            default:             play(sShootLight, vol * 0.7f); break;
        }
    }

    public void playEnemyDie() {
        if (muted || dieCooldown > 0) return;
        dieCooldown = 0.07f;
        play(sEnemyDie, 0.50f);
    }

    public void playBaseHit() {
        if (muted || hitCooldown > 0) return;
        hitCooldown = 0.18f;
        play(sBaseHit, 0.65f);
    }

    public void playWaveIncoming() {
        if (muted) return;
        play(sWaveIncoming, 0.55f);
    }

    public void playWaveClear() {
        if (muted) return;
        play(sWaveClear, 0.60f);
    }

    public void playLevelClear() {
        if (muted) return;
        play(sLevelClear, 0.65f);
    }

    public void playGameOver() {
        if (muted) return;
        play(sGameOver, 0.65f);
    }

    public void playCoin() {
        if (muted) return;
        play(sCoin, 0.35f);
    }

    public void playClick() {
        if (muted) return;
        play(sClick, 0.40f);
    }

    public void playBaseShoot() {
        if (muted || baseShootCooldown > 0) return;
        baseShootCooldown = 0.30f;
        play(sShootLight, 0.32f);
    }

    private void play(Sound s, float volume) {
        if (s != null) s.play(volume);
    }

    // ── Loading ───────────────────────────────────────────────────────────────

    private void load() {
        try {
            File dir = new File(System.getProperty("java.io.tmpdir"), "cd_sfx");
            dir.mkdirs();

            sShootLight  = loadWav(dir, "shoot_light",  genShootLight());
            sShootMed    = loadWav(dir, "shoot_med",    genShootMed());
            sShootHeavy  = loadWav(dir, "shoot_heavy",  genShootHeavy());
            sShootFire   = loadWav(dir, "shoot_fire",   genShootFire());
            sEnemyDie    = loadWav(dir, "enemy_die",    genEnemyDie());
            sBaseHit     = loadWav(dir, "base_hit",     genBaseHit());
            sWaveIncoming= loadWav(dir, "wave_incoming",genWaveIncoming());
            sWaveClear   = loadWav(dir, "wave_clear",   genWaveClear());
            sLevelClear  = loadWav(dir, "level_clear",  genLevelClear());
            sGameOver    = loadWav(dir, "game_over",    genGameOver());
            sCoin        = loadWav(dir, "coin",         genCoin());
            sClick       = loadWav(dir, "click",        genClick());
        } catch (Exception e) {
            Gdx.app.error("SoundManager", "Failed to load sounds: " + e.getMessage());
        }
    }

    private Sound loadWav(File dir, String name, float[] samples) {
        try {
            File f = new File(dir, name + ".wav");
            byte[] wav = toWav(samples);
            try (FileOutputStream fos = new FileOutputStream(f)) { fos.write(wav); }
            return Gdx.audio.newSound(new FileHandle(f));
        } catch (Exception e) {
            Gdx.app.error("SoundManager", "Failed to load " + name + ": " + e.getMessage());
            return null;
        }
    }

    // ── WAV serialization ─────────────────────────────────────────────────────

    private static byte[] toWav(float[] samples) {
        int dataBytes = samples.length * 2;
        ByteBuffer buf = ByteBuffer.allocate(44 + dataBytes).order(ByteOrder.LITTLE_ENDIAN);
        // RIFF header
        buf.put(new byte[]{'R','I','F','F'});
        buf.putInt(36 + dataBytes);
        buf.put(new byte[]{'W','A','V','E'});
        // fmt chunk
        buf.put(new byte[]{'f','m','t',' '});
        buf.putInt(16);
        buf.putShort((short)1);       // PCM
        buf.putShort((short)1);       // mono
        buf.putInt(SR);               // sample rate
        buf.putInt(SR * 2);           // byte rate
        buf.putShort((short)2);       // block align
        buf.putShort((short)16);      // bits per sample
        // data chunk
        buf.put(new byte[]{'d','a','t','a'});
        buf.putInt(dataBytes);
        for (float s : samples) {
            buf.putShort((short)(Math.max(-1f, Math.min(1f, s)) * 32767f));
        }
        return buf.array();
    }

    // ── Sound synthesizers ────────────────────────────────────────────────────

    private static float[] genShootLight() {
        // Quick high "pew": downward freq sweep + fast decay
        int n = ms(90);
        float[] s = new float[n];
        for (int i = 0; i < n; i++) {
            float t = (float)i / SR;
            float env = (float)Math.exp(-t * 38f);
            float freq = 1100f - t * 4000f;
            if (freq < 80f) freq = 80f;
            float tone  = (float)Math.sin(PI2 * freq * t);
            float noise = rnd() * 0.35f;
            s[i] = (tone * 0.65f + noise) * env;
        }
        return s;
    }

    private static float[] genShootMed() {
        // Medium "thwack": short burst with body
        int n = ms(130);
        float[] s = new float[n];
        for (int i = 0; i < n; i++) {
            float t = (float)i / SR;
            float env  = (float)Math.exp(-t * 22f);
            float tone = (float)Math.sin(PI2 * 380f * t)
                       + (float)Math.sin(PI2 * 760f * t) * 0.4f;
            float noise = rnd() * 0.5f;
            s[i] = (tone * 0.5f + noise) * env * 0.75f;
        }
        return s;
    }

    private static float[] genShootHeavy() {
        // Low "BOOM": deep sine + noise burst
        int n = ms(280);
        float[] s = new float[n];
        for (int i = 0; i < n; i++) {
            float t = (float)i / SR;
            float attack = Math.min(1f, t / 0.008f);
            float env    = (float)Math.exp(-t * 9f) * attack;
            float lowFreq = 60f + (float)Math.exp(-t * 20f) * 60f; // freq drops
            float tone  = (float)Math.sin(PI2 * lowFreq * t);
            float noise = rnd() * 0.7f;
            s[i] = (tone * 0.45f + noise * 0.55f) * env * 0.85f;
        }
        return s;
    }

    private static float[] genShootFire() {
        // "WHOOSH": filtered noise sweep upward
        int n = ms(160);
        float[] s = new float[n];
        float prev = 0f;
        for (int i = 0; i < n; i++) {
            float t   = (float)i / SR;
            float env = t < 0.03f ? t / 0.03f : (float)Math.exp(-(t - 0.03f) * 14f);
            float raw = rnd();
            // simple low-pass: blend with previous sample (cutoff rises with time)
            float alpha = 0.15f + t * 0.5f;
            prev = prev + alpha * (raw - prev);
            s[i] = prev * env * 0.70f;
        }
        return s;
    }

    private static float[] genEnemyDie() {
        // Short descending "pop": falling tone + crackle
        int n = ms(120);
        float[] s = new float[n];
        float phase = 0f;
        for (int i = 0; i < n; i++) {
            float t   = (float)i / SR;
            float env = (float)Math.exp(-t * 28f);
            float freq = 750f - t * 3500f;
            if (freq < 60f) freq = 60f;
            phase += (float)(PI2 * freq / SR);
            float tone  = (float)Math.sin(phase);
            float noise = rnd() * 0.45f;
            s[i] = (tone * 0.55f + noise) * env * 0.55f;
        }
        return s;
    }

    private static float[] genBaseHit() {
        // Heavy "THUD": deep impact with low rumble
        int n = ms(260);
        float[] s = new float[n];
        for (int i = 0; i < n; i++) {
            float t = (float)i / SR;
            float attack = Math.min(1f, t / 0.006f);
            float env    = (float)Math.exp(-t * 8f) * attack;
            float low    = (float)Math.sin(PI2 * 48f * t);
            float mid    = (float)Math.sin(PI2 * 140f * t) * 0.35f;
            float noise  = rnd() * 0.55f;
            s[i] = (low * 0.40f + mid + noise) * env * 0.85f;
        }
        return s;
    }

    private static float[] genWaveIncoming() {
        // Rising alarm sweep 200→600 Hz
        int n = ms(700);
        float[] s = new float[n];
        float phase = 0f;
        for (int i = 0; i < n; i++) {
            float t   = (float)i / SR;
            float env = t < 0.08f ? t / 0.08f : (t > 0.60f ? (0.70f - t) / 0.10f : 1f);
            if (env < 0f) env = 0f;
            float freq = 200f + (t / 0.70f) * 400f;
            phase += (float)(PI2 * freq / SR);
            s[i] = (float)Math.sin(phase) * env * 0.60f;
        }
        return s;
    }

    private static float[] genWaveClear() {
        // 3-note ascending jingle: C5 E5 G5
        float[] notes = {523.25f, 659.25f, 783.99f};
        return arpeggio(notes, 0.13f, 4f, 0.55f);
    }

    private static float[] genLevelClear() {
        // 4-note fanfare: C5 E5 G5 C6
        float[] notes = {523.25f, 659.25f, 783.99f, 1046.50f};
        return arpeggio(notes, 0.22f, 2.5f, 0.55f);
    }

    private static float[] genGameOver() {
        // 3-note descending sad: G4 Eb4 C4
        float[] notes = {392.00f, 311.13f, 261.63f};
        return arpeggio(notes, 0.28f, 2.0f, 0.55f);
    }

    private static float[] genCoin() {
        // High bright "ding" with quick decay
        int n = ms(140);
        float[] s = new float[n];
        for (int i = 0; i < n; i++) {
            float t   = (float)i / SR;
            float env = (float)Math.exp(-t * 22f);
            float tone = (float)Math.sin(PI2 * 1800f * t)
                       + (float)Math.sin(PI2 * 2700f * t) * 0.3f;
            s[i] = tone * env * 0.40f;
        }
        return s;
    }

    private static float[] genClick() {
        // Very short noise burst
        int n = ms(35);
        float[] s = new float[n];
        for (int i = 0; i < n; i++) {
            float t = (float)i / SR;
            s[i] = rnd() * (float)Math.exp(-t * 90f) * 0.65f;
        }
        return s;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /** Builds an arpeggiated note sequence. noteLen in seconds, decay rate, volume. */
    private static float[] arpeggio(float[] notes, float noteLen, float decay, float vol) {
        int totalSamples = (int)(SR * notes.length * noteLen);
        float[] s = new float[totalSamples];
        for (int i = 0; i < totalSamples; i++) {
            float t       = (float)i / SR;
            int   nIdx    = Math.min(notes.length - 1, (int)(t / noteLen));
            float within  = (t % noteLen) / noteLen;
            float env     = within < 0.04f ? within / 0.04f
                          : (float)Math.exp(-(within - 0.04f) * decay);
            float tone    = (float)Math.sin(PI2 * notes[nIdx] * t)
                          + (float)Math.sin(PI2 * notes[nIdx] * 2f * t) * 0.25f;
            s[i] = tone * env * vol;
        }
        return s;
    }

    private static int ms(int millis) { return SR * millis / 1000; }

    private static float rnd() { return (float)(Math.random() * 2.0 - 1.0); }

    // ── Disposal ──────────────────────────────────────────────────────────────

    public void dispose() {
        disposeSound(sShootLight); disposeSound(sShootMed);
        disposeSound(sShootHeavy); disposeSound(sShootFire);
        disposeSound(sEnemyDie);   disposeSound(sBaseHit);
        disposeSound(sWaveIncoming); disposeSound(sWaveClear);
        disposeSound(sLevelClear); disposeSound(sGameOver);
        disposeSound(sCoin);       disposeSound(sClick);
        instance = null;
    }

    private void disposeSound(Sound s) { if (s != null) s.dispose(); }
}
