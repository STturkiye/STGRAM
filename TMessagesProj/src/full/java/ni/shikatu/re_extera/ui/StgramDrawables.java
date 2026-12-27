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
import org.telegram.ui.Components.ScaleStateListAnimator;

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

    /**
     * Crisp multi-layer Canvas-drawn Vector Ghost for TEStgram ActionBar title (zero emoji).
     */
    public static Drawable createTitleGhostDrawable() {
        final int sizePx = AndroidUtilities.dp(21);
        return new Drawable() {
            private final Paint auraPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint eyePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint sheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

            {
                auraPaint.setStyle(Paint.Style.FILL);
                bodyPaint.setStyle(Paint.Style.FILL);
                eyePaint.setStyle(Paint.Style.FILL);
                sheenPaint.setStyle(Paint.Style.FILL);
            }

            @Override
            public void draw(Canvas c) {
                Rect b = getBounds();
                float w = b.width() > 0 ? b.width() : sizePx;
                float h = b.height() > 0 ? b.height() : sizePx;
                float cx = b.left + w * 0.5f;
                float cy = b.top + h * 0.5f;
                float r = Math.min(w, h) * 0.44f;

                int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
                if (accent == 0) accent = Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader);
                if (accent == 0) accent = 0xFF2AABEE;
                auraPaint.setColor(Theme.multAlpha(accent, Theme.isCurrentThemeDark() ? 0.24f : 0.16f));
                c.drawCircle(cx, cy, r * 1.06f, auraPaint);

                bodyPaint.setColor(accent);
                Path ghost = new Path();
                ghost.moveTo(cx - r * 0.72f, cy + r * 0.78f);
                ghost.lineTo(cx - r * 0.72f, cy - r * 0.10f);
                ghost.cubicTo(cx - r * 0.72f, cy - r * 0.96f, cx + r * 0.72f, cy - r * 0.96f, cx + r * 0.72f, cy - r * 0.10f);
                ghost.lineTo(cx + r * 0.72f, cy + r * 0.78f);
                ghost.quadTo(cx + r * 0.50f, cy + r * 0.50f, cx + r * 0.26f, cy + r * 0.78f);
                ghost.quadTo(cx, cy + r * 0.48f, cx - r * 0.26f, cy + r * 0.78f);
                ghost.quadTo(cx - r * 0.50f, cy + r * 0.50f, cx - r * 0.72f, cy + r * 0.78f);
                ghost.close();
                c.drawPath(ghost, bodyPaint);

                sheenPaint.setColor(0x38FFFFFF);
                c.drawCircle(cx - r * 0.22f, cy - r * 0.44f, r * 0.17f, sheenPaint);

                eyePaint.setColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
                c.drawCircle(cx - r * 0.25f, cy - r * 0.12f, r * 0.15f, eyePaint);
                c.drawCircle(cx + r * 0.25f, cy - r * 0.12f, r * 0.15f, eyePaint);
                eyePaint.setColor(Theme.isCurrentThemeDark() ? 0xFF0A192F : 0xFF0E2A47);
                c.drawCircle(cx - r * 0.23f, cy - r * 0.11f, r * 0.08f, eyePaint);
                c.drawCircle(cx + r * 0.27f, cy - r * 0.11f, r * 0.08f, eyePaint);
            }

            @Override public void setAlpha(int alpha) { bodyPaint.setAlpha(alpha); }
            @Override public void setColorFilter(ColorFilter colorFilter) {}
            @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
            @Override public int getIntrinsicWidth() { return sizePx; }
            @Override public int getIntrinsicHeight() { return sizePx; }
        };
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
     * Rich Hero Banner card harmonized with native Telegram Light/Dark theme (preset 0)
     * or vibrant color presets (1..5), with Canvas-drawn vector emblem & spring press animation.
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
        final int tgAccent = Theme.getColor(Theme.key_featuredStickers_addButton);
        int presetAccent = tgAccent;
        if (preset == 1) presetAccent = Theme.getColor(Theme.key_avatar_backgroundBlue);
        else if (preset == 2) presetAccent = Theme.getColor(Theme.key_avatar_backgroundViolet);
        else if (preset == 3) presetAccent = Theme.getColor(Theme.key_avatar_backgroundGreen);
        else if (preset == 4) presetAccent = Theme.getColor(Theme.key_avatar_backgroundRed);
        else if (preset == 5) presetAccent = Theme.getColor(Theme.key_avatar_backgroundOrange);
        final boolean isDark = Theme.isCurrentThemeDark();
        final int activeAccent = presetAccent != 0 ? presetAccent : tgAccent;
        final int surfaceBg = Theme.getColor(Theme.key_windowBackgroundWhite);
        final int titleCol = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        final int subCol = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);
        final int emblemIconCol = activeAccent;

        final int finalStart = Theme.multAlpha(activeAccent, preset == 0 ? (isDark ? 0.07f : 0.03f) : (isDark ? 0.12f : 0.06f));
        final int finalEnd = Theme.multAlpha(activeAccent, preset == 0 ? (isDark ? 0.16f : 0.10f) : (isDark ? 0.24f : 0.16f));

        FrameLayout outer = new FrameLayout(ctx);
        outer.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(8), AndroidUtilities.dp(14), AndroidUtilities.dp(6));

        FrameLayout card = new FrameLayout(ctx) {
            private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint tintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint decoStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint decoFill = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final RectF rect = new RectF();

            {
                setWillNotDraw(false);
                borderPaint.setStyle(Paint.Style.STROKE);
                borderPaint.setStrokeWidth(Math.max(1f, AndroidUtilities.dp(0.7f)));
                borderPaint.setColor(Theme.multAlpha(activeAccent, isDark ? 0.22f : 0.16f));
                ringPaint.setStyle(Paint.Style.STROKE);
                ringPaint.setStrokeWidth(AndroidUtilities.dp(1f));
                ringPaint.setColor(Theme.multAlpha(activeAccent, isDark ? 0.12f : 0.10f));
                decoStroke.setStyle(Paint.Style.STROKE);
                decoStroke.setStrokeCap(Paint.Cap.ROUND);
                decoStroke.setStrokeWidth(AndroidUtilities.dp(1.8f));
                decoStroke.setColor(Theme.multAlpha(activeAccent, isDark ? 0.11f : 0.09f));
                decoFill.setStyle(Paint.Style.FILL);
                decoFill.setColor(Theme.multAlpha(activeAccent, isDark ? 0.08f : 0.07f));
            }

            @Override
            protected void onDraw(Canvas canvas) {
                float w = getWidth();
                float h = getHeight();
                float rad = AndroidUtilities.dp(16);
                rect.set(0, 0, w, h);
                bgPaint.setShader(null);
                bgPaint.setColor(surfaceBg);
                canvas.drawRoundRect(rect, rad, rad, bgPaint);
                tintPaint.setShader(new LinearGradient(
                        0, 0, w, h,
                        finalStart,
                        finalEnd,
                        Shader.TileMode.CLAMP
                ));
                canvas.drawRoundRect(rect, rad, rad, tintPaint);

                canvas.save();
                Path clip = new Path();
                clip.addRoundRect(rect, rad, rad, Path.Direction.CW);
                canvas.clipPath(clip);
                canvas.drawCircle(w - AndroidUtilities.dp(16), AndroidUtilities.dp(8), AndroidUtilities.dp(62), ringPaint);
                canvas.drawCircle(w - AndroidUtilities.dp(16), AndroidUtilities.dp(8), AndroidUtilities.dp(86), ringPaint);
                drawShape(canvas, iconType, w - AndroidUtilities.dp(32), h * 0.54f, AndroidUtilities.dp(30), decoStroke, decoFill);
                canvas.restore();
                canvas.drawRoundRect(rect, rad, rad, borderPaint);
            }
        };
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(14), AndroidUtilities.dp(16), AndroidUtilities.dp(14));

        FrameLayout emblemWrap = new FrameLayout(ctx);
        GradientDrawable emblemBg = new GradientDrawable();
        emblemBg.setShape(GradientDrawable.OVAL);
        emblemBg.setColor(Theme.multAlpha(activeAccent, 0.16f));
        emblemBg.setStroke(AndroidUtilities.dp(1), Theme.multAlpha(activeAccent, 0.28f));
        emblemWrap.setBackground(emblemBg);

        ImageView iv = new ImageView(ctx);
        iv.setImageDrawable(createIcon(iconType, emblemIconCol, 24));
        emblemWrap.addView(iv, LayoutHelper.createFrame(24, 24, Gravity.CENTER));
        row.addView(emblemWrap, LayoutHelper.createLinear(46, 46, Gravity.CENTER_VERTICAL, 0, 0, 14, 0));

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);

        if (badgeText != null && !badgeText.isEmpty()) {
            TextView pill = new TextView(ctx);
            pill.setText(badgeText);
            pill.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f);
            pill.setTypeface(AndroidUtilities.bold());
            pill.setTextColor(isDark ? Color.WHITE : activeAccent);
            pill.setPadding(AndroidUtilities.dp(8), AndroidUtilities.dp(2), AndroidUtilities.dp(8), AndroidUtilities.dp(2));
            GradientDrawable pillBg = new GradientDrawable();
            pillBg.setCornerRadius(AndroidUtilities.dp(10));
            pillBg.setColor(Theme.multAlpha(activeAccent, isDark ? 0.30f : 0.13f));
            pill.setBackground(pillBg);
            col.addView(pill, LayoutHelper.createLinear(-2, -2, 0, 0, 0, 0, 5));
        }

        TextView titleTv = new TextView(ctx);
        titleTv.setText(title);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16.5f);
        titleTv.setTypeface(AndroidUtilities.bold());
        titleTv.setTextColor(titleCol);
        col.addView(titleTv);

        TextView subTv = new TextView(ctx);
        subTv.setText(subtitle);
        subTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        subTv.setLineSpacing(AndroidUtilities.dp(2), 1.0f);
        subTv.setTextColor(subCol);
        col.addView(subTv, LayoutHelper.createLinear(-1, -2, 0, 0, 3, 0, 0));

        row.addView(col, LayoutHelper.createLinear(0, -2, 1f));
        card.addView(row, LayoutHelper.createFrame(-1, -2));
        outer.addView(card, LayoutHelper.createFrame(-1, -2));
        return outer;
    }

    /**
     * Drawn Circular Progress Score Ring Card harmonized with Telegram Light/Dark theme.
     */
    public static View createPrivacyScoreCard(Context ctx, final int score, final int maxScore) {
        FrameLayout outer = new FrameLayout(ctx);
        outer.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(8), AndroidUtilities.dp(14), AndroidUtilities.dp(6));

        final int tgAccent = Theme.getColor(Theme.key_featuredStickers_addButton);
        final int ringColor = score >= 5
                ? Theme.getColor(Theme.key_avatar_backgroundGreen)
                : (score >= 3 ? Theme.getColor(Theme.key_avatar_backgroundOrange) : tgAccent);
        final int titleCol = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        final int subCol = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);
        final String statusTitle = score >= 5 ? "Maksimum Koruma" : (score >= 3 ? "Orta Koruma" : "Temel Koruma");
        final String statusSub = score + " / " + maxScore + " gizlilik katmanı aktif durumda";

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(14), AndroidUtilities.dp(16), AndroidUtilities.dp(14));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(16));
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        bg.setStroke(Math.max(1, AndroidUtilities.dp(0.75f)), Theme.getColor(Theme.key_divider));
        card.setBackground(bg);

        View ring = new View(ctx) {
            private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final RectF oval = new RectF();

            {
                track.setStyle(Paint.Style.STROKE);
                track.setStrokeWidth(AndroidUtilities.dp(6));
                track.setColor(Theme.multAlpha(ringColor, 0.16f));
                arc.setStyle(Paint.Style.STROKE);
                arc.setStrokeCap(Paint.Cap.ROUND);
                arc.setStrokeWidth(AndroidUtilities.dp(6));
                arc.setColor(ringColor);
                txt.setColor(titleCol);
                txt.setTextAlign(Paint.Align.CENTER);
                txt.setTypeface(AndroidUtilities.bold());
                txt.setTextSize(AndroidUtilities.dp(15.5f));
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
        card.addView(ring, LayoutHelper.createLinear(64, 64, Gravity.CENTER_VERTICAL, 0, 0, 16, 0));

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);

        TextView t = new TextView(ctx);
        t.setText(statusTitle);
        t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17);
        t.setTypeface(AndroidUtilities.bold());
        t.setTextColor(titleCol);
        col.addView(t);

        TextView s = new TextView(ctx);
        s.setText(statusSub);
        s.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        s.setTextColor(subCol);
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

        final boolean darkTheme = Theme.isCurrentThemeDark();
        final int surfaceCol = Theme.getColor(Theme.key_windowBackgroundWhite);
        final int accentCol = Theme.getColor(Theme.key_featuredStickers_addButton);
        final int bgStart = Theme.blendOver(surfaceCol, Theme.multAlpha(accentCol, darkTheme ? 0.14f : 0.06f));
        final int bgEnd = Theme.blendOver(surfaceCol, Theme.multAlpha(accentCol, darkTheme ? 0.28f : 0.16f));
        final int particleBaseCol = darkTheme ? 0xFFFFFFFF : accentCol;
        final int borderCol = Theme.multAlpha(accentCol, darkTheme ? 0.25f : 0.18f);
        final int labelTextCol = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);

        View canvasCard = new View(ctx) {
            private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint textP = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final RectF rect = new RectF();

            {
                border.setStyle(Paint.Style.STROKE);
                border.setStrokeWidth(Math.max(1f, AndroidUtilities.dp(0.75f)));
                border.setColor(borderCol);
                stroke.setStyle(Paint.Style.STROKE);
                stroke.setStrokeCap(Paint.Cap.ROUND);
                stroke.setStrokeJoin(Paint.Join.ROUND);
                fill.setStyle(Paint.Style.FILL);
                textP.setColor(labelTextCol);
                textP.setTypeface(AndroidUtilities.bold());
                textP.setTextSize(AndroidUtilities.dp(12.5f));
            }

            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(88), MeasureSpec.EXACTLY));
            }

            @Override
            protected void onDraw(Canvas canvas) {
                float w = getWidth();
                float h = getHeight();
                float rad = AndroidUtilities.dp(16);
                rect.set(0, 0, w, h);
                bg.setShader(new LinearGradient(0, 0, w, h, bgStart, bgEnd, Shader.TileMode.CLAMP));
                canvas.drawRoundRect(rect, rad, rad, bg);
                canvas.drawRoundRect(rect, rad, rad, border);

                float[] xs = {0.10f, 0.24f, 0.40f, 0.56f, 0.72f, 0.87f};
                float[] ys = {0.34f, 0.62f, 0.28f, 0.58f, 0.32f, 0.54f};
                float[] rs = {11f, 8f, 14f, 9f, 13f, 10f};
                float[] alphas = {0.82f, 0.52f, 0.94f, 0.60f, 0.88f, 0.72f};
                for (int i = 0; i < xs.length; i++) {
                    float r = AndroidUtilities.dp(rs[i]);
                    int pCol = Theme.multAlpha(particleBaseCol, alphas[i]);
                    stroke.setColor(pCol);
                    stroke.setStrokeWidth(Math.max(2f, r * 0.16f));
                    fill.setColor(pCol);
                    drawShape(canvas, shapeType, w * xs[i], h * ys[i], r, stroke, fill);
                }
                canvas.drawText("Aktif Çizim: " + label, AndroidUtilities.dp(14), h - AndroidUtilities.dp(11), textP);
            }
        };
        outer.addView(canvasCard, LayoutHelper.createFrame(-1, 88));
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
        final int barAccent = spamCount > 0 ? Theme.getColor(Theme.key_text_RedRegular) : Theme.getColor(Theme.key_featuredStickers_addButton);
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
        final String[] names = {"Telegram Teması (Otomatik)", "Okyanus", "Gece Moru", "Zümrüt", "Kızıl Alev", "Kehribar"};
        final int tgAccent = Theme.getColor(Theme.key_featuredStickers_addButton);
        final int[][] grads = {
                {Theme.getColor(Theme.key_actionBarDefault), tgAccent},
                {Theme.getColor(Theme.key_avatar_backgroundBlue), Theme.getColor(Theme.key_avatar_background2Blue)},
                {Theme.getColor(Theme.key_avatar_backgroundViolet), Theme.getColor(Theme.key_avatar_background2Violet)},
                {Theme.getColor(Theme.key_avatar_backgroundGreen), Theme.getColor(Theme.key_avatar_background2Green)},
                {Theme.getColor(Theme.key_avatar_backgroundRed), Theme.getColor(Theme.key_avatar_background2Red)},
                {Theme.getColor(Theme.key_avatar_backgroundOrange), Theme.getColor(Theme.key_avatar_background2Orange)}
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
            ScaleStateListAnimator.apply(orb, 0.12f, 1.5f);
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
                private final Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
                private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                {
                    halo.setColor(Theme.multAlpha(accent, 0.22f));
                    p.setColor(accent);
                }
                @Override
                protected void onDraw(Canvas c) {
                    float cx = getWidth() * 0.5f;
                    float cy = getHeight() * 0.5f;
                    float r = Math.min(cx, cy);
                    c.drawCircle(cx, cy, r, halo);
                    c.drawCircle(cx, cy, r * 0.58f, p);
                }
            };
            top.addView(dot, LayoutHelper.createLinear(12, 12, Gravity.CENTER_VERTICAL, 0, 0, 5, 0));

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
                tile.setForeground(Theme.createRadSelectorDrawable(Theme.getColor(Theme.key_listSelector), 14, 14));
                ScaleStateListAnimator.apply(tile, 0.05f, 1.5f);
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

    public interface OnColorPick {
        void onPick(int colorId);
    }

    /**
     * Drawn 8 / 16 Account Slots visual progress card (Telegram-native card surface, zero emojis).
     */
    public static View createAccountSlotsCard(Context ctx, final int activeCount, final int maxLimit, final boolean hasPlus) {
        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(4), AndroidUtilities.dp(14), AndroidUtilities.dp(8));

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(12), AndroidUtilities.dp(14), AndroidUtilities.dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(16));
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        bg.setStroke(Math.max(1, AndroidUtilities.dp(0.75f)), Theme.getColor(Theme.key_divider));
        card.setBackground(bg);

        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView head = new TextView(ctx);
        head.setText("Hesap Slotu Durumu");
        head.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        head.setTypeface(AndroidUtilities.bold());
        head.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        top.addView(head, LayoutHelper.createLinear(0, -2, 1f));

        final int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        TextView badge = new TextView(ctx);
        badge.setText(activeCount + " / " + maxLimit + (hasPlus ? " · Plus" : " · Normal"));
        badge.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
        badge.setTypeface(AndroidUtilities.bold());
        badge.setTextColor(Theme.isCurrentThemeDark() ? 0xFFFFFFFF : accent);
        badge.setPadding(AndroidUtilities.dp(9), AndroidUtilities.dp(3), AndroidUtilities.dp(9), AndroidUtilities.dp(3));
        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setCornerRadius(AndroidUtilities.dp(10));
        badgeBg.setColor(Theme.multAlpha(accent, Theme.isCurrentThemeDark() ? 0.34f : 0.14f));
        badge.setBackground(badgeBg);
        top.addView(badge);
        card.addView(top, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 10));

        View slotsBar = new View(ctx) {
            private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final RectF r = new RectF();

            @Override
            protected void onMeasure(int wSpec, int hSpec) {
                super.onMeasure(wSpec, MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(12), MeasureSpec.EXACTLY));
            }

            @Override
            protected void onDraw(Canvas canvas) {
                int totalSlots = 16;
                float gap = AndroidUtilities.dp(3);
                float segW = (getWidth() - gap * (totalSlots - 1)) / totalSlots;
                float h = getHeight();
                float rad = AndroidUtilities.dp(4);
                for (int i = 0; i < totalSlots; i++) {
                    float left = i * (segW + gap);
                    r.set(left, 0, left + segW, h);
                    if (i < activeCount) {
                        p.setColor(accent);
                    } else if (i < maxLimit) {
                        p.setColor(Theme.multAlpha(accent, 0.25f));
                    } else {
                        p.setColor(Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText), 0.16f));
                    }
                    canvas.drawRoundRect(r, rad, rad, p);
                }
            }
        };
        card.addView(slotsBar, LayoutHelper.createLinear(-1, 12));
        wrap.addView(card, LayoutHelper.createLinear(-1, -2));
        return wrap;
    }

    /**
     * Drawn 12-color Telegram PeerColor Picker Grid with spring bounce orbs (zero emojis).
     */
    public static View createTelegramColorGrid(Context ctx, final int selectedColorId, final OnColorPick onPick) {
        final int[] paletteColors = {
                0xFFE53935, 0xFFFB8C00, 0xFF8E24AA, 0xFF43A047, 0xFF00ACC1, 0xFF1E88E5,
                0xFFD81B60, 0xFF3949AB, 0xFF00897B, 0xFF7CB342, 0xFFF4511E, 0xFF5E35B1
        };
        final int[] colorIds = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11};

        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(4), AndroidUtilities.dp(14), AndroidUtilities.dp(8));

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(12), AndroidUtilities.dp(12), AndroidUtilities.dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(16));
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        bg.setStroke(Math.max(1, AndroidUtilities.dp(0.75f)), Theme.getColor(Theme.key_divider));
        card.setBackground(bg);

        for (int rowIdx = 0; rowIdx < 2; rowIdx++) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            for (int col = 0; col < 6; col++) {
                final int idx = rowIdx * 6 + col;
                final int c = paletteColors[idx];
                final int cid = colorIds[idx];
                final boolean sel = (cid == selectedColorId);
                View orb = new View(ctx) {
                    private final Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG);
                    private final Paint rp = new Paint(Paint.ANTI_ALIAS_FLAG);
                    private final Paint cp = new Paint(Paint.ANTI_ALIAS_FLAG);
                    {
                        fp.setColor(c);
                        rp.setStyle(Paint.Style.STROKE);
                        rp.setStrokeWidth(AndroidUtilities.dp(2.4f));
                        rp.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
                        cp.setStyle(Paint.Style.STROKE);
                        cp.setStrokeCap(Paint.Cap.ROUND);
                        cp.setStrokeJoin(Paint.Join.ROUND);
                        cp.setStrokeWidth(AndroidUtilities.dp(2.2f));
                        cp.setColor(Color.WHITE);
                    }
                    @Override
                    protected void onDraw(Canvas canvas) {
                        float cx = getWidth() * 0.5f;
                        float cy = getHeight() * 0.5f;
                        float r = Math.min(cx, cy) - AndroidUtilities.dp(5);
                        canvas.drawCircle(cx, cy, r, fp);
                        if (sel) {
                            canvas.drawCircle(cx, cy, r + AndroidUtilities.dp(3), rp);
                            Path chk = new Path();
                            chk.moveTo(cx - r * 0.35f, cy + r * 0.02f);
                            chk.lineTo(cx - r * 0.08f, cy + r * 0.28f);
                            chk.lineTo(cx + r * 0.38f, cy - r * 0.25f);
                            canvas.drawPath(chk, cp);
                        }
                    }
                };
                ScaleStateListAnimator.apply(orb, 0.12f, 1.5f);
                orb.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (onPick != null) onPick.onPick(cid);
                    }
                });
                row.addView(orb, LayoutHelper.createLinear(0, 44, 1f));
            }
            card.addView(row, LayoutHelper.createLinear(-1, 44, 0, 0, rowIdx == 0 ? 0 : 6, 0, 0));
        }

        wrap.addView(card, LayoutHelper.createLinear(-1, -2));
        return wrap;
    }

    /**
     * Live mini profile & reply-bar preview card for Local Premium Studio (zero emojis).
     */
    public static View createLocalProfilePreviewCard(Context ctx, String displayName, int colorIdx, boolean isProfileMode) {
        final int[] paletteColors = {
                0xFFE53935, 0xFFFB8C00, 0xFF8E24AA, 0xFF43A047, 0xFF00ACC1, 0xFF1E88E5,
                0xFFD81B60, 0xFF3949AB, 0xFF00897B, 0xFF7CB342, 0xFFF4511E, 0xFF5E35B1
        };
        int accent = (colorIdx >= 0 && colorIdx < paletteColors.length)
                ? paletteColors[colorIdx]
                : Theme.getColor(Theme.key_featuredStickers_addButton);

        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(4), AndroidUtilities.dp(14), AndroidUtilities.dp(4));

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(12), AndroidUtilities.dp(14), AndroidUtilities.dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(16));
        bg.setColor(Theme.blendOver(Theme.getColor(Theme.key_windowBackgroundWhite), Theme.multAlpha(accent, isProfileMode ? 0.22f : 0.10f)));
        bg.setStroke(Math.max(1, AndroidUtilities.dp(1f)), Theme.multAlpha(accent, 0.35f));
        card.setBackground(bg);

        FrameLayout avatar = new FrameLayout(ctx);
        GradientDrawable avBg = new GradientDrawable();
        avBg.setShape(GradientDrawable.OVAL);
        avBg.setColor(accent);
        avatar.setBackground(avBg);
        TextView initial = new TextView(ctx);
        String letter = (displayName != null && !displayName.trim().isEmpty())
                ? displayName.trim().substring(0, 1).toUpperCase(Locale.ROOT)
                : "S";
        initial.setText(letter);
        initial.setTextColor(Color.WHITE);
        initial.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17f);
        initial.setTypeface(AndroidUtilities.bold());
        avatar.addView(initial, LayoutHelper.createFrame(-2, -2, Gravity.CENTER));
        card.addView(avatar, LayoutHelper.createLinear(42, 42, Gravity.CENTER_VERTICAL, 0, 0, 12, 0));

        LinearLayout info = new LinearLayout(ctx);
        info.setOrientation(LinearLayout.VERTICAL);

        LinearLayout nameRow = new LinearLayout(ctx);
        nameRow.setOrientation(LinearLayout.HORIZONTAL);
        nameRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView nameTv = new TextView(ctx);
        nameTv.setText(displayName != null && !displayName.trim().isEmpty() ? displayName : "TEStgram Kullanıcısı");
        nameTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
        nameTv.setTypeface(AndroidUtilities.bold());
        nameTv.setTextColor(accent);
        nameRow.addView(nameTv);

        ImageView starIv = new ImageView(ctx);
        starIv.setImageDrawable(createIcon(ICON_STAR, accent, 15));
        nameRow.addView(starIv, LayoutHelper.createLinear(15, 15, Gravity.CENTER_VERTICAL, 6, 0, 0, 0));
        info.addView(nameRow);

        TextView sub = new TextView(ctx);
        sub.setText(isProfileMode ? "Canlı Önizleme · Profil Başlık Rengi" : "Canlı Önizleme · Sohbet İsim & Yanıt Şeridi");
        sub.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.2f);
        sub.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        info.addView(sub, LayoutHelper.createLinear(-2, -2, 0, 2, 0, 0));

        card.addView(info, LayoutHelper.createLinear(0, -2, 1f));
        wrap.addView(card, LayoutHelper.createLinear(-1, -2));
        return wrap;
    }

    /**
     * Vertical rounded-column bar chart for Chat Stats top senders (pure Canvas, zero emojis).
     */
    public static View createSenderDistributionChart(Context ctx, final String[] labels, final int[] counts, final int maxCount) {
        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(4), AndroidUtilities.dp(14), AndroidUtilities.dp(8));

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(12), AndroidUtilities.dp(14), AndroidUtilities.dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(16));
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        bg.setStroke(Math.max(1, AndroidUtilities.dp(0.75f)), Theme.getColor(Theme.key_divider));
        card.setBackground(bg);

        TextView head = new TextView(ctx);
        head.setText("En Aktif Yazarlar Dağılım Grafiği");
        head.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        head.setTypeface(AndroidUtilities.bold());
        head.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        card.addView(head, LayoutHelper.createLinear(-2, -2, 0, 0, 0, 10));

        final int[] cols = {
                Theme.getColor(Theme.key_avatar_backgroundBlue),
                Theme.getColor(Theme.key_avatar_backgroundCyan),
                Theme.getColor(Theme.key_avatar_backgroundViolet),
                Theme.getColor(Theme.key_avatar_backgroundGreen),
                Theme.getColor(Theme.key_avatar_backgroundOrange),
                Theme.getColor(Theme.key_avatar_backgroundRed)
        };
        final int n = Math.min(labels.length, Math.min(counts.length, 6));
        final int safeMax = Math.max(1, maxCount);

        View chart = new View(ctx) {
            private final Paint barP = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint trackP = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint txtP = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint valP = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final RectF rf = new RectF();
            {
                trackP.setColor(Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText), 0.12f));
                txtP.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
                txtP.setTextSize(AndroidUtilities.dp(10.5f));
                txtP.setTextAlign(Paint.Align.CENTER);
                valP.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
                valP.setTextSize(AndroidUtilities.dp(11f));
                valP.setTypeface(AndroidUtilities.bold());
                valP.setTextAlign(Paint.Align.CENTER);
            }
            @Override
            protected void onMeasure(int wSpec, int hSpec) {
                super.onMeasure(wSpec, MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(122), MeasureSpec.EXACTLY));
            }
            @Override
            protected void onDraw(Canvas canvas) {
                if (n <= 0) return;
                float w = getWidth();
                float slotW = w / n;
                float barW = Math.min(AndroidUtilities.dp(28), slotW * 0.52f);
                float topY = AndroidUtilities.dp(18);
                float botY = getHeight() - AndroidUtilities.dp(22);
                float maxH = Math.max(AndroidUtilities.dp(16), botY - topY);
                float rad = AndroidUtilities.dp(7);

                for (int i = 0; i < n; i++) {
                    float cx = slotW * i + slotW * 0.5f;
                    rf.set(cx - barW * 0.5f, topY, cx + barW * 0.5f, botY);
                    canvas.drawRoundRect(rf, rad, rad, trackP);

                    float frac = Math.max(0.12f, (float) counts[i] / (float) safeMax);
                    float bh = maxH * frac;
                    barP.setColor(cols[i % cols.length]);
                    rf.set(cx - barW * 0.5f, botY - bh, cx + barW * 0.5f, botY);
                    canvas.drawRoundRect(rf, rad, rad, barP);

                    canvas.drawText(String.valueOf(counts[i]), cx, botY - bh - AndroidUtilities.dp(5), valP);
                    String lbl = labels[i] != null ? labels[i] : "";
                    if (lbl.length() > 7) lbl = lbl.substring(0, 6) + "…";
                    canvas.drawText(lbl, cx, getHeight() - AndroidUtilities.dp(5), txtP);
                }
            }
        };
        card.addView(chart, LayoutHelper.createLinear(-1, 122));
        wrap.addView(card, LayoutHelper.createLinear(-1, -2));
        return wrap;
    }
}
