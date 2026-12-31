package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Canvas;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import ni.shikatu.re_extera.dev.DcBenchmarkFragment;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.AdditionalFragment;
import ni.shikatu.re_extera.settings.newui.CustomizationFragment;
import ni.shikatu.re_extera.utils.GhostMenuHelper;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import com.exteragram.messenger.appicons.ui.AppIconsActivity;

/**
 * Interactive Telegram-native AI Companion Panel for the 6 pony characters.
 * 100% on-device private replies, real role-based TEStgram actions, bond XP bar,
 * zero raw Unicode emojis and 100% Theme.key_* colors.
 */
public final class CompanionSheetHelper {
    public interface CompanionCallback {
        void onRequestCelebrate();
        void onRequestSay(String text);
        void onRequestCharacterChanged();
    }

    private CompanionSheetHelper() {}

    public static void showCompanionPanel(
            final ChatActivity chat,
            final int ponyId,
            final CompanionCallback callback
    ) {
        if (chat == null || chat.getParentActivity() == null) {
            return;
        }
        final Context ctx = chat.getParentActivity();
        final PonyCompanionData.PonyProfile p = PonyCompanionData.getProfile(ponyId);
        Settings.addPonyBondXp(p.id, 3);

        final BottomSheet.Builder builder = new BottomSheet.Builder(ctx, true, chat.getResourceProvider());
        final BottomSheet[] sheetRef = new BottomSheet[1];

        ScrollView scroll = new ScrollView(ctx);
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(14), AndroidUtilities.dp(16), AndroidUtilities.dp(18));

