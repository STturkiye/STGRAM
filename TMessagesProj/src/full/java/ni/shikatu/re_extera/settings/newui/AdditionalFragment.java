package ni.shikatu.re_extera.settings.newui;

import android.text.TextUtils;
import ni.shikatu.re_extera.utils.Res;
import android.view.View;
import ni.shikatu.re_extera.utils.SettingsRegistryHelper;
import com.exteragram.messenger.utils.system.VibratorUtils;
import java.util.ArrayList;
import ni.shikatu.re_extera.Defaults;
import ni.shikatu.re_extera.Main;
import ni.shikatu.re_extera.hooks.userconfig.isPremium;
import ni.shikatu.re_extera.localization.Localization;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.ui.RegexFiltersFragment;
import ni.shikatu.re_extera.ui.ShadowbanFragment;
import ni.shikatu.re_extera.utils.InternalUtils;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import ni.shikatu.re_extera.utils.UItemUtils;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

public class AdditionalFragment extends BasePreferencesActivityExtended {

    private enum AdditionalIds {
        IGNORE_FLAG_SECURE_ID,
        NO_FORWARD_ID,
        LOCAL_PREMIUM_ID,
        FILTERS_ID,
        SHADOWBAN_ID,
        CLEAR_DB_ID,
        EXPORT_DB_ID,
        IMPORT_DB_ID,
        EXPORT_SETTINGS_JSON_ID,
        IMPORT_SETTINGS_JSON_ID,
        DISABLE_ADS_ID,
        DISABLE_COLORED_REPLIES_ID,
        WORK_IN_BACKGROUND_ID,
        UNLOAD_HOOKS;

        public int getId() {
            return ordinal() + 1;
        }
    }

