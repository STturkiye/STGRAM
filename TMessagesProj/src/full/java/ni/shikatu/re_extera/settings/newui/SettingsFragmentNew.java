package ni.shikatu.re_extera.settings.newui;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import androidx.core.content.ContextCompat;
import com.exteragram.messenger.utils.text.LocaleUtils;
import java.util.ArrayList;
import ni.shikatu.re_extera.Main;
import ni.shikatu.re_extera.localization.Localization;
import ni.shikatu.re_extera.ui.ChatStatsFragment;
import ni.shikatu.re_extera.ui.ChatVisitHistoryFragment;
import ni.shikatu.re_extera.ui.ChatsToolsFragment;
import ni.shikatu.re_extera.ui.MentionHistoryFragment;
import ni.shikatu.re_extera.ui.PrivacyCenterFragment;
import ni.shikatu.re_extera.ui.RegexFiltersFragment;
import ni.shikatu.re_extera.ui.ShadowbanFragment;
import ni.shikatu.re_extera.utils.DrawableUtils;
import ni.shikatu.re_extera.utils.Res;
import ni.shikatu.re_extera.utils.UItemUtils;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.EffectsTextView;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

public class SettingsFragmentNew extends BasePreferencesActivityExtended {
    private static final int ICON_SIZE = 28;
    private Drawable additionalIcon;
    private Drawable chatsIcon;
    private Drawable privacyIcon;
    private Drawable deletedIcon;
    private Drawable filtersIcon;
    private Drawable ghostIcon;
    private Drawable shadowbanIcon;
    private Drawable customizationIcon;
    private Drawable visitsIcon;
    private Drawable mentionsIcon;
    private Drawable statsIcon;

    public enum IDs {
        HEADER_ID,
        GHOST_MODE_BTN_ID,
        DELETED_AND_EDITED_MESSAGES_BTN_ID,
        FILTERS_BTN_ID,
        SHADOWBAN_BTN_ID,
        PRIVACY_CENTER_BTN_ID,
        CHATS_TOOLS_BTN_ID,
        CHAT_VISITS_BTN_ID,
        MENTIONS_BTN_ID,
        CHAT_STATS_BTN_ID,
        CUSTOMIZATION_BTN_ID,
        ADDITIONAL_BTN_ID;

        public int getId() {
            return ordinal() + 1;
        }
    }

    @Override
    public View createView(Context context) {
        Localization.updateStrings();
        int sizeDp = AndroidUtilities.dp(ICON_SIZE);
        this.ghostIcon = DrawableUtils.resize(context.getResources(), ContextCompat.getDrawable(context, Res.drawable("ghost", R.drawable.ghost)), sizeDp, sizeDp);
        this.deletedIcon = DrawableUtils.resize(context.getResources(), ContextCompat.getDrawable(context, Res.drawable("menu_hide_gift", R.drawable.menu_hide_gift)), sizeDp, sizeDp);
        this.filtersIcon = DrawableUtils.resize(context.getResources(), ContextCompat.getDrawable(context, Res.drawable("msg_folders", R.drawable.msg_folders)), sizeDp, sizeDp);
        this.shadowbanIcon = DrawableUtils.resize(context.getResources(), ContextCompat.getDrawable(context, Res.drawable("msg_block", R.drawable.msg_block)), sizeDp, sizeDp);
        this.chatsIcon = DrawableUtils.resize(context.getResources(), ContextCompat.getDrawable(context, Res.drawable("msg_discussion", R.drawable.msg_discussion)), sizeDp, sizeDp);
        this.privacyIcon = DrawableUtils.resize(context.getResources(), ContextCompat.getDrawable(context, Res.drawable("msg_secret", R.drawable.msg_secret)), sizeDp, sizeDp);
        this.visitsIcon = DrawableUtils.resize(context.getResources(), ContextCompat.getDrawable(context, Res.drawable("msg_recent", R.drawable.msg_recent)), sizeDp, sizeDp);
        this.mentionsIcon = DrawableUtils.resize(context.getResources(), ContextCompat.getDrawable(context, Res.drawable("msg_mention", R.drawable.msg_mention)), sizeDp, sizeDp);
        this.statsIcon = DrawableUtils.resize(context.getResources(), ContextCompat.getDrawable(context, Res.drawable("msg_stats", R.drawable.msg_stats)), sizeDp, sizeDp);
        this.customizationIcon = DrawableUtils.resize(context.getResources(), ContextCompat.getDrawable(context, Res.drawable("msg_theme", R.drawable.msg_theme)), sizeDp, sizeDp);
        this.additionalIcon = DrawableUtils.resize(context.getResources(), ContextCompat.getDrawable(context, Res.drawable("msg_archive", R.drawable.msg_archive)), sizeDp, sizeDp);
        return super.createView(context);
    }

    @Override
    public String getTitle() {
        return LocaleController.getString(R.string.TEStgramFeatures);
    }

    private FrameLayout createHeaderView() {
        Context context = getContext();
        FrameLayout frameLayout = new FrameLayout(context);
        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setGravity(Gravity.CENTER_HORIZONTAL);
        container.setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(14f), AndroidUtilities.dp(16f), AndroidUtilities.dp(10f));

