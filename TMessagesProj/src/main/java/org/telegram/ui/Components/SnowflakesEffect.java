/*
 * This is the source code of Telegram for Android v. 5.x.x.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 *
 * Copyright Nikolai Kudashov, 2013-2018.
 */

package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LiteMode;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.Theme;

import java.util.ArrayList;

public class SnowflakesEffect {
    private final BatchParticlesDrawHelper.BatchParticlesBuffer batchParticlesBuffer;
    private Paint batchParticlesPaint;
    private int currentShape = -1;

    private final Paint particlePaint;
    private final Paint particleThinPaint;
    private final Paint bitmapPaint = new Paint();
    private int colorKey = Theme.key_actionBarDefaultTitle;
    private int forcedColor;
    private final int viewType;
    private final int maxCount;

    public boolean occupyStatusBar = true;

    Bitmap particleBitmap;

    private long lastAnimationTime;

    private static volatile float reactiveSpeedFactor = 1.0f;
    private static volatile float reactiveDensityBoost = 0.0f;
    private static volatile float reactiveWindX = 0.0f;

    public static void setReactivePhysics(float speedFactor, float densityBoost, float windX) {
        reactiveSpeedFactor = Utilities.clamp(speedFactor, 2.85f, 0.32f);
        reactiveDensityBoost = Utilities.clamp(densityBoost, 0.90f, 0.0f);
        reactiveWindX = Utilities.clamp(windX, 42.0f, -42.0f);
    }

    public static void resetReactivePhysics() {
        reactiveSpeedFactor = 1.0f;
        reactiveDensityBoost = 0.0f;
        reactiveWindX = 0.0f;
    }

    private class Particle {
        float x;
        float y;
        float vx;
        float vy;
        float velocity;
        float alpha;
        float depthAlpha;
        float swayPhase;
        float swaySpeed;
        float swayAmp;
        float twinkleSpeed;
        float lifeTime;
        float currentTime;
        float scale;
        int type;
        int paintType;

        public void draw(Canvas canvas) {
            float twinkle = 0.82f + 0.18f * (float) Math.sin(swayPhase * twinkleSpeed);
            int a = getAlphaComponent(alpha * depthAlpha * twinkle);
            switch (type) {
                case 0: {
                    if (paintType == 0) {
                        particlePaint.setAlpha(a);
                    } else {
                        particleThinPaint.setAlpha(a);
                    }
                    canvas.drawPoint(x, y, paintType == 0 ? particlePaint : particleThinPaint);
                    break;
                }
                case 1:
                default: {
                    if (particleBitmap == null) {
                        particleBitmap = createParticlesBitmap(false);
                    }
                    bitmapPaint.setAlpha(a);
                    canvas.save();
                    canvas.scale(scale, scale, x, y);
                    canvas.drawBitmap(particleBitmap, x, y, bitmapPaint);
                    canvas.restore();
                    break;
                }
            }

        }
    }

    private final ArrayList<Particle> particles = new ArrayList<>();
    private final ArrayList<Particle> freeParticles = new ArrayList<>();

    private int color;

    public SnowflakesEffect(int viewType) {
        this.viewType = viewType;
        this.maxCount = viewType == 0 ? 100 : 300;
        particlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        particlePaint.setStrokeWidth(dp(2.5f));
        particlePaint.setStrokeCap(Paint.Cap.ROUND);
        particlePaint.setStyle(Paint.Style.STROKE);

        particleThinPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        particleThinPaint.setStrokeWidth(dp(1f));
        particleThinPaint.setStrokeCap(Paint.Cap.ROUND);
        particleThinPaint.setStyle(Paint.Style.STROKE);

        if (BatchParticlesDrawHelper.isAvailable()) {
            batchParticlesBuffer = new BatchParticlesDrawHelper.BatchParticlesBuffer(maxCount);
            currentShape = com.exteragram.messenger.plugins.PluginsController.getSnowShape();
            batchParticlesPaint = BatchParticlesDrawHelper.createBatchParticlesPaint(createParticlesBitmap(true, currentShape));
        } else {
            batchParticlesBuffer = null;
            batchParticlesPaint = null;
        }

        updateColors();

        for (int a = 0; a < 20; a++) {
            freeParticles.add(new Particle());
        }
    }

