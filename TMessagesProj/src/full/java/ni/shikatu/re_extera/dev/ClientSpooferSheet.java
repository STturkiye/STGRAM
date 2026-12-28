package ni.shikatu.re_extera.dev;

import android.content.Context;
import android.text.TextUtils;
import android.widget.LinearLayout;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.utils.SafeModeGuard;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;

/**
 * Session Client Identity Simulator (TL_initConnection device_model / system_version / app_version / lang_code).
 * Overrides take effect on next app launch via ConnectionsManager.init().
 */
public final class ClientSpooferSheet {
    public static final int PROFILE_DEFAULT = 0;
    public static final int PROFILE_DESKTOP = 1;
    public static final int PROFILE_IOS = 2;
    public static final int PROFILE_CUSTOM = 3;

    private ClientSpooferSheet() {}

    public static String getActiveProfileLabel() {
        int p = Settings.getDevSpoofProfile();
        if (p == PROFILE_DESKTOP) return "Telegram Desktop 5.9";
        if (p == PROFILE_IOS) return "iOS 18.2 Pro";
        if (p == PROFILE_CUSTOM) {
            String dev = Settings.getDevSpoofDevice();
            return TextUtils.isEmpty(dev) ? "Özel Profil" : ("Özel (" + dev + ")");
        }
        return "Varsayılan (Kapalı)";
    }

    public static String[] resolveIdentity(String origDevice, String origSys, String origApp, String origLang) {
        if (SafeModeGuard.isSafeModeActive()) return null;
        int p = Settings.getDevSpoofProfile();
        if (p == PROFILE_DEFAULT) return null;
        if (p == PROFILE_DESKTOP) {
            return new String[]{
                    "Desktop",
                    "Windows 11 x64",
                    "5.9.0 x64",
                    !TextUtils.isEmpty(origLang) ? origLang : "tr"
            };
        }
        if (p == PROFILE_IOS) {
            return new String[]{
                    "iPhone 16 Pro",
                    "iOS 18.2",
                    "11.6",
                    !TextUtils.isEmpty(origLang) ? origLang : "tr"
            };
        }
        if (p == PROFILE_CUSTOM) {
            String dev = Settings.getDevSpoofDevice();
            String sys = Settings.getDevSpoofSys();
            String app = Settings.getDevSpoofApp();
            String lang = Settings.getDevSpoofLang();
            return new String[]{
                    !TextUtils.isEmpty(dev) ? dev : origDevice,
                    !TextUtils.isEmpty(sys) ? sys : origSys,
                    !TextUtils.isEmpty(app) ? app : origApp,
                    !TextUtils.isEmpty(lang) ? lang : origLang
            };
        }
        return null;
    }

    public static void show(final BaseFragment fragment, final Runnable onUpdated) {
        if (fragment == null || fragment.getParentActivity() == null) return;
        final Context ctx = fragment.getParentActivity();
        CharSequence[] opts = {
                "Varsayılan (Cihazın Gerçek Kimliği)",
                "Telegram Desktop 5.9 (Windows 11 x64)",
                "iOS 18.2 Pro (iPhone 16 Pro · 11.6)",
                "Özel Kimlik Alanları Gir..."
        };
        int[] icons = {
                R.drawable.msg_reset,
                R.drawable.msg_settings,
                R.drawable.msg_info,
                R.drawable.msg_edit
        };
        BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, fragment.getResourceProvider());
        b.setTitle("Oturum İstemci Kimliği Simülatörü", true);
        b.setItems(opts, icons, (d, which) -> {
            if (which == PROFILE_CUSTOM) {
                showCustomDialog(fragment, onUpdated);
            } else {
                Settings.setDevSpoofProfile(which);
                if (onUpdated != null) onUpdated.run();
                try {
                    BulletinFactory.of(fragment).createSimpleBulletin(
                            R.raw.info,
                            which == PROFILE_DEFAULT
                                    ? "Gerçek cihaz kimliğine dönüldü (yeniden başlatınca uygulanır)."
                                    : (getActiveProfileLabel() + " seçildi — yeniden başlatınca devreye girer.")
                    ).show();
                } catch (Throwable ignored) {}
            }
        });
        fragment.showDialog(b.create());
    }

    private static void showCustomDialog(final BaseFragment fragment, final Runnable onUpdated) {
        Context ctx = fragment.getParentActivity();
        if (ctx == null) return;

        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(AndroidUtilities.dp(24), AndroidUtilities.dp(8), AndroidUtilities.dp(24), 0);

        final EditTextBoldCursor devIn = makeInput(ctx, "device_model (Örn: Pixel 9 Pro)", Settings.getDevSpoofDevice());
        final EditTextBoldCursor sysIn = makeInput(ctx, "system_version (Örn: SDK 35)", Settings.getDevSpoofSys());
        final EditTextBoldCursor appIn = makeInput(ctx, "app_version (Örn: 13.2.2)", Settings.getDevSpoofApp());
        final EditTextBoldCursor langIn = makeInput(ctx, "lang_code (Boş bırak: varsayılan, örn: en)", Settings.getDevSpoofLang());

        box.addView(devIn, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 8));
        box.addView(sysIn, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 8));
        box.addView(appIn, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 8));
        box.addView(langIn, LayoutHelper.createLinear(-1, -2));

        new AlertDialog.Builder(ctx)
                .setTitle("Özel TL_initConnection Kimliği")
                .setMessage("Boş bırakılan alanlar varsayılan değerde kalır. Değişiklik uygulama yeniden başlatılınca uygulanır.")
                .setView(box)
                .setPositiveButton("Kaydet", (d, w) -> {
                    Settings.setDevSpoofDevice(devIn.getText().toString().trim());
                    Settings.setDevSpoofSys(sysIn.getText().toString().trim());
                    Settings.setDevSpoofApp(appIn.getText().toString().trim());
                    Settings.setDevSpoofLang(langIn.getText().toString().trim());
                    Settings.setDevSpoofProfile(PROFILE_CUSTOM);
                    if (onUpdated != null) onUpdated.run();
                    try {
                        BulletinFactory.of(fragment).createSuccessBulletin("Özel kimlik kaydedildi (yeniden başlatınca aktif).").show();
                    } catch (Throwable ignored) {}
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private static EditTextBoldCursor makeInput(Context ctx, String hint, String val) {
        EditTextBoldCursor et = new EditTextBoldCursor(ctx);
        et.setBackground(Theme.createEditTextDrawable(ctx, false));
        et.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        et.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        et.setHint(hint);
        et.setSingleLine(true);
        if (!TextUtils.isEmpty(val)) {
            et.setText(val);
            et.setSelection(val.length());
        }
        return et;
    }
}
