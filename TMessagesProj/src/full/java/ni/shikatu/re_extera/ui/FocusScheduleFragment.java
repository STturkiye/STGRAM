package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.content.DialogInterface;
import android.view.View;
import java.util.ArrayList;
import java.util.Locale;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import ni.shikatu.re_extera.utils.GhostMenuHelper;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * Odak ve Uyku Modu Zamanlayıcısı (Focus & Quiet Hours Scheduler, zero raw emojis).
 */
public class FocusScheduleFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 90015;
    private static final int ID_START_SESSION = 1;
    private static final int ID_STOP_SESSION = 2;
    private static final int ID_QUIET_TOGGLE = 3;
    private static final int ID_QUIET_START = 4;
    private static final int ID_QUIET_END = 5;
    private static final int ID_AUTO_GHOST = 6;

    @Override
    public String getTitle() {
        return "Odak ve Uyku Zamanlayıcısı";
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
        boolean sessionOn = Settings.isFocusModeActive();
        boolean quietOn = Settings.getFocusQuietHoursEnabled();
        boolean quietNow = quietOn && Settings.isInQuietHoursNow();
        long remMin = sessionOn ? Math.max(1L, (Settings.getFocusModeUntilMs() - System.currentTimeMillis()) / 60000L) : 0L;

        String badge = sessionOn ? ("ODAK AKTİF · " + remMin + " DK") : (quietNow ? "UYKU SAATİ AKTİF" : "PASİF");
        String sub = sessionOn
                ? ("Odak oturumu sürüyor · Hayalet gizliliği aktif")
                : (quietOn
                ? String.format(Locale.US, "Gece takvimi %02d:00 – %02d:00 arası otomatik devrede", Settings.getFocusQuietStartHour(), Settings.getFocusQuietEndHour())
                : "Tek dokunuşla süreli odak oturumu veya otomatik gece sessizliği planlayın");

        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_SHIELD,
                    "Odak ve Uyku Modu",
                    sub,
                    badge,
                    0xFF1A237E,
                    0xFF3949AB
            )).setTransparent(true));
        }

        items.add(UItem.asHeader("Hızlı Odak Oturumu"));
        items.add(UItem.asButton(ID_START_SESSION, R.drawable.msg_recent, "Süreli Odak Modu Başlat", sessionOn ? (remMin + " dk kaldı") : "Süre seç"));
        if (sessionOn) {
            items.add(UItem.asButton(ID_STOP_SESSION, R.drawable.msg_clear, "Aktif Odak Oturumunu Bitir").red());
        }
        items.add(UItem.asShadow("Odak oturumu başlatıldığında çevrimiçi/okundu/yazıyor gizliliği otomatik devreye girer."));

        items.add(UItem.asHeader("Otomatik Gece / Uyku Takvimi"));
        items.add(UItem.asCheck(ID_QUIET_TOGGLE, "Gece uyku saatlerini etkinleştir").setChecked(quietOn));
        items.add(UItem.asButton(ID_QUIET_START, R.drawable.msg_calendar2, "Başlangıç Saati", String.format(Locale.US, "%02d:00", Settings.getFocusQuietStartHour())));
        items.add(UItem.asButton(ID_QUIET_END, R.drawable.msg_calendar2, "Bitiş Saati", String.format(Locale.US, "%02d:00", Settings.getFocusQuietEndHour())));
        items.add(UItem.asCheck(ID_AUTO_GHOST, "Odak/uyku saatinde Hayalet Modunu otomatik aç").setChecked(Settings.getFocusAutoGhost()));
        items.add(UItem.asShadow("Belirlediğiniz saat aralığında uygulamaya girdiğinizde Hayalet Modu otomatik etkinleştirilir."));
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ID_START_SESSION:
                showDurationPicker();
                break;
            case ID_STOP_SESSION:
                Settings.setFocusModeUntilMs(0L);
                reload();
                showInfo("Odak oturumu sonlandırıldı.");
                break;
            case ID_QUIET_TOGGLE: {
                boolean next = !Settings.getFocusQuietHoursEnabled();
                Settings.setFocusQuietHoursEnabled(next);
                if (next && Settings.isInQuietHoursNow() && Settings.getFocusAutoGhost()) {
                    enableGhostNow();
                }
                refreshCheckBox(item, position, next, true);
                break;
            }
            case ID_QUIET_START:
                showHourPicker(true);
                break;
            case ID_QUIET_END:
                showHourPicker(false);
                break;
            case ID_AUTO_GHOST: {
                boolean next = !Settings.getFocusAutoGhost();
                Settings.setFocusAutoGhost(next);
                refreshCheckBox(item, position, next);
                break;
            }
        }
    }

    private void showDurationPicker() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        CharSequence[] labels = {"30 Dakika", "1 Saat", "2 Saat", "4 Saat", "8 Saat (Gece Boyu)"};
        final int[] mins = {30, 60, 120, 240, 480};
        int[] icons = {
                R.drawable.msg_recent, R.drawable.msg_recent, R.drawable.msg_recent,
                R.drawable.msg_recent, R.drawable.msg_secret
        };
        BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
        b.setTitle("Odak Süresi Seçin", true);
        b.setItems(labels, icons, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                long until = System.currentTimeMillis() + mins[which] * 60000L;
                Settings.setFocusModeUntilMs(until);
                if (Settings.getFocusAutoGhost()) {
                    enableGhostNow();
                }
                reload();
                showOk("Odak modu " + labels[which] + " için başlatıldı.");
            }
        });
        showDialog(b.create());
    }

    private void showHourPicker(final boolean isStart) {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        CharSequence[] hours = new CharSequence[24];
        int[] icons = new int[24];
        for (int h = 0; h < 24; h++) {
            hours[h] = String.format(Locale.US, "%02d:00", h);
            icons[h] = R.drawable.msg_recent;
        }
        BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
        b.setTitle(isStart ? "Başlangıç Saati" : "Bitiş Saati", true);
        b.setItems(hours, icons, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                if (isStart) Settings.setFocusQuietStartHour(which);
                else Settings.setFocusQuietEndHour(which);
                reload();
            }
        });
        showDialog(b.create());
    }

    private static void enableGhostNow() {
        Settings.setGhostModeEnabledGlobal(true);
        GhostMenuHelper.syncOnlineStatus();
        GhostMenuHelper.notifyGhostStateChanged();
    }

    private void reload() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    private void showOk(String msg) {
        try { BulletinFactory.of(this).createSuccessBulletin(msg).show(); } catch (Throwable ignored) {}
    }

    private void showInfo(String msg) {
        try { BulletinFactory.of(this).createSimpleBulletin(R.raw.info, msg).show(); } catch (Throwable ignored) {}
    }
}