    public void setForcedColor(int forcedColor) {
        this.forcedColor = forcedColor;
        updateColors();
    }

    public void setColorKey(int key) {
        colorKey = key;
        updateColors();
    }

    public void updateColors() {
        final int color = forcedColor != 0 ? forcedColor : Theme.getColor(colorKey) & 0xffe6e6e6;
        if (this.color != color) {
            this.color = color;
            particlePaint.setColor(color);
            particleThinPaint.setColor(color);
        }
    }

    private void updateParticles(long dt, int maxWidth, int maxHeight) {
        int count = particles.size();
        final int speedPreset = com.exteragram.messenger.plugins.PluginsController.getSnowSpeed();
        final float baseSpeedMul = speedPreset == 0 ? 0.65f : (speedPreset == 2 ? 1.45f : 1.0f);
        final float liveSpeedFactor = viewType == 1 ? reactiveSpeedFactor : (1.0f + (reactiveSpeedFactor - 1.0f) * 0.45f);
        final float speedMul = baseSpeedMul * liveSpeedFactor;
        final float liveWindX = viewType == 1 ? reactiveWindX : (reactiveWindX * 0.55f);
        final float dpiNorm = Math.max(0.75f, Math.min(1.55f, AndroidUtilities.density * 0.42f));
        final float stepScale = dt * speedMul * dpiNorm / 500.0f;
        final float windStep = (dt / 1000.0f) * dp(18.0f);
        final float dtSec = (dt / 1000.0f) * speedMul;
        final float maxY = maxHeight > 0 ? (maxHeight + dp(16)) : Float.MAX_VALUE;
        final float wrapW = maxWidth > 0 ? maxWidth : 0f;
        final float margin = dp(14);
        for (int a = 0; a < count; a++) {
            Particle particle = particles.get(a);
            if (particle.currentTime >= particle.lifeTime || particle.y > maxY) {
                if (freeParticles.size() < 40) {
                    freeParticles.add(particle);
                }
                particles.remove(a);
                a--;
                count--;
                continue;
            }
            if (viewType == 0) {
                if (particle.currentTime < 350.0f) {
                    particle.alpha = CubicBezierInterpolator.EASE_OUT.getInterpolation(particle.currentTime / 350.0f);
                } else {
                    particle.alpha = 1.0f - CubicBezierInterpolator.EASE_IN.getInterpolation((particle.currentTime - 350.0f) / (particle.lifeTime - 350.0f));
                }
            } else {
                if (particle.currentTime < 450.0f) {
                    particle.alpha = CubicBezierInterpolator.EASE_OUT.getInterpolation(particle.currentTime / 450.0f);
                } else if (particle.lifeTime - particle.currentTime < 1600) {
                    particle.alpha = CubicBezierInterpolator.EASE_BOTH.getInterpolation((particle.lifeTime - particle.currentTime) / 1600.0f);
                } else {
                    particle.alpha = 1.0f;
                }
            }
            particle.swayPhase += particle.swaySpeed * dtSec;
            float swayDx = (float) Math.sin(particle.swayPhase) * particle.swayAmp;
            float depthWind = liveWindX * (0.55f + particle.scale * 0.45f);
            particle.x += (particle.vx * particle.velocity + swayDx) * stepScale + depthWind * windStep * 0.08f;
            particle.y += particle.vy * particle.velocity * stepScale;
            if (wrapW > 0f) {
                if (particle.x < -margin) {
                    particle.x += wrapW + margin * 2f;
                } else if (particle.x > wrapW + margin) {
                    particle.x -= wrapW + margin * 2f;
                }
            }
            particle.currentTime += dt;
        }
    }

