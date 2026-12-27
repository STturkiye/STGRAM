package ni.shikatu.re_extera.utils;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import java.util.ArrayList;
import ni.shikatu.re_extera.localization.Localization;
import ni.shikatu.re_extera.settings.Settings;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.ActionBarPopupWindow;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.PopupSwipeBackLayout;
import org.telegram.ui.Components.ScaleStateListAnimator;

public class ExceptionsPopupWrapper {
    public TextView textView;
    public final ActionBarPopupWindow.ActionBarPopupWindowLayout windowLayout;
    private final PopupSwipeBackLayout swipeBackRef;
    private final ArrayList<View> catRootViews = new ArrayList<>();
    private final ArrayList<View> catPrivacyViews = new ArrayList<>();
    private final ArrayList<View> catDeletedViews = new ArrayList<>();
    private final ArrayList<View> catExplorerViews = new ArrayList<>();
    private final ArrayList<View> catToolsViews = new ArrayList<>();
    private ActionBarMenuSubItem backToCategoriesItem;
    private int currentCategory = 0;

    public interface Callback {
        void dismiss();

        void finallyRemoveAllDeletedMessages();

        void openReading();

        void openTyping();

        void openDeletedExclusion();

        void showDeletedMessages();

        void showChatStats();

        void openQuickReplies();

        void openChatNote();

        void openUtilityBox();

        void openLocalRoleplay();

        void resetLocalChanges();

        void toggleChatLock();

        void openJumpToDate();

        void jumpToFirstMessage();

        void openDialogInfoCard();

        void openUnreadHub();

        void copyChatIdOrLink();

        void collectChatLinks();

        void exportChatSummary();

        void showFilteredPosts();

        void openFilterSettings();
    }

    private Drawable getResizedDelete(Context context) {
        Drawable drawable = null;
        try {
            drawable = ContextCompat.getDrawable(context, Res.drawable("msg_delete_filled", R.drawable.msg_delete_filled));
        } catch (Throwable t) {
        }
        if (drawable == null) {
            drawable = ContextCompat.getDrawable(context, Res.drawable("msg_delete", R.drawable.msg_delete));
        }
        if (drawable != null) {
            drawable = drawable.mutate();
            drawable.setBounds(0, 0, 20, 20);
        }
        return drawable;
    }

    public View addGap(int id, ActionBarPopupWindow.ActionBarPopupWindowLayout popupLayout, Theme.ResourcesProvider resourcesProvider) {
        View cell = new View(popupLayout.getContext());
        cell.setBackgroundColor(resourcesProvider != null
                ? resourcesProvider.getColor(Theme.key_chat_messagePanelBackground)
                : Theme.getColor(Theme.key_chat_messagePanelBackground));
        cell.setTag(Integer.valueOf(id));
        cell.setTag(Res.id("object_tag", R.id.object_tag), 1);
        cell.setTag(Res.id("fit_width_tag", R.id.fit_width_tag), 1);
        popupLayout.addView(cell);
        LinearLayout.LayoutParams layoutParams = (LinearLayout.LayoutParams) cell.getLayoutParams();
        if (LocaleController.isRTL) {
            layoutParams.gravity = 5;
        }
        layoutParams.width = -1;
        layoutParams.height = AndroidUtilities.dp(8.0f);
        cell.setLayoutParams(layoutParams);
        return cell;
    }

    private static ActionBarMenuSubItem addAnimatedItem(
            ActionBarPopupWindow.ActionBarPopupWindowLayout layout,
            int iconRes,
            CharSequence text,
            boolean needCheck,
            Theme.ResourcesProvider resourcesProvider
    ) {
        ActionBarMenuSubItem item = ActionBarMenuItem.addItem(layout, iconRes, text, needCheck, resourcesProvider);
        ScaleStateListAnimator.apply(item, 0.025f, 1.4f);
        return item;
    }

