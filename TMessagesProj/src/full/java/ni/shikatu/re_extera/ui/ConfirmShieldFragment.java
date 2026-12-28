package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.view.View;
import java.util.ArrayList;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * Onay Kalkanı (NekoGram / Cherrygram inspired accidental-send protection).
 * Asks for confirmation before sending Stickers, GIFs, or starting Calls.
 */
public class ConfirmShieldFragment extends BasePreferencesActivityExtended {
    public static final int KIND_STICKER = 1;
    public static final int KIND_GIF = 2;
    public static final int KIND_CALL = 3;
    public static final int KIND_VOICE_NOTE = 4;

    private static final int ID_HERO = 100;
    private static final int ID_STICKER = 1;
    private static final int ID_GIF = 2;
    private static final int ID_CALL = 3;
    private static final int ID_VOICE_NOTE = 4;
    private static final int ID_DEFAULT_DELETE_ALL = 5;

    public static boolean confirmBeforeSend(Context ctx, int kind, final Runnable onConfirm) {
        if (ctx == null || onConfirm == null) return false;
        boolean enabled = false;
        String title = "Gönderim Onayı";
        String msg = "Göndermek istediğinize emin misiniz?";
        String pos = "Gönder";
        if (kind == KIND_STICKER && Settings.getConfirmSendSticker()) {
            enabled = true;
            title = "Çıkartma Gönderim Onayı";
            msg = "Bu çıkartmayı sohbete göndermek istediğinize emin misiniz?";
        } else if (kind == KIND_GIF && Settings.getConfirmSendGif()) {
            enabled = true;
            title = "GIF Gönderim Onayı";
            msg = "Bu GIF animasyonunu sohbete göndermek istediğinize emin misiniz?";
        } else if (kind == KIND_CALL && Settings.getConfirmStartCall()) {
            enabled = true;
            title = "Arama Onayı";
            msg = "Bu kullanıcıyı aramak istediğinize emin misiniz?";
            pos = "Ara";
        } else if (kind == KIND_VOICE_NOTE && Settings.getConfirmVoiceNote()) {
            enabled = true;
            title = "Sesli / Video Not Onayı";
            msg = "Bu sesli veya yuvarlak video notunu sohbete göndermek istediğinize emin misiniz?";
        }
        if (!enabled) return false;
        try {
            new AlertDialog.Builder(ctx)
                    .setTitle(title)
                    .setMessage(msg)
                    .setPositiveButton(pos, (d, w) -> onConfirm.run())
                    .setNegativeButton("İptal", null)
                    .show();
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    @Override
    public String getTitle() {
        return "Onay Kalkanı";
    }

    private int activeCount() {
        int c = 0;
        if (Settings.getConfirmSendSticker()) c++;
        if (Settings.getConfirmSendGif()) c++;
        if (Settings.getConfirmStartCall()) c++;
        if (Settings.getConfirmVoiceNote()) c++;
        if (Settings.getDefaultDeleteForAll()) c++;
        return c;
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity();
        int cnt = activeCount();
        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_SHIELD,
                    "Yanlışlıkla Gönderim Kalkanı",
                    cnt > 0 ? (cnt + "/5 koruma kuralı aktif") : "Çıkartma, GIF, arama ve sesli notlar için tek dokunuşta onay koruması",
                    cnt > 0 ? "KORUMA AKTİF" : "PASİF",
                    0,
                    0
            )).setTransparent(true));
        }

        items.add(UItem.asHeader("Gönderim Öncesi Onay"));
        items.add(UItem.asCheck(ID_STICKER, "Çıkartma (Sticker) onayı").setChecked(Settings.getConfirmSendSticker()));
        items.add(UItem.asCheck(ID_GIF, "GIF gönderme onayı").setChecked(Settings.getConfirmSendGif()));
        items.add(UItem.asCheck(ID_CALL, "Arama başlatma onayı").setChecked(Settings.getConfirmStartCall()));
        items.add(UItem.asCheck(ID_VOICE_NOTE, "Sesli / Yuvarlak Video Not Öncesi Onay").setChecked(Settings.getConfirmVoiceNote()));
        items.add(UItem.asHeader("Silme Davranışı"));
        items.add(UItem.asCheck(ID_DEFAULT_DELETE_ALL, "Mesaj Silmede \"Herkesten Sil\" Varsayılan").setChecked(Settings.getDefaultDeleteForAll()));
        items.add(UItem.asShadow("NekoGram ve Cherrygram tarzı kaza önleme kalkanı: yanlışlıkla dokunduğunuzda anında gönderilmesini engeller ve silme onay kutusunu tercih ettiğiniz varsayılanla açar."));
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ID_STICKER:
                Settings.setConfirmSendSticker(!Settings.getConfirmSendSticker());
                reload();
                break;
            case ID_GIF:
                Settings.setConfirmSendGif(!Settings.getConfirmSendGif());
                reload();
                break;
            case ID_CALL:
                Settings.setConfirmStartCall(!Settings.getConfirmStartCall());
                reload();
                break;
            case ID_VOICE_NOTE:
                Settings.setConfirmVoiceNote(!Settings.getConfirmVoiceNote());
                reload();
                break;
            case ID_DEFAULT_DELETE_ALL:
                Settings.setDefaultDeleteForAll(!Settings.getDefaultDeleteForAll());
                reload();
                break;
        }
    }

    private void reload() {
        if (listView != null && listView.adapter != null) listView.adapter.update(true);
    }
}