    public void onDraw(View parent, Canvas canvas) {
        boolean explicitSnow = com.exteragram.messenger.plugins.PluginsController.isSnowEffectEnabled()
                || com.exteragram.messenger.ExteraConfig.getForceSnow();
        if (parent == null || canvas == null || (!explicitSnow && !LiteMode.isEnabled(LiteMode.FLAG_CHAT_BACKGROUND))) {
            return;
        }
        updateColors(); // cheap (cached), follows theme switches: owners never call it
        int desiredShape = com.exteragram.messenger.plugins.PluginsController.getSnowShape();
        if (desiredShape != currentShape) {
            currentShape = desiredShape;
            particleBitmap = null;
            if (batchParticlesBuffer != null) {
                batchParticlesPaint = BatchParticlesDrawHelper.createBatchParticlesPaint(createParticlesBitmap(true, currentShape));
            }
        }

        final boolean heavySnow = com.exteragram.messenger.plugins.PluginsController.getSnowMode() == 1;
        final int densityPreset = com.exteragram.messenger.plugins.PluginsController.getSnowDensity();
        final float baseDensity = heavySnow ? 1.0f : (densityPreset == 0 ? 0.42f : (densityPreset == 2 ? 1.0f : 0.72f));
        final float densityScale = Math.min(1.0f, baseDensity + (viewType == 1 ? reactiveDensityBoost * 0.45f : 0f));
        final float parentArea = Math.max(1, parent.getMeasuredWidth() * parent.getMeasuredHeight());
        final float screenArea = Math.max(1, AndroidUtilities.displaySize.x * AndroidUtilities.displaySize.y);
        final float areaScale = viewType == 1 ? Math.max(0.20f, Math.min(1.0f, parentArea / screenArea)) : 1.0f;
        final int targetMaxCount = Math.min(maxCount, Math.max(1, Math.round(maxCount * areaScale * densityScale)));
        final float surgeSpawnMul = 1.0f + (viewType == 1 ? reactiveDensityBoost * 1.15f : 0f);
        final int createPerFrame = Math.max(1, Math.round((viewType == 0 ? (heavySnow ? 3 : 2) : (heavySnow ? 14 : 8)) * areaScale * Math.max(0.55f, densityScale) * surgeSpawnMul));

        if (batchParticlesBuffer != null) {
            final int count = Math.min(targetMaxCount, particles.size());
            final int texSize = dp(TEXTURE_SIZE_DP);

            for (int a = 0; a < count; a++) {
                Particle particle = particles.get(a);
                final float x = particle.x, y = particle.y;
                final float h = particle.type == 0 ? (texSize / 2f) : (texSize / 2f * particle.scale);
                final float tx = particle.type == 0 ? texSize : 0;
                final float twinkle = 0.80f + 0.20f * (float) Math.sin(particle.swayPhase * particle.twinkleSpeed);
                final float finalAlpha = particle.alpha * particle.depthAlpha * twinkle;

                batchParticlesBuffer.setParticleColor(a, ColorUtils.setAlphaComponent(color, getAlphaComponent(finalAlpha)));
                batchParticlesBuffer.setParticleVertexCords(a, x - h, y - h, x + h, y + h);
                batchParticlesBuffer.setParticleTextureCords(a, tx, 0, tx + texSize, texSize);
            }
            BatchParticlesDrawHelper.draw(canvas, batchParticlesBuffer, count, batchParticlesPaint);
        } else {
            final int count = particles.size();
            for (int a = 0; a < count; a++) {
                Particle particle = particles.get(a);
                particle.draw(canvas);
            }
        }

        if (particles.size() < targetMaxCount) {
            for (int i = 0; i < createPerFrame; i++) {
                if (particles.size() < targetMaxCount && Utilities.random.nextFloat() > 0.7f) {
                    int statusBarHeight = occupyStatusBar ? AndroidUtilities.statusBarHeight : 0;
                    float cx = Utilities.random.nextFloat() * parent.getMeasuredWidth();
                    float cy;
                    if (viewType == 0) {
                        cy = statusBarHeight + Utilities.random.nextFloat() * (parent.getMeasuredHeight() - dp(20) - statusBarHeight);
                    } else {
                        cy = Utilities.random.nextFloat() * (parent.getMeasuredHeight());
                    }

                    int angle = Utilities.random.nextInt(40) - 20 + 90;
                    float vx = (float) Math.cos(Math.PI / 180.0 * angle);
                    float vy = (float) Math.sin(Math.PI / 180.0 * angle);

                    Particle newParticle;
                    if (!freeParticles.isEmpty()) {
                        newParticle = freeParticles.get(0);
                        freeParticles.remove(0);
                    } else {
                        newParticle = new Particle();
                    }
                    newParticle.x = cx;
                    newParticle.y = cy;

                    newParticle.vx = vx;
                    newParticle.vy = vy;

                    newParticle.alpha = 0.0f;
                    newParticle.currentTime = 0;

                    int layer = Utilities.random.nextInt(3);
                    if (layer == 0) {
                        newParticle.scale = 0.52f + Utilities.random.nextFloat() * 0.28f;
                        newParticle.depthAlpha = 0.36f + Utilities.random.nextFloat() * 0.14f;
                        newParticle.velocity = 13.0f + Utilities.random.nextFloat() * 4.0f;
                        newParticle.swayAmp = 5.0f + Utilities.random.nextFloat() * 4.0f;
                    } else if (layer == 1) {
                        newParticle.scale = 0.78f + Utilities.random.nextFloat() * 0.34f;
                        newParticle.depthAlpha = 0.60f + Utilities.random.nextFloat() * 0.18f;
                        newParticle.velocity = 18.0f + Utilities.random.nextFloat() * 5.0f;
                        newParticle.swayAmp = 9.0f + Utilities.random.nextFloat() * 6.0f;
                    } else {
                        newParticle.scale = 1.05f + Utilities.random.nextFloat() * 0.42f;
                        newParticle.depthAlpha = 0.82f + Utilities.random.nextFloat() * 0.16f;
                        newParticle.velocity = 23.0f + Utilities.random.nextFloat() * 6.0f;
                        newParticle.swayAmp = 13.0f + Utilities.random.nextFloat() * 7.0f;
                    }
                    newParticle.swayPhase = Utilities.random.nextFloat() * 6.283185f;
                    newParticle.swaySpeed = 1.2f + Utilities.random.nextFloat() * 1.4f;
                    newParticle.twinkleSpeed = 1.6f + Utilities.random.nextFloat() * 2.2f;
                    newParticle.type = Utilities.random.nextInt(3) == 0 ? 0 : 1;
                    newParticle.paintType = Utilities.random.nextInt(2);

                    if (viewType == 0) {
                        newParticle.lifeTime = 2400 + Utilities.random.nextInt(900);
                    } else {
                        newParticle.lifeTime = 3800 + Utilities.random.nextInt(2600);
                    }
                    particles.add(newParticle);
                }
            }
        }

        long newTime = SystemClock.elapsedRealtime();
        long dt = Utilities.clamp(newTime - lastAnimationTime, 33, 0);
        updateParticles(dt, parent.getMeasuredWidth(), parent.getMeasuredHeight());
        lastAnimationTime = newTime;
        parent.invalidate();
    }

