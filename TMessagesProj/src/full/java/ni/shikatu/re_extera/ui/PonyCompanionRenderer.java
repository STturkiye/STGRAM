package ni.shikatu.re_extera.ui;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import androidx.core.graphics.ColorUtils;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;

/**
 * High-craft procedural Android Canvas vector renderer for all 6 original pony companions.
 * Zero raw Unicode emojis and zero bitmap/copyrighted assets.
 */
public final class PonyCompanionRenderer {
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path path = new Path();
    private final Path path2 = new Path();
    private final RectF rect = new RectF();
    private final Matrix shaderMatrix = new Matrix();
    private final CompanionWardrobe wardrobe = new CompanionWardrobe();
    private static final int MESH_COLS = 6;
    private static final int MESH_ROWS = 6;
    private final float[] meshVerts = new float[(MESH_COLS + 1) * (MESH_ROWS + 1) * 2];

    // Cached zero-allocation unit RadialGradients keyed by colors (eliminates per-frame GC churn)
    private RadialGradient cachedOvalGrad;
    private int cachedOvalLight = 0, cachedOvalShade = 0;
    private RadialGradient cachedCircleGrad;
    private int cachedCircleLight = 0, cachedCircleShade = 0;
    private RadialGradient cachedHornGrad;
    private int cachedHornTint = 0;
    private RadialGradient cachedShieldGrad;
    private int cachedShieldTint = 0;

    public PonyCompanionRenderer() {
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
        textPaint.setTypeface(AndroidUtilities.bold());
    }

    public void drawPony(
            Canvas canvas,
            PonyCompanionData.PonyProfile p,
            float cx,
            float feetY,
            float scale,
            float facingDir,      // +1 right, -1 left
            float timeSec,
            float walkPhase,      // advances when trotting/flying
            float walkAmount,     // 0..1
            float wingFlapDeg,    // smooth wing angle
            float headPitchDeg,   // nods/reads messages
            float blinkProgress,  // 0 open .. 1 closed
            float snowOnHead,     // 0..1 snow accumulating on mane/head
            float magicGlow,      // 0..1 horn aura / sparkle boost
            boolean dragging,
            boolean musicPlaying
    ) {
        drawPony(canvas, p, cx, feetY, scale, facingDir, timeSec, walkPhase, walkAmount,
                wingFlapDeg, headPitchDeg, blinkProgress, snowOnHead, magicGlow,
                dragging, musicPlaying, false);
    }

    public void drawPony(
            Canvas canvas,
            PonyCompanionData.PonyProfile p,
            float cx,
            float feetY,
            float scale,
            float facingDir,      // +1 right, -1 left
            float timeSec,
            float walkPhase,      // advances when trotting/flying
            float walkAmount,     // 0..1
            float wingFlapDeg,    // smooth wing angle
            float headPitchDeg,   // nods/reads messages
            float blinkProgress,  // 0 open .. 1 closed
            float snowOnHead,     // 0..1 snow accumulating on mane/head
            float magicGlow,      // 0..1 horn aura / sparkle boost
            boolean dragging,
            boolean musicPlaying,
            boolean airborne
    ) {
        drawPony(canvas, p, cx, feetY, scale, facingDir, timeSec, walkPhase, walkAmount,
                wingFlapDeg, headPitchDeg, blinkProgress, snowOnHead, magicGlow,
                dragging, musicPlaying, airborne, 0, 0, 0f, false);
    }

