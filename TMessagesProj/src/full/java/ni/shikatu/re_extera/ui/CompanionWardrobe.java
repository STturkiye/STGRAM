package ni.shikatu.re_extera.ui;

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
 * Hand-crafted zero-allocation Android Canvas Wardrobe (12 wearable accessories)
 * and 16-Mood Cartoon Expression & Emote Renderer (13.2.2.42).
 * Zero raw Unicode emojis — 100% geometric Path/Canvas vector art.
 */
public final class CompanionWardrobe {
    // 12 Wardrobe Accessories (0 = Natural / None)
    public static final int ACC_NONE = 0;
    public static final int ACC_WINTER_CAP = 1;
    public static final int ACC_KNIT_SCARF = 2;
    public static final int ACC_SUNGLASSES = 3;
    public static final int ACC_HEADPHONES = 4;
    public static final int ACC_READING_GLASSES = 5;
    public static final int ACC_STAR_TIARA = 6;
    public static final int ACC_RAIN_HAT = 7;
    public static final int ACC_NIGHT_LANTERN = 8;
    public static final int ACC_BACKPACK = 9;
    public static final int ACC_BOWTIE = 10;
    public static final int ACC_FLOWER_CROWN = 11;
    public static final int ACC_SAPPHIRE_BROOCH = 12;

    public static final String[] ACCESSORY_NAMES = {
            "Doğal Görünüm (Aksesuarsız)",
            "Kırmızı Kış ve Yılbaşı Şapkası",
            "Örgülü Mavi Rüzgâr Atkısı",
            "Havalı Güneş Gözlüğü",
            "Stüdyo Müzik Kulaklığı",
            "Bilge Altın Okuma Gözlüğü",
            "Altın Yıldız Tacı",
            "Sarı Yağmurluk Şapkası",
            "Sıcak Gece Feneri (Işıklı)",
            "Gezgin Mini Sırt Çantası",
            "Kutlama Papyonu / Fiyonk",
            "İlkbahar Çiçek Çelengi",
            "Safir Elmas Yaka Rozeti"
    };

    // 16 Living Mood States (0 = Auto Dynamic Mood in Settings; 1..16 = concrete moods)
    public static final int MOOD_AUTO = 0;
    public static final int MOOD_CHEERFUL = 1;
    public static final int MOOD_CALM = 2;
    public static final int MOOD_CURIOUS = 3;
    public static final int MOOD_FOCUSED = 4;
    public static final int MOOD_SLEEPY = 5;
    public static final int MOOD_SHY = 6;
    public static final int MOOD_PROUD = 7;
    public static final int MOOD_PROTECTIVE = 8;
    public static final int MOOD_SURPRISED = 9;
    public static final int MOOD_THOUGHTFUL = 10;
    public static final int MOOD_PLAYFUL = 11;
    public static final int MOOD_GRATEFUL = 12;
    public static final int MOOD_SHIVERING = 13;
    public static final int MOOD_BREEZY = 14;
    public static final int MOOD_RESTING = 15;
    public static final int MOOD_CELEBRATING = 16;

    public static final String[] MOOD_NAMES = {
            "Otomatik Canlı Ruh Hâli (Önerilen)",
            "Neşeli ve Enerjik",
            "Sakin ve Huzurlu",
            "Meraklı ve Araştırmacı",
            "Odaklanmış ve Ciddi",
            "Uykulu ve Dinlenen",
            "Utangaç ve Çekingen",
            "Gururlu ve Başarılı",
            "Koruyucu ve Dikkatli",
            "Şaşkın ve Heyecanlı",
            "Düşünceli ve Dalıp Giden",
            "Oyuncu ve Muzip",
            "Minnettar ve Sevgi Dolu",
            "Soğuktan Üşüyen",
            "Ferah ve Esintili",
            "Sakin Oturma / Mola",
            "Kutlama ve Parti Modu"
    };