        FrameLayout iconBadge = new FrameLayout(context);
        GradientDrawable badgeBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF5C6BC0, 0xFF3949AB}
        );
        badgeBg.setCornerRadius(AndroidUtilities.dp(24f));
        iconBadge.setBackground(badgeBg);

        ImageView iconView = new ImageView(context);
        iconView.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        iconView.setImageResource(Res.drawable("ghost", R.drawable.ghost));
        iconView.setColorFilter(0xFFFFFFFF);
        iconBadge.addView(iconView, LayoutHelper.createFrame(44, 44, Gravity.CENTER));
        container.addView(iconBadge, LayoutHelper.createLinear(78, 78, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 12));

        EffectsTextView title = new EffectsTextView(context);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(AndroidUtilities.bold());
        title.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        title.setText(LocaleController.getString(R.string.TEStgramFeatures));
        title.setTextSize(20.0f);
        container.addView(title, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 4));

        EffectsTextView subtitle = new EffectsTextView(context);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        subtitle.setText(LocaleController.getString(R.string.TEStgramFeaturesInfo));
        subtitle.setTextSize(13.0f);
        container.addView(subtitle, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));

        frameLayout.addView(container, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER));
        return frameLayout;
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        items.add(UItemUtils.setTransparent(UItem.asCustom(IDs.HEADER_ID.getId(), createHeaderView()), true));
        items.add(UItem.asShadow());
        items.add(UItem.asHeader(Localization.GENERAL));
        items.add(UItem.asButton(IDs.GHOST_MODE_BTN_ID.getId(), this.ghostIcon, Localization.GHOST_MODE));
        items.add(UItem.asButton(IDs.DELETED_AND_EDITED_MESSAGES_BTN_ID.getId(), this.deletedIcon, Localization.SPY));
        items.add(UItem.asButton(IDs.FILTERS_BTN_ID.getId(), this.filtersIcon, Localization.FILTERS));
        items.add(UItem.asButton(IDs.SHADOWBAN_BTN_ID.getId(), this.shadowbanIcon, Localization.SHADOWBAN));
        items.add(UItem.asShadow());
        items.add(UItem.asHeader(Localization.STGRAM_TOOLS));
        items.add(UItem.asButton(IDs.PRIVACY_CENTER_BTN_ID.getId(), this.privacyIcon, "Gizlilik & Güvenlik Merkezi"));
        items.add(UItem.asButton(IDs.CHATS_TOOLS_BTN_ID.getId(), this.chatsIcon, "Sohbetler (Düzeltme ve Araçlar)"));
        items.add(UItem.asButton(IDs.CHAT_VISITS_BTN_ID.getId(), this.visitsIcon, Localization.CHAT_VISIT_HISTORY));
        items.add(UItem.asButton(IDs.MENTIONS_BTN_ID.getId(), this.mentionsIcon, Localization.MENTION_HISTORY));
        items.add(UItem.asButton(IDs.CHAT_STATS_BTN_ID.getId(), this.statsIcon, Localization.CHAT_STATS));
        items.add(UItem.asShadow());
        items.add(UItem.asHeader("Görünüm ve Yedekleme"));
        items.add(UItem.asButton(IDs.CUSTOMIZATION_BTN_ID.getId(), this.customizationIcon, Localization.CUSTOMIZATION));
        items.add(UItem.asButton(IDs.ADDITIONAL_BTN_ID.getId(), this.additionalIcon, Localization.OTHER));
        items.add(UItem.asShadow(LocaleUtils.fullyFormatText(String.format("%s · **v%s**", Localization.THANKS, Main.VERSION))));
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id <= 0 || item.id > IDs.values().length) {
            return;
        }
        switch (IDs.values()[item.id - 1]) {
            case GHOST_MODE_BTN_ID:
                presentFragment(new GhostFragment());
                break;
            case DELETED_AND_EDITED_MESSAGES_BTN_ID:
                presentFragment(new DeletedAndEditedMessagesFragment());
                break;
            case FILTERS_BTN_ID:
                presentFragment(new RegexFiltersFragment());
                break;
            case SHADOWBAN_BTN_ID:
                presentFragment(new ShadowbanFragment());
                break;
            case PRIVACY_CENTER_BTN_ID:
                presentFragment(new PrivacyCenterFragment());
                break;
            case CHATS_TOOLS_BTN_ID:
                presentFragment(new ChatsToolsFragment());
                break;
            case CHAT_VISITS_BTN_ID:
                presentFragment(new ChatVisitHistoryFragment());
                break;
            case MENTIONS_BTN_ID:
                presentFragment(new MentionHistoryFragment());
                break;
            case CHAT_STATS_BTN_ID:
                presentFragment(new ChatStatsFragment());
                break;
            case CUSTOMIZATION_BTN_ID:
                presentFragment(new CustomizationFragment());
                break;
            case ADDITIONAL_BTN_ID:
                presentFragment(new AdditionalFragment());
                break;
            default:
                break;
        }
    }
}
