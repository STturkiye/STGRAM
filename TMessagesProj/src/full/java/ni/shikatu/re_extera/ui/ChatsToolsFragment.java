package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.view.View;
import java.util.ArrayList;
import ni.shikatu.re_extera.localization.Localization;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import org.telegram.messenger.R;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

public class ChatsToolsFragment extends BasePreferencesActivityExtended {
    private static final int ID_LOCAL_MSG_EDIT = 1;
    private static final int ID_CONTACTS_LP_HISTORY = 2;
    private static final int ID_CORRECTION = 3;
    private static final int ID_VISITS = 4;
    private static final int ID_MENTIONS = 5;
    private static final int ID_STATS = 6;
    private static final int ID_FILTERS = 7;

    @Override
    public String getTitle() {
        return "Sohbetler";
    }

    @Override
    public View createView(Context context) {
        Localization.updateStrings();
        return super.createView(context);
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        items.add(UItem.asHeader("Yerel Düzenleme ve Kısayollar"));
        items.add(UItem.asCheck(ID_LOCAL_MSG_EDIT, "Yerel mesaj düzenleme (Test)").setChecked(Settings.getLocalMessageEditEnabled()));
        items.add(UItem.asCheck(ID_CONTACTS_LP_HISTORY, "Kişilere basılı tutunca sohbet geçmişi").setChecked(Settings.getContactsLongPressHistory()));
        items.add(UItem.asButton(ID_CORRECTION, R.drawable.msg_edit, "Düzeltme", "Yıldız, hediye ve profil (yerel)"));
        items.add(UItem.asShadow("Yerel düzenleme ve Düzeltme ekranındaki tüm işlemler yalnızca cihazınızda test amaçlı görünür; sunucuya gönderilmez."));

        items.add(UItem.asHeader("Geçmiş ve Filtreler"));
        items.add(UItem.asButton(ID_VISITS, R.drawable.msg_recent, Localization.CHAT_VISIT_HISTORY));
        items.add(UItem.asButton(ID_MENTIONS, R.drawable.msg_mention, Localization.MENTION_HISTORY));
        items.add(UItem.asButton(ID_STATS, R.drawable.msg_stats, Localization.CHAT_STATS));
        items.add(UItem.asButton(ID_FILTERS, R.drawable.msg_folders, Localization.FILTERS));
        items.add(UItem.asShadow());
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ID_LOCAL_MSG_EDIT:
                Settings.setLocalMessageEditEnabled(!Settings.getLocalMessageEditEnabled());
                refreshCheckBox(item, position, Settings.getLocalMessageEditEnabled(), false);
                break;
            case ID_CONTACTS_LP_HISTORY:
                Settings.setContactsLongPressHistory(!Settings.getContactsLongPressHistory());
                refreshCheckBox(item, position, Settings.getContactsLongPressHistory(), false);
                break;
            case ID_CORRECTION:
                presentFragment(new LocalCorrectionFragment());
                break;
            case ID_VISITS:
                presentFragment(new ChatVisitHistoryFragment());
                break;
            case ID_MENTIONS:
                presentFragment(new MentionHistoryFragment());
                break;
            case ID_STATS:
                presentFragment(new ChatStatsFragment());
                break;
            case ID_FILTERS:
                presentFragment(new RegexFiltersFragment());
                break;
            default:
                break;
        }
    }
}
