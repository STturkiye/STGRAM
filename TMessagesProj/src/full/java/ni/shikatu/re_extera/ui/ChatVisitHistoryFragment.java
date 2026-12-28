package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import ni.shikatu.re_extera.db.ReExteraDb;
import ni.shikatu.re_extera.localization.Localization;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.FiltersSetupActivity;
import org.telegram.ui.ProfileActivity;

/**
 * Upgraded Chat Visit History with:
 *  - Real Telegram avatars (users, groups, channels, bots)
 *  - Category filter bar (Tümü, Kişiler, Gruplar, Kanallar, Botlar)
 *  - Folder management shortcut (FiltersSetupActivity)
 *  - Long-press actions (Open Chat, Open Profile, Local Edit, Remove from History)
 */
public class ChatVisitHistoryFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 89999;
    private static final int ID_SEARCH_BAR = 90000;
    private static final int ID_FILTER_BAR = 90001;
    private static final int ID_MANAGE_FOLDERS = 90002;
    private static final int ID_CLEAR = 100001;
    private static final int ID_BASE_ROW = 200000;

    private static final int CAT_ALL = 0;
    private static final int CAT_USERS = 1;
    private static final int CAT_GROUPS = 2;
    private static final int CAT_CHANNELS = 3;
    private static final int CAT_BOTS = 4;

    private int selectedCat = CAT_ALL;
    private String searchQuery = "";
    private android.widget.EditText searchBox;
    private FrameLayout searchWrap;
    private HorizontalScrollView filterBarScroll;
    private LinearLayout filterBarRow;
    private final List<ReExteraDb.ChatVisitEntry> allEntries = new ArrayList<>();
    private final List<ReExteraDb.ChatVisitEntry> filteredEntries = new ArrayList<>();
    private final SimpleDateFormat fmt = new SimpleDateFormat("dd.MM HH:mm", Locale.getDefault());

    @Override
    public String getTitle() {
        return Localization.CHAT_VISIT_HISTORY;
    }

    @Override
    public View createView(Context context) {
        Localization.updateStrings();
        reloadData();
        return super.createView(context);
    }

    private void reloadData() {
        allEntries.clear();
        ReExteraDb db = ReExteraDb.get();
        if (db != null) {
            allEntries.addAll(db.getChatVisitsSync(200));
        }
        applyFilter();
    }

    private int classify(MessagesController mc, long did) {
        if (did > 0) {
            TLRPC.User u = mc.getUser(did);
            if (u != null && u.bot) return CAT_BOTS;
            return CAT_USERS;
        }
        TLRPC.Chat c = mc.getChat(-did);
        if (c != null && ChatObject.isChannel(c) && !c.megagroup) {
            return CAT_CHANNELS;
        }
        return CAT_GROUPS;
    }

    private String categoryLabel(int cat) {
        switch (cat) {
            case CAT_USERS: return "Kişi";
            case CAT_GROUPS: return "Grup";
            case CAT_CHANNELS: return "Kanal";
            case CAT_BOTS: return "Bot";
            default: return "Sohbet";
        }
    }

    private void applyFilter() {
        filteredEntries.clear();
        MessagesController mc = MessagesController.getInstance(currentAccount);
        String q = searchQuery != null ? searchQuery.trim().toLowerCase(Locale.getDefault()) : "";
        for (ReExteraDb.ChatVisitEntry e : allEntries) {
            if (selectedCat != CAT_ALL && classify(mc, e.did) != selectedCat) {
                continue;
            }
            if (!q.isEmpty()) {
                String title = resolveTitle(mc, e).toLowerCase(Locale.getDefault());
                String un = e.username != null ? e.username.toLowerCase(Locale.getDefault()) : "";
                if (!title.contains(q) && !un.contains(q) && !String.valueOf(e.did).contains(q)) {
                    continue;
                }
            }
            filteredEntries.add(e);
        }
    }

    private View buildSearchBar(Context ctx) {
        if (searchWrap == null) {
            searchBox = new android.widget.EditText(ctx);
            searchBox.setHint("Sohbet, grup, kanal veya @kullanıcı ara...");
            searchBox.setSingleLine(true);
            searchBox.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
            searchBox.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            searchBox.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
            searchBox.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(10), AndroidUtilities.dp(14), AndroidUtilities.dp(10));
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(AndroidUtilities.dp(14));
            bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            bg.setStroke(Math.max(1, AndroidUtilities.dp(0.75f)), Theme.getColor(Theme.key_divider));
            searchBox.setBackground(bg);
            searchBox.addTextChangedListener(new android.text.TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
                @Override
                public void afterTextChanged(android.text.Editable s) {
                    searchQuery = s != null ? s.toString() : "";
                    applyFilter();
                    if (listView != null && listView.adapter != null) {
                        listView.adapter.update(false);
                    }
                }
            });
            searchWrap = new FrameLayout(ctx);
            searchWrap.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(8), AndroidUtilities.dp(12), AndroidUtilities.dp(4));
            searchWrap.addView(searchBox, LayoutHelper.createFrame(-1, -2));
        }
        return searchWrap;
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity();
        MessagesController mc = MessagesController.getInstance(currentAccount);

        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_GHOST,
                    Localization.CHAT_VISIT_HISTORY,
                    allEntries.size() + " ziyaret kaydı · Kişi, grup, kanal ve bot kategorileri",
                    "SOHBET GEÇMİŞİ",
                    0,
                    0
            )).setTransparent(true));
            items.add(UItem.asCustom(ID_SEARCH_BAR, buildSearchBar(ctx)).setTransparent(true));
            items.add(UItem.asCustom(ID_FILTER_BAR, buildFilterBar(ctx, mc)).setTransparent(true));
        }
        items.add(UItem.asButton(ID_MANAGE_FOLDERS, R.drawable.msg_folders, "Sohbet Klasörleri", "Düzenle"));
        items.add(UItem.asShadow());

        if (filteredEntries.isEmpty()) {
            items.add(UItem.asShadow(
                    allEntries.isEmpty()
                            ? Localization.CHAT_VISIT_HISTORY_EMPTY
                            : "Bu kategoride henüz ziyaret edilen sohbet yok."
            ));
            return;
        }

        items.add(UItem.asHeader(Localization.CHAT_VISIT_HISTORY + " (" + filteredEntries.size() + ")"));
        for (int i = 0; i < filteredEntries.size(); i++) {
            ReExteraDb.ChatVisitEntry e = filteredEntries.get(i);
            int cat = classify(mc, e.did);
            if (ctx != null) {
                items.add(UItem.asCustom(ID_BASE_ROW + i, buildHistoryRow(ctx, mc, e, cat, i)));
            } else {
                String title = resolveTitle(mc, e);
                String value = categoryLabel(cat) + " · " + e.visitCount + "x · " + fmt.format(new Date(e.lastVisitMs));
                items.add(UItem.asButton(ID_BASE_ROW + i, R.drawable.msg_recent, title, value));
            }
        }
        items.add(UItem.asShadow("Kişi, grup veya kanal seçenekleri için satıra uzun basın."));
        items.add(UItem.asButton(ID_CLEAR, R.drawable.msg_delete, Localization.CLEAR_HISTORY).red());
        items.add(UItem.asShadow());
    }

    private View buildFilterBar(Context ctx, MessagesController mc) {
        int[] counts = new int[5];
        counts[CAT_ALL] = allEntries.size();
        for (ReExteraDb.ChatVisitEntry e : allEntries) {
            counts[classify(mc, e.did)]++;
        }
        String[] labels = {
                "Tümü (" + counts[CAT_ALL] + ")",
                "Kişiler (" + counts[CAT_USERS] + ")",
                "Gruplar (" + counts[CAT_GROUPS] + ")",
                "Kanallar (" + counts[CAT_CHANNELS] + ")",
                "Botlar (" + counts[CAT_BOTS] + ")"
        };
        if (filterBarScroll == null) {
            filterBarScroll = new HorizontalScrollView(ctx);
            filterBarScroll.setHorizontalScrollBarEnabled(false);
            filterBarScroll.setClipToPadding(false);
            filterBarScroll.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(6), AndroidUtilities.dp(12), AndroidUtilities.dp(8));
            filterBarRow = new LinearLayout(ctx);
            filterBarRow.setOrientation(LinearLayout.HORIZONTAL);
            filterBarScroll.addView(filterBarRow);
        }
        filterBarRow.removeAllViews();
        for (int i = 0; i < labels.length; i++) {
            final int catId = i;
            boolean sel = selectedCat == catId;
            TextView chip = new TextView(ctx);
            chip.setText(labels[i]);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            chip.setTypeface(AndroidUtilities.bold());
            chip.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(7), AndroidUtilities.dp(14), AndroidUtilities.dp(7));
            chip.setTextColor(sel ? Theme.getColor(Theme.key_featuredStickers_buttonText) : Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(AndroidUtilities.dp(16));
            bg.setColor(sel ? Theme.getColor(Theme.key_featuredStickers_addButton) : Theme.getColor(Theme.key_windowBackgroundWhite));
            if (!sel) {
                bg.setStroke(Math.max(1, AndroidUtilities.dp(0.6f)), Theme.getColor(Theme.key_divider));
            }
            chip.setBackground(bg);
            chip.setForeground(Theme.createRadSelectorDrawable(Theme.getColor(Theme.key_listSelector), 16, 16));
            org.telegram.ui.Components.ScaleStateListAnimator.apply(chip, 0.06f, 1.5f);
            chip.setOnClickListener(v -> {
                if (selectedCat != catId) {
                    selectedCat = catId;
                    applyFilter();
                    if (listView != null && listView.adapter != null) {
                        listView.adapter.update(false);
                    }
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = AndroidUtilities.dp(8);
            filterBarRow.addView(chip, lp);
        }
        return filterBarScroll;
    }

    private View buildHistoryRow(Context ctx, MessagesController mc, final ReExteraDb.ChatVisitEntry e, int cat, final int idx) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(9), AndroidUtilities.dp(14), AndroidUtilities.dp(9));
        row.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        row.setForeground(Theme.getSelectorDrawable(false));

        BackupImageView avatar = new BackupImageView(ctx);
        avatar.setRoundRadius(AndroidUtilities.dp(22));
        AvatarDrawable ad = new AvatarDrawable();
        String title = resolveTitle(mc, e);
        if (e.did > 0) {
            TLRPC.User u = mc.getUser(e.did);
            if (u != null) {
                ad.setInfo(currentAccount, u);
                avatar.setForUserOrChat(u, ad);
            } else {
                ad.setInfo(e.did, title, null);
                avatar.setImageDrawable(ad);
            }
        } else {
            TLRPC.Chat c = mc.getChat(-e.did);
            if (c != null) {
                ad.setInfo(currentAccount, c);
                avatar.setForUserOrChat(c, ad);
            } else {
                ad.setInfo(e.did, title, null);
                avatar.setImageDrawable(ad);
            }
        }
        row.addView(avatar, LayoutHelper.createLinear(44, 44, Gravity.CENTER_VERTICAL, 0, 0, 12, 0));

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView titleTv = new TextView(ctx);
        titleTv.setText(title);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f);
        titleTv.setTypeface(AndroidUtilities.bold());
        titleTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        titleTv.setSingleLine(true);
        titleTv.setEllipsize(TextUtils.TruncateAt.END);
        textCol.addView(titleTv);

        TextView subTv = new TextView(ctx);
        String userPart = (e.username != null && !e.username.isEmpty()) ? ("@" + e.username + " · ") : "";
        subTv.setText(userPart + categoryLabel(cat) + " · " + e.visitCount + "x · " + fmt.format(new Date(e.lastVisitMs)));
        subTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        subTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        subTv.setSingleLine(true);
        subTv.setEllipsize(TextUtils.TruncateAt.END);
        textCol.addView(subTv, LayoutHelper.createLinear(-1, -2, 0, 0, 2, 0, 0));

        row.addView(textCol, LayoutHelper.createLinear(0, -2, 1f));

        TextView badge = new TextView(ctx);
        badge.setText(categoryLabel(cat));
        badge.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);
        badge.setTypeface(AndroidUtilities.bold());
        badge.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4));
        badge.setPadding(AndroidUtilities.dp(8), AndroidUtilities.dp(3), AndroidUtilities.dp(8), AndroidUtilities.dp(3));
        GradientDrawable bBg = new GradientDrawable();
        bBg.setCornerRadius(AndroidUtilities.dp(8));
        bBg.setColor(Theme.multAlpha(Theme.getColor(Theme.key_featuredStickers_addButton), 0.14f));
        badge.setBackground(bBg);
        row.addView(badge, LayoutHelper.createLinear(-2, -2, Gravity.CENTER_VERTICAL, 8, 0, 0, 0));

        row.setOnClickListener(v -> openDialog(e.did));
        row.setOnLongClickListener(v -> {
            showRowActions(e);
            return true;
        });

        FrameLayout wrap = new FrameLayout(ctx);
        wrap.addView(row, LayoutHelper.createFrame(-1, -2));
        View div = new View(ctx);
        div.setBackgroundColor(Theme.getColor(Theme.key_divider));
        wrap.addView(div, LayoutHelper.createFrame(-1, 1, Gravity.BOTTOM, 70, 0, 0, 0));
        return wrap;
    }

    private void showRowActions(final ReExteraDb.ChatVisitEntry e) {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        ArrayList<CharSequence> opts = new ArrayList<>();
        ArrayList<Integer> iconList = new ArrayList<>();
        opts.add("Sohbeti Aç");
        iconList.add(R.drawable.msg_discussion);
        if (e.did > 0 || e.did < 0) {
            opts.add("Profili Aç");
            iconList.add(R.drawable.msg_openprofile);
        }
        opts.add("Hesap / DC Bilgi Kartı");
        iconList.add(R.drawable.msg_info);
        opts.add("Özel Sohbet Notu");
        iconList.add(R.drawable.msg_log);
        if (e.did > 0 && ni.shikatu.re_extera.settings.Settings.getLabModeEnabled()) {
            opts.add("Yerel Profil & Hediye Editörü");
            iconList.add(R.drawable.msg_edit);
        }
        opts.add("Geçmişten Kaldır");
        iconList.add(R.drawable.msg_delete);

        int[] icons = new int[iconList.size()];
        for (int i = 0; i < iconList.size(); i++) icons[i] = iconList.get(i);
        final String resolvedTitle = resolveTitle(MessagesController.getInstance(currentAccount), e);

        org.telegram.ui.ActionBar.BottomSheet.Builder sheet = new org.telegram.ui.ActionBar.BottomSheet.Builder(ctx, false, getResourceProvider());
        sheet.setTitle(resolvedTitle, true);
        sheet.setItems(opts.toArray(new CharSequence[0]), icons, (d, which) -> {
            String sel = opts.get(which).toString();
            if ("Sohbeti Aç".equals(sel)) {
                openDialog(e.did);
            } else if ("Profili Aç".equals(sel)) {
                Bundle args = new Bundle();
                if (e.did > 0) args.putLong("user_id", e.did);
                else args.putLong("chat_id", -e.did);
                presentFragment(new ProfileActivity(args));
            } else if ("Hesap / DC Bilgi Kartı".equals(sel)) {
                AccountInfoBottomSheet.showForDialog(ctx, currentAccount, e.did);
            } else if ("Özel Sohbet Notu".equals(sel)) {
                ChatNotesFragment.showNoteDialog(this, e.did, resolvedTitle, null);
            } else if ("Yerel Profil & Hediye Editörü".equals(sel)) {
                LocalProfileEditor.showProfileEditorDialog(this, e.did);
            } else if ("Geçmişten Kaldır".equals(sel)) {
                ReExteraDb db = ReExteraDb.get();
                if (db != null) db.deleteChatVisitAsync(e.did);
                allEntries.remove(e);
                filteredEntries.remove(e);
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
            }
        });
        showDialog(sheet.create());
    }

    private static String resolveTitle(MessagesController mc, ReExteraDb.ChatVisitEntry e) {
        if (e.title != null && !e.title.isEmpty()) {
            return e.title;
        }
        try {
            if (e.did > 0) {
                TLRPC.User u = mc.getUser(e.did);
                if (u != null) {
                    return ContactsController.formatName(u.first_name, u.last_name);
                }
            } else {
                TLRPC.Chat c = mc.getChat(-e.did);
                if (c != null && c.title != null) {
                    return c.title;
                }
            }
        } catch (Throwable ignored) {}
        return e.username != null && !e.username.isEmpty() ? "@" + e.username : ("ID: " + e.did);
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_MANAGE_FOLDERS) {
            presentFragment(new FiltersSetupActivity());
            return;
        }
        if (item.id == ID_CLEAR) {
            new AlertDialog.Builder(getParentActivity())
                    .setTitle(Localization.CLEAR_HISTORY)
                    .setMessage(Localization.CHAT_VISIT_HISTORY + "?")
                    .setPositiveButton(Localization.YES, (d, w) -> {
                        ReExteraDb db = ReExteraDb.get();
                        if (db != null) {
                            db.clearChatVisitsAsync();
                        }
                        allEntries.clear();
                        filteredEntries.clear();
                        if (listView != null && listView.adapter != null) {
                            listView.adapter.update(true);
                        }
                    })
                    .setNegativeButton(Localization.CANCEL, null)
                    .show();
            return;
        }
        int idx = item.id - ID_BASE_ROW;
        if (idx >= 0 && idx < filteredEntries.size()) {
            openDialog(filteredEntries.get(idx).did);
        }
    }

    private void openDialog(long did) {
        if (did == 0) {
            return;
        }
        Bundle args = new Bundle();
        if (DialogObject.isUserDialog(did)) {
            args.putLong("user_id", did);
        } else if (DialogObject.isChatDialog(did)) {
            args.putLong("chat_id", -did);
        } else if (DialogObject.isEncryptedDialog(did)) {
            args.putInt("enc_id", DialogObject.getEncryptedChatId(did));
        } else {
            return;
        }
        presentFragment(new ChatActivity(args));
    }
}