    public String getTitle() {
        return Localization.OTHER;
    }

    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        android.content.Context heroCtx = getParentActivity() != null ? getParentActivity() : getContext();
        if (heroCtx != null) {
            items.add(UItemUtils.setTransparent(UItem.asCustom(90012, ni.shikatu.re_extera.ui.StgramDrawables.createHeroBanner(
                    heroCtx,
                    ni.shikatu.re_extera.ui.StgramDrawables.ICON_SHIELD,
                    "Yedekleme ve Sistem",
                    "TEStgram JSON ayar yedeği, veritabanı aktarımı ve yerel sistem ayarları",
                    "VERİ & SİSTEM",
                    0,
                    0
            )), true));
        }
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(AdditionalIds.LOCAL_PREMIUM_ID.getId(), Localization.LOCAL_PREMIUM).setChecked(Settings.getLocalPremium() && !isPremium.isRealPremium(getCurrentAccount())), "reExteraLocalPremium", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(AdditionalIds.DISABLE_ADS_ID.getId(), Localization.DISABLE_ADS).setChecked(Settings.getDisableAds()), "reExteraDisableAds", this));
        items.add(UItemUtils.asShadow());

        items.add(UItemUtils.setLinkAlias(UItem.asCheck(AdditionalIds.WORK_IN_BACKGROUND_ID.getId(), Localization.WORK_IN_BACKGROUND).setChecked(Settings.getWorkInBackground()), "reExteraWorkInBackground", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(AdditionalIds.IGNORE_FLAG_SECURE_ID.getId(), Localization.REMOVE_FLAG_SECURE).setChecked(Settings.getRemoveFlagSecure()), "reExteraIgnoreFlagSecure", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(AdditionalIds.NO_FORWARD_ID.getId(), Localization.NO_FORWARD).setChecked(Settings.noForward()), "reExteraNoForward", this));
        items.add(UItem.asShadow(Localization.NO_FORWARD_ABOUT));

        items.add(UItemUtils.setLinkAlias(UItem.asButton(AdditionalIds.FILTERS_ID.getId(), Localization.FILTERS), "reExteraFiltersEnter", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(AdditionalIds.SHADOWBAN_ID.getId(), Localization.SHADOWBAN), "reExteraShadowban", this));
        items.add(UItem.asShadow(Localization.SHADOWBAN_ABOUT));

        items.add(UItem.asHeader("Tam TEStgram Yedeği (.json / .stgram)"));
        items.add(UItem.asButton(AdditionalIds.EXPORT_SETTINGS_JSON_ID.getId(), R.drawable.msg_download, "Tam TEStgram yedeği dışa aktar"));
        items.add(UItem.asButton(AdditionalIds.IMPORT_SETTINGS_JSON_ID.getId(), R.drawable.msg_retry, "TEStgram yedeğini geri yükle (.json / .stgram)"));
        items.add(UItem.asShadow("Tüm ayarları, yer imlerini, notları, kelime alarmlarını ve SQLite yapılandırma tablolarını (istisnalar, regex filtreleri, shadowban) tek dosyada yedekler."));

        items.add(UItem.asHeader("Veritabanı Yedeği"));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(AdditionalIds.CLEAR_DB_ID.getId(), Localization.CLEAR_DB), "reExteraClearDb", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(AdditionalIds.EXPORT_DB_ID.getId(), Localization.EXPORT_DB), "reExteraExportDb", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(AdditionalIds.IMPORT_DB_ID.getId(), Localization.IMPORT_DB), "reExteraImportDb", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(AdditionalIds.UNLOAD_HOOKS.getId(), Localization.UNLOAD_REEXTERA), "reExteraUnloadHooks", this));
        items.add(UItemUtils.asShadow());
    }

    /* JADX INFO: renamed from: ni.shikatu.re_extera.settings.newui.AdditionalFragment$1, reason: invalid class name */
    static /* synthetic */ class AnonymousClass1 {
        static final /* synthetic */ int[] $SwitchMap$ni$shikatu$re_extera$settings$newui$AdditionalFragment$AdditionalIds = new int[AdditionalIds.values().length];

        static {
            try {
                $SwitchMap$ni$shikatu$re_extera$settings$newui$AdditionalFragment$AdditionalIds[AdditionalIds.IGNORE_FLAG_SECURE_ID.ordinal()] = 1;
            } catch (NoSuchFieldError e) {
            }
            try {
                $SwitchMap$ni$shikatu$re_extera$settings$newui$AdditionalFragment$AdditionalIds[AdditionalIds.NO_FORWARD_ID.ordinal()] = 2;
            } catch (NoSuchFieldError e2) {
            }
            try {
                $SwitchMap$ni$shikatu$re_extera$settings$newui$AdditionalFragment$AdditionalIds[AdditionalIds.FILTERS_ID.ordinal()] = 3;
            } catch (NoSuchFieldError e3) {
            }
            try {
                $SwitchMap$ni$shikatu$re_extera$settings$newui$AdditionalFragment$AdditionalIds[AdditionalIds.SHADOWBAN_ID.ordinal()] = 4;
            } catch (NoSuchFieldError e4) {
            }
            try {
                $SwitchMap$ni$shikatu$re_extera$settings$newui$AdditionalFragment$AdditionalIds[AdditionalIds.LOCAL_PREMIUM_ID.ordinal()] = 5;
            } catch (NoSuchFieldError e5) {
            }
            try {
                $SwitchMap$ni$shikatu$re_extera$settings$newui$AdditionalFragment$AdditionalIds[AdditionalIds.CLEAR_DB_ID.ordinal()] = 6;
            } catch (NoSuchFieldError e6) {
            }
            try {
                $SwitchMap$ni$shikatu$re_extera$settings$newui$AdditionalFragment$AdditionalIds[AdditionalIds.EXPORT_DB_ID.ordinal()] = 7;
            } catch (NoSuchFieldError e7) {
            }
            try {
                $SwitchMap$ni$shikatu$re_extera$settings$newui$AdditionalFragment$AdditionalIds[AdditionalIds.IMPORT_DB_ID.ordinal()] = 8;
            } catch (NoSuchFieldError e8) {
            }
            try {
                $SwitchMap$ni$shikatu$re_extera$settings$newui$AdditionalFragment$AdditionalIds[AdditionalIds.EXPORT_SETTINGS_JSON_ID.ordinal()] = 9;
            } catch (NoSuchFieldError e8a) {
            }
            try {
                $SwitchMap$ni$shikatu$re_extera$settings$newui$AdditionalFragment$AdditionalIds[AdditionalIds.IMPORT_SETTINGS_JSON_ID.ordinal()] = 10;
            } catch (NoSuchFieldError e8b) {
            }
            try {
                $SwitchMap$ni$shikatu$re_extera$settings$newui$AdditionalFragment$AdditionalIds[AdditionalIds.DISABLE_ADS_ID.ordinal()] = 11;
            } catch (NoSuchFieldError e9) {
            }
            try {
                $SwitchMap$ni$shikatu$re_extera$settings$newui$AdditionalFragment$AdditionalIds[AdditionalIds.DISABLE_COLORED_REPLIES_ID.ordinal()] = 12;
            } catch (NoSuchFieldError e10) {
            }
            try {
                $SwitchMap$ni$shikatu$re_extera$settings$newui$AdditionalFragment$AdditionalIds[AdditionalIds.WORK_IN_BACKGROUND_ID.ordinal()] = 13;
            } catch (NoSuchFieldError e11) {
            }
            try {
                $SwitchMap$ni$shikatu$re_extera$settings$newui$AdditionalFragment$AdditionalIds[AdditionalIds.UNLOAD_HOOKS.ordinal()] = 14;
            } catch (NoSuchFieldError e12) {
            }
        }
    }

    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id <= 0 || item.id > AdditionalIds.values().length) {
            return;
        }
        switch (AnonymousClass1.$SwitchMap$ni$shikatu$re_extera$settings$newui$AdditionalFragment$AdditionalIds[AdditionalIds.values()[item.id - 1].ordinal()]) {
            case Defaults.ALWAYS /* 1 */:
                Settings.setRemoveFlagSecure(!Settings.getRemoveFlagSecure());
                refreshCheckBox(item, position, Settings.getRemoveFlagSecure());
                break;
            case 2:
                Settings.setNoForward(!Settings.noForward());
                refreshCheckBox(item, position, Settings.noForward());
                break;
            case 3:
                presentFragment(new RegexFiltersFragment());
                break;
            case 4:
                presentFragment(new ShadowbanFragment());
                break;
            case 5: {
                int account = getCurrentAccount();
                boolean enable = !Settings.getLocalPremium();
                if (enable) {
                    Settings.setRealPremium(account, false);
                }
                Settings.setLocalPremium(enable);
                if (enable) {
                    isPremium.refresh(account);
                } else {
                    isPremium.restore(account);
                }
                refreshCheckBox(item, position, enable);
                getNotificationCenter().postNotificationName(NotificationCenter.currentUserPremiumStatusChanged, new Object[0]);
                getNotificationCenter().postNotificationName(NotificationCenter.mainUserInfoChanged, new Object[0]);
                break;
            }
            case 6:
                showClearDbDialog();
                break;
            case 7:
                exportDb();
                break;
            case 8:
                importDb();
                break;
            case 9:
                exportSettingsJson();
                break;
            case 10:
                importSettingsJson();
                break;
            case 11:
                Settings.setDisableAds(!Settings.getDisableAds());
                refreshCheckBox(item, position, Settings.getDisableAds());
                break;
            case 12:
                Settings.setDisableColoredReplies(!Settings.getDisableColoredReplies());
                refreshCheckBox(item, position, Settings.getDisableColoredReplies());
                break;
            case 13:
                Settings.setWorkInBackground(!Settings.getWorkInBackground());
                refreshCheckBox(item, position, Settings.getWorkInBackground());
                break;
            case 14:
                Main.getInstance().onUnload();
                BulletinFactory.of(this).createSuccessBulletin(Localization.UNLOAD_SUCCESSFULL).show();
                break;
        }
    }

    public boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return super.onLongClick(item, view, position, x, y);
    }

    private void showClearDbDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle(Localization.CLEAR_DB + "?");
        builder.setPositiveButton(Localization.YES, new AlertDialog.OnButtonClickListener() { 
            public final void onClick(AlertDialog alertDialog, int i) {
                lambda$showClearDbDialog$2(alertDialog, i);
            }
        });
        builder.setNegativeButton(Localization.NO, new AlertDialog.OnButtonClickListener() { 
            public final void onClick(AlertDialog alertDialog, int i) {
                alertDialog.dismiss();
            }
        });
        builder.show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showClearDbDialog$2(AlertDialog dialog, int which) {
        final AlertDialog progressDialog = new AlertDialog(getContext(), 0);
        progressDialog.setTitle(Localization.CLEARING_NOW);
        progressDialog.setNegativeButton("", (AlertDialog.OnButtonClickListener) null);
        progressDialog.setCancelable(false);
        progressDialog.show();
        final int currentAccount = getCurrentAccount();
        new Thread(new Runnable() { 
            @Override // java.lang.Runnable
            public final void run() {
                AdditionalFragment.lambda$showClearDbDialog$1(currentAccount, progressDialog);
            }
        }).start();
    }

    static /* synthetic */ void lambda$showClearDbDialog$1(int currentAccount, final AlertDialog progressDialog) {
        InternalUtils.clearSavedMessages(currentAccount);
        progressDialog.getClass();
        AndroidUtilities.runOnUIThread(new Runnable() { 
            @Override // java.lang.Runnable
            public final void run() {
                progressDialog.dismiss();
            }
        });
    }

    private void exportSettingsJson() {
        android.content.Context ctx = getParentActivity();
        if (ctx == null) {
            writeBackupWithExtension(".stgram", null);
            return;
        }
        CharSequence[] formats = {
                "Parolalı AES-256-GCM Şifreli (.stgram)",
                "Şifresiz TEStgram Paketi (.stgram)",
                "Standart JSON (.json)"
        };
        int[] icons = {R.drawable.msg_secret, R.drawable.msg_download, R.drawable.msg_log};
        org.telegram.ui.ActionBar.BottomSheet.Builder b = new org.telegram.ui.ActionBar.BottomSheet.Builder(ctx, false, getResourceProvider());
        b.setTitle("Yedek Dosya Biçimi", true);
        b.setItems(formats, icons, new android.content.DialogInterface.OnClickListener() {
            @Override
            public void onClick(android.content.DialogInterface dialog, int which) {
                if (which == 0) {
                    promptEncryptedExportPassword();
                } else {
                    writeBackupWithExtension(which == 1 ? ".stgram" : ".json", null);
                }
            }
        });
        showDialog(b.create());
    }

    private void promptEncryptedExportPassword() {
        android.content.Context ctx = getParentActivity();
        if (ctx == null) return;
        final org.telegram.ui.Components.EditTextBoldCursor input = new org.telegram.ui.Components.EditTextBoldCursor(ctx);
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        input.setTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_dialogTextBlack));
        input.setHintTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_dialogTextHint));
        input.setBackground(org.telegram.ui.ActionBar.Theme.createEditTextDrawable(ctx, false));
        input.setHint("En az 6 karakter parola");

        android.widget.FrameLayout wrap = new android.widget.FrameLayout(ctx);
        wrap.addView(input, org.telegram.ui.Components.LayoutHelper.createFrame(-1, -2, 0, 24, 12, 24, 0));

        AlertDialog.Builder builder = new AlertDialog.Builder(ctx);
        builder.setTitle("AES-256-GCM Yedek Parolası");
        builder.setMessage("Bu parola geri yükleme sırasında gereklidir ve hiçbir yere kaydedilmez.");
        builder.setView(wrap);
        builder.setPositiveButton("Şifrele ve Kaydet", new AlertDialog.OnButtonClickListener() {
            @Override
            public void onClick(AlertDialog dialog, int which) {
                String pass = input.getText().toString();
                if (pass.length() < 6) {
                    BulletinFactory.of(AdditionalFragment.this).createErrorBulletin("Parola en az 6 karakter olmalıdır.").show();
                    return;
                }
                writeBackupWithExtension(".stgram", pass.toCharArray());
            }
        });
        builder.setNegativeButton("İptal", null);
        builder.show();
    }

    private void writeBackupWithExtension(final String ext, final char[] passphrase) {
        org.telegram.messenger.Utilities.globalQueue.postRunnable(new Runnable() {
            @Override
            public void run() {
                try {
                    String payload = Settings.exportAllSettingsJson();
                    if (payload == null) {
                        AndroidUtilities.runOnUIThread(new Runnable() {
                            @Override
                            public void run() {
                                BulletinFactory.of(AdditionalFragment.this).createErrorBulletin("Yedek oluşturulamadı.").show();
                            }
                        });
                        return;
                    }
                    if (passphrase != null && passphrase.length > 0) {
                        payload = ni.shikatu.re_extera.utils.BackupCryptoHelper.encrypt(payload, passphrase);
                        java.util.Arrays.fill(passphrase, '\0');
                    }
                    java.io.File downloads = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS);
                    final java.io.File dest = new java.io.File(downloads, "TEStgram_backup_" + System.currentTimeMillis() + ext);
                    try (java.io.FileOutputStream fos = new java.io.FileOutputStream(dest)) {
                        fos.write(payload.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                        fos.flush();
                    }
                    final boolean wasEncrypted = passphrase != null;
                    AndroidUtilities.runOnUIThread(new Runnable() {
                        @Override
                        public void run() {
                            BulletinFactory.of(AdditionalFragment.this).createSuccessBulletin(
                                    (wasEncrypted ? "Şifreli yedek kaydedildi: " : "Tam yedek kaydedildi: ") + dest.getName()
                            ).show();
                        }
                    });
                } catch (final Exception e) {
                    AndroidUtilities.runOnUIThread(new Runnable() {
                        @Override
                        public void run() {
                            BulletinFactory.of(AdditionalFragment.this).createErrorBulletin("Yedekleme hatası: " + e.getMessage()).show();
                        }
                    });
                }
            }
        });
    }

    private void importSettingsJson() {
        try {
            android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_GET_CONTENT);
            intent.setType("*/*");
            startActivityForResult(intent, 1338);
        } catch (Exception e) {
            BulletinFactory.of(this).createErrorBulletin("Geri yükleme hatası: " + e.getMessage()).show();
        }
    }

    private void exportDb() {
        try {
            java.io.File dbFile = new java.io.File(org.telegram.messenger.ApplicationLoader.applicationContext.getFilesDir(), ni.shikatu.re_extera.db.ReExteraDb.DB_NAME);
            if (!dbFile.exists()) {
                dbFile = org.telegram.messenger.ApplicationLoader.applicationContext.getDatabasePath(ni.shikatu.re_extera.db.ReExteraDb.DB_NAME);
            }
            if (dbFile.exists()) {
                java.io.File downloads = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS);
                java.io.File dest = new java.io.File(downloads, "TEStgram_db_" + System.currentTimeMillis() + ".db");
                
                java.io.InputStream is = new java.io.FileInputStream(dbFile);
                java.io.OutputStream os = new java.io.FileOutputStream(dest);
                byte[] buffer = new byte[1024];
                int length;
                while ((length = is.read(buffer)) > 0) {
                    os.write(buffer, 0, length);
                }
                os.flush();
                os.close();
                is.close();
                
                BulletinFactory.of(this).createSuccessBulletin(Localization.EXPORT_SUCCESSFUL).show();
            } else {
                BulletinFactory.of(this).createErrorBulletin(Localization.DB_NOT_FOUND).show();
            }
        } catch (Exception e) {
            BulletinFactory.of(this).createErrorBulletin(Localization.EXPORT_FAILED + e.getMessage()).show();
        }
    }

    private void importDb() {
        try {
            android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_GET_CONTENT);
            intent.setType("*/*");
            startActivityForResult(intent, 1337);
        } catch (Exception e) {
            BulletinFactory.of(this).createErrorBulletin(Localization.IMPORT_FAILED + e.getMessage()).show();
        }
    }

    private void applyImportedJson(String json) {
        int count = Settings.importAllSettingsJson(json);
        if (count >= 0) {
            ni.shikatu.re_extera.utils.ShadowbanCache.init();
            ni.shikatu.re_extera.utils.MessageUtils.updatePatterns();
            Localization.updateStrings();
            NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
            NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.starBalanceUpdated);
            BulletinFactory.of(this).createSuccessBulletin(count + " ayar ve kural geri yüklendi!").show();
            if (listView != null && listView.adapter != null) {
                listView.adapter.update(true);
            }
        } else {
            BulletinFactory.of(this).createErrorBulletin("Geçersiz TEStgram ayar dosyası.").show();
        }
    }

    private void promptDecryptAndImport(final String encryptedPayload) {
        android.content.Context ctx = getParentActivity();
        if (ctx == null) return;
        final org.telegram.ui.Components.EditTextBoldCursor input = new org.telegram.ui.Components.EditTextBoldCursor(ctx);
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        input.setTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_dialogTextBlack));
        input.setHintTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_dialogTextHint));
        input.setBackground(org.telegram.ui.ActionBar.Theme.createEditTextDrawable(ctx, false));
        input.setHint("Yedek şifreleme parolası");

        android.widget.FrameLayout wrap = new android.widget.FrameLayout(ctx);
        wrap.addView(input, org.telegram.ui.Components.LayoutHelper.createFrame(-1, -2, 0, 24, 12, 24, 0));

        AlertDialog.Builder builder = new AlertDialog.Builder(ctx);
        builder.setTitle("Şifreli TEStgram Yedeği");
        builder.setMessage("Bu yedek AES-256-GCM ile korunuyor. Açmak için parolayı girin.");
        builder.setView(wrap);
        builder.setPositiveButton("Çöz ve Yükle", new AlertDialog.OnButtonClickListener() {
            @Override
            public void onClick(AlertDialog dialog, int which) {
                final char[] pass = input.getText().toString().toCharArray();
                org.telegram.messenger.Utilities.globalQueue.postRunnable(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            final String plain = ni.shikatu.re_extera.utils.BackupCryptoHelper.decrypt(encryptedPayload, pass);
                            java.util.Arrays.fill(pass, '\0');
                            AndroidUtilities.runOnUIThread(new Runnable() {
                                @Override
                                public void run() {
                                    applyImportedJson(plain);
                                }
                            });
                        } catch (final Exception e) {
                            java.util.Arrays.fill(pass, '\0');
                            AndroidUtilities.runOnUIThread(new Runnable() {
                                @Override
                                public void run() {
                                    BulletinFactory.of(AdditionalFragment.this).createErrorBulletin("Parola hatalı veya dosya bozuk.").show();
                                }
                            });
                        }
                    }
                });
            }
        });
        builder.setNegativeButton("İptal", null);
        builder.show();
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, android.content.Intent data) {
        if (requestCode == 1338 && resultCode == android.app.Activity.RESULT_OK && data != null && data.getData() != null) {
            try {
                java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                try (java.io.InputStream is = org.telegram.messenger.ApplicationLoader.applicationContext.getContentResolver().openInputStream(data.getData())) {
                    if (is == null) throw new java.io.IOException("Dosya okunamadı");
                    byte[] buf = new byte[4096];
                    int n;
                    int total = 0;
                    while ((n = is.read(buf)) > 0) {
                        total += n;
                        if (total > 768 * 1024) throw new java.io.IOException("Dosya çok büyük (>768 KB)");
                        baos.write(buf, 0, n);
                    }
                }
                String raw = new String(baos.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
                if (ni.shikatu.re_extera.utils.BackupCryptoHelper.isEncrypted(raw)) {
                    promptDecryptAndImport(raw);
                } else {
                    applyImportedJson(raw);
                }
            } catch (Exception e) {
                BulletinFactory.of(this).createErrorBulletin("Geri yükleme hatası: " + e.getMessage()).show();
            }
            return;
        }
        if (requestCode == 1337 && resultCode == android.app.Activity.RESULT_OK && data != null) {
            try {
                java.io.InputStream is = org.telegram.messenger.ApplicationLoader.applicationContext.getContentResolver().openInputStream(data.getData());
                java.io.File dbFile = new java.io.File(org.telegram.messenger.ApplicationLoader.applicationContext.getFilesDir(), ni.shikatu.re_extera.db.ReExteraDb.DB_NAME);
                
                java.io.OutputStream os = new java.io.FileOutputStream(dbFile);
                byte[] buffer = new byte[1024];
                int length;
                while ((length = is.read(buffer)) > 0) {
                    os.write(buffer, 0, length);
                }
                os.flush();
                os.close();
                is.close();
                
                android.widget.Toast.makeText(org.telegram.messenger.ApplicationLoader.applicationContext, Localization.IMPORT_SUCCESSFUL, android.widget.Toast.LENGTH_LONG).show();
                
                AndroidUtilities.runOnUIThread(new Runnable() {
                    @Override
                    public void run() {
                        android.os.Process.killProcess(android.os.Process.myPid());
                    }
                }, 1500);
            } catch (Exception e) {
                BulletinFactory.of(this).createErrorBulletin(Localization.IMPORT_FAILED + e.getMessage()).show();
            }
        }
        super.onActivityResultFragment(requestCode, resultCode, data);
    }
}