    public void drawPony(
            Canvas canvas,
            PonyCompanionData.PonyProfile p,
            float cx,
            float feetY,
            float scale,
            float facingDir,
            float timeSec,
            float walkPhase,
            float walkAmount,
            float wingFlapDeg,
            float headPitchDeg,
            float blinkProgress,
            float snowOnHead,
            float magicGlow,
            boolean dragging,
            boolean musicPlaying,
            boolean airborne,
            int accessoryId,
            int activeMood,
            float emoteAlpha,
            boolean talking
    ) {
        if (p == null || scale <= 0.02f) {
            return;
        }
        // Prefer high-craft 4-frame cartoon walk/fly animation sprites + 512px HD idle!
        Bitmap sprite = selectCartoonFrame(p, walkPhase, walkAmount, timeSec, dragging, airborne);
        if (sprite != null && !sprite.isRecycled()) {
            drawStudioPonySprite(canvas, p, sprite, cx, feetY, scale, facingDir, timeSec,
                    walkPhase, walkAmount, headPitchDeg, blinkProgress, snowOnHead, magicGlow,
                    dragging, musicPlaying, airborne, accessoryId, activeMood, emoteAlpha, talking);
            return;
        }
        int outlineColor = ColorUtils.blendARGB(p.coatShade, Color.BLACK, 0.36f);
        float bob = (p.hasWings && walkAmount > 0.15f)
                ? (float) Math.sin(timeSec * 3.1f) * AndroidUtilities.dpf2(2.6f)
                : (float) Math.abs(Math.sin(walkPhase)) * (-AndroidUtilities.dpf2(2.8f) * walkAmount);
        float breath = (float) Math.sin(timeSec * 2.1f) * AndroidUtilities.dpf2(0.75f);

        canvas.save();
        canvas.translate(cx, feetY + bob);

        // Soft ground contact shadow (fades when flying high)
        float shadowScale = p.hasWings ? (0.85f - 0.12f * (float) Math.sin(timeSec * 2.5f)) : 1.0f;
        fillPaint.setColor(Color.argb(56, 18, 32, 52));
        rect.set(-AndroidUtilities.dpf2(20f) * scale * shadowScale, -AndroidUtilities.dpf2(3.5f) * scale,
                AndroidUtilities.dpf2(20f) * scale * shadowScale, AndroidUtilities.dpf2(3.0f) * scale);
        canvas.drawOval(rect, fillPaint);

        canvas.scale(scale * (facingDir >= 0 ? 1f : -1f), scale);

        float bodyCenterX = 0f;
        float bodyCenterY = -AndroidUtilities.dpf2(23f) + breath;
        float bodyRx = AndroidUtilities.dpf2(16.5f);
        float bodyRy = AndroidUtilities.dpf2(10.5f);

        float legSwing = (float) Math.sin(walkPhase) * (dragging ? 26f : 19f * walkAmount + 2.0f);
        float musicBounce = musicPlaying ? (float) Math.abs(Math.sin(timeSec * 6.4f)) * 9f : 0f;

        // 1. Flowing Tail (behind torso)
        drawTail(canvas, p, bodyCenterX - bodyRx + AndroidUtilities.dpf2(2f), bodyCenterY - AndroidUtilities.dpf2(2f), timeSec, walkAmount);

        // 2. Back legs
        drawLeg(canvas, p, outlineColor, bodyCenterX - AndroidUtilities.dpf2(10f), bodyCenterY + AndroidUtilities.dpf2(5f), -legSwing + musicBounce * 0.4f, true);
        drawLeg(canvas, p, outlineColor, bodyCenterX + AndroidUtilities.dpf2(8f), bodyCenterY + AndroidUtilities.dpf2(5f), legSwing - musicBounce * 0.4f, true);

        // 3. Back wing (for Pegasus / Alicorn)
        if (p.hasWings) {
            drawWing(canvas, p, outlineColor, bodyCenterX - AndroidUtilities.dpf2(2f), bodyCenterY - AndroidUtilities.dpf2(6f), wingFlapDeg - 10f, true);
        }

        // 4. Shaded rounded torso
        drawShadedOval(canvas, bodyCenterX, bodyCenterY, bodyRx, bodyRy, p.coatColor, p.coatShade, outlineColor);

        // 5. Cutie-Mark / Role Emblem on flank
        drawRoleEmblem(canvas, p, bodyCenterX - AndroidUtilities.dpf2(7.5f), bodyCenterY + AndroidUtilities.dpf2(0.4f));

        // 6. Front legs
        drawLeg(canvas, p, outlineColor, bodyCenterX - AndroidUtilities.dpf2(7f), bodyCenterY + AndroidUtilities.dpf2(6f), legSwing, false);
        drawLeg(canvas, p, outlineColor, bodyCenterX + AndroidUtilities.dpf2(10.5f), bodyCenterY + AndroidUtilities.dpf2(5.5f), -legSwing - musicBounce, false);

        // 7. Graceful Neck
        path.reset();
        path.moveTo(bodyCenterX + AndroidUtilities.dpf2(5f), bodyCenterY - AndroidUtilities.dpf2(6f));
        path.quadTo(bodyCenterX + AndroidUtilities.dpf2(9f), bodyCenterY - AndroidUtilities.dpf2(16f),
                bodyCenterX + AndroidUtilities.dpf2(11f), bodyCenterY - AndroidUtilities.dpf2(22f));
        path.lineTo(bodyCenterX + AndroidUtilities.dpf2(17.5f), bodyCenterY - AndroidUtilities.dpf2(21f));
        path.quadTo(bodyCenterX + AndroidUtilities.dpf2(15f), bodyCenterY - AndroidUtilities.dpf2(10f),
                bodyCenterX + AndroidUtilities.dpf2(14.5f), bodyCenterY - AndroidUtilities.dpf2(1f));
        path.close();
        fillPaint.setShader(null);
        fillPaint.setColor(p.coatColor);
        canvas.drawPath(path, fillPaint);

        // 8. Front wing
        if (p.hasWings) {
            drawWing(canvas, p, outlineColor, bodyCenterX + AndroidUtilities.dpf2(1.5f), bodyCenterY - AndroidUtilities.dpf2(4f), wingFlapDeg, false);
        }

        // 9. Head Group (rotates with headPitchDeg!)
        float headX = bodyCenterX + AndroidUtilities.dpf2(14.5f);
        float headY = bodyCenterY - AndroidUtilities.dpf2(22.5f) + breath * 0.4f;
        canvas.save();
        canvas.translate(headX, headY);
        canvas.rotate(headPitchDeg);

        // Back ear
        drawEar(canvas, p, outlineColor, -AndroidUtilities.dpf2(5.8f), -AndroidUtilities.dpf2(9.2f), true);

        // Back mane locks flowing over neck
        drawBackMane(canvas, p, timeSec);

        // Head sphere + cute gentle muzzle
        drawShadedCircle(canvas, 0f, 0f, AndroidUtilities.dpf2(11.6f), p.coatColor, p.coatShade, outlineColor);
        fillPaint.setColor(p.coatColor);
        rect.set(AndroidUtilities.dpf2(4.2f), AndroidUtilities.dpf2(0.8f), AndroidUtilities.dpf2(13.6f), AndroidUtilities.dpf2(7.8f));
        canvas.drawRoundRect(rect, AndroidUtilities.dpf2(4.2f), AndroidUtilities.dpf2(4.2f), fillPaint);
        strokePaint.setColor(outlineColor);
        strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.0f));
        canvas.drawArc(rect, -60f, 165f, false, strokePaint);

        // Tiny nostril & warm smile
        fillPaint.setColor(outlineColor);
        canvas.drawCircle(AndroidUtilities.dpf2(11.2f), AndroidUtilities.dpf2(3.6f), AndroidUtilities.dpf2(0.85f), fillPaint);
        strokePaint.setColor(outlineColor);
        strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.0f));
        rect.set(AndroidUtilities.dpf2(7.0f), AndroidUtilities.dpf2(3.6f), AndroidUtilities.dpf2(12.2f), AndroidUtilities.dpf2(6.6f));
        canvas.drawArc(rect, 15f, 105f, false, strokePaint);

        // Front ear
        drawEar(canvas, p, outlineColor, -AndroidUtilities.dpf2(1.2f), -AndroidUtilities.dpf2(9.6f), false);

        // Expressive glossy anime-style pony eye + soft warm cheek blush
        drawPonyEye(canvas, p, AndroidUtilities.dpf2(3.8f), -AndroidUtilities.dpf2(0.8f), blinkProgress);
        fillPaint.setShader(null);
        fillPaint.setColor(Color.argb(62, 246, 122, 152));
        rect.set(AndroidUtilities.dpf2(0.2f), AndroidUtilities.dpf2(3.2f), AndroidUtilities.dpf2(5.2f), AndroidUtilities.dpf2(6.0f));
        canvas.drawOval(rect, fillPaint);

        // Front bangs / forelock mane
        drawForelockMane(canvas, p, timeSec);

        // Horn & shimmering magic aura (Alicorn / Unicorn)
        if (p.hasHorn) {
            drawHorn(canvas, p, outlineColor, AndroidUtilities.dpf2(4.5f), -AndroidUtilities.dpf2(9.8f), magicGlow, timeSec);
        }

        // Applejack-style warm western hat
        if (p.hasHat) {
            drawWesternHat(canvas, -AndroidUtilities.dpf2(1.2f), -AndroidUtilities.dpf2(10.5f));
        }

        // Headphones when music/voice note is playing!
        if (musicPlaying) {
            int ac = Theme.getColor(Theme.key_featuredStickers_addButton);
            strokePaint.setColor(ac);
            strokePaint.setStrokeWidth(AndroidUtilities.dpf2(2.2f));
            rect.set(-AndroidUtilities.dpf2(12.2f), -AndroidUtilities.dpf2(12.5f), AndroidUtilities.dpf2(10.0f), AndroidUtilities.dpf2(10.0f));
            canvas.drawArc(rect, -165f, 130f, false, strokePaint);
            fillPaint.setColor(ac);
            canvas.drawCircle(-AndroidUtilities.dpf2(5.2f), AndroidUtilities.dpf2(0.2f), AndroidUtilities.dpf2(3.4f), fillPaint);
            fillPaint.setColor(ColorUtils.blendARGB(ac, Color.WHITE, 0.35f));
            canvas.drawCircle(-AndroidUtilities.dpf2(5.2f), AndroidUtilities.dpf2(0.2f), AndroidUtilities.dpf2(1.6f), fillPaint);
        }

        // Real flake-accumulated snow dusting on head/mane/hat!
        if (snowOnHead > 0.04f) {
            int sa = (int) (242 * Math.min(1.0f, snowOnHead * 1.5f));
            float sh = AndroidUtilities.dpf2(1.6f + 4.4f * snowOnHead);
            fillPaint.setColor(ColorUtils.setAlphaComponent(Color.WHITE, sa));
            float sy = p.hasHat ? -AndroidUtilities.dpf2(18.5f) : -AndroidUtilities.dpf2(12.2f);
            rect.set(-AndroidUtilities.dpf2(8.0f), sy - sh * 0.5f, AndroidUtilities.dpf2(5.0f), sy + sh * 0.6f);
            canvas.drawOval(rect, fillPaint);
        }

        canvas.restore(); // end head

        // 10. Signature ambient aura particles (butterflies / diamonds / stars)
        drawSignatureAmbient(canvas, p, bodyCenterX, bodyCenterY, timeSec, magicGlow);

        canvas.restore();
    }

    private Bitmap selectCartoonFrame(
            PonyCompanionData.PonyProfile p,
            float walkPhase,
            float walkAmount,
            float timeSec,
            boolean dragging,
            boolean airborne
    ) {
        if (!CompanionSprites.hasAnimFrames(p.id)) {
            return CompanionSprites.getPonyBitmap(null, p.id);
        }
        if (airborne || dragging) {
            if (p.id == PonyCompanionData.PONY_RAINBOW) {
                // Alternate super-speed flight (f2) & aerial hover (f3)
                int f = ((int) (timeSec * 5.2f)) % 2 == 0 ? 2 : 3;
                return CompanionSprites.getPonyFrameBitmap(null, p.id, f);
            }
            return CompanionSprites.getPonyFrameBitmap(null, p.id, 3);
        }
        if (walkAmount > 0.14f) {
            // Smooth 4-step cartoon walk cycle (f0 -> f1 -> f2 -> f1)
            int step = ((int) Math.floor(walkPhase * 1.15f)) & 3;
            int fIdx = (step == 0) ? 0 : (step == 2 ? 2 : 1);
            if (p.id == PonyCompanionData.PONY_RAINBOW) {
                fIdx = (step == 0 || step == 2) ? 1 : 0;
            }
            return CompanionSprites.getPonyFrameBitmap(null, p.id, fIdx);
        }
        return CompanionSprites.getPonyBitmap(null, p.id);
    }

    /**
     * Renders the studio-illustrated transparent WebP pony sprite with smooth
     * 120Hz cartoon walk/fly cycles + 6x6 articulated mesh leg/wing motion.
     */
    private void drawStudioPonySprite(
            Canvas canvas,
            PonyCompanionData.PonyProfile p,
            Bitmap sprite,
            float cx,
            float feetY,
            float scale,
            float facingDir,
            float timeSec,
            float walkPhase,
            float walkAmount,
            float headPitchDeg,
            float blinkProgress,
            float snowOnHead,
            float magicGlow,
            boolean dragging,
            boolean musicPlaying,
            boolean airborne,
            int accessoryId,
            int activeMood,
            float emoteAlpha,
            boolean talking
    ) {
        boolean resting = (activeMood == CompanionWardrobe.MOOD_SLEEPY || activeMood == CompanionWardrobe.MOOD_RESTING) && walkAmount < 0.1f && !dragging;
        float breathRate = resting ? 1.25f : (activeMood == CompanionWardrobe.MOOD_CHEERFUL || activeMood == CompanionWardrobe.MOOD_CELEBRATING ? 3.2f : 2.2f);
        float bob = (airborne || (p.hasWings && walkAmount > 0.15f))
                ? (float) Math.sin(timeSec * 4.4f) * AndroidUtilities.dpf2(4.6f)
                : (float) Math.abs(Math.sin(walkPhase)) * (-AndroidUtilities.dpf2(4.2f) * walkAmount);
        float musicBounce = musicPlaying ? (float) Math.abs(Math.sin(timeSec * 6.4f)) * (-AndroidUtilities.dpf2(4.0f)) : 0f;
        float talkBounce = talking ? (float) Math.sin(timeSec * 19.5f) * AndroidUtilities.dpf2(1.4f) : 0f;
        float shiverX = (activeMood == CompanionWardrobe.MOOD_SHIVERING && !dragging)
                ? (float) Math.sin(timeSec * 36.0f) * AndroidUtilities.dpf2(1.2f) : 0f;
        float breath = (float) Math.sin(timeSec * breathRate);
        float sx = (1.0f - breath * 0.018f) * (dragging ? 1.06f : (resting ? 1.04f : 1.0f));
        float sy = (1.0f + breath * 0.022f) * (dragging ? 0.94f : (resting ? 0.91f : 1.0f));
        float tiltDeg = (dragging ? (float) Math.sin(timeSec * 14f) * 8.5f : (float) Math.sin(walkPhase) * 3.8f * walkAmount)
                + headPitchDeg * 0.35f
                + (talking ? (float) Math.sin(timeSec * 17f) * 2.2f : 0f);

        float size = AndroidUtilities.dpf2(72f) * scale;

        canvas.save();
        canvas.translate(cx + shiverX, feetY);

        // Soft ground contact shadow (fades when flying high!)
        if (!airborne) {
            float shadowScale = p.hasWings ? (0.82f - 0.10f * (float) Math.sin(timeSec * 3.8f)) : 1.0f;
            fillPaint.setShader(null);
            fillPaint.setColor(Color.argb(62, 18, 32, 52));
            rect.set(-size * 0.34f * shadowScale, -AndroidUtilities.dpf2(4.0f) * scale,
                    size * 0.34f * shadowScale, AndroidUtilities.dpf2(3.5f) * scale);
            canvas.drawOval(rect, fillPaint);
        }

        // Soft magic glow aura behind unicorn/alicorn when active
        if (p.hasHorn && magicGlow > 0.18f) {
            float gr = size * 0.52f;
            if (cachedHornGrad == null || cachedHornTint != p.emblemColor) {
                cachedHornTint = p.emblemColor;
                cachedHornGrad = new RadialGradient(
                        0f, 0f, 1.0f,
                        new int[]{ColorUtils.setAlphaComponent(p.emblemColor, 105), ColorUtils.setAlphaComponent(p.emblemColor, 0)},
                        null, Shader.TileMode.CLAMP
                );
            }
            shaderMatrix.setScale(gr, gr);
            shaderMatrix.postTranslate(0f, -size * 0.52f + bob);
            cachedHornGrad.setLocalMatrix(shaderMatrix);
            fillPaint.setShader(cachedHornGrad);
            canvas.drawCircle(0f, -size * 0.52f + bob, gr, fillPaint);
            fillPaint.setShader(null);
        }

        canvas.translate(0f, bob + musicBounce + talkBounce);
        canvas.rotate(tiltDeg);
        canvas.scale((facingDir >= 0 ? 1f : -1f) * sx, sy);

        // Articulated 6x6 cartoon mesh deformation (swings hooves during walk, flutters wings & nods muzzle when talking!)
        float left = -size * 0.5f;
        float top = -size * 0.96f;
        boolean singleFramePony = !CompanionSprites.hasAnimFrames(p.id);
        float legAmp = (singleFramePony ? 0.085f : 0.032f) * size * (walkAmount + (dragging ? 0.6f : 0f));
        float wingAmp = (p.hasWings ? (airborne ? 0.075f : 0.032f) : 0f) * size;
        float legSin = (float) Math.sin(walkPhase * 1.6f);
        float wingSin = (float) Math.sin(timeSec * (airborne ? 13.5f : 4.2f));
        float tailSin = (float) Math.sin(timeSec * 3.8f + walkPhase * 0.4f);
        float jawSin = talking ? (float) Math.sin(timeSec * 21.0f) * size * 0.016f : 0f;

        int vi = 0;
        for (int row = 0; row <= MESH_ROWS; row++) {
            float v = row / (float) MESH_ROWS;
            for (int col = 0; col <= MESH_COLS; col++) {
                float u = col / (float) MESH_COLS;
                float px = left + u * size;
                float py = top + v * size;

                // Lower legs (v > 0.62): front & back hooves swing in opposite phase!
                if (v > 0.62f && legAmp > 0.2f) {
                    float legWeight = (v - 0.62f) / 0.38f;
                    float frontBackSign = u > 0.52f ? 1.0f : -1.0f;
                    px += legSin * legAmp * legWeight * frontBackSign;
                    py -= Math.abs(legSin) * legAmp * 0.35f * legWeight * (frontBackSign > 0 ? 1f : 0.5f);
                }
                // Wings region (upper-left u < 0.55, v in 0.15..0.55): smooth wing flutter!
                if (wingAmp > 0.2f && u < 0.55f && v > 0.12f && v < 0.58f) {
                    float wWeight = (0.55f - u) / 0.55f;
                    py += wingSin * wingAmp * wWeight;
                }
                // Tail region (far left u < 0.34, v > 0.45): gentle lively tail swish!
                if (u < 0.34f && v > 0.42f) {
                    float tWeight = (0.34f - u) / 0.34f;
                    py += tailSin * size * 0.022f * tWeight;
                }
                // Muzzle lip-sync bounce when talking (front-upper-mid right u > 0.62, v in 0.26..0.48)
                if (talking && u > 0.60f && v > 0.24f && v < 0.50f) {
                    py += jawSin * ((u - 0.60f) / 0.40f);
                }

                meshVerts[vi++] = px;
                meshVerts[vi++] = py;
            }
        }
        canvas.drawBitmapMesh(sprite, MESH_COLS, MESH_ROWS, meshVerts, 0, null, 0, bitmapPaint);

        // Cartoon eye-blink/sleepy-lid, warm blush & wearable Wardrobe Accessory!
        int effectiveAcc = (accessoryId == 0 && musicPlaying) ? CompanionWardrobe.ACC_HEADPHONES : accessoryId;
        wardrobe.drawPonyFaceAndAccessory(canvas, p, size, effectiveAcc, activeMood, blinkProgress, talking, timeSec);

        // Real flake-accumulated snow dusting cap on head/mane/hat
        if (snowOnHead > 0.06f) {
            int sa = (int) (238 * Math.min(1.0f, snowOnHead * 1.4f));
            float sh = AndroidUtilities.dpf2(1.8f + 4.2f * snowOnHead) * scale;
            fillPaint.setColor(ColorUtils.setAlphaComponent(Color.WHITE, sa));
            rect.set(-size * 0.16f, -size * 0.89f - sh * 0.5f, size * 0.24f, -size * 0.85f + sh * 0.6f);
            canvas.drawOval(rect, fillPaint);
        }

        // Signature ambient aura particles (butterflies / diamonds / stars)
        drawSignatureAmbient(canvas, p, 0f, -size * 0.34f, timeSec, magicGlow);

        canvas.restore();

        // Floating music note & 16-mood emotion badge in unflipped world space above head!
        if (musicPlaying) {
            wardrobe.drawFloatingMusicNote(canvas, cx - facingDir * size * 0.32f, feetY - size * 0.86f + bob, timeSec, p.emblemColor);
        }
        if (activeMood > 0 && emoteAlpha > 0.03f) {
            wardrobe.drawFloatingMoodEmote(canvas, activeMood, cx + facingDir * size * 0.30f, feetY - size * 0.88f + bob, emoteAlpha, timeSec, p.emblemColor);
        }
    }

    public CompanionWardrobe getWardrobe() {
        return wardrobe;
    }

    /** Subtle calm crescent moon & tiny star halo above the pony during night hours (20:00–07:00). */
    public void drawNightMoonHalo(Canvas canvas, float cx, float cy, float timeSec) {
        float pulse = 0.72f + 0.28f * (float) Math.sin(timeSec * 2.2f);
        float floatY = cy + (float) Math.sin(timeSec * 1.4f) * AndroidUtilities.dpf2(2.2f);
        fillPaint.setShader(null);
        fillPaint.setColor(Color.argb((int) (185 * pulse), 255, 232, 156));
        float r = AndroidUtilities.dpf2(4.6f);
        canvas.drawCircle(cx, floatY, r, fillPaint);
        fillPaint.setColor(Color.argb((int) (210 * pulse), 28, 36, 56));
        canvas.drawCircle(cx + r * 0.42f, floatY - r * 0.22f, r * 0.86f, fillPaint);
        fillPaint.setColor(Color.argb((int) (210 * pulse), 255, 246, 200));
        drawMiniStar(canvas, cx - AndroidUtilities.dpf2(7.5f), floatY - AndroidUtilities.dpf2(3.0f), AndroidUtilities.dpf2(2.3f * pulse));
    }

    /**
     * Translucent glowing magic barrier dome raised by Bilge Yildiz / Safir Elmas
     * when deflecting an incoming snowball back at the snowman.
     */
    public void drawMagicShield(Canvas canvas, PonyCompanionData.PonyProfile p, float cx, float cy, float lifeFrac, float timeSec) {
        if (p == null || lifeFrac <= 0.01f) {
            return;
        }
        float pulse = 0.94f + 0.06f * (float) Math.sin(timeSec * 14f);
        float alphaCurve = Math.max(0f, Math.min(1f, lifeFrac * 1.4f));
        float r = AndroidUtilities.dpf2(31f + (1f - lifeFrac) * 9f) * pulse;
        int tint = p.emblemColor;

        if (cachedShieldGrad == null || cachedShieldTint != tint) {
            cachedShieldTint = tint;
            cachedShieldGrad = new RadialGradient(
                    0f, 0f, 1.0f,
                    new int[]{
                            ColorUtils.setAlphaComponent(tint, 32),
                            ColorUtils.setAlphaComponent(tint, 96),
                            ColorUtils.setAlphaComponent(Color.WHITE, 210)
                    },
                    new float[]{0f, 0.72f, 1f},
                    Shader.TileMode.CLAMP
            );
        }
        shaderMatrix.setScale(Math.max(4f, r), Math.max(4f, r));
        shaderMatrix.postTranslate(cx, cy);
        cachedShieldGrad.setLocalMatrix(shaderMatrix);
        fillPaint.setShader(cachedShieldGrad);
        fillPaint.setAlpha((int) (255 * alphaCurve));
        canvas.drawCircle(cx, cy, r, fillPaint);
        fillPaint.setAlpha(255);
        fillPaint.setShader(null);

        strokePaint.setColor(ColorUtils.setAlphaComponent(Color.WHITE, (int) (220 * alphaCurve)));
        strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.8f));
        canvas.drawCircle(cx, cy, r, strokePaint);

        strokePaint.setColor(ColorUtils.setAlphaComponent(tint, (int) (185 * alphaCurve)));
        strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.1f));
        rect.set(cx - r * 0.88f, cy - r * 0.88f, cx + r * 0.88f, cy + r * 0.88f);
        canvas.drawArc(rect, timeSec * 140f, 110f, false, strokePaint);
        canvas.drawArc(rect, timeSec * 140f + 180f, 110f, false, strokePaint);

        fillPaint.setColor(ColorUtils.setAlphaComponent(Color.WHITE, (int) (235 * alphaCurve)));
        for (int k = 0; k < 4; k++) {
            float ang = timeSec * 3.2f + k * 1.5708f;
            float sx = cx + (float) Math.cos(ang) * r;
            float sy = cy + (float) Math.sin(ang) * r;
            if (p.id == PonyCompanionData.PONY_RARITY) {
                drawMiniDiamond(canvas, sx, sy, AndroidUtilities.dpf2(3.6f * alphaCurve));
            } else {
                drawMiniStar(canvas, sx, sy, AndroidUtilities.dpf2(4.0f * alphaCurve));
            }
        }
    }

    /**
     * Silky 6-band fading rainbow flight trail behind Gokkusagi Ruzgari.
     */
    public void drawRainbowTrail(Canvas canvas, float[] xs, float[] ys, float[] lifes, int count) {
        if (count < 2) {
            return;
        }
        int[] bands = {
                Color.rgb(236, 62, 74), Color.rgb(252, 148, 42), Color.rgb(252, 224, 62),
                Color.rgb(86, 198, 92), Color.rgb(54, 152, 236), Color.rgb(142, 78, 212)
        };
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < count; i++) {
            float l = lifes[i];
            if (l <= 0.02f) {
                continue;
            }
            float frac = Math.min(1f, l / 0.55f);
            float r = AndroidUtilities.dpf2(2.6f * frac + 0.8f);
            for (int b = 0; b < bands.length; b++) {
                float oy = (b - 2.5f) * AndroidUtilities.dpf2(3.0f);
                fillPaint.setShader(null);
                fillPaint.setColor(ColorUtils.setAlphaComponent(bands[b], (int) (145 * frac)));
                canvas.drawCircle(xs[i], ys[i] + oy, r, fillPaint);
            }
        }
    }

    /**
     * Subtle crisp snow hoof-print indentations left when Gunes Hasadi trots on snow.
     */
    public void drawHoofPrints(Canvas canvas, float[] xs, float[] ys, float[] lifes, int count) {
        fillPaint.setShader(null);
        int shade = Color.rgb(166, 194, 222);
        for (int i = 0; i < count; i++) {
            float l = lifes[i];
            if (l <= 0.02f) {
                continue;
            }
            float frac = Math.min(1f, l / 3.2f);
            fillPaint.setColor(ColorUtils.setAlphaComponent(shade, (int) (135 * frac)));
            rect.set(xs[i] - AndroidUtilities.dpf2(3.6f), ys[i] - AndroidUtilities.dpf2(1.4f),
                    xs[i] + AndroidUtilities.dpf2(3.6f), ys[i] + AndroidUtilities.dpf2(1.6f));
            canvas.drawOval(rect, fillPaint);
        }
    }

    public void drawSpeechBubble(Canvas canvas, String text, float anchorX, float anchorTopY, int viewW) {
        if (text == null || text.isEmpty()) {
            return;
        }
        textPaint.setTextSize(AndroidUtilities.dpf2(10.5f));
        float padH = AndroidUtilities.dpf2(9.5f);
        float padV = AndroidUtilities.dpf2(5.5f);
        float maxTextW = Math.min(AndroidUtilities.dpf2(178f), viewW * 0.52f);
        String display = text;
        if (textPaint.measureText(display) > maxTextW) {
            while (display.length() > 8 && textPaint.measureText(display + "...") > maxTextW) {
                display = display.substring(0, display.length() - 1);
            }
            display = display + "...";
        }
        float tw = textPaint.measureText(display);
        float bw = tw + padH * 2f;
        float bh = AndroidUtilities.dpf2(23f) + padV * 0.4f;

        float left = anchorX - bw * 0.5f;
        if (left < AndroidUtilities.dp(8)) left = AndroidUtilities.dp(8);
        if (left + bw > viewW - AndroidUtilities.dp(8)) left = viewW - AndroidUtilities.dp(8) - bw;
        float top = anchorTopY - bh - AndroidUtilities.dpf2(8f);
        if (top < AndroidUtilities.statusBarHeight + AndroidUtilities.dp(62)) {
            top = AndroidUtilities.statusBarHeight + AndroidUtilities.dp(62);
        }

        // Soft shadow + pure Theme.key_* rounded pill
        fillPaint.setShader(null);
        fillPaint.setColor(Color.argb(40, 0, 0, 0));
        rect.set(left, top + AndroidUtilities.dpf2(1.5f), left + bw, top + bh + AndroidUtilities.dpf2(1.5f));
        canvas.drawRoundRect(rect, bh * 0.46f, bh * 0.46f, fillPaint);

        fillPaint.setColor(Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhite), 0.96f));
        rect.set(left, top, left + bw, top + bh);
        canvas.drawRoundRect(rect, bh * 0.46f, bh * 0.46f, fillPaint);

        strokePaint.setColor(Theme.getColor(Theme.key_divider));
        strokePaint.setStrokeWidth(AndroidUtilities.dpf2(0.9f));
        canvas.drawRoundRect(rect, bh * 0.46f, bh * 0.46f, strokePaint);

        // Little pointer triangle pointing to the pony
        float px = Math.max(left + AndroidUtilities.dp(12), Math.min(left + bw - AndroidUtilities.dp(12), anchorX));
        path.reset();
        path.moveTo(px - AndroidUtilities.dpf2(4.5f), top + bh - AndroidUtilities.dpf2(0.5f));
        path.lineTo(px, top + bh + AndroidUtilities.dpf2(5.0f));
        path.lineTo(px + AndroidUtilities.dpf2(4.5f), top + bh - AndroidUtilities.dpf2(0.5f));
        path.close();
        fillPaint.setColor(Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhite), 0.96f));
        canvas.drawPath(path, fillPaint);

        textPaint.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float ty = rect.centerY() - (fm.ascent + fm.descent) * 0.5f;
        canvas.drawText(display, left + padH, ty, textPaint);
    }

    private void drawLeg(Canvas canvas, PonyCompanionData.PonyProfile p, int outline, float x, float y, float deg, boolean back) {
        canvas.save();
        canvas.translate(x, y);
        canvas.rotate(deg);
        int fill = back ? ColorUtils.blendARGB(p.coatColor, p.coatShade, 0.35f) : p.coatColor;
        fillPaint.setShader(null);
        fillPaint.setColor(fill);
        rect.set(-AndroidUtilities.dpf2(3.1f), -AndroidUtilities.dpf2(1f), AndroidUtilities.dpf2(3.1f), AndroidUtilities.dpf2(16.5f));
        canvas.drawRoundRect(rect, AndroidUtilities.dpf2(2.8f), AndroidUtilities.dpf2(2.8f), fillPaint);
        strokePaint.setColor(outline);
        strokePaint.setStrokeWidth(AndroidUtilities.dpf2(0.9f));
        canvas.drawRoundRect(rect, AndroidUtilities.dpf2(2.8f), AndroidUtilities.dpf2(2.8f), strokePaint);
        // Cute tinted hoof bottom
        fillPaint.setColor(ColorUtils.blendARGB(p.coatShade, outline, 0.30f));
        rect.set(-AndroidUtilities.dpf2(3.1f), AndroidUtilities.dpf2(12.2f), AndroidUtilities.dpf2(3.1f), AndroidUtilities.dpf2(16.8f));
        canvas.drawRoundRect(rect, AndroidUtilities.dpf2(2.2f), AndroidUtilities.dpf2(2.2f), fillPaint);
        canvas.restore();
    }

    private void drawWing(Canvas canvas, PonyCompanionData.PonyProfile p, int outline, float x, float y, float flapDeg, boolean back) {
        canvas.save();
        canvas.translate(x, y);
        canvas.rotate(-22f + flapDeg);
        path.reset();
        path.moveTo(0f, 0f);
        path.quadTo(-AndroidUtilities.dpf2(12f), -AndroidUtilities.dpf2(14f), -AndroidUtilities.dpf2(21f), -AndroidUtilities.dpf2(6f));
        path.quadTo(-AndroidUtilities.dpf2(17f), -AndroidUtilities.dpf2(1f), -AndroidUtilities.dpf2(18f), AndroidUtilities.dpf2(2f));
        path.quadTo(-AndroidUtilities.dpf2(12f), AndroidUtilities.dpf2(6f), -AndroidUtilities.dpf2(4f), AndroidUtilities.dpf2(5f));
        path.close();
        fillPaint.setShader(null);
        fillPaint.setColor(back ? ColorUtils.blendARGB(p.coatColor, p.coatShade, 0.4f) : ColorUtils.blendARGB(p.coatColor, Color.WHITE, 0.14f));
        canvas.drawPath(path, fillPaint);
        strokePaint.setColor(outline);
        strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.0f));
        canvas.drawPath(path, strokePaint);
        // Inner feather lines
        strokePaint.setStrokeWidth(AndroidUtilities.dpf2(0.75f));
        canvas.drawLine(-AndroidUtilities.dpf2(5f), -AndroidUtilities.dpf2(1f), -AndroidUtilities.dpf2(14f), -AndroidUtilities.dpf2(5f), strokePaint);
        canvas.drawLine(-AndroidUtilities.dpf2(4f), AndroidUtilities.dpf2(2f), -AndroidUtilities.dpf2(12f), AndroidUtilities.dpf2(1f), strokePaint);
        canvas.restore();
    }

    private void drawTail(Canvas canvas, PonyCompanionData.PonyProfile p, float x, float y, float t, float walkAmt) {
        float wave = (float) Math.sin(t * 2.9f) * AndroidUtilities.dpf2(2.8f + walkAmt * 2.2f);
        fillPaint.setShader(null);
        if (p.id == PonyCompanionData.PONY_RAINBOW) {
            int[] bands = {
                    Color.rgb(236, 62, 74), Color.rgb(252, 148, 42), Color.rgb(252, 224, 62),
                    Color.rgb(86, 198, 92), Color.rgb(54, 152, 236), Color.rgb(142, 78, 212)
            };
            strokePaint.setStrokeWidth(AndroidUtilities.dpf2(3.1f));
            for (int i = 0; i < bands.length; i++) {
                float oy = (i - 2.5f) * AndroidUtilities.dpf2(2.1f);
                path.reset();
                path.moveTo(x, y + oy * 0.45f);
                path.quadTo(x - AndroidUtilities.dpf2(11f), y + oy + wave * 0.6f,
                        x - AndroidUtilities.dpf2(18f), y + AndroidUtilities.dpf2(10f) + oy * 0.9f + wave);
                strokePaint.setColor(bands[i]);
                canvas.drawPath(path, strokePaint);
            }
            return;
        }
        path.reset();
        path.moveTo(x, y);
        if (p.isCurlyMane) {
            fillPaint.setColor(p.maneColor);
            canvas.drawCircle(x - AndroidUtilities.dpf2(8f), y + AndroidUtilities.dpf2(2f) + wave * 0.4f, AndroidUtilities.dpf2(6.8f), fillPaint);
            canvas.drawCircle(x - AndroidUtilities.dpf2(13f), y + AndroidUtilities.dpf2(8f) + wave * 0.7f, AndroidUtilities.dpf2(6.2f), fillPaint);
            canvas.drawCircle(x - AndroidUtilities.dpf2(10f), y + AndroidUtilities.dpf2(13f) + wave, AndroidUtilities.dpf2(5.4f), fillPaint);
            fillPaint.setColor(p.maneAccent);
            canvas.drawCircle(x - AndroidUtilities.dpf2(11f), y + AndroidUtilities.dpf2(5f) + wave * 0.5f, AndroidUtilities.dpf2(2.8f), fillPaint);
        } else {
            path.quadTo(x - AndroidUtilities.dpf2(14f), y - AndroidUtilities.dpf2(2f) + wave * 0.4f,
                    x - AndroidUtilities.dpf2(16f), y + AndroidUtilities.dpf2(15f) + wave);
            path.quadTo(x - AndroidUtilities.dpf2(10f), y + AndroidUtilities.dpf2(19f) + wave * 0.8f,
                    x - AndroidUtilities.dpf2(6f), y + AndroidUtilities.dpf2(8f) + wave * 0.4f);
            path.close();
            fillPaint.setColor(p.maneColor);
            canvas.drawPath(path, fillPaint);

            strokePaint.setColor(p.maneAccent);
            strokePaint.setStrokeWidth(AndroidUtilities.dpf2(2.0f));
            path2.reset();
            path2.moveTo(x - AndroidUtilities.dpf2(2f), y + AndroidUtilities.dpf2(1f));
            path2.quadTo(x - AndroidUtilities.dpf2(11f), y + AndroidUtilities.dpf2(2f) + wave * 0.5f,
                    x - AndroidUtilities.dpf2(13f), y + AndroidUtilities.dpf2(13f) + wave);
            canvas.drawPath(path2, strokePaint);
        }
    }

    private void drawBackMane(Canvas canvas, PonyCompanionData.PonyProfile p, float t) {
        float sway = (float) Math.sin(t * 2.5f + 0.8f) * AndroidUtilities.dpf2(1.8f);
        fillPaint.setShader(null);
        if (p.isCurlyMane) {
            fillPaint.setColor(p.maneColor);
            canvas.drawCircle(-AndroidUtilities.dpf2(9f), -AndroidUtilities.dpf2(1f) + sway * 0.5f, AndroidUtilities.dpf2(6.5f), fillPaint);
            canvas.drawCircle(-AndroidUtilities.dpf2(11f), AndroidUtilities.dpf2(6f) + sway, AndroidUtilities.dpf2(6.0f), fillPaint);
            canvas.drawCircle(-AndroidUtilities.dpf2(6f), AndroidUtilities.dpf2(11f) + sway, AndroidUtilities.dpf2(5.2f), fillPaint);
        } else {
            path.reset();
            path.moveTo(-AndroidUtilities.dpf2(4f), -AndroidUtilities.dpf2(8f));
            path.quadTo(-AndroidUtilities.dpf2(15f), -AndroidUtilities.dpf2(2f), -AndroidUtilities.dpf2(13f) + sway, AndroidUtilities.dpf2(p.isLongMane ? 18f : 12f));
            path.quadTo(-AndroidUtilities.dpf2(5f), AndroidUtilities.dpf2(16f), -AndroidUtilities.dpf2(3f), AndroidUtilities.dpf2(4f));
            path.close();
            fillPaint.setColor(p.maneColor);
            canvas.drawPath(path, fillPaint);

            strokePaint.setColor(p.maneAccent);
            strokePaint.setStrokeWidth(AndroidUtilities.dpf2(2.0f));
            path2.reset();
            path2.moveTo(-AndroidUtilities.dpf2(5f), -AndroidUtilities.dpf2(5f));
            path2.quadTo(-AndroidUtilities.dpf2(11f), AndroidUtilities.dpf2(1f), -AndroidUtilities.dpf2(10f) + sway, AndroidUtilities.dpf2(p.isLongMane ? 14f : 10f));
            canvas.drawPath(path2, strokePaint);
        }
    }

    private void drawForelockMane(Canvas canvas, PonyCompanionData.PonyProfile p, float t) {
        float sway = (float) Math.sin(t * 2.7f) * AndroidUtilities.dpf2(1.0f);
        fillPaint.setShader(null);
        if (p.id == PonyCompanionData.PONY_RAINBOW) {
            int[] bands = {Color.rgb(236, 62, 74), Color.rgb(252, 206, 54), Color.rgb(54, 152, 236)};
            strokePaint.setStrokeWidth(AndroidUtilities.dpf2(2.8f));
            for (int i = 0; i < bands.length; i++) {
                strokePaint.setColor(bands[i]);
                path.reset();
                path.moveTo(-AndroidUtilities.dpf2(2f) + i * AndroidUtilities.dpf2(1.5f), -AndroidUtilities.dpf2(11f));
                path.quadTo(AndroidUtilities.dpf2(5f) + sway, -AndroidUtilities.dpf2(9f) + i * AndroidUtilities.dpf2(1.8f),
                        AndroidUtilities.dpf2(9f) + sway, -AndroidUtilities.dpf2(4f) + i * AndroidUtilities.dpf2(2.0f));
                canvas.drawPath(path, strokePaint);
            }
            return;
        }
        if (p.isCurlyMane) {
            fillPaint.setColor(p.maneColor);
            canvas.drawCircle(AndroidUtilities.dpf2(2f), -AndroidUtilities.dpf2(10.5f), AndroidUtilities.dpf2(5.2f), fillPaint);
            canvas.drawCircle(AndroidUtilities.dpf2(7f) + sway, -AndroidUtilities.dpf2(7.5f), AndroidUtilities.dpf2(4.2f), fillPaint);
            fillPaint.setColor(p.maneAccent);
            canvas.drawCircle(AndroidUtilities.dpf2(3f), -AndroidUtilities.dpf2(11f), AndroidUtilities.dpf2(2.0f), fillPaint);
        } else {
            path.reset();
            path.moveTo(-AndroidUtilities.dpf2(3f), -AndroidUtilities.dpf2(11f));
            path.quadTo(AndroidUtilities.dpf2(8f), -AndroidUtilities.dpf2(12f), AndroidUtilities.dpf2(10.5f) + sway, -AndroidUtilities.dpf2(3.5f));
            path.quadTo(AndroidUtilities.dpf2(4f), -AndroidUtilities.dpf2(5.5f), -AndroidUtilities.dpf2(1f), -AndroidUtilities.dpf2(8.5f));
            path.close();
            fillPaint.setColor(p.maneColor);
            canvas.drawPath(path, fillPaint);

            strokePaint.setColor(p.maneAccent);
            strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.6f));
            canvas.drawLine(AndroidUtilities.dpf2(1f), -AndroidUtilities.dpf2(10.2f), AndroidUtilities.dpf2(8.5f) + sway, -AndroidUtilities.dpf2(5.2f), strokePaint);
        }
    }

    private void drawEar(Canvas canvas, PonyCompanionData.PonyProfile p, int outline, float x, float y, boolean back) {
        path.reset();
        path.moveTo(x - AndroidUtilities.dpf2(3.5f), y + AndroidUtilities.dpf2(3.5f));
        path.quadTo(x - AndroidUtilities.dpf2(1.5f), y - AndroidUtilities.dpf2(6.5f), x + AndroidUtilities.dpf2(2.5f), y - AndroidUtilities.dpf2(4.5f));
        path.quadTo(x + AndroidUtilities.dpf2(4.5f), y + AndroidUtilities.dpf2(1.5f), x + AndroidUtilities.dpf2(3.5f), y + AndroidUtilities.dpf2(4.0f));
        path.close();
        fillPaint.setShader(null);
        fillPaint.setColor(back ? ColorUtils.blendARGB(p.coatColor, p.coatShade, 0.35f) : p.coatColor);
        canvas.drawPath(path, fillPaint);
        strokePaint.setColor(outline);
        strokePaint.setStrokeWidth(AndroidUtilities.dpf2(0.9f));
        canvas.drawPath(path, strokePaint);
    }

    private void drawPonyEye(Canvas canvas, PonyCompanionData.PonyProfile p, float x, float y, float blink) {
        if (blink > 0.35f) {
            strokePaint.setColor(Color.rgb(34, 28, 42));
            strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.6f));
            canvas.drawLine(x - AndroidUtilities.dpf2(3.5f), y + AndroidUtilities.dpf2(1.0f), x + AndroidUtilities.dpf2(3.5f), y + AndroidUtilities.dpf2(1.0f), strokePaint);
            return;
        }
        // White sclera
        fillPaint.setShader(null);
        fillPaint.setColor(Color.WHITE);
        rect.set(x - AndroidUtilities.dpf2(3.6f), y - AndroidUtilities.dpf2(4.5f), x + AndroidUtilities.dpf2(3.8f), y + AndroidUtilities.dpf2(4.5f));
        canvas.drawOval(rect, fillPaint);
        // Colored iris
        fillPaint.setColor(p.eyeColor);
        rect.set(x - AndroidUtilities.dpf2(1.8f), y - AndroidUtilities.dpf2(3.4f), x + AndroidUtilities.dpf2(3.3f), y + AndroidUtilities.dpf2(3.8f));
        canvas.drawOval(rect, fillPaint);
        // Pupil
        fillPaint.setColor(Color.rgb(24, 20, 32));
        canvas.drawCircle(x + AndroidUtilities.dpf2(1.0f), y + AndroidUtilities.dpf2(0.2f), AndroidUtilities.dpf2(1.85f), fillPaint);
        // Dual glossy catchlights
        fillPaint.setColor(Color.WHITE);
        canvas.drawCircle(x - AndroidUtilities.dpf2(0.4f), y - AndroidUtilities.dpf2(1.6f), AndroidUtilities.dpf2(1.15f), fillPaint);
        canvas.drawCircle(x + AndroidUtilities.dpf2(1.8f), y + AndroidUtilities.dpf2(1.9f), AndroidUtilities.dpf2(0.6f), fillPaint);
        // Upper eyelash arc
        strokePaint.setColor(Color.rgb(28, 22, 34));
        strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.35f));
        rect.set(x - AndroidUtilities.dpf2(3.8f), y - AndroidUtilities.dpf2(4.6f), x + AndroidUtilities.dpf2(3.8f), y + AndroidUtilities.dpf2(3.6f));
        canvas.drawArc(rect, -165f, 150f, false, strokePaint);
    }

    private void drawHorn(Canvas canvas, PonyCompanionData.PonyProfile p, int outline, float bx, float by, float glow, float t) {
        float tipX = bx + AndroidUtilities.dpf2(6.5f);
        float tipY = by - AndroidUtilities.dpf2(10.5f);
        if (glow > 0.05f) {
            float pulse = 0.85f + 0.15f * (float) Math.sin(t * 7.5f);
            float gr = Math.max(2f, AndroidUtilities.dpf2(11.5f) * glow * pulse);
            if (cachedHornGrad == null || cachedHornTint != p.emblemColor) {
                cachedHornTint = p.emblemColor;
                cachedHornGrad = new RadialGradient(
                        0f, 0f, 1.0f,
                        new int[]{ColorUtils.setAlphaComponent(p.emblemColor, 175), ColorUtils.setAlphaComponent(p.emblemColor, 0)},
                        null, Shader.TileMode.CLAMP
                );
            }
            shaderMatrix.setScale(gr, gr);
            shaderMatrix.postTranslate((bx + tipX) * 0.5f, (by + tipY) * 0.5f);
            cachedHornGrad.setLocalMatrix(shaderMatrix);
            fillPaint.setShader(cachedHornGrad);
            canvas.drawCircle((bx + tipX) * 0.5f, (by + tipY) * 0.5f, gr, fillPaint);
            fillPaint.setShader(null);
        }
        path.reset();
        path.moveTo(bx - AndroidUtilities.dpf2(2.2f), by + AndroidUtilities.dpf2(1.2f));
        path.lineTo(tipX, tipY);
        path.lineTo(bx + AndroidUtilities.dpf2(2.2f), by + AndroidUtilities.dpf2(2.2f));
        path.close();
        fillPaint.setColor(p.coatColor);
        canvas.drawPath(path, fillPaint);
        strokePaint.setColor(outline);
        strokePaint.setStrokeWidth(AndroidUtilities.dpf2(0.95f));
        canvas.drawPath(path, strokePaint);
    }

    private void drawWesternHat(Canvas canvas, float cx, float cy) {
        fillPaint.setShader(null);
        // Wide brim
        fillPaint.setColor(Color.rgb(154, 102, 54));
        rect.set(cx - AndroidUtilities.dpf2(13.5f), cy - AndroidUtilities.dpf2(1.8f), cx + AndroidUtilities.dpf2(13.5f), cy + AndroidUtilities.dpf2(3.4f));
        canvas.drawOval(rect, fillPaint);
        // Crown
        fillPaint.setColor(Color.rgb(176, 118, 62));
        rect.set(cx - AndroidUtilities.dpf2(7.6f), cy - AndroidUtilities.dpf2(10.5f), cx + AndroidUtilities.dpf2(7.6f), cy + AndroidUtilities.dpf2(1.4f));
        canvas.drawRoundRect(rect, AndroidUtilities.dpf2(4.0f), AndroidUtilities.dpf2(4.0f), fillPaint);
        // Band
        fillPaint.setColor(Color.rgb(92, 58, 32));
        canvas.drawRect(cx - AndroidUtilities.dpf2(7.4f), cy - AndroidUtilities.dpf2(2.6f), cx + AndroidUtilities.dpf2(7.4f), cy - AndroidUtilities.dpf2(0.5f), fillPaint);
    }

    private void drawRoleEmblem(Canvas canvas, PonyCompanionData.PonyProfile p, float x, float y) {
        fillPaint.setShader(null);
        fillPaint.setColor(p.emblemColor);
        switch (p.id) {
            case PonyCompanionData.PONY_TWILIGHT:
                drawMiniStar(canvas, x, y, AndroidUtilities.dpf2(4.4f));
                break;
            case PonyCompanionData.PONY_RAINBOW:
                strokePaint.setColor(Color.rgb(252, 206, 54));
                strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.8f));
                canvas.drawLine(x - AndroidUtilities.dpf2(2f), y - AndroidUtilities.dpf2(3f), x + AndroidUtilities.dpf2(2f), y + AndroidUtilities.dpf2(3.5f), strokePaint);
                fillPaint.setColor(Color.WHITE);
                canvas.drawCircle(x, y - AndroidUtilities.dpf2(2.5f), AndroidUtilities.dpf2(2.8f), fillPaint);
                break;
            case PonyCompanionData.PONY_PINKIE:
                canvas.drawCircle(x - AndroidUtilities.dpf2(2.2f), y - AndroidUtilities.dpf2(1.2f), AndroidUtilities.dpf2(2.0f), fillPaint);
                fillPaint.setColor(Color.rgb(52, 186, 242));
                canvas.drawCircle(x + AndroidUtilities.dpf2(2.2f), y - AndroidUtilities.dpf2(1.2f), AndroidUtilities.dpf2(2.0f), fillPaint);
                fillPaint.setColor(p.emblemColor);
                canvas.drawCircle(x, y + AndroidUtilities.dpf2(1.8f), AndroidUtilities.dpf2(1.9f), fillPaint);
                break;
            case PonyCompanionData.PONY_APPLEJACK:
                canvas.drawCircle(x, y + AndroidUtilities.dpf2(0.5f), AndroidUtilities.dpf2(2.7f), fillPaint);
                fillPaint.setColor(Color.rgb(72, 168, 72));
                canvas.drawCircle(x + AndroidUtilities.dpf2(1.4f), y - AndroidUtilities.dpf2(2.6f), AndroidUtilities.dpf2(1.3f), fillPaint);
                break;
            case PonyCompanionData.PONY_FLUTTERSHY:
                canvas.drawCircle(x - AndroidUtilities.dpf2(1.6f), y, AndroidUtilities.dpf2(1.7f), fillPaint);
                canvas.drawCircle(x + AndroidUtilities.dpf2(1.6f), y, AndroidUtilities.dpf2(1.7f), fillPaint);
                break;
            case PonyCompanionData.PONY_RARITY:
                drawMiniDiamond(canvas, x, y, AndroidUtilities.dpf2(3.6f));
                break;
            default:
                break;
        }
    }

    private void drawSignatureAmbient(Canvas canvas, PonyCompanionData.PonyProfile p, float cx, float cy, float t, float magicGlow) {
        if (p.id == PonyCompanionData.PONY_FLUTTERSHY) {
            // Tiny gentle floating butterfly near her!
            float bx = cx + AndroidUtilities.dpf2(24f) + (float) Math.sin(t * 2.1f) * AndroidUtilities.dpf2(6f);
            float by = cy - AndroidUtilities.dpf2(30f) + (float) Math.cos(t * 3.1f) * AndroidUtilities.dpf2(5f);
            float wf = Math.max(0.8f, Math.abs((float) Math.sin(t * 11f)) * AndroidUtilities.dpf2(3.6f));
            fillPaint.setColor(Color.rgb(252, 162, 206));
            canvas.drawCircle(bx - wf * 0.6f, by, AndroidUtilities.dpf2(2.0f), fillPaint);
            canvas.drawCircle(bx + wf * 0.6f, by, AndroidUtilities.dpf2(2.0f), fillPaint);
        } else if (p.id == PonyCompanionData.PONY_TWILIGHT || p.id == PonyCompanionData.PONY_RARITY) {
            // Orbiting mini sparkle stars / diamonds
            float alpha = 0.55f + 0.45f * magicGlow;
            fillPaint.setColor(ColorUtils.setAlphaComponent(p.emblemColor, (int) (210 * alpha)));
            for (int k = 0; k < 2; k++) {
                float ang = t * 1.9f + k * 3.14f;
                float sx = cx + (float) Math.cos(ang) * AndroidUtilities.dpf2(22f);
                float sy = cy - AndroidUtilities.dpf2(24f) + (float) Math.sin(ang * 1.4f) * AndroidUtilities.dpf2(9f);
                if (p.id == PonyCompanionData.PONY_RARITY) {
                    drawMiniDiamond(canvas, sx, sy, AndroidUtilities.dpf2(2.8f));
                } else {
                    drawMiniStar(canvas, sx, sy, AndroidUtilities.dpf2(3.1f));
                }
            }
        }
    }

    private void drawMiniStar(Canvas canvas, float cx, float cy, float r) {
        path.reset();
        path.moveTo(cx, cy - r);
        path.lineTo(cx + r * 0.34f, cy - r * 0.34f);
        path.lineTo(cx + r, cy);
        path.lineTo(cx + r * 0.34f, cy + r * 0.34f);
        path.lineTo(cx, cy + r);
        path.lineTo(cx - r * 0.34f, cy + r * 0.34f);
        path.lineTo(cx - r, cy);
        path.lineTo(cx - r * 0.34f, cy - r * 0.34f);
        path.close();
        canvas.drawPath(path, fillPaint);
    }

    private void drawMiniDiamond(Canvas canvas, float cx, float cy, float r) {
        path.reset();
        path.moveTo(cx, cy - r);
        path.lineTo(cx + r * 0.72f, cy);
        path.lineTo(cx, cy + r);
        path.lineTo(cx - r * 0.72f, cy);
        path.close();
        canvas.drawPath(path, fillPaint);
    }

    private void drawShadedOval(Canvas canvas, float cx, float cy, float rx, float ry, int light, int shade, int outline) {
        if (cachedOvalGrad == null || cachedOvalLight != light || cachedOvalShade != shade) {
            cachedOvalLight = light;
            cachedOvalShade = shade;
            cachedOvalGrad = new RadialGradient(
                    0f, 0f, 1.0f,
                    new int[]{ColorUtils.blendARGB(light, Color.WHITE, 0.2f), light, shade},
                    new float[]{0f, 0.58f, 1f}, Shader.TileMode.CLAMP
            );
        }
        float gr = Math.max(1f, Math.max(rx, ry) * 1.45f);
        shaderMatrix.setScale(gr, gr);
        shaderMatrix.postTranslate(cx - rx * 0.25f, cy - ry * 0.35f);
        cachedOvalGrad.setLocalMatrix(shaderMatrix);
        fillPaint.setShader(cachedOvalGrad);
        rect.set(cx - rx, cy - ry, cx + rx, cy + ry);
        canvas.drawOval(rect, fillPaint);
        fillPaint.setShader(null);
        strokePaint.setColor(outline);
        strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.05f));
        canvas.drawOval(rect, strokePaint);
    }

    private void drawShadedCircle(Canvas canvas, float cx, float cy, float r, int light, int shade, int outline) {
        if (cachedCircleGrad == null || cachedCircleLight != light || cachedCircleShade != shade) {
            cachedCircleLight = light;
            cachedCircleShade = shade;
            cachedCircleGrad = new RadialGradient(
                    0f, 0f, 1.0f,
                    new int[]{ColorUtils.blendARGB(light, Color.WHITE, 0.22f), light, shade},
                    new float[]{0f, 0.58f, 1f}, Shader.TileMode.CLAMP
            );
        }
        float gr = Math.max(1f, r * 1.4f);
        shaderMatrix.setScale(gr, gr);
        shaderMatrix.postTranslate(cx - r * 0.28f, cy - r * 0.32f);
        cachedCircleGrad.setLocalMatrix(shaderMatrix);
        fillPaint.setShader(cachedCircleGrad);
        canvas.drawCircle(cx, cy, r, fillPaint);
        fillPaint.setShader(null);
        strokePaint.setColor(outline);
        strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.05f));
        canvas.drawCircle(cx, cy, r, strokePaint);
    }
}
