package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.core.graphics.ColorUtils;
import java.util.ArrayList;
import java.util.Random;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import ni.shikatu.re_extera.utils.SettingsRegistryHelper;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * Full Interactive Stage, Wardrobe (12 Accessories), 16-Mood Emotion, Dual-Partner
 * and 8-Season Weather Studio for TEStgram AI Companions (13.2.2.42).
 * Zero raw Unicode emojis and 100% Telegram Theme.key_* integration.
 */
public class CompanionStudioFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 1;
    private static final int ID_LIVE_STAGE = 2;
    private static final int ID_MODE = 3;
    private static final int ID_SECONDARY_PONY = 4;
    private static final int ID_SEASON_WEATHER = 5;
    private static final int ID_WARDROBE = 6;
    private static final int ID_MOOD = 7;
    private static final int ID_REACTION_STYLE = 8;
    private static final int ID_SCALE_PRESET = 9;
    private static final int ID_PERF_PROFILE = 10;
    private static final int ID_OPACITY_PRESET = 11;
    private static final int ID_NICKNAME = 12;
    private static final int ID_SPEECH_BUBBLES = 13;
    private static final int ID_TOUCH_WAVE = 14;
    private static final int ID_LOW_BATTERY_PAUSE = 15;
    private static final int ID_RESET_POSITIONS = 16;
    private static final int ID_BEST_FRIEND_SUMMARY = 17;
    private static final int ID_PONY_BASE = 100;

    private static final String[] MODE_LABELS = {
            "Kardan Adam + Midilli Arkadaşı (Birlikte)",
            "Sadece Kardan Adam",
            "Sadece Midilli Arkadaşı",
            "Kapalı (Arkadaş Gösterme)",
            "İkili Midilli Arkadaşı (2 Karakter Birlikte)"
    };

    private static final String[] SCALE_LABELS = {
            "Küçük ve Kibar (%78)",
            "Normal Boyut (%100)",
            "Büyük ve Belirgin (%122)"
    };

    private static final String[] PERF_LABELS = {
            "Tasarruf / Redmi 9A (Düşük RAM & 32-bit Dostu)",
            "Dengeli (Standart Akıcı)",
            "Ultra 120Hz (Tam Parçacık Yoğunluğu)"
    };

    private static final String[] OPACITY_LABELS = {
            "%42 Hafif ve Saydam",
            "%68 Dengeli Görünüm",
            "%88 Net ve Canlı (Önerilen)",
            "%100 Tam Parlaklık"
    };

    @Override
    public String getTitle() {
        return "Canlı Arkadaş, Gardırop ve Mevsim Stüdyosu";
    }

    @Override
    public void onResume() {
        super.onResume();
        reloadList();
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
        int activeId = Settings.getActivePonyId();
        PonyCompanionData.PonyProfile active = PonyCompanionData.getProfile(activeId);
        int mode = Settings.getCompanionMode();
        int season = Settings.getSceneSeason();
        int acc = Settings.getPonyAccessory(activeId);
        int mood = Settings.getCompanionMoodMode();
        int style = Settings.getCompanionReactionStyle();

        String[] modeBadges = {"KARDAN+MİDİLLİ", "KARDAN ADAM", "TEK MİDİLLİ", "KAPALI", "İKİLİ DOST"};
        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_STAR,
                    "Canlı Sohbet Arkadaşları & 8 Mevsim",
                    "Aktif: " + active.name + " · Sv." + PonyCompanionData.getBondLevel(activeId)
                            + " · " + SeasonWeatherEngine.SEASON_BADGES[season],
                    modeBadges[Math.max(0, Math.min(4, mode))],
                    0,
                    0
            )).setTransparent(true));

            // Interactive 164dp Live Stage Preview right inside the Studio!
            items.add(UItem.asCustom(ID_LIVE_STAGE, buildLiveStagePreviewCard(ctx)).setTransparent(true));
        }
        items.add(UItem.asShadow("Yukarıdaki canlı sahneye dokunarak seçtiğin karakterin yürüyüşünü, aksesuarını, duygu tepkisini ve mevsim yağışını anında test edebilirsin. Sohbet içinde karaktere çift dokununca imza hareketini yapar, basılı tutunca hızlı gardırop/mevsim menüsü açılır."));

        items.add(UItem.asHeader("Sahne, Atmosfer ve İkili Dost"));
        UItem modeItem = UItem.asButton(ID_MODE, R.drawable.msg_contacts, "Karakter Gösterim Modu",
                MODE_LABELS[Math.max(0, Math.min(4, mode))]);
        SettingsRegistryHelper.addLinkAliasForOption("companions", this, modeItem);
        items.add(modeItem);

        if (mode == 4) {
            PonyCompanionData.PonyProfile sec = PonyCompanionData.getProfile(Settings.getSecondaryPonyId());
            items.add(UItem.asButton(ID_SECONDARY_PONY, R.drawable.msg_fave, "İkinci Midilli Arkadaşı",
                    sec.name + " (" + sec.title + ")"));
        }

        items.add(UItem.asButton(ID_SEASON_WEATHER, R.drawable.msg_theme, "8 Mevsim ve Hava Sahnesi",
                SeasonWeatherEngine.SEASON_NAMES[season]));
        items.add(UItem.asButton(ID_WARDROBE, R.drawable.msg_photos, "Gardırop ve Aksesuar (12 Seçenek)",
                CompanionWardrobe.ACCESSORY_NAMES[acc]));
        items.add(UItem.asButton(ID_MOOD, R.drawable.input_smile, "Karakter Ruh Hâli (16 Duygu)",
                CompanionWardrobe.MOOD_NAMES[mood]));
        items.add(UItem.asButton(ID_REACTION_STYLE, R.drawable.msg_notifications, "Tepki ve Balon Stili",
                CompanionWardrobe.REACTION_STYLE_NAMES[style]));
        items.add(UItem.asShadow());

        items.add(UItem.asHeader("Kişiselleştirme ve Performans"));
        String nick = Settings.getCompanionUserNickname();
        items.add(UItem.asButton(ID_NICKNAME, R.drawable.msg_edit, "Sana Hitap Şekli (Takma Ad)",
                (nick == null || nick.isEmpty()) ? "Belirtilmedi" : nick));
        items.add(UItem.asButton(ID_SCALE_PRESET, R.drawable.msg_zoomin, "Karakter Boyutu",
                SCALE_LABELS[Settings.getCompanionScalePreset()]));
        items.add(UItem.asButton(ID_PERF_PROFILE, R.drawable.msg_speed, "Performans Profili",
                PERF_LABELS[Settings.getScenePerfProfile()]));
        items.add(UItem.asButton(ID_OPACITY_PRESET, R.drawable.msg_stats, "Atmosfer Parçacık Görünürlüğü",
                OPACITY_LABELS[Settings.getSceneOpacityPreset()]));
        items.add(UItem.asCheck(ID_SPEECH_BUBBLES, "Akıllı Mini Konuşma Balonları").setChecked(Settings.getCompanionSpeechBubbles()));
        items.add(UItem.asCheck(ID_TOUCH_WAVE, "Dokunmatik Hava Dalgası (Parçacık İtme)").setChecked(Settings.getSceneTouchWave()));
        items.add(UItem.asCheck(ID_LOW_BATTERY_PAUSE, "Düşük Pilde (%15 Altı) Otomatik Uyku").setChecked(Settings.getSceneLowBatteryPause()));
        items.add(UItem.asButton(ID_RESET_POSITIONS, R.drawable.msg_reset, "Karakter Konumlarını Sıfırla"));
        PonyCompanionData.PonyProfile best = findBestFriend();
        items.add(UItem.asButton(ID_BEST_FRIEND_SUMMARY, R.drawable.msg_fave, "En Yakın Dost Özeti",
                best.name + " · Sv." + PonyCompanionData.getBondLevel(best.id)));
        items.add(UItem.asShadow());

        items.add(UItem.asHeader("6 Özgün Rol Arkadaşı (Seçmek İçin Dokun)"));
        if (ctx != null) {
            PonyCompanionData.PonyProfile[] all = PonyCompanionData.getAllProfiles();
            for (int i = 0; i < all.length; i++) {
                items.add(UItem.asCustom(ID_PONY_BASE + i, buildPonyCard(ctx, all[i], all[i].id == activeId)).setTransparent(true));
            }
        }
        items.add(UItem.asShadow("Kış karı, kiraz çiçeği ve sonbahar yapraklarını parmağınla küreyebilir; kayan yıldızlara dokunup +5 XP dilek tutabilir; telefonu hafifçe sallayarak karakterlerin üstündeki kar ve yaprakları silkeleyebilirsin."));
    }

    /**
     * 164dp tall Live Interactive Animated Stage Preview inside the Studio!
     */
    private View buildLiveStagePreviewCard(Context ctx) {
        LinearLayout outer = new LinearLayout(ctx);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(4), AndroidUtilities.dp(12), AndroidUtilities.dp(4));

        final PonyCompanionRenderer renderer = new PonyCompanionRenderer();
        final SeasonWeatherEngine stageWeather = new SeasonWeatherEngine();
        final Random stageRng = new Random();
        final int pool = 32;
        final float[] px = new float[pool];
        final float[] py = new float[pool];
        final float[] pSize = new float[pool];
        final float[] pSpeed = new float[pool];
        final float[] pPhase = new float[pool];
        final float[] pAlpha = new float[pool];
        final float[] pDepth = new float[pool];
        final boolean[] seeded = {false};
        final float[] hopOffset = {0f};
        final float[] hopVel = {0f};
        final String[] liveLine = {null};
        final float[] liveLineLife = {0f};
        final long[] prevMs = {SystemClock.uptimeMillis()};

        View stage = new View(ctx) {
            private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint bmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            private final RectF cardRect = new RectF();
            private final RectF pillRect = new RectF();
            private LinearGradient cachedStageGrad;
            private int cachedH = -1;
            private boolean cachedDark = false;

            {
                borderPaint.setStyle(Paint.Style.STROKE);
                textPaint.setTypeface(AndroidUtilities.bold());
            }

            @Override
            public boolean onTouchEvent(MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    hopVel[0] = -AndroidUtilities.dp(155);
                    PonyCompanionData.PonyProfile p = PonyCompanionData.getProfile(Settings.getActivePonyId());
                    liveLine[0] = PonyCompanionData.pickContextualLine(p, "signature");
                    liveLineLife[0] = 2.8f;
                    stageWeather.triggerTouchAirWave(event.getX(), event.getY());
                    invalidate();
                    return true;
                }
                return super.onTouchEvent(event);
            }

            @Override
            protected void onDraw(Canvas canvas) {
                int w = getWidth();
                int h = getHeight();
                if (w <= 0 || h <= 0) return;

                if (!seeded[0]) {
                    for (int i = 0; i < pool; i++) {
                        pDepth[i] = 0.6f + stageRng.nextFloat() * 0.65f;
                        px[i] = stageRng.nextFloat() * w;
                        py[i] = stageRng.nextFloat() * h;
                        pSize[i] = AndroidUtilities.dpf2(2.2f + stageRng.nextFloat() * 2.2f) * pDepth[i];
                        pSpeed[i] = AndroidUtilities.dpf2(28f + stageRng.nextFloat() * 26f) * pDepth[i];
                        pPhase[i] = stageRng.nextFloat() * 6.28f;
                        pAlpha[i] = 0.45f + stageRng.nextFloat() * 0.45f;
                    }
                    seeded[0] = true;
                }

                long now = SystemClock.uptimeMillis();
                float dt = Math.min(0.05f, Math.max(0.005f, (now - prevMs[0]) / 1000f));
                prevMs[0] = now;
                float t = (now % 1000000L) / 1000f;

                if (Math.abs(hopOffset[0]) > 0.2f || Math.abs(hopVel[0]) > 0.2f) {
                    hopOffset[0] += hopVel[0] * dt;
                    hopVel[0] += AndroidUtilities.dp(540) * dt;
                    if (hopOffset[0] > 0f) {
                        hopOffset[0] = 0f;
                        hopVel[0] = 0f;
                    }
                }
                if (liveLineLife[0] > 0f) {
                    liveLineLife[0] = Math.max(0f, liveLineLife[0] - dt);
                }

                boolean isDark = Theme.isCurrentThemeDark();
                if (cachedStageGrad == null || cachedH != h || cachedDark != isDark) {
                    cachedH = h;
                    cachedDark = isDark;
                    int topCol = isDark ? Color.rgb(22, 30, 48) : ColorUtils.blendARGB(Theme.getColor(Theme.key_windowBackgroundWhite), Color.rgb(206, 230, 255), 0.36f);
                    int botCol = isDark ? Color.rgb(32, 44, 68) : Theme.getColor(Theme.key_windowBackgroundWhite);
                    cachedStageGrad = new LinearGradient(0f, 0f, 0f, h, topCol, botCol, Shader.TileMode.CLAMP);
                }

                float rad = AndroidUtilities.dpf2(18f);
                cardRect.set(0, 0, w, h);
                bgPaint.setShader(cachedStageGrad);
                canvas.drawRoundRect(cardRect, rad, rad, bgPaint);
                bgPaint.setShader(null);

                // Ground composer ledge bar inside preview
                float groundY = h - AndroidUtilities.dpf2(26f);
                bgPaint.setColor(Theme.multAlpha(Theme.getColor(Theme.key_divider), 0.45f));
                canvas.drawRect(AndroidUtilities.dp(14), groundY, w - AndroidUtilities.dp(14), groundY + AndroidUtilities.dpf2(2f), bgPaint);

                // Live 8-Season Weather preview
                int effSeason = SeasonWeatherEngine.resolveEffectiveSeason(Settings.getSceneSeason());
                if (effSeason > 0) {
                    stageWeather.updateAndDrawSeasonParticles(
                            canvas, effSeason, dt, t, w, h, AndroidUtilities.dp(4),
                            AndroidUtilities.dp(14), w - AndroidUtilities.dp(14), groundY,
                            stageWeather.computeTurbulenceWind(dt, effSeason), 1.0f, 0.2f,
                            px, py, pSize, pSpeed, pPhase, pAlpha, pDepth, pool,
                            null, null, null, null, 0, null
                    );
                }

                int mode = Settings.getCompanionMode();
                int activeId = Settings.getActivePonyId();
                PonyCompanionData.PonyProfile p = PonyCompanionData.getProfile(activeId);
                int mood = Settings.getCompanionMoodMode();
                int showMood = mood > 0 ? mood : CompanionWardrobe.MOOD_CHEERFUL;
                int acc = Settings.getPonyAccessory(activeId);
                float walkX = (float) Math.sin(t * 0.95f) * (w * 0.16f);
                float facing = Math.cos(t * 0.95f) >= 0 ? 1f : -1f;

                // Secondary partner or Snowman on stage
                if (mode == 4) {
                    int secId = Settings.getSecondaryPonyId();
                    PonyCompanionData.PonyProfile sec = PonyCompanionData.getProfile(secId);
                    renderer.drawPony(canvas, sec, w * 0.72f - walkX * 0.5f, groundY, 0.84f, -facing,
                            t + 1.4f, t * 5.2f, 0.55f, sec.hasWings ? (float) Math.sin(t * 9f) * 22f : 0f,
                            0f, 0f, 0f, 0.6f, false, false, false,
                            Settings.getPonyAccessory(secId), showMood, 0.75f, false);
                } else if (mode == 0 || mode == 1) {
                    Bitmap snowBmp = CompanionSprites.getSnowmanBitmap(getContext());
                    if (snowBmp != null && !snowBmp.isRecycled()) {
                        float sz = AndroidUtilities.dpf2(76f);
                        float sx = (mode == 1) ? w * 0.5f : w * 0.76f;
                        canvas.save();
                        canvas.translate(sx, groundY + hopOffset[0] * 0.5f);
                        pillRect.set(-sz * 0.5f, -sz * 0.96f, sz * 0.5f, sz * 0.04f);
                        canvas.drawBitmap(snowBmp, null, pillRect, bmpPaint);
                        renderer.getWardrobe().drawSnowmanAccessory(canvas, sz, Settings.getCompanionAccessory(), t);
                        canvas.restore();
                    }
                }

                // Primary Pony on stage
                if (mode == 0 || mode == 2 || mode == 4 || mode == 3) {
                    float baseCx = (mode == 0 || mode == 4) ? w * 0.34f : w * 0.5f;
                    float blink = ((t % 3.6f) < 0.14f) ? 1f : 0f;
                    renderer.drawPony(canvas, p, baseCx + walkX * 0.65f, groundY + hopOffset[0],
                            mode == 3 ? 0.76f : 0.90f, facing, t, t * 6.0f, 0.68f,
                            p.hasWings ? (float) Math.sin(t * 10f) * 24f : 0f,
                            0f, blink, 0f, 0.85f, false, false, false,
                            acc, showMood, 0.90f, liveLineLife[0] > 0.05f);
                    if (liveLineLife[0] > 0.05f && liveLine[0] != null) {
                        renderer.drawSpeechBubble(canvas, liveLine[0], baseCx + walkX * 0.65f,
                                groundY + hopOffset[0] - AndroidUtilities.dp(62), w);
                    }
                }

                // Top-left & Top-right status pills
                String badgeText = mode == 3 ? "ÖNİZLEME (ŞU AN KAPALI) · DOKUN TEST ET" : "CANLI SAHNE · DOKUN TEST ET";
                textPaint.setTextSize(AndroidUtilities.dpf2(9.5f));
                float tw = textPaint.measureText(badgeText);
                float pw = tw + AndroidUtilities.dp(16);
                float ph = AndroidUtilities.dp(20);
                pillRect.set(AndroidUtilities.dp(10), AndroidUtilities.dp(10), AndroidUtilities.dp(10) + pw, AndroidUtilities.dp(10) + ph);
                bgPaint.setColor(Theme.multAlpha(Theme.getColor(Theme.key_featuredStickers_addButton), 0.18f));
                canvas.drawRoundRect(pillRect, ph * 0.5f, ph * 0.5f, bgPaint);
                textPaint.setColor(isDark ? Color.WHITE : Theme.getColor(Theme.key_featuredStickers_addButton));
                Paint.FontMetrics fm = textPaint.getFontMetrics();
                canvas.drawText(badgeText, pillRect.left + AndroidUtilities.dp(8),
                        pillRect.centerY() - (fm.ascent + fm.descent) * 0.5f, textPaint);

                borderPaint.setColor(Theme.getColor(Theme.key_divider));
                borderPaint.setStrokeWidth(Math.max(1f, AndroidUtilities.dpf2(0.9f)));
                canvas.drawRoundRect(cardRect, rad, rad, borderPaint);

                if (getWindowVisibility() == View.VISIBLE) {
                    postInvalidateOnAnimation();
                }
            }
        };

        outer.addView(stage, LayoutHelper.createLinear(-1, 164));
        return outer;
    }

    private View buildPonyCard(Context ctx, final PonyCompanionData.PonyProfile p, final boolean selected) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(14), AndroidUtilities.dp(10));

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(16));
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        if (selected) {
            bg.setStroke(AndroidUtilities.dp(1.8f), Theme.getColor(Theme.key_featuredStickers_addButton));
        } else {
            bg.setStroke(Math.max(1, AndroidUtilities.dp(0.8f)), Theme.getColor(Theme.key_divider));
        }
        card.setBackground(bg);

        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(4), AndroidUtilities.dp(12), AndroidUtilities.dp(4));

        final PonyCompanionRenderer renderer = new PonyCompanionRenderer();
        final long startMs = System.currentTimeMillis();
        View avatar = new View(ctx) {
            @Override
            protected void onDraw(Canvas canvas) {
                float t = (System.currentTimeMillis() - startMs) / 1000.0f + p.id * 0.9f;
                float flap = p.hasWings ? (float) Math.sin(t * 5.2f) * 18f : 0f;
                int acc = Settings.getPonyAccessory(p.id);
                renderer.drawPony(canvas, p, getWidth() * 0.5f, getHeight() * 0.90f, 0.86f, 1f, t,
                        t * 2.6f, 0.32f, flap, 0f, 0f, 0f, selected ? 0.9f : 0.3f, false, false, false,
                        acc, 0, 0f, false);
                if (getWindowVisibility() == View.VISIBLE) {
                    postInvalidateOnAnimation();
                }
            }
        };
        card.addView(avatar, LayoutHelper.createLinear(64, 64, 0, 0, 0, 12, 0));

        LinearLayout info = new LinearLayout(ctx);
        info.setOrientation(LinearLayout.VERTICAL);

        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView nameTv = new TextView(ctx);
        nameTv.setText(p.name);
        nameTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
        nameTv.setTypeface(AndroidUtilities.bold());
        nameTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        top.addView(nameTv, LayoutHelper.createLinear(0, -2, 1f));

        if (selected) {
            TextView pill = new TextView(ctx);
            pill.setText("SEÇİLİ");
            pill.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 9.5f);
            pill.setTypeface(AndroidUtilities.bold());
            pill.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
            pill.setPadding(AndroidUtilities.dp(8), AndroidUtilities.dp(2.5f), AndroidUtilities.dp(8), AndroidUtilities.dp(2.5f));
            GradientDrawable pbg = new GradientDrawable();
            pbg.setCornerRadius(AndroidUtilities.dp(8));
            pbg.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
            pill.setBackground(pbg);
            top.addView(pill, LayoutHelper.createLinear(-2, -2));
        }
        info.addView(top, LayoutHelper.createLinear(-1, -2));

        TextView roleTv = new TextView(ctx);
        roleTv.setText(p.title + " · " + p.species);
        roleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
        roleTv.setTypeface(AndroidUtilities.bold());
        roleTv.setTextColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        info.addView(roleTv, LayoutHelper.createLinear(-1, -2, 0, 0, 1, 0, 0));

        TextView descTv = new TextView(ctx);
        descTv.setText(p.roleSummary);
        descTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.2f);
        descTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        info.addView(descTv, LayoutHelper.createLinear(-1, -2, 0, 0, 3, 0, 4));

        int lvl = PonyCompanionData.getBondLevel(p.id);
        int pct = PonyCompanionData.getBondProgressInLevel(p.id);
        ProgressBar pb = new ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100);
        pb.setProgress(pct);
        int barColor = Theme.getColor(Theme.key_featuredStickers_addButton);
        pb.setProgressTintList(ColorStateList.valueOf(barColor));
        pb.setProgressBackgroundTintList(ColorStateList.valueOf(Theme.multAlpha(barColor, 0.20f)));
        info.addView(pb, LayoutHelper.createLinear(-1, 5));

        TextView bondTv = new TextView(ctx);
        bondTv.setText("Seviye " + lvl + "/10 · " + PonyCompanionData.getBondPerkStatus(p.id));
        bondTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10f);
        bondTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        info.addView(bondTv, LayoutHelper.createLinear(-1, -2, 0, 0, 2, 0, 0));

        TextView previewBtn = new TextView(ctx);
        previewBtn.setText("Tanış ve Özel Aksesuar Giydir");
        previewBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f);
        previewBtn.setTypeface(AndroidUtilities.bold());
        previewBtn.setTextColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        previewBtn.setPadding(0, AndroidUtilities.dp(4), 0, 0);
        previewBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSinglePonyWardrobeSheet(p);
            }
        });
        info.addView(previewBtn, LayoutHelper.createLinear(-2, -2, 0, 0, 2, 0, 0));

        card.addView(info, LayoutHelper.createLinear(0, -2, 1f));
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Settings.setActivePonyId(p.id);
                if (Settings.getCompanionMode() == 1 || Settings.getCompanionMode() == 3) {
                    Settings.setCompanionMode(2);
                }
                reloadList();
                BulletinFactory.of(CompanionStudioFragment.this).createSimpleBulletin(
                        R.drawable.msg_fave,
                        p.name + " (" + p.title + ") sohbete hazır!"
                ).show();
            }
        });
        wrap.addView(card, LayoutHelper.createLinear(-1, -2));
        return wrap;
    }

    private void showSinglePonyWardrobeSheet(final PonyCompanionData.PonyProfile p) {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        Settings.addPonyBondXp(p.id, 2);
        int[] icons = new int[CompanionWardrobe.ACCESSORY_NAMES.length];
        for (int i = 0; i < icons.length; i++) icons[i] = i == 0 ? R.drawable.msg_clear : R.drawable.msg_fave;
        BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
        b.setTitle(p.name + " · Özel Gardırop Seç", true);
        b.setItems(CompanionWardrobe.ACCESSORY_NAMES, icons, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                Settings.setPonyAccessory(p.id, which);
                reloadList();
                BulletinFactory.of(CompanionStudioFragment.this).createSimpleBulletin(
                        R.drawable.msg_fave,
                        p.name + ": " + CompanionWardrobe.ACCESSORY_NAMES[which]
                ).show();
            }
        });
        showDialog(b.create());
    }

    private void showNicknameSheet() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        BottomSheet.Builder builder = new BottomSheet.Builder(ctx, true, getResourceProvider());
        final BottomSheet[] ref = new BottomSheet[1];

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(18));

        TextView title = new TextView(ctx);
        title.setText("Arkadaşın Sana Nasıl Hitap Etsin?");
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16.5f);
        title.setTypeface(AndroidUtilities.bold());
        title.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        root.addView(title, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 4));

        TextView sub = new TextView(ctx);
        sub.setText("Günaydın, iyi akşamlar ve motivasyon mesajlarında kullanılacak isteğe bağlı takma ad (yalnızca cihazında saklanır).");
        sub.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        sub.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        root.addView(sub, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 10));

        final EditText et = new EditText(ctx);
        et.setText(Settings.getCompanionUserNickname());
        et.setHint("Örn: Kaptan, Dostum veya Adın...");
        et.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        et.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        et.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        et.setSingleLine(true);
        et.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(10));
        GradientDrawable ibg = new GradientDrawable();
        ibg.setCornerRadius(AndroidUtilities.dp(12));
        ibg.setStroke(Math.max(1, AndroidUtilities.dp(1)), Theme.getColor(Theme.key_divider));
        ibg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        et.setBackground(ibg);
        root.addView(et, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 12));

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);

        TextView clearBtn = new TextView(ctx);
        clearBtn.setText("Temizle");
        clearBtn.setGravity(Gravity.CENTER);
        clearBtn.setTypeface(AndroidUtilities.bold());
        clearBtn.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        clearBtn.setBackground(Theme.createRadSelectorDrawable(Theme.getColor(Theme.key_listSelector), 12, 12));
        clearBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Settings.setCompanionUserNickname("");
                if (ref[0] != null) ref[0].dismiss();
                reloadList();
            }
        });
        row.addView(clearBtn, LayoutHelper.createLinear(0, 44, 1f, 0, 0, 6, 0));

        TextView saveBtn = new TextView(ctx);
        saveBtn.setText("Kaydet");
        saveBtn.setGravity(Gravity.CENTER);
        saveBtn.setTypeface(AndroidUtilities.bold());
        saveBtn.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
        GradientDrawable sbg = new GradientDrawable();
        sbg.setCornerRadius(AndroidUtilities.dp(12));
        sbg.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        saveBtn.setBackground(sbg);
        saveBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String nick = et.getText().toString().trim();
                if (nick.length() > 24) nick = nick.substring(0, 24);
                Settings.setCompanionUserNickname(nick);
                if (ref[0] != null) ref[0].dismiss();
                reloadList();
            }
        });
        row.addView(saveBtn, LayoutHelper.createLinear(0, 44, 1f, 6, 0, 0, 0));

        root.addView(row, LayoutHelper.createLinear(-1, -2));
        builder.setCustomView(root);
        ref[0] = builder.create();
        showDialog(ref[0]);
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        Context ctx = getParentActivity();
        if (ctx == null) return;

        if (item.id == ID_MODE) {
            int[] icons = {R.drawable.msg_fave, R.drawable.msg_theme, R.drawable.msg_fave, R.drawable.msg_clear, R.drawable.msg_contacts};
            BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
            b.setTitle("Sohbet Arkadaşı Gösterim Modu", true);
            b.setItems(MODE_LABELS, icons, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    Settings.setCompanionMode(which);
                    reloadList();
                }
            });
            showDialog(b.create());
        } else if (item.id == ID_SECONDARY_PONY) {
            final PonyCompanionData.PonyProfile[] all = PonyCompanionData.getAllProfiles();
            CharSequence[] names = new CharSequence[all.length];
            int[] icons = new int[all.length];
            for (int i = 0; i < all.length; i++) {
                names[i] = all[i].name + " — " + all[i].title;
                icons[i] = R.drawable.msg_contacts;
            }
            BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
            b.setTitle("İkinci Midilli Arkadaşını Seç", true);
            b.setItems(names, icons, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    if (which == Settings.getActivePonyId()) {
                        Settings.setActivePonyId((which + 1) % all.length);
                    }
                    Settings.setSecondaryPonyId(which);
                    reloadList();
                }
            });
            showDialog(b.create());
        } else if (item.id == ID_SEASON_WEATHER) {
            int[] icons = new int[SeasonWeatherEngine.SEASON_NAMES.length];
            for (int i = 0; i < icons.length; i++) icons[i] = i == 0 ? R.drawable.msg_clear : R.drawable.msg_theme;
            BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
            b.setTitle("8 Mevsim ve Hava Sahnesi", true);
            b.setItems(SeasonWeatherEngine.SEASON_NAMES, icons, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    Settings.setSceneSeason(which);
                    reloadList();
                }
            });
            showDialog(b.create());
        } else if (item.id == ID_WARDROBE) {
            int[] icons = new int[CompanionWardrobe.ACCESSORY_NAMES.length];
            for (int i = 0; i < icons.length; i++) icons[i] = i == 0 ? R.drawable.msg_clear : R.drawable.msg_fave;
            BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
            b.setTitle("Gardırop — 12 Aksesuar", true);
            b.setItems(CompanionWardrobe.ACCESSORY_NAMES, icons, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    Settings.setCompanionAccessory(which);
                    Settings.setPonyAccessory(Settings.getActivePonyId(), which);
                    reloadList();
                }
            });
            showDialog(b.create());
        } else if (item.id == ID_MOOD) {
            int[] icons = new int[CompanionWardrobe.MOOD_NAMES.length];
            for (int i = 0; i < icons.length; i++) icons[i] = i == 0 ? R.drawable.msg_speed : R.drawable.input_smile;
            BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
            b.setTitle("Karakter Ruh Hâli (16 Duygu)", true);
            b.setItems(CompanionWardrobe.MOOD_NAMES, icons, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    Settings.setCompanionMoodMode(which);
                    reloadList();
                }
            });
            showDialog(b.create());
        } else if (item.id == ID_REACTION_STYLE) {
            int[] icons = {R.drawable.msg_fave, R.drawable.input_smile, R.drawable.msg_info, R.drawable.msg_notifications};
            BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
            b.setTitle("Tepki ve Balon Sunum Stili", true);
            b.setItems(CompanionWardrobe.REACTION_STYLE_NAMES, icons, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    Settings.setCompanionReactionStyle(which);
                    reloadList();
                }
            });
            showDialog(b.create());
        } else if (item.id == ID_SCALE_PRESET) {
            int[] icons = {R.drawable.msg_zoomout, R.drawable.msg_theme, R.drawable.msg_zoomin};
            BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
            b.setTitle("Karakter Boyutu", true);
            b.setItems(SCALE_LABELS, icons, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    Settings.setCompanionScalePreset(which);
                    reloadList();
                }
            });
            showDialog(b.create());
        } else if (item.id == ID_PERF_PROFILE) {
            int[] icons = {R.drawable.msg_speed, R.drawable.msg_speed, R.drawable.msg_speed};
            BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
            b.setTitle("Sahne Performans Profili", true);
            b.setItems(PERF_LABELS, icons, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    Settings.setScenePerfProfile(which);
                    reloadList();
                }
            });
            showDialog(b.create());
        } else if (item.id == ID_OPACITY_PRESET) {
            int[] icons = {R.drawable.msg_stats, R.drawable.msg_stats, R.drawable.msg_stats, R.drawable.msg_stats};
            BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
            b.setTitle("Atmosfer Parçacık Görünürlüğü", true);
            b.setItems(OPACITY_LABELS, icons, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    Settings.setSceneOpacityPreset(which);
                    reloadList();
                }
            });
            showDialog(b.create());
        } else if (item.id == ID_NICKNAME) {
            showNicknameSheet();
        } else if (item.id == ID_SPEECH_BUBBLES) {
            Settings.setCompanionSpeechBubbles(!Settings.getCompanionSpeechBubbles());
            reloadList();
        } else if (item.id == ID_TOUCH_WAVE) {
            Settings.setSceneTouchWave(!Settings.getSceneTouchWave());
            reloadList();
        } else if (item.id == ID_LOW_BATTERY_PAUSE) {
            Settings.setSceneLowBatteryPause(!Settings.getSceneLowBatteryPause());
            reloadList();
        } else if (item.id == ID_RESET_POSITIONS) {
            Settings.setSnowmanPos(-1f, -1f);
            Settings.setPonyPos(-1f, -1f);
            Settings.setSecondaryPonyPos(-1f, -1f);
            BulletinFactory.of(this).createSimpleBulletin(R.drawable.msg_reset, "Tüm karakter konumları sıfırlandı").show();
        } else if (item.id == ID_BEST_FRIEND_SUMMARY) {
            PonyCompanionData.PonyProfile best = findBestFriend();
            int totalXp = 0;
            PonyCompanionData.PonyProfile[] all = PonyCompanionData.getAllProfiles();
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < all.length; i++) {
                int xp = Settings.getPonyBondXp(all[i].id);
                totalXp += xp;
                sb.append("• ").append(all[i].name)
                        .append(": Seviye ").append(PonyCompanionData.getBondLevel(all[i].id))
                        .append(" (").append(xp).append(" XP)\n");
            }
            String msg = "En Yakın Dost: " + best.name + " (" + best.title + ")\n"
                    + "Durum: " + PonyCompanionData.getBondPerkStatus(best.id) + "\n"
                    + "Toplam Arkadaşlık Puanı: " + totalXp + " XP\n\n"
                    + sb.toString().trim();
            new AlertDialog.Builder(ctx)
                    .setTitle("En Yakın Dost Özeti")
                    .setMessage(msg)
                    .setPositiveButton("Tamam", null)
                    .show();
        }
    }

    private PonyCompanionData.PonyProfile findBestFriend() {
        PonyCompanionData.PonyProfile[] all = PonyCompanionData.getAllProfiles();
        PonyCompanionData.PonyProfile best = all[0];
        int maxXp = -1;
        for (int i = 0; i < all.length; i++) {
            int xp = Settings.getPonyBondXp(all[i].id);
            if (xp > maxXp) {
                maxXp = xp;
                best = all[i];
            }
        }
        return best;
    }

    private void reloadList() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }
}
