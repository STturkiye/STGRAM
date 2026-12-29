package ni.shikatu.re_extera.utils;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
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

/**
 * Native Telegram PopupSwipeBackLayout multi-page 3-dot menu for STGRAM.
 * Uses pure original Telegram ActionBarPopupWindowLayout subpages, GapView dividers,
 * native ripple items (zero ScaleStateListAnimator wobble), and native 300ms morph/swipe-back.
 */
public class ExceptionsPopupWrapper {
    public TextView textView;
    public final ActionBarPopupWindow.ActionBarPopupWindowLayout windowLayout;
    private final ActionBarPopupWindow.ActionBarPopupWindowLayout catPrivacyLayout;
    private final ActionBarPopupWindow.ActionBarPopupWindowLayout catDeletedLayout;
    private final ActionBarPopupWindow.ActionBarPopupWindowLayout catExplorerLayout;
    private final ActionBarPopupWindow.ActionBarPopupWindowLayout catToolsLayout;
    private final PopupSwipeBackLayout swipeBackRef;
    private int idxPrivacy = -1;
    private int idxDeleted = -1;
    private int idxExplorer = -1;
    private int idxTools = -1;

    public interface Callback {
        void dismiss();

        void markChatRead();

        void deleteMyOwnMessagesForAll();

        void finallyRemoveAllDeletedMessages();

        void openReading();

        void openTyping();

        void openDeletedExclusion();

        void showDeletedMessages();

        void showChatStats();

        void openQuickReplies();

        void openChatNote();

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

    private static ActionBarPopupWindow.ActionBarPopupWindowLayout createSubPage(Context context, Theme.ResourcesProvider resourcesProvider) {
        ActionBarPopupWindow.ActionBarPopupWindowLayout layout = new ActionBarPopupWindow.ActionBarPopupWindowLayout(context, 0, resourcesProvider);
        layout.setFitItems(true);
        return layout;
    }

    private static void addNativeGap(ActionBarPopupWindow.ActionBarPopupWindowLayout layout, Theme.ResourcesProvider resourcesProvider) {
        ActionBarPopupWindow.GapView gap = new ActionBarPopupWindow.GapView(layout.getContext(), resourcesProvider);
        gap.setTag(Res.id("fit_width_tag", R.id.fit_width_tag), 1);
        layout.addView(gap);
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) gap.getLayoutParams();
        if (LocaleController.isRTL) {
            lp.gravity = 5;
        }
        lp.width = -1;
        lp.height = AndroidUtilities.dp(8.0f);
        gap.setLayoutParams(lp);
    }

    private static ActionBarMenuSubItem addNativeItem(
            ActionBarPopupWindow.ActionBarPopupWindowLayout layout,
            int iconRes,
            CharSequence text,
            Theme.ResourcesProvider resourcesProvider
    ) {
        return ActionBarMenuItem.addItem(layout, iconRes, text, false, resourcesProvider);
    }

