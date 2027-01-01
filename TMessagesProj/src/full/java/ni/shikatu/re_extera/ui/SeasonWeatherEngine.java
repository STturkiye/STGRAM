package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.BatteryManager;
import android.os.SystemClock;
import androidx.core.graphics.ColorUtils;
import java.util.Calendar;
import java.util.Random;
import ni.shikatu.re_extera.settings.Settings;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.Theme;

/**
 * 120Hz Zero-Allocation Multi-Season Procedural Atmosphere & Physics Engine (v1 - 13.2.2.42).
 *
 * Supports 8 distinct interactive atmospheres + automatic time-of-day rotation:
 *  1 = Kis Kari (6-branch crystals, snowbank & bubble accumulation, diamond glints)
 *  2 = Tipi Firtinasi (turbulent crosswind gusts, diagonal snow streaks, spindrift powder)
 *  3 = Ilkbahar Kiraz Cicegi (3D tumbling curved bezier sakura petals + pastel petal drifts)
 *  4 = Yaz Ates Bocegi (bioluminescent pulsing RadialGradient fireflies + warm upward breeze)
 *  5 = Sonbahar Yapragi (pendulum-gliding ribbed autumn leaves in amber/terracotta/gold + leaf piles)
 *  6 = Gece Yagmuru (slanted silver-blue rain streaks, expanding droplet splash crowns & sliding glass drops)
 *  7 = Gokkusagi Sisi (pastel prism bokeh motes & soft diagonal light shimmer)
 *  8 = Yildiz Yagmuru (twinkling 4-point night stars + tappable diagonal shooting meteors with glowing tails)
 *  9 = Zaman Dongulu Otomatik (Morning: Sakura, Afternoon: Snow/Breeze, Evening: Autumn/Fireflies, Night: Meteor/Rain)
 *
 * Zero raw Unicode emojis, zero per-frame object allocations, 32-bit / Redmi 9A Eco profile ready.
 */
public final class SeasonWeatherEngine {
    public static final int SEASON_OFF = 0;
    public static final int SEASON_WINTER_SNOW = 1;
    public static final int SEASON_BLIZZARD = 2;
    public static final int SEASON_SAKURA = 3;
    public static final int SEASON_FIREFLIES = 4;
    public static final int SEASON_AUTUMN = 5;
    public static final int SEASON_NIGHT_RAIN = 6;
    public static final int SEASON_RAINBOW_MIST = 7;
    public static final int SEASON_STAR_SHOWER = 8;
    public static final int SEASON_AUTO_CYCLE = 9;

    public static final String[] SEASON_NAMES = {
            "Kapalı (Efekt Yok)",
            "Kış (6 Köşeli Kar Kristali)",
            "Tipi ve Kar Fırtınası",
            "İlkbahar (Kiraz Çiçeği / Sakura)",
            "Yaz (Ateş Böceği ve Meltem)",
            "Sonbahar (Dökülen Yapraklar)",
            "Gece Yağmuru ve Cam Damlaları",
            "Gökkuşağı Sisi ve Prizma",
            "Yıldız Yağmuru ve Kayan Yıldız",
            "Zaman Döngülü Otomatik Atmosfer"
    };

    public static final String[] SEASON_BADGES = {
            "KAPALI", "KIŞ KARI", "TİPİ", "SAKURA", "ATEŞ BÖCEĞİ",
            "SONBAHAR", "YAĞMUR", "PRİZMA SİS", "YILDIZLAR", "OTO DÖNGÜ"
    };

    private static final int MAX_SPLASH_RINGS = 20;
    private static final int MAX_GLASS_DROPS = 14;
    private static final int MAX_METEORS = 3;

    private final Random rng = new Random();
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shapePath = new Path();
    private final RectF tmpRect = new RectF();
    private final Matrix shaderMatrix = new Matrix();

    private RadialGradient fireflyGrad;
    private RadialGradient bokehGrad;

    // Rain splash crowns on bubbles / composer
    private final float[] splashX = new float[MAX_SPLASH_RINGS];
    private final float[] splashY = new float[MAX_SPLASH_RINGS];
    private final float[] splashLife = new float[MAX_SPLASH_RINGS];
    private int splashHead = 0;

    // Sliding condensation raindrops on screen glass
    private final float[] dropX = new float[MAX_GLASS_DROPS];
    private final float[] dropY = new float[MAX_GLASS_DROPS];
    private final float[] dropR = new float[MAX_GLASS_DROPS];
    private final float[] dropVy = new float[MAX_GLASS_DROPS];
    private final float[] dropLife = new float[MAX_GLASS_DROPS];
    private float nextGlassDropSec = 1.4f;