    public ExceptionsPopupWrapper(Context context, final PopupSwipeBackLayout swipeBackLayout, final Callback callback, Theme.ResourcesProvider resourcesProvider) {
        this.swipeBackRef = swipeBackLayout;
        this.windowLayout = new ActionBarPopupWindow.ActionBarPopupWindowLayout(context, 0, resourcesProvider);
        this.windowLayout.setFitItems(true);

        // --- ROOT CATEGORY PAGE (0) ---
        if (swipeBackLayout != null) {
            ActionBarMenuSubItem rootBack = addAnimatedItem(this.windowLayout, Res.drawable("msg_arrow_back", R.drawable.msg_arrow_back), LocaleController.getString(Res.string("Back", R.string.Back)), false, resourcesProvider);
            rootBack.setOnClickListener(new View.OnClickListener() {
                @Override
                public final void onClick(View view) {
                    swipeBackLayout.closeForeground();
                }
            });
            catRootViews.add(rootBack);
        }

        int arrowRight = Res.drawable("msg_arrowright", R.drawable.msg_arrowright);

        ActionBarMenuSubItem catPrivacy = addAnimatedItem(this.windowLayout, Res.drawable("msg_secret", R.drawable.msg_secret), "Gizlilik ve Kasa", false, resourcesProvider);
        catPrivacy.setRightIcon(arrowRight);
        catPrivacy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showCategory(1, true);
            }
        });
        catRootViews.add(catPrivacy);

        ActionBarMenuSubItem catDeleted = addAnimatedItem(this.windowLayout, Res.drawable("msg_delete", R.drawable.msg_delete), "Silinen Mesajlar", false, resourcesProvider);
        catDeleted.setRightIcon(arrowRight);
        catDeleted.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showCategory(2, true);
            }
        });
        catRootViews.add(catDeleted);

        ActionBarMenuSubItem catExplorer = addAnimatedItem(this.windowLayout, Res.drawable("msg_discussion", R.drawable.msg_discussion), "Sohbet Gezgini ve Bilgi", false, resourcesProvider);
        catExplorer.setRightIcon(arrowRight);
        catExplorer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showCategory(3, true);
            }
        });
        catRootViews.add(catExplorer);

        ActionBarMenuSubItem catTools = addAnimatedItem(this.windowLayout, Res.drawable("msg_edit", R.drawable.msg_edit), "Araçlar ve Yerel Test", false, resourcesProvider);
        catTools.setRightIcon(arrowRight);
        catTools.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showCategory(4, true);
            }
        });
        catRootViews.add(catTools);

        // --- SHARED SUBPAGE BACK HEADER ---
        this.backToCategoriesItem = addAnimatedItem(this.windowLayout, Res.drawable("msg_arrow_back", R.drawable.msg_arrow_back), "STGRAM Kategorileri", false, resourcesProvider);
        this.backToCategoriesItem.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showCategory(0, true);
            }
        });

        // --- CATEGORY 1: Gizlilik ve Kasa ---
        ActionBarMenuSubItem itemReading = addAnimatedItem(this.windowLayout, Res.drawable("msg_archive_hide", R.drawable.msg_archive_hide), Localization.EXCEPTION_READING_TEXT, false, resourcesProvider);
        itemReading.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                ExceptionsPopupWrapper.lambda$new$1(callback, view);
            }
        });
        catPrivacyViews.add(itemReading);

        ActionBarMenuSubItem itemTyping = addAnimatedItem(this.windowLayout, Res.drawable("floating_pencil", R.drawable.floating_pencil), Localization.EXCEPTION_TYPING_TEXT, false, resourcesProvider);
        itemTyping.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                ExceptionsPopupWrapper.lambda$new$2(callback, view);
            }
        });
        catPrivacyViews.add(itemTyping);

        ActionBarMenuSubItem itemVaultLock = addAnimatedItem(this.windowLayout, Res.drawable("msg_secret", R.drawable.msg_secret), "Sohbeti Kilitle / Kilidi Aç", false, resourcesProvider);
        itemVaultLock.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                callback.dismiss();
                callback.toggleChatLock();
            }
        });
        catPrivacyViews.add(itemVaultLock);

        // --- CATEGORY 2: Silinen Mesajlar ---
        ActionBarMenuSubItem itemViewDeleted = addAnimatedItem(this.windowLayout, Res.drawable("chats_archive", R.drawable.chats_archive), Localization.VIEW_DELETED, false, resourcesProvider);
        itemViewDeleted.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                ExceptionsPopupWrapper.lambda$new$3(callback, view);
            }
        });
        catDeletedViews.add(itemViewDeleted);

        ActionBarMenuSubItem itemDeleted = addAnimatedItem(this.windowLayout, Res.drawable("msg_delete", R.drawable.msg_delete), Localization.EXCEPTION_DELETED_TEXT, false, resourcesProvider);
        itemDeleted.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                callback.dismiss();
                callback.openDeletedExclusion();
            }
        });
        catDeletedViews.add(itemDeleted);

        catDeletedViews.add(addGap(9992, this.windowLayout, resourcesProvider));

        ActionBarMenuSubItem itemFinallyDelete = addAnimatedItem(this.windowLayout, Res.drawable("msg_clear", R.drawable.msg_clear), Localization.CLEAR_DELETED, false, resourcesProvider);
        itemFinallyDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                ExceptionsPopupWrapper.lambda$new$4(callback, view);
            }
        });
        catDeletedViews.add(itemFinallyDelete);

        // --- CATEGORY 3: Sohbet Gezgini ve Bilgi ---
        ActionBarMenuSubItem itemFirstMsg = addAnimatedItem(this.windowLayout, Res.drawable("msg_recent", R.drawable.msg_recent), "İlk Mesaja Git (Sohbet Başı)", false, resourcesProvider);
        itemFirstMsg.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                callback.dismiss();
                callback.jumpToFirstMessage();
            }
        });
        catExplorerViews.add(itemFirstMsg);

        ActionBarMenuSubItem itemJumpDate = addAnimatedItem(this.windowLayout, Res.drawable("msg_calendar2", R.drawable.msg_calendar2), "Tarihe Hızlı Atla", false, resourcesProvider);
        itemJumpDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                callback.dismiss();
                callback.openJumpToDate();
            }
        });
        catExplorerViews.add(itemJumpDate);

        ActionBarMenuSubItem itemDialogDc = addAnimatedItem(this.windowLayout, Res.drawable("msg_info", R.drawable.msg_info), "Sohbet / DC Bilgi Kartı", false, resourcesProvider);
        itemDialogDc.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                callback.dismiss();
                callback.openDialogInfoCard();
            }
        });
        catExplorerViews.add(itemDialogDc);

        ActionBarMenuSubItem itemCopyId = addAnimatedItem(this.windowLayout, Res.drawable("msg_copy", R.drawable.msg_copy), "Sohbet Bağlantısı / ID Kopyala", false, resourcesProvider);
        itemCopyId.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                callback.dismiss();
                callback.copyChatIdOrLink();
            }
        });
        catExplorerViews.add(itemCopyId);

        ActionBarMenuSubItem itemChatStats = addAnimatedItem(this.windowLayout, Res.drawable("msg_stats", R.drawable.msg_stats), Localization.CHAT_STATS, false, resourcesProvider);
        itemChatStats.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                callback.dismiss();
                callback.showChatStats();
            }
        });
        catExplorerViews.add(itemChatStats);

        ActionBarMenuSubItem itemUnreadHub = addAnimatedItem(this.windowLayout, Res.drawable("msg_markread", R.drawable.msg_markread), "Akıllı Okunmamış Merkezi", false, resourcesProvider);
        itemUnreadHub.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                callback.dismiss();
                callback.openUnreadHub();
            }
        });
        catExplorerViews.add(itemUnreadHub);

        ActionBarMenuSubItem itemCollectLinks = addAnimatedItem(this.windowLayout, Res.drawable("msg_link2", R.drawable.msg_link2), "Link ve Etiketleri Topla", false, resourcesProvider);
        itemCollectLinks.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                callback.dismiss();
                callback.collectChatLinks();
            }
        });
        catExplorerViews.add(itemCollectLinks);

        ActionBarMenuSubItem itemExportChat = addAnimatedItem(this.windowLayout, Res.drawable("msg_download", R.drawable.msg_download), "Sohbet Özeti Dışa Aktar (TXT)", false, resourcesProvider);
        itemExportChat.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                callback.dismiss();
                callback.exportChatSummary();
            }
        });
        catExplorerViews.add(itemExportChat);

        // --- CATEGORY 4: Araçlar ve Yerel Test ---
        ActionBarMenuSubItem itemQuickReplies = addAnimatedItem(this.windowLayout, Res.drawable("menu_quickreply", R.drawable.menu_quickreply), "Hızlı Cevaplar", false, resourcesProvider);
        itemQuickReplies.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                callback.dismiss();
                callback.openQuickReplies();
            }
        });
        catToolsViews.add(itemQuickReplies);

        ActionBarMenuSubItem itemChatNote = addAnimatedItem(this.windowLayout, Res.drawable("msg_log", R.drawable.msg_log), "Özel Sohbet Notu", false, resourcesProvider);
        itemChatNote.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                callback.dismiss();
                callback.openChatNote();
            }
        });
        catToolsViews.add(itemChatNote);

        ActionBarMenuSubItem itemUtilityBox = addAnimatedItem(this.windowLayout, Res.drawable("msg_calculator", R.drawable.msg_calculator), "Sohbet Araç Kutusu (Hesap / Şifre)", false, resourcesProvider);
        itemUtilityBox.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                callback.dismiss();
                callback.openUtilityBox();
            }
        });
        catToolsViews.add(itemUtilityBox);

        if (Settings.getLocalMessageEditEnabled()) {
            ActionBarMenuSubItem itemRoleplay = addAnimatedItem(this.windowLayout, Res.drawable("msg_edit", R.drawable.msg_edit), "Yerel Mesaj / Medya (Test)", false, resourcesProvider);
            itemRoleplay.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    callback.dismiss();
                    callback.openLocalRoleplay();
                }
            });
            catToolsViews.add(itemRoleplay);

            ActionBarMenuSubItem itemResetLocal = addAnimatedItem(this.windowLayout, Res.drawable("msg_repeat", R.drawable.msg_repeat), "Yerel Değişiklikleri Sıfırla", false, resourcesProvider);
            itemResetLocal.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    callback.dismiss();
                    callback.resetLocalChanges();
                }
            });
            catToolsViews.add(itemResetLocal);
        }

        if (Settings.getFiltersEnabled()) {
            if (Settings.getShowFilteredPostsInChat()) {
                ActionBarMenuSubItem itemFilteredPosts = addAnimatedItem(this.windowLayout, Res.drawable("msg_log", R.drawable.msg_log), Localization.FILTERED_POSTS_MENU, false, resourcesProvider);
                itemFilteredPosts.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        callback.dismiss();
                        callback.showFilteredPosts();
                    }
                });
                catToolsViews.add(itemFilteredPosts);
            }
            if (Settings.getShowFilterSettingsInChat()) {
                ActionBarMenuSubItem itemFilterSettings = addAnimatedItem(this.windowLayout, Res.drawable("msg_edit", R.drawable.msg_edit), Localization.FILTER_SETTINGS_MENU, false, resourcesProvider);
                itemFilterSettings.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        callback.dismiss();
                        callback.openFilterSettings();
                    }
                });
                catToolsViews.add(itemFilterSettings);
            }
        }

        showCategory(0, false);
    }

    private static void setGroupVisibility(ArrayList<View> group, boolean visible) {
        int vis = visible ? View.VISIBLE : View.GONE;
        for (int i = 0; i < group.size(); i++) {
            group.get(i).setVisibility(vis);
        }
    }

    public void showCategory(int category, boolean animated) {
        int prevCategory = this.currentCategory;
        this.currentCategory = category;
        setGroupVisibility(catRootViews, category == 0);
        if (this.backToCategoriesItem != null) {
            this.backToCategoriesItem.setVisibility(category == 0 ? View.GONE : View.VISIBLE);
        }
        setGroupVisibility(catPrivacyViews, category == 1);
        setGroupVisibility(catDeletedViews, category == 2);
        setGroupVisibility(catExplorerViews, category == 3);
        setGroupVisibility(catToolsViews, category == 4);

        this.windowLayout.requestLayout();
        if (this.swipeBackRef != null) {
            this.swipeBackRef.requestLayout();
            this.swipeBackRef.invalidateTransforms();
            this.swipeBackRef.invalidate();
        }
        if (animated) {
            float startDx = AndroidUtilities.dp(category > prevCategory ? 20.0f : -20.0f);
            ArrayList<View> active = category == 0 ? catRootViews
                    : (category == 1 ? catPrivacyViews
                    : (category == 2 ? catDeletedViews
                    : (category == 3 ? catExplorerViews : catToolsViews)));
            if (category != 0 && this.backToCategoriesItem != null) {
                this.backToCategoriesItem.animate().cancel();
                this.backToCategoriesItem.setAlpha(0.0f);
                this.backToCategoriesItem.setTranslationX(startDx * 0.6f);
                this.backToCategoriesItem.animate()
                        .alpha(1.0f)
                        .translationX(0.0f)
                        .setDuration(210L)
                        .setInterpolator(org.telegram.ui.Components.CubicBezierInterpolator.EASE_OUT_QUINT)
                        .start();
            }
            for (int i = 0; i < active.size(); i++) {
                View row = active.get(i);
                row.animate().cancel();
                row.setAlpha(0.0f);
                row.setTranslationX(startDx);
                row.animate()
                        .alpha(1.0f)
                        .translationX(0.0f)
                        .setStartDelay(Math.min(i * 14L, 70L))
                        .setDuration(220L)
                        .setInterpolator(org.telegram.ui.Components.CubicBezierInterpolator.EASE_OUT_QUINT)
                        .start();
            }
        }
    }

    static /* synthetic */ void lambda$new$1(Callback callback, View v) {
        callback.dismiss();
        callback.openReading();
    }

    static /* synthetic */ void lambda$new$2(Callback callback, View v) {
        callback.dismiss();
        callback.openTyping();
    }

    static /* synthetic */ void lambda$new$3(Callback callback, View v) {
        callback.dismiss();
        callback.showDeletedMessages();
    }

    static /* synthetic */ void lambda$new$4(Callback callback, View v) {
        callback.dismiss();
        callback.finallyRemoveAllDeletedMessages();
    }
}
