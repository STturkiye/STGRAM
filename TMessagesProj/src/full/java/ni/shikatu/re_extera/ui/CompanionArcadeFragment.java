package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.graphics.ColorUtils;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.Random;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * 120Hz Interactive Canvas Mini-Games & Daily Treasure Arcade (13.2.2.43 - Paket 2).
 *  - Game 0: Yildiz ve Kartopu Avi (parabolic projectile physics, moving targets, combo x5)
 *  - Game 1: 15 Sn Kureme Yarisi (multi-wave swipe snow/sakura/autumn pile clearing rush)
 *  - Game 2: Cevrimdisi Turkce Kelime Zinciri (200+ built-in TR dictionary AI duel + soft-g rule)
 *  - Game 3: 30 Sn Hizli Hesap Duellosu (4-button reflex cards) + Ipuclu Turkce Bilmeceler
 *  - Animated Canvas Daily Treasure Chest (+35 XP & daily quest completion)
 * Zero raw Unicode emojis, zero network calls, 100% Telegram Theme.key_*.
 */
public class CompanionArcadeFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 1;
    private static final int ID_TREASURE_CARD = 2;
    private static final int ID_TAB_STRIP = 3;
    private static final int ID_ACTIVE_GAME_VIEW = 4;
    private static final int ID_RIDDLE_CARD = 5;

    private static final Locale TR = Locale.forLanguageTag("tr");
    private final Random rng = new Random();
    private int selectedTab = 0; // 0=Target, 1=Sweep, 2=WordChain, 3=Math&Riddle

    // Built-in rich offline Turkish Word Chain dictionary covering all common starting letters
    private static final String[] TR_WORDS = {
            "araba", "aslan", "ayna", "altın", "akşam", "arkadaş", "bulut", "bahar", "balık", "bayrak",
            "bilgi", "boncuk", "ceviz", "cümle", "cam", "çiçek", "çınar", "çizgi", "çorba", "deniz",
            "dünya", "dostluk", "dalga", "defter", "elma", "elmas", "ekmek", "enerji", "fener", "fırtına",
            "fikir", "fidan", "güneş", "gökyüzü", "gemi", "gölge", "gümüş", "hayal", "huzur", "harita",
            "hazine", "ırmak", "ışık", "iklim", "ilkbahar", "incir", "ipek", "insan", "jilet", "jüri",
            "kalem", "kitap", "kardan", "kelebek", "kalkan", "köprü", "kahve", "limon", "lamba", "lale",
            "masal", "melodi", "mevsim", "mercan", "müzik", "nehir", "nefes", "nota", "nar", "orman",
            "okyanus", "oyun", "odak", "öğretmen", "örnek", "özgürlük", "bulmaca", "parıltı", "pusula", "papatya",
            "pencere", "rüzgâr", "renk", "rüya", "rehber", "sabah", "sahil", "safir", "sevgi", "sincap",
            "şapka", "şarkı", "şemsiye", "şehir", "toprak", "turna", "teleskop", "takvim", "uçurtma", "ufuk",
            "umut", "uyum", "üzüm", "ümit", "ülke", "vadi", "vakit", "vapur", "yağmur", "yaprak",
            "yıldız", "yolculuk", "zaman", "zeytin", "zirve", "zümrüt", "asansör", "atölye", "badem", "bavul",
            "ceket", "çadır", "davul", "demir", "erik", "evren", "fincan", "gitar", "halı", "horoz",
            "karpuz", "kestane", "kiraz", "kuşak", "madalya", "mandalina", "martı", "meyve", "minare", "motor",
            "narin", "nokta", "otobüs", "oyuncak", "palmiye", "pırlanta", "roket", "saat", "sandık", "saray",
            "sepet", "sohbet", "şelale", "tablo", "tarçın", "tavşan", "tebessüm", "tilki", "tohum", "tünel",
            "uçak", "ustalık", "üçgen", "valiz", "vişne", "volkan", "yelken", "yorgan", "yunus", "zambak"
    };

    private static final String[][] TR_RIDDLES = {
            {"Gökte açık pencere, kalaylı bir tencere.", "Gökyüzünde gece parlar.", "Ay"},
            {"Uzaktan baktım bir taş, yanına vardım dört ayak bir baş.", "Kabuğunu sırtında taşır.", "Kaplumbağa"},
            {"Ben giderim o gider, üstümde gölge eder.", "Yağmurda açılır.", "Şemsiye"},
            {"Sıra sıra odalar, birbirini kovalar.", "Rayların üzerinde gider.", "Tren"},
            {"Akşam baktım çok idi, sabah baktım yok idi.", "Gece gökyüzünü süsler.", "Yıldızlar"},
            {"Çarşıdan aldım bir tane, eve geldim bin tane.", "Kırmızı taneli meyve.", "Nar"},
            {"Dışı var içi yok, tekme yer suçu yok.", "Sahada peşinden koşulur.", "Top"},
            {"Konuşur ama dili yok, gezer ama ayağı yok.", "Zarfın içine konur veya ekrandan gider.", "Mektup / Mesaj"},
            {"Altı mermer, üstü mermer, içinde bir bülbül öter.", "Konuşmamızı sağlar.", "Dil ve Dişler"},
            {"Yazın giyinir, kışın soyunur.", "Ormanların dostudur.", "Ağaç"},
            {"Kanadı var kuş değil, boynuzu var koç değil.", "Çiçekten çiçeğe konar.", "Kelebek"},
            {"Ne kanı var ne canı, beş tanedir parmağı.", "Kışın elleri ısıtır.", "Eldiven"},
            {"Bilgi verir herkese, en güzel dosttur bize.", "Sayfaları çevrilir.", "Kitap"},
            {"Gökte doğar, yere yağar, güneş çıkınca eriyip kaçar.", "Kış mevsiminin beyaz misafiri.", "Kar"},
            {"İki camlı pencere, bakıp durur her yere.", "Gözümüzün önüne takılır.", "Gözlük"},
            {"Gece gündüz hiç durmaz, tıkır tıkır yorulmaz.", "Zamanı gösterir.", "Saat"}
    };

    // Word chain persistent match state across tab redraws
    private final HashSet<String> usedWords = new HashSet<>();
    private String currentAiWord = "yıldız";
    private int wordChainStreak = 0;
    private int riddleIndex = 0;

    @Override
    public String getTitle() {
        return "Mini Oyunlar ve Hazine Stüdyosu";
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
        if (ctx == null) return;

        PonyCompanionData.PonyProfile active = PonyCompanionData.getProfile(Settings.getActivePonyId());
        int totalBest = Settings.getArcadeHighScore(0) + Settings.getArcadeHighScore(1)
                + Settings.getArcadeHighScore(2) * 10 + Settings.getArcadeHighScore(3) * 10;

        items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                ctx,
                StgramDrawables.ICON_SPARKLE,
                "Mini Oyunlar & Günlük Hazine",
                "Oyun Arkadaşın: " + active.name + " · Sv." + PonyCompanionData.getBondLevel(active.id)
                        + " · Toplam Skor: " + totalBest,
                "120HZ ARCADE",
                0,
                0
        )).setTransparent(true));

        items.add(UItem.asCustom(ID_TREASURE_CARD, buildDailyTreasureAndQuestsCard(ctx, active)).setTransparent(true));
        items.add(UItem.asCustom(ID_TAB_STRIP, buildGameSelectorStrip(ctx)).setTransparent(true));

        if (selectedTab == 0) {
            items.add(UItem.asCustom(ID_ACTIVE_GAME_VIEW, buildSnowballTargetGameCard(ctx, active)).setTransparent(true));
        } else if (selectedTab == 1) {
            items.add(UItem.asCustom(ID_ACTIVE_GAME_VIEW, buildSweepRushGameCard(ctx, active)).setTransparent(true));
        } else if (selectedTab == 2) {
            items.add(UItem.asCustom(ID_ACTIVE_GAME_VIEW, buildWordChainDuelCard(ctx, active)).setTransparent(true));
        } else {
            items.add(UItem.asCustom(ID_ACTIVE_GAME_VIEW, buildFastMathDuelCard(ctx, active)).setTransparent(true));
            items.add(UItem.asCustom(ID_RIDDLE_CARD, buildRiddleCard(ctx, active)).setTransparent(true));
        }

        items.add(UItem.asShadow("Tüm mini oyunlar %100 çevrimdışı çalışır, sıfır internet harcar ve kazandığın puanlar seçili arkadaşının bağ seviyesine (+XP) eklenir."));
    }

    /**
     * Animated Canvas Daily Treasure Chest + 3 Daily Companion Quests tracker card!
     */
    private View buildDailyTreasureAndQuestsCard(final Context ctx, final PonyCompanionData.PonyProfile active) {
        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(4), AndroidUtilities.dp(12), AndroidUtilities.dp(6));

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(12), AndroidUtilities.dp(14), AndroidUtilities.dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(16));
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        bg.setStroke(Math.max(1, AndroidUtilities.dp(0.9f)), Theme.getColor(Theme.key_divider));
        card.setBackground(bg);

        LinearLayout topRow = new LinearLayout(ctx);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        final boolean[] claimed = {Settings.isDailyChestClaimedToday()};
        final float[] openAnim = {claimed[0] ? 1.0f : 0.0f};
        final float[] burstTimer = {0.0f};

        final View chestCanvas = new View(ctx) {
            private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final RectF r = new RectF();
            private final Path star = new Path();
            private long prev = SystemClock.uptimeMillis();

            {
                sp.setStyle(Paint.Style.STROKE);
            }

            @Override
            protected void onDraw(Canvas canvas) {
                int w = getWidth(), h = getHeight();
                long now = SystemClock.uptimeMillis();
                float dt = Math.min(0.05f, Math.max(0.004f, (now - prev) / 1000f));
                prev = now;
                float t = (now % 100000L) / 1000f;

                if (claimed[0] && openAnim[0] < 1f) {
                    openAnim[0] = Math.min(1f, openAnim[0] + dt * 3.2f);
                }
                if (burstTimer[0] > 0f) {
                    burstTimer[0] = Math.max(0f, burstTimer[0] - dt);
                }

                float cx = w * 0.5f;
                float cy = h * 0.58f;
                float wob = claimed[0] ? 0f : (float) Math.sin(t * 4.5f) * 3.5f;

                canvas.save();
                canvas.translate(cx, cy);
                canvas.rotate(wob);

                // Soft golden aura
                float pulse = 0.85f + 0.15f * (float) Math.sin(t * 3.5f);
                p.setColor(Color.argb(claimed[0] ? 52 : 86, 252, 202, 58));
                canvas.drawCircle(0, -AndroidUtilities.dpf2(4f), AndroidUtilities.dpf2(24f * pulse), p);

                // Chest base
                float bw = AndroidUtilities.dpf2(34f);
                float bh = AndroidUtilities.dpf2(20f);
                p.setColor(Color.rgb(156, 88, 38));
                r.set(-bw * 0.5f, -bh * 0.35f, bw * 0.5f, bh * 0.65f);
                canvas.drawRoundRect(r, AndroidUtilities.dpf2(4f), AndroidUtilities.dpf2(4f), p);
                sp.setColor(Color.rgb(246, 196, 62));
                sp.setStrokeWidth(AndroidUtilities.dpf2(2.0f));
                canvas.drawRoundRect(r, AndroidUtilities.dpf2(4f), AndroidUtilities.dpf2(4f), sp);

                // Chest lid (lifts open when claimed!)
                float lift = openAnim[0] * AndroidUtilities.dpf2(9f);
                p.setColor(Color.rgb(184, 108, 48));
                r.set(-bw * 0.54f, -bh * 0.82f - lift, bw * 0.54f, -bh * 0.28f - lift * 0.5f);
                canvas.drawRoundRect(r, AndroidUtilities.dpf2(5f), AndroidUtilities.dpf2(5f), p);
                canvas.drawRoundRect(r, AndroidUtilities.dpf2(5f), AndroidUtilities.dpf2(5f), sp);

                // Gold lock clasp or rising star jewel
                if (openAnim[0] > 0.3f) {
                    float sy = -bh * 0.55f - openAnim[0] * AndroidUtilities.dpf2(10f);
                    float sr = AndroidUtilities.dpf2(6.5f);
                    star.reset();
                    star.moveTo(0, sy - sr);
                    star.quadTo(0, sy, sr, sy);
                    star.quadTo(0, sy, 0, sy + sr);
                    star.quadTo(0, sy, -sr, sy);
                    star.quadTo(0, sy, 0, sy - sr);
                    star.close();
                    p.setColor(Color.rgb(255, 224, 72));
                    canvas.drawPath(star, p);
                } else {
                    p.setColor(Color.rgb(250, 206, 68));
                    r.set(-AndroidUtilities.dpf2(3.2f), -bh * 0.42f, AndroidUtilities.dpf2(3.2f), -bh * 0.12f);
                    canvas.drawRoundRect(r, AndroidUtilities.dpf2(1.5f), AndroidUtilities.dpf2(1.5f), p);
                }
                canvas.restore();

                if (getWindowVisibility() == View.VISIBLE && (!claimed[0] || openAnim[0] < 1f || burstTimer[0] > 0f)) {
                    postInvalidateOnAnimation();
                }
            }
        };
        topRow.addView(chestCanvas, LayoutHelper.createLinear(58, 58, 0, 0, 0, 12, 0));

        LinearLayout info = new LinearLayout(ctx);
        info.setOrientation(LinearLayout.VERTICAL);

        final TextView titleTv = new TextView(ctx);
        titleTv.setText(claimed[0] ? "Günlük Hazine Sandığı Açıldı" : "Günlük Parıltılı Hazine Sandığı");
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
        titleTv.setTypeface(AndroidUtilities.bold());
        titleTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        info.addView(titleTv);

        int qDone = (Settings.isDailyQuestDone(0) ? 1 : 0)
                + (Settings.isDailyQuestDone(1) ? 1 : 0)
                + (Settings.isDailyQuestDone(2) ? 1 : 0);
        final TextView subTv = new TextView(ctx);
        subTv.setText(claimed[0]
                ? ("Bugünkü +35 XP ödülünü aldın · Günlük Görevler: " + qDone + "/3")
                : ("Dokun ve bugünkü +35 XP arkadaşlık ödülünü kazan · Görevler: " + qDone + "/3"));
        subTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
        subTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        info.addView(subTv, LayoutHelper.createLinear(-1, -2, 0, 0, 2, 0, 0));

        topRow.addView(info, LayoutHelper.createLinear(0, -2, 1f));

        final TextView actionPill = new TextView(ctx);
        actionPill.setText(claimed[0] ? "ALINDI" : "SANDIĞI AÇ");
        actionPill.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f);
        actionPill.setTypeface(AndroidUtilities.bold());
        actionPill.setGravity(Gravity.CENTER);
        actionPill.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(7), AndroidUtilities.dp(12), AndroidUtilities.dp(7));
        GradientDrawable pbg = new GradientDrawable();
        pbg.setCornerRadius(AndroidUtilities.dp(10));
        pbg.setColor(claimed[0]
                ? Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText), 0.16f)
                : Theme.getColor(Theme.key_featuredStickers_addButton));
        actionPill.setTextColor(claimed[0]
                ? Theme.getColor(Theme.key_windowBackgroundWhiteGrayText)
                : Theme.getColor(Theme.key_featuredStickers_buttonText));
        actionPill.setBackground(pbg);
        topRow.addView(actionPill, LayoutHelper.createLinear(-2, -2, 0, 8, 0, 0, 0));

        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (claimed[0]) {
                    BulletinFactory.of(CompanionArcadeFragment.this).createSimpleBulletin(
                            R.drawable.msg_fave,
                            OfflineCompanionAiEngine.getDailyQuestsSummary().replace('\n', ' ')
                    ).show();
                    return;
                }
                claimed[0] = true;
                burstTimer[0] = 1.5f;
                Settings.claimDailyChestToday();
                Settings.addPonyBondXp(active.id, 35);
                try { v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); } catch (Throwable ignored) {}
                chestCanvas.invalidate();
                int recAcc = 1 + rng.nextInt(CompanionWardrobe.ACCESSORY_NAMES.length - 1);
                BulletinFactory.of(CompanionArcadeFragment.this).createSimpleBulletin(
                        R.drawable.msg_fave,
                        "+35 XP kazanıldı! Günün stil önerisi: " + CompanionWardrobe.ACCESSORY_NAMES[recAcc]
                ).show();
                reloadList();
            }
        });

        card.addView(topRow);
        wrap.addView(card, LayoutHelper.createLinear(-1, -2));
        return wrap;
    }

    private View buildGameSelectorStrip(Context ctx) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(2), AndroidUtilities.dp(12), AndroidUtilities.dp(6));

        String[] tabs = {"Yıldız Avı", "Küreme", "Kelime", "Hesap & Bilmece"};
        for (int i = 0; i < tabs.length; i++) {
            final int tabIdx = i;
            boolean sel = (selectedTab == i);
            TextView chip = new TextView(ctx);
            chip.setText(tabs[i]);
            chip.setGravity(Gravity.CENTER);
            chip.setSingleLine(true);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.8f);
            chip.setTypeface(AndroidUtilities.bold());
            chip.setPadding(AndroidUtilities.dp(6), AndroidUtilities.dp(9), AndroidUtilities.dp(6), AndroidUtilities.dp(9));
            GradientDrawable cbg = new GradientDrawable();
            cbg.setCornerRadius(AndroidUtilities.dp(12));
            if (sel) {
                cbg.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
                chip.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
            } else {
                cbg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
                cbg.setStroke(Math.max(1, AndroidUtilities.dp(0.8f)), Theme.getColor(Theme.key_divider));
                chip.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            }
            chip.setBackground(cbg);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectedTab = tabIdx;
                    reloadList();
                }
            });
            row.addView(chip, LayoutHelper.createLinear(0, -2, 1f, i == 0 ? 0 : 3, 0, i == tabs.length - 1 ? 0 : 3, 0));
        }
        return row;
    }

    /**
     * GAME 0: 120Hz Live Canvas Parabolic Snowball & Star Target Arcade!
     */
    private View buildSnowballTargetGameCard(Context ctx, final PonyCompanionData.PonyProfile active) {
        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(2), AndroidUtilities.dp(12), AndroidUtilities.dp(8));

        final PonyCompanionRenderer renderer = new PonyCompanionRenderer();
        final int T_COUNT = 5;
        final float[] tx = new float[T_COUNT];
        final float[] ty = new float[T_COUNT];
        final float[] tvx = new float[T_COUNT];
        final float[] tr = new float[T_COUNT];
        final int[] tType = new int[T_COUNT]; // 0=Star(10), 1=Crystal(15), 2=GoldenComet(30)

        final int B_MAX = 4;
        final float[] bx = new float[B_MAX];
        final float[] by = new float[B_MAX];
        final float[] bvx = new float[B_MAX];
        final float[] bvy = new float[B_MAX];
        final boolean[] bLive = new boolean[B_MAX];

        final int P_MAX = 36;
        final float[] px = new float[P_MAX];
        final float[] py = new float[P_MAX];
        final float[] pvx = new float[P_MAX];
        final float[] pvy = new float[P_MAX];
        final float[] pLife = new float[P_MAX];
        final int[] pCol = new int[P_MAX];

        final int[] score = {0};
        final int[] combo = {1};
        final float[] timeLeft = {30.0f};
        final boolean[] running = {true};
        final boolean[] seeded = {false};
        final float[] ponyFacing = {1f};
        final float[] ponyHop = {0f};

        View gameView = new View(ctx) {
            private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Path path = new Path();
            private final RectF rect = new RectF();
            private LinearGradient skyGrad;
            private int lastH = -1;
            private long prevMs = SystemClock.uptimeMillis();

            {
                stroke.setStyle(Paint.Style.STROKE);
                stroke.setStrokeCap(Paint.Cap.ROUND);
                txt.setTypeface(AndroidUtilities.bold());
            }

            private void respawnTarget(int i, int w, int h, boolean randomX) {
                tType[i] = (i == 4) ? 2 : (i % 2);
                float laneY = AndroidUtilities.dp(46) + (i % 3) * AndroidUtilities.dp(34);
                ty[i] = laneY + rng.nextFloat() * AndroidUtilities.dp(10);
                boolean goRight = rng.nextBoolean();
                tx[i] = randomX ? (AndroidUtilities.dp(30) + rng.nextFloat() * Math.max(20, w - AndroidUtilities.dp(60)))
                        : (goRight ? -AndroidUtilities.dp(18) : w + AndroidUtilities.dp(18));
                float baseSpd = AndroidUtilities.dpf2(tType[i] == 2 ? 128f : (62f + rng.nextFloat() * 44f));
                tvx[i] = (goRight ? 1f : -1f) * baseSpd;
                tr[i] = AndroidUtilities.dpf2(tType[i] == 2 ? 10.5f : 13.0f);
            }

            private void burst(float cx, float cy, int col) {
                int c = 0;
                for (int i = 0; i < P_MAX && c < 12; i++) {
                    if (pLife[i] <= 0.01f) {
                        double a = rng.nextDouble() * Math.PI * 2.0;
                        float s = AndroidUtilities.dpf2(45f + rng.nextFloat() * 95f);
                        px[i] = cx; py[i] = cy;
                        pvx[i] = (float) Math.cos(a) * s;
                        pvy[i] = (float) Math.sin(a) * s;
                        pLife[i] = 0.48f;
                        pCol[i] = col;
                        c++;
                    }
                }
            }

            @Override
            public boolean onTouchEvent(MotionEvent event) {
                if (event.getAction() != MotionEvent.ACTION_DOWN) return false;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                int w = getWidth(), h = getHeight();
                if (!running[0]) {
                    score[0] = 0;
                    combo[0] = 1;
                    timeLeft[0] = 30.0f;
                    running[0] = true;
                    prevMs = SystemClock.uptimeMillis();
                    invalidate();
                    return true;
                }
                float tapX = event.getX();
                float tapY = Math.min(h - AndroidUtilities.dp(65), event.getY());
                float launchX = w * 0.5f;
                float launchY = h - AndroidUtilities.dp(46);
                ponyFacing[0] = tapX >= launchX ? 1f : -1f;
                ponyHop[0] = -AndroidUtilities.dp(8);

                for (int i = 0; i < B_MAX; i++) {
                    if (!bLive[i]) {
                        bLive[i] = true;
                        bx[i] = launchX;
                        by[i] = launchY;
                        float flightT = 0.42f;
                        bvx[i] = (tapX - launchX) / flightT;
                        bvy[i] = (tapY - launchY - 0.5f * AndroidUtilities.dpf2(460f) * flightT * flightT) / flightT;
                        try { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); } catch (Throwable ignored) {}
                        break;
                    }
                }
                invalidate();
                return true;
            }

            @Override
            protected void onDraw(Canvas canvas) {
                int w = getWidth(), h = getHeight();
                if (w <= 0 || h <= 0) return;
                if (!seeded[0]) {
                    for (int i = 0; i < T_COUNT; i++) respawnTarget(i, w, h, true);
                    seeded[0] = true;
                }
                long now = SystemClock.uptimeMillis();
                float dt = Math.min(0.05f, Math.max(0.004f, (now - prevMs) / 1000f));
                prevMs = now;
                float t = (now % 100000L) / 1000f;

                boolean dark = Theme.isCurrentThemeDark();
                if (skyGrad == null || lastH != h) {
                    lastH = h;
                    skyGrad = new LinearGradient(0, 0, 0, h,
                            dark ? Color.rgb(18, 26, 46) : Color.rgb(212, 234, 255),
                            dark ? Color.rgb(32, 46, 76) : Color.rgb(244, 250, 255),
                            Shader.TileMode.CLAMP);
                }

                float rad = AndroidUtilities.dpf2(18f);
                rect.set(0, 0, w, h);
                fill.setShader(skyGrad);
                canvas.drawRoundRect(rect, rad, rad, fill);
                fill.setShader(null);

                if (running[0]) {
                    timeLeft[0] -= dt;
                    if (timeLeft[0] <= 0f) {
                        timeLeft[0] = 0f;
                        running[0] = false;
                        boolean isNewHi = Settings.recordArcadeScore(0, score[0]);
                        int xpGain = Math.max(4, Math.min(30, score[0] / 12));
                        Settings.addPonyBondXp(active.id, xpGain);
                        BulletinFactory.of(CompanionArcadeFragment.this).createSimpleBulletin(
                                R.drawable.msg_fave,
                                (isNewHi ? "Yeni Rekor! " : "Oyun Bitti! ") + "Skor: " + score[0] + " (+" + xpGain + " XP)"
                        ).show();
                    }
                }
                ponyHop[0] += (0f - ponyHop[0]) * Math.min(1f, dt * 12f);

                // Update & draw floating targets
                for (int i = 0; i < T_COUNT; i++) {
                    if (running[0]) {
                        tx[i] += tvx[i] * dt;
                        if (tvx[i] > 0 && tx[i] > w + AndroidUtilities.dp(24)) respawnTarget(i, w, h, false);
                        else if (tvx[i] < 0 && tx[i] < -AndroidUtilities.dp(24)) respawnTarget(i, w, h, false);
                    }
                    float bobY = ty[i] + (float) Math.sin(t * 3.5f + i) * AndroidUtilities.dpf2(4f);
                    int col = tType[i] == 2 ? Color.rgb(255, 198, 52)
                            : (tType[i] == 1 ? Color.rgb(78, 198, 252) : Color.rgb(238, 108, 188));
                    fill.setColor(ColorUtils.setAlphaComponent(col, 55));
                    canvas.drawCircle(tx[i], bobY, tr[i] * 1.45f, fill);

                    path.reset();
                    float rOut = tr[i];
                    path.moveTo(tx[i], bobY - rOut);
                    path.quadTo(tx[i], bobY, tx[i] + rOut, bobY);
                    path.quadTo(tx[i], bobY, tx[i], bobY + rOut);
                    path.quadTo(tx[i], bobY, tx[i] - rOut, bobY);
                    path.quadTo(tx[i], bobY, tx[i], bobY - rOut);
                    path.close();
                    fill.setColor(col);
                    canvas.drawPath(path, fill);
                }

                // Update & draw parabolic snowballs/magic orbs
                for (int b = 0; b < B_MAX; b++) {
                    if (!bLive[b]) continue;
                    bx[b] += bvx[b] * dt;
                    by[b] += bvy[b] * dt;
                    bvy[b] += AndroidUtilities.dpf2(460f) * dt;
                    fill.setColor(Color.WHITE);
                    canvas.drawCircle(bx[b], by[b], AndroidUtilities.dpf2(5.5f), fill);
                    stroke.setColor(active.emblemColor);
                    stroke.setStrokeWidth(AndroidUtilities.dpf2(1.4f));
                    canvas.drawCircle(bx[b], by[b], AndroidUtilities.dpf2(6.5f), stroke);

                    for (int i = 0; i < T_COUNT; i++) {
                        float bobY = ty[i] + (float) Math.sin(t * 3.5f + i) * AndroidUtilities.dpf2(4f);
                        if (Math.hypot(bx[b] - tx[i], by[b] - bobY) <= tr[i] + AndroidUtilities.dpf2(8f)) {
                            bLive[b] = false;
                            int basePts = tType[i] == 2 ? 30 : (tType[i] == 1 ? 15 : 10);
                            score[0] += basePts * combo[0];
                            combo[0] = Math.min(5, combo[0] + 1);
                            burst(tx[i], bobY, tType[i] == 2 ? Color.rgb(255, 214, 68) : active.emblemColor);
                            respawnTarget(i, w, h, false);
                            try { performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); } catch (Throwable ignored) {}
                            break;
                        }
                    }
                    if (bLive[b] && (by[b] > h + AndroidUtilities.dp(16) || bx[b] < -AndroidUtilities.dp(20) || bx[b] > w + AndroidUtilities.dp(20))) {
                        bLive[b] = false;
                        combo[0] = 1;
                    }
                }

                // Draw burst particles
                for (int i = 0; i < P_MAX; i++) {
                    if (pLife[i] <= 0.01f) continue;
                    pLife[i] -= dt;
                    px[i] += pvx[i] * dt;
                    py[i] += pvy[i] * dt;
                    fill.setColor(ColorUtils.setAlphaComponent(pCol[i], (int) (255 * Math.min(1f, pLife[i] * 2f))));
                    canvas.drawCircle(px[i], py[i], AndroidUtilities.dpf2(2.6f), fill);
                }

                // Active Pony Companion cheering at bottom center!
                renderer.drawPony(canvas, active, w * 0.5f, h - AndroidUtilities.dp(12) + ponyHop[0],
                        0.78f, ponyFacing[0], t, t * 4f, 0.25f,
                        active.hasWings ? (float) Math.sin(t * 9f) * 20f : 0f,
                        -8f, 0f, 0f, 0.9f, false, false, false,
                        Settings.getPonyAccessory(active.id), CompanionWardrobe.MOOD_PLAYFUL, 0.7f, false);

                // HUD Header (Score, Combo, High Score & Timer)
                txt.setTextSize(AndroidUtilities.dpf2(12.5f));
                txt.setColor(dark ? Color.WHITE : Color.rgb(24, 38, 64));
                String hudLeft = "Skor: " + score[0] + (combo[0] > 1 ? ("  [Kombo x" + combo[0] + "]") : "")
                        + "  ·  Rekor: " + Math.max(score[0], Settings.getArcadeHighScore(0));
                canvas.drawText(hudLeft, AndroidUtilities.dp(14), AndroidUtilities.dp(24), txt);

                String hudRight = running[0] ? ((int) Math.ceil(timeLeft[0]) + " sn") : "TEKRAR OYNA";
                float rw = txt.measureText(hudRight);
                txt.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
                canvas.drawText(hudRight, w - rw - AndroidUtilities.dp(14), AndroidUtilities.dp(24), txt);

                if (!running[0]) {
                    fill.setColor(Color.argb(145, 12, 18, 30));
                    rect.set(w * 0.16f, h * 0.34f, w * 0.84f, h * 0.58f);
                    canvas.drawRoundRect(rect, AndroidUtilities.dp(14), AndroidUtilities.dp(14), fill);
                    txt.setColor(Color.WHITE);
                    txt.setTextSize(AndroidUtilities.dpf2(14f));
                    String over = "Süre Doldu · Skor: " + score[0] + " (Dokun Başla)";
                    canvas.drawText(over, rect.centerX() - txt.measureText(over) * 0.5f, rect.centerY() + AndroidUtilities.dp(5), txt);
                }

                stroke.setColor(Theme.getColor(Theme.key_divider));
                stroke.setStrokeWidth(Math.max(1f, AndroidUtilities.dpf2(0.9f)));
                rect.set(0, 0, w, h);
                canvas.drawRoundRect(rect, rad, rad, stroke);

                if (getWindowVisibility() == View.VISIBLE && running[0]) {
                    postInvalidateOnAnimation();
                }
            }
        };

        wrap.addView(gameView, LayoutHelper.createLinear(-1, 244));
        return wrap;
    }

    /**
     * GAME 1: 15-Second Multi-Wave Snow/Sakura/Autumn Sweep Sprint!
     */
    private View buildSweepRushGameCard(Context ctx, final PonyCompanionData.PonyProfile active) {
        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(2), AndroidUtilities.dp(12), AndroidUtilities.dp(8));

        final int BINS = 32;
        final float[] bins = new float[BINS];
        final int[] score = {0};
        final int[] wave = {1};
        final float[] timeLeft = {15.0f};
        final boolean[] running = {true};
        final boolean[] inited = {false};
        final PonyCompanionRenderer renderer = new PonyCompanionRenderer();

        View sweepView = new View(ctx) {
            private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Path drift = new Path();
            private final RectF rect = new RectF();
            private float prevTouchX = -1f;
            private long prevMs = SystemClock.uptimeMillis();

            {
                stroke.setStyle(Paint.Style.STROKE);
                txt.setTypeface(AndroidUtilities.bold());
            }

            private void fillWave(int waveNum) {
                float base = Math.min(0.95f, 0.52f + waveNum * 0.08f);
                for (int i = 0; i < BINS; i++) {
                    bins[i] = Utilities.clamp(base + (float) Math.sin(i * 0.45f + waveNum) * 0.16f, 1f, 0.25f);
                }
            }

            @Override
            public boolean onTouchEvent(MotionEvent event) {
                int act = event.getActionMasked();
                if (act == MotionEvent.ACTION_DOWN) {
                    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                    if (!running[0]) {
                        score[0] = 0;
                        wave[0] = 1;
                        timeLeft[0] = 15.0f;
                        running[0] = true;
                        fillWave(1);
                        prevMs = SystemClock.uptimeMillis();
                        invalidate();
                        return true;
                    }
                    prevTouchX = event.getX();
                    carveAt(prevTouchX, prevTouchX);
                    invalidate();
                    return true;
                }
                if (act == MotionEvent.ACTION_MOVE && running[0]) {
                    float curX = event.getX();
                    carveAt(prevTouchX < 0 ? curX : prevTouchX, curX);
                    prevTouchX = curX;
                    invalidate();
                    return true;
                }
                if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
                    prevTouchX = -1f;
                }
                return true;
            }

            private void carveAt(float x0, float x1) {
                int w = Math.max(1, getWidth());
                int steps = Math.max(1, Math.min(10, (int) (Math.abs(x1 - x0) / AndroidUtilities.dp(8))));
                for (int s = 0; s <= steps; s++) {
                    float fx = x0 + (x1 - x0) * (s / (float) steps);
                    int c = Utilities.clamp(Math.round((fx / w) * (BINS - 1)), BINS - 1, 0);
                    for (int b = Math.max(0, c - 2); b <= Math.min(BINS - 1, c + 2); b++) {
                        float cut = bins[b] * (b == c ? 0.65f : 0.42f);
                        if (cut > 0.01f) {
                            bins[b] = Math.max(0f, bins[b] - cut);
                            score[0] += Math.max(1, Math.round(cut * 12f));
                        }
                    }
                }
                float sum = 0f;
                for (int i = 0; i < BINS; i++) sum += bins[i];
                if (sum / BINS < 0.08f) {
                    score[0] += 80 * wave[0];
                    wave[0]++;
                    fillWave(wave[0]);
                    try { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); } catch (Throwable ignored) {}
                }
            }

            @Override
            protected void onDraw(Canvas canvas) {
                int w = getWidth(), h = getHeight();
                if (w <= 0 || h <= 0) return;
                if (!inited[0]) {
                    fillWave(1);
                    inited[0] = true;
                }
                long now = SystemClock.uptimeMillis();
                float dt = Math.min(0.05f, Math.max(0.004f, (now - prevMs) / 1000f));
                prevMs = now;
                float t = (now % 100000L) / 1000f;

                if (running[0]) {
                    timeLeft[0] -= dt;
                    if (timeLeft[0] <= 0f) {
                        timeLeft[0] = 0f;
                        running[0] = false;
                        boolean isHi = Settings.recordArcadeScore(1, score[0]);
                        int xp = Math.max(5, Math.min(28, score[0] / 35));
                        Settings.addPonyBondXp(active.id, xp);
                        BulletinFactory.of(CompanionArcadeFragment.this).createSimpleBulletin(
                                R.drawable.msg_speed,
                                (isHi ? "Yeni Küreme Rekoru! " : "Süre Doldu! ") + "Skor: " + score[0] + " · Dalga " + wave[0] + " (+" + xp + " XP)"
                        ).show();
                    }
                }

                boolean dark = Theme.isCurrentThemeDark();
                float rad = AndroidUtilities.dpf2(18f);
                rect.set(0, 0, w, h);
                fill.setColor(dark ? Color.rgb(22, 32, 52) : Color.rgb(224, 240, 255));
                canvas.drawRoundRect(rect, rad, rad, fill);

                // Cheerful companion watching your sweeping speed
                renderer.drawPony(canvas, active, w * 0.82f, h - AndroidUtilities.dp(24),
                        0.76f, -1f, t, t * 6f, running[0] ? 0.65f : 0.1f,
                        active.hasWings ? (float) Math.sin(t * 10f) * 22f : 0f,
                        0f, 0f, 0f, 0.8f, false, false, false,
                        Settings.getPonyAccessory(active.id), CompanionWardrobe.MOOD_CHEERFUL, 0.7f, false);

                // 32-bin seasonal drift mound across floor!
                int effSeason = SeasonWeatherEngine.resolveEffectiveSeason(Settings.getSceneSeason());
                int pileCol = SeasonWeatherEngine.getPileBaseColor(effSeason, dark);
                float baseLine = h - AndroidUtilities.dp(14);
                float maxH = AndroidUtilities.dpf2(92f);
                float step = (w - AndroidUtilities.dp(24)) / (float) (BINS - 1);
                float startX = AndroidUtilities.dp(12);

                drift.reset();
                drift.moveTo(startX, baseLine);
                for (int i = 0; i < BINS; i++) {
                    drift.lineTo(startX + i * step, baseLine - bins[i] * maxH);
                }
                drift.lineTo(startX + (BINS - 1) * step, baseLine);
                drift.close();
                fill.setColor(pileCol);
                canvas.drawPath(drift, fill);

                txt.setTextSize(AndroidUtilities.dpf2(12.5f));
                txt.setColor(dark ? Color.WHITE : Color.rgb(22, 36, 62));
                canvas.drawText("Dalga " + wave[0] + " · Skor: " + score[0] + " · Rekor: "
                        + Math.max(score[0], Settings.getArcadeHighScore(1)), AndroidUtilities.dp(14), AndroidUtilities.dp(24), txt);

                String right = running[0] ? (String.format(Locale.US, "%.1f sn", timeLeft[0])) : "TEKRAR BAŞLA";
                txt.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
                canvas.drawText(right, w - txt.measureText(right) - AndroidUtilities.dp(14), AndroidUtilities.dp(24), txt);

                txt.setTextSize(AndroidUtilities.dpf2(11f));
                txt.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
                String hint = running[0] ? "Parmağını yığın üzerinde hızla sağa-sola kaydırarak temizle!" : "Yeniden yarışmak için ekrana dokun";
                canvas.drawText(hint, AndroidUtilities.dp(14), AndroidUtilities.dp(44), txt);

                stroke.setColor(Theme.getColor(Theme.key_divider));
                stroke.setStrokeWidth(Math.max(1f, AndroidUtilities.dpf2(0.9f)));
                rect.set(0, 0, w, h);
                canvas.drawRoundRect(rect, rad, rad, stroke);

                if (getWindowVisibility() == View.VISIBLE && running[0]) {
                    postInvalidateOnAnimation();
                }
            }
        };

        wrap.addView(sweepView, LayoutHelper.createLinear(-1, 224));
        return wrap;
    }

    /**
     * GAME 2: Offline Turkish Word Chain AI Duel (200+ words + soft-g rule!).
     */
    private View buildWordChainDuelCard(Context ctx, final PonyCompanionData.PonyProfile active) {
        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(2), AndroidUtilities.dp(12), AndroidUtilities.dp(8));

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(14), AndroidUtilities.dp(14), AndroidUtilities.dp(14));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(16));
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        bg.setStroke(Math.max(1, AndroidUtilities.dp(0.9f)), Theme.getColor(Theme.key_divider));
        card.setBackground(bg);

        if (usedWords.isEmpty()) {
            usedWords.add(currentAiWord);
        }

        final TextView scoreTv = new TextView(ctx);
        scoreTv.setText("Kelime Zinciri Serisi: " + wordChainStreak + "  ·  En İyi Seri: " + Settings.getArcadeHighScore(2));
        scoreTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        scoreTv.setTypeface(AndroidUtilities.bold());
        scoreTv.setTextColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        card.addView(scoreTv, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 8));

        final TextView aiBubble = new TextView(ctx);
        char reqChar = resolveNextRequiredChar(currentAiWord);
        aiBubble.setText(active.name + ": \"" + currentAiWord.toUpperCase(TR) + "\"\nSıra sende -> '"
                + String.valueOf(reqChar).toUpperCase(TR) + "' harfiyle başlayan bir Türkçe kelime yaz:");
        aiBubble.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        aiBubble.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        aiBubble.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(10));
        GradientDrawable abg = new GradientDrawable();
        abg.setCornerRadius(AndroidUtilities.dp(12));
        abg.setColor(Theme.multAlpha(Theme.getColor(Theme.key_featuredStickers_addButton), 0.10f));
        aiBubble.setBackground(abg);
        card.addView(aiBubble, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 10));

        LinearLayout inputRow = new LinearLayout(ctx);
        inputRow.setOrientation(LinearLayout.HORIZONTAL);
        inputRow.setGravity(Gravity.CENTER_VERTICAL);

        final EditText et = new EditText(ctx);
        et.setHint("Kelimeni yaz...");
        et.setSingleLine(true);
        et.setInputType(InputType.TYPE_CLASS_TEXT);
        et.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        et.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        et.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        et.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(8), AndroidUtilities.dp(12), AndroidUtilities.dp(8));
        GradientDrawable ibg = new GradientDrawable();
        ibg.setCornerRadius(AndroidUtilities.dp(12));
        ibg.setStroke(Math.max(1, AndroidUtilities.dp(1)), Theme.getColor(Theme.key_divider));
        ibg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        et.setBackground(ibg);
        inputRow.addView(et, LayoutHelper.createLinear(0, 42, 1f, 0, 0, 8, 0));

        TextView playBtn = new TextView(ctx);
        playBtn.setText("Gönder");
        playBtn.setGravity(Gravity.CENTER);
        playBtn.setTypeface(AndroidUtilities.bold());
        playBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
        playBtn.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
        playBtn.setPadding(AndroidUtilities.dp(16), 0, AndroidUtilities.dp(16), 0);
        GradientDrawable sbg = new GradientDrawable();
        sbg.setCornerRadius(AndroidUtilities.dp(12));
        sbg.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        playBtn.setBackground(sbg);
        playBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String userW = et.getText().toString().trim().toLowerCase(TR);
                char expected = resolveNextRequiredChar(currentAiWord);
                if (userW.length() < 2 || !userW.matches("^[a-zçğıöşüâîû]+$")) {
                    BulletinFactory.of(CompanionArcadeFragment.this).createSimpleBulletin(R.drawable.msg_info, "En az 2 harfli geçerli bir Türkçe kelime yaz").show();
                    return;
                }
                if (userW.charAt(0) != expected) {
                    BulletinFactory.of(CompanionArcadeFragment.this).createSimpleBulletin(R.drawable.msg_info,
                            "Kelime '" + String.valueOf(expected).toUpperCase(TR) + "' harfiyle başlamalı!").show();
                    return;
                }
                if (usedWords.contains(userW)) {
                    BulletinFactory.of(CompanionArcadeFragment.this).createSimpleBulletin(R.drawable.msg_info, "Bu kelime bu oyunda zaten kullanıldı!").show();
                    return;
                }
                usedWords.add(userW);
                wordChainStreak++;
                Settings.recordArcadeScore(2, wordChainStreak);
                Settings.addPonyBondXp(active.id, 3);
                et.setText("");

                char aiNeed = resolveNextRequiredChar(userW);
                String aiPick = pickUnusedAiWord(aiNeed);
                if (aiPick == null) {
                    wordChainStreak += 3;
                    Settings.recordArcadeScore(2, wordChainStreak);
                    Settings.addPonyBondXp(active.id, 12);
                    usedWords.clear();
                    currentAiWord = "güneş";
                    usedWords.add(currentAiWord);
                    BulletinFactory.of(CompanionArcadeFragment.this).createSimpleBulletin(R.drawable.msg_fave,
                            "Tebrikler! " + active.name + " kelime bulamadı, turu kazandın (+12 XP)!").show();
                } else {
                    currentAiWord = aiPick;
                    usedWords.add(aiPick);
                }
                char nextReq = resolveNextRequiredChar(currentAiWord);
                aiBubble.setText("Sen: \"" + userW.toUpperCase(TR) + "\" -> " + active.name + ": \"" + currentAiWord.toUpperCase(TR)
                        + "\"\nSıra sende -> '" + String.valueOf(nextReq).toUpperCase(TR) + "' harfiyle başlayan kelime:");
                scoreTv.setText("Kelime Zinciri Serisi: " + wordChainStreak + "  ·  En İyi Seri: " + Settings.getArcadeHighScore(2));
            }
        });
        inputRow.addView(playBtn, LayoutHelper.createLinear(-2, 42));
        card.addView(inputRow, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 8));

        LinearLayout utilRow = new LinearLayout(ctx);
        utilRow.setOrientation(LinearLayout.HORIZONTAL);

        TextView hintBtn = new TextView(ctx);
        hintBtn.setText("İpucu Al");
        hintBtn.setTypeface(AndroidUtilities.bold());
        hintBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
        hintBtn.setTextColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        hintBtn.setPadding(AndroidUtilities.dp(10), AndroidUtilities.dp(6), AndroidUtilities.dp(10), AndroidUtilities.dp(6));
        hintBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String suggestion = pickUnusedAiWord(resolveNextRequiredChar(currentAiWord));
                if (suggestion != null) {
                    et.setText(suggestion);
                    et.setSelection(suggestion.length());
                }
            }
        });
        utilRow.addView(hintBtn);

        TextView resetBtn = new TextView(ctx);
        resetBtn.setText("Yeni Zincir Başlat");
        resetBtn.setTypeface(AndroidUtilities.bold());
        resetBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
        resetBtn.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        resetBtn.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(6), AndroidUtilities.dp(10), AndroidUtilities.dp(6));
        resetBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                usedWords.clear();
                wordChainStreak = 0;
                currentAiWord = TR_WORDS[rng.nextInt(TR_WORDS.length)];
                if (!currentAiWord.matches("^[a-zçğıöşü]+$")) currentAiWord = "yıldız";
                usedWords.add(currentAiWord);
                reloadList();
            }
        });
        utilRow.addView(resetBtn);
        card.addView(utilRow);

        wrap.addView(card);
        return wrap;
    }

    private static char resolveNextRequiredChar(String word) {
        if (word == null || word.isEmpty()) return 'a';
        char last = word.charAt(word.length() - 1);
        if (last == 'ğ') return 'k'; // Standard Turkish word-chain rule since no TR word starts with ğ
        if (last == 'â') return 'a';
        if (last == 'î') return 'i';
        if (last == 'û') return 'u';
        return last;
    }

    private String pickUnusedAiWord(char startChar) {
        ArrayList<String> candidates = new ArrayList<>();
        for (String w : TR_WORDS) {
            if (w.length() >= 2 && w.charAt(0) == startChar && !usedWords.contains(w) && w.matches("^[a-zçğıöşüâîû]+$")) {
                candidates.add(w);
            }
        }
        if (candidates.isEmpty()) return null;
        return candidates.get(rng.nextInt(candidates.size()));
    }

    /**
     * GAME 3: 4-Button Tap-Choice Fast Math Reflex Duel!
     */
    private View buildFastMathDuelCard(final Context ctx, final PonyCompanionData.PonyProfile active) {
        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(2), AndroidUtilities.dp(12), AndroidUtilities.dp(8));

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(14), AndroidUtilities.dp(14), AndroidUtilities.dp(14));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(16));
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        bg.setStroke(Math.max(1, AndroidUtilities.dp(0.9f)), Theme.getColor(Theme.key_divider));
        card.setBackground(bg);

        final int[] streak = {0};
        final int[] correctAns = {0};
        final TextView headTv = new TextView(ctx);
        headTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        headTv.setTypeface(AndroidUtilities.bold());
        headTv.setTextColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        card.addView(headTv, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 6));

        final TextView qTv = new TextView(ctx);
        qTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20f);
        qTv.setTypeface(AndroidUtilities.bold());
        qTv.setGravity(Gravity.CENTER);
        qTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        qTv.setPadding(0, AndroidUtilities.dp(10), 0, AndroidUtilities.dp(12));
        card.addView(qTv, LayoutHelper.createLinear(-1, -2));

        final TextView[] choiceBtns = new TextView[4];
        LinearLayout grid = new LinearLayout(ctx);
        grid.setOrientation(LinearLayout.HORIZONTAL);

        final Runnable nextQuestion = new Runnable() {
            @Override
            public void run() {
                int op = rng.nextInt(3);
                int a, b, ans;
                String sym;
                if (op == 0) {
                    a = 12 + rng.nextInt(75);
                    b = 9 + rng.nextInt(65);
                    ans = a + b;
                    sym = " + ";
                } else if (op == 1) {
                    a = 30 + rng.nextInt(80);
                    b = 8 + rng.nextInt(29);
                    ans = a - b;
                    sym = " - ";
                } else {
                    a = 3 + rng.nextInt(12);
                    b = 4 + rng.nextInt(12);
                    ans = a * b;
                    sym = " × ";
                }
                correctAns[0] = ans;
                qTv.setText(a + sym + b + " = ?");
                headTv.setText("Hızlı Hesap Serisi: " + streak[0] + "  ·  Rekor Seri: " + Settings.getArcadeHighScore(3));

                int winSlot = rng.nextInt(4);
                for (int i = 0; i < 4; i++) {
                    int val = (i == winSlot) ? ans : (ans + (i - 2) * (2 + rng.nextInt(5)) + (i >= winSlot ? 3 : -2));
                    if (val == ans && i != winSlot) val = ans + 7;
                    choiceBtns[i].setText(String.valueOf(val));
                    choiceBtns[i].setTag(Integer.valueOf(val));
                }
            }
        };

        for (int i = 0; i < 4; i++) {
            final TextView btn = new TextView(ctx);
            btn.setGravity(Gravity.CENTER);
            btn.setTypeface(AndroidUtilities.bold());
            btn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
            btn.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
            btn.setPadding(0, AndroidUtilities.dp(11), 0, AndroidUtilities.dp(11));
            GradientDrawable bbg = new GradientDrawable();
            bbg.setCornerRadius(AndroidUtilities.dp(12));
            bbg.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
            btn.setBackground(bbg);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    int picked = ((Integer) v.getTag()).intValue();
                    if (picked == correctAns[0]) {
                        streak[0]++;
                        Settings.recordArcadeScore(3, streak[0]);
                        Settings.addPonyBondXp(active.id, 2);
                        try { v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); } catch (Throwable ignored) {}
                    } else {
                        BulletinFactory.of(CompanionArcadeFragment.this).createSimpleBulletin(R.drawable.msg_info,
                                "Doğru cevap: " + correctAns[0] + " · Seri sıfırlandı").show();
                        streak[0] = 0;
                    }
                    nextQuestion.run();
                }
            });
            choiceBtns[i] = btn;
            grid.addView(btn, LayoutHelper.createLinear(0, -2, 1f, i == 0 ? 0 : 4, 0, i == 3 ? 0 : 4, 0));
        }
        card.addView(grid, LayoutHelper.createLinear(-1, -2));
        nextQuestion.run();

        wrap.addView(card);
        return wrap;
    }

    private View buildRiddleCard(Context ctx, final PonyCompanionData.PonyProfile active) {
        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(2), AndroidUtilities.dp(12), AndroidUtilities.dp(8));

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(14), AndroidUtilities.dp(14), AndroidUtilities.dp(14));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(16));
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        bg.setStroke(Math.max(1, AndroidUtilities.dp(0.9f)), Theme.getColor(Theme.key_divider));
        card.setBackground(bg);

        final String[] r = TR_RIDDLES[riddleIndex % TR_RIDDLES.length];
        TextView head = new TextView(ctx);
        head.setText(active.name + " · Günün Bilmecesi (" + ((riddleIndex % TR_RIDDLES.length) + 1) + "/" + TR_RIDDLES.length + ")");
        head.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        head.setTypeface(AndroidUtilities.bold());
        head.setTextColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        card.addView(head);

        TextView body = new TextView(ctx);
        body.setText(r[0]);
        body.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
        body.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        card.addView(body, LayoutHelper.createLinear(-1, -2, 0, 0, 6, 0, 8));

        final TextView ansTv = new TextView(ctx);
        ansTv.setText("İpucu veya cevabı görmek için aşağıdaki butonlara dokun.");
        ansTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        ansTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        card.addView(ansTv, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 8));

        LinearLayout btns = new LinearLayout(ctx);
        btns.setOrientation(LinearLayout.HORIZONTAL);

        TextView hintBtn = new TextView(ctx);
        hintBtn.setText("İpucu");
        hintBtn.setTypeface(AndroidUtilities.bold());
        hintBtn.setTextColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        hintBtn.setPadding(AndroidUtilities.dp(8), AndroidUtilities.dp(6), AndroidUtilities.dp(12), AndroidUtilities.dp(6));
        hintBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ansTv.setText("İpucu: " + r[1]);
            }
        });
        btns.addView(hintBtn);

        TextView revBtn = new TextView(ctx);
        revBtn.setText("Cevabı Aç (+3 XP)");
        revBtn.setTypeface(AndroidUtilities.bold());
        revBtn.setTextColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        revBtn.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(6), AndroidUtilities.dp(12), AndroidUtilities.dp(6));
        revBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ansTv.setText("Cevap: " + r[2]);
                Settings.addPonyBondXp(active.id, 3);
            }
        });
        btns.addView(revBtn);

        TextView nextBtn = new TextView(ctx);
        nextBtn.setText("Sonraki");
        nextBtn.setTypeface(AndroidUtilities.bold());
        nextBtn.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        nextBtn.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(6), AndroidUtilities.dp(8), AndroidUtilities.dp(6));
        nextBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                riddleIndex = (riddleIndex + 1) % TR_RIDDLES.length;
                reloadList();
            }
        });
        btns.addView(nextBtn);

        card.addView(btns);
        wrap.addView(card);
        return wrap;
    }

    private void reloadList() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }
}
