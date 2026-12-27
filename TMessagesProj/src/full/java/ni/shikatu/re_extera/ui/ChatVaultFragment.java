package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.content.DialogInterface;
import android.text.InputType;
import android.text.TextUtils;
import android.view.View;
import android.widget.FrameLayout;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import org.json.JSONArray;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * Sohbet Kilidi & Gizli Kasa (Local Chat Lock with SHA-256 hashed PIN).
 */
public class ChatVaultFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 1;
    private static final int ID_TOGGLE = 2;
    private static final int ID_SET_PIN = 3;
    private static final int ID_AUTOLOCK = 5;
    private static final int ID_LOCK_NOW = 6;
    private static final int ID_CLEAR_ALL = 4;
    private static final int ID_ROW_BASE = 2000;

    private static final ConcurrentHashMap<Long, Long> SESSION_UNLOCKED_AT = new ConcurrentHashMap<>();
    private final ArrayList<Long> lockedIds = new ArrayList<>();

    public static String hashPin(String pin) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] dig = md.digest(("stgram_vault_" + pin).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : dig) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Throwable t) {
            return pin;
        }
    }

    public static boolean hasPin() {
        return !TextUtils.isEmpty(Settings.getVaultPinHash());
    }

    public static boolean isChatLocked(long did) {
        if (!Settings.getVaultEnabled() || !hasPin() || did == 0) return false;
        return loadLockedIds().contains(did);
    }

    public static boolean isSessionUnlocked(long did) {
        Long unlockedAt = SESSION_UNLOCKED_AT.get(did);
        if (unlockedAt == null) return false;
        int sec = Settings.getVaultAutoLockSec();
        if (sec == 1) {
            SESSION_UNLOCKED_AT.remove(did);
            return false;
        }
        if (sec > 1) {
            if (System.currentTimeMillis() - unlockedAt > sec * 1000L) {
                SESSION_UNLOCKED_AT.remove(did);
                return false;
            }
        }
        return true;
    }

    public static void markSessionUnlocked(long did) {
        if (Settings.getVaultAutoLockSec() != 1) {
            SESSION_UNLOCKED_AT.put(did, System.currentTimeMillis());
        }
    }

    public static void clearSessionUnlocks() {
        SESSION_UNLOCKED_AT.clear();
    }

    public static ArrayList<Long> loadLockedIds() {
        ArrayList<Long> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(Settings.getVaultLockedChatsJson());
            for (int i = 0; i < arr.length(); i++) {
                long id = arr.optLong(i, 0L);
                if (id != 0 && !out.contains(id)) out.add(id);
            }
        } catch (Throwable ignored) {}
        return out;
    }

    public static void toggleLockChat(long did) {
        ArrayList<Long> list = loadLockedIds();
        if (list.contains(did)) {
            list.remove(did);
            SESSION_UNLOCKED_AT.remove(did);
        } else {
            list.add(0, did);
            SESSION_UNLOCKED_AT.remove(did);
        }
        JSONArray arr = new JSONArray();
        for (Long id : list) arr.put(id);
        Settings.setVaultLockedChatsJson(arr.toString());
    }

    public static void promptUnlock(Context ctx, final long did, final Runnable onUnlocked, final Runnable onCancel) {
        if (ctx == null) return;
        final EditTextBoldCursor input = new EditTextBoldCursor(ctx);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        input.setBackground(Theme.createEditTextDrawable(ctx, false));
        input.setHint("Kasa PIN kodunuz");

        FrameLayout wrap = new FrameLayout(ctx);
        wrap.addView(input, LayoutHelper.createFrame(-1, -2, 0, 24, 12, 24, 0));

        AlertDialog dialog = new AlertDialog.Builder(ctx)
                .setTitle("Kilitli Sohbet")
                .setMessage("Bu sohbete erişmek için yerel TEStgram Kasa PIN kodunu girin.")
                .setView(wrap)
                .setPositiveButton("Kilidi Aç", (d, w) -> {
                    String entered = input.getText().toString().trim();
                    if (hashPin(entered).equals(Settings.getVaultPinHash())) {
                        markSessionUnlocked(did);
                        if (onUnlocked != null) onUnlocked.run();
                    } else {
                        if (onCancel != null) onCancel.run();
                    }
                })
                .setNegativeButton("Geri", (d, w) -> {
                    if (onCancel != null) onCancel.run();
                })
                .create();
        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);
        dialog.show();
    }

    @Override
    public String getTitle() {
        return "Sohbet Kilidi (Kasa)";
    }

    @Override
    public View createView(Context context) {
        reloadData();
        return super.createView(context);
    }

    private void reloadData() {
        lockedIds.clear();
        lockedIds.addAll(loadLockedIds());
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity();
        if (ctx != null) {
            boolean active = Settings.getVaultEnabled() && hasPin();
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_LOCK,
                    "Sohbet Kilidi ve Kasa",
                    active ? (lockedIds.size() + " sohbet yerel PIN ile korunuyor") : "PIN belirleyip dilediğiniz sohbetleri koruyun",
                    active ? "KASA AKTİF" : "PASİF",
                    active ? 0xFF1A3B5D : 0xFF2D3748,
                    active ? 0xFF29648A : 0xFF4A5568
            )).setTransparent(true));
        }

        items.add(UItem.asHeader("Kasa Ayarları"));
        items.add(UItem.asCheck(ID_TOGGLE, "Sohbet kilidini etkinleştir").setChecked(Settings.getVaultEnabled()));
        items.add(UItem.asButton(ID_SET_PIN, R.drawable.msg_secret, "Kasa PIN Kodu", hasPin() ? "Değiştir" : "Belirle"));
        items.add(UItem.asButton(ID_AUTOLOCK, R.drawable.msg_recent, "Otomatik Yeniden Kilitleme", formatAutoLock(Settings.getVaultAutoLockSec())));
        items.add(UItem.asButton(ID_LOCK_NOW, R.drawable.msg_secret, "Tüm Açık Kilitleri Şimdi Kilitle"));
        items.add(UItem.asShadow("Herhangi bir sohbette 3-nokta → STGRAM → Sohbeti Kilitle ile kilit ekleyebilirsiniz. PIN kodu yalnızca cihazda şifrelenmiş olarak tutulur."));

        if (!lockedIds.isEmpty()) {
            items.add(UItem.asHeader("Kilitli Sohbetler (" + lockedIds.size() + ")"));
            MessagesController mc = MessagesController.getInstance(currentAccount);
            for (int i = 0; i < lockedIds.size(); i++) {
                long did = lockedIds.get(i);
                String name = resolveName(mc, did);
                items.add(UItem.asButton(ID_ROW_BASE + i, StgramDrawables.createIcon(StgramDrawables.ICON_LOCK, Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4), 22), name));
            }
            items.add(UItem.asButton(ID_CLEAR_ALL, R.drawable.msg_delete, "Tüm Sohbet Kilitlerini Kaldır").red());
        }
        items.add(UItem.asShadow());
    }

    private String resolveName(MessagesController mc, long did) {
        try {
            if (did > 0) {
                TLRPC.User u = mc.getUser(did);
                if (u != null) return ContactsController.formatName(u.first_name, u.last_name);
            } else {
                TLRPC.Chat c = mc.getChat(-did);
                if (c != null && !TextUtils.isEmpty(c.title)) return c.title;
            }
        } catch (Throwable ignored) {}
        return "ID: " + did;
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_TOGGLE) {
            if (!Settings.getVaultEnabled() && !hasPin()) {
                showSetPinDialog(true);
                return;
            }
            Settings.setVaultEnabled(!Settings.getVaultEnabled());
            clearSessionUnlocks();
            reloadUi();
            return;
        }
        if (item.id == ID_SET_PIN) {
            showSetPinDialog(false);
            return;
        }
        if (item.id == ID_AUTOLOCK) {
            showAutoLockPicker();
            return;
        }
        if (item.id == ID_LOCK_NOW) {
            clearSessionUnlocks();
            showInfo("Tüm açık kasa oturumları kilitlendi.");
            return;
        }
        if (item.id == ID_CLEAR_ALL) {
            Settings.setVaultLockedChatsJson("[]");
            clearSessionUnlocks();
            reloadData();
            reloadUi();
            showInfo("Tüm sohbet kilitleri kaldırıldı.");
            return;
        }
        int idx = item.id - ID_ROW_BASE;
        if (idx >= 0 && idx < lockedIds.size()) {
            final long did = lockedIds.get(idx);
            new AlertDialog.Builder(getParentActivity())
                    .setTitle(resolveName(MessagesController.getInstance(currentAccount), did))
                    .setMessage("Bu sohbetin kilidi kaldırılsın mı?")
                    .setPositiveButton("Kilidi Kaldır", (d, w) -> {
                        toggleLockChat(did);
                        reloadData();
                        reloadUi();
                    })
                    .setNegativeButton("İptal", null)
                    .show();
        }
    }

    private void showSetPinDialog(final boolean enableAfter) {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        final EditTextBoldCursor input = new EditTextBoldCursor(ctx);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        input.setBackground(Theme.createEditTextDrawable(ctx, false));
        input.setHint("4-8 haneli sayısal PIN");

        FrameLayout wrap = new FrameLayout(ctx);
        wrap.addView(input, LayoutHelper.createFrame(-1, -2, 0, 24, 12, 24, 0));

        new AlertDialog.Builder(ctx)
                .setTitle("Kasa PIN Kodu")
                .setView(wrap)
                .setPositiveButton("Kaydet", (d, w) -> {
                    String pin = input.getText().toString().trim();
                    if (pin.length() < 4) {
                        showInfo("PIN en az 4 haneli olmalıdır.");
                        return;
                    }
                    Settings.setVaultPinHash(hashPin(pin));
                    if (enableAfter) Settings.setVaultEnabled(true);
                    reloadUi();
                    showInfo("Kasa PIN kodu kaydedildi.");
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private static String formatAutoLock(int sec) {
        if (sec == 1) return "Her girişte";
        if (sec == 60) return "1 dakika";
        if (sec == 300) return "5 dakika";
        if (sec == 900) return "15 dakika";
        return "Kapanana kadar";
    }

    private void showAutoLockPicker() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        CharSequence[] labels = {
                "Her girişte hemen kilitle",
                "1 dakika sonra kilitle",
                "5 dakika sonra kilitle",
                "15 dakika sonra kilitle",
                "Uygulama kapanana kadar açık kalsın"
        };
        final int[] vals = {1, 60, 300, 900, 0};
        int[] icons = {R.drawable.msg_secret, R.drawable.msg_recent, R.drawable.msg_recent, R.drawable.msg_recent, R.drawable.msg_info};
        BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
        b.setTitle("Otomatik Yeniden Kilitleme", true);
        b.setItems(labels, icons, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                Settings.setVaultAutoLockSec(vals[which]);
                clearSessionUnlocks();
                reloadUi();
                showInfo("Oto-kilit süresi güncellendi: " + formatAutoLock(vals[which]));
            }
        });
        showDialog(b.create());
    }

    private void reloadUi() {
        if (listView != null && listView.adapter != null) listView.adapter.update(true);
    }

    private void showInfo(String text) {
        try {
            BulletinFactory.of(this).createSimpleBulletin(R.raw.info, text).show();
        } catch (Throwable ignored) {}
    }
}