    // Shooting meteors (Star Shower)
    private final float[] metX = new float[MAX_METEORS];
    private final float[] metY = new float[MAX_METEORS];
    private final float[] metVx = new float[MAX_METEORS];
    private final float[] metVy = new float[MAX_METEORS];
    private final float[] metLife = new float[MAX_METEORS];
    private final float[] metMaxLife = new float[MAX_METEORS];
    private float nextMeteorSec = 3.5f;

    // Organic wind turbulence for Blizzard / Autumn / Sakura
    private float gustPhase = 0f;
    private float gustStrength = 0f;

    // Touch air-wave impulse
    private float waveX = -1f;
    private float waveY = -1f;
    private float waveLife = 0f;

    // Cached battery saver state (checked at most once per 45s)
    private long lastBatteryCheckMs = 0L;
    private boolean lowBatteryPaused = false;
    private boolean isDeviceCharging = false;
    private int cachedBatteryPct = 80;

    private static final int[] SAKURA_PALETTE = {
            Color.rgb(255, 196, 218),
            Color.rgb(252, 166, 198),
            Color.rgb(255, 220, 234),
            Color.rgb(244, 142, 182)
    };

    private static final int[] AUTUMN_PALETTE = {
            Color.rgb(232, 124, 46),
            Color.rgb(212, 78, 42),
            Color.rgb(242, 176, 52),
            Color.rgb(178, 96, 44)
    };

    private static final int[] PRISM_PALETTE = {
            Color.rgb(252, 124, 168),
            Color.rgb(252, 198, 92),
            Color.rgb(112, 224, 168),
            Color.rgb(104, 188, 252),
            Color.rgb(186, 134, 252)
    };

    public SeasonWeatherEngine() {
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);