        // 1. Header Card with Live Animated Character Preview
        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(10));
        GradientDrawable hbg = new GradientDrawable();
        hbg.setCornerRadius(AndroidUtilities.dp(16));
        hbg.setColor(Theme.multAlpha(Theme.getColor(Theme.key_featuredStickers_addButton), 0.10f));
        header.setBackground(hbg);

        final View preview = createAnimatedMiniPreview(ctx, p);
        header.addView(preview, LayoutHelper.createLinear(68, 68, 0, 0, 0, 12, 0));

        LinearLayout meta = new LinearLayout(ctx);
        meta.setOrientation(LinearLayout.VERTICAL);

        TextView nameTv = new TextView(ctx);
        nameTv.setText(p.name);
        nameTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17f);
        nameTv.setTypeface(AndroidUtilities.bold());
        nameTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        meta.addView(nameTv, LayoutHelper.createLinear(-1, -2));

        TextView roleTv = new TextView(ctx);
        roleTv.setText(p.title + " · " + p.species);
        roleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
        roleTv.setTypeface(AndroidUtilities.bold());
        roleTv.setTextColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        meta.addView(roleTv, LayoutHelper.createLinear(-1, -2, 0, 0, 2, 0, 0));

        TextView descTv = new TextView(ctx);
        descTv.setText(p.roleSummary);
        descTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
        descTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        meta.addView(descTv, LayoutHelper.createLinear(-1, -2, 0, 0, 3, 0, 0));

        int lvl = PonyCompanionData.getBondLevel(p.id);
        int pct = PonyCompanionData.getBondProgressInLevel(p.id);
        final TextView bondTv = new TextView(ctx);
        bondTv.setText("Arkadaşlık Bağı: Seviye " + lvl + " / 10 (%" + pct + ")");
        bondTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f);
        bondTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        meta.addView(bondTv, LayoutHelper.createLinear(-1, -2, 0, 0, 6, 0, 2));

        final ProgressBar bondBar = new ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal);
        bondBar.setMax(100);
        bondBar.setProgress(pct);
        meta.addView(bondBar, LayoutHelper.createLinear(-1, 6));

        header.addView(meta, LayoutHelper.createLinear(0, -2, 1f));
        root.addView(header, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 12));

        // 2. Private On-Device AI Reply Box
        final TextView replyTv = new TextView(ctx);
        replyTv.setText(PonyCompanionData.pickContextualLine(p, "time"));
        replyTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
        replyTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        replyTv.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(10));
        GradientDrawable rbg = new GradientDrawable();
        rbg.setCornerRadius(AndroidUtilities.dp(12));
        rbg.setColor(Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText), 0.10f));
        replyTv.setBackground(rbg);
        root.addView(replyTv, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 8));

        LinearLayout askRow = new LinearLayout(ctx);
        askRow.setOrientation(LinearLayout.HORIZONTAL);
        askRow.setGravity(Gravity.CENTER_VERTICAL);

        final EditText input = new EditText(ctx);
        input.setHint(p.name + " ile sohbet et (yerel AI)...");
        input.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        input.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        input.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(8), AndroidUtilities.dp(12), AndroidUtilities.dp(8));
        GradientDrawable ibg = new GradientDrawable();
        ibg.setCornerRadius(AndroidUtilities.dp(12));
        ibg.setStroke(Math.max(1, AndroidUtilities.dp(1)), Theme.getColor(Theme.key_divider));
        ibg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        input.setBackground(ibg);
        askRow.addView(input, LayoutHelper.createLinear(0, 42, 1f, 0, 0, 8, 0));

        TextView sendBtn = new TextView(ctx);
        sendBtn.setText("Sor");
        sendBtn.setGravity(Gravity.CENTER);
        sendBtn.setTypeface(AndroidUtilities.bold());
        sendBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
        sendBtn.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
        sendBtn.setPadding(AndroidUtilities.dp(16), 0, AndroidUtilities.dp(16), 0);
        GradientDrawable sbg = new GradientDrawable();
        sbg.setCornerRadius(AndroidUtilities.dp(12));
        sbg.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        sendBtn.setBackground(sbg);
        sendBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String q = input.getText().toString().trim();
                if (q.isEmpty()) {
                    q = "motivasyon";
                }
                String answer = PonyCompanionData.generateLocalReply(p, q);
                replyTv.setText(answer);
                input.setText("");
                Settings.addPonyBondXp(p.id, 5);
                bondTv.setText("Arkadaşlık Bağı: Seviye " + PonyCompanionData.getBondLevel(p.id)
                        + " / 10 (%" + PonyCompanionData.getBondProgressInLevel(p.id) + ")");
                bondBar.setProgress(PonyCompanionData.getBondProgressInLevel(p.id));
                if (callback != null) {
                    callback.onRequestSay(answer);
                }
            }
        });
        askRow.addView(sendBtn, LayoutHelper.createLinear(-2, 42));
        root.addView(askRow, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 14));

        // 3. Role-specific Real TEStgram Helper Actions
        TextView actionsHead = new TextView(ctx);
        actionsHead.setText("Rol Yetenekleri ve Hızlı Yardımlar");
        actionsHead.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
        actionsHead.setTypeface(AndroidUtilities.bold());
        actionsHead.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader));
        root.addView(actionsHead, LayoutHelper.createLinear(-1, -2, 0, 2, 0, 0, 6));

        for (int i = 0; i < p.actionLabels.length; i++) {
            final int actIdx = i;
            TextView btn = new TextView(ctx);
            btn.setText(p.actionLabels[i]);
            btn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
            btn.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            btn.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(11), AndroidUtilities.dp(12), AndroidUtilities.dp(11));
            btn.setBackground(Theme.createRadSelectorDrawable(Theme.getColor(Theme.key_listSelector), 10, 10));
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (sheetRef[0] != null) sheetRef[0].dismiss();
                    runRoleAction(chat, p, actIdx, callback);
                }
            });
            root.addView(btn, LayoutHelper.createLinear(-1, -2, 0, 0, 1, 0, 1));
        }

        // 4. Switch Character / Companion Studio shortcut
        LinearLayout bottomRow = new LinearLayout(ctx);
        bottomRow.setOrientation(LinearLayout.HORIZONTAL);
        bottomRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView switchBtn = new TextView(ctx);
        switchBtn.setText("Arkadaş Değiştir");
        switchBtn.setGravity(Gravity.CENTER);
        switchBtn.setTypeface(AndroidUtilities.bold());
        switchBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        switchBtn.setTextColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        switchBtn.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(10));
        switchBtn.setBackground(Theme.createRadSelectorDrawable(Theme.getColor(Theme.key_listSelector), 10, 10));
        switchBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (sheetRef[0] != null) sheetRef[0].dismiss();
                showQuickCharacterPicker(chat, callback);
            }
        });
        bottomRow.addView(switchBtn, LayoutHelper.createLinear(0, -2, 1f, 0, 0, 4, 0));

        TextView studioBtn = new TextView(ctx);
        studioBtn.setText("Arkadaş Stüdyosu");
        studioBtn.setGravity(Gravity.CENTER);
        studioBtn.setTypeface(AndroidUtilities.bold());
        studioBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        studioBtn.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        studioBtn.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(10));
        studioBtn.setBackground(Theme.createRadSelectorDrawable(Theme.getColor(Theme.key_listSelector), 10, 10));
        studioBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (sheetRef[0] != null) sheetRef[0].dismiss();
                chat.presentFragment(new CompanionStudioFragment());
            }
        });
        bottomRow.addView(studioBtn, LayoutHelper.createLinear(0, -2, 1f, 4, 0, 0, 0));

        root.addView(bottomRow, LayoutHelper.createLinear(-1, -2, 0, 0, 10, 0, 0));
        scroll.addView(root);

        builder.setCustomView(scroll);
        sheetRef[0] = builder.create();
        chat.showDialog(sheetRef[0]);
    }

    public static void showQuickCharacterPicker(final ChatActivity chat, final CompanionCallback callback) {
        if (chat == null || chat.getParentActivity() == null) return;
        Context ctx = chat.getParentActivity();
        PonyCompanionData.PonyProfile[] all = PonyCompanionData.getAllProfiles();
        CharSequence[] items = new CharSequence[all.length + 1];
        int[] icons = new int[all.length + 1];
        for (int i = 0; i < all.length; i++) {
            items[i] = all[i].name + " — " + all[i].title;
            icons[i] = R.drawable.msg_fave;
        }
        items[all.length] = "Kardan Adam + Midilli Modunu Değiştir";
        icons[all.length] = R.drawable.msg_settings;

        BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, chat.getResourceProvider());
        b.setTitle("Sohbet Arkadaşını Seç", true);
        b.setItems(items, icons, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                if (which >= 0 && which < all.length) {
                    Settings.setActivePonyId(which);
                    if (Settings.getCompanionMode() == 1 || Settings.getCompanionMode() == 3) {
                        Settings.setCompanionMode(0);
                    }
                    if (callback != null) {
                        callback.onRequestCharacterChanged();
                        callback.onRequestSay("Selam! Artık seninle buradayım.");
                    }
                    BulletinFactory.of(chat).createSimpleBulletin(R.drawable.msg_fave, all[which].name + " sohbete katıldı!").show();
                } else {
                    chat.presentFragment(new CompanionStudioFragment());
                }
            }
        });
        chat.showDialog(b.create());
    }

    private static void runRoleAction(ChatActivity chat, PonyCompanionData.PonyProfile p, int actionIdx, CompanionCallback cb) {
        Context ctx = chat.getParentActivity();
        if (ctx == null) return;
        Settings.addPonyBondXp(p.id, 4);

        switch (p.id) {
            case PonyCompanionData.PONY_TWILIGHT:
                if (actionIdx == 0) chat.presentFragment(new ChatStatsFragment());
                else if (actionIdx == 1) chat.presentFragment(new ChatNotesFragment());
                else if (actionIdx == 2) chat.presentFragment(new BookmarksFragment());
                else showInfoCard(chat, p.name + " · Bilgi Kartı",
                        "TEStgram üzerinde uzun basma ile sohbet sabitleyebilir, sürüklenebilir > ve @ butonlarını istediğin köşeye taşıyabilir ve tüm verilerini AES-256-GCM şifreli .stgram dosyası olarak yedekleyebilirsin.");
                break;

            case PonyCompanionData.PONY_RAINBOW:
                if (actionIdx == 0) {
                    if (chat.getDialogId() != 0) {
                        try {
                            ChatActivityJumpHelper.jumpToFirst(chat);
                        } catch (Throwable ignored) {
                            chat.scrollToMessageId(1, 0, true, 0, true, 0);
                        }
                    }
                } else if (actionIdx == 1) {
                    chat.presentFragment(new UnreadHubFragment());
                } else if (actionIdx == 2) {
                    chat.presentFragment(new DcBenchmarkFragment());
                } else {
                    String m = PonyCompanionData.getMotivationLine(p);
                    if (cb != null) cb.onRequestSay(m);
                    BulletinFactory.of(chat).createSimpleBulletin(R.drawable.msg_speed, m).show();
                }
                break;

            case PonyCompanionData.PONY_PINKIE:
                if (actionIdx == 0) chat.presentFragment(new QuickRepliesFragment());
                else if (actionIdx == 1) {
                    if (cb != null) {
                        cb.onRequestCelebrate();
                        cb.onRequestSay("Yaşasın! Kutlama başlasın.");
                    }
                } else if (actionIdx == 2) {
                    String m = PonyCompanionData.getMotivationLine(p);
                    if (cb != null) cb.onRequestSay(m);
                    BulletinFactory.of(chat).createSimpleBulletin(R.drawable.msg_fave, m).show();
                } else {
                    String opener = "Sohbet açıcı: \"Bugün seni en çok gülümseten küçük şey neydi?\"";
                    if (cb != null) cb.onRequestSay(opener);
                    showInfoCard(chat, p.name + " · Sohbet Açıcı", opener);
                }
                break;

            case PonyCompanionData.PONY_APPLEJACK:
                if (actionIdx == 0) chat.presentFragment(new UnreadHubFragment());
                else if (actionIdx == 1) chat.presentFragment(new ChatCleanerFragment());
                else if (actionIdx == 2) chat.presentFragment(new AdditionalFragment());
                else showInfoCard(chat, p.name + " · Pratik Düzen İpucu",
                        "Düzenli aralıklarla Sohbet ve Kanal Temizliği ile kullanılmayan grupları ayıklayıp Yedekleme ve Sistem menüsünden şifreli yedek almak telefonunu rahatlatır.");
                break;

            case PonyCompanionData.PONY_FLUTTERSHY:
                if (actionIdx == 0) {
                    boolean next = !Settings.getGhostModeEnabledGlobal();
                    Settings.setGhostModeEnabledGlobal(next);
                    GhostMenuHelper.syncOnlineStatus();
                    GhostMenuHelper.notifyGhostStateChanged();
                    NotificationCenter.getInstance(chat.getCurrentAccount()).postNotificationName(NotificationCenter.mainUserInfoChanged);
                    BulletinFactory.of(chat).createSimpleBulletin(R.drawable.msg_secret, next ? "Hayalet Modu açıldı" : "Hayalet Modu kapatıldı").show();
                } else if (actionIdx == 1) {
                    chat.presentFragment(new FocusScheduleFragment());
                } else if (actionIdx == 2) {
                    chat.presentFragment(new PrivacyCenterFragment());
                } else {
                    showInfoCard(chat, p.name + " · 4-4-4 Nefes Rehberi",
                            "1. Burnundan 4 saniye yavaşça nefes al.\n2. Nefesini 4 saniye sakinçe tut.\n3. Ağzından 4 saniye yumuşakça ver.\n4. Bunu 3 kez tekrarla; omuzların gevşeyecek.");
                }
                break;

            case PonyCompanionData.PONY_RARITY:
                if (actionIdx == 0) chat.presentFragment(new CustomizationFragment());
                else if (actionIdx == 1) {
                    try {
                        chat.presentFragment(new AppIconsActivity());
                    } catch (Throwable ignored) {
                        chat.presentFragment(new CustomizationFragment());
                    }
                } else if (actionIdx == 2) {
                    chat.presentFragment(new QuickRepliesFragment());
                } else {
                    showInfoCard(chat, p.name + " · Günün Stil Önerisi",
                            "Koyu veya AMOLED temada STGRAM Gece Hayaleti ikonunu ve 6 köşeli kar kristalini birlikte kullanmak göz yormayan çok şık bir uyum sağlar.");
                }
                break;

            default:
                break;
        }
    }

    private static void showInfoCard(ChatActivity chat, String title, String message) {
        Context ctx = chat.getParentActivity();
        if (ctx == null) return;
        new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("Tamam", null)
                .show();
    }

    private static View createAnimatedMiniPreview(Context ctx, final PonyCompanionData.PonyProfile p) {
        final PonyCompanionRenderer renderer = new PonyCompanionRenderer();
        final long startMs = System.currentTimeMillis();
        return new View(ctx) {
            @Override
            protected void onDraw(Canvas canvas) {
                float t = (System.currentTimeMillis() - startMs) / 1000.0f;
                float cx = getWidth() * 0.5f;
                float feetY = getHeight() * 0.88f;
                float flap = p.hasWings ? (float) Math.sin(t * 5.8f) * 20f : 0f;
                renderer.drawPony(canvas, p, cx, feetY, 0.92f, 1f, t, t * 2.5f, 0.25f, flap, (float) Math.sin(t * 1.4f) * 4f, 0f, 0f, 0.8f, false, false);
                if (getWindowVisibility() == View.VISIBLE) {
                    postInvalidateOnAnimation();
                }
            }
        };
    }

    private static final class ChatActivityJumpHelper {
        static void jumpToFirst(ChatActivity chat) {
            chat.scrollToMessageId(1, 0, true, 0, true, 0);
        }
    }
}
