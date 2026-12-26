package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.text.InputType;
import android.view.View;
import android.widget.FrameLayout;
import java.util.ArrayList;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * Otomatik Yanıtlayıcı / Meşgul Modu (Auto-Reply Settings).
 * Disabled by default; includes cooldown & anti-loop protection (never replies to groups/bots/self).
 */
public class AutoReplyFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 1;
    private static final int ID_ENABLED = 2;
    private static final int ID_MESSAGE = 3;
    private static final int ID_KEYWORD = 4;
    private static final int ID_COOLDOWN = 5;
    private static final int ID_ONLY_PRIVATE = 6;
    private static final java.util.concurrent.ConcurrentHashMap<Long, Long> LAST_SENT = new java.util.concurrent.ConcurrentHashMap<>();

    public static void maybeHandleIncoming(final int account, final long did, org.telegram.tgnet.TLRPC.Message msg, String text) {
        if (!Settings.getAutoReplyEnabled() || msg == null || msg.out || did == 0) return;
        if (msg instanceof org.telegram.tgnet.TLRPC.TL_messageService) return;
        try {
            long selfId = org.telegram.messenger.UserConfig.getInstance(account).getClientUserId();
            if (did == selfId) return;
            if (Settings.getAutoReplyPrivateOnly() && did < 0) return;
            if (did > 0) {
                org.telegram.tgnet.TLRPC.User u = org.telegram.messenger.MessagesController.getInstance(account).getUser(did);
                if (u != null && (u.bot || u.self || u.support)) return;
            }
            int nowSec = org.telegram.tgnet.ConnectionsManager.getInstance(account).getCurrentTime();
            if (msg.date > 0 && Math.abs(nowSec - msg.date) > 60) return;
            String reply = Settings.getAutoReplyText();
            if (reply == null || reply.trim().isEmpty()) return;
            String kw = Settings.getAutoReplyKeyword();
            if (kw != null && !kw.trim().isEmpty()) {
                String safeText = text != null ? text.toLowerCase(java.util.Locale.ROOT) : "";
                if (!safeText.contains(kw.trim().toLowerCase(java.util.Locale.ROOT))) return;
            }
            long nowMs = System.currentTimeMillis();
            long cooldownMs = Math.max(1, Settings.getAutoReplyCooldownMin()) * 60000L;
            Long prev = LAST_SENT.get(did);
            if (prev != null && (nowMs - prev) < cooldownMs) return;
            LAST_SENT.put(did, nowMs);
            final String outText = reply.trim();
            org.telegram.messenger.AndroidUtilities.runOnUIThread(() -> {
                try {
                    org.telegram.messenger.SendMessagesHelper.getInstance(account).sendMessage(
                            org.telegram.messenger.SendMessagesHelper.SendMessageParams.of(outText, did)
                    );
                } catch (Throwable ignored) {}
            }, 1200);
        } catch (Throwable ignored) {}
    }

    @Override
    public String getTitle() {
        return "Otomatik Yanıtlayıcı";
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity();
        boolean on = Settings.getAutoReplyEnabled();
        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_BOLT,
                    "Meşgul Modu & Oto-Yanıt",
                    on ? ("Soğuma süresi: " + Settings.getAutoReplyCooldownMin() + " dk · Anti-döngü korumalı") : "Müsait olmadığınızda özel mesajlara otomatik yanıt hazırlar",
                    on ? "AKTİF" : "KAPALI",
                    on ? 0xFF145A32 : 0xFF2C3E50,
                    on ? 0xFF239B56 : 0xFF4A607A
            )).setTransparent(true));
        }

        items.add(UItem.asHeader("Yanıt Kuralları"));
        items.add(UItem.asCheck(ID_ENABLED, "Otomatik yanıtlayıcıyı aç").setChecked(on));
        items.add(UItem.asCheck(ID_ONLY_PRIVATE, "Sadece özel sohbetlerde çalış (Grup/Bot hariç)").setChecked(Settings.getAutoReplyPrivateOnly()));
        String msg = Settings.getAutoReplyText();
        String preview = msg.length() > 36 ? msg.substring(0, 33) + "..." : msg;
        items.add(UItem.asButton(ID_MESSAGE, R.drawable.msg_edit, "Otomatik Yanıt Metni", preview));
        String kw = Settings.getAutoReplyKeyword();
        items.add(UItem.asButton(ID_KEYWORD, R.drawable.msg_search, "Tetikleyici Kelime (İsteğe bağlı)", kw.isEmpty() ? "Tüm mesajlar" : kw));
        items.add(UItem.asButton(ID_COOLDOWN, R.drawable.msg_recent, "Aynı Kişiye Bekleme Süresi", Settings.getAutoReplyCooldownMin() + " dakika"));
        items.add(UItem.asShadow("Varsayılan olarak kapalıdır. Açıldığında aynı kişiye bekleme süresi dolmadan ikinci kez yanıt vermez ve bot/kanal mesajlarını asla yanıtlamaz."));
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ID_ENABLED:
                Settings.setAutoReplyEnabled(!Settings.getAutoReplyEnabled());
                reload();
                break;
            case ID_ONLY_PRIVATE:
                Settings.setAutoReplyPrivateOnly(!Settings.getAutoReplyPrivateOnly());
                refreshCheckBox(item, position, Settings.getAutoReplyPrivateOnly(), false);
                break;
            case ID_MESSAGE:
                showTextDialog("Otomatik Yanıt Metni", Settings.getAutoReplyText(), "Şu an müsait değilim...", false, val -> {
                    if (!val.isEmpty()) Settings.setAutoReplyText(val);
                    reload();
                });
                break;
            case ID_KEYWORD:
                showTextDialog("Tetikleyici Kelime", Settings.getAutoReplyKeyword(), "Boş bırakırsanız tüm mesajlar tetikler", false, val -> {
                    Settings.setAutoReplyKeyword(val);
                    reload();
                });
                break;
            case ID_COOLDOWN:
                showTextDialog("Bekleme Süresi (Dakika)", String.valueOf(Settings.getAutoReplyCooldownMin()), "Örn: 30", true, val -> {
                    try {
                        int m = Math.max(1, Math.min(1440, Integer.parseInt(val)));
                        Settings.setAutoReplyCooldownMin(m);
                        reload();
                    } catch (Throwable ignored) {}
                });
                break;
        }
    }

    private interface OnValue { void accept(String value); }

    private void showTextDialog(String title, String initial, String hint, boolean numeric, OnValue cb) {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        final EditTextBoldCursor input = new EditTextBoldCursor(ctx);
        input.setBackground(Theme.createEditTextDrawable(ctx, false));
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        input.setHint(hint);
        if (numeric) input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setText(initial);
        input.setSelection(initial.length());

        FrameLayout wrap = new FrameLayout(ctx);
        wrap.addView(input, LayoutHelper.createFrame(-1, -2, 0, 24, 12, 24, 0));

        new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setView(wrap)
                .setPositiveButton("Kaydet", (d, w) -> {
                    cb.accept(input.getText().toString().trim());
                    try {
                        BulletinFactory.of(this).createSimpleBulletin(R.raw.info, "Ayar güncellendi.").show();
                    } catch (Throwable ignored) {}
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private void reload() {
        if (listView != null && listView.adapter != null) listView.adapter.update(true);
    }
}
