package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.text.NumberFormat;
import java.util.Locale;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

/**
 * Pure Canvas/Path Vector Graphics & Rich Card UI Toolkit for TEStgram.
 * Zero Unicode emojis — every icon, badge, ring, bar chart and hero banner is drawn directly with Android Canvas.
 */
public final class StgramDrawables {
    public static final int ICON_SNOWFLAKE = 0;
    public static final int ICON_STAR = 1;
    public static final int ICON_SPARKLE = 2;
    public static final int ICON_HEART = 3;
    public static final int ICON_SHIELD = 4;
    public static final int ICON_FLAME = 5;
    public static final int ICON_GIFT = 6;
    public static final int ICON_GHOST = 7;
    public static final int ICON_LOCK = 8;
    public static final int ICON_BOLT = 9;
    public static final int ICON_BOOKMARK = 10;

    private StgramDrawables() {}

    public static Drawable createIcon(int type, int color, int sizeDp) {
        return new VectorCanvasDrawable(type, color, AndroidUtilities.dp(sizeDp));
    }

    public static Drawable createIcon(int type, int color) {
        return createIcon(type, color, 24);
    }

    public static void drawShape(Canvas c, int type, float cx, float cy, float r, Paint strokePaint, Paint fillPaint) {
        switch (type) {
            case ICON_SNOWFLAKE: {
                float angleStep = (float) (Math.PI / 3.0);
                for (int i = 0; i < 6; i++) {
                    double a = -Math.PI / 2.0 + i * angleStep;
                    float ex = cx + (float) Math.cos(a) * r;
                    float ey = cy + (float) Math.sin(a) * r;
                    c.drawLine(cx, cy, ex, ey, strokePaint);
                    float bx = cx + (float) Math.cos(a) * (r * 0.58f);
                    float by = cy + (float) Math.sin(a) * (r * 0.58f);
                    float br = r * 0.34f;
                    c.drawLine(bx, by, bx + (float) Math.cos(a + 0.72) * br, by + (float) Math.sin(a + 0.72) * br, strokePaint);
                    c.drawLine(bx, by, bx + (float) Math.cos(a - 0.72) * br, by + (float) Math.sin(a - 0.72) * br, strokePaint);
                }
                c.drawCircle(cx, cy, r * 0.14f, fillPaint);
                break;
            }
            case ICON_STAR: {
                Path p = new Path();
                float inner = r * 0.44f;
                for (int i = 0; i < 10; i++) {
                    double a = -Math.PI / 2.0 + i * Math.PI / 5.0;
                    float rad = (i % 2 == 0) ? r : inner;
                    float px = cx + (float) Math.cos(a) * rad;
                    float py = cy + (float) Math.sin(a) * rad;
                    if (i == 0) p.moveTo(px, py);
                    else p.lineTo(px, py);
                }
                p.close();
                c.drawPath(p, fillPaint);
                break;
            }
            case ICON_SPARKLE: {
                Path p = new Path();
                float in = r * 0.24f;
                p.moveTo(cx, cy - r);
                p.quadTo(cx + in * 0.6f, cy - in * 0.6f, cx + r, cy);
                p.quadTo(cx + in * 0.6f, cy + in * 0.6f, cx, cy + r);
                p.quadTo(cx - in * 0.6f, cy + in * 0.6f, cx - r, cy);
                p.quadTo(cx - in * 0.6f, cy - in * 0.6f, cx, cy - r);
                p.close();
                c.drawPath(p, fillPaint);
                break;
            }
            case ICON_HEART: {
                Path p = new Path();
                p.moveTo(cx, cy + r * 0.82f);
                p.cubicTo(cx - r * 1.15f, cy + r * 0.15f, cx - r * 0.95f, cy - r * 0.85f, cx, cy - r * 0.28f);
                p.cubicTo(cx + r * 0.95f, cy - r * 0.85f, cx + r * 1.15f, cy + r * 0.15f, cx, cy + r * 0.82f);
                p.close();
                c.drawPath(p, fillPaint);
                break;
            }
            case ICON_SHIELD: {
                Path p = new Path();
                p.moveTo(cx, cy - r * 0.95f);
                p.lineTo(cx + r * 0.82f, cy - r * 0.58f);
                p.lineTo(cx + r * 0.82f, cy + r * 0.05f);
                p.cubicTo(cx + r * 0.82f, cy + r * 0.56f, cx + r * 0.36f, cy + r * 0.82f, cx, cy + r * 0.98f);
                p.cubicTo(cx - r * 0.36f, cy + r * 0.82f, cx - r * 0.82f, cy + r * 0.56f, cx - r * 0.82f, cy + r * 0.05f);
                p.lineTo(cx - r * 0.82f, cy - r * 0.58f);
                p.close();
                c.drawPath(p, strokePaint);
                // Inner checkmark
                Path chk = new Path();
                chk.moveTo(cx - r * 0.34f, cy + r * 0.02f);
                chk.lineTo(cx - r * 0.08f, cy + r * 0.28f);
                chk.lineTo(cx + r * 0.38f, cy - r * 0.24f);
                c.drawPath(chk, strokePaint);
                break;
            }
            case ICON_FLAME: {
                Path p = new Path();
                p.moveTo(cx, cy - r * 0.95f);
                p.cubicTo(cx + r * 0.65f, cy - r * 0.30f, cx + r * 0.88f, cy + r * 0.35f, cx + r * 0.45f, cy + r * 0.82f);
                p.cubicTo(cx + r * 0.18f, cy + r * 0.98f, cx - r * 0.18f, cy + r * 0.98f, cx - r * 0.45f, cy + r * 0.82f);
                p.cubicTo(cx - r * 0.88f, cy + r * 0.35f, cx - r * 0.55f, cy - r * 0.22f, cx, cy - r * 0.95f);
                p.close();
                c.drawPath(p, fillPaint);
                break;
            }
            case ICON_GIFT: {
                RectF lid = new RectF(cx - r * 0.84f, cy - r * 0.35f, cx + r * 0.84f, cy - r * 0.02f);
                RectF box = new RectF(cx - r * 0.72f, cy - r * 0.02f, cx + r * 0.72f, cy + r * 0.85f);
                c.drawRoundRect(lid, r * 0.12f, r * 0.12f, strokePaint);
                c.drawRoundRect(box, r * 0.12f, r * 0.12f, strokePaint);
                c.drawLine(cx, cy - r * 0.35f, cx, cy + r * 0.85f, strokePaint);
                // Bow loops
                c.drawOval(new RectF(cx - r * 0.55f, cy - r * 0.82f, cx, cy - r * 0.35f), strokePaint);
                c.drawOval(new RectF(cx, cy - r * 0.82f, cx + r * 0.55f, cy - r * 0.35f), strokePaint);
                break;
            }
            case ICON_GHOST: {
                Path p = new Path();
                p.moveTo(cx - r * 0.72f, cy + r * 0.82f);
                p.lineTo(cx - r * 0.72f, cy - r * 0.10f);
                p.cubicTo(cx - r * 0.72f, cy - r * 0.95f, cx + r * 0.72f, cy - r * 0.95f, cx + r * 0.72f, cy - r * 0.10f);
                p.lineTo(cx + r * 0.72f, cy + r * 0.82f);
                p.lineTo(cx + r * 0.36f, cy + r * 0.56f);
                p.lineTo(cx, cy + r * 0.82f);
                p.lineTo(cx - r * 0.36f, cy + r * 0.56f);
                p.close();
                c.drawPath(p, strokePaint);
                c.drawCircle(cx - r * 0.26f, cy - r * 0.16f, r * 0.11f, fillPaint);
                c.drawCircle(cx + r * 0.26f, cy - r * 0.16f, r * 0.11f, fillPaint);
                break;
            }
            case ICON_LOCK: {
                RectF body = new RectF(cx - r * 0.68f, cy - r * 0.08f, cx + r * 0.68f, cy + r * 0.85f);
                c.drawRoundRect(body, r * 0.2f, r * 0.2f, strokePaint);
                RectF shackle = new RectF(cx - r * 0.42f, cy - r * 0.84f, cx + r * 0.42f, cy + r * 0.10f);
                c.drawArc(shackle, 180f, 180f, false, strokePaint);
                c.drawCircle(cx, cy + r * 0.36f, r * 0.12f, fillPaint);
                break;
            }
            case ICON_BOLT: {
                Path p = new Path();
                p.moveTo(cx + r * 0.12f, cy - r * 0.95f);
                p.lineTo(cx - r * 0.62f, cy + r * 0.08f);
                p.lineTo(cx - r * 0.04f, cy + r * 0.08f);
                p.lineTo(cx - r * 0.18f, cy + r * 0.95f);
                p.lineTo(cx + r * 0.62f, cy - r * 0.12f);
                p.lineTo(cx + r * 0.04f, cy - r * 0.12f);
                p.close();
                c.drawPath(p, fillPaint);
                break;
            }
            case ICON_BOOKMARK: {
                Path p = new Path();
                p.moveTo(cx - r * 0.58f, cy - r * 0.86f);
                p.lineTo(cx + r * 0.58f, cy - r * 0.86f);
                p.lineTo(cx + r * 0.58f, cy + r * 0.88f);
                p.lineTo(cx, cy + r * 0.42f);
                p.lineTo(cx - r * 0.58f, cy + r * 0.88f);
                p.close();
                c.drawPath(p, strokePaint);
                break;
            }
        }
    }

