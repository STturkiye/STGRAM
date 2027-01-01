package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;
import java.io.FileInputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Locale;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import ni.shikatu.re_extera.utils.ClipboardAutoClearHelper;
import ni.shikatu.re_extera.utils.ExifCleanerHelper;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * Local File Integrity (SHA-256 / SHA-1 / MD5) Verifier & Lossless JPEG EXIF Cleaner (13.2.2.47).
 *  - Streaming digest calculation on background thread (safe for 120 MB+ APKs).
 *  - Quick-pick recent Telegram Documents / Images without needing extra permissions.
 *  - Zero raw Unicode emojis, 100% Telegram Theme.key_* UI.
 */
public class FileHashVerifierFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 1;
    private static final int ID_PICK_DOC = 10;
    private static final int ID_PICK_PATH = 11;
    private static final int ID_COMPARE_HASH = 12;
    private static final int ID_COPY_SHA256 = 13;
    private static final int ID_EXIF_CLEAN = 20;

    private String lastFileName = "";
    private long lastFileSize = 0L;
    private String lastSha256 = "";
    private String lastSha1 = "";
    private String lastMd5 = "";
    private String expectedHash = "";
    private boolean computing = false;
    private String lastExifSummary = "Henüz fotoğraf taranmadı";

    @Override
    public String getTitle() {
        return "SHA-256 Doğrulayıcı ve EXIF";
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
        String badge = computing ? "HESAPLANIYOR" : (lastSha256.isEmpty() ? "HAZIR" : getMatchBadge());

        if (ctx != null) {
            String sub = lastFileName.isEmpty()
                    ? "İndirilen APK, ZIP veya belgelerin gerçek SHA-256 özetini hesapla ve EXIF temizle"
                    : (lastFileName + " · " + fmtSize(lastFileSize));
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_SHIELD,
                    "Dosya Bütünlüğü ve EXIF",
                    sub,
                    badge,
                    0,
                    0
            )).setTransparent(true));
        }

        items.add(UItem.asHeader("Dosya Özeti (SHA-256 / SHA-1 / MD5)"));
        items.add(UItem.asButton(ID_PICK_DOC, R.drawable.msg_folders, "Son Telegram Dosyasını Seç", "Belgeler & Önbellek"));
        items.add(UItem.asButton(ID_PICK_PATH, R.drawable.msg_search, "Dosya Yolu Girerek Hesapla", "/sdcard/Download/..."));
        items.add(UItem.asButton(ID_COMPARE_HASH, R.drawable.msg_secret, "Beklenen Hash ile Karşılaştır",
                expectedHash.isEmpty() ? "Hash Yapıştır" : shortHash(expectedHash)));

        if (!lastSha256.isEmpty() && ctx != null) {
            items.add(UItem.asCustom(90010, buildHashResultCard(ctx)).setTransparent(true));
            items.add(UItem.asButton(ID_COPY_SHA256, R.drawable.msg_copy, "SHA-256 Özetini Kopyala"));
        }
        items.add(UItem.asShadow("Büyük dosyalar (APK / ZIP) belleği doldurmadan 64 KB akış parçalarıyla yerel olarak hesaplanır."));

        items.add(UItem.asHeader("Kayıpsız JPEG EXIF / GPS Temizleyici"));
        items.add(UItem.asButton(ID_EXIF_CLEAN, R.drawable.msg_photos, "Son JPEG Fotoğrafın EXIF Bilgisini Temizle", lastExifSummary));
        items.add(UItem.asShadow("GPS konum, kamera modeli, çekim tarihi ve XMP/IPTC meta verilerini görüntü kalitesini hiç bozmadan (yeniden sıkıştırmadan) siler."));
    }

    private String getMatchBadge() {
        if (expectedHash.isEmpty()) return "SHA-256 HAZIR";
        String cleanExp = expectedHash.replaceAll("\\s+", "").toLowerCase(Locale.US);
        if (cleanExp.equals(lastSha256.toLowerCase(Locale.US))
                || cleanExp.equals(lastSha1.toLowerCase(Locale.US))
                || cleanExp.equals(lastMd5.toLowerCase(Locale.US))) {
            return "EŞLEŞTİ";
        }
        return "EŞLEŞMEDİ";
    }

    private View buildHashResultCard(Context ctx) {
        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(4), AndroidUtilities.dp(12), AndroidUtilities.dp(4));

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(12), AndroidUtilities.dp(14), AndroidUtilities.dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(14));
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        bg.setStroke(Math.max(1, AndroidUtilities.dp(1)), Theme.getColor(Theme.key_divider));
        card.setBackground(bg);

        addHashLine(ctx, card, "SHA-256", lastSha256);
        addHashLine(ctx, card, "SHA-1", lastSha1);
        addHashLine(ctx, card, "MD5", lastMd5);

        if (!expectedHash.isEmpty()) {
            boolean match = "EŞLEŞTİ".equals(getMatchBadge());
            TextView mv = new TextView(ctx);
            mv.setText(match ? "Doğrulama Başarılı: Dosya özeti birebir eşleşiyor." : "Dikkat: Dosya özeti beklenen değerle eşleşmiyor!");
            mv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
            mv.setTypeface(AndroidUtilities.bold());
            mv.setTextColor(match ? 0xFF16A34A : Theme.getColor(Theme.key_text_RedBold));
            card.addView(mv, LayoutHelper.createLinear(-1, -2, 0, 0, 6, 0, 0));
        }

        wrap.addView(card);
        return wrap;
    }

    private void addHashLine(Context ctx, LinearLayout parent, String label, String val) {
        TextView tv = new TextView(ctx);
        tv.setText(label + ": " + val);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f);
        tv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        tv.setPadding(0, AndroidUtilities.dp(2), 0, AndroidUtilities.dp(2));
        parent.addView(tv);
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_PICK_DOC) {
            showRecentFilesPicker(false);
        } else if (item.id == ID_PICK_PATH) {
            showPathInputSheet();
        } else if (item.id == ID_COMPARE_HASH) {
            showExpectedHashSheet();
        } else if (item.id == ID_COPY_SHA256) {
            if (!lastSha256.isEmpty() && AndroidUtilities.addToClipboard(lastSha256)) {
                ClipboardAutoClearHelper.scheduleIfEnabled(getParentActivity(), lastSha256);
                BulletinFactory.of(this).createCopyBulletin("SHA-256 panoya kopyalandı").show();
            }
        } else if (item.id == ID_EXIF_CLEAN) {
            showRecentFilesPicker(true);
        }
    }

    private void showRecentFilesPicker(final boolean jpegOnly) {
        final Context ctx = getParentActivity();
        if (ctx == null) return;
        ArrayList<File> files = collectRecentFiles(jpegOnly);
        if (files.isEmpty()) {
            BulletinFactory.of(this).createSimpleBulletin(R.drawable.msg_info,
                    jpegOnly ? "Telegram klasöründe JPEG fotoğraf bulunamadı" : "Telegram klasöründe dosya bulunamadı").show();
            return;
        }
        final File[] arr = files.toArray(new File[0]);
        CharSequence[] labels = new CharSequence[arr.length];
        for (int i = 0; i < arr.length; i++) {
            labels[i] = arr[i].getName() + " (" + fmtSize(arr[i].length()) + ")";
        }
        new AlertDialog.Builder(ctx)
                .setTitle(jpegOnly ? "EXIF Temizlenecek JPEG Seç" : "Doğrulanacak Dosya Seç")
                .setItems(labels, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        if (jpegOnly) {
                            runExifStrip(arr[which]);
                        } else {
                            computeHashes(arr[which]);
                        }
                    }
                })
                .setNegativeButton("Vazgeç", null)
                .show();
    }

    private ArrayList<File> collectRecentFiles(boolean jpegOnly) {
        ArrayList<File> res = new ArrayList<>();
        int[] dirs = jpegOnly
                ? new int[]{FileLoader.MEDIA_DIR_IMAGE, FileLoader.MEDIA_DIR_DOCUMENT}
                : new int[]{FileLoader.MEDIA_DIR_DOCUMENT, FileLoader.MEDIA_DIR_CACHE, FileLoader.MEDIA_DIR_IMAGE};
        for (int d : dirs) {
            File dir = FileLoader.getDirectory(d);
            if (dir == null || !dir.exists()) continue;
            File[] children = dir.listFiles();
            if (children == null) continue;
            for (File f : children) {
                if (f == null || !f.isFile() || ".nomedia".equals(f.getName())) continue;
                String low = f.getName().toLowerCase(Locale.US);
                if (jpegOnly && !(low.endsWith(".jpg") || low.endsWith(".jpeg"))) continue;
                res.add(f);
            }
        }
        Collections.sort(res, new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                return Long.compare(b.lastModified(), a.lastModified());
            }
        });
        while (res.size() > 25) res.remove(res.size() - 1);
        return res;
    }

    private void computeHashes(final File file) {
        if (file == null || !file.exists() || !file.isFile()) {
            BulletinFactory.of(this).createSimpleBulletin(R.drawable.msg_info, "Dosya bulunamadı veya okunamıyor").show();
            return;
        }
        computing = true;
        lastFileName = file.getName();
        lastFileSize = file.length();
        reloadList();

        Utilities.globalQueue.postRunnable(new Runnable() {
            @Override
            public void run() {
                try {
                    MessageDigest s256 = MessageDigest.getInstance("SHA-256");
                    MessageDigest s1 = MessageDigest.getInstance("SHA-1");
                    MessageDigest md5 = MessageDigest.getInstance("MD5");
                    byte[] buf = new byte[65536];
                    FileInputStream fis = new FileInputStream(file);
                    try {
                        int n;
                        while ((n = fis.read(buf)) != -1) {
                            s256.update(buf, 0, n);
                            s1.update(buf, 0, n);
                            md5.update(buf, 0, n);
                        }
                    } finally {
                        fis.close();
                    }
                    final String h256 = toHex(s256.digest());
                    final String h1 = toHex(s1.digest());
                    final String h5 = toHex(md5.digest());
                    AndroidUtilities.runOnUIThread(new Runnable() {
                        @Override
                        public void run() {
                            lastSha256 = h256;
                            lastSha1 = h1;
                            lastMd5 = h5;
                            computing = false;
                            reloadList();
                        }
                    });
                } catch (final Throwable t) {
                    AndroidUtilities.runOnUIThread(new Runnable() {
                        @Override
                        public void run() {
                            computing = false;
                            reloadList();
                            BulletinFactory.of(FileHashVerifierFragment.this)
                                    .createSimpleBulletin(R.drawable.msg_info, "Hesaplama hatası: " + t.getMessage()).show();
                        }
                    });
                }
            }
        });
    }

    private void runExifStrip(final File file) {
        Utilities.globalQueue.postRunnable(new Runnable() {
            @Override
            public void run() {
                try {
                    File cleanDir = FileLoader.getDirectory(FileLoader.MEDIA_DIR_IMAGE);
                    final File out = new File(cleanDir != null ? cleanDir : file.getParentFile(),
                            "clean_" + System.currentTimeMillis() + ".jpg");
                    final ExifCleanerHelper.StripResult res = ExifCleanerHelper.stripToFile(file, out);
                    AndroidUtilities.runOnUIThread(new Runnable() {
                        @Override
                        public void run() {
                            if (!res.isJpeg) {
                                lastExifSummary = "Geçerli JPEG değil";
                                BulletinFactory.of(FileHashVerifierFragment.this)
                                        .createSimpleBulletin(R.drawable.msg_info, "Seçilen dosya geçerli JPEG formatında değil").show();
                            } else {
                                lastExifSummary = res.removedMetadataBytes > 0
                                        ? (fmtSize(res.removedMetadataBytes) + " meta silindi")
                                        : "EXIF zaten temiz";
                                BulletinFactory.of(FileHashVerifierFragment.this)
                                        .createSimpleBulletin(R.drawable.msg_photos,
                                                res.removedMetadataBytes > 0
                                                        ? ("EXIF temizlendi (" + fmtSize(res.removedMetadataBytes) + " silindi): " + out.getName())
                                                        : "Bu fotoğrafta gizli EXIF/GPS verisi bulunmadı").show();
                            }
                            reloadList();
                        }
                    });
                } catch (final Throwable t) {
                    AndroidUtilities.runOnUIThread(new Runnable() {
                        @Override
                        public void run() {
                            BulletinFactory.of(FileHashVerifierFragment.this)
                                    .createSimpleBulletin(R.drawable.msg_info, "EXIF temizleme hatası: " + t.getMessage()).show();
                        }
                    });
                }
            }
        });
    }

    private void showPathInputSheet() {
        showSimpleInputSheet("Dosya Yolu Gir", "/storage/emulated/0/Download/dosya.apk", lastFileName, new TextCb() {
            @Override
            public void onText(String val) {
                computeHashes(new File(val));
            }
        });
    }

    private void showExpectedHashSheet() {
        showSimpleInputSheet("Beklenen Hash (SHA-256 / SHA-1 / MD5)", "Karşılaştırılacak özeti yapıştır...", expectedHash, new TextCb() {
            @Override
            public void onText(String val) {
                expectedHash = val.trim();
                reloadList();
            }
        });
    }

    private interface TextCb {
        void onText(String val);
    }

    private void showSimpleInputSheet(String title, String hint, String initial, final TextCb cb) {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        BottomSheet.Builder builder = new BottomSheet.Builder(ctx, true, getResourceProvider());
        final BottomSheet[] ref = new BottomSheet[1];

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(18));

        TextView head = new TextView(ctx);
        head.setText(title);
        head.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16.5f);
        head.setTypeface(AndroidUtilities.bold());
        head.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        root.addView(head, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 8));

        final EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setText(initial != null ? initial : "");
        et.setSingleLine(true);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        et.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        et.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        et.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        et.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(10));
        GradientDrawable ibg = new GradientDrawable();
        ibg.setCornerRadius(AndroidUtilities.dp(12));
        ibg.setStroke(Math.max(1, AndroidUtilities.dp(1)), Theme.getColor(Theme.key_divider));
        ibg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        et.setBackground(ibg);
        root.addView(et, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 12));

        TextView okBtn = new TextView(ctx);
        okBtn.setText("Uygula");
        okBtn.setGravity(Gravity.CENTER);
        okBtn.setTypeface(AndroidUtilities.bold());
        okBtn.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
        GradientDrawable sbg = new GradientDrawable();
        sbg.setCornerRadius(AndroidUtilities.dp(12));
        sbg.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        okBtn.setBackground(sbg);
        okBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String val = et.getText().toString().trim();
                if (ref[0] != null) ref[0].dismiss();
                if (!val.isEmpty()) cb.onText(val);
            }
        });
        root.addView(okBtn, LayoutHelper.createLinear(-1, 44));
        builder.setCustomView(root);
        ref[0] = builder.create();
        showDialog(ref[0]);
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) sb.append(String.format("%02x", b & 0xFF));
        return sb.toString();
    }

    private static String shortHash(String h) {
        if (h == null || h.length() <= 14) return h;
        return h.substring(0, 8) + "..." + h.substring(h.length() - 6);
    }

    private static String fmtSize(long bytes) {
        if (bytes < 1024L) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb);
        double mb = kb / 1024.0;
        return String.format(Locale.US, "%.2f MB", mb);
    }

    private void reloadList() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }
}
