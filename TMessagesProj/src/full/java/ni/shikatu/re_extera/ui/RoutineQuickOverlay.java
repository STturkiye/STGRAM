package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.utils.SafeModeGuard;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.LayoutHelper;

/**
 * Lightweight, draggable in-app floating Routine Quick-Jump Capsule (13.2.2.44).
 *  - Default OFF; requires zero SYSTEM_ALERT_WINDOW permission.
 *  - Shows the next due user routine with 1-tap Open / Mark Done / Hide buttons.
 *  - Strictly human-initiated: never simulates taps or bypasses protections.
 */
public final class RoutineQuickOverlay extends LinearLayout {
    private static final String TAG_CAPSULE = "stgram_routine_quick_capsule";

    private final ChatActivity chatActivity;
    private final TextView titleTv;
    private final TextView openBtn;
    private final TextView doneBtn;
    private RoutineHubFragment.DueTaskRef currentDue;

    private float downRawX, downRawY, startTransX, startTransY;
    private boolean dragging = false;

    public static void attach(ChatActivity chat) {
        if (chat == null || SafeModeGuard.isSafeModeActive() || !Settings.getRoutineOverlayEnabled()) return;
        View root = chat.getFragmentView();
        if (!(root instanceof ViewGroup)) return;
        ViewGroup container = (ViewGroup) root;
        if (container.findViewWithTag(TAG_CAPSULE) != null) return;
        Context ctx = chat.getParentActivity() != null ? chat.getParentActivity() : container.getContext();
        if (ctx == null) return;
        if (RoutineHubFragment.findNextDueTask(chat.getCurrentAccount()) == null) return;

        RoutineQuickOverlay capsule = new RoutineQuickOverlay(ctx, chat);
        capsule.setTag(TAG_CAPSULE);
        FrameLayout.LayoutParams lp = LayoutHelper.createFrame(
                LayoutHelper.WRAP_CONTENT,
                LayoutHelper.WRAP_CONTENT,
                Gravity.TOP | Gravity.END,
                12, 86, 12, 0
        );
        container.addView(capsule, lp);
    }

    private RoutineQuickOverlay(Context ctx, final ChatActivity chat) {
        super(ctx);
        this.chatActivity = chat;
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setPadding(AndroidUtilities.dp(10), AndroidUtilities.dp(6), AndroidUtilities.dp(8), AndroidUtilities.dp(6));
        setElevation(AndroidUtilities.dp(6));

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(20));
        bg.setColor(Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhite), 0.96f));
        bg.setStroke(Math.max(1, AndroidUtilities.dp(1)), Theme.getColor(Theme.key_featuredStickers_addButton));
        setBackground(bg);

        titleTv = new TextView(ctx);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
        titleTv.setTypeface(AndroidUtilities.bold());
        titleTv.setSingleLine(true);
        titleTv.setMaxWidth(AndroidUtilities.dp(132));
        titleTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        addView(titleTv, LayoutHelper.createLinear(-2, -2, 0, 0, 0, 8, 0));

        openBtn = makePill(ctx, "Aç", true);
        openBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (currentDue != null) {
                    RoutineHubFragment.openRoutineTarget(chatActivity, currentDue.item, currentDue.accountIndex);
                }
            }
        });
        addView(openBtn, LayoutHelper.createLinear(-2, -2, 0, 0, 0, 5, 0));

        doneBtn = makePill(ctx, "Tamam", false);
        doneBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (currentDue != null) {
                    RoutineHubFragment.markRoutineDone(currentDue.item.id, currentDue.accountIndex, true);
                    try { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); } catch (Throwable ignored) {}
                    refreshState();
                }
            }
        });
        addView(doneBtn, LayoutHelper.createLinear(-2, -2, 0, 0, 0, 4, 0));

        TextView closeBtn = makePill(ctx, "Gizle", false);
        closeBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                setVisibility(GONE);
            }
        });
        addView(closeBtn, LayoutHelper.createLinear(-2, -2));

        // Drag anywhere smoothly by grabbing the title area
        titleTv.setOnTouchListener(new OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                int act = event.getActionMasked();
                if (act == MotionEvent.ACTION_DOWN) {
                    downRawX = event.getRawX();
                    downRawY = event.getRawY();
                    startTransX = getTranslationX();
                    startTransY = getTranslationY();
                    dragging = false;
                    return true;
                } else if (act == MotionEvent.ACTION_MOVE) {
                    float dx = event.getRawX() - downRawX;
                    float dy = event.getRawY() - downRawY;
                    if (!dragging && Math.hypot(dx, dy) > AndroidUtilities.dp(6)) dragging = true;
                    if (dragging) {
                        setTranslationX(startTransX + dx);
                        setTranslationY(startTransY + dy);
                    }
                    return true;
                } else if (act == MotionEvent.ACTION_UP && !dragging) {
                    chatActivity.presentFragment(new RoutineHubFragment());
                    return true;
                }
                return false;
            }
        });

        refreshState();
    }

    private TextView makePill(Context ctx, String text, boolean accent) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f);
        tv.setTypeface(AndroidUtilities.bold());
        tv.setPadding(AndroidUtilities.dp(8), AndroidUtilities.dp(4), AndroidUtilities.dp(8), AndroidUtilities.dp(4));
        GradientDrawable p = new GradientDrawable();
        p.setCornerRadius(AndroidUtilities.dp(12));
        if (accent) {
            p.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
            tv.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
        } else {
            p.setColor(Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText), 0.14f));
            tv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        }
        tv.setBackground(p);
        return tv;
    }

    private void refreshState() {
        currentDue = RoutineHubFragment.findNextDueTask(chatActivity.getCurrentAccount());
        if (currentDue == null) {
            setVisibility(GONE);
            return;
        }
        setVisibility(VISIBLE);
        boolean otherAcc = currentDue.accountIndex != chatActivity.getCurrentAccount();
        titleTv.setText(currentDue.item.title + " (" + currentDue.totalDue + ")");
        openBtn.setText(otherAcc ? "Hesaba Geç" : "Aç");
    }
}