    private static final class VectorCanvasDrawable extends Drawable {
        private final int type;
        private final int sizePx;
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        VectorCanvasDrawable(int type, int color, int sizePx) {
            this.type = type;
            this.sizePx = sizePx;
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeCap(Paint.Cap.ROUND);
            strokePaint.setStrokeJoin(Paint.Join.ROUND);
            strokePaint.setStrokeWidth(Math.max(2f, sizePx * 0.085f));
            strokePaint.setColor(color);
            fillPaint.setStyle(Paint.Style.FILL);
            fillPaint.setColor(color);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            float w = b.width() > 0 ? b.width() : sizePx;
            float h = b.height() > 0 ? b.height() : sizePx;
            float cx = b.left + w * 0.5f;
            float cy = b.top + h * 0.5f;
            float r = Math.min(w, h) * 0.42f;
            strokePaint.setStrokeWidth(Math.max(2f, r * 0.19f));
            drawShape(canvas, type, cx, cy, r, strokePaint, fillPaint);
        }

        @Override
        public void setAlpha(int alpha) {
            strokePaint.setAlpha(alpha);
            fillPaint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
            strokePaint.setColorFilter(colorFilter);
            fillPaint.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }

        @Override
        public int getIntrinsicWidth() {
            return sizePx;
        }

