package ni.shikatu.re_extera.settings.newui;

import android.content.Context;
import ni.shikatu.re_extera.utils.Res;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import androidx.core.content.ContextCompat;
import java.util.ArrayList;
import ni.shikatu.re_extera.hooks.chatmessagecell.MeasureTime;
import ni.shikatu.re_extera.localization.Localization;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.utils.UItemUtils;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stars;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.Cells.EditTextSettingsCell;
import org.telegram.ui.Components.AnimatedEmojiDrawable;
import org.telegram.ui.Components.ColorPicker;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.SelectAnimatedEmojiDialog;
import ni.shikatu.re_extera.settings.components.AltSeekbar;

public class CustomizationFragment extends BasePreferencesActivityExtended {

    private enum CustomizationIds {
        TRANSPARENT_DELETED_MESSAGES_PREVIEW_ID,
        CUSTOM_DELETED_MARK_ID,
        DELETED_MARK_COLOR_HEADER_ID,
        DELETED_MARK_COLOR_ID,
        DISABLE_COLORED_REPLIES_ID,
        TRANSPARENT_DELETED_MESSAGES_ID,
        TRANSPARENT_DELETED_MESSAGES_SLIDER_ID,
        SHOW_GHOST_IN_TITLE_ID,
        BLOCK_SCREENSHOT_NOTICE_ID,
        SHOW_MESSAGE_DETAILS_MENU_ID,
        TRACK_CHAT_VISITS_ID,
        TRACK_MENTIONS_ID,
        TRACK_CHAT_STATS_ID,
        SNOW_ENABLED_ID,
        SNOW_PREVIEW_ID,
        SNOW_MODE_ID,
        SNOW_SHAPE_ID,
        SNOW_SPEED_ID,
        SNOW_DENSITY_ID,
        SNOW_CHAT_BG_ID,
        SNOW_ACTION_BAR_ID,
        SNOW_WINTER_SCENE_ID,
        SNOW_GYRO_ID,
        CARD_PALETTE_ID,
        HD_PHOTO_DEFAULT_ID,
        OPEN_SEASON_STUDIO_ID;

        public int getId() {
            return ordinal() + 1;
        }
    }

    @Override
    public String getTitle() {
        return Localization.CUSTOMIZATION;
    }

    private ChatMessageCell previewCell;
    private LinearLayout colorsLayout;
    private ImageView deletedMarkEmojiButton;
    private AnimatedEmojiDrawable deletedMarkEmojiButtonDrawable;
    private Runnable deletedMarkEmojiResetRunnable;
    private boolean deletedMarkEmojiReset;
    private static final int EMOJI_PICKER_TYPE_STATUS = 0;
    private static final int EMOJI_BUTTON_CACHE_TYPE = 7;
    private static final long EMOJI_RESET_HOLD_DELAY_MS = 500L;

    private void refreshPreview() {
        if (previewCell != null && previewCell.getMessageObject() != null) {
            previewCell.getMessageObject().forceUpdate = true;
            previewCell.setMessageObject(previewCell.getMessageObject(), null, false, false, false);
        }
    }

    private void updateColorsSelection() {
        if (colorsLayout == null) return;
        int currentColor = Settings.getDeletedMarkColor();
        int customColor = Settings.getDeletedMarkCustomColor();
        for (int i = 0; i < colorsLayout.getChildCount(); i++) {
            View child = colorsLayout.getChildAt(i);
            if (child instanceof ColorCircle) {
                ColorCircle circle = (ColorCircle) child;
                boolean selected = false;
                if (circle.isDefault) {
                    selected = (currentColor == 0);
                } else if (circle.isCustom) {
                    selected = (currentColor != 0 && currentColor == customColor && !isStandardColor(currentColor));
                } else {
                    selected = (currentColor == circle.color);
                }
                circle.setSelectedColor(selected);
            }
        }
    }

    private boolean isStandardColor(int color) {
        int[] standard = {0xFFE53935, 0xFF1E88E5, 0xFFFFB300, 0xFF43A047, 0xFF8E24AA};
        for (int c : standard) {
            if (c == color) return true;
        }
        return false;
    }

    private class ColorCircle extends View {
        public int color;
        public boolean isCustom;
        public boolean isDefault;
        private boolean isSelectedColor;
        private Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private Drawable icon;

