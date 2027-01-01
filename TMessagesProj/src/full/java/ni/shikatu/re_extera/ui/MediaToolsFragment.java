package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.view.View;
import java.io.File;
import java.io.FileInputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * Real-time Telegram Media & Cache Analyzer Studio.
 * Scans actual Telegram Images, Video, Audio, Documents and Cache folders on a background thread
 * and lets users clean any category individually with one tap. Zero emojis, 100% Theme.key_*.
 */
public class MediaToolsFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 1;
    private static final int ID_BAR = 2;
    private static final int ID_CLEAN_IMAGES = 101;
    private static final int ID_CLEAN_VIDEOS = 102;
    private static final int ID_CLEAN_AUDIO = 103;
    private static final int ID_CLEAN_DOCS = 104;
    private static final int ID_CLEAN_CACHE = 105;
    private static final int ID_RESCAN = 106;
    private static final int ID_DUP_SCAN = 107;
    private static final int ID_DUP_CLEAN = 108;
    private static final int ID_HD_PHOTOS = 201;

    private boolean scanning = true;
    private boolean dupScanning = false;
    private boolean dupScanned = false;
    private final ArrayList<File> duplicateFiles = new ArrayList<>();
    private long duplicateBytes = 0L;
    private long imgBytes, vidBytes, audBytes, docBytes, cacheBytes;
    private int imgFiles, vidFiles, audFiles, docFiles, cacheFiles;

    @Override
    public String getTitle() {
        return "Medya ve Önbellek Stüdyosu";
    }

    @Override
    public void onResume() {
        super.onResume();
        triggerScan();
    }

    private void triggerScan() {
        scanning = true;
        reloadList();
        Utilities.globalQueue.postRunnable(new Runnable() {
            @Override
            public void run() {
                final long[] rImg = scanDir(FileLoader.getDirectory(FileLoader.MEDIA_DIR_IMAGE));
                final long[] rVid = scanDir(FileLoader.getDirectory(FileLoader.MEDIA_DIR_VIDEO));
                final long[] rAud = scanDir(FileLoader.getDirectory(FileLoader.MEDIA_DIR_AUDIO));
                final long[] rDoc = scanDir(FileLoader.getDirectory(FileLoader.MEDIA_DIR_DOCUMENT));
                final long[] rCac = scanDir(FileLoader.getDirectory(FileLoader.MEDIA_DIR_CACHE));
                AndroidUtilities.runOnUIThread(new Runnable() {
                    @Override
                    public void run() {
                        imgBytes = rImg[0]; imgFiles = (int) rImg[1];
                        vidBytes = rVid[0]; vidFiles = (int) rVid[1];
                        audBytes = rAud[0]; audFiles = (int) rAud[1];
                        docBytes = rDoc[0]; docFiles = (int) rDoc[1];
                        cacheBytes = rCac[0]; cacheFiles = (int) rCac[1];
                        scanning = false;
                        reloadList();
                    }
                });
            }
        });
    }

    private static long[] scanDir(File dir) {
        long[] res = new long[2];
        if (dir == null || !dir.exists()) return res;
        scanRecursive(dir, res, 0);
        return res;
    }

    private static void scanRecursive(File f, long[] res, int depth) {
        if (f == null || depth > 5) return;
        if (f.isFile()) {
            res[0] += f.length();
            res[1] += 1;
            return;
        }
        File[] list = f.listFiles();
        if (list == null) return;
        for (int i = 0; i < list.length; i++) {
            scanRecursive(list[i], res, depth + 1);
        }
    }

    private static int clearDirContents(File dir) {
        if (dir == null || !dir.exists()) return 0;
        File[] list = dir.listFiles();
        if (list == null) return 0;
        int deleted = 0;
        for (int i = 0; i < list.length; i++) {
            File child = list[i];
            if (child == null) continue;
            if (child.isDirectory()) {
                deleted += clearDirContents(child);
            } else if (!".nomedia".equals(child.getName()) && child.delete()) {
                deleted++;
            }
        }
        return deleted;
    }

    private static String fmtSize(long bytes) {
        if (bytes < 1024L) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb);
        double mb = kb / 1024.0;
        if (mb < 1024.0) return String.format(Locale.US, "%.2f MB", mb);
        return String.format(Locale.US, "%.2f GB", mb / 1024.0);
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
        long total = imgBytes + vidBytes + audBytes + docBytes + cacheBytes;
        int totalFiles = imgFiles + vidFiles + audFiles + docFiles + cacheFiles;

        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_SPARKLE,
                    "Medya ve Önbellek Stüdyosu",
                    scanning ? "Telegram medya klasörleri taranıyor..." : ("Toplam " + fmtSize(total) + " · " + totalFiles + " dosya"),
                    scanning ? "TARANIYOR" : fmtSize(total),
                    0,
                    0
            )).setTransparent(true));
        }

        items.add(UItem.asHeader("Klasör Bazlı Temizlik (Dokunarak Temizle)"));
        items.add(UItem.asButton(ID_CLEAN_IMAGES, R.drawable.msg_photos, "Fotoğraflar", fmtSize(imgBytes) + " (" + imgFiles + ")"));
        items.add(UItem.asButton(ID_CLEAN_VIDEOS, R.drawable.msg_videocall, "Videolar", fmtSize(vidBytes) + " (" + vidFiles + ")"));
        items.add(UItem.asButton(ID_CLEAN_AUDIO, R.drawable.msg_voice_unmuted, "Sesli Mesajlar ve Sesler", fmtSize(audBytes) + " (" + audFiles + ")"));
        items.add(UItem.asButton(ID_CLEAN_DOCS, R.drawable.msg_folders, "Belgeler ve Dosyalar", fmtSize(docBytes) + " (" + docFiles + ")"));
        items.add(UItem.asButton(ID_CLEAN_CACHE, R.drawable.msg_delete, "Genel Önbellek (Cache)", fmtSize(cacheBytes) + " (" + cacheFiles + ")"));
        items.add(UItem.asButton(ID_RESCAN, R.drawable.msg_reset, "Klasörleri Yeniden Tara"));
        items.add(UItem.asShadow("Silinen önbellek dosyaları bulut sohbetlerinden gerektiğinde tekrar indirilir; mesajlarınız silinmez."));

        items.add(UItem.asHeader("Yinelenen Medya Avcısı (SHA-256)"));
        items.add(UItem.asButton(ID_DUP_SCAN, R.drawable.msg_search, "Kopya Fotoğraf ve Videoları Tara",
                dupScanning ? "Taranıyor..." : (dupScanned ? (duplicateFiles.size() + " kopya") : "Başlat")));
        if (dupScanned && !duplicateFiles.isEmpty()) {
            items.add(UItem.asButton(ID_DUP_CLEAN, R.drawable.msg_delete,
                    "Kopyaları Temizle (" + duplicateFiles.size() + " dosya)", fmtSize(duplicateBytes) + " kazan"));
        }
        items.add(UItem.asShadow("Aynı boyutta ve birebir aynı SHA-256 özetli kopyaları bulur. Her gruptan her zaman 1 orijinal kopya korunur."));

        items.add(UItem.asHeader("Hızlı Medya Kalitesi"));
        items.add(UItem.asCheck(ID_HD_PHOTOS, "Varsayılan HD Fotoğraf Gönderimi").setChecked(SharedConfig.photoHighQualityDefault));
        items.add(UItem.asShadow());
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_RESCAN) {
            triggerScan();
        } else if (item.id == ID_DUP_SCAN) {
            if (!dupScanning) triggerDuplicateScan();
        } else if (item.id == ID_DUP_CLEAN) {
            confirmCleanDuplicates();
        } else if (item.id == ID_HD_PHOTOS) {
            boolean next = !SharedConfig.photoHighQualityDefault;
            SharedConfig.photoHighQualityDefault = next;
            MessagesController.getGlobalMainSettings().edit().putBoolean("photoHighQualityDefault", next).apply();
            reloadList();
        } else if (item.id == ID_CLEAN_IMAGES) {
            confirmClean("Fotoğraflar", FileLoader.MEDIA_DIR_IMAGE, imgBytes);
        } else if (item.id == ID_CLEAN_VIDEOS) {
            confirmClean("Videolar", FileLoader.MEDIA_DIR_VIDEO, vidBytes);
        } else if (item.id == ID_CLEAN_AUDIO) {
            confirmClean("Sesli Mesajlar", FileLoader.MEDIA_DIR_AUDIO, audBytes);
        } else if (item.id == ID_CLEAN_DOCS) {
            confirmClean("Belgeler", FileLoader.MEDIA_DIR_DOCUMENT, docBytes);
        } else if (item.id == ID_CLEAN_CACHE) {
            confirmClean("Genel Önbellek", FileLoader.MEDIA_DIR_CACHE, cacheBytes);
        }
    }

    private void confirmClean(final String label, final int dirType, final long bytes) {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        if (bytes <= 0L) {
            BulletinFactory.of(this).createSimpleBulletin(R.drawable.msg_info, label + " zaten temiz").show();
            return;
        }
        new AlertDialog.Builder(ctx)
                .setTitle(label + " Temizlensin mi?")
                .setMessage(fmtSize(bytes) + " boyutundaki yerel önbellek dosyaları silinecek. Sohbetleriniz ve buluttaki medyalarınız etkilenmez.")
                .setNegativeButton("Vazgeç", null)
                .setPositiveButton("Temizle", new AlertDialog.OnButtonClickListener() {
                    @Override
                    public void onClick(AlertDialog dialog, int which) {
                        Utilities.globalQueue.postRunnable(new Runnable() {
                            @Override
                            public void run() {
                                final int count = clearDirContents(FileLoader.getDirectory(dirType));
                                AndroidUtilities.runOnUIThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        BulletinFactory.of(MediaToolsFragment.this)
                                                .createSimpleBulletin(R.drawable.msg_delete, label + ": " + count + " dosya temizlendi")
                                                .show();
                                        triggerScan();
                                    }
                                });
                            }
                        });
                    }
                })
                .show();
    }

    private void triggerDuplicateScan() {
        dupScanning = true;
        dupScanned = false;
        duplicateFiles.clear();
        duplicateBytes = 0L;
        reloadList();
        Utilities.globalQueue.postRunnable(new Runnable() {
            @Override
            public void run() {
                HashMap<Long, ArrayList<File>> bySize = new HashMap<>();
                int[] dirs = {FileLoader.MEDIA_DIR_IMAGE, FileLoader.MEDIA_DIR_VIDEO,
                        FileLoader.MEDIA_DIR_AUDIO, FileLoader.MEDIA_DIR_DOCUMENT};
                for (int d : dirs) {
                    collectForDup(FileLoader.getDirectory(d), bySize, 0);
                }
                final ArrayList<File> found = new ArrayList<>();
                long wasted = 0L;
                for (ArrayList<File> group : bySize.values()) {
                    if (group.size() < 2) continue;
                    HashMap<String, File> seenHash = new HashMap<>();
                    for (File f : group) {
                        String h = quickSha256(f);
                        if (h == null) continue;
                        if (seenHash.containsKey(h)) {
                            found.add(f);
                            wasted += f.length();
                        } else {
                            seenHash.put(h, f);
                        }
                    }
                }
                final long totalWasted = wasted;
                AndroidUtilities.runOnUIThread(new Runnable() {
                    @Override
                    public void run() {
                        duplicateFiles.clear();
                        duplicateFiles.addAll(found);
                        duplicateBytes = totalWasted;
                        dupScanning = false;
                        dupScanned = true;
                        reloadList();
                        BulletinFactory.of(MediaToolsFragment.this).createSimpleBulletin(
                                R.drawable.msg_search,
                                found.isEmpty() ? "Kopya medya bulunamadı!" : (found.size() + " kopya dosya bulundu (" + fmtSize(totalWasted) + ")")
                        ).show();
                    }
                });
            }
        });
    }

    private static void collectForDup(File f, HashMap<Long, ArrayList<File>> bySize, int depth) {
        if (f == null || depth > 4 || !f.exists()) return;
        if (f.isFile()) {
            if (".nomedia".equals(f.getName()) || f.length() < 1024L || f.length() > 150L * 1024L * 1024L) return;
            ArrayList<File> list = bySize.get(f.length());
            if (list == null) {
                list = new ArrayList<>();
                bySize.put(f.length(), list);
            }
            list.add(f);
            return;
        }
        File[] children = f.listFiles();
        if (children == null) return;
        for (int i = 0; i < children.length; i++) {
            collectForDup(children[i], bySize, depth + 1);
        }
    }

    private static String quickSha256(File f) {
        FileInputStream fis = null;
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            fis = new FileInputStream(f);
            byte[] buf = new byte[32768];
            int n;
            while ((n = fis.read(buf)) != -1) {
                md.update(buf, 0, n);
            }
            byte[] dig = md.digest();
            StringBuilder sb = new StringBuilder(dig.length * 2);
            for (byte b : dig) sb.append(String.format("%02x", b & 0xFF));
            return sb.toString();
        } catch (Throwable t) {
            return null;
        } finally {
            if (fis != null) {
                try { fis.close(); } catch (Throwable ignored) {}
            }
        }
    }

    private void confirmCleanDuplicates() {
        Context ctx = getParentActivity();
        if (ctx == null || duplicateFiles.isEmpty()) return;
        final ArrayList<File> toDelete = new ArrayList<>(duplicateFiles);
        new AlertDialog.Builder(ctx)
                .setTitle("Kopya Dosyalar Silinsin mi?")
                .setMessage(toDelete.size() + " adet yinelenen dosya (" + fmtSize(duplicateBytes) + ") silinecek. Her grubun orijinal kopyası korunur.")
                .setNegativeButton("Vazgeç", null)
                .setPositiveButton("Sil", new AlertDialog.OnButtonClickListener() {
                    @Override
                    public void onClick(AlertDialog dialog, int which) {
                        Utilities.globalQueue.postRunnable(new Runnable() {
                            @Override
                            public void run() {
                                int removed = 0;
                                for (File f : toDelete) {
                                    if (f.exists() && f.delete()) removed++;
                                }
                                final int rCount = removed;
                                AndroidUtilities.runOnUIThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        duplicateFiles.clear();
                                        duplicateBytes = 0L;
                                        dupScanned = false;
                                        BulletinFactory.of(MediaToolsFragment.this)
                                                .createSimpleBulletin(R.drawable.msg_delete, rCount + " kopya dosya temizlendi")
                                                .show();
                                        triggerScan();
                                    }
                                });
                            }
                        });
                    }
                })
                .show();
    }

    private void reloadList() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }
}
