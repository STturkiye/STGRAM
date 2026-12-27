package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.text.InputType;
import android.view.View;
import android.widget.FrameLayout;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Locale;
import ni.shikatu.re_extera.localization.Localization;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

public class LocalCorrectionFragment extends BasePreferencesActivityExtended {
    private static final int ID_WALLET_HERO = 100;
    private static final int ID_LAB_MASTER = 99;
    private static final int ID_PREMIUM_STUDIO = 101;
    private static final int ID_LOCAL_MSG_EDIT = 1;
    private static final int ID_STARS_TOGGLE = 2;
    private static final int ID_STARS_ADD_500 = 3;
    private static final int ID_STARS_ADD_5000 = 4;
    private static final int ID_STARS_CUSTOM = 5;
    private static final int ID_STARS_RESET = 6;
    private static final int ID_GIFTS_TOGGLE = 7;
    private static final int ID_GIFT_ADD = 8;
    private static final int ID_PROFILE_NAME_TOGGLE = 9;
    private static final int ID_PROFILE_NAME_EDIT = 10;
    private static final int ID_RESET_ALL = 11;
    private static final int ID_GIFT_ROW_BASE = 1000;

    private static final String[] GIFT_NAMES = {
            "Kırmızı Kalp",
            "Peluş Ayıcık",
            "Kırmızı Gül",
            "Uzay Roketi",
            "Doğum Günü Pastası",
            "Mavi Elmas",
            "Kraliyet Tacı"
    };
    private static final int[] GIFT_PRICES = {15, 15, 50, 50, 50, 100, 500};

    private final ArrayList<JSONObject> giftEntries = new ArrayList<>();

    @Override
    public String getTitle() {
        return "Düzeltme (Yerel Test)";
    }

    @Override
    public View createView(Context context) {
        Localization.updateStrings();
        reloadGifts();
        return super.createView(context);
    }