        public ColorCircle(Context context, int color, boolean isCustom, boolean isDefault) {
            super(context);
            this.color = color;
            this.isCustom = isCustom;
            this.isDefault = isDefault;
            setWillNotDraw(false);
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(AndroidUtilities.dp(2));
            
            setBackground(Theme.createSelectorDrawable(Theme.getColor(Theme.key_listSelector), 1));
            
            if (isCustom) {
                icon = ContextCompat.getDrawable(context, Res.drawable("msg_edit", org.telegram.messenger.R.drawable.msg_edit));
                if (icon != null) {
                    icon = icon.mutate();
                }
            }
        }
        
        public void setSelectedColor(boolean selected) {
            this.isSelectedColor = selected;
            invalidate();
        }
        
        @Override
        protected void onDraw(Canvas canvas) {
            int cx = getWidth() / 2;
            int cy = getHeight() / 2;
            int radius = AndroidUtilities.dp(16);
            
            if (isDefault) {
                paint.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
                canvas.drawCircle(cx, cy, radius, paint);
            } else if (isCustom && color == 0) {
                android.graphics.Shader shader = new android.graphics.SweepGradient(cx, cy, 
                    new int[]{0xFFE53935, 0xFFFFB300, 0xFF43A047, 0xFF1E88E5, 0xFF8E24AA, 0xFFE53935}, null);
                paint.setShader(shader);
                canvas.drawCircle(cx, cy, radius, paint);
                paint.setShader(null);
            } else {
                paint.setColor(color);
                canvas.drawCircle(cx, cy, radius, paint);
            }
            
            if (isSelectedColor) {
                strokePaint.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
                canvas.drawCircle(cx, cy, radius + AndroidUtilities.dp(3), strokePaint);
            }
            
            if (isCustom && icon != null) {
                int iconSize = AndroidUtilities.dp(16);
                icon.setBounds(cx - iconSize/2, cy - iconSize/2, cx + iconSize/2, cy + iconSize/2);
                int iconColor = 0xFFFFFFFF;
                if (color != 0) {
                    double luminance = (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255.0;
                    iconColor = luminance > 0.5 ? 0xFF000000 : 0xFFFFFFFF;
                }
                icon.setColorFilter(new PorterDuffColorFilter(iconColor, PorterDuff.Mode.SRC_IN));
                icon.draw(canvas);
            }
        }
    }

    private void showColorPickerDialog(int initialColor, final Runnable onColorSelected) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("Choose Color");
        
        final int[] selectedColor = new int[]{initialColor == 0 ? 0xFFFFFFFF : initialColor};
        
        ColorPicker colorPicker = new ColorPicker(getContext(), false, new ColorPicker.ColorPickerDelegate() {
            @Override
            public void setColor(int color, int state, boolean notify) {
                selectedColor[0] = color;
                Settings.setDeletedMarkColor(color);
                if (previewCell != null && previewCell.getMessageObject() != null) {
                    previewCell.getMessageObject().forceUpdate = true;
                    previewCell.setMessageObject(previewCell.getMessageObject(), null, false, false, false);
                }
            }
        });
        
        LinearLayout wrapper = new LinearLayout(getContext());
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.addView(colorPicker, LayoutHelper.createLinear(-1, 300));
        builder.setView(wrapper);
        
        builder.setPositiveButton(Localization.SAVE, (dialog, which) -> {
            Settings.setDeletedMarkCustomColor(selectedColor[0]);
            Settings.setDeletedMarkColor(selectedColor[0]);
            onColorSelected.run();
        });
        builder.setNegativeButton(Localization.CANCEL, (dialog, which) -> {
            Settings.setDeletedMarkColor(initialColor);
            if (previewCell != null && previewCell.getMessageObject() != null) {
                previewCell.getMessageObject().forceUpdate = true;
                previewCell.setMessageObject(previewCell.getMessageObject(), null, false, false, false);
            }
            onColorSelected.run();
        });
        
        showDialog(builder.create());
    }

    private View colorSelectorView() {
        HorizontalScrollView scrollView = new HorizontalScrollView(getContext());
        scrollView.setClipToPadding(false);
        scrollView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scrollView.setHorizontalScrollBarEnabled(false);
        
        colorsLayout = new LinearLayout(getContext());
        colorsLayout.setOrientation(LinearLayout.HORIZONTAL);
        colorsLayout.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(8), AndroidUtilities.dp(16), AndroidUtilities.dp(8));
        
        int[] colors = {0, 0xFFE53935, 0xFF1E88E5, 0xFFFFB300, 0xFF43A047, 0xFF8E24AA};
        
