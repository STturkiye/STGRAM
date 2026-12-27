package ni.shikatu.re_extera.settings.newui;

import android.content.Context;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.exteragram.messenger.preferences.BasePreferencesActivity;
import org.telegram.ui.Cells.CheckBoxCell;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.ShadowSectionCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Components.ScaleStateListAnimator;
import org.telegram.ui.Components.UItem;

public abstract class BasePreferencesActivityExtended extends BasePreferencesActivity {

    @Override
    public View createView(Context context) {
        View view = super.createView(context);
        if (this.listView != null) {
            this.listView.addOnChildAttachStateChangeListener(new RecyclerView.OnChildAttachStateChangeListener() {
                @Override
                public void onChildViewAttachedToWindow(@NonNull View child) {
                    if (child instanceof HeaderCell
                            || child instanceof ShadowSectionCell
                            || child instanceof TextInfoPrivacyCell) {
                        return;
                    }
                    if (child.getStateListAnimator() == null) {
                        ScaleStateListAnimator.apply(child, 0.025f, 1.4f);
                    }
                }

                @Override
                public void onChildViewDetachedFromWindow(@NonNull View child) {
                }
            });
        }
        return view;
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