        @Override
        public int getIntrinsicHeight() {
            return sizePx;
        }
    }

    /**
     * Rich gradient Hero Banner card with Canvas-drawn decorative geometric arcs and vector emblem.
     * Respects global TEStgram Card Theme Preset (Settings.getCardThemePreset()) when non-zero!
     */
    public static View createHeroBanner(
            Context ctx,
            final int iconType,
            String title,
            String subtitle,
            String badgeText,
            int colorStart,
            int colorEnd
    ) {
        int preset = 0;
        try {
            preset = ni.shikatu.re_extera.settings.Settings.getCardThemePreset();
        } catch (Throwable ignored) {}
        if (preset == 1) { colorStart = 0xFF0B3D91; colorEnd = 0xFF1E88E5; }
        else if (preset == 2) { colorStart = 0xFF311B92; colorEnd = 0xFF7B1FA2; }
        else if (preset == 3) { colorStart = 0xFF004D40; colorEnd = 0xFF00897B; }
        else if (preset == 4) { colorStart = 0xFF8E0000; colorEnd = 0xFFE53935; }
        else if (preset == 5) { colorStart = 0xFFB26A00; colorEnd = 0xFFFFA000; }
        final int finalStart = colorStart;
        final int finalEnd = colorEnd;

        FrameLayout outer = new FrameLayout(ctx);
        outer.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(10), AndroidUtilities.dp(14), AndroidUtilities.dp(6));

