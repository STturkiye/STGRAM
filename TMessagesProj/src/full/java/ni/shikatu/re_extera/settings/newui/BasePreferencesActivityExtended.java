package ni.shikatu.re_extera.settings.newui;

import android.content.Context;
import android.view.View;
import com.exteragram.messenger.preferences.BasePreferencesActivity;
import com.exteragram.messenger.preferences.utils.SettingsRegistry;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.Cells.CheckBoxCell;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;

public abstract class BasePreferencesActivityExtended extends BasePreferencesActivity {
    protected static final int MENU_COPY_PAGE_LINK_ID = 902;

    @Override
    public View createView(Context context) {
        View v = super.createView(context);
        if (this.actionBar != null && showPageLinkAction()) {
            ActionBarMenu menu = this.actionBar.createMenu();
            if (menu.getItem(MENU_COPY_PAGE_LINK_ID) == null) {
                final ActionBarMenuItem linkItem = menu.addItem(MENU_COPY_PAGE_LINK_ID, R.drawable.msg_link2);
                linkItem.setContentDescription(LocaleController.getString(R.string.CopyLink));
                linkItem.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        copyOrSharePageLink();
                    }
                });
            }
        }
        return v;
    }

    protected boolean showPageLinkAction() {
        return true;
    }

    protected void copyOrSharePageLink() {
        String link = SettingsRegistry.getInstance().getPageLink(getClass());
        if (link == null || link.isEmpty()) return;
        View anchor = this.actionBar != null && this.actionBar.createMenu().getItem(MENU_COPY_PAGE_LINK_ID) != null
                ? this.actionBar.createMenu().getItem(MENU_COPY_PAGE_LINK_ID)
                : this.actionBar;
        if (anchor != null) {
            showCopyLinkOptions(anchor, link);
        } else if (AndroidUtilities.addToClipboard(link)) {
            BulletinFactory.of(this).createCopyBulletin(LocaleController.getString(R.string.LinkCopied)).show();
        }
    }

    protected void refreshCheckBox(UItem item, int position, boolean checked) {
        refreshCheckBox(item, position, checked, false);
    }

    protected void refreshCheckBox(UItem item, int position, boolean checked, boolean fullReload) {
        item.setChecked(checked);
        android.view.View view = this.listView.findViewByItemId(item.id);
        if (view instanceof CheckBoxCell) {
            ((CheckBoxCell) view).setChecked(checked, true);
        } else if (view instanceof org.telegram.ui.Cells.TextCheckCell) {
            ((org.telegram.ui.Cells.TextCheckCell) view).setChecked(checked);
        }
        if (fullReload) {
            this.listView.adapter.update(true);
        } else {
            this.listView.adapter.notifyItemChanged(position);
        }
    }
}
