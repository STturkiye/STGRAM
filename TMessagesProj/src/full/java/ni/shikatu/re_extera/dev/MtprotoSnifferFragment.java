package ni.shikatu.re_extera.dev;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import ni.shikatu.re_extera.ui.StgramDrawables;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * Live MTProto outgoing RPC packet sniffer & safe test dropper.
 * 100% Telegram Theme.key_* colors, native BottomSheet.Builder, zero raw emojis.
 */
public class MtprotoSnifferFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 90001;
    private static final int ID_TOGGLE_SNIFFER = 1;
    private static final int ID_MANAGE_DROPS = 2;
    private static final int ID_COPY_LOG = 3;
    private static final int ID_CLEAR_BUF = 4;
    private static final int ID_ROW_BASE = 200000;
    private static final int ID_MENU_SEARCH = 101;

    private final SimpleDateFormat fmt = new SimpleDateFormat("HH:mm:ss", Locale.US);
    private List<PacketRingBuffer.PacketRecord> displayed = new ArrayList<>();
    private String searchQuery = "";

    @Override
    public String getTitle() {
        return "Canlı MTProto Koklayıcı";
    }

    @Override
    public View createView(Context context) {
        View root = super.createView(context);
        if (actionBar != null) {
            ActionBarMenu menu = actionBar.createMenu();
            ActionBarMenuItem searchItem = menu.addItem(ID_MENU_SEARCH, R.drawable.outline_header_search)
                    .setIsSearchField(true)
                    .setActionBarMenuItemSearchListener(new ActionBarMenuItem.ActionBarMenuItemSearchListener() {
                        @Override
                        public void onSearchCollapse() {
                            searchQuery = "";
                            refreshList();
                        }

                        @Override
                        public void onTextChanged(EditText editText) {
                            searchQuery = editText != null && editText.getText() != null
                                    ? editText.getText().toString().trim() : "";
                            refreshList();
                        }
                    });
            searchItem.setSearchFieldHint("RPC adı, hex veya durum ara...");
        }
        return root;
    }

    @Override
    public void onResume() {
        super.onResume();
        PacketRingBuffer.setListener(this::refreshList);
        refreshList();
    }

    @Override
    public void onPause() {
        super.onPause();
        PacketRingBuffer.setListener(null);
    }

    private void refreshList() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
        boolean enabled = Settings.getDevSnifferEnabled();
        List<PacketRingBuffer.PacketRecord> all = PacketRingBuffer.snapshotNewestFirst();
        List<String> droppedList = PacketRingBuffer.getDroppedRpcs();

        int ghostBlocked = 0;
        int testDropped = 0;
        String q = searchQuery != null ? searchQuery.toLowerCase(Locale.ROOT) : "";
        displayed = new ArrayList<>();
        for (PacketRingBuffer.PacketRecord r : all) {
            if (r.status == PacketRingBuffer.STATUS_GHOST_BLOCKED) ghostBlocked++;
            else if (r.status == PacketRingBuffer.STATUS_TEST_DROPPED) testDropped++;
            if (q.isEmpty()
                    || r.rpcName.toLowerCase(Locale.ROOT).contains(q)
                    || r.ctorHex.toLowerCase(Locale.ROOT).contains(q)
                    || r.statusLabel().toLowerCase(Locale.ROOT).contains(q)) {
                displayed.add(r);
            }
        }

        if (ctx != null) {
            String sub = all.size() + " / " + PacketRingBuffer.MAX_CAPACITY + " kayıt · "
                    + ghostBlocked + " hayalet engeli · " + testDropped + " test düşürülen";
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_BOLT,
                    enabled ? "Canlı MTProto Koklayıcı · AKTİF" : "Canlı MTProto Koklayıcı · KAPALI",
                    sub,
                    "RAM TAMPONU",
                    0,
                    0
            )).setTransparent(true));
        }

        items.add(UItem.asHeader("Kontrol ve Filtre"));
        items.add(UItem.asCheck(ID_TOGGLE_SNIFFER, "Giden MTProto Paketlerini Yakala").setChecked(enabled));
        items.add(UItem.asButton(ID_MANAGE_DROPS, R.drawable.msg_block, "Test Drop Listesi (Canlı Engel)",
                droppedList.isEmpty() ? "Boş" : (droppedList.size() + " RPC")));
        items.add(UItem.asButton(ID_COPY_LOG, R.drawable.msg_copy, "Yakalanan Logu Panoya Kopyala", String.valueOf(displayed.size())));
        items.add(UItem.asButton(ID_CLEAR_BUF, R.drawable.msg_clear, "RAM Tamponunu Temizle"));
        items.add(UItem.asShadow("Kayıtlar yalnızca RAM'de tutulur (disk yazması yapılmaz, uygulama kapanınca sıfırlanır). Kritik auth/ping/ack paketleri korunur."));

        items.add(UItem.asHeader("Son Giden İstekler (" + displayed.size() + ")"));
        if (displayed.isEmpty()) {
            items.add(UItem.asShadow(enabled
                    ? "Henüz eşleşen giden RPC paketi yakalanmadı. Bir sohbete girin veya mesaj gönderin."
                    : "Paket yakalamayı başlatmak için yukarıdaki anahtarı açın."));
            return;
        }
        for (int i = 0; i < displayed.size(); i++) {
            PacketRingBuffer.PacketRecord r = displayed.get(i);
            int icon = r.status == PacketRingBuffer.STATUS_TEST_DROPPED
                    ? R.drawable.msg_block
                    : (r.status == PacketRingBuffer.STATUS_GHOST_BLOCKED ? R.drawable.msg_secret : R.drawable.msg_log);
            String val = fmt.format(new Date(r.timestampMs)) + " · " + r.ctorHex
                    + " · " + r.sizeBytes + " B · DC" + r.dcId + " · " + r.statusLabel();
            items.add(UItem.asButton(ID_ROW_BASE + i, icon, r.rpcName, val));
        }
        items.add(UItem.asShadow("JSON/TL parametre dökümü veya Test Drop işlemi için bir pakete dokunun."));
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_TOGGLE_SNIFFER) {
            boolean next = !Settings.getDevSnifferEnabled();
            Settings.setDevSnifferEnabled(next);
            refreshList();
            showToast(next ? "MTProto paket koklayıcısı açıldı." : "MTProto paket koklayıcısı kapatıldı.");
            return;
        }
        if (item.id == ID_MANAGE_DROPS) {
            showDropListManager();
            return;
        }
        if (item.id == ID_COPY_LOG) {
            if (displayed.isEmpty()) {
                showToast("Kopyalanacak paket kaydı yok.");
                return;
            }
            AndroidUtilities.addToClipboard(PacketRingBuffer.exportText(displayed));
            try { BulletinFactory.of(this).createCopyBulletin("MTProto logu panoya kopyalandı.").show(); } catch (Throwable ignored) {}
            return;
        }
        if (item.id == ID_CLEAR_BUF) {
            PacketRingBuffer.clear();
            refreshList();
            showToast("RAM paket tamponu temizlendi.");
            return;
        }
        int idx = item.id - ID_ROW_BASE;
        if (idx >= 0 && idx < displayed.size()) {
            showPacketSheet(displayed.get(idx));
        }
    }

    private void showPacketSheet(final PacketRingBuffer.PacketRecord rec) {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        final boolean alreadyDropped = PacketRingBuffer.isDroppedName(rec.rpcName);
        CharSequence[] opts = {
                "JSON / TL Parametre Dökümünü Göster & Kopyala",
                alreadyDropped ? "Test Drop Listesinden Çıkar" : "Test İçin Düşür (Drop Listesine Ekle)",
                "RPC Adını Kopyala (" + rec.ctorHex + ")"
        };
        int[] icons = {
                R.drawable.msg_copy,
                alreadyDropped ? R.drawable.msg_repeat : R.drawable.msg_block,
                R.drawable.msg_link2
        };
        BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
        b.setTitle(rec.rpcName + " · " + rec.statusLabel(), true);
        b.setItems(opts, icons, (d, which) -> {
            if (which == 0) {
                showParamDumpDialog(rec);
            } else if (which == 1) {
                if (alreadyDropped) {
                    PacketRingBuffer.removeDroppedRpc(rec.rpcName);
                    showToast(rec.rpcName + " artık normal gönderilecek.");
                    refreshList();
                } else if (PacketRingBuffer.isCriticalRpc(rec.rpcName)) {
                    showCriticalRpcWarning(rec.rpcName);
                } else {
                    PacketRingBuffer.addDroppedRpc(rec.rpcName);
                    showToast(rec.rpcName + " test drop listesine eklendi.");
                    refreshList();
                }
            } else if (which == 2) {
                AndroidUtilities.addToClipboard(rec.rpcName);
                try { BulletinFactory.of(this).createCopyBulletin("RPC adı kopyalandı.").show(); } catch (Throwable ignored) {}
            }
        });
        showDialog(b.create());
    }

    private void showCriticalRpcWarning(String rpcName) {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
        b.setTitle("Kritik Oturum Paketi Korunuyor: " + rpcName, true);
        b.setItems(
                new CharSequence[]{"Kimlik doğrulama ve temel bağlantı paketleri (TL_auth_*, TL_ping, TL_msgs_ack) oturumu kilitlememek için düşürülemez."},
                new int[]{R.drawable.msg_secret},
                (d, w) -> {}
        );
        showDialog(b.create());
    }

    private void showParamDumpDialog(final PacketRingBuffer.PacketRecord rec) {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        new AlertDialog.Builder(ctx)
                .setTitle(rec.rpcName + " (" + rec.ctorHex + ")")
                .setMessage(rec.paramDump)
                .setPositiveButton("JSON Kopyala", (d, w) -> {
                    AndroidUtilities.addToClipboard(rec.paramDump);
                    try { BulletinFactory.of(this).createCopyBulletin("TL parametre dökümü kopyalandı.").show(); } catch (Throwable ignored) {}
                })
                .setNegativeButton("Kapat", null)
                .show();
    }

    private void showDropListManager() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        final List<String> drops = PacketRingBuffer.getDroppedRpcs();
        ArrayList<CharSequence> labels = new ArrayList<>();
        ArrayList<Integer> iconList = new ArrayList<>();
        labels.add("Yeni RPC Adı Ekle (Örn: TL_messages_setTyping)");
        iconList.add(R.drawable.msg_edit);
        for (String name : drops) {
            labels.add("Kaldır: " + name);
            iconList.add(R.drawable.msg_delete);
        }
        if (!drops.isEmpty()) {
            labels.add("Tüm Drop Listesini Temizle");
            iconList.add(R.drawable.msg_clear);
        }
        int[] icons = new int[iconList.size()];
        for (int i = 0; i < iconList.size(); i++) icons[i] = iconList.get(i);

        BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
        b.setTitle("Test Drop Listesi (" + drops.size() + ")", true);
        b.setItems(labels.toArray(new CharSequence[0]), icons, (d, which) -> {
            if (which == 0) {
                promptAddDropRpc();
            } else if (!drops.isEmpty() && which == labels.size() - 1) {
                PacketRingBuffer.clearDroppedRpcs();
                showToast("Drop listesi temizlendi.");
                refreshList();
            } else {
                int dropIdx = which - 1;
                if (dropIdx >= 0 && dropIdx < drops.size()) {
                    String removed = drops.get(dropIdx);
                    PacketRingBuffer.removeDroppedRpc(removed);
                    showToast(removed + " listeden kaldırıldı.");
                    refreshList();
                }
            }
        });
        showDialog(b.create());
    }

    private void promptAddDropRpc() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        final EditTextBoldCursor input = new EditTextBoldCursor(ctx);
        input.setBackground(Theme.createEditTextDrawable(ctx, false));
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        input.setHint("Örn: TL_messages_setTyping veya TL_account.updateStatus");
        input.setSingleLine(true);

        FrameLayout wrap = new FrameLayout(ctx);
        wrap.addView(input, LayoutHelper.createFrame(-1, -2, 0, 24, 12, 24, 0));

        new AlertDialog.Builder(ctx)
                .setTitle("Test Drop RPC Ekle")
                .setView(wrap)
                .setPositiveButton("Ekle", (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (TextUtils.isEmpty(name)) return;
                    if (PacketRingBuffer.isCriticalRpc(name)) {
                        showCriticalRpcWarning(name);
                    } else {
                        PacketRingBuffer.addDroppedRpc(name);
                        showToast(name + " düşürme listesine eklendi.");
                        refreshList();
                    }
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private void showToast(String msg) {
        try { BulletinFactory.of(this).createSimpleBulletin(R.raw.info, msg).show(); } catch (Throwable ignored) {}
    }
}
