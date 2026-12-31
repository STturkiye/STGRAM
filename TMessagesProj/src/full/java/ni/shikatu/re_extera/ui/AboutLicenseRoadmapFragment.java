package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import ni.shikatu.re_extera.utils.SafeModeGuard;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * Uygulama ici Hakkinda, GPL-3.0 / exteraGram Ek Sartlari Uyum ve Resmi Yol Haritasi Ekrani.
 * Sifir ham Unicode emoji ve %100 Telegram Theme.key_* uyumludur.
 */
public class AboutLicenseRoadmapFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 1;
    private static final int ID_BUILD_VERSION = 2;
    private static final int ID_BUILD_PACKAGE = 3;
    private static final int ID_BUILD_SIGNATURE = 4;
    private static final int ID_LINK_EXTERAGRAM = 10;
    private static final int ID_LINK_TELEGRAM = 11;
    private static final int ID_LINK_GPL3 = 12;
    private static final int ID_LINK_COMMUNITY = 13;
    private static final int ID_ATTRIBUTION_REEXTERA = 14;
    private static final int ID_OPEN_CHANGELOG = 20;
    private static final int ID_COPY_DIAGNOSTICS = 21;
    private static final int ID_ROADMAP_BASE = 100;

    private static final String URL_EXTERAGRAM = "https://github.com/exteraSquad/exteraGram";
    private static final String URL_TELEGRAM = "https://github.com/DrKLO/Telegram";
    private static final String URL_GPL3 = "https://www.gnu.org/licenses/gpl-3.0.html";
    private static final String URL_COMMUNITY = "https://t.me/stgramua";

    private static final String[][] ROADMAP_STAGES = {
            {
                    "v1.0 (13.2.2.25) · YAYIN ADAYI [AKTİF]",
                    "Kararlılık, Güvenlik Sertleştirmesi ve Lisans Uyumu",
                    "Düzenleme Geçmişi Kelime Farkı (Diff), Biyometrik + PBKDF2 Kasa Kilidi, AES-256-GCM Şifreli .stgram Yedekleme, Onay Kalkanı v2, MTProto Maskeli Tanı Koklayıcısı ve GPL-3.0 / exteraGram Ek Şartları uyum ekranı."
            },
            {
                    "v1.1 (13.2.2.3x) · KISA VADELİ PLAN",
                    "Görsel Kimlik Cilası ve Uygulama İçi OTA Güncelleyici",
                    "Özgün Canvas / AnimatedVectorDrawable açılış animasyonu, Android 13+ Monochrome adaptif ikon seti, imza doğrulamalı GitHub Releases OTA Güncelleyici ve Sohbet İçi Özelleştirilebilir Mini Hızlı Çubuk."
            },
            {
                    "v1.2 (13.2.2.4x) · ORTA VADELİ PLAN",
                    "Akıllı Otomasyon, Ses İyileştirmeleri ve Grup Moderasyonu",
                    "Tekrarlayan / Şablonlu Akıllı Yerel Mesaj Planlayıcı, Sohbet Başına İnce Hayalet Matrisi, Sesli Mesajlarda Sessizlik Atlama (Silence Skip) ve Grup Yöneticisi Anti-Raid Temizlik Paketi."
            },
            {
                    "v2.0 (13.4.6+ Tabanı) · UZUN VADELİ HEDEF",
                    "Yeni Nesil Üst Akım Çekirdek Göçü",
                    "Güncel resmi Telegram ve exteraGram üst akımına (mtproto-engine, WebRTC m159, yenilenmiş JNI katmanı) kalıcı imzayı ve .stgram yedek uyumluluğunu bozmadan tam geçiş."
            }
    };

    @Override
    public String getTitle() {
        return "Hakkında, Lisans ve Yol Haritası";
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
        String pkgName = resolvePackageName();

        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_SHIELD,
                    "TEStgram Hakkında ve Lisans",
                    "exteraGram 13.2.2 ve Telegram for Android tabanlı bağımsız açık kaynak istemcisi",
                    "v" + BuildVars.BUILD_VERSION_STRING + " · GPL-3.0",
                    0,
                    0
            )).setTransparent(true));
        }

        items.add(UItem.asHeader("Yapı ve İmza Bilgileri"));
        items.add(UItem.asButton(ID_BUILD_VERSION, R.drawable.msg_info, "Uygulama Sürümü", "v" + BuildVars.BUILD_VERSION_STRING + " (" + BuildVars.BUILD_VERSION + ")"));
        items.add(UItem.asButton(ID_BUILD_PACKAGE, R.drawable.msg_settings, "Paket Kimliği", pkgName));
        items.add(UItem.asButton(ID_BUILD_SIGNATURE, R.drawable.msg_secret, "İmzalama ve Bütünlük", "Kalıcı İmza · APK Sig Block 42"));
        items.add(UItem.asShadow("Kalıcı imzalama sayesinde resmi güncellemeler mevcut verilerinizi ve oturumlarınızı silmeden doğrudan üzerine kurulur."));

        items.add(UItem.asHeader("Açık Kaynak Atıfları ve Lisans (GPL-3.0)"));
        items.add(UItem.asButton(ID_LINK_EXTERAGRAM, R.drawable.msg_link2, "exteraGram Açık Kaynak Tabanı", "exteraSquad/exteraGram"));
        items.add(UItem.asButton(ID_LINK_TELEGRAM, R.drawable.msg_link2, "Telegram for Android Çekirdeği", "DrKLO/Telegram"));
        items.add(UItem.asButton(ID_LINK_GPL3, R.drawable.msg_log, "GNU General Public License v3.0", "gnu.org/licenses/gpl-3.0"));
        items.add(UItem.asButton(ID_ATTRIBUTION_REEXTERA, R.drawable.msg_info, "re:extera ve Bileşen Telif Bildirimleri", "Detayları Gör"));
        items.add(UItem.asButton(ID_LINK_COMMUNITY, R.drawable.msg_groups, "STGRAM Güncelleme ve Duyurular", "@stgramua"));
        items.add(UItem.asShadow(
                "Yasal Bildirim (ADDITIONAL_TERMS.md §1–§3 ve GPL-3.0 §5(d)): TEStgram (" + pkgName + "), "
                + "exteraGram (https://github.com/exteraSquad/exteraGram) ve Telegram for Android açık kaynak kodları temel alınarak "
                + "GNU GPL v3.0 ve exteraGram Ek Şartları kapsamında geliştirilen bağımsız, değiştirilmiş bir sürümdür. "
                + "Resmi bir exteraGram veya Telegram ürünü değildir ve orijinal yazarlar tarafından onaylandığı iddia edilmez."
        ));

        items.add(UItem.asHeader("Resmi Güncelleme Yol Haritası"));
        if (ctx != null) {
            for (int i = 0; i < ROADMAP_STAGES.length; i++) {
                items.add(UItem.asCustom(
                        ID_ROADMAP_BASE + i,
                        buildRoadmapCard(ctx, ROADMAP_STAGES[i][0], ROADMAP_STAGES[i][1], ROADMAP_STAGES[i][2], i == 0)
                ).setTransparent(true));
            }
        }
        items.add(UItem.asShadow("Yol haritası adımları kararlılık ve veri güvenliği önceliğine göre aşamalı olarak yayınlanır."));

        items.add(UItem.asHeader("Tanı ve Sürüm Kayıtları"));
        items.add(UItem.asButton(ID_OPEN_CHANGELOG, R.drawable.msg_recent, "Sürüm Zaman Çizelgesini Aç", "v" + BuildVars.BUILD_VERSION_STRING));
        items.add(UItem.asButton(ID_COPY_DIAGNOSTICS, R.drawable.msg_copy, "Tanı Özeti Kopyala (Kişisel Veri İçermez)"));
        items.add(UItem.asShadow("Hata bildirimlerinde kullanabileceğiniz bu özet yalnızca sürüm, Android SDK, ABI ve yerel mod durumunu içerir; hesap, telefon veya sohbet verisi içermez."));
    }

    private View buildRoadmapCard(Context ctx, String badge, String title, String desc, boolean activeStage) {
        int accent = activeStage
                ? Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4)
                : Theme.getColor(Theme.key_featuredStickers_addButton);

        LinearLayout outer = new LinearLayout(ctx);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(4), AndroidUtilities.dp(14), AndroidUtilities.dp(6));

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(12), AndroidUtilities.dp(14), AndroidUtilities.dp(12));

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(14));
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        bg.setStroke(
                Math.max(1, AndroidUtilities.dp(activeStage ? 1.25f : 0.75f)),
                activeStage ? Theme.multAlpha(accent, 0.55f) : Theme.getColor(Theme.key_divider)
        );
        card.setBackground(bg);

        TextView badgeTv = new TextView(ctx);
        badgeTv.setText(badge);
        badgeTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f);
        badgeTv.setTypeface(AndroidUtilities.bold());
        badgeTv.setTextColor(accent);
        card.addView(badgeTv);

        TextView titleTv = new TextView(ctx);
        titleTv.setText(title);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
        titleTv.setTypeface(AndroidUtilities.bold());
        titleTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        card.addView(titleTv, LayoutHelper.createLinear(-1, -2, 0, 0, 3, 0, 4));

        TextView descTv = new TextView(ctx);
        descTv.setText(desc);
        descTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
        descTv.setLineSpacing(AndroidUtilities.dp(2), 1.0f);
        descTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        card.addView(descTv, LayoutHelper.createLinear(-1, -2));

        outer.addView(card, LayoutHelper.createLinear(-1, -2));
        return outer;
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        Context act = getParentActivity();
        switch (item.id) {
            case ID_BUILD_VERSION:
            case ID_BUILD_PACKAGE:
            case ID_BUILD_SIGNATURE:
                copyDiagnosticsSummary();
                break;
            case ID_LINK_EXTERAGRAM:
                if (act != null) Browser.openUrl(act, URL_EXTERAGRAM);
                break;
            case ID_LINK_TELEGRAM:
                if (act != null) Browser.openUrl(act, URL_TELEGRAM);
                break;
            case ID_LINK_GPL3:
                if (act != null) Browser.openUrl(act, URL_GPL3);
                break;
            case ID_LINK_COMMUNITY:
                if (act != null) Browser.openUrl(act, URL_COMMUNITY);
                break;
            case ID_ATTRIBUTION_REEXTERA:
                showAttributionDialog();
                break;
            case ID_OPEN_CHANGELOG:
                presentFragment(new ChangelogFragment());
                break;
            case ID_COPY_DIAGNOSTICS:
                copyDiagnosticsSummary();
                break;
            default:
                break;
        }
    }

    private void showAttributionDialog() {
        Context act = getParentActivity();
        if (act == null) {
            return;
        }
        String msg = "• Telegram for Android — Copyright Nikolai Kudashov & Telegram FZ-LLC (GNU GPL v2 / v3).\n\n"
                + "• exteraGram for Android — Copyright @exteraGram, 2022–2026 (GNU GPL v3.0 + ADDITIONAL_TERMS.md).\n\n"
                + "• re:extera Yerel Çekirdek Bileşenleri (ni.shikatu.re_extera) — Açık kaynak katkıcılarına saygıyla atfedilmiştir (GNU GPL v3.0).\n\n"
                + "• AndroidX Biometric, OkHttp, Markwon, Vosk ve Chaquopy Python SDK — İlgili açık kaynak Apache-2.0 / MIT / LGPL lisansları altında kullanılmaktadır.\n\n"
                + "TEStgram bağımsız bir açık kaynak projesidir; exteraGram veya Telegram markalarının resmi sürümü değildir.";
        new AlertDialog.Builder(act)
                .setTitle("Telif ve Açık Kaynak Bildirimleri")
                .setMessage(msg)
                .setPositiveButton("exteraGram GitHub", new AlertDialog.OnButtonClickListener() {
                    @Override
                    public void onClick(AlertDialog dialog, int which) {
                        Browser.openUrl(act, URL_EXTERAGRAM);
                    }
                })
                .setNegativeButton("Kapat", null)
                .show();
    }

    private void copyDiagnosticsSummary() {
        String abi = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0)
                ? Build.SUPPORTED_ABIS[0]
                : "unknown";
        String summary = "TEStgram Tanı Özeti\n"
                + "Sürüm: v" + BuildVars.BUILD_VERSION_STRING + " (" + BuildVars.BUILD_VERSION + ")\n"
                + "Paket: " + resolvePackageName() + "\n"
                + "Taban: exteraGram 13.2.2 (GPL-3.0)\n"
                + "Android: " + Build.VERSION.RELEASE + " (SDK " + Build.VERSION.SDK_INT + ")\n"
                + "Mimari (ABI): " + abi + " (" + (BuildVars.IS_LITE_VERSION ? "lite" : "full") + ")\n"
                + "Güvenli Mod: " + (SafeModeGuard.isSafeModeActive() ? "Aktif" : "Normal") + "\n"
                + "Laboratuvar Modu: " + (Settings.getLabModeEnabled() ? "Açık" : "Kapalı") + "\n"
                + "Düzenleme Kelime Farkı: " + (Settings.getEditWordDiffEnabled() ? "Açık" : "Kapalı");
        if (AndroidUtilities.addToClipboard(summary)) {
            BulletinFactory.of(this).createCopyBulletin("Kişisel veri içermeyen tanı özeti kopyalandı").show();
        }
    }

    private static String resolvePackageName() {
        try {
            if (ApplicationLoader.applicationContext != null) {
                String p = ApplicationLoader.applicationContext.getPackageName();
                if (p != null && !p.isEmpty()) {
                    return p;
                }
            }
        } catch (Throwable ignored) {}
        return "testgram.com";
    }
}
