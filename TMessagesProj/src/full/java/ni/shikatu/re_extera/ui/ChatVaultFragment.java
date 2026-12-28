package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.content.DialogInterface;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Base64;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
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
 * Sohbet Kilidi & Gizli Kasa (PBKDF2WithHmacSHA256 + random salt + optional BiometricPrompt +
 * 5-attempt 30s lockout + authenticated management actions).
 */
public class ChatVaultFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 1;
    private static final int ID_TOGGLE = 2;
    private static final int ID_SET_PIN = 3;
    private static final int ID_BIOMETRIC = 7;
    private static final int ID_AUTOLOCK = 5;
    private static final int ID_LOCK_NOW = 6;
    private static final int ID_CLEAR_ALL = 4;
    private static final int ID_ROW_BASE = 2000;

    private static final String PBKDF2_PREFIX = "pbkdf2_v1:";
    private static final int PBKDF2_ITERATIONS = 100_000;
    private static final int MAX_FAILS = 5;
    private static final long LOCKOUT_MS = 30_000L;

    private static final ConcurrentHashMap<Long, Long> SESSION_UNLOCKED_AT = new ConcurrentHashMap<>();
    private final ArrayList<Long> lockedIds = new ArrayList<>();

    private static String legacySha256(String pin) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] dig = md.digest(("stgram_vault_" + pin).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : dig) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Throwable t) {
            return null;
        }
    }

    private static byte[] ensureSaltBytes() {
        String existing = Settings.getVaultPinSalt();
        if (!TextUtils.isEmpty(existing)) {
            try {
                byte[] decoded = Base64.decode(existing, Base64.NO_WRAP);
                if (decoded != null && decoded.length >= 16) return decoded;
            } catch (Throwable ignored) {}
        }
        byte[] fresh = new byte[16];
        new SecureRandom().nextBytes(fresh);
        Settings.setVaultPinSalt(Base64.encodeToString(fresh, Base64.NO_WRAP));
        return fresh;
    }

    private static String pbkdf2Hash(String pin, byte[] salt) {
        if (TextUtils.isEmpty(pin) || salt == null || salt.length < 16) return null;
        PBEKeySpec spec = new PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, 256);
        try {
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] key = skf.generateSecret(spec).getEncoded();
            return PBKDF2_PREFIX + Base64.encodeToString(key, Base64.NO_WRAP);
        } catch (Throwable t) {
            return null;
        } finally {
            spec.clearPassword();
        }
    }

    /**
     * Fail-closed PBKDF2 hash with random salt; returns null on crypto error (never plaintext).
     */
    public static String hashPin(String pin) {
        if (TextUtils.isEmpty(pin)) return null;
        byte[] freshSalt = new byte[16];
        new SecureRandom().nextBytes(freshSalt);
        String hashed = pbkdf2Hash(pin, freshSalt);
        if (hashed != null) {
            Settings.setVaultPinSalt(Base64.encodeToString(freshSalt, Base64.NO_WRAP));
            return hashed;
        }
        return null;
    }

    public static boolean verifyPin(String entered) {
        String stored = Settings.getVaultPinHash();
        if (TextUtils.isEmpty(entered) || TextUtils.isEmpty(stored)) return false;
        if (stored.startsWith(PBKDF2_PREFIX)) {
            byte[] salt = ensureSaltBytes();
            String candidate = pbkdf2Hash(entered, salt);
            if (candidate == null) return false;
            return MessageDigest.isEqual(
                    candidate.getBytes(StandardCharsets.UTF_8),
                    stored.getBytes(StandardCharsets.UTF_8)
            );
        }
        // Legacy SHA-256 compatibility + silent PBKDF2 upgrade on match
        String legacy = legacySha256(entered);
        if (legacy != null && MessageDigest.isEqual(
                legacy.getBytes(StandardCharsets.UTF_8),
                stored.getBytes(StandardCharsets.UTF_8))) {
            String upgraded = hashPin(entered);
            if (upgraded != null) {
                Settings.setVaultPinHash(upgraded);
            }
            return true;
        }
        return false;
    }

    public static boolean hasPin() {
        return !TextUtils.isEmpty(Settings.getVaultPinHash());
    }

    public static boolean isBiometricAvailable(Context ctx) {
        if (ctx == null) return false;
        try {
            int res = BiometricManager.from(ctx).canAuthenticate(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG | BiometricManager.Authenticators.BIOMETRIC_WEAK
            );
            return res == BiometricManager.BIOMETRIC_SUCCESS;
        } catch (Throwable t) {
            return false;
        }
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
        if (did != 0 && Settings.getVaultAutoLockSec() != 1) {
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

    public static void promptUnlock(final Context ctx, final long did, final Runnable onUnlocked, final Runnable onCancel) {
        promptUnlockInternal(ctx, did, "Kilitli Sohbet", "Bu sohbete erişmek için yerel TEStgram Kasa doğrulamasını tamamlayın.", onUnlocked, onCancel);
    }

    private static void promptUnlockInternal(final Context ctx, final long did, final String title, final String message,
                                             final Runnable onUnlocked, final Runnable onCancel) {
        if (ctx == null) {
            if (onCancel != null) onCancel.run();
            return;
        }
        long now = System.currentTimeMillis();
        long lockoutUntil = Settings.getVaultLockoutUntil();
        if (lockoutUntil > now) {
            long secLeft = Math.max(1L, (lockoutUntil - now + 999L) / 1000L);
            Toast.makeText(ctx, "Çok fazla hatalı deneme. " + secLeft + " sn sonra tekrar deneyin.", Toast.LENGTH_SHORT).show();
            if (onCancel != null) onCancel.run();
            return;
        }

        if (Settings.getVaultBiometricEnabled() && ctx instanceof FragmentActivity && isBiometricAvailable(ctx)) {
            try {
                BiometricPrompt prompt = new BiometricPrompt(
                        (FragmentActivity) ctx,
                        ContextCompat.getMainExecutor(ctx),
                        new BiometricPrompt.AuthenticationCallback() {
                            @Override
                            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                                Settings.setVaultFailCount(0);
                                Settings.setVaultLockoutUntil(0L);
                                if (did != 0) markSessionUnlocked(did);
                                if (onUnlocked != null) onUnlocked.run();
                            }

                            @Override
                            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                                if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON) {
                                    showPinDialog(ctx, did, title, message, onUnlocked, onCancel);
                                } else {
                                    if (onCancel != null) onCancel.run();
                                }
                            }
                        }
                );
                BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                        .setTitle(title)
                        .setSubtitle(message)
                        .setNegativeButtonText("PIN ile Aç")
                        .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG | BiometricManager.Authenticators.BIOMETRIC_WEAK)
                        .build();
                prompt.authenticate(info);
                return;
            } catch (Throwable ignored) {}
        }
        showPinDialog(ctx, did, title, message, onUnlocked, onCancel);
    }

    private static void showPinDialog(final Context ctx, final long did, final String title, final String message,
                                      final Runnable onUnlocked, final Runnable onCancel) {
        final EditTextBoldCursor input = new EditTextBoldCursor(ctx);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        input.setBackground(Theme.createEditTextDrawable(ctx, false));
        input.setHint("Kasa PIN kodunuz");

        FrameLayout wrap = new FrameLayout(ctx);
        wrap.addView(input, LayoutHelper.createFrame(-1, -2, 0, 24, 12, 24, 0));

        AlertDialog dialog = new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setMessage(message)
                .setView(wrap)
                .setPositiveButton("Kilidi Aç", (d, w) -> {
                    String entered = input.getText().toString().trim();
                    if (verifyPin(entered)) {
                        Settings.setVaultFailCount(0);
                        Settings.setVaultLockoutUntil(0L);
                        if (did != 0) markSessionUnlocked(did);
                        if (onUnlocked != null) onUnlocked.run();
                    } else {
                        int fails = Settings.getVaultFailCount() + 1;
                        if (fails >= MAX_FAILS) {
                            Settings.setVaultFailCount(0);
                            Settings.setVaultLockoutUntil(System.currentTimeMillis() + LOCKOUT_MS);
                            Toast.makeText(ctx, "5 hatalı PIN denemesi. Kasa 30 saniye kilitlendi.", Toast.LENGTH_SHORT).show();
                        } else {
                            Settings.setVaultFailCount(fails);
                            Toast.makeText(ctx, "Hatalı PIN (" + fails + "/" + MAX_FAILS + ")", Toast.LENGTH_SHORT).show();
                        }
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

    private void verifyForManagement(final String actionTitle, final Runnable onAuthorized) {
        if (!hasPin()) {
            if (onAuthorized != null) onAuthorized.run();
            return;
        }
        Context ctx = getParentActivity();
        if (ctx == null) return;
        promptUnlockInternal(ctx, 0L, actionTitle, "Devam etmek için mevcut Kasa PIN/biyometrik doğrulaması gereklidir.", onAuthorized, null);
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
                    active ? (lockedIds.size() + " sohbet PBKDF2 PIN ile korunuyor") : "PIN belirleyip dilediğiniz sohbetleri koruyun",
                    active ? "KASA AKTİF" : "PASİF",
                    0,
                    0
            )).setTransparent(true));
        }

        items.add(UItem.asHeader("Kasa Ayarları"));
        items.add(UItem.asCheck(ID_TOGGLE, "Sohbet kilidini etkinleştir").setChecked(Settings.getVaultEnabled()));
        items.add(UItem.asButton(ID_SET_PIN, R.drawable.msg_secret, "Kasa PIN Kodu", hasPin() ? "Değiştir" : "Belirle"));
        if (ctx != null && isBiometricAvailable(ctx)) {
            items.add(UItem.asCheck(ID_BIOMETRIC, "Parmak İzi / Yüz ile Kilit Aç").setChecked(Settings.getVaultBiometricEnabled()));
        }
        items.add(UItem.asButton(ID_AUTOLOCK, R.drawable.msg_recent, "Otomatik Yeniden Kilitleme", formatAutoLock(Settings.getVaultAutoLockSec())));
        items.add(UItem.asButton(ID_LOCK_NOW, R.drawable.msg_secret, "Tüm Açık Kilitleri Şimdi Kilitle"));
        items.add(UItem.asShadow("PIN kodu rastgele tuzlu PBKDF2-HMAC-SHA256 ile saklanır, düz yedeklere dâhil edilmez; 5 hatalı denemede 30 sn bekleme uygulanır."));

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
            if (Settings.getVaultEnabled()) {
                verifyForManagement("Kasayı Devre Dışı Bırak", () -> {
                    Settings.setVaultEnabled(false);
                    clearSessionUnlocks();
                    reloadUi();
                    showInfo("Sohbet kilidi kapatıldı.");
                });
            } else {
                Settings.setVaultEnabled(true);
                clearSessionUnlocks();
                reloadUi();
            }
            return;
        }
        if (item.id == ID_SET_PIN) {
            if (hasPin()) {
                verifyForManagement("Kasa PIN Değiştir", () -> showSetPinDialog(false));
            } else {
                showSetPinDialog(false);
            }
            return;
        }
        if (item.id == ID_BIOMETRIC) {
            boolean next = !Settings.getVaultBiometricEnabled();
            verifyForManagement("Biyometrik Kilit Ayarı", () -> {
                Settings.setVaultBiometricEnabled(next);
                reloadUi();
                showInfo(next ? "Biyometrik kilit açma etkinleştirildi." : "Biyometrik kilit açma kapatıldı.");
            });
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
            verifyForManagement("Tüm Kilitleri Kaldır", () -> {
                Settings.setVaultLockedChatsJson("[]");
                clearSessionUnlocks();
                reloadData();
                reloadUi();
                showInfo("Tüm sohbet kilitleri kaldırıldı.");
            });
            return;
        }
        int idx = item.id - ID_ROW_BASE;
        if (idx >= 0 && idx < lockedIds.size()) {
            final long did = lockedIds.get(idx);
            verifyForManagement(resolveName(MessagesController.getInstance(currentAccount), did), () -> {
                toggleLockChat(did);
                reloadData();
                reloadUi();
                showInfo("Sohbet kilidi kaldırıldı.");
            });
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
                .setTitle("Yeni Kasa PIN Kodu")
                .setView(wrap)
                .setPositiveButton("Kaydet", (d, w) -> {
                    String pin = input.getText().toString().trim();
                    if (pin.length() < 4 || pin.length() > 8) {
                        showInfo("PIN 4 ile 8 hane arasında olmalıdır.");
                        return;
                    }
                    String hashed = hashPin(pin);
                    if (hashed == null) {
                        showInfo("PIN şifreleme hatası; işlem güvenlik nedeniyle iptal edildi.");
                        return;
                    }
                    Settings.setVaultPinHash(hashed);
                    Settings.setVaultFailCount(0);
                    Settings.setVaultLockoutUntil(0L);
                    if (enableAfter) Settings.setVaultEnabled(true);
                    reloadUi();
                    showInfo("Kasa PIN kodu PBKDF2 ile güvenli şekilde kaydedildi.");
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