        ColorCircle customCircle = new ColorCircle(getContext(), Settings.getDeletedMarkCustomColor(), true, false);
        colorsLayout.addView(customCircle, LayoutHelper.createLinear(48, 48, 0, 0, 4, 0));
        customCircle.setOnClickListener(v -> {
            int currentCustom = Settings.getDeletedMarkCustomColor();
            if (currentCustom == 0 || Settings.getDeletedMarkColor() == currentCustom) {
                showColorPickerDialog(Settings.getDeletedMarkColor(), () -> {
                    customCircle.color = Settings.getDeletedMarkCustomColor();
                    updateColorsSelection();
                });
            } else {
                Settings.setDeletedMarkColor(currentCustom);
                if (previewCell != null && previewCell.getMessageObject() != null) {
                    previewCell.getMessageObject().forceUpdate = true;
                    previewCell.setMessageObject(previewCell.getMessageObject(), null, false, false, false);
                }
                updateColorsSelection();
            }
        });
        
        for (int c : colors) {
            boolean isDefault = (c == 0);
            ColorCircle circle = new ColorCircle(getContext(), c, false, isDefault);
            colorsLayout.addView(circle, LayoutHelper.createLinear(48, 48, 0, 0, 4, 0));
            circle.setOnClickListener(v -> {
                Settings.setDeletedMarkColor(c);
                if (previewCell != null && previewCell.getMessageObject() != null) {
                    previewCell.getMessageObject().forceUpdate = true;
                    previewCell.setMessageObject(previewCell.getMessageObject(), null, false, false, false);
                }
                updateColorsSelection();
            });
        }
        
