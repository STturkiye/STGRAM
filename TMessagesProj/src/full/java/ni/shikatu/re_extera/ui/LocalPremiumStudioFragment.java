package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.view.View;
import java.util.ArrayList;
import ni.shikatu.re_extera.hooks.userconfig.isPremium;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * TEStgram Yerel Premium, Renk ve Hesap Slotu Stüdyosu (Telegram-native UI, zero emojis).
 */
public class LocalPremiumStudioFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 1;
    private static final int ID_SLOTS_CARD = 2;
    private static final int ID_TOGGLE_PREMIUM = 3;
    private static final int ID_COLOR_TARGET = 4;
    private static final int ID_COLOR_PREVIEW = 8;
    private static final int ID_COLOR_GRID = 5;
    private static final int ID_CLEAR_EMOJI_STATUS = 6;
    private static final int ID_CLEAR_COLORS = 7;

    private boolean editProfileHeaderColor = false;
    private int selectedColorIdx = -1;

    @Override
    public String getTitle() {
        return "Yerel Premium Stüdyosu";
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity();
        int acc = getCurrentAccount();
        boolean realPrem = isPremium.isRealPremium(acc);
        boolean localPrem = Settings.getLocalPremium() && !realPrem;
        boolean anyPrem = UserConfig.hasPremiumOnAccounts();
        int activeAccounts = UserConfig.getActivatedAccountsCount();
        int maxAccounts = UserConfig.getMaxAccountCount();
        long savedEmojiId = Settings.getLocalPremiumEmojiStatusId(acc);

        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_STAR,
                    "Yerel Premium Stüdyosu",
                    anyPrem ? ("Plus aktif · En fazla " + maxAccounts + " hesap ve yerel stil kilidi açık") : ("Normal mod · En fazla " + maxAccounts + " hesap (Plus ile 16)"),
                    realPrem ? "GERÇEK PREMIUM" : (localPrem ? "YEREL PREMIUM AKTİF" : "NORMAL MOD"),
                    0xFF0D47A1,
                    0xFF1E88E5
            )).setTransparent(true));

            items.add(UItem.asCustom(ID_SLOTS_CARD, StgramDrawables.createAccountSlotsCard(
                    ctx, activeAccounts, maxAccounts, anyPrem
            )).setTransparent(true));
        }

        items.add(UItem.asHeader("Premium ve Hesap Limiti"));
        items.add(UItem.asCheck(ID_TOGGLE_PREMIUM, "Yerel Premium (Plus · 16 Hesap)").setChecked(localPrem));
        items.add(UItem.asShadow("Normal modda en fazla 8, Premium/Plus açıkken en fazla 16 Telegram hesabı ekleyebilirsiniz. Emoji statüsü ve renk değişiklikleri cihazınızda kalıcı saklanır."));

        items.add(UItem.asHeader("Yerel Profil & İsim Rengi"));
        items.add(UItem.asButton(
                ID_COLOR_TARGET,
                R.drawable.msg_theme,
                "Renk Hedefi",
                editProfileHeaderColor ? "Profil Başlığı" : "İsim & Yanıt"
        ));
        if (ctx != null) {
            TLRPC.User me = UserConfig.getInstance(acc).getCurrentUser();
            String myName = me != null ? org.telegram.messenger.ContactsController.formatName(me.first_name, me.last_name) : "TEStgram";
            items.add(UItem.asCustom(ID_COLOR_PREVIEW, StgramDrawables.createLocalProfilePreviewCard(
                    ctx, myName, selectedColorIdx, editProfileHeaderColor
            )).setTransparent(true));
            items.add(UItem.asCustom(ID_COLOR_GRID, StgramDrawables.createTelegramColorGrid(
                    ctx,
                    selectedColorIdx,
                    new StgramDrawables.OnColorPick() {
                        @Override
                        public void onPick(int colorId) {
                            applyLocalColorId(colorId);
                        }
                    }
            )).setTransparent(true));
        }
        items.add(UItem.asShadow("Yukarıdaki renklerden birine dokunduğunuzda sunucuya istek atmadan yalnızca bu cihazda profil/isim renginiz güncellenir."));

        items.add(UItem.asHeader("Kayıtlı Yerel Premium Verisi"));
        String emojiLabel = (savedEmojiId > 0L && savedEmojiId != Long.MIN_VALUE) ? ("Aktif (#" + savedEmojiId + ")") : "Yok";
        items.add(UItem.asButton(ID_CLEAR_EMOJI_STATUS, R.drawable.msg_reset, "Yerel Emoji Statüsünü Temizle", emojiLabel));
        items.add(UItem.asButton(ID_CLEAR_COLORS, R.drawable.msg_clear, "Yerel İsim/Profil Renklerini Sıfırla"));
        items.add(UItem.asShadow());
    }

    private void applyLocalColorId(int colorId) {
        int acc = getCurrentAccount();
        if (!Settings.getLocalPremium() && !isPremium.isRealPremium(acc)) {
            Settings.setLocalPremium(true);
            isPremium.refresh(acc);
        }
        selectedColorIdx = colorId;
        TLRPC.TL_peerColor pc = new TLRPC.TL_peerColor();
        pc.flags |= 1;
        pc.color = colorId;
        isPremium.cacheLocalColor(acc, editProfileHeaderColor, pc);
        reload();
        showOk((editProfileHeaderColor ? "Profil başlık rengi" : "İsim ve yanıt rengi") + " yerel olarak güncellendi.");
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        int acc = getCurrentAccount();
        switch (item.id) {
            case ID_TOGGLE_PREMIUM:
                boolean next = !Settings.getLocalPremium();
                if (next) {
                    Settings.setRealPremium(acc, false);
                }
                Settings.setLocalPremium(next);
                if (next) isPremium.refresh(acc);
                else isPremium.restore(acc);
                NotificationCenter.getInstance(acc).postNotificationName(NotificationCenter.currentUserPremiumStatusChanged);
                NotificationCenter.getInstance(acc).postNotificationName(NotificationCenter.mainUserInfoChanged);
                reload();
                showOk(next ? "Yerel Premium aktif (16 hesap limiti açık)." : "Yerel Premium kapatıldı (8 hesap limiti).");
                break;
            case ID_COLOR_TARGET:
                editProfileHeaderColor = !editProfileHeaderColor;
                selectedColorIdx = -1;
                reload();
                break;
            case ID_CLEAR_EMOJI_STATUS:
                Settings.setLocalPremiumEmojiStatus(acc, 0L, 0);
                TLRPC.User cur = UserConfig.getInstance(acc).getCurrentUser();
                if (cur != null) cur.emoji_status = new TLRPC.TL_emojiStatusEmpty();
                TLRPC.User cached = getMessagesController().getUser(UserConfig.getInstance(acc).getClientUserId());
                if (cached != null) cached.emoji_status = new TLRPC.TL_emojiStatusEmpty();
                NotificationCenter.getInstance(acc).postNotificationName(NotificationCenter.userEmojiStatusUpdated, cur);
                NotificationCenter.getInstance(acc).postNotificationName(NotificationCenter.mainUserInfoChanged);
                reload();
                showOk("Yerel emoji statüsü temizlendi.");
                break;
            case ID_CLEAR_COLORS:
                isPremium.cacheLocalColor(acc, false, null);
                isPremium.cacheLocalColor(acc, true, null);
                selectedColorIdx = -1;
                reload();
                showOk("Yerel profil ve isim renkleri sıfırlandı.");
                break;
        }
    }

    private void reload() {
        if (listView != null && listView.adapter != null) listView.adapter.update(true);
    }

    private void showOk(String msg) {
        try { BulletinFactory.of(this).createSuccessBulletin(msg).show(); } catch (Throwable ignored) {}
    }

    private void showInfo(String msg) {
        try { BulletinFactory.of(this).createSimpleBulletin(R.raw.info, msg).show(); } catch (Throwable ignored) {}
    }
}
