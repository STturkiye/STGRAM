package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.HashSet;
import ni.shikatu.re_extera.settings.Settings;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

/**
 * First-login welcome sheet for TEStgram open testing build.
 * Zero raw Unicode emojis, 100% Telegram Theme.key_* colors, native BottomSheet.
 */
public final class WelcomeBottomSheet {
    private static final String GITHUB_URL = "https://github.com/STturkiye/STGRAM";
    private static final String CHANNEL_URL = "https://t.me/stgramua";
    private static final HashSet<Long> SHOWN_THIS_SESSION = new HashSet<>();

    private WelcomeBottomSheet() {}

    public static void maybeShowOnLogin(final BaseFragment fragment, final int account) {
        try {
            if (fragment == null || fragment.isFinished || fragment.getParentActivity() == null) {
                return;
            }
            if (!Settings.getWelcomeEnabled()) {
                return;
            }
            UserConfig uc = UserConfig.getInstance(account);
            if (uc == null || !uc.isClientActivated()) {
                return;
            }
            long uid = uc.getClientUserId();
            if (uid <= 0) {
                return;
            }
            synchronized (SHOWN_THIS_SESSION) {
                if (SHOWN_THIS_SESSION.contains(uid) || Settings.isWelcomeShownForUser(uid)) {
                    return;
                }
                SHOWN_THIS_SESSION.add(uid);
            }
            Settings.setWelcomeShownForUser(uid, true);
            showNow(fragment, account);
        } catch (Throwable ignored) {}
    }

    public static void showNow(final BaseFragment fragment, final int account) {
        if (fragment == null || fragment.isFinished || fragment.getParentActivity() == null) {
            return;
        }
        final Context ctx = fragment.getParentActivity();
        final Theme.ResourcesProvider rp = fragment.getResourceProvider();

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(12), AndroidUtilities.dp(16), AndroidUtilities.dp(16));

        View hero = StgramDrawables.createHeroBanner(
                ctx,
                StgramDrawables.ICON_SPARKLE,
                "TEStgram'a Hoş Geldiniz",
                "Açık test sürümü · Kalıcı imzalı",
                "TEST SÜRÜMÜ",
                0,
                0
        );
        root.addView(hero, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 12));

        TextView bodyTv = new TextView(ctx);
        bodyTv.setText("TEStgram'a hoş geldiniz! Şu anda aktif olarak test yapıyoruz. Uygulama yakında GitHub üzerinde herkese açık olarak yayınlanacaktır. Geliştirmeleri takip etmek ve resmi duyurulara ulaşmak için aşağıdaki bağlantılara tıklayabilirsiniz.");
        bodyTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
        bodyTv.setLineSpacing(AndroidUtilities.dp(3), 1f);
        bodyTv.setTextColor(Theme.getColor(Theme.key_dialogTextBlack, rp));
        bodyTv.setPadding(AndroidUtilities.dp(4), AndroidUtilities.dp(2), AndroidUtilities.dp(4), AndroidUtilities.dp(16));
        root.addView(bodyTv, LayoutHelper.createLinear(-1, -2));

        final BottomSheet[] sheetRef = new BottomSheet[1];

        View githubBtn = makeActionRow(
                ctx,
                rp,
                R.drawable.msg_link2,
                "GitHub'da Takip Et (STturkiye/STGRAM)",
                "Kaynak kodu ve güncelleme notları",
                Theme.getColor(Theme.key_featuredStickers_addButton, rp),
                v -> Browser.openUrl(ctx, GITHUB_URL)
        );
        root.addView(githubBtn, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 10));

        View channelBtn = makeActionRow(
                ctx,
                rp,
                R.drawable.msg_channel,
                "Resmi Duyuru Kanalı (@stgramua)",
                "Yeni sürümler, test duyuruları ve destek",
                Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4, rp),
                v -> Browser.openUrl(ctx, CHANNEL_URL)
        );
        root.addView(channelBtn, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 16));

        TextView closeBtn = new TextView(ctx);
        closeBtn.setText("Başla / Kapat");
        closeBtn.setGravity(Gravity.CENTER);
        closeBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
        closeBtn.setTypeface(AndroidUtilities.bold());
        closeBtn.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText, rp));
        closeBtn.setBackground(Theme.createSimpleSelectorRoundRectDrawable(
                AndroidUtilities.dp(10),
                Theme.getColor(Theme.key_featuredStickers_addButton, rp),
                Theme.getColor(Theme.key_featuredStickers_addButtonPressed, rp)
        ));
        closeBtn.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(13), AndroidUtilities.dp(16), AndroidUtilities.dp(13));
        closeBtn.setOnClickListener(v -> {
            if (sheetRef[0] != null) {
                sheetRef[0].dismiss();
            }
        });
        root.addView(closeBtn, LayoutHelper.createLinear(-1, -2));

        BottomSheet.Builder builder = new BottomSheet.Builder(ctx, false, rp);
        builder.setCustomView(root);
        BottomSheet sheet = builder.create();
        sheetRef[0] = sheet;
        fragment.showDialog(sheet);
    }

    private static View makeActionRow(
            Context ctx,
            Theme.ResourcesProvider rp,
            int iconRes,
            String title,
            String subtitle,
            int accentColor,
            View.OnClickListener onClick
    ) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(12), AndroidUtilities.dp(14), AndroidUtilities.dp(12));

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(12));
        bg.setColor(Theme.multAlpha(accentColor, 0.11f));
        bg.setStroke(Math.max(1, AndroidUtilities.dp(0.75f)), Theme.multAlpha(accentColor, 0.25f));
        row.setBackground(bg);

        ImageView iv = new ImageView(ctx);
        iv.setImageResource(iconRes);
        iv.setColorFilter(accentColor);
        row.addView(iv, LayoutHelper.createLinear(24, 24, 0, 0, 12, 0));

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);

        TextView t = new TextView(ctx);
        t.setText(title);
        t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        t.setTypeface(AndroidUtilities.bold());
        t.setTextColor(Theme.getColor(Theme.key_dialogTextBlack, rp));
        col.addView(t, LayoutHelper.createLinear(-1, -2));

        TextView s = new TextView(ctx);
        s.setText(subtitle);
        s.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
        s.setTextColor(Theme.getColor(Theme.key_dialogTextGray2, rp));
        col.addView(s, LayoutHelper.createLinear(-1, -2, 0, 2, 0, 0));

        row.addView(col, LayoutHelper.createLinear(0, -2, 1f));

        ImageView arrow = new ImageView(ctx);
        arrow.setImageResource(R.drawable.msg_arrowright);
        arrow.setColorFilter(Theme.getColor(Theme.key_dialogTextGray2, rp));
        row.addView(arrow, LayoutHelper.createLinear(20, 20));

        row.setOnClickListener(onClick);
        return row;
    }
}