        scrollView.addView(colorsLayout, LayoutHelper.createScroll(-2, -2, 17));
        updateColorsSelection();
        return scrollView;
    }

    private FrameLayout customMarkView() {
        FrameLayout frameLayout = new FrameLayout(getContext());
        EditTextSettingsCell customPrefix = new EditTextSettingsCell(getContext());
        customPrefix.setTextAndHint(Settings.getCustomPrefix(), Localization.LEAVE_BLANK_FOR_RECYCLE, false);
        customPrefix.getTextView().setPadding(
                customPrefix.getTextView().getPaddingLeft(),
                customPrefix.getTextView().getPaddingTop(),
                AndroidUtilities.dp(56),
                customPrefix.getTextView().getPaddingBottom()
        );
        customPrefix.getTextView().addTextChangedListener(new TextWatcher() { 
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() > 0) {
                    Settings.setDeletedMarkEmojiId(0L);
                    bindDeletedMarkEmojiButton(deletedMarkEmojiButton);
                }
                Settings.setCustomPrefix(s.toString());
                MeasureTime.notifyMarkChanged(Settings.getCustomPrefix());
                refreshPreview();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
        frameLayout.addView(customPrefix);

        ImageView emojiButton = new ImageView(getContext());
        emojiButton.setContentDescription(Localization.DELETED_MARK_EMOJI);
        emojiButton.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        emojiButton.setPadding(AndroidUtilities.dp(10), AndroidUtilities.dp(10), AndroidUtilities.dp(10), AndroidUtilities.dp(10));
        emojiButton.setBackground(Theme.createSelectorDrawable(Theme.getColor(Theme.key_listSelector), 1));
        emojiButton.setOnClickListener(view -> {
            if (deletedMarkEmojiReset) {
                deletedMarkEmojiReset = false;
                return;
            }
            showDeletedMarkEmojiPicker(view);
        });
        emojiButton.setOnTouchListener((view, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                deletedMarkEmojiReset = false;
                deletedMarkEmojiResetRunnable = () -> {
                    if (view.isPressed()) {
                        deletedMarkEmojiReset = true;
                        resetDeletedMarkEmoji();
                    }
                };
                view.postDelayed(deletedMarkEmojiResetRunnable, EMOJI_RESET_HOLD_DELAY_MS);
            } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                if (deletedMarkEmojiResetRunnable != null) {
                    view.removeCallbacks(deletedMarkEmojiResetRunnable);
                    deletedMarkEmojiResetRunnable = null;
                }
            }
            return false;
        });
        bindDeletedMarkEmojiButton(emojiButton);
        frameLayout.addView(emojiButton, LayoutHelper.createFrame(48, 48, Gravity.RIGHT | Gravity.CENTER_VERTICAL));
        return frameLayout;
    }

    private void bindDeletedMarkEmojiButton(ImageView button) {
        if (button == null) {
            return;
        }
        if (deletedMarkEmojiButtonDrawable != null && deletedMarkEmojiButton != null) {
            deletedMarkEmojiButtonDrawable.removeView(deletedMarkEmojiButton);
        }
        deletedMarkEmojiButton = button;
        deletedMarkEmojiButtonDrawable = null;

        long emojiId = Settings.getDeletedMarkEmojiId();
        if (emojiId == 0L) {
            button.setImageResource(Res.drawable("input_smile", org.telegram.messenger.R.drawable.input_smile));
            button.setColorFilter(new PorterDuffColorFilter(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText), PorterDuff.Mode.SRC_IN));
            return;
        }
        try {
            AnimatedEmojiDrawable drawable = AnimatedEmojiDrawable.make(UserConfig.selectedAccount, EMOJI_BUTTON_CACHE_TYPE, emojiId);
            button.clearColorFilter();
            button.setImageDrawable(drawable);
            drawable.addView(button);
            deletedMarkEmojiButtonDrawable = drawable;
        } catch (Throwable ignored) {
            button.setImageResource(Res.drawable("input_smile", org.telegram.messenger.R.drawable.input_smile));
            button.setColorFilter(new PorterDuffColorFilter(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText), PorterDuff.Mode.SRC_IN));
        }
    }

    private void resetDeletedMarkEmoji() {
        Settings.setDeletedMarkEmojiId(0L);
        bindDeletedMarkEmojiButton(deletedMarkEmojiButton);
        refreshPreview();
    }

    private void showDeletedMarkEmojiPicker(View anchor) {
        final SelectAnimatedEmojiDialog.SelectAnimatedEmojiDialogWindow[] popup = new SelectAnimatedEmojiDialog.SelectAnimatedEmojiDialogWindow[1];
        SelectAnimatedEmojiDialog picker = new SelectAnimatedEmojiDialog(this, getContext(), true, null, EMOJI_PICKER_TYPE_STATUS, getResourceProvider()) {
            @Override
            public void onEmojiSelected(View view, Long documentId, TLRPC.Document document, TL_stars.TL_starGiftUnique gift, Integer until) {
                if (gift != null) {
                    return;
                }
                Settings.setDeletedMarkEmojiId(documentId == null ? 0L : documentId.longValue());
                Settings.setCustomPrefix("");
                MeasureTime.notifyMarkChanged("");
                refreshPreview();
                listView.adapter.update(true);
                if (popup[0] != null) {
                    popup[0].dismiss();
                }
            }
        };
        long emojiId = Settings.getDeletedMarkEmojiId();
        picker.setSelected(emojiId == 0L ? null : Long.valueOf(emojiId));
        picker.setLongPressEnabled(false);
        popup[0] = new SelectAnimatedEmojiDialog.SelectAnimatedEmojiDialogWindow(picker, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT) {
        };
        popup[0].showAsDropDown(anchor);
        popup[0].dimBehind();
    }

    private FrameLayout previewView() {
        FrameLayout frameLayout = new FrameLayout(getContext());
        
        ChatMessageCell chatMessageCell = new ChatMessageCell(getContext(), UserConfig.selectedAccount);
        
        TLRPC.TL_message replyMsg = new TLRPC.TL_message();
        replyMsg.message = "STGRAM kullanıyor musun?";
        replyMsg.out = true;
        replyMsg.id = 2;
        TLRPC.TL_peerUser replyFromUser = new TLRPC.TL_peerUser();
        replyFromUser.user_id = UserConfig.getInstance(UserConfig.selectedAccount).getClientUserId();
        replyMsg.from_id = replyFromUser;
        MessageObject replyMessageObject = new MessageObject(UserConfig.selectedAccount, replyMsg, true, false);
        
        TLRPC.TL_message msg = new TLRPC.TL_message();
        msg.message = "Evet, tüm özellikler sorunsuz çalışıyor!";
        msg.date = (int) (System.currentTimeMillis() / 1000);
        msg.dialog_id = -999999999L;
        msg.flags = 259 | 8;
        
        TLRPC.TL_peerUser fromUser = new TLRPC.TL_peerUser();
        fromUser.user_id = 123456789L;
        msg.from_id = fromUser;
        
        msg.id = 1;
        msg.media = new TLRPC.TL_messageMediaEmpty();
        msg.out = false;
        
        TLRPC.TL_messageReplyHeader replyHeader = new TLRPC.TL_messageReplyHeader();
        replyHeader.reply_to_msg_id = 2;
        msg.reply_to = replyHeader;
        
        TLRPC.TL_peerUser peerUser = new TLRPC.TL_peerUser();
        peerUser.user_id = -999999999L;
        msg.peer_id = peerUser;
        
        MessageObject messageObject = new MessageObject(UserConfig.selectedAccount, msg, true, false);
        messageObject.deleted = true;
        messageObject.eventId = 1;
        messageObject.customName = "STGRAM";
        messageObject.customReplyName = "Onami";
        messageObject.replyMessageObject = replyMessageObject;
        messageObject.resetLayout();
        
        chatMessageCell.isChat = true;
        chatMessageCell.setFullyDraw(true);
        chatMessageCell.setMessageObject(messageObject, null, false, false, false);
        
        frameLayout.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        frameLayout.setPadding(0, AndroidUtilities.dp(8), 0, AndroidUtilities.dp(8));
        frameLayout.addView(chatMessageCell, LayoutHelper.createFrame(-1, -2));
        
        Drawable wallpaper = Theme.getCachedWallpaperNonBlocking();
        if (wallpaper != null) {
            frameLayout.setBackground(wallpaper);
        } else {
            frameLayout.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        }
        
        previewCell = chatMessageCell;
        return frameLayout;
    }

    private View alphaSliderView() {
        AltSeekbar slider = new AltSeekbar(getContext(), new AltSeekbar.OnDrag() {
            @Override
            public void run(float value) {
                float alpha = value / 100f;
                Settings.setTransparentDeletedMessagesAlpha(alpha);
                if (previewCell != null) {
                    if (Settings.getTransparentDeletedMessages()) {
                        previewCell.setAlpha(alpha);
                    }
                }
            }
        }, 0, 100, Localization.ENABLE_ALPHA, "0%", "100%");
        slider.setProgress(Settings.getTransparentDeletedMessagesAlpha() * 100f);
        return slider;
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        UItem previewItem = UItem.asCustom(CustomizationIds.TRANSPARENT_DELETED_MESSAGES_PREVIEW_ID.getId(), previewView());
        previewItem.intValue = android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
        previewItem.transparent = true;
        items.add(previewItem);
        
        items.add(UItem.asHeader(Localization.CUSTOM_PREFIX));
        items.add(UItemUtils.setLinkAlias(UItem.asCustom(CustomizationIds.CUSTOM_DELETED_MARK_ID.getId(), customMarkView()), "reExteraCustomDeletedMark", this));
        items.add(UItemUtils.asShadow());
        
        items.add(UItem.asHeader(Localization.DELETED_MARK_COLOR));
        items.add(UItem.asCustom(CustomizationIds.DELETED_MARK_COLOR_ID.getId(), colorSelectorView()));
        items.add(UItemUtils.asShadow());

        items.add(UItemUtils.setLinkAlias(UItem.asCheck(CustomizationIds.DISABLE_COLORED_REPLIES_ID.getId(), Localization.DISABLE_COLORED_REPLIES).setChecked(Settings.getDisableColoredReplies()), "reExteraDisableColoredReplies", this));

        items.add(UItemUtils.setLinkAlias(UItem.asCheck(CustomizationIds.TRANSPARENT_DELETED_MESSAGES_ID.getId(), Localization.ENABLE_ALPHA).setChecked(Settings.getTransparentDeletedMessages()), "reExteraTransparentDeletedMessages", this));
        
        if (Settings.getTransparentDeletedMessages()) {
            items.add(UItem.asCustom(CustomizationIds.TRANSPARENT_DELETED_MESSAGES_SLIDER_ID.getId(), alphaSliderView()));
        }
        
        items.add(UItemUtils.asShadow());
        items.add(UItem.asHeader(Localization.STGRAM_CUSTOMIZATION));
        if (getParentActivity() != null) {
            items.add(UItem.asCustom(CustomizationIds.CARD_PALETTE_ID.getId(), ni.shikatu.re_extera.ui.StgramDrawables.createPaletteSelectorCard(
                    getParentActivity(),
                    Settings.getCardThemePreset(),
                    () -> {
                        if (listView != null && listView.adapter != null) {
                            listView.adapter.update(true);
                        }
                    }
            )).setTransparent(true));
        }
        items.add(UItem.asCheck(CustomizationIds.HD_PHOTO_DEFAULT_ID.getId(), "Fotoğrafları varsayılan HD (Yüksek Kalite) gönder").setChecked(org.telegram.messenger.SharedConfig.photoHighQualityDefault));
        items.add(UItem.asCheck(CustomizationIds.SHOW_GHOST_IN_TITLE_ID.getId(), Localization.SHOW_GHOST_IN_TITLE).setChecked(Settings.getShowGhostInTitle()));
        items.add(UItem.asCheck(CustomizationIds.BLOCK_SCREENSHOT_NOTICE_ID.getId(), Localization.BLOCK_SCREENSHOT_NOTICE).setChecked(Settings.getBlockScreenshotNotice()));
        items.add(UItem.asCheck(CustomizationIds.SHOW_MESSAGE_DETAILS_MENU_ID.getId(), Localization.SHOW_MESSAGE_DETAILS_MENU).setChecked(Settings.getShowMessageDetailsInMenu()));
        items.add(UItem.asCheck(CustomizationIds.TRACK_CHAT_VISITS_ID.getId(), Localization.TRACK_CHAT_VISITS).setChecked(Settings.getTrackChatVisits()));
        items.add(UItem.asCheck(CustomizationIds.TRACK_MENTIONS_ID.getId(), Localization.TRACK_MENTIONS).setChecked(Settings.getTrackMentions()));
        items.add(UItem.asCheck(CustomizationIds.TRACK_CHAT_STATS_ID.getId(), Localization.TRACK_CHAT_STATS).setChecked(Settings.getTrackChatStats()));
        items.add(UItemUtils.asShadow());

        items.add(UItem.asHeader("Kar, 8 Mevsim Hava ve Vektör Parçacık Animasyonları"));
        items.add(UItem.asButton(CustomizationIds.OPEN_SEASON_STUDIO_ID.getId(), org.telegram.messenger.R.drawable.msg_fave,
                "8 Mevsim Sahnesi ve Canlı Arkadaş Stüdyosu",
                ni.shikatu.re_extera.ui.SeasonWeatherEngine.SEASON_NAMES[Settings.getSceneSeason()]));
        items.add(UItem.asCheck(CustomizationIds.SNOW_ENABLED_ID.getId(), "Kar ve kış animasyonları").setChecked(Settings.getSnowEffectEnabled()));
        if (Settings.getSnowEffectEnabled()) {
            int mode = Settings.getSnowMode();
            String modeLabel = mode == 1 ? "Yoğun Yağış" : (mode == 2 ? "Havai Fişek" : "Normal Kar Yağışı");
            int shape = Settings.getSnowShape();
            String[] shapeLabels = {"Kar Kristali (6 Köşeli)", "Beş Köşeli Yıldız", "Elmas Parıltı", "Vektör Kalp"};
            String shapeLabel = shapeLabels[Math.max(0, Math.min(3, shape))];
            if (getParentActivity() != null) {
                items.add(UItem.asCustom(CustomizationIds.SNOW_PREVIEW_ID.getId(), ni.shikatu.re_extera.ui.StgramDrawables.createParticlePreviewCard(getParentActivity(), shape, shapeLabel)).setTransparent(true));
            }
            items.add(UItem.asButton(CustomizationIds.SNOW_MODE_ID.getId(), "Animasyon Modu", modeLabel));
            items.add(UItem.asButton(CustomizationIds.SNOW_SHAPE_ID.getId(), "Çizim Parçacık Şekli", shapeLabel));
            int spd = Settings.getSnowSpeed();
            String spdLabel = spd == 0 ? "Yavaş" : (spd == 2 ? "Hızlı" : "Normal");
            int den = Settings.getSnowDensity();
            String denLabel = den == 0 ? "Hafif" : (den == 2 ? "Yoğun" : "Dengeli");
            items.add(UItem.asButton(CustomizationIds.SNOW_SPEED_ID.getId(), "Parçacık Hızı", spdLabel));
            items.add(UItem.asButton(CustomizationIds.SNOW_DENSITY_ID.getId(), "Parçacık Yoğunluğu", denLabel));
            items.add(UItem.asCheck(CustomizationIds.SNOW_CHAT_BG_ID.getId(), "Sohbet arka planında yağış efekti").setChecked(Settings.getSnowInChatBg()));
            items.add(UItem.asCheck(CustomizationIds.SNOW_ACTION_BAR_ID.getId(), "Üst çubukta kar ve yılbaşı ikonu").setChecked(Settings.getSnowInActionBar()));
            items.add(UItem.asCheck(CustomizationIds.SNOW_WINTER_SCENE_ID.getId(), "Sohbette mesaj üstü kar ve canlı kardan adam").setChecked(Settings.getWinterChatSceneEnabled()));
            items.add(UItem.asCheck(CustomizationIds.SNOW_GYRO_ID.getId(), "Jiroskop ve kaydırma etkileşimli kar yönü").setChecked(Settings.getGyroSnowEnabled()));
        }
        items.add(UItem.asShadow("Tüm parçacıklar ham emoji değil, Android Canvas ile gerçek vektör geometrisi olarak çizilir; açık ve koyu temada net görünür."));
        
        if (previewCell != null) {
            if (Settings.getTransparentDeletedMessages()) {
                previewCell.setAlpha(Settings.getTransparentDeletedMessagesAlpha());
            } else {
                previewCell.setAlpha(1.0f);
            }
        }
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id <= 0 || item.id > CustomizationIds.values().length) {
            return;
        }
        CustomizationIds clicked = CustomizationIds.values()[item.id - 1];
        switch (clicked) {
            case DISABLE_COLORED_REPLIES_ID:
                Settings.setDisableColoredReplies(!Settings.getDisableColoredReplies());
                refreshCheckBox(item, position, Settings.getDisableColoredReplies(), true);
                if (previewCell != null) {
                    previewCell.invalidate();
                }
                break;
            case TRANSPARENT_DELETED_MESSAGES_ID:
                Settings.setTransparentDeletedMessages(!Settings.getTransparentDeletedMessages());
                refreshCheckBox(item, position, Settings.getTransparentDeletedMessages(), true);
                if (previewCell != null) {
                    if (Settings.getTransparentDeletedMessages()) {
                        previewCell.setAlpha(Settings.getTransparentDeletedMessagesAlpha());
                    } else {
                        previewCell.setAlpha(1.0f);
                    }
                }
                break;
            case SHOW_GHOST_IN_TITLE_ID:
                Settings.setShowGhostInTitle(!Settings.getShowGhostInTitle());
                refreshCheckBox(item, position, Settings.getShowGhostInTitle(), false);
                org.telegram.messenger.NotificationCenter.getInstance(currentAccount).postNotificationName(org.telegram.messenger.NotificationCenter.mainUserInfoChanged);
                break;
            case BLOCK_SCREENSHOT_NOTICE_ID:
                Settings.setBlockScreenshotNotice(!Settings.getBlockScreenshotNotice());
                refreshCheckBox(item, position, Settings.getBlockScreenshotNotice(), false);
                break;
            case SHOW_MESSAGE_DETAILS_MENU_ID:
                Settings.setShowMessageDetailsInMenu(!Settings.getShowMessageDetailsInMenu());
                refreshCheckBox(item, position, Settings.getShowMessageDetailsInMenu(), false);
                break;
            case TRACK_CHAT_VISITS_ID:
                Settings.setTrackChatVisits(!Settings.getTrackChatVisits());
                refreshCheckBox(item, position, Settings.getTrackChatVisits(), false);
                break;
            case TRACK_MENTIONS_ID:
                Settings.setTrackMentions(!Settings.getTrackMentions());
                refreshCheckBox(item, position, Settings.getTrackMentions(), false);
                break;
            case TRACK_CHAT_STATS_ID:
                Settings.setTrackChatStats(!Settings.getTrackChatStats());
                refreshCheckBox(item, position, Settings.getTrackChatStats(), false);
                break;
            case SNOW_ENABLED_ID:
                Settings.setSnowEffectEnabled(!Settings.getSnowEffectEnabled());
                if (listView != null && listView.adapter != null) listView.adapter.update(true);
                break;
            case SNOW_MODE_ID: {
                final CharSequence[] modes = {"Normal Kar Yağışı", "Yoğun Yağış", "Havai Fişek"};
                final int[] icons = {org.telegram.messenger.R.drawable.msg_theme, org.telegram.messenger.R.drawable.msg_theme, org.telegram.messenger.R.drawable.msg_fave};
                org.telegram.ui.ActionBar.BottomSheet.Builder b = new org.telegram.ui.ActionBar.BottomSheet.Builder(getParentActivity(), false, getResourceProvider());
                b.setTitle("Animasyon Modu", true);
                b.setItems(modes, icons, (d, which) -> {
                    Settings.setSnowMode(which);
                    if (listView != null && listView.adapter != null) listView.adapter.update(true);
                });
                showDialog(b.create());
                break;
            }
            case SNOW_SHAPE_ID: {
                final CharSequence[] shapes = {"Kar Kristali (6 Köşeli)", "Beş Köşeli Yıldız", "Elmas Parıltı", "Vektör Kalp"};
                final int[] icons = {org.telegram.messenger.R.drawable.msg_theme, org.telegram.messenger.R.drawable.msg_fave, org.telegram.messenger.R.drawable.msg_fave, org.telegram.messenger.R.drawable.msg_fave};
                org.telegram.ui.ActionBar.BottomSheet.Builder b = new org.telegram.ui.ActionBar.BottomSheet.Builder(getParentActivity(), false, getResourceProvider());
                b.setTitle("Çizim Parçacık Şekli", true);
                b.setItems(shapes, icons, (d, which) -> {
                    Settings.setSnowShape(which);
                    if (listView != null && listView.adapter != null) listView.adapter.update(true);
                });
                showDialog(b.create());
                break;
            }
            case SNOW_SPEED_ID: {
                final CharSequence[] speeds = {"Yavaş (Rahatlatıcı · 0.65x)", "Normal (Dengeli · 1.0x)", "Hızlı (Canlı · 1.45x)"};
                final int[] icons = {org.telegram.messenger.R.drawable.msg_recent, org.telegram.messenger.R.drawable.msg_recent, org.telegram.messenger.R.drawable.msg_recent};
                org.telegram.ui.ActionBar.BottomSheet.Builder b = new org.telegram.ui.ActionBar.BottomSheet.Builder(getParentActivity(), false, getResourceProvider());
                b.setTitle("Parçacık Hızı", true);
                b.setItems(speeds, icons, (d, which) -> {
                    Settings.setSnowSpeed(which);
                    if (listView != null && listView.adapter != null) listView.adapter.update(true);
                });
                showDialog(b.create());
                break;
            }
            case SNOW_DENSITY_ID: {
                final CharSequence[] densities = {"Hafif (Minimal · %42)", "Dengeli (Standart · %72)", "Yoğun (Dolu · %100)"};
                final int[] icons = {org.telegram.messenger.R.drawable.msg_stats, org.telegram.messenger.R.drawable.msg_stats, org.telegram.messenger.R.drawable.msg_stats};
                org.telegram.ui.ActionBar.BottomSheet.Builder b = new org.telegram.ui.ActionBar.BottomSheet.Builder(getParentActivity(), false, getResourceProvider());
                b.setTitle("Parçacık Yoğunluğu", true);
                b.setItems(densities, icons, (d, which) -> {
                    Settings.setSnowDensity(which);
                    if (listView != null && listView.adapter != null) listView.adapter.update(true);
                });
                showDialog(b.create());
                break;
            }
            case SNOW_CHAT_BG_ID:
                Settings.setSnowInChatBg(!Settings.getSnowInChatBg());
                refreshCheckBox(item, position, Settings.getSnowInChatBg(), false);
                break;
            case SNOW_ACTION_BAR_ID:
                Settings.setSnowInActionBar(!Settings.getSnowInActionBar());
                refreshCheckBox(item, position, Settings.getSnowInActionBar(), false);
                break;
            case SNOW_WINTER_SCENE_ID:
                Settings.setWinterChatSceneEnabled(!Settings.getWinterChatSceneEnabled());
                refreshCheckBox(item, position, Settings.getWinterChatSceneEnabled(), false);
                break;
            case SNOW_GYRO_ID:
                Settings.setGyroSnowEnabled(!Settings.getGyroSnowEnabled());
                refreshCheckBox(item, position, Settings.getGyroSnowEnabled(), false);
                break;
            case HD_PHOTO_DEFAULT_ID:
                boolean nextHd = !org.telegram.messenger.SharedConfig.photoHighQualityDefault;
                org.telegram.messenger.SharedConfig.photoHighQualityDefault = nextHd;
                org.telegram.messenger.MessagesController.getGlobalMainSettings().edit().putBoolean("photoHighQualityDefault", nextHd).apply();
                refreshCheckBox(item, position, nextHd, false);
                break;
            case OPEN_SEASON_STUDIO_ID:
                presentFragment(new ni.shikatu.re_extera.ui.CompanionStudioFragment());
                break;
        }
    }

    @Override
    public void onFragmentDestroy() {
        if (deletedMarkEmojiButton != null && deletedMarkEmojiResetRunnable != null) {
            deletedMarkEmojiButton.removeCallbacks(deletedMarkEmojiResetRunnable);
        }
        deletedMarkEmojiResetRunnable = null;
        if (deletedMarkEmojiButtonDrawable != null && deletedMarkEmojiButton != null) {
            deletedMarkEmojiButtonDrawable.removeView(deletedMarkEmojiButton);
        }
        deletedMarkEmojiButton = null;
        deletedMarkEmojiButtonDrawable = null;
        if (fragmentView != null) {
            fragmentView.clearFocus();
            AndroidUtilities.hideKeyboard(fragmentView);
        }
        super.onFragmentDestroy();
    }
}