    private static int getAlphaComponent(float alpha) {
        return (int) (255 * Utilities.clamp01(alpha));
    }


    private static final int TEXTURE_SIZE_DP = 10;
    private static Bitmap createParticlesBitmap(boolean useFull) {
        return createParticlesBitmap(useFull, com.exteragram.messenger.plugins.PluginsController.getSnowShape());
    }

    private static Bitmap createParticlesBitmap(boolean useFull, int shape) {
        final Paint particleThinPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        particleThinPaint.setStrokeWidth(dp(0.6f));
        particleThinPaint.setStrokeCap(Paint.Cap.ROUND);
        particleThinPaint.setStrokeJoin(Paint.Join.ROUND);
        particleThinPaint.setStyle(Paint.Style.STROKE);
        particleThinPaint.setColor(0xFFFFFFFF);

        final Paint particleFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        particleFillPaint.setStyle(Paint.Style.FILL);
        particleFillPaint.setColor(0xFFFFFFFF);

        final Bitmap particleBitmap = Bitmap.createBitmap(useFull ? dp(TEXTURE_SIZE_DP * 2) : dp(TEXTURE_SIZE_DP), dp(TEXTURE_SIZE_DP), Bitmap.Config.ARGB_8888);
        final Canvas bitmapCanvas = new Canvas(particleBitmap);
        final float x = dp(TEXTURE_SIZE_DP / 2f);
        final float y = dp(TEXTURE_SIZE_DP / 2f);
        final float r = dp(TEXTURE_SIZE_DP * 0.42f);

        if (shape == 1) {
            // 5-pointed geometric star Path
            android.graphics.Path p = new android.graphics.Path();
            float inner = r * 0.44f;
            for (int i = 0; i < 10; i++) {
                double a = -Math.PI / 2.0 + i * Math.PI / 5.0;
                float rad = (i % 2 == 0) ? r : inner;
                float sx = x + (float) Math.cos(a) * rad;
                float sy = y + (float) Math.sin(a) * rad;
                if (i == 0) p.moveTo(sx, sy);
                else p.lineTo(sx, sy);
            }
            p.close();
            bitmapCanvas.drawPath(p, particleFillPaint);
        } else if (shape == 2) {
            // 4-pointed diamond sparkle Path
            android.graphics.Path p = new android.graphics.Path();
            float in = r * 0.25f;
            p.moveTo(x, y - r);
            p.quadTo(x + in * 0.6f, y - in * 0.6f, x + r, y);
            p.quadTo(x + in * 0.6f, y + in * 0.6f, x, y + r);
            p.quadTo(x - in * 0.6f, y + in * 0.6f, x - r, y);
            p.quadTo(x - in * 0.6f, y - in * 0.6f, x, y - r);
            p.close();
            bitmapCanvas.drawPath(p, particleFillPaint);
        } else if (shape == 3) {
            // Cubic-Bezier vector heart Path
            android.graphics.Path p = new android.graphics.Path();
            p.moveTo(x, y + r * 0.82f);
            p.cubicTo(x - r * 1.15f, y + r * 0.15f, x - r * 0.95f, y - r * 0.85f, x, y - r * 0.28f);
            p.cubicTo(x + r * 0.95f, y - r * 0.85f, x + r * 1.15f, y + r * 0.15f, x, y + r * 0.82f);
            p.close();
            bitmapCanvas.drawPath(p, particleFillPaint);
        } else {
            // 6-pointed crystalline snowflake
            final float px = dpf2(2.0f) * 2;
            final float px1 = -dpf2(0.57f) * 2;
            final float py1 = dpf2(1.55f) * 2;
            final float angleDiff = (float) (Math.PI / 180 * 60);
            float angle = (float) -Math.PI / 2;
            for (int a = 0; a < 6; a++) {
                float x1 = (float) Math.cos(angle) * px;
                float y1 = (float) Math.sin(angle) * px;
                float cx = x1 * 0.66f;
                float cy = y1 * 0.66f;
                bitmapCanvas.drawLine(x, y, x + x1, y + y1, particleThinPaint);

                float angle2 = (float) (angle - Math.PI / 2);
                x1 = (float) (Math.cos(angle2) * px1 - Math.sin(angle2) * py1);
                y1 = (float) (Math.sin(angle2) * px1 + Math.cos(angle2) * py1);
                bitmapCanvas.drawLine(x + cx, y + cy, x + x1, y + y1, particleThinPaint);

                x1 = (float) (-Math.cos(angle2) * px1 - Math.sin(angle2) * py1);
                y1 = (float) (-Math.sin(angle2) * px1 + Math.cos(angle2) * py1);
                bitmapCanvas.drawLine(x + cx, y + cy, x + x1, y + y1, particleThinPaint);

                angle += angleDiff;
            }
        }

        if (useFull) {
            final Paint particlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            particlePaint.setStrokeWidth(dp(1.5f));
            particlePaint.setStrokeCap(Paint.Cap.ROUND);
            particlePaint.setStyle(Paint.Style.STROKE);
            particlePaint.setColor(0xFFFFFFFF);
            bitmapCanvas.drawPoint(dp(TEXTURE_SIZE_DP * 1.5f), dp(TEXTURE_SIZE_DP / 2f), particlePaint);
        }

        return particleBitmap;
    }
}