        fireflyGrad = new RadialGradient(
                0f, 0f, 1.0f,
                new int[]{Color.argb(245, 255, 250, 168), Color.argb(135, 198, 244, 84), Color.argb(0, 152, 224, 54)},
                new float[]{0f, 0.42f, 1f},
                Shader.TileMode.CLAMP
        );
        bokehGrad = new RadialGradient(
                0f, 0f, 1.0f,
                new int[]{Color.argb(130, 255, 255, 255), Color.argb(55, 255, 255, 255), Color.argb(0, 255, 255, 255)},
                new float[]{0f, 0.58f, 1f},
                Shader.TileMode.CLAMP
        );
    }

    public static int resolveEffectiveSeason(int configuredSeason) {
        if (configuredSeason != SEASON_AUTO_CYCLE) {
            return Math.max(0, Math.min(8, configuredSeason));
        }
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour >= 6 && hour < 11) return SEASON_SAKURA;
        if (hour >= 11 && hour < 16) return SEASON_WINTER_SNOW;
        if (hour >= 16 && hour < 20) return SEASON_AUTUMN;
        if (hour >= 20 && hour < 23) return SEASON_FIREFLIES;
        return SEASON_STAR_SHOWER;
    }

    /** True if this season accumulates piles on message bubbles and the composer bar. */
    public static boolean supportsAccumulation(int effectiveSeason) {
        return effectiveSeason == SEASON_WINTER_SNOW
                || effectiveSeason == SEASON_BLIZZARD
                || effectiveSeason == SEASON_SAKURA
                || effectiveSeason == SEASON_AUTUMN;
    }

    public static int getPileBaseColor(int effectiveSeason, boolean isDark) {
        switch (effectiveSeason) {
            case SEASON_SAKURA:
                return isDark ? Color.rgb(246, 186, 210) : Color.rgb(252, 198, 218);
            case SEASON_AUTUMN:
                return isDark ? Color.rgb(218, 122, 52) : Color.rgb(228, 134, 58);
            default:
                return Color.rgb(252, 254, 255);
        }
    }

    public static int getPileShadowColor(int effectiveSeason, boolean isDark) {
        switch (effectiveSeason) {
            case SEASON_SAKURA:
                return Color.rgb(208, 124, 160);
            case SEASON_AUTUMN:
                return Color.rgb(148, 68, 28);
            default:
                return Color.rgb(186, 210, 234);
        }
    }

    public static int getSweepParticleColor(int effectiveSeason, Random rng) {
        if (effectiveSeason == SEASON_SAKURA) {
            return SAKURA_PALETTE[rng.nextInt(SAKURA_PALETTE.length)];
        }
        if (effectiveSeason == SEASON_AUTUMN) {
            return AUTUMN_PALETTE[rng.nextInt(AUTUMN_PALETTE.length)];
        }
        return Color.WHITE;
    }

    public void pollBatteryState(Context ctx) {
        long now = SystemClock.uptimeMillis();
        if (ctx == null || (lastBatteryCheckMs != 0L && now - lastBatteryCheckMs < 45000L)) {
            return;
        }
        lastBatteryCheckMs = now;
        try {
            Intent status = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (status != null) {
                int level = status.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = status.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
                int plug = status.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
                isDeviceCharging = plug != 0;
                if (level >= 0 && scale > 0) {
                    cachedBatteryPct = (level * 100) / scale;
                }
                lowBatteryPaused = Settings.getSceneLowBatteryPause() && !isDeviceCharging && cachedBatteryPct <= 15;
            }
        } catch (Throwable ignored) {}
    }

    public boolean isLowBatteryPaused() {
        return lowBatteryPaused;
    }

    public boolean isDeviceCharging() {
        return isDeviceCharging;
    }

    public int getCachedBatteryPct() {
        return cachedBatteryPct;
    }

    public void triggerTouchAirWave(float x, float y) {
        if (!Settings.getSceneTouchWave()) return;
        waveX = x;
        waveY = y;
        waveLife = 0.55f;
    }

    /** Returns true if a glass raindrop or shooting meteor was tapped & consumed! */
    public boolean handleInteractiveTap(float x, float y, int effectiveSeason, int[] outBurstColor) {
        if (effectiveSeason == SEASON_NIGHT_RAIN) {
            for (int i = 0; i < MAX_GLASS_DROPS; i++) {
                if (dropLife[i] > 0.05f && Math.hypot(x - dropX[i], y - dropY[i]) <= dropR[i] * 2.8f) {
                    dropLife[i] = 0f;
                    spawnRainSplash(x, y);
                    if (outBurstColor != null && outBurstColor.length > 0) {
                        outBurstColor[0] = Color.rgb(168, 214, 255);
                    }
                    return true;
                }
            }
        } else if (effectiveSeason == SEASON_STAR_SHOWER) {
            for (int i = 0; i < MAX_METEORS; i++) {
                if (metLife[i] > 0.05f && Math.hypot(x - metX[i], y - metY[i]) <= AndroidUtilities.dp(36)) {
                    metLife[i] = 0f;
                    Settings.addPonyBondXp(Settings.getActivePonyId(), 5);
                    if (outBurstColor != null && outBurstColor.length > 0) {
                        outBurstColor[0] = Color.rgb(255, 232, 132);
                    }
                    return true;
                }
            }
        }
        return false;
    }

    public float computeTurbulenceWind(float dt, int effectiveSeason) {
        gustPhase += dt * (effectiveSeason == SEASON_BLIZZARD ? 2.4f : 0.95f);
        if (effectiveSeason == SEASON_BLIZZARD) {
            float target = 16f + (float) Math.sin(gustPhase) * 12f + (float) Math.sin(gustPhase * 0.43f) * 8f;
            gustStrength += (target - gustStrength) * Math.min(1f, dt * 3.0f);
            return gustStrength;
        }
        if (effectiveSeason == SEASON_AUTUMN || effectiveSeason == SEASON_SAKURA) {
            float target = (float) Math.sin(gustPhase * 0.7f) * 6.5f;
            gustStrength += (target - gustStrength) * Math.min(1f, dt * 2.0f);
            return gustStrength;
        }
        if (effectiveSeason == SEASON_NIGHT_RAIN) {
            return 7.5f;
        }
        gustStrength *= (float) Math.pow(0.25, dt);
        return gustStrength;
    }

    public void spawnRainSplash(float x, float y) {
        splashX[splashHead] = x;
        splashY[splashHead] = y;
        splashLife[splashHead] = 0.36f;
        splashHead = (splashHead + 1) % MAX_SPLASH_RINGS;
    }

    /**
     * Draws non-snow atmospheres (Seasons 3..8) and Blizzard overlays.
     * Reuses the overlay's zero-allocation particle arrays for silky 120Hz performance.
     */
    public void updateAndDrawSeasonParticles(
            Canvas canvas,
            int effectiveSeason,
            float dt,
            float clockSec,
            int w,
            int h,
            float topClip,
            float composerLeftX,
            float composerRightX,
            float composerTopY,
            float windX,
            float speedFactor,
            float densityBoost,
            float[] pX,
            float[] pY,
            float[] pSize,
            float[] pSpeed,
            float[] pPhase,
            float[] pAlpha,
            float[] pDepth,
            int maxPool,
            float[] visLeft,
            float[] visRight,
            float[] visTop,
            int[] visMsgId,
            int visCount,
            AccumulationHooks hooks
    ) {
        if (effectiveSeason <= SEASON_OFF || lowBatteryPaused) {
            return;
        }
        if (waveLife > 0f) {
            waveLife = Math.max(0f, waveLife - dt);
        }

        int perf = Settings.getScenePerfProfile();
        float perfMult = perf == 0 ? 0.52f : (perf == 2 ? 1.0f : 0.78f);
        float opacityMult = Settings.getSceneOpacityFactor();
        boolean isDark = Theme.isCurrentThemeDark();

        int baseCount = effectiveSeason == SEASON_NIGHT_RAIN ? 62
                : (effectiveSeason == SEASON_FIREFLIES ? 28
                : (effectiveSeason == SEASON_RAINBOW_MIST ? 26
                : (effectiveSeason == SEASON_STAR_SHOWER ? 38 : 42)));
        int activeCount = Math.max(10, Math.min(maxPool, Math.round((baseCount + densityBoost * 24f) * perfMult)));

        int save = canvas.save();
        canvas.clipRect(0, topClip, w, h);

        // Touch air-wave subtle visual ring
        if (waveLife > 0.02f && waveX >= 0f) {
            float prog = 1f - (waveLife / 0.55f);
            float wr = AndroidUtilities.dpf2(14f + prog * 68f);
            strokePaint.setColor(ColorUtils.setAlphaComponent(
                    Theme.getColor(Theme.key_featuredStickers_addButton),
                    (int) (82 * (1f - prog) * opacityMult)));
            strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.4f));
            canvas.drawCircle(waveX, waveY, wr, strokePaint);
        }

        float latWind = windX * AndroidUtilities.dpf2(8.5f);

        for (int i = 0; i < activeCount; i++) {
            float d = pDepth[i] > 0.1f ? pDepth[i] : 0.85f;
            float prevY = pY[i];
            pPhase[i] += dt * (1.5f + (i % 5) * 0.34f);

            // Radial touch air-wave repulsion!
            if (waveLife > 0.05f && waveX >= 0f) {
                float dxw = pX[i] - waveX;
                float dyw = pY[i] - waveY;
                float distSq = dxw * dxw + dyw * dyw;
                float maxR = AndroidUtilities.dpf2(96f);
                if (distSq > 4f && distSq < maxR * maxR) {
                    float dist = (float) Math.sqrt(distSq);
                    float push = (1f - dist / maxR) * AndroidUtilities.dpf2(165f) * dt;
                    pX[i] += (dxw / dist) * push;
                    pY[i] += (dyw / dist) * push * 0.65f;
                }
            }

            if (effectiveSeason == SEASON_FIREFLIES) {
                // Upward drifting bioluminescent fireflies
                pX[i] += ((float) Math.sin(pPhase[i] * 0.9f) * AndroidUtilities.dpf2(18f * d) + latWind * 0.35f) * dt;
                pY[i] -= pSpeed[i] * 0.55f * dt;
                if (pY[i] < topClip - AndroidUtilities.dp(14)) {
                    pY[i] = h - AndroidUtilities.dp(10 + rng.nextInt(36));
                    pX[i] = rng.nextFloat() * w;
                }
            } else if (effectiveSeason == SEASON_STAR_SHOWER) {
                // Slowly drifting twinkling stars in the chat sky
                pX[i] += (float) Math.sin(pPhase[i] * 0.3f) * AndroidUtilities.dpf2(3.5f) * dt;
                pY[i] += pSpeed[i] * 0.14f * dt;
                if (pY[i] > composerTopY - AndroidUtilities.dp(16)) {
                    pY[i] = topClip + AndroidUtilities.dp(8 + rng.nextInt(40));
                    pX[i] = rng.nextFloat() * w;
                }
            } else if (effectiveSeason == SEASON_RAINBOW_MIST) {
                pX[i] += ((float) Math.cos(pPhase[i] * 0.6f) * AndroidUtilities.dpf2(14f) + latWind * 0.3f) * dt;
                pY[i] -= pSpeed[i] * 0.28f * dt;
                if (pY[i] < topClip - AndroidUtilities.dp(24)) {
                    pY[i] = composerTopY + AndroidUtilities.dp(12);
                    pX[i] = rng.nextFloat() * w;
                }
            } else if (effectiveSeason == SEASON_NIGHT_RAIN) {
                // Fast slanted rain streaks
                float rainSpd = pSpeed[i] * 5.4f * Math.max(0.65f, speedFactor);
                pX[i] += (latWind * 1.4f + AndroidUtilities.dpf2(54f)) * dt;
                pY[i] += rainSpd * dt;
            } else if (effectiveSeason == SEASON_AUTUMN) {
                // Wide aerodynamic pendulum leaf glide
                float glideX = (float) Math.sin(pPhase[i] * 1.15f) * AndroidUtilities.dpf2(34f * d);
                float stallY = 0.65f + 0.35f * Math.abs((float) Math.cos(pPhase[i] * 1.15f));
                pX[i] += (glideX + latWind * d) * dt;
                pY[i] += pSpeed[i] * 0.92f * stallY * speedFactor * dt;
            } else {
                // Sakura / Snow / Blizzard
                float boost = effectiveSeason == SEASON_BLIZZARD ? 1.85f : 0.88f;
                float sway = (float) Math.sin(pPhase[i]) * AndroidUtilities.dpf2((effectiveSeason == SEASON_SAKURA ? 22f : 11f) * d);
                pX[i] += (sway + latWind * d) * dt;
                pY[i] += pSpeed[i] * boost * speedFactor * dt;
            }

            if (pX[i] < -AndroidUtilities.dp(18)) pX[i] += w + AndroidUtilities.dp(36);
            else if (pX[i] > w + AndroidUtilities.dp(18)) pX[i] -= w + AndroidUtilities.dp(36);

            // Surface collision (accumulation for Sakura/Autumn/Snow/Blizzard, splash for Rain!)
            boolean consumed = false;
            if (effectiveSeason == SEASON_NIGHT_RAIN) {
                if (visCount > 0 && (i & 1) == 0) {
                    for (int b = 0; b < visCount; b++) {
                        if (prevY <= visTop[b] && pY[i] >= visTop[b] && pX[i] >= visLeft[b] && pX[i] <= visRight[b]) {
                            spawnRainSplash(pX[i], visTop[b]);
                            consumed = true;
                            break;
                        }
                    }
                }
                if (!consumed && prevY <= composerTopY && pY[i] >= composerTopY
                        && pX[i] >= composerLeftX && pX[i] <= composerRightX) {
                    if ((i % 3) == 0) spawnRainSplash(pX[i], composerTopY);
                    consumed = true;
                }
            } else if (supportsAccumulation(effectiveSeason) && hooks != null) {
                if (visCount > 0 && pY[i] > topClip + AndroidUtilities.dp(6)) {
                    for (int b = 0; b < visCount; b++) {
                        if (prevY <= visTop[b] && pY[i] >= visTop[b] && pX[i] >= visLeft[b] && pX[i] <= visRight[b]) {
                            if ((i + b) % 4 == 0) {
                                hooks.onDepositBubble(visMsgId[b], 0.020f);
                                consumed = true;
                                break;
                            }
                        }
                    }
                }
                if (!consumed && hooks.onCheckCharacterHeadHit(pX[i], prevY, pY[i])) {
                    consumed = true;
                }
                if (!consumed && pX[i] >= composerLeftX && pX[i] <= composerRightX) {
                    float surfY = composerTopY - hooks.onSampleComposerHeightPx(pX[i]);
                    if (prevY <= surfY + AndroidUtilities.dp(4) && pY[i] >= surfY) {
                        hooks.onDepositComposer(pX[i], 0.0050f * (1f + densityBoost * 0.4f));
                        consumed = true;
                    }
                }
            }

            if (consumed || pY[i] > h + AndroidUtilities.dp(18)) {
                pX[i] = rng.nextFloat() * Math.max(1, w);
                pY[i] = topClip - AndroidUtilities.dp(6 + rng.nextInt(28));
                continue;
            }

            float topFade = Utilities.clamp((pY[i] - topClip) / AndroidUtilities.dpf2(26f), 1f, 0f);
            float botFade = Utilities.clamp((h - pY[i]) / AndroidUtilities.dpf2(26f), 1f, 0f);
            int alpha = (int) (255 * pAlpha[i] * topFade * botFade * opacityMult);
            if (alpha <= 5) continue;

            drawSingleAtmosphereParticle(canvas, effectiveSeason, i, pX[i], pY[i], pSize[i], pPhase[i], alpha, isDark);
        }

        // Extra atmospheric foreground layers
        if (effectiveSeason == SEASON_NIGHT_RAIN) {
            drawRainSplashesAndGlassDrops(canvas, dt, w, h, topClip, composerTopY, opacityMult, isDark);
        } else if (effectiveSeason == SEASON_STAR_SHOWER) {
            drawShootingMeteors(canvas, dt, w, topClip, composerTopY, opacityMult, isDark);
        }

        canvas.restoreToCount(save);
    }

    private void drawSingleAtmosphereParticle(
            Canvas canvas,
            int season,
            int idx,
            float x,
            float y,
            float baseSize,
            float phase,
            int alpha,
            boolean isDark
    ) {
        switch (season) {
            case SEASON_SAKURA: {
                int col = SAKURA_PALETTE[idx % SAKURA_PALETTE.length];
                float r = Math.max(AndroidUtilities.dpf2(3.2f), baseSize * 1.35f);
                float tumble = 0.38f + 0.62f * Math.abs((float) Math.cos(phase * 1.3f));
                canvas.save();
                canvas.translate(x, y);
                canvas.rotate((float) Math.toDegrees(phase * 0.85f));
                canvas.scale(1f, tumble);
                shapePath.reset();
                shapePath.moveTo(0f, r);
                shapePath.cubicTo(-r * 0.95f, r * 0.35f, -r * 0.85f, -r * 0.85f, -r * 0.22f, -r);
                shapePath.lineTo(0f, -r * 0.68f); // Delicate sakura notch!
                shapePath.lineTo(r * 0.22f, -r);
                shapePath.cubicTo(r * 0.85f, -r * 0.85f, r * 0.95f, r * 0.35f, 0f, r);
                shapePath.close();
                fillPaint.setShader(null);
                fillPaint.setColor(ColorUtils.setAlphaComponent(col, alpha));
                canvas.drawPath(shapePath, fillPaint);
                canvas.restore();
                break;
            }
            case SEASON_AUTUMN: {
                int col = AUTUMN_PALETTE[idx % AUTUMN_PALETTE.length];
                float r = Math.max(AndroidUtilities.dpf2(4.0f), baseSize * 1.55f);
                float flip = 0.45f + 0.55f * Math.abs((float) Math.sin(phase * 0.95f));
                canvas.save();
                canvas.translate(x, y);
                canvas.rotate((float) Math.sin(phase * 1.15f) * 42f + idx * 23f);
                canvas.scale(1f, flip);
                shapePath.reset();
                shapePath.moveTo(-r, 0f);
                shapePath.quadTo(-r * 0.2f, -r * 0.88f, r, 0f);
                shapePath.quadTo(-r * 0.2f, r * 0.88f, -r, 0f);
                shapePath.close();
                fillPaint.setShader(null);
                fillPaint.setColor(ColorUtils.setAlphaComponent(col, alpha));
                canvas.drawPath(shapePath, fillPaint);
                // Crisp leaf center vein
                strokePaint.setColor(ColorUtils.setAlphaComponent(ColorUtils.blendARGB(col, Color.BLACK, 0.32f), alpha));
                strokePaint.setStrokeWidth(AndroidUtilities.dpf2(0.8f));
                canvas.drawLine(-r * 1.18f, 0f, r * 0.72f, 0f, strokePaint);
                canvas.restore();
                break;
            }
            case SEASON_FIREFLIES: {
                float pulse = 0.28f + 0.72f * (0.5f + 0.5f * (float) Math.sin(phase * 1.8f));
                float glowR = AndroidUtilities.dpf2(7.5f + (idx % 3) * 2.4f) * (0.75f + 0.35f * pulse);
                shaderMatrix.setScale(glowR, glowR);
                shaderMatrix.postTranslate(x, y);
                fireflyGrad.setLocalMatrix(shaderMatrix);
                fillPaint.setShader(fireflyGrad);
                fillPaint.setAlpha((int) (alpha * pulse));
                canvas.drawCircle(x, y, glowR, fillPaint);
                fillPaint.setShader(null);
                fillPaint.setColor(ColorUtils.setAlphaComponent(Color.rgb(255, 255, 210), (int) (alpha * pulse)));
                canvas.drawCircle(x, y, AndroidUtilities.dpf2(1.6f), fillPaint);
                break;
            }
            case SEASON_NIGHT_RAIN: {
                int rainCol = isDark ? Color.rgb(176, 214, 252) : Color.rgb(92, 148, 212);
                strokePaint.setColor(ColorUtils.setAlphaComponent(rainCol, (int) (alpha * 0.75f)));
                strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.15f));
                float len = AndroidUtilities.dpf2(10f + (idx % 4) * 3.2f);
                canvas.drawLine(x, y, x - len * 0.18f, y - len, strokePaint);
                break;
            }
            case SEASON_RAINBOW_MIST: {
                int col = PRISM_PALETTE[idx % PRISM_PALETTE.length];
                float r = AndroidUtilities.dpf2(11f + (idx % 4) * 4.5f);
                shaderMatrix.setScale(r, r);
                shaderMatrix.postTranslate(x, y);
                bokehGrad.setLocalMatrix(shaderMatrix);
                fillPaint.setShader(bokehGrad);
                fillPaint.setAlpha((int) (alpha * 0.55f));
                canvas.drawCircle(x, y, r, fillPaint);
                fillPaint.setShader(null);
                strokePaint.setColor(ColorUtils.setAlphaComponent(col, (int) (alpha * 0.42f)));
                strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.1f));
                canvas.drawCircle(x, y, r * 0.72f, strokePaint);
                break;
            }
            case SEASON_STAR_SHOWER: {
                float twinkle = 0.35f + 0.65f * (0.5f + 0.5f * (float) Math.sin(phase * 2.2f));
                int starCol = (idx % 3 == 0)
                        ? Color.rgb(255, 232, 152)
                        : (isDark ? Color.rgb(224, 238, 255) : Color.rgb(92, 138, 224));
                int sa = (int) (alpha * twinkle);
                float sr = AndroidUtilities.dpf2(1.8f + (idx % 3) * 1.1f);
                strokePaint.setColor(ColorUtils.setAlphaComponent(starCol, sa));
                strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.05f));
                canvas.drawLine(x - sr, y, x + sr, y, strokePaint);
                canvas.drawLine(x, y - sr, x, y + sr, strokePaint);
                break;
            }
            default: {
                // Blizzard diagonal streak + crystal
                int snowCol = isDark ? Color.WHITE : Color.rgb(122, 170, 222);
                if (season == SEASON_BLIZZARD) {
                    strokePaint.setColor(ColorUtils.setAlphaComponent(snowCol, (int) (alpha * 0.85f)));
                    strokePaint.setStrokeWidth(Math.max(AndroidUtilities.dpf2(1.3f), baseSize * 0.55f));
                    canvas.drawLine(x, y, x - AndroidUtilities.dpf2(7.5f), y - AndroidUtilities.dpf2(4.2f), strokePaint);
                } else {
                    fillPaint.setShader(null);
                    fillPaint.setColor(ColorUtils.setAlphaComponent(snowCol, alpha));
                    canvas.drawCircle(x, y, baseSize, fillPaint);
                }
                break;
            }
        }
    }

    private void drawRainSplashesAndGlassDrops(
            Canvas canvas,
            float dt,
            int w,
            int h,
            float topClip,
            float composerTopY,
            float opacityMult,
            boolean isDark
    ) {
        int splashCol = isDark ? Color.rgb(196, 226, 255) : Color.rgb(96, 152, 214);
        for (int i = 0; i < MAX_SPLASH_RINGS; i++) {
            if (splashLife[i] <= 0.01f) continue;
            splashLife[i] -= dt;
            if (splashLife[i] <= 0f) continue;
            float prog = 1f - (splashLife[i] / 0.36f);
            float rx = AndroidUtilities.dpf2(2.0f + prog * 7.5f);
            float ry = rx * 0.36f;
            int a = (int) (200 * (1f - prog) * opacityMult);
            strokePaint.setColor(ColorUtils.setAlphaComponent(splashCol, a));
            strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.0f));
            tmpRect.set(splashX[i] - rx, splashY[i] - ry, splashX[i] + rx, splashY[i] + ry);
            canvas.drawOval(tmpRect, strokePaint);
            // Two tiny rebounding crown droplets!
            fillPaint.setShader(null);
            fillPaint.setColor(ColorUtils.setAlphaComponent(splashCol, a));
            float arcY = (float) Math.sin(prog * Math.PI) * AndroidUtilities.dpf2(4.8f);
            canvas.drawCircle(splashX[i] - rx * 0.7f, splashY[i] - arcY, AndroidUtilities.dpf2(1.0f), fillPaint);
            canvas.drawCircle(splashX[i] + rx * 0.7f, splashY[i] - arcY, AndroidUtilities.dpf2(1.0f), fillPaint);
        }

        // Condensation drops gently beading & sliding down screen glass
        nextGlassDropSec -= dt;
        if (nextGlassDropSec <= 0f) {
            nextGlassDropSec = 1.6f + rng.nextFloat() * 2.4f;
            for (int i = 0; i < MAX_GLASS_DROPS; i++) {
                if (dropLife[i] <= 0.01f) {
                    dropX[i] = AndroidUtilities.dp(24) + rng.nextFloat() * Math.max(10, w - AndroidUtilities.dp(48));
                    dropY[i] = topClip + AndroidUtilities.dp(28) + rng.nextFloat() * Math.max(20, (composerTopY - topClip) * 0.65f);
                    dropR[i] = AndroidUtilities.dpf2(2.6f + rng.nextFloat() * 2.4f);
                    dropVy[i] = AndroidUtilities.dpf2(4f + rng.nextFloat() * 14f);
                    dropLife[i] = 5.5f + rng.nextFloat() * 3.5f;
                    break;
                }
            }
        }
        for (int i = 0; i < MAX_GLASS_DROPS; i++) {
            if (dropLife[i] <= 0.01f) continue;
            dropLife[i] -= dt;
            if (dropLife[i] <= 0f) continue;
            dropY[i] += dropVy[i] * dt;
            dropX[i] += (float) Math.sin(dropY[i] * 0.06f + i) * AndroidUtilities.dpf2(3.5f) * dt;
            float fade = Math.min(1f, dropLife[i] * 0.7f);
            int a = (int) (165 * fade * opacityMult);
            float r = dropR[i];
            // Teardrop silhouette + bright specular highlight
            fillPaint.setShader(null);
            fillPaint.setColor(ColorUtils.setAlphaComponent(splashCol, (int) (a * 0.45f)));
            tmpRect.set(dropX[i] - r * 0.82f, dropY[i] - r * 1.25f, dropX[i] + r * 0.82f, dropY[i] + r);
            canvas.drawOval(tmpRect, fillPaint);
            strokePaint.setColor(ColorUtils.setAlphaComponent(Color.WHITE, a));
            strokePaint.setStrokeWidth(AndroidUtilities.dpf2(0.85f));
            canvas.drawOval(tmpRect, strokePaint);
            fillPaint.setColor(ColorUtils.setAlphaComponent(Color.WHITE, Math.min(255, (int) (a * 1.25f))));
            canvas.drawCircle(dropX[i] - r * 0.25f, dropY[i] - r * 0.35f, r * 0.28f, fillPaint);
        }
    }

    private void drawShootingMeteors(
            Canvas canvas,
            float dt,
            int w,
            float topClip,
            float composerTopY,
            float opacityMult,
            boolean isDark
    ) {
        nextMeteorSec -= dt;
        if (nextMeteorSec <= 0f) {
            nextMeteorSec = 4.2f + rng.nextFloat() * 5.8f;
            for (int i = 0; i < MAX_METEORS; i++) {
                if (metLife[i] <= 0.01f) {
                    boolean fromLeft = rng.nextBoolean();
                    metX[i] = fromLeft ? w * (0.12f + rng.nextFloat() * 0.35f) : w * (0.55f + rng.nextFloat() * 0.35f);
                    metY[i] = topClip + AndroidUtilities.dp(18) + rng.nextFloat() * Math.max(20f, (composerTopY - topClip) * 0.28f);
                    float spd = AndroidUtilities.dpf2(260f + rng.nextFloat() * 120f);
                    metVx[i] = (fromLeft ? 1f : -1f) * spd * 0.82f;
                    metVy[i] = spd * 0.56f;
                    metMaxLife[i] = 0.78f;
                    metLife[i] = metMaxLife[i];
                    break;
                }
            }
        }
        int headCol = isDark ? Color.rgb(255, 246, 186) : Color.rgb(74, 132, 236);
        for (int i = 0; i < MAX_METEORS; i++) {
            if (metLife[i] <= 0.01f) continue;
            metLife[i] -= dt;
            if (metLife[i] <= 0f) continue;
            metX[i] += metVx[i] * dt;
            metY[i] += metVy[i] * dt;
            float frac = metLife[i] / Math.max(0.1f, metMaxLife[i]);
            float env = (float) Math.sin(frac * Math.PI);
            int a = (int) (245 * env * opacityMult);
            if (a <= 4) continue;

            // Tapered glowing meteor tail (4 segments for zero-allocation gradient trail!)
            for (int s = 0; s < 4; s++) {
                float t0 = s * 0.032f;
                float t1 = (s + 1) * 0.032f;
                strokePaint.setColor(ColorUtils.setAlphaComponent(headCol, (int) (a * (1f - s * 0.24f))));
                strokePaint.setStrokeWidth(AndroidUtilities.dpf2(2.6f - s * 0.52f));
                canvas.drawLine(
                        metX[i] - metVx[i] * t0, metY[i] - metVy[i] * t0,
                        metX[i] - metVx[i] * t1, metY[i] - metVy[i] * t1,
                        strokePaint
                );
            }
            // Bright 4-point star head
            float sr = AndroidUtilities.dpf2(4.2f);
            strokePaint.setColor(ColorUtils.setAlphaComponent(Color.WHITE, a));
            strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.3f));
            canvas.drawLine(metX[i] - sr, metY[i], metX[i] + sr, metY[i], strokePaint);
            canvas.drawLine(metX[i], metY[i] - sr, metX[i], metY[i] + sr, strokePaint);
        }
    }

    public interface AccumulationHooks {
        void onDepositBubble(int msgId, float amount);
        void onDepositComposer(float x, float amount);
        float onSampleComposerHeightPx(float x);
        boolean onCheckCharacterHeadHit(float x, float prevY, float curY);
    }
}