    private void reloadGifts() {
        giftEntries.clear();
        try {
            JSONArray arr = new JSONArray(Settings.getLocalGiftsJson());
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null) {
                    giftEntries.add(o);
                }
            }
        } catch (Throwable ignored) {}
    }

    private void saveGifts() {
        JSONArray arr = new JSONArray();
        for (JSONObject o : giftEntries) {
            arr.put(o);
        }
        Settings.setLocalGiftsJson(arr.toString());
    }

    private String formatStars(long amount) {
        return NumberFormat.getInstance(new Locale("tr", "TR")).format(amount) + " Yıldız";
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity();
        boolean labOn = Settings.getLabModeEnabled();
        if (ctx != null) {
            items.add(UItem.asCustom(ID_WALLET_HERO, StgramDrawables.createStarsWalletCard(ctx, Settings.getLocalStarsBalance(), Settings.isLocalStarsActive())).setTransparent(true));
        }

        items.add(UItem.asHeader("Laboratuvar / Test Modu"));
        items.add(UItem.asCheck(ID_LAB_MASTER, "Laboratuvar / Test Modunu Etkinleştir").setChecked(labOn));
        if (!labOn) {
            items.add(UItem.asShadow("Laboratuvar Modu kapalıyken yerel mesaj düzenleme, profil editörü, yerel yıldız bakiyesi ve test hediyeleri sohbet/profil menülerinden tamamen gizlenir."));
            items.add(UItem.asButton(ID_PREMIUM_STUDIO, R.drawable.filled_earn_stars, "Yerel Premium Stüdyosu", "Renk & 16 Hesap"));
            items.add(UItem.asShadow());
            return;
        }
        items.add(UItem.asShadow("Aşağıdaki test özellikleri yalnızca bu cihazda görünür; Telegram sunucusuna gerçek işlem göndermez."));

        items.add(UItem.asHeader("Mesaj Düzenleme"));
        items.add(UItem.asButton(ID_PREMIUM_STUDIO, R.drawable.filled_earn_stars, "Yerel Premium Stüdyosu", "Renk & 16 Hesap"));
        items.add(UItem.asCheck(ID_LOCAL_MSG_EDIT, "Sohbette yerel mesaj düzenleme").setChecked(Settings.getLocalMessageEditEnabled()));
        items.add(UItem.asShadow());

        items.add(UItem.asHeader("Yerel Yıldız Bakiyesi (Test)"));
        items.add(UItem.asCheck(ID_STARS_TOGGLE, "Yerel test yıldızı kullan").setChecked(Settings.getLocalStarsEnabled()));
        if (Settings.getLocalStarsEnabled()) {
            long bal = Settings.getLocalStarsBalance();
            items.add(UItem.asButton(ID_STARS_CUSTOM, R.drawable.filled_earn_stars, "Mevcut Bakiye", formatStars(bal)));
            items.add(UItem.asButton(ID_STARS_ADD_500, R.drawable.msg_add, "+500 Yıldız Ekle"));
            items.add(UItem.asButton(ID_STARS_ADD_5000, R.drawable.msg_add, "+5.000 Yıldız Ekle"));
            items.add(UItem.asButton(ID_STARS_RESET, R.drawable.msg_reset, "Bakiyeyi Sıfırla"));
        }
        items.add(UItem.asShadow("Gerçek ödeme yapılmaz; yalnızca arayüz testleri için yerel bakiye simüle edilir."));

        items.add(UItem.asHeader("Profil ve Hediyeler (Test)"));
        items.add(UItem.asCheck(ID_PROFILE_NAME_TOGGLE, "Yerel profil adı kullan").setChecked(Settings.getLocalProfileNameEnabled()));
        if (Settings.getLocalProfileNameEnabled()) {
            String cur = Settings.getLocalProfileName();
            items.add(UItem.asButton(ID_PROFILE_NAME_EDIT, R.drawable.msg_openprofile, "Profil Adı", cur.isEmpty() ? "Ayarlanmadı" : cur));
        }
        items.add(UItem.asCheck(ID_GIFTS_TOGGLE, "Yerel test hediyelerini etkinleştir").setChecked(Settings.getLocalGiftsEnabled()));
        if (Settings.getLocalGiftsEnabled()) {
            items.add(UItem.asButton(ID_GIFT_ADD, R.drawable.msg_gift_premium, "Test Hediyesi Ekle"));
            for (int i = 0; i < giftEntries.size(); i++) {
                JSONObject o = giftEntries.get(i);
                String name = o.optString("name", "Hediye");
                int stars = o.optInt("stars", 0);
                String target = o.optString("target", "Kendi Profilim");
                String note = o.optString("note", "");
                String val = stars + " Yıldız · " + target + (note.isEmpty() ? "" : (" · " + note));
                items.add(UItem.asButton(ID_GIFT_ROW_BASE + i, R.drawable.filled_giveaway_premium, name, val));
            }
        }
        items.add(UItem.asShadow("Eklenen test hediyeleri yalnızca cihazınızda saklanır. Kaldırmak için hediyeye dokunun."));

        items.add(UItem.asButton(ID_RESET_ALL, R.drawable.msg_delete, "Tüm Test Verilerini Sıfırla").red());
        items.add(UItem.asShadow());
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ID_LAB_MASTER:
                Settings.setLabModeEnabled(!Settings.getLabModeEnabled());
                notifyStarsChanged();
                reloadList();
                break;
            case ID_PREMIUM_STUDIO:
                presentFragment(new LocalPremiumStudioFragment());
                break;
            case ID_LOCAL_MSG_EDIT:
                Settings.setLocalMessageEditEnabled(!Settings.getLocalMessageEditEnabled());
                refreshCheckBox(item, position, Settings.getLocalMessageEditEnabled(), false);
                break;
            case ID_STARS_TOGGLE:
                Settings.setLocalStarsEnabled(!Settings.getLocalStarsEnabled());
                notifyStarsChanged();
                reloadList();
                break;
            case ID_STARS_ADD_500:
                Settings.setLocalStarsBalance(Settings.getLocalStarsBalance() + 500L);
                notifyStarsChanged();
                reloadList();
                showInfo("Yerel bakiye: " + formatStars(Settings.getLocalStarsBalance()));
                break;
            case ID_STARS_ADD_5000:
                Settings.setLocalStarsBalance(Settings.getLocalStarsBalance() + 5000L);
                notifyStarsChanged();
                reloadList();
                showInfo("Yerel bakiye: " + formatStars(Settings.getLocalStarsBalance()));
                break;
            case ID_STARS_RESET:
                Settings.setLocalStarsBalance(0L);
                notifyStarsChanged();
                reloadList();
                showInfo("Yerel bakiye sıfırlandı.");
                break;
            case ID_STARS_CUSTOM:
                showCustomStarsDialog();
                break;
            case ID_PROFILE_NAME_TOGGLE:
                Settings.setLocalProfileNameEnabled(!Settings.getLocalProfileNameEnabled());
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
                reloadList();
                break;
            case ID_PROFILE_NAME_EDIT:
                showProfileNameDialog();
                break;
            case ID_GIFTS_TOGGLE:
                Settings.setLocalGiftsEnabled(!Settings.getLocalGiftsEnabled());
                reloadList();
                break;
            case ID_GIFT_ADD:
                showAddGiftDialog();
                break;
            case ID_RESET_ALL:
                new AlertDialog.Builder(getParentActivity())
                        .setTitle("Test Verilerini Sıfırla")
                        .setMessage("Yerel test yıldız bakiyesi, profil adı ve test hediyeleri sıfırlansın mı?")
                        .setPositiveButton(Localization.YES, (d, w) -> {
                            Settings.setLocalStarsEnabled(false);
                            Settings.setLocalStarsBalance(1000L);
                            Settings.setLocalGiftsEnabled(false);
                            Settings.setLocalGiftsJson("[]");
                            Settings.setLocalProfileNameEnabled(false);
                            Settings.setLocalProfileName("");
                            giftEntries.clear();
                            notifyStarsChanged();
                            NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
                            reloadList();
                            showInfo("Tüm yerel test verileri sıfırlandı.");
                        })
                        .setNegativeButton(Localization.CANCEL, null)
                        .show();
                break;
            default:
                int gIdx = item.id - ID_GIFT_ROW_BASE;
                if (gIdx >= 0 && gIdx < giftEntries.size()) {
                    JSONObject removed = giftEntries.get(gIdx);
                    new AlertDialog.Builder(getParentActivity())
                            .setTitle(removed.optString("name", "Hediye"))
                            .setMessage("Bu yerel test hediyesi listeden kaldırılsın mı?")
                            .setPositiveButton(Localization.DELETE, (d, w) -> {
                                giftEntries.remove(gIdx);
                                saveGifts();
                                reloadList();
                            })
                            .setNegativeButton(Localization.CANCEL, null)
                            .show();
                }
                break;
        }
    }

    private void showCustomStarsDialog() {
        final Context ctx = getParentActivity();
        if (ctx == null) return;
        final EditTextBoldCursor input = new EditTextBoldCursor(ctx);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        input.setBackground(Theme.createEditTextDrawable(ctx, false));
        input.setText(String.valueOf(Settings.getLocalStarsBalance()));
        input.setSelection(input.getText().length());

        FrameLayout wrap = new FrameLayout(ctx);
        wrap.addView(input, LayoutHelper.createFrame(-1, -2, 0, 24, 12, 24, 0));

        new AlertDialog.Builder(ctx)
                .setTitle("Yerel Yıldız Bakiyesi (Test)")
                .setView(wrap)
                .setPositiveButton(Localization.SAVE, (d, w) -> {
                    try {
                        long v = Long.parseLong(input.getText().toString().trim());
                        Settings.setLocalStarsBalance(Math.max(0L, v));
                        notifyStarsChanged();
                        reloadList();
                    } catch (Throwable ignored) {}
                })
                .setNegativeButton(Localization.CANCEL, null)
                .show();
    }

    private void showProfileNameDialog() {
        final Context ctx = getParentActivity();
        if (ctx == null) return;
        final EditTextBoldCursor input = new EditTextBoldCursor(ctx);
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        input.setBackground(Theme.createEditTextDrawable(ctx, false));
        input.setHint("Örnek: Test Kullanıcısı");
        input.setText(Settings.getLocalProfileName());
        input.setSelection(input.getText().length());

        FrameLayout wrap = new FrameLayout(ctx);
        wrap.addView(input, LayoutHelper.createFrame(-1, -2, 0, 24, 12, 24, 0));

        new AlertDialog.Builder(ctx)
                .setTitle("Yerel Profil Adı (Test)")
                .setView(wrap)
                .setPositiveButton(Localization.SAVE, (d, w) -> {
                    Settings.setLocalProfileName(input.getText().toString().trim());
                    NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
                    reloadList();
                })
                .setNegativeButton(Localization.CANCEL, null)
                .show();
    }

    private void showAddGiftDialog() {
        final Context ctx = getParentActivity();
        if (ctx == null) return;
        String[] labels = new String[GIFT_NAMES.length];
        for (int i = 0; i < GIFT_NAMES.length; i++) {
            labels[i] = GIFT_NAMES[i] + "  (" + GIFT_PRICES[i] + " Yıldız)";
        }
        new AlertDialog.Builder(ctx)
                .setTitle("Yerel Test Hediyesi Seç")
                .setItems(labels, (dialog, which) -> showGiftTargetDialog(GIFT_NAMES[which], GIFT_PRICES[which]))
                .setNegativeButton(Localization.CANCEL, null)
                .show();
    }

    private void showGiftTargetDialog(final String giftName, final int price) {
        final Context ctx = getParentActivity();
        if (ctx == null) return;
        final EditTextBoldCursor noteInput = new EditTextBoldCursor(ctx);
        noteInput.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        noteInput.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        noteInput.setBackground(Theme.createEditTextDrawable(ctx, false));
        noteInput.setHint("İsteğe bağlı not / alıcı (ör. Kendi Profilim)");

        FrameLayout wrap = new FrameLayout(ctx);
        wrap.addView(noteInput, LayoutHelper.createFrame(-1, -2, 0, 24, 12, 24, 0));

        new AlertDialog.Builder(ctx)
                .setTitle(giftName + " (" + price + " Yıldız)")
                .setMessage("Yalnızca cihazınızda test hediyesi olarak kaydedilir.")
                .setView(wrap)
                .setPositiveButton("Kendime Ekle", (d, w) -> addLocalGift(giftName, price, "Kendi Profilim", noteInput.getText().toString().trim(), false))
                .setNeutralButton("Test Gönder (-" + price + " Yıldız)", (d, w) -> addLocalGift(giftName, price, "Test Hediyesi", noteInput.getText().toString().trim(), true))
                .setNegativeButton(Localization.CANCEL, null)
                .show();
    }

    private void addLocalGift(String name, int price, String target, String note, boolean deductStars) {
        try {
            if (deductStars && Settings.getLocalStarsEnabled()) {
                long next = Settings.getLocalStarsBalance() - price;
                if (next < 0) {
                    showInfo("Yetersiz yerel test bakiyesi!");
                    return;
                }
                Settings.setLocalStarsBalance(next);
                notifyStarsChanged();
            }
            JSONObject obj = new JSONObject();
            obj.put("name", name);
            obj.put("stars", price);
            obj.put("target", target);
            obj.put("note", note);
            obj.put("ts", System.currentTimeMillis());
            giftEntries.add(0, obj);
            saveGifts();
            long selfId = org.telegram.messenger.UserConfig.getInstance(currentAccount).getClientUserId();
            LocalProfileEditor.addLocalGiftRecord(selfId, System.currentTimeMillis(), name, price, selfId, note, false, 0);
            org.telegram.ui.Stars.StarsController.GiftsList gl = org.telegram.ui.Stars.StarsController.getInstance(currentAccount).getProfileGiftsList(selfId, false);
            if (gl != null) {
                boolean[] hideOut = new boolean[1];
                LocalProfileEditor.injectLocalProfileGifts(selfId, gl.gifts, hideOut);
                gl.totalCount = Math.max(gl.totalCount, gl.gifts.size());
                gl.notifyUpdate();
            }
            reloadList();
            showInfo(name + " profile ve listeye yerel olarak eklendi.");
        } catch (Throwable ignored) {}
    }

    private void notifyStarsChanged() {
        NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.starBalanceUpdated);
    }

    private void reloadList() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    private void showInfo(String text) {
        try {
            BulletinFactory.of(this).createSimpleBulletin(R.raw.info, text).show();
        } catch (Throwable ignored) {}
    }
}