    private void addSubPageBackHeader(ActionBarPopupWindow.ActionBarPopupWindowLayout layout, Theme.ResourcesProvider resourcesProvider) {
        if (this.swipeBackRef == null) {
            return;
        }
        ActionBarMenuSubItem back = addNativeItem(
                layout,
                Res.drawable("msg_arrow_back", R.drawable.msg_arrow_back),
                LocaleController.getString(Res.string("Back", R.string.Back)),
                resourcesProvider
        );
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                swipeBackRef.closeForeground();
            }
        });
        addNativeGap(layout, resourcesProvider);
    }

    public ExceptionsPopupWrapper(Context context, final PopupSwipeBackLayout swipeBackLayout, final Callback callback, Theme.ResourcesProvider resourcesProvider) {
        this.swipeBackRef = swipeBackLayout;
        this.windowLayout = createSubPage(context, resourcesProvider);
        this.catPrivacyLayout = createSubPage(context, resourcesProvider);
        this.catDeletedLayout = createSubPage(context, resourcesProvider);
        this.catExplorerLayout = createSubPage(context, resourcesProvider);
        this.catToolsLayout = createSubPage(context, resourcesProvider);

        // --- ROOT STGRAM PAGE ---
        if (swipeBackLayout != null) {
            ActionBarMenuSubItem rootBack = addNativeItem(
                    this.windowLayout,
                    Res.drawable("msg_arrow_back", R.drawable.msg_arrow_back),
                    LocaleController.getString(Res.string("Back", R.string.Back)),
                    resourcesProvider
            );
            rootBack.setOnClickListener(new View.OnClickListener() {
                @Override
                public final void onClick(View view) {
                    swipeBackLayout.closeForeground();
                }
            });
            addNativeGap(this.windowLayout, resourcesProvider);
        }

        ActionBarMenuSubItem itemMarkRead = addNativeItem(
                this.windowLayout,
                Res.drawable("msg_markread", R.drawable.msg_markread),
                "Mesajı Oku (Okundu Yap)",
                resourcesProvider
        );
        itemMarkRead.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                callback.dismiss();
                callback.markChatRead();
            }
        });

        if (Settings.getDeleteMyMessagesEnabled()) {
            ActionBarMenuSubItem itemDeleteOwnAll = addNativeItem(
                    this.windowLayout,
                    Res.drawable("msg_delete", R.drawable.msg_delete),
                    "Kendi Mesajlarımı Herkesten Sil",
                    resourcesProvider
            );
            itemDeleteOwnAll.setColorKeys(Theme.key_text_RedRegular, Theme.key_text_RedRegular);
            itemDeleteOwnAll.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    callback.dismiss();
                    callback.deleteMyOwnMessagesForAll();
                }
            });
        }

        addNativeGap(this.windowLayout, resourcesProvider);

        int arrowRight = Res.drawable("msg_arrowright", R.drawable.msg_arrowright);

        ActionBarMenuSubItem catPrivacy = addNativeItem(this.windowLayout, Res.drawable("msg_secret", R.drawable.msg_secret), "Gizlilik ve Kasa", resourcesProvider);
        catPrivacy.setRightIcon(arrowRight);
        catPrivacy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSubPage(idxPrivacy);
            }
        });

        ActionBarMenuSubItem catDeleted = addNativeItem(this.windowLayout, Res.drawable("msg_delete", R.drawable.msg_delete), "Silinen Mesajlar", resourcesProvider);
        catDeleted.setRightIcon(arrowRight);
        catDeleted.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSubPage(idxDeleted);
            }
        });

        ActionBarMenuSubItem catExplorer = addNativeItem(this.windowLayout, Res.drawable("msg_discussion", R.drawable.msg_discussion), "Sohbet Gezgini ve Bilgi", resourcesProvider);
        catExplorer.setRightIcon(arrowRight);
        catExplorer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSubPage(idxExplorer);
            }
        });

        ActionBarMenuSubItem catTools = addNativeItem(this.windowLayout, Res.drawable("msg_edit", R.drawable.msg_edit), "Araçlar ve Yerel Test", resourcesProvider);
        catTools.setRightIcon(arrowRight);
        catTools.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSubPage(idxTools);
            }
        });

        // --- SUBPAGE 1: Gizlilik ve Kasa ---
        addSubPageBackHeader(this.catPrivacyLayout, resourcesProvider);
        ActionBarMenuSubItem itemReading = addNativeItem(this.catPrivacyLayout, Res.drawable("msg_archive_hide", R.drawable.msg_archive_hide), Localization.EXCEPTION_READING_TEXT, resourcesProvider);
        itemReading.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                ExceptionsPopupWrapper.lambda$new$1(callback, view);
            }
        });

        ActionBarMenuSubItem itemTyping = addNativeItem(this.catPrivacyLayout, Res.drawable("floating_pencil", R.drawable.floating_pencil), Localization.EXCEPTION_TYPING_TEXT, resourcesProvider);
        itemTyping.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                ExceptionsPopupWrapper.lambda$new$2(callback, view);
            }
        });

        ActionBarMenuSubItem itemVaultLock = addNativeItem(this.catPrivacyLayout, Res.drawable("msg_secret", R.drawable.msg_secret), "Sohbeti Kilitle / Kilidi Aç", resourcesProvider);
        itemVaultLock.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                callback.dismiss();
                callback.toggleChatLock();
            }
        });

        // --- SUBPAGE 2: Silinen Mesajlar ---
        addSubPageBackHeader(this.catDeletedLayout, resourcesProvider);
        ActionBarMenuSubItem itemViewDeleted = addNativeItem(this.catDeletedLayout, Res.drawable("chats_archive", R.drawable.chats_archive), Localization.VIEW_DELETED, resourcesProvider);
        itemViewDeleted.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                ExceptionsPopupWrapper.lambda$new$3(callback, view);
            }
        });

        ActionBarMenuSubItem itemDeleted = addNativeItem(this.catDeletedLayout, Res.drawable("msg_delete", R.drawable.msg_delete), Localization.EXCEPTION_DELETED_TEXT, resourcesProvider);
        itemDeleted.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                callback.dismiss();
                callback.openDeletedExclusion();
            }
        });

        addNativeGap(this.catDeletedLayout, resourcesProvider);

        ActionBarMenuSubItem itemFinallyDelete = addNativeItem(this.catDeletedLayout, Res.drawable("msg_clear", R.drawable.msg_clear), Localization.CLEAR_DELETED, resourcesProvider);
        itemFinallyDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                ExceptionsPopupWrapper.lambda$new$4(callback, view);
            }
        });

        // --- SUBPAGE 3: Sohbet Gezgini ve Bilgi ---
        addSubPageBackHeader(this.catExplorerLayout, resourcesProvider);
        ActionBarMenuSubItem itemFirstMsg = addNativeItem(this.catExplorerLayout, Res.drawable("msg_recent", R.drawable.msg_recent), "İlk Mesaja Git (Sohbet Başı)", resourcesProvider);
        itemFirstMsg.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                callback.dismiss();
                callback.jumpToFirstMessage();
            }
        });

        ActionBarMenuSubItem itemJumpDate = addNativeItem(this.catExplorerLayout, Res.drawable("msg_calendar2", R.drawable.msg_calendar2), "Tarihe Hızlı Atla", resourcesProvider);
        itemJumpDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                callback.dismiss();
                callback.openJumpToDate();
            }
        });

        ActionBarMenuSubItem itemDialogDc = addNativeItem(this.catExplorerLayout, Res.drawable("msg_info", R.drawable.msg_info), "Sohbet / DC Bilgi Kartı", resourcesProvider);
        itemDialogDc.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                callback.dismiss();
                callback.openDialogInfoCard();
            }
        });

        ActionBarMenuSubItem itemCopyId = addNativeItem(this.catExplorerLayout, Res.drawable("msg_copy", R.drawable.msg_copy), "Sohbet Bağlantısı / ID Kopyala", resourcesProvider);
        itemCopyId.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                callback.dismiss();
                callback.copyChatIdOrLink();
            }
        });

        ActionBarMenuSubItem itemChatStats = addNativeItem(this.catExplorerLayout, Res.drawable("msg_stats", R.drawable.msg_stats), Localization.CHAT_STATS, resourcesProvider);
        itemChatStats.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                callback.dismiss();
                callback.showChatStats();
            }
        });

        ActionBarMenuSubItem itemUnreadHub = addNativeItem(this.catExplorerLayout, Res.drawable("msg_markread", R.drawable.msg_markread), "Akıllı Okunmamış Merkezi", resourcesProvider);
        itemUnreadHub.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                callback.dismiss();
                callback.openUnreadHub();
            }
        });

        ActionBarMenuSubItem itemCollectLinks = addNativeItem(this.catExplorerLayout, Res.drawable("msg_link2", R.drawable.msg_link2), "Link ve Etiketleri Topla", resourcesProvider);
        itemCollectLinks.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                callback.dismiss();
                callback.collectChatLinks();
            }
        });

        ActionBarMenuSubItem itemExportChat = addNativeItem(this.catExplorerLayout, Res.drawable("msg_download", R.drawable.msg_download), "Sohbet Özeti Dışa Aktar (TXT)", resourcesProvider);
        itemExportChat.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                callback.dismiss();
                callback.exportChatSummary();
            }
        });

        // --- SUBPAGE 4: Araçlar ve Yerel Test ---
        addSubPageBackHeader(this.catToolsLayout, resourcesProvider);
        ActionBarMenuSubItem itemQuickReplies = addNativeItem(this.catToolsLayout, Res.drawable("menu_quickreply", R.drawable.menu_quickreply), "Hızlı Cevaplar", resourcesProvider);
        itemQuickReplies.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                callback.dismiss();
                callback.openQuickReplies();
            }
        });

        ActionBarMenuSubItem itemChatNote = addNativeItem(this.catToolsLayout, Res.drawable("msg_log", R.drawable.msg_log), "Özel Sohbet Notu", resourcesProvider);
        itemChatNote.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                callback.dismiss();
                callback.openChatNote();
            }
        });

        if (Settings.isLocalMessageEditActive()) {
            ActionBarMenuSubItem itemRoleplay = addNativeItem(this.catToolsLayout, Res.drawable("msg_edit", R.drawable.msg_edit), "Yerel Mesaj / Medya (Test)", resourcesProvider);
            itemRoleplay.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    callback.dismiss();
                    callback.openLocalRoleplay();
                }
            });

            ActionBarMenuSubItem itemResetLocal = addNativeItem(this.catToolsLayout, Res.drawable("msg_repeat", R.drawable.msg_repeat), "Yerel Değişiklikleri Sıfırla", resourcesProvider);
            itemResetLocal.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    callback.dismiss();
                    callback.resetLocalChanges();
                }
            });
        }

        if (Settings.getFiltersEnabled()) {
            if (Settings.getShowFilteredPostsInChat()) {
                ActionBarMenuSubItem itemFilteredPosts = addNativeItem(this.catToolsLayout, Res.drawable("msg_log", R.drawable.msg_log), Localization.FILTERED_POSTS_MENU, resourcesProvider);
                itemFilteredPosts.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        callback.dismiss();
                        callback.showFilteredPosts();
                    }
                });
            }
            if (Settings.getShowFilterSettingsInChat()) {
                ActionBarMenuSubItem itemFilterSettings = addNativeItem(this.catToolsLayout, Res.drawable("msg_edit", R.drawable.msg_edit), Localization.FILTER_SETTINGS_MENU, resourcesProvider);
                itemFilterSettings.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        callback.dismiss();
                        callback.openFilterSettings();
                    }
                });
            }
        }
    }

    /**
     * Registers all category subpages directly into the parent ActionBarPopupWindowLayout's
     * native PopupSwipeBackLayout so Telegram's Liquid Glass overlay and 300ms morph/swipe-back
     * animate identically to original Telegram 3-dot submenus.
     */
    public void attachSubPages(ActionBarPopupWindow.ActionBarPopupWindowLayout parentPopupLayout) {
        if (parentPopupLayout == null || parentPopupLayout.getSwipeBack() == null) {
            return;
        }
        this.idxPrivacy = parentPopupLayout.addViewToSwipeBack(this.catPrivacyLayout);
        this.idxDeleted = parentPopupLayout.addViewToSwipeBack(this.catDeletedLayout);
        this.idxExplorer = parentPopupLayout.addViewToSwipeBack(this.catExplorerLayout);
        this.idxTools = parentPopupLayout.addViewToSwipeBack(this.catToolsLayout);
    }

    private void openSubPage(int pageIndex) {
        if (this.swipeBackRef != null && pageIndex >= 0) {
            this.swipeBackRef.pushForeground(pageIndex);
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