    public static final String[] REACTION_STYLE_NAMES = {
            "Tam Çizgi Film (Mimik + Balon + Parçacık + Titreşim)",
            "Sadece Görsel Beden Dili ve Mimik (Yazısız)",
            "Sadece Dokununca Tepki Ver (Pasif Eşlik)",
            "Gece ve Odak Uyumlu Sessiz Mod"
    };

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final Matrix shaderMatrix = new Matrix();
    private final RadialGradient lanternGlow;

    public CompanionWardrobe() {
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
        lanternGlow = new RadialGradient(
                0f, 0f, 1.0f,
                new int[]{Color.argb(175, 255, 224, 118), Color.argb(65, 255, 178, 56), Color.argb(0, 255, 150, 32)},
                new float[]{0f, 0.52f, 1f},
                Shader.TileMode.CLAMP
        );
    }

    /**
     * Draws expressive cartoon eye-blink/happy-wink, rosy shy blush, and wearable wardrobe
     * accessory in local pony sprite space (where sprite spans [-size/2..size/2, -0.96*size..0.04*size],
     * facing right in local coordinates because canvas is already horizontally flipped by facingDir!).
     */
    public void drawPonyFaceAndAccessory(
            Canvas canvas,
            PonyCompanionData.PonyProfile p,
            float size,
            int accessoryId,
            int activeMood,
            float blinkProgress,
            boolean talking,
            float timeSec
    ) {
        // Approximate studio pony head/eye/neck anchors in local right-facing sprite space
        float headCx = size * 0.14f;
        float headCy = -size * 0.67f;
        float eyeCx = size * 0.21f;
        float eyeCy = -size * 0.64f;
        float crownX = size * 0.12f;
        float crownY = -size * 0.83f;
        float neckX = size * 0.08f;
        float neckY = -size * 0.44f;
        float backX = -size * 0.08f;
        float backY = -size * 0.46f;

        // 1. Subtle expressive eyelid blink / sleepy half-lid / happy curved wink!
        boolean sleepy = (activeMood == MOOD_SLEEPY || activeMood == MOOD_RESTING);
        if (blinkProgress > 0.22f || sleepy || activeMood == MOOD_CELEBRATING) {
            float lidR = size * 0.068f;
            fillPaint.setShader(null);
            if (blinkProgress > 0.22f) {
                fillPaint.setColor(p.coatColor);
                rect.set(eyeCx - lidR, eyeCy - lidR * 0.9f, eyeCx + lidR, eyeCy + lidR * 0.85f);
                canvas.drawOval(rect, fillPaint);
                strokePaint.setColor(ColorUtils.blendARGB(p.coatShade, Color.BLACK, 0.45f));
                strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.4f));
                canvas.drawArc(rect, 15f, 150f, false, strokePaint);
            } else if (sleepy) {
                fillPaint.setColor(ColorUtils.setAlphaComponent(p.coatColor, 225));
                rect.set(eyeCx - lidR, eyeCy - lidR * 0.95f, eyeCx + lidR, eyeCy + lidR * 0.2f);
                canvas.drawRoundRect(rect, lidR * 0.5f, lidR * 0.5f, fillPaint);
                strokePaint.setColor(ColorUtils.blendARGB(p.coatShade, Color.BLACK, 0.38f));
                strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.1f));
                canvas.drawLine(eyeCx - lidR * 0.9f, eyeCy - lidR * 0.1f, eyeCx + lidR * 0.9f, eyeCy - lidR * 0.05f, strokePaint);
            }
        }

        // 2. Warm cheek blush in Shy / Grateful / Cheerful / Talking moods
        if (activeMood == MOOD_SHY || activeMood == MOOD_GRATEFUL || activeMood == MOOD_CHEERFUL || talking) {
            int blushA = activeMood == MOOD_SHY ? 130 : 76;
            fillPaint.setShader(null);
            fillPaint.setColor(Color.argb(blushA, 252, 108, 146));
            rect.set(eyeCx - size * 0.03f, eyeCy + size * 0.045f, eyeCx + size * 0.085f, eyeCy + size * 0.095f);
            canvas.drawOval(rect, fillPaint);
        }

        // 3. Draw selected Wardrobe Accessory
        drawAccessoryInternal(canvas, accessoryId, size, crownX, crownY, eyeCx, eyeCy, neckX, neckY, backX, backY, headCx, headCy, timeSec);
    }

    /** Draws selected wardrobe accessory on the Snowman in local snowman coordinates. */
    public void drawSnowmanAccessory(Canvas canvas, float sprSize, int accessoryId, float timeSec) {
        if (accessoryId <= ACC_NONE) return;
        float crownX = 0f;
        float crownY = -sprSize * 0.86f;
        float eyeCx = sprSize * 0.04f;
        float eyeCy = -sprSize * 0.67f;
        float neckX = 0f;
        float neckY = -sprSize * 0.52f;
        float backX = -sprSize * 0.14f;
        float backY = -sprSize * 0.44f;
        drawAccessoryInternal(canvas, accessoryId, sprSize * 0.88f, crownX, crownY, eyeCx, eyeCy, neckX, neckY, backX, backY, 0f, -sprSize * 0.68f, timeSec);
    }

    private void drawAccessoryInternal(
            Canvas canvas,
            int accessoryId,
            float size,
            float crownX,
            float crownY,
            float eyeCx,
            float eyeCy,
            float neckX,
            float neckY,
            float backX,
            float backY,
            float headCx,
            float headCy,
            float timeSec
    ) {
        if (accessoryId <= ACC_NONE) return;
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        fillPaint.setShader(null);

        switch (accessoryId) {
            case ACC_WINTER_CAP: {
                // Cozy curved crimson winter cap + white fluffy trim + swinging pompon
                float w = size * 0.24f;
                float sway = (float) Math.sin(timeSec * 3.6f) * size * 0.03f;
                path.reset();
                path.moveTo(crownX - w * 0.65f, crownY + size * 0.02f);
                path.quadTo(crownX - w * 0.1f, crownY - size * 0.20f, crownX - w * 0.85f + sway, crownY - size * 0.11f);
                path.quadTo(crownX + w * 0.25f, crownY - size * 0.08f, crownX + w * 0.65f, crownY + size * 0.02f);
                path.close();
                fillPaint.setColor(Color.rgb(218, 48, 62));
                canvas.drawPath(path, fillPaint);
                // Fluffy white brim
                fillPaint.setColor(Color.rgb(250, 252, 255));
                rect.set(crownX - w * 0.72f, crownY - size * 0.01f, crownX + w * 0.72f, crownY + size * 0.055f);
                canvas.drawRoundRect(rect, size * 0.03f, size * 0.03f, fillPaint);
                // Pompon
                canvas.drawCircle(crownX - w * 0.88f + sway, crownY - size * 0.10f, size * 0.042f, fillPaint);
                break;
            }
            case ACC_KNIT_SCARF: {
                // Knitted winter scarf + wind-waving ribbon tail
                float sw = size * 0.16f;
                fillPaint.setColor(Color.rgb(46, 134, 222));
                rect.set(neckX - sw, neckY - size * 0.035f, neckX + sw * 0.95f, neckY + size * 0.04f);
                canvas.drawRoundRect(rect, size * 0.03f, size * 0.03f, fillPaint);
                // White knit stripes
                strokePaint.setColor(Color.argb(190, 255, 255, 255));
                strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.1f));
                canvas.drawLine(neckX - sw * 0.5f, neckY - size * 0.03f, neckX - sw * 0.5f, neckY + size * 0.035f, strokePaint);
                canvas.drawLine(neckX + sw * 0.2f, neckY - size * 0.03f, neckX + sw * 0.2f, neckY + size * 0.035f, strokePaint);
                // Flowing tail
                float wave = (float) Math.sin(timeSec * 4.2f) * size * 0.045f;
                path.reset();
                path.moveTo(neckX - sw * 0.3f, neckY + size * 0.03f);
                path.quadTo(neckX - sw * 0.9f, neckY + size * 0.12f + wave * 0.5f, neckX - sw * 1.15f + wave, neckY + size * 0.19f);
                strokePaint.setColor(Color.rgb(34, 112, 196));
                strokePaint.setStrokeWidth(size * 0.055f);
                canvas.drawPath(path, strokePaint);
                break;
            }
            case ACC_SUNGLASSES: {
                // Sleek dark sunglasses with bright specular glint
                float lw = size * 0.13f;
                float lh = size * 0.082f;
                fillPaint.setColor(Color.argb(232, 22, 26, 36));
                rect.set(eyeCx - lw * 0.55f, eyeCy - lh * 0.55f, eyeCx + lw * 0.72f, eyeCy + lh * 0.55f);
                canvas.drawRoundRect(rect, size * 0.024f, size * 0.024f, fillPaint);
                strokePaint.setColor(Color.rgb(235, 196, 84));
                strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.0f));
                canvas.drawRoundRect(rect, size * 0.024f, size * 0.024f, strokePaint);
                // Temple arm extending back to ear
                canvas.drawLine(headCx - size * 0.05f, eyeCy - lh * 0.25f, rect.left, eyeCy - lh * 0.2f, strokePaint);
                // Diagonal white specular shine
                strokePaint.setColor(Color.argb(185, 255, 255, 255));
                strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.1f));
                canvas.drawLine(rect.left + lw * 0.22f, rect.bottom - lh * 0.22f, rect.left + lw * 0.62f, rect.top + lh * 0.22f, strokePaint);
                break;
            }
            case ACC_HEADPHONES: {
                // Studio headphones with pulsing accent ring
                strokePaint.setColor(accent);
                strokePaint.setStrokeWidth(AndroidUtilities.dpf2(2.3f));
                float r = size * 0.17f;
                rect.set(headCx - r, headCy - r * 1.08f, headCx + r * 0.92f, headCy + r * 0.85f);
                canvas.drawArc(rect, -162f, 126f, false, strokePaint);
                float earX = headCx - size * 0.04f;
                float earY = headCy + size * 0.01f;
                fillPaint.setColor(accent);
                canvas.drawCircle(earX, earY, size * 0.056f, fillPaint);
                float pulse = 0.55f + 0.45f * (float) Math.sin(timeSec * 6.0f);
                fillPaint.setColor(ColorUtils.setAlphaComponent(Color.WHITE, (int) (140 + 95 * pulse)));
                canvas.drawCircle(earX, earY, size * 0.026f, fillPaint);
                break;
            }
            case ACC_READING_GLASSES: {
                // Delicate gold round spectacles
                float gr = size * 0.062f;
                fillPaint.setColor(Color.argb(48, 196, 232, 255));
                canvas.drawCircle(eyeCx + gr * 0.15f, eyeCy, gr, fillPaint);
                strokePaint.setColor(Color.rgb(218, 172, 62));
                strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.25f));
                canvas.drawCircle(eyeCx + gr * 0.15f, eyeCy, gr, strokePaint);
                canvas.drawLine(headCx - size * 0.04f, eyeCy - gr * 0.25f, eyeCx - gr * 0.85f, eyeCy - gr * 0.1f, strokePaint);
                break;
            }
            case ACC_STAR_TIARA: {
                // Royal 3-peak golden tiara + glowing star gem
                float tw = size * 0.14f;
                path.reset();
                path.moveTo(crownX - tw, crownY + size * 0.02f);
                path.lineTo(crownX - tw * 0.55f, crownY - size * 0.055f);
                path.lineTo(crownX - tw * 0.2f, crownY - size * 0.01f);
                path.lineTo(crownX + tw * 0.1f, crownY - size * 0.105f);
                path.lineTo(crownX + tw * 0.42f, crownY - size * 0.01f);
                path.lineTo(crownX + tw * 0.78f, crownY - size * 0.055f);
                path.lineTo(crownX + tw * 0.95f, crownY + size * 0.02f);
                path.close();
                fillPaint.setColor(Color.rgb(252, 204, 62));
                canvas.drawPath(path, fillPaint);
                strokePaint.setColor(Color.rgb(184, 128, 22));
                strokePaint.setStrokeWidth(AndroidUtilities.dpf2(0.9f));
                canvas.drawPath(path, strokePaint);
                // Center gem
                fillPaint.setColor(Color.rgb(236, 72, 168));
                canvas.drawCircle(crownX + tw * 0.1f, crownY - size * 0.032f, size * 0.022f, fillPaint);
                break;
            }
            case ACC_RAIN_HAT: {
                // Sunny yellow rain hat with protective curved brim
                float rw = size * 0.21f;
                path.reset();
                path.moveTo(crownX - rw * 1.05f, crownY + size * 0.035f);
                path.quadTo(crownX, crownY - size * 0.18f, crownX + rw * 0.95f, crownY + size * 0.025f);
                path.close();
                fillPaint.setColor(Color.rgb(250, 206, 48));
                canvas.drawPath(path, fillPaint);
                strokePaint.setColor(Color.rgb(212, 152, 18));
                strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.4f));
                canvas.drawLine(crownX - rw * 1.15f, crownY + size * 0.038f, crownX + rw * 1.05f, crownY + size * 0.026f, strokePaint);
                break;
            }
            case ACC_NIGHT_LANTERN: {
                // Floating warm golden lantern orb beside character
                float lx = headCx + size * 0.28f;
                float ly = headCy - size * 0.04f + (float) Math.sin(timeSec * 2.8f) * size * 0.03f;
                float gr = size * (0.24f + 0.02f * (float) Math.sin(timeSec * 8.5f));
                shaderMatrix.setScale(gr, gr);
                shaderMatrix.postTranslate(lx, ly);
                lanternGlow.setLocalMatrix(shaderMatrix);
                fillPaint.setShader(lanternGlow);
                canvas.drawCircle(lx, ly, gr, fillPaint);
                fillPaint.setShader(null);
                // Brass frame + warm core
                fillPaint.setColor(Color.rgb(255, 236, 148));
                rect.set(lx - size * 0.036f, ly - size * 0.046f, lx + size * 0.036f, ly + size * 0.046f);
                canvas.drawRoundRect(rect, size * 0.016f, size * 0.016f, fillPaint);
                strokePaint.setColor(Color.rgb(122, 84, 32));
                strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.0f));
                canvas.drawRoundRect(rect, size * 0.016f, size * 0.016f, strokePaint);
                break;
            }
            case ACC_BACKPACK: {
                // Cute explorer saddlebag / mini backpack
                float bw = size * 0.14f;
                float bh = size * 0.16f;
                fillPaint.setColor(Color.rgb(156, 98, 54));
                rect.set(backX - bw * 0.5f, backY - bh * 0.35f, backX + bw * 0.5f, backY + bh * 0.65f);
                canvas.drawRoundRect(rect, size * 0.035f, size * 0.035f, fillPaint);
                fillPaint.setColor(Color.rgb(192, 128, 76));
                rect.set(backX - bw * 0.52f, backY - bh * 0.38f, backX + bw * 0.52f, backY + bh * 0.12f);
                canvas.drawRoundRect(rect, size * 0.03f, size * 0.03f, fillPaint);
                fillPaint.setColor(Color.rgb(250, 208, 74));
                canvas.drawCircle(backX, backY + bh * 0.14f, size * 0.018f, fillPaint);
                break;
            }
            case ACC_BOWTIE: {
                // Crisp double-wing celebration bowtie
                float bx = neckX + size * 0.04f;
                float by = neckY + size * 0.01f;
                float r = size * 0.055f;
                path.reset();
                path.moveTo(bx, by);
                path.lineTo(bx - r, by - r * 0.65f);
                path.lineTo(bx - r, by + r * 0.65f);
                path.close();
                path.moveTo(bx, by);
                path.lineTo(bx + r, by - r * 0.65f);
                path.lineTo(bx + r, by + r * 0.65f);
                path.close();
                fillPaint.setColor(Color.rgb(228, 54, 98));
                canvas.drawPath(path, fillPaint);
                fillPaint.setColor(Color.rgb(255, 132, 166));
                canvas.drawCircle(bx, by, r * 0.32f, fillPaint);
                break;
            }
            case ACC_FLOWER_CROWN: {
                // Pastel 4-blossom spring flower crown
                int[] cols = {
                        Color.rgb(255, 166, 198), Color.rgb(255, 224, 112),
                        Color.rgb(162, 224, 255), Color.rgb(255, 182, 218)
                };
                strokePaint.setColor(Color.rgb(88, 178, 92));
                strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.5f));
                canvas.drawLine(crownX - size * 0.12f, crownY + size * 0.015f, crownX + size * 0.13f, crownY, strokePaint);
                for (int i = 0; i < cols.length; i++) {
                    float fx = crownX - size * 0.10f + i * size * 0.072f;
                    float fy = crownY + (i % 2 == 0 ? 0f : -size * 0.014f);
                    fillPaint.setColor(cols[i]);
                    canvas.drawCircle(fx, fy, size * 0.030f, fillPaint);
                    fillPaint.setColor(Color.WHITE);
                    canvas.drawCircle(fx, fy, size * 0.012f, fillPaint);
                }
                break;
            }
            case ACC_SAPPHIRE_BROOCH: {
                // Faceted sapphire diamond collar brooch + periodic glint
                float bx = neckX + size * 0.04f;
                float by = neckY + size * 0.015f;
                float r = size * 0.042f;
                path.reset();
                path.moveTo(bx, by - r);
                path.lineTo(bx + r * 0.78f, by);
                path.lineTo(bx, by + r);
                path.lineTo(bx - r * 0.78f, by);
                path.close();
                fillPaint.setColor(Color.rgb(52, 164, 246));
                canvas.drawPath(path, fillPaint);
                strokePaint.setColor(Color.WHITE);
                strokePaint.setStrokeWidth(AndroidUtilities.dpf2(0.85f));
                canvas.drawPath(path, strokePaint);
                float glint = (float) Math.sin(timeSec * 3.4f);
                if (glint > 0.3f) {
                    float gr = r * (0.9f + glint * 0.6f);
                    canvas.drawLine(bx - gr, by - r * 0.4f, bx + gr, by - r * 0.4f, strokePaint);
                    canvas.drawLine(bx, by - r * 0.4f - gr, bx, by - r * 0.4f + gr, strokePaint);
                }
                break;
            }
            default:
                break;
        }
    }

    /**
     * Draws a crisp, zero-emoji floating cartoon emotion badge near the character's head
     * when a mood reaction is active (Zzz, Heart, Question, Exclamation, Music Note, Shield, Star, Sun).
     */
    public void drawFloatingMoodEmote(
            Canvas canvas,
            int mood,
            float anchorX,
            float anchorY,
            float lifeAlpha,
            float timeSec,
            int characterTint
    ) {
        if (mood <= MOOD_AUTO || lifeAlpha <= 0.02f) return;
        int a = Math.min(255, Math.max(0, (int) (240 * lifeAlpha)));
        float floatY = anchorY + (float) Math.sin(timeSec * 3.4f) * AndroidUtilities.dpf2(2.6f);
        fillPaint.setShader(null);

        switch (mood) {
            case MOOD_SLEEPY:
            case MOOD_RESTING: {
                // Two geometric floating "Z" paths rising gently
                int col = ColorUtils.setAlphaComponent(Theme.getColor(Theme.key_featuredStickers_addButton), a);
                strokePaint.setColor(col);
                strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.4f));
                for (int k = 0; k < 2; k++) {
                    float prog = ((timeSec * 0.65f + k * 0.5f) % 1.0f);
                    float zx = anchorX + k * AndroidUtilities.dpf2(6f) + prog * AndroidUtilities.dpf2(4f);
                    float zy = anchorY - prog * AndroidUtilities.dpf2(12f);
                    float zs = AndroidUtilities.dpf2(3.2f + k * 1.1f);
                    strokePaint.setAlpha((int) (a * (1f - Math.abs(prog - 0.5f) * 1.6f)));
                    path.reset();
                    path.moveTo(zx - zs, zy - zs);
                    path.lineTo(zx + zs, zy - zs);
                    path.lineTo(zx - zs, zy + zs);
                    path.lineTo(zx + zs, zy + zs);
                    canvas.drawPath(path, strokePaint);
                }
                break;
            }
            case MOOD_GRATEFUL:
            case MOOD_SHY: {
                // Smooth bezier vector heart floating above
                float r = AndroidUtilities.dpf2(5.4f) * (0.92f + 0.08f * (float) Math.sin(timeSec * 6f));
                path.reset();
                path.moveTo(anchorX, floatY + r * 0.85f);
                path.cubicTo(anchorX - r * 1.35f, floatY + r * 0.1f, anchorX - r * 0.85f, floatY - r * 0.95f, anchorX, floatY - r * 0.32f);
                path.cubicTo(anchorX + r * 0.85f, floatY - r * 0.95f, anchorX + r * 1.35f, floatY + r * 0.1f, anchorX, floatY + r * 0.85f);
                path.close();
                fillPaint.setColor(ColorUtils.setAlphaComponent(Color.rgb(244, 78, 126), a));
                canvas.drawPath(path, fillPaint);
                break;
            }
            case MOOD_CURIOUS: {
                // Crisp vector '?' curve + dot
                strokePaint.setColor(ColorUtils.setAlphaComponent(Color.rgb(250, 186, 46), a));
                strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.8f));
                float r = AndroidUtilities.dpf2(3.6f);
                rect.set(anchorX - r, floatY - r * 2.1f, anchorX + r, floatY - r * 0.1f);
                canvas.drawArc(rect, -150f, 240f, false, strokePaint);
                canvas.drawLine(anchorX, floatY - r * 0.1f, anchorX, floatY + r * 0.45f, strokePaint);
                fillPaint.setColor(ColorUtils.setAlphaComponent(Color.rgb(250, 186, 46), a));
                canvas.drawCircle(anchorX, floatY + r * 1.15f, AndroidUtilities.dpf2(1.1f), fillPaint);
                break;
            }
            case MOOD_SURPRISED: {
                // Double attention rays '!'
                int col = ColorUtils.setAlphaComponent(Color.rgb(252, 146, 44), a);
                strokePaint.setColor(col);
                strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.9f));
                canvas.drawLine(anchorX, floatY - AndroidUtilities.dpf2(7f), anchorX, floatY - AndroidUtilities.dpf2(0.8f), strokePaint);
                fillPaint.setColor(col);
                canvas.drawCircle(anchorX, floatY + AndroidUtilities.dpf2(2.4f), AndroidUtilities.dpf2(1.2f), fillPaint);
                break;
            }
            case MOOD_THOUGHTFUL: {
                // 3 rising thought cloud circles
                int col = ColorUtils.setAlphaComponent(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText), a);
                fillPaint.setColor(col);
                canvas.drawCircle(anchorX - AndroidUtilities.dpf2(4f), floatY + AndroidUtilities.dpf2(3.5f), AndroidUtilities.dpf2(1.4f), fillPaint);
                canvas.drawCircle(anchorX - AndroidUtilities.dpf2(1f), floatY, AndroidUtilities.dpf2(2.1f), fillPaint);
                canvas.drawCircle(anchorX + AndroidUtilities.dpf2(3.5f), floatY - AndroidUtilities.dpf2(4f), AndroidUtilities.dpf2(3.0f), fillPaint);
                break;
            }
            case MOOD_PROTECTIVE:
            case MOOD_FOCUSED: {
                // Mini vector shield crest
                float r = AndroidUtilities.dpf2(5.2f);
                path.reset();
                path.moveTo(anchorX, floatY - r);
                path.lineTo(anchorX + r * 0.85f, floatY - r * 0.55f);
                path.quadTo(anchorX + r * 0.82f, floatY + r * 0.55f, anchorX, floatY + r);
                path.quadTo(anchorX - r * 0.82f, floatY + r * 0.55f, anchorX - r * 0.85f, floatY - r * 0.55f);
                path.close();
                fillPaint.setColor(ColorUtils.setAlphaComponent(characterTint, (int) (a * 0.35f)));
                canvas.drawPath(path, fillPaint);
                strokePaint.setColor(ColorUtils.setAlphaComponent(characterTint, a));
                strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.35f));
                canvas.drawPath(path, strokePaint);
                break;
            }
            case MOOD_PLAYFUL:
            case MOOD_CELEBRATING:
            case MOOD_CHEERFUL:
            case MOOD_PROUD: {
                // Shimmering 4-point star emblem + secondary mini star
                drawFourPointStar(canvas, anchorX, floatY, AndroidUtilities.dpf2(5.2f), ColorUtils.setAlphaComponent(Color.rgb(252, 206, 62), a));
                drawFourPointStar(canvas, anchorX + AndroidUtilities.dpf2(6.5f), floatY - AndroidUtilities.dpf2(4.5f),
                        AndroidUtilities.dpf2(2.8f), ColorUtils.setAlphaComponent(characterTint, a));
                break;
            }
            default:
                break;
        }
    }

    /** Crisp beamed eighth-note vector emote when voice note or music plays! */
    public void drawFloatingMusicNote(Canvas canvas, float x, float y, float timeSec, int tint) {
        float bob = (float) Math.sin(timeSec * 5.6f) * AndroidUtilities.dpf2(3.0f);
        int col = ColorUtils.setAlphaComponent(tint, 215);
        fillPaint.setShader(null);
        fillPaint.setColor(col);
        strokePaint.setColor(col);
        strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.35f));
        float ny = y + bob;
        canvas.drawCircle(x - AndroidUtilities.dpf2(3.2f), ny + AndroidUtilities.dpf2(3.0f), AndroidUtilities.dpf2(2.1f), fillPaint);
        canvas.drawCircle(x + AndroidUtilities.dpf2(3.2f), ny + AndroidUtilities.dpf2(1.8f), AndroidUtilities.dpf2(2.1f), fillPaint);
        canvas.drawLine(x - AndroidUtilities.dpf2(1.3f), ny + AndroidUtilities.dpf2(2.8f), x - AndroidUtilities.dpf2(1.3f), ny - AndroidUtilities.dpf2(4.5f), strokePaint);
        canvas.drawLine(x + AndroidUtilities.dpf2(5.1f), ny + AndroidUtilities.dpf2(1.6f), x + AndroidUtilities.dpf2(5.1f), ny - AndroidUtilities.dpf2(5.7f), strokePaint);
        canvas.drawLine(x - AndroidUtilities.dpf2(1.3f), ny - AndroidUtilities.dpf2(4.5f), x + AndroidUtilities.dpf2(5.1f), ny - AndroidUtilities.dpf2(5.7f), strokePaint);
    }

    private void drawFourPointStar(Canvas canvas, float cx, float cy, float r, int color) {
        path.reset();
        path.moveTo(cx, cy - r);
        path.quadTo(cx, cy, cx + r, cy);
        path.quadTo(cx, cy, cx, cy + r);
        path.quadTo(cx, cy, cx - r, cy);
        path.quadTo(cx, cy, cx, cy - r);
        path.close();
        fillPaint.setColor(color);
        canvas.drawPath(path, fillPaint);
    }
}