        FrameLayout card = new FrameLayout(ctx) {
            private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint decoStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint decoFill = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final RectF rect = new RectF();

            {
                setWillNotDraw(false);
                ringPaint.setStyle(Paint.Style.STROKE);
                ringPaint.setStrokeWidth(AndroidUtilities.dp(1.2f));
                ringPaint.setColor(0x28FFFFFF);
                decoStroke.setStyle(Paint.Style.STROKE);
                decoStroke.setStrokeCap(Paint.Cap.ROUND);
                decoStroke.setStrokeWidth(AndroidUtilities.dp(2f));
                decoStroke.setColor(0x22FFFFFF);
                decoFill.setStyle(Paint.Style.FILL);
                decoFill.setColor(0x1EFFFFFF);
            }

            @Override
            protected void onDraw(Canvas canvas) {
                float w = getWidth();
                float h = getHeight();
                float rad = AndroidUtilities.dp(18);
                rect.set(0, 0, w, h);
                bgPaint.setShader(new LinearGradient(0, 0, w, h, finalStart, finalEnd, Shader.TileMode.CLAMP));
                canvas.drawRoundRect(rect, rad, rad, bgPaint);

                canvas.save();
                Path clip = new Path();
                clip.addRoundRect(rect, rad, rad, Path.Direction.CW);
                canvas.clipPath(clip);
                // Geometric subtle arcs & watermark vector on right
                canvas.drawCircle(w - AndroidUtilities.dp(16), AndroidUtilities.dp(8), AndroidUtilities.dp(66), ringPaint);
                canvas.drawCircle(w - AndroidUtilities.dp(16), AndroidUtilities.dp(8), AndroidUtilities.dp(92), ringPaint);
                drawShape(canvas, iconType, w - AndroidUtilities.dp(34), h * 0.54f, AndroidUtilities.dp(34), decoStroke, decoFill);
                canvas.restore();
            }
        };

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(16));

        FrameLayout emblemWrap = new FrameLayout(ctx);
        GradientDrawable emblemBg = new GradientDrawable();
        emblemBg.setShape(GradientDrawable.OVAL);
        emblemBg.setColor(0x2EFFFFFF);
        emblemBg.setStroke(AndroidUtilities.dp(1), 0x44FFFFFF);
        emblemWrap.setBackground(emblemBg);

        ImageView iv = new ImageView(ctx);
        iv.setImageDrawable(createIcon(iconType, Color.WHITE, 26));
        emblemWrap.addView(iv, LayoutHelper.createFrame(26, 26, Gravity.CENTER));
        row.addView(emblemWrap, LayoutHelper.createLinear(48, 48, Gravity.CENTER_VERTICAL, 0, 0, 14, 0));

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);

        if (badgeText != null && !badgeText.isEmpty()) {
            TextView pill = new TextView(ctx);
            pill.setText(badgeText);
            pill.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f);
            pill.setTypeface(AndroidUtilities.bold());
            pill.setTextColor(Color.WHITE);
            pill.setPadding(AndroidUtilities.dp(8), AndroidUtilities.dp(2), AndroidUtilities.dp(8), AndroidUtilities.dp(2));
            GradientDrawable pillBg = new GradientDrawable();
            pillBg.setCornerRadius(AndroidUtilities.dp(10));
            pillBg.setColor(0x33FFFFFF);
            pill.setBackground(pillBg);
            col.addView(pill, LayoutHelper.createLinear(-2, -2, 0, 0, 0, 0, 5));
        }

        TextView titleTv = new TextView(ctx);
        titleTv.setText(title);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17.5f);
        titleTv.setTypeface(AndroidUtilities.bold());
        titleTv.setTextColor(Color.WHITE);
        col.addView(titleTv);

        TextView subTv = new TextView(ctx);
        subTv.setText(subtitle);
        subTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        subTv.setTextColor(0xE0FFFFFF);
        col.addView(subTv, LayoutHelper.createLinear(-1, -2, 0, 0, 3, 0, 0));

        row.addView(col, LayoutHelper.createLinear(0, -2, 1f));
        card.addView(row, LayoutHelper.createFrame(-1, -2));
        outer.addView(card, LayoutHelper.createFrame(-1, -2));
        return outer;
    }

    /**
     * Drawn Circular Progress Score Ring Card for PrivacyCenterFragment.
     */
    public static View createPrivacyScoreCard(Context ctx, final int score, final int maxScore) {
        FrameLayout outer = new FrameLayout(ctx);
        outer.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(10), AndroidUtilities.dp(14), AndroidUtilities.dp(6));

        final int ringColor = score >= 5 ? 0xFF2ECC71 : (score >= 3 ? 0xFFF39C12 : 0xFF3498DB);
        final String statusTitle = score >= 5 ? "Maksimum Koruma" : (score >= 3 ? "Orta Koruma" : "Temel Koruma");
        final String statusSub = score + " / " + maxScore + " gizlilik katmanı aktif durumda";

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(16));
        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF14243A, 0xFF1E3A5F}
        );
        bg.setCornerRadius(AndroidUtilities.dp(18));
        card.setBackground(bg);

        View ring = new View(ctx) {
            private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final RectF oval = new RectF();

            {
                track.setStyle(Paint.Style.STROKE);
                track.setStrokeWidth(AndroidUtilities.dp(6));
                track.setColor(0x33FFFFFF);
                arc.setStyle(Paint.Style.STROKE);
                arc.setStrokeCap(Paint.Cap.ROUND);
                arc.setStrokeWidth(AndroidUtilities.dp(6));
                arc.setColor(ringColor);
                txt.setColor(Color.WHITE);
                txt.setTextAlign(Paint.Align.CENTER);
                txt.setTypeface(AndroidUtilities.bold());
                txt.setTextSize(AndroidUtilities.dp(16));
            }

            @Override
            protected void onDraw(Canvas canvas) {
                float pad = AndroidUtilities.dp(6);
                oval.set(pad, pad, getWidth() - pad, getHeight() - pad);
                canvas.drawArc(oval, 0, 360, false, track);
                float sweep = maxScore > 0 ? (360f * score / maxScore) : 0f;
                canvas.drawArc(oval, -90, sweep, false, arc);
                Paint.FontMetrics fm = txt.getFontMetrics();
                float cy = getHeight() * 0.5f - (fm.ascent + fm.descent) * 0.5f;
                canvas.drawText(score + "/" + maxScore, getWidth() * 0.5f, cy, txt);
            }
        };
        card.addView(ring, LayoutHelper.createLinear(68, 68, Gravity.CENTER_VERTICAL, 0, 0, 16, 0));

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);

        TextView t = new TextView(ctx);
        t.setText(statusTitle);
        t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17);
        t.setTypeface(AndroidUtilities.bold());
        t.setTextColor(Color.WHITE);
        col.addView(t);

        TextView s = new TextView(ctx);
        s.setText(statusSub);
        s.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        s.setTextColor(0xCCFFFFFF);
        col.addView(s, LayoutHelper.createLinear(-1, -2, 0, 0, 3, 0, 0));

        card.addView(col, LayoutHelper.createLinear(0, -2, 1f));
        outer.addView(card, LayoutHelper.createFrame(-1, -2));
        return outer;
    }

    /**
     * Golden Drawn Stars Balance Wallet Card for LocalCorrectionFragment (zero emoji).
     */
    public static View createStarsWalletCard(Context ctx, long balance, boolean enabled) {
        String formatted = NumberFormat.getInstance(new Locale("tr", "TR")).format(balance);
        return createHeroBanner(
                ctx,
                ICON_STAR,
                enabled ? (formatted + " YILDIZ") : "Yerel Yıldız Modu Kapalı",
                enabled ? "Yerel test bakiyesi aktif · Gerçek ödeme yapılmaz" : "Test bakiyesi ve yerel hediyeler için aşağıdan etkinleştirin",
                enabled ? "YEREL TEST CÜZDANI" : "PASİF",
                enabled ? 0xFFD98200 : 0xFF364559,
                enabled ? 0xFFF2B705 : 0xFF4C5E75
        );
    }

    /**
     * Live Drawn Vector Particle Shape Preview Card for CustomizationFragment (zero emoji).
     */
    public static View createParticlePreviewCard(Context ctx, final int shapeType, final String label) {
        FrameLayout outer = new FrameLayout(ctx);
        outer.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(6), AndroidUtilities.dp(14), AndroidUtilities.dp(6));

        View canvasCard = new View(ctx) {
            private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint textP = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final RectF rect = new RectF();

            {
                stroke.setStyle(Paint.Style.STROKE);
                stroke.setStrokeCap(Paint.Cap.ROUND);
                stroke.setStrokeJoin(Paint.Join.ROUND);
                fill.setStyle(Paint.Style.FILL);
                textP.setColor(0xEEFFFFFF);
                textP.setTypeface(AndroidUtilities.bold());
                textP.setTextSize(AndroidUtilities.dp(12.5f));
            }

            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(84), MeasureSpec.EXACTLY));
            }

            @Override
            protected void onDraw(Canvas canvas) {
                float w = getWidth();
                float h = getHeight();
                rect.set(0, 0, w, h);
                bg.setShader(new LinearGradient(0, 0, w, h, 0xFF0E1B30, 0xFF1F3B66, Shader.TileMode.CLAMP));
                canvas.drawRoundRect(rect, AndroidUtilities.dp(16), AndroidUtilities.dp(16), bg);

                float[] xs = {0.10f, 0.24f, 0.40f, 0.56f, 0.72f, 0.87f};
                float[] ys = {0.36f, 0.66f, 0.30f, 0.62f, 0.34f, 0.58f};
                float[] rs = {11f, 8f, 14f, 9f, 13f, 10f};
                int[] alphas = {210, 145, 245, 160, 225, 185};
                for (int i = 0; i < xs.length; i++) {
                    float r = AndroidUtilities.dp(rs[i]);
                    stroke.setColor(Color.argb(alphas[i], 210, 235, 255));
                    stroke.setStrokeWidth(Math.max(2f, r * 0.16f));
                    fill.setColor(Color.argb(alphas[i], 210, 235, 255));
                    drawShape(canvas, shapeType, w * xs[i], h * ys[i], r, stroke, fill);
                }
                canvas.drawText("Aktif Çizim: " + label, AndroidUtilities.dp(14), h - AndroidUtilities.dp(10), textP);
            }
        };
        outer.addView(canvasCard, LayoutHelper.createFrame(-1, 84));
        return outer;
    }

    /**
     * Drawn Horizontal Progress Bar Chart Row for ChatStatsFragment.
     */
    public static View createStatsBarRow(Context ctx, int rank, String name, int count, int maxCount, int pct, int mediaCount, int spamCount) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(10), AndroidUtilities.dp(16), AndroidUtilities.dp(10));
        box.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));

        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView nameTv = new TextView(ctx);
        nameTv.setText("#" + rank + "  " + name);
        nameTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
        nameTv.setTypeface(AndroidUtilities.bold());
        nameTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        nameTv.setSingleLine(true);
        top.addView(nameTv, LayoutHelper.createLinear(0, -2, 1f));

        String meta = count + " (" + pct + "%)" + (mediaCount > 0 ? " · " + mediaCount + " medya" : "") + (spamCount > 0 ? " · " + spamCount + " spam" : "");
        TextView metaTv = new TextView(ctx);
        metaTv.setText(meta);
        metaTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
        metaTv.setTextColor(spamCount > 0 ? Theme.getColor(Theme.key_text_RedRegular) : Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        top.addView(metaTv, LayoutHelper.createLinear(-2, -2, Gravity.CENTER_VERTICAL, 8, 0, 0, 0));
        box.addView(top);

        final float frac = maxCount > 0 ? Math.max(0.04f, Math.min(1f, (float) count / (float) maxCount)) : 0.04f;
        final int barAccent = spamCount > 0 ? 0xFFE74C3C : Theme.getColor(Theme.key_featuredStickers_addButton);
        final int trackCol = Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText), 0.16f);

        View bar = new View(ctx) {
            private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final RectF r = new RectF();

            @Override
            protected void onMeasure(int wSpec, int hSpec) {
                super.onMeasure(wSpec, MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(7), MeasureSpec.EXACTLY));
            }

            @Override
            protected void onDraw(Canvas canvas) {
                float rad = getHeight() * 0.5f;
                r.set(0, 0, getWidth(), getHeight());
                p.setColor(trackCol);
                canvas.drawRoundRect(r, rad, rad, p);
                r.set(0, 0, getWidth() * frac, getHeight());
                p.setColor(barAccent);
                canvas.drawRoundRect(r, rad, rad, p);
            }
        };
        box.addView(bar, LayoutHelper.createLinear(-1, 7, 0, 0, 6, 0, 0));
        return box;
    }

    /**
     * Interactive Canvas-drawn Card Theme Palette selector (zero emojis).
     */
    public static View createPaletteSelectorCard(Context ctx, final int selectedPreset, final Runnable onSelected) {
        final String[] names = {"Varsayılan", "Okyanus", "Gece Moru", "Zümrüt", "Kızıl Alev", "Kehribar"};
        final int[][] grads = {
                {0xFF102A43, 0xFF334E68},
                {0xFF0B3D91, 0xFF1E88E5},
                {0xFF311B92, 0xFF7B1FA2},
                {0xFF004D40, 0xFF00897B},
                {0xFF8E0000, 0xFFE53935},
                {0xFFB26A00, 0xFFFFA000}
        };

        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(8), AndroidUtilities.dp(14), AndroidUtilities.dp(8));

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(12), AndroidUtilities.dp(14), AndroidUtilities.dp(12));
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setCornerRadius(AndroidUtilities.dp(16));
        cardBg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        cardBg.setStroke(Math.max(1, AndroidUtilities.dp(0.75f)), Theme.getColor(Theme.key_divider));
        card.setBackground(cardBg);

        TextView label = new TextView(ctx);
        int idx = Math.max(0, Math.min(names.length - 1, selectedPreset));
        label.setText("Kart Tema Paleti: " + names[idx]);
        label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        label.setTypeface(AndroidUtilities.bold());
        label.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        card.addView(label, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 10));

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        for (int i = 0; i < names.length; i++) {
            final int presetIdx = i;
            final int c0 = grads[i][0];
            final int c1 = grads[i][1];
            final boolean isSel = (presetIdx == idx);
            View orb = new View(ctx) {
                private final Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
                private final Paint ringP = new Paint(Paint.ANTI_ALIAS_FLAG);
                private final Paint checkP = new Paint(Paint.ANTI_ALIAS_FLAG);

                {
                    ringP.setStyle(Paint.Style.STROKE);
                    ringP.setStrokeWidth(AndroidUtilities.dp(2.5f));
                    ringP.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
                    checkP.setStyle(Paint.Style.STROKE);
                    checkP.setStrokeCap(Paint.Cap.ROUND);
                    checkP.setStrokeJoin(Paint.Join.ROUND);
                    checkP.setStrokeWidth(AndroidUtilities.dp(2.2f));
                    checkP.setColor(Color.WHITE);
                }

                @Override
                protected void onDraw(Canvas canvas) {
                    float cx = getWidth() * 0.5f;
                    float cy = getHeight() * 0.5f;
                    float r = Math.min(cx, cy) - AndroidUtilities.dp(5);
                    fillP.setShader(new LinearGradient(cx - r, cy - r, cx + r, cy + r, c0, c1, Shader.TileMode.CLAMP));
                    canvas.drawCircle(cx, cy, r, fillP);
                    if (isSel) {
                        canvas.drawCircle(cx, cy, r + AndroidUtilities.dp(3), ringP);
                        Path chk = new Path();
                        chk.moveTo(cx - r * 0.36f, cy + r * 0.02f);
                        chk.lineTo(cx - r * 0.08f, cy + r * 0.30f);
                        chk.lineTo(cx + r * 0.40f, cy - r * 0.26f);
                        canvas.drawPath(chk, checkP);
                    }
                }
            };
            orb.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ni.shikatu.re_extera.settings.Settings.setCardThemePreset(presetIdx);
                    if (onSelected != null) onSelected.run();
                }
            });
            row.addView(orb, LayoutHelper.createLinear(0, 44, 1f));
        }

        card.addView(row, LayoutHelper.createLinear(-1, 44));
        wrap.addView(card, LayoutHelper.createLinear(-1, -2));
        return wrap;
    }

    /**
     * Three-column interactive Dashboard Metrics Strip (Canvas accent dot + title + value, zero emojis).
     */
    public static View createDashboardMetricsRow(
            Context ctx,
            String[] titles,
            String[] values,
            int[] accentColors,
            final Runnable[] onClicks
    ) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(2), AndroidUtilities.dp(14), AndroidUtilities.dp(8));

        int count = Math.min(titles.length, Math.min(values.length, accentColors.length));
        for (int i = 0; i < count; i++) {
            final int idx = i;
            final int accent = accentColors[i];

            LinearLayout tile = new LinearLayout(ctx);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(10));
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(AndroidUtilities.dp(14));
            bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            bg.setStroke(Math.max(1, AndroidUtilities.dp(0.75f)), Theme.getColor(Theme.key_divider));
            tile.setBackground(bg);

            LinearLayout top = new LinearLayout(ctx);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);

            View dot = new View(ctx) {
                private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                { p.setColor(accent); }
                @Override
                protected void onDraw(Canvas c) {
                    c.drawCircle(getWidth() * 0.5f, getHeight() * 0.5f, Math.min(getWidth(), getHeight()) * 0.45f, p);
                }
            };
            top.addView(dot, LayoutHelper.createLinear(9, 9, Gravity.CENTER_VERTICAL, 0, 0, 6, 0));

            TextView titleTv = new TextView(ctx);
            titleTv.setText(titles[i]);
            titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f);
            titleTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            titleTv.setSingleLine(true);
            top.addView(titleTv, LayoutHelper.createLinear(0, -2, 1f));
            tile.addView(top);

            TextView valTv = new TextView(ctx);
            valTv.setText(values[i]);
            valTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
            valTv.setTypeface(AndroidUtilities.bold());
            valTv.setTextColor(accent);
            valTv.setSingleLine(true);
            tile.addView(valTv, LayoutHelper.createLinear(-1, -2, 0, 0, 4, 0, 0));

            if (onClicks != null && idx < onClicks.length && onClicks[idx] != null) {
                tile.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        onClicks[idx].run();
                    }
                });
            }

            row.addView(tile, LayoutHelper.createLinear(0, -2, 1f, i == 0 ? 0 : 4, 0, i == count - 1 ? 0 : 4, 0));
        }
        return row;
    }

    /**
     * Multi-segment Canvas Horizontal Storage Bar with legend dots (zero emojis).
     */
    public static View createSegmentedStorageBar(
            Context ctx,
            String[] labels,
            final long[] values,
            final int[] colors
    ) {
        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(6), AndroidUtilities.dp(14), AndroidUtilities.dp(8));

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(14), AndroidUtilities.dp(14), AndroidUtilities.dp(14));
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setCornerRadius(AndroidUtilities.dp(16));
        cardBg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        cardBg.setStroke(Math.max(1, AndroidUtilities.dp(0.75f)), Theme.getColor(Theme.key_divider));
        card.setBackground(cardBg);

        TextView head = new TextView(ctx);
        head.setText("Depolama Dağılımı");
        head.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        head.setTypeface(AndroidUtilities.bold());
        head.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        card.addView(head, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 10));

        long sum = 0L;
        for (long v : values) sum += Math.max(0L, v);
        final long total = Math.max(1L, sum);

        View bar = new View(ctx) {
            private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Path clipPath = new Path();
            private final RectF fullRect = new RectF();

            @Override
            protected void onMeasure(int wSpec, int hSpec) {
                super.onMeasure(wSpec, MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(14), MeasureSpec.EXACTLY));
            }

            @Override
            protected void onDraw(Canvas canvas) {
                float w = getWidth();
                float h = getHeight();
                float rad = h * 0.5f;
                fullRect.set(0, 0, w, h);
                canvas.save();
                clipPath.reset();
                clipPath.addRoundRect(fullRect, rad, rad, Path.Direction.CW);
                canvas.clipPath(clipPath);
                float curX = 0f;
                for (int i = 0; i < values.length && i < colors.length; i++) {
                    float segW = (float) Math.max(0L, values[i]) / (float) total * w;
                    if (i == values.length - 1) segW = w - curX;
                    p.setColor(colors[i]);
                    canvas.drawRect(curX, 0, curX + Math.max(AndroidUtilities.dp(4), segW), h, p);
                    curX += segW;
                }
                canvas.restore();
            }
        };
        card.addView(bar, LayoutHelper.createLinear(-1, 14, 0, 0, 0, 0, 12));

        for (int i = 0; i < labels.length && i < colors.length; i++) {
            final int col = colors[i];
            LinearLayout lRow = new LinearLayout(ctx);
            lRow.setOrientation(LinearLayout.HORIZONTAL);
            lRow.setGravity(Gravity.CENTER_VERTICAL);
            lRow.setPadding(0, AndroidUtilities.dp(3), 0, AndroidUtilities.dp(3));

            View dot = new View(ctx) {
                private final Paint dp = new Paint(Paint.ANTI_ALIAS_FLAG);
                { dp.setColor(col); }
                @Override
                protected void onDraw(Canvas c) {
                    c.drawCircle(getWidth() * 0.5f, getHeight() * 0.5f, Math.min(getWidth(), getHeight()) * 0.45f, dp);
                }
            };
            lRow.addView(dot, LayoutHelper.createLinear(10, 10, Gravity.CENTER_VERTICAL, 0, 0, 8, 0));

            TextView tv = new TextView(ctx);
            tv.setText(labels[i]);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
            tv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            lRow.addView(tv, LayoutHelper.createLinear(0, -2, 1f));
            card.addView(lRow);
        }

        wrap.addView(card, LayoutHelper.createLinear(-1, -2));
        return wrap;
    }
}
