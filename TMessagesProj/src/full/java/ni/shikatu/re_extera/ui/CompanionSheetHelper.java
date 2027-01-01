package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.core.graphics.ColorUtils;
import ni.shikatu.re_extera.dev.DcBenchmarkFragment;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.AdditionalFragment;
import ni.shikatu.re_extera.settings.newui.CustomizationFragment;
import ni.shikatu.re_extera.utils.GhostMenuHelper;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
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
        void onRequestPlowSnow();
        void onRequestRainbowGust();
        void onRequestResetPositions();
    }

    public interface QuickSceneCallback {
        void onSignatureMove();
        void onRefreshScene();
        void onResetPositions();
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
        int barAccent = Theme.getColor(Theme.key_featuredStickers_addButton);
        bondBar.setProgressTintList(ColorStateList.valueOf(barAccent));
        bondBar.setProgressBackgroundTintList(ColorStateList.valueOf(Theme.multAlpha(barAccent, 0.20f)));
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
        root.addView(askRow, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 8));

        // 2b. One-tap Quick Prompt Chips tailored to this pony
        String[] quickPrompts = PonyCompanionData.getQuickPrompts(p.id);
        LinearLayout chipRow = new LinearLayout(ctx);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setGravity(Gravity.CENTER_VERTICAL);
        for (int i = 0; i < quickPrompts.length; i++) {
            final String qp = quickPrompts[i];
            TextView chip = new TextView(ctx);
            chip.setText(qp);
            chip.setGravity(Gravity.CENTER);
            chip.setSingleLine(true);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
            chip.setTypeface(AndroidUtilities.bold());
            chip.setTextColor(Theme.getColor(Theme.key_featuredStickers_addButton));
            chip.setPadding(AndroidUtilities.dp(8), AndroidUtilities.dp(6), AndroidUtilities.dp(8), AndroidUtilities.dp(6));
            GradientDrawable cbg = new GradientDrawable();
            cbg.setCornerRadius(AndroidUtilities.dp(10));
            cbg.setColor(Theme.multAlpha(Theme.getColor(Theme.key_featuredStickers_addButton), 0.12f));
            chip.setBackground(cbg);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String answer = PonyCompanionData.generateLocalReply(p, qp);
                    replyTv.setText(answer);
                    Settings.addPonyBondXp(p.id, 4);
                    bondTv.setText("Arkadaşlık Bağı: Seviye " + PonyCompanionData.getBondLevel(p.id)
                            + " / 10 (%" + PonyCompanionData.getBondProgressInLevel(p.id) + ")");
                    bondBar.setProgress(PonyCompanionData.getBondProgressInLevel(p.id));
                    if (callback != null) {
                        callback.onRequestSay(answer);
                    }
                }
            });
            chipRow.addView(chip, LayoutHelper.createLinear(0, -2, 1f, i == 0 ? 0 : 4, 0, i == quickPrompts.length - 1 ? 0 : 4, 0));
        }
        root.addView(chipRow, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 12));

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

        TextView quickSceneBtn = new TextView(ctx);
        quickSceneBtn.setText("Gardırop & Mevsim");
        quickSceneBtn.setGravity(Gravity.CENTER);
        quickSceneBtn.setTypeface(AndroidUtilities.bold());
        quickSceneBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.0f);
        quickSceneBtn.setTextColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        quickSceneBtn.setPadding(AndroidUtilities.dp(10), AndroidUtilities.dp(10), AndroidUtilities.dp(10), AndroidUtilities.dp(10));
        quickSceneBtn.setBackground(Theme.createRadSelectorDrawable(Theme.getColor(Theme.key_listSelector), 10, 10));
        quickSceneBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (sheetRef[0] != null) sheetRef[0].dismiss();
                showQuickSceneMenu(chat, p.id, new QuickSceneCallback() {
                    @Override
                    public void onSignatureMove() {
                        if (callback != null) callback.onRequestCelebrate();
                    }
                    @Override
                    public void onRefreshScene() {
                        if (callback != null) callback.onRequestCharacterChanged();
                    }
                    @Override
                    public void onResetPositions() {
                        if (callback != null) callback.onRequestResetPositions();
                    }
                });
            }
        });
        bottomRow.addView(quickSceneBtn, LayoutHelper.createLinear(0, -2, 1.1f, 2, 0, 2, 0));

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
        CharSequence[] items = new CharSequence[all.length + 2];
        int[] icons = new int[all.length + 2];
        for (int i = 0; i < all.length; i++) {
            items[i] = all[i].name + " — " + all[i].title;
            icons[i] = R.drawable.msg_fave;
        }
        items[all.length] = "Kardan Adamı ve Midilliyi Sıfırla";
        icons[all.length] = R.drawable.msg_reset;
        items[all.length + 1] = "Kardan Adam + Midilli Modunu Değiştir";
        icons[all.length + 1] = R.drawable.msg_settings;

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
                } else if (which == all.length) {
                    Settings.setSnowmanPos(-1f, -1f);
                    Settings.setPonyPos(-1f, -1f);
                    if (callback != null) {
                        callback.onRequestResetPositions();
                    }
                    BulletinFactory.of(chat).createSimpleBulletin(R.drawable.msg_reset, "Karakter konumları sıfırlandı").show();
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
                else if (actionIdx == 1) {
                    long did = chat.getDialogId();
                    if (did != 0) {
                        ChatNotesFragment.showNoteDialog(chat, did, resolveDialogTitleForNote(chat, did), null);
                    } else {
                        chat.presentFragment(new ChatNotesFragment());
                    }
                }
                else if (actionIdx == 2) chat.presentFragment(new BookmarksFragment());
                else showLiveChatSummaryDialog(chat, p);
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
                    if (cb != null) {
                        cb.onRequestRainbowGust();
                        cb.onRequestSay("Gökkuşağı rüzgârı!");
                    } else {
                        String m = PonyCompanionData.getMotivationLine(p);
                        BulletinFactory.of(chat).createSimpleBulletin(R.drawable.msg_speed, m).show();
                    }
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
                else {
                    if (cb != null) {
                        cb.onRequestPlowSnow();
                        cb.onRequestSay("Hadi bu karı güzelce temizleyeyim!");
                    } else {
                        showInfoCard(chat, p.name + " · Pratik Düzen İpucu",
                                "Düzenli aralıklarla Sohbet ve Kanal Temizliği ile kullanılmayan grupları ayıklayıp Yedekleme ve Sistem menüsünden şifreli yedek almak telefonunu rahatlatır.");
                    }
                }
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
                    showBreathingExerciseDialog(chat, p);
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
                    showTextFormatterStudio(chat, p);
                } else {
                    showInfoCard(chat, p.name + " · Günün Stil Önerisi",
                            "Koyu veya AMOLED temada STGRAM Gece Hayaleti ikonunu ve 6 köşeli kar kristalini birlikte kullanmak göz yormayan çok şık bir uyum sağlar.");
                }
                break;

            default:
                break;
        }
    }

    private static String resolveDialogTitleForNote(ChatActivity chat, long did) {
        try {
            MessagesController mc = MessagesController.getInstance(chat.getCurrentAccount());
            if (did > 0) {
                TLRPC.User u = mc.getUser(did);
                if (u != null && u.first_name != null) return u.first_name;
            } else if (did < 0) {
                TLRPC.Chat c = mc.getChat(-did);
                if (c != null && c.title != null) return c.title;
            }
        } catch (Throwable ignored) {}
        return "Sohbet " + did;
    }

    /**
     * Live chat quick summary card for Bilge Yildiz (open dialog ID, type, unread, note & vault status).
     */
    private static void showLiveChatSummaryDialog(final ChatActivity chat, PonyCompanionData.PonyProfile p) {
        final Context ctx = chat.getParentActivity();
        if (ctx == null) return;
        long did = chat.getDialogId();
        String typeLabel = did == 0 ? "Bilinmiyor" : (did > 0 ? "Kişisel Sohbet" : "Grup / Kanal");
        int unread = 0;
        String title = "";
        try {
            MessagesController mc = MessagesController.getInstance(chat.getCurrentAccount());
            if (did > 0) {
                TLRPC.User u = mc.getUser(did);
                if (u != null) title = u.first_name != null ? u.first_name : "";
            } else if (did < 0) {
                TLRPC.Chat c = mc.getChat(-did);
                if (c != null) {
                    typeLabel = c.broadcast ? "Kanal" : "Grup";
                    title = c.title != null ? c.title : "";
                }
            }
            TLRPC.Dialog dlg = mc.dialogs_dict.get(did);
            if (dlg != null) unread = dlg.unread_count;
        } catch (Throwable ignored) {}

        int visibleItems = 0;
        try {
            RecyclerListView lv = chat.getChatListView();
            if (lv != null) visibleItems = lv.getChildCount();
        } catch (Throwable ignored) {}

        String note = "";
        try { note = ChatNotesFragment.getNote(did); } catch (Throwable ignored) {}
        boolean hasNote = note != null && !note.trim().isEmpty();
        boolean locked = false;
        try { locked = ChatVaultFragment.isChatLocked(did); } catch (Throwable ignored) {}

        final StringBuilder sb = new StringBuilder();
        if (!title.isEmpty()) sb.append("Sohbet: ").append(title).append("\n");
        sb.append("Tür: ").append(typeLabel).append("\n");
        sb.append("Sohbet ID: ").append(did).append("\n");
        sb.append("Okunmamış Mesaj: ").append(unread).append("\n");
        sb.append("Ekranda Görünen Öğe: ").append(visibleItems).append("\n");
        sb.append("Kasa Kilidi: ").append(locked ? "Aktif (Kilitli)" : "Açık").append("\n");
        sb.append("Özel Not: ").append(hasNote ? "Var (" + note.trim().length() + " karakter)" : "Yok");
        final String summary = sb.toString();

        new AlertDialog.Builder(ctx)
                .setTitle(p.name + " · Canlı Sohbet Özeti")
                .setMessage(summary)
                .setPositiveButton("Tamam", null)
                .setNeutralButton("Kopyala", new AlertDialog.OnButtonClickListener() {
                    @Override
                    public void onClick(AlertDialog dialog, int which) {
                        if (AndroidUtilities.addToClipboard(summary)) {
                            BulletinFactory.of(chat).createCopyBulletin("Sohbet özeti kopyalandı").show();
                        }
                    }
                })
                .show();
    }

    /**
     * Elegant native BottomSheet text formatting studio for Safir Elmas.
     * Lets users wrap any text in Bold / Italic / Code / Quote / Strikethrough & copy instantly.
     */
    private static void showTextFormatterStudio(final ChatActivity chat, PonyCompanionData.PonyProfile p) {
        final Context ctx = chat.getParentActivity();
        if (ctx == null) return;
        final BottomSheet.Builder builder = new BottomSheet.Builder(ctx, true, chat.getResourceProvider());
        final BottomSheet[] sheetRef = new BottomSheet[1];

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(18));

        TextView head = new TextView(ctx);
        head.setText(p.name + " · Şık Metin Biçimlendir");
        head.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
        head.setTypeface(AndroidUtilities.bold());
        head.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        root.addView(head, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 6));

        TextView sub = new TextView(ctx);
        sub.setText("Metnini yazıp bir stil seç; Telegram Markdown biçimiyle panoya kopyalanır.");
        sub.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        sub.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        root.addView(sub, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 10));

        final EditText input = new EditText(ctx);
        input.setHint("Biçimlendirilecek metni yaz...");
        input.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        input.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        input.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        input.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(10));
        GradientDrawable ibg = new GradientDrawable();
        ibg.setCornerRadius(AndroidUtilities.dp(12));
        ibg.setStroke(Math.max(1, AndroidUtilities.dp(1)), Theme.getColor(Theme.key_divider));
        ibg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        input.setBackground(ibg);
        root.addView(input, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 10));

        final String[] styleNames = {"Kalın (**metin**)", "İtalik (__metin__)", "Eş Aralıklı Kod (`metin`)", "Alıntı (> metin)", "Üstü Çizili (~~metin~~)"};
        final String[] prefixes = {"**", "__", "`", "> ", "~~"};
        final String[] suffixes = {"**", "__", "`", "", "~~"};

        for (int i = 0; i < styleNames.length; i++) {
            final int idx = i;
            TextView btn = new TextView(ctx);
            btn.setText(styleNames[i]);
            btn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
            btn.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            btn.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(11), AndroidUtilities.dp(12), AndroidUtilities.dp(11));
            btn.setBackground(Theme.createRadSelectorDrawable(Theme.getColor(Theme.key_listSelector), 10, 10));
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String raw = input.getText().toString().trim();
                    if (raw.isEmpty()) {
                        BulletinFactory.of(chat).createSimpleBulletin(R.drawable.msg_info, "Önce bir metin yaz").show();
                        return;
                    }
                    String formatted = prefixes[idx] + raw + suffixes[idx];
                    if (AndroidUtilities.addToClipboard(formatted)) {
                        if (sheetRef[0] != null) sheetRef[0].dismiss();
                        BulletinFactory.of(chat).createCopyBulletin("Biçimli metin kopyalandı").show();
                    }
                }
            });
            root.addView(btn, LayoutHelper.createLinear(-1, -2, 0, 0, 1, 0, 1));
        }

        builder.setCustomView(root);
        sheetRef[0] = builder.create();
        chat.showDialog(sheetRef[0]);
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

    /**
     * Animated circular Canvas 4-4-4 breathing guide for Orman Melodisi (3 cycles = 36s).
     * Uses 100% Telegram Theme.key_* colors and zero raw Unicode emojis.
     */
    private static void showBreathingExerciseDialog(ChatActivity chat, PonyCompanionData.PonyProfile p) {
        final Context ctx = chat.getParentActivity();
        if (ctx == null) return;

        LinearLayout container = new LinearLayout(ctx);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setGravity(Gravity.CENTER_HORIZONTAL);
        container.setPadding(AndroidUtilities.dp(20), AndroidUtilities.dp(12), AndroidUtilities.dp(20), AndroidUtilities.dp(8));

        final TextView phaseLabel = new TextView(ctx);
        phaseLabel.setText("Hazır ol, sakin bir nefes al...");
        phaseLabel.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
        phaseLabel.setTypeface(AndroidUtilities.bold());
        phaseLabel.setGravity(Gravity.CENTER);
        phaseLabel.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        container.addView(phaseLabel, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 10));

        final long startMs = SystemClock.uptimeMillis();
        final View ringView = new View(ctx) {
            private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final RectF arcRect = new RectF();
            private boolean finished = false;
            private String lastPhaseText = "";

            {
                ringPaint.setStyle(Paint.Style.STROKE);
                ringPaint.setStrokeCap(Paint.Cap.ROUND);
                textPaint.setTypeface(AndroidUtilities.bold());
                textPaint.setTextAlign(Paint.Align.CENTER);
            }

            private void setPhaseOnce(String msg) {
                if (!msg.equals(lastPhaseText)) {
                    lastPhaseText = msg;
                    phaseLabel.setText(msg);
                }
            }

            @Override
            protected void onDraw(Canvas canvas) {
                int w = getWidth();
                int h = getHeight();
                if (w <= 0 || h <= 0) return;

                float elapsedSec = (SystemClock.uptimeMillis() - startMs) / 1000.0f;
                final float totalSec = 36.0f; // 3 cycles x 12s (4s inhale, 4s hold, 4s exhale)
                float cx = w * 0.5f;
                float cy = h * 0.5f;
                float maxR = Math.min(w, h) * 0.41f;
                float minR = maxR * 0.46f;

                int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
                int gray = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);
                int textCol = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);

                String centerText;
                float curR;
                float phaseFrac;
                if (elapsedSec >= totalSec) {
                    finished = true;
                    curR = maxR * 0.72f;
                    phaseFrac = 1.0f;
                    centerText = "Tamamlandı";
                    setPhaseOnce("Harika. 3 döngü tamamlandı, şimdi daha sakinsin.");
                } else {
                    int cycle = ((int) (elapsedSec / 12.0f)) + 1;
                    float inCycle = elapsedSec % 12.0f;
                    if (inCycle < 4.0f) {
                        phaseFrac = inCycle / 4.0f;
                        float eased = 0.5f - 0.5f * (float) Math.cos(phaseFrac * Math.PI);
                        curR = minR + (maxR - minR) * eased;
                        int secLeft = Math.max(1, 4 - (int) inCycle);
                        centerText = "Al · " + secLeft;
                        setPhaseOnce("Döngü " + cycle + "/3 — Burnundan yavaşça nefes al");
                    } else if (inCycle < 8.0f) {
                        phaseFrac = (inCycle - 4.0f) / 4.0f;
                        float gentle = 0.03f * (float) Math.sin(phaseFrac * Math.PI * 2.0f);
                        curR = maxR * (1.0f + gentle);
                        int secLeft = Math.max(1, 4 - (int) (inCycle - 4.0f));
                        centerText = "Tut · " + secLeft;
                        setPhaseOnce("Döngü " + cycle + "/3 — Nefesini sakinçe tut");
                    } else {
                        phaseFrac = (inCycle - 8.0f) / 4.0f;
                        float eased = 0.5f - 0.5f * (float) Math.cos(phaseFrac * Math.PI);
                        curR = maxR - (maxR - minR) * eased;
                        int secLeft = Math.max(1, 4 - (int) (inCycle - 8.0f));
                        centerText = "Ver · " + secLeft;
                        setPhaseOnce("Döngü " + cycle + "/3 — Ağzından yumuşakça ver");
                    }
                }

                // Soft outer track
                ringPaint.setColor(Theme.multAlpha(gray, 0.22f));
                ringPaint.setStrokeWidth(AndroidUtilities.dpf2(6f));
                canvas.drawCircle(cx, cy, maxR, ringPaint);

                // Phase progress arc
                arcRect.set(cx - maxR, cy - maxR, cx + maxR, cy + maxR);
                ringPaint.setColor(accent);
                ringPaint.setStrokeWidth(AndroidUtilities.dpf2(6f));
                canvas.drawArc(arcRect, -90f, phaseFrac * 360f, false, ringPaint);

                // Soft pulsing inner circle
                fillPaint.setColor(ColorUtils.setAlphaComponent(accent, 42));
                canvas.drawCircle(cx, cy, curR * 1.08f, fillPaint);
                fillPaint.setColor(ColorUtils.setAlphaComponent(accent, 96));
                canvas.drawCircle(cx, cy, curR * 0.88f, fillPaint);

                textPaint.setTextSize(AndroidUtilities.dpf2(18f));
                textPaint.setColor(textCol);
                Paint.FontMetrics fm = textPaint.getFontMetrics();
                canvas.drawText(centerText, cx, cy - (fm.ascent + fm.descent) * 0.5f, textPaint);

                if (!finished && getWindowVisibility() == View.VISIBLE) {
                    postInvalidateOnAnimation();
                }
            }
        };
        container.addView(ringView, LayoutHelper.createLinear(180, 180, Gravity.CENTER_HORIZONTAL, 0, 6, 0, 8));

        TextView noteTv = new TextView(ctx);
        noteTv.setText("Omuzlarını gevşet ve dairenin ritmini takip et.");
        noteTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        noteTv.setGravity(Gravity.CENTER);
        noteTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        container.addView(noteTv, LayoutHelper.createLinear(-1, -2, 0, 4, 0, 4, 4));

        new AlertDialog.Builder(ctx)
                .setTitle(p.name + " · 4-4-4 Nefes Rehberi")
                .setView(container)
                .setPositiveButton("Tamam", null)
                .show();
    }

    public static void showQuickSceneMenu(
            final ChatActivity chat,
            final int ponyId,
            final QuickSceneCallback cb
    ) {
        if (chat == null || chat.getParentActivity() == null) return;
        final Context ctx = chat.getParentActivity();
        final PonyCompanionData.PonyProfile p = PonyCompanionData.getProfile(ponyId);
        int curAcc = Settings.getPonyAccessory(ponyId);
        int curMood = Settings.getCompanionMoodMode();
        int curSeason = Settings.getSceneSeason();
        int curStyle = Settings.getCompanionReactionStyle();
        boolean dualOn = Settings.getCompanionMode() == 4;

        CharSequence[] items = new CharSequence[]{
                "Özel İmza Hareketini Oynat (Çift Dokunuş)",
                "Gardırop: " + CompanionWardrobe.ACCESSORY_NAMES[curAcc],
                "Ruh Hâli: " + CompanionWardrobe.MOOD_NAMES[curMood],
                "Mevsim Sahnesi: " + SeasonWeatherEngine.SEASON_NAMES[curSeason],
                dualOn ? "İkili Arkadaş Modu: Açık (İkinci Dostu Seç)" : "İkili Arkadaş Modunu Aç (2 Midilli Birlikte)",
                "Tepki Stili: " + CompanionWardrobe.REACTION_STYLE_NAMES[curStyle],
                "Konumları Varsayılana Sıfırla",
                "Karakter ve Hava Sahnesini Uyut (Kapat)",
                "Tam Arkadaş ve Sahne Stüdyosunu Aç"
        };
        int[] icons = new int[]{
                R.drawable.msg_fave,
                R.drawable.msg_photos,
                R.drawable.input_smile,
                R.drawable.msg_theme,
                R.drawable.msg_contacts,
                R.drawable.msg_notifications,
                R.drawable.msg_reset,
                R.drawable.msg_clear,
                R.drawable.msg_settings
        };

        BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, chat.getResourceProvider());
        b.setTitle(p.name + " · Hızlı Sahne ve Gardırop", true);
        b.setItems(items, icons, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                if (which == 0) {
                    if (cb != null) cb.onSignatureMove();
                } else if (which == 1) {
                    showWardrobePicker(chat, ponyId, cb);
                } else if (which == 2) {
                    showMoodPicker(chat, cb);
                } else if (which == 3) {
                    showSeasonPicker(chat, cb);
                } else if (which == 4) {
                    showDualPartnerPicker(chat, cb);
                } else if (which == 5) {
                    showReactionStylePicker(chat, cb);
                } else if (which == 6) {
                    if (cb != null) cb.onResetPositions();
                    BulletinFactory.of(chat).createSimpleBulletin(R.drawable.msg_reset, "Konumlar sıfırlandı").show();
                } else if (which == 7) {
                    Settings.setCompanionMode(3);
                    Settings.setSceneSeason(0);
                    if (cb != null) cb.onRefreshScene();
                    BulletinFactory.of(chat).createSimpleBulletin(R.drawable.msg_info, "Sahne uyku moduna alındı").show();
                } else if (which == 8) {
                    chat.presentFragment(new CompanionStudioFragment());
                }
            }
        });
        chat.showDialog(b.create());
    }

    private static void showWardrobePicker(final ChatActivity chat, final int ponyId, final QuickSceneCallback cb) {
        Context ctx = chat.getParentActivity();
        if (ctx == null) return;
        int[] icons = new int[CompanionWardrobe.ACCESSORY_NAMES.length];
        for (int i = 0; i < icons.length; i++) icons[i] = i == 0 ? R.drawable.msg_clear : R.drawable.msg_fave;
        BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, chat.getResourceProvider());
        b.setTitle("Gardırop — 12 Aksesuar Seç", true);
        b.setItems(CompanionWardrobe.ACCESSORY_NAMES, icons, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface d, int which) {
                Settings.setCompanionAccessory(which);
                Settings.setPonyAccessory(ponyId, which);
                if (cb != null) cb.onRefreshScene();
                BulletinFactory.of(chat).createSimpleBulletin(R.drawable.msg_fave,
                        "Giydirildi: " + CompanionWardrobe.ACCESSORY_NAMES[which]).show();
            }
        });
        chat.showDialog(b.create());
    }

    private static void showMoodPicker(final ChatActivity chat, final QuickSceneCallback cb) {
        Context ctx = chat.getParentActivity();
        if (ctx == null) return;
        int[] icons = new int[CompanionWardrobe.MOOD_NAMES.length];
        for (int i = 0; i < icons.length; i++) icons[i] = i == 0 ? R.drawable.msg_speed : R.drawable.input_smile;
        BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, chat.getResourceProvider());
        b.setTitle("Ruh Hâli (16 Duygu Durumu)", true);
        b.setItems(CompanionWardrobe.MOOD_NAMES, icons, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface d, int which) {
                Settings.setCompanionMoodMode(which);
                if (cb != null) cb.onRefreshScene();
                BulletinFactory.of(chat).createSimpleBulletin(R.drawable.input_smile,
                        "Ruh hâli: " + CompanionWardrobe.MOOD_NAMES[which]).show();
            }
        });
        chat.showDialog(b.create());
    }

    private static void showSeasonPicker(final ChatActivity chat, final QuickSceneCallback cb) {
        Context ctx = chat.getParentActivity();
        if (ctx == null) return;
        int[] icons = new int[SeasonWeatherEngine.SEASON_NAMES.length];
        for (int i = 0; i < icons.length; i++) icons[i] = i == 0 ? R.drawable.msg_clear : R.drawable.msg_theme;
        BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, chat.getResourceProvider());
        b.setTitle("8 Mevsim ve Hava Sahnesi", true);
        b.setItems(SeasonWeatherEngine.SEASON_NAMES, icons, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface d, int which) {
                Settings.setSceneSeason(which);
                if (cb != null) cb.onRefreshScene();
                BulletinFactory.of(chat).createSimpleBulletin(R.drawable.msg_theme,
                        "Atmosfer: " + SeasonWeatherEngine.SEASON_NAMES[which]).show();
            }
        });
        chat.showDialog(b.create());
    }

    private static void showDualPartnerPicker(final ChatActivity chat, final QuickSceneCallback cb) {
        Context ctx = chat.getParentActivity();
        if (ctx == null) return;
        final PonyCompanionData.PonyProfile[] all = PonyCompanionData.getAllProfiles();
        CharSequence[] items = new CharSequence[all.length + 1];
        int[] icons = new int[all.length + 1];
        for (int i = 0; i < all.length; i++) {
            items[i] = "İkinci Dost: " + all[i].name + " (" + all[i].title + ")";
            icons[i] = R.drawable.msg_contacts;
        }
        items[all.length] = "İkili Modu Kapat (Tek Midilliye Dön)";
        icons[all.length] = R.drawable.msg_clear;
        BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, chat.getResourceProvider());
        b.setTitle("İkili Arkadaş Modu — İkinci Dostu Seç", true);
        b.setItems(items, icons, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface d, int which) {
                if (which >= 0 && which < all.length) {
                    if (which == Settings.getActivePonyId()) {
                        Settings.setActivePonyId((which + 1) % all.length);
                    }
                    Settings.setSecondaryPonyId(which);
                    Settings.setCompanionMode(4);
                    BulletinFactory.of(chat).createSimpleBulletin(R.drawable.msg_contacts,
                            "İkili Mod aktif: " + PonyCompanionData.getProfile(Settings.getActivePonyId()).name
                                    + " + " + all[which].name).show();
                } else {
                    Settings.setCompanionMode(2);
                }
                if (cb != null) cb.onRefreshScene();
            }
        });
        chat.showDialog(b.create());
    }

    private static void showReactionStylePicker(final ChatActivity chat, final QuickSceneCallback cb) {
        Context ctx = chat.getParentActivity();
        if (ctx == null) return;
        int[] icons = {R.drawable.msg_fave, R.drawable.input_smile, R.drawable.msg_info, R.drawable.msg_notifications};
        BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, chat.getResourceProvider());
        b.setTitle("Karakter Tepki Sunum Stili", true);
        b.setItems(CompanionWardrobe.REACTION_STYLE_NAMES, icons, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface d, int which) {
                Settings.setCompanionReactionStyle(which);
                if (cb != null) cb.onRefreshScene();
                BulletinFactory.of(chat).createSimpleBulletin(R.drawable.msg_notifications,
                        CompanionWardrobe.REACTION_STYLE_NAMES[which]).show();
            }
        });
        chat.showDialog(b.create());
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
                int acc = Settings.getPonyAccessory(p.id);
                int mood = Settings.getCompanionMoodMode();
                renderer.drawPony(canvas, p, cx, feetY, 0.92f, 1f, t, t * 2.5f, 0.25f, flap,
                        (float) Math.sin(t * 1.4f) * 4f, 0f, 0f, 0.8f, false, false, false,
                        acc, mood > 0 ? mood : CompanionWardrobe.MOOD_CHEERFUL, 0.85f, false);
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
