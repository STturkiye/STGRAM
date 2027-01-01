package ni.shikatu.re_extera.ui;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Locale;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.LaunchActivity;

/**
 * Manual, User-Controlled Floating Routine Guide Capsule over Mini Apps (13.2.2.46).
 *  - Uses existing SYSTEM_ALERT_WINDOW permission strictly to show a visual checklist card.
 *  - ZERO AccessibilityService, ZERO touch recording, ZERO auto-clicking or anti-bot bypass.
 *  - Lets the user view steps, run a manual timer, check items off, and jump to the next
 *    account/target while a Telegram Mini App is open in front.
 */
public final class RoutineOverlayService extends Service {
    public static final String ACTION_START = "testgram.action.ROUTINE_OVERLAY_START";
    public static final String ACTION_STOP = "testgram.action.ROUTINE_OVERLAY_STOP";
    public static final String ACTION_REFRESH = "testgram.action.ROUTINE_OVERLAY_REFRESH";

    private static volatile boolean running = false;

    private WindowManager windowManager;
    private WindowManager.LayoutParams params;
    private LinearLayout rootView;
    private LinearLayout collapsedPill;
    private LinearLayout expandedCard;
    private TextView pillText;
    private TextView cardTitle;
    private TextView cardMeta;
    private TextView timerText;
    private TextView timerBtn;
    private LinearLayout stepsContainer;
    private TextView openBtn;
    private TextView doneBtn;
    private TextView nextBtn;

    private boolean expanded = false;
    private boolean timerRunning = false;
    private int elapsedSeconds = 0;
    private int activeRoutineIdx = 0;
    private final ArrayList<Boolean> stepChecked = new ArrayList<>();
    private String lastRoutineId = "";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable timerTick = new Runnable() {
        @Override
        public void run() {
            if (!running || !timerRunning) return;
            elapsedSeconds++;
            updateTimerLabel();
            handler.postDelayed(this, 1000L);
        }
    };

    private float downRawX, downRawY;
    private int startParamX, startParamY;
    private boolean dragging = false;

    public static boolean isRunning() {
        return running;
    }

    public static boolean canDrawOverlays(Context ctx) {
        if (ctx == null) return false;
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true;
        try {
            return Settings.canDrawOverlays(ctx);
        } catch (Throwable t) {
            return false;
        }
    }

    public static void startOverlay(Context ctx) {
        if (ctx == null || !canDrawOverlays(ctx)) return;
        try {
            Intent intent = new Intent(ctx, RoutineOverlayService.class);
            intent.setAction(ACTION_START);
            ctx.startService(intent);
        } catch (Throwable ignored) {}
    }

    public static void stopOverlay(Context ctx) {
        if (ctx == null) return;
        try {
            Intent intent = new Intent(ctx, RoutineOverlayService.class);
            intent.setAction(ACTION_STOP);
            ctx.startService(intent);
        } catch (Throwable ignored) {}
    }

    public static void refreshIfRunning(Context ctx) {
        if (ctx == null || !running) return;
        try {
            Intent intent = new Intent(ctx, RoutineOverlayService.class);
            intent.setAction(ACTION_REFRESH);
            ctx.startService(intent);
        } catch (Throwable ignored) {}
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : ACTION_START;
        if (ACTION_STOP.equals(action)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!canDrawOverlays(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (rootView == null) {
            createOverlayView();
        }
        running = true;
        refreshContent();
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        timerRunning = false;
        handler.removeCallbacks(timerTick);
        if (windowManager != null && rootView != null) {
            try {
                windowManager.removeView(rootView);
            } catch (Throwable ignored) {}
        }
        rootView = null;
        super.onDestroy();
    }

    private int safeThemeColor(int key, int fallback) {
        try {
            return Theme.getColor(key);
        } catch (Throwable t) {
            return fallback;
        }
    }

    private void createOverlayView() {
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
        );
        params.gravity = Gravity.TOP | Gravity.END;
        params.x = AndroidUtilities.dp(10);
        params.y = AndroidUtilities.dp(120);

        final int bgCol = safeThemeColor(Theme.key_windowBackgroundWhite, 0xFF1F2937);
        final int textCol = safeThemeColor(Theme.key_windowBackgroundWhiteBlackText, Color.WHITE);
        final int subCol = safeThemeColor(Theme.key_windowBackgroundWhiteGrayText, 0xFF9CA3AF);
        final int accentCol = safeThemeColor(Theme.key_featuredStickers_addButton, 0xFF3B82F6);
        final int accentText = safeThemeColor(Theme.key_featuredStickers_buttonText, Color.WHITE);
        final int dividerCol = safeThemeColor(Theme.key_divider, 0x44FFFFFF);

        rootView = new LinearLayout(this);
        rootView.setOrientation(LinearLayout.VERTICAL);

        // 1) Compact collapsed pill (drag anywhere, tap to expand)
        collapsedPill = new LinearLayout(this);
        collapsedPill.setOrientation(LinearLayout.HORIZONTAL);
        collapsedPill.setGravity(Gravity.CENTER_VERTICAL);
        collapsedPill.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(8), AndroidUtilities.dp(12), AndroidUtilities.dp(8));
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setCornerRadius(AndroidUtilities.dp(20));
        pillBg.setColor(Theme.multAlpha(bgCol, 0.96f));
        pillBg.setStroke(Math.max(1, AndroidUtilities.dp(1.2f)), accentCol);
        collapsedPill.setBackground(pillBg);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            collapsedPill.setElevation(AndroidUtilities.dp(6));
        }

        View dot = new View(this);
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(accentCol);
        dot.setBackground(dotBg);
        collapsedPill.addView(dot, LayoutHelper.createLinear(8, 8, 0, 0, 0, 6, 0));

        pillText = new TextView(this);
        pillText.setText("Rutinler");
        pillText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
        pillText.setTypeface(AndroidUtilities.bold());
        pillText.setTextColor(textCol);
        pillText.setSingleLine(true);
        collapsedPill.addView(pillText, LayoutHelper.createLinear(-2, -2));

        attachDragListener(collapsedPill, new Runnable() {
            @Override
            public void run() {
                setExpanded(true);
            }
        });
        rootView.addView(collapsedPill, LayoutHelper.createLinear(-2, -2));

        // 2) Expanded manual routine guide card
        expandedCard = new LinearLayout(this);
        expandedCard.setOrientation(LinearLayout.VERTICAL);
        expandedCard.setVisibility(View.GONE);
        expandedCard.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(10));
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setCornerRadius(AndroidUtilities.dp(16));
        cardBg.setColor(Theme.multAlpha(bgCol, 0.97f));
        cardBg.setStroke(Math.max(1, AndroidUtilities.dp(1.2f)), accentCol);
        expandedCard.setBackground(cardBg);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            expandedCard.setElevation(AndroidUtilities.dp(8));
        }

        // Drag handle + title bar
        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);

        cardTitle = new TextView(this);
        cardTitle.setText("Günlük Rutin");
        cardTitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        cardTitle.setTypeface(AndroidUtilities.bold());
        cardTitle.setTextColor(textCol);
        cardTitle.setSingleLine(true);
        cardTitle.setEllipsize(TextUtils.TruncateAt.END);
        headerRow.addView(cardTitle, LayoutHelper.createLinear(0, -2, 1f, 0, 0, 6, 0));

        TextView minBtn = makeActionChip("Küçült", dividerCol, textCol);
        minBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setExpanded(false);
            }
        });
        headerRow.addView(minBtn, LayoutHelper.createLinear(-2, -2, 0, 0, 0, 4, 0));

        TextView closeBtn = makeActionChip("Kapat", 0x33EF4444, 0xFFEF4444);
        closeBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopSelf();
            }
        });
        headerRow.addView(closeBtn, LayoutHelper.createLinear(-2, -2));

        attachDragListener(headerRow, null);
        expandedCard.addView(headerRow, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 4));

        cardMeta = new TextView(this);
        cardMeta.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f);
        cardMeta.setTextColor(subCol);
        cardMeta.setSingleLine(true);
        cardMeta.setEllipsize(TextUtils.TruncateAt.END);
        expandedCard.addView(cardMeta, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 6));

        // Manual stopwatch / timer bar
        LinearLayout timerRow = new LinearLayout(this);
        timerRow.setOrientation(LinearLayout.HORIZONTAL);
        timerRow.setGravity(Gravity.CENTER_VERTICAL);
        timerRow.setPadding(AndroidUtilities.dp(8), AndroidUtilities.dp(5), AndroidUtilities.dp(8), AndroidUtilities.dp(5));
        GradientDrawable tbg = new GradientDrawable();
        tbg.setCornerRadius(AndroidUtilities.dp(10));
        tbg.setColor(Theme.multAlpha(subCol, 0.12f));
        timerRow.setBackground(tbg);

        timerText = new TextView(this);
        timerText.setText("Sayaç: 00:00");
        timerText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
        timerText.setTypeface(AndroidUtilities.bold());
        timerText.setTextColor(textCol);
        timerRow.addView(timerText, LayoutHelper.createLinear(0, -2, 1f));

        timerBtn = makeActionChip("Başlat", accentCol, accentText);
        timerBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleTimer();
            }
        });
        timerRow.addView(timerBtn, LayoutHelper.createLinear(-2, -2, 0, 0, 0, 4, 0));

        TextView resetTimerBtn = makeActionChip("Sıfırla", dividerCol, textCol);
        resetTimerBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                elapsedSeconds = 0;
                updateTimerLabel();
            }
        });
        timerRow.addView(resetTimerBtn, LayoutHelper.createLinear(-2, -2));
        expandedCard.addView(timerRow, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 6));

        // Manual step checklist (scrollable, capped height so Mini App stays usable)
        ScrollView stepsScroll = new ScrollView(this);
        stepsContainer = new LinearLayout(this);
        stepsContainer.setOrientation(LinearLayout.VERTICAL);
        stepsScroll.addView(stepsContainer, LayoutHelper.createFrame(-1, -2));
        expandedCard.addView(stepsScroll, LayoutHelper.createLinear(250, -2, 0, 0, 0, 0, 8));

        // Bottom manual control buttons
        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);

        openBtn = makeActionChip("Hedefi Aç", accentCol, accentText);
        openBtn.setGravity(Gravity.CENTER);
        openBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openCurrentTarget();
            }
        });
        btnRow.addView(openBtn, LayoutHelper.createLinear(0, -2, 1f, 0, 0, 3, 0));

        doneBtn = makeActionChip("Tamam", dividerCol, textCol);
        doneBtn.setGravity(Gravity.CENTER);
        doneBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                markCurrentDone();
            }
        });
        btnRow.addView(doneBtn, LayoutHelper.createLinear(0, -2, 0.9f, 3, 0, 3, 0));

        nextBtn = makeActionChip("Sıradaki", dividerCol, textCol);
        nextBtn.setGravity(Gravity.CENTER);
        nextBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cycleNextRoutine();
            }
        });
        btnRow.addView(nextBtn, LayoutHelper.createLinear(0, -2, 0.9f, 3, 0, 0, 0));

        expandedCard.addView(btnRow, LayoutHelper.createLinear(-1, -2));
        rootView.addView(expandedCard, LayoutHelper.createLinear(274, -2));

        try {
            windowManager.addView(rootView, params);
        } catch (Throwable t) {
            stopSelf();
        }
    }

    private TextView makeActionChip(String label, int bgCol, int fgCol) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f);
        tv.setTypeface(AndroidUtilities.bold());
        tv.setTextColor(fgCol);
        tv.setSingleLine(true);
        tv.setPadding(AndroidUtilities.dp(8), AndroidUtilities.dp(5), AndroidUtilities.dp(8), AndroidUtilities.dp(5));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(10));
        bg.setColor(bgCol);
        tv.setBackground(bg);
        return tv;
    }

    private void attachDragListener(View handle, final Runnable onTap) {
        handle.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                int act = event.getActionMasked();
                if (act == MotionEvent.ACTION_DOWN) {
                    downRawX = event.getRawX();
                    downRawY = event.getRawY();
                    startParamX = params.x;
                    startParamY = params.y;
                    dragging = false;
                    return true;
                } else if (act == MotionEvent.ACTION_MOVE) {
                    float dx = event.getRawX() - downRawX;
                    float dy = event.getRawY() - downRawY;
                    if (!dragging && Math.hypot(dx, dy) > AndroidUtilities.dp(6)) {
                        dragging = true;
                    }
                    if (dragging && windowManager != null && rootView != null) {
                        // Gravity is TOP|END, so moving finger left increases params.x
                        params.x = Math.max(0, startParamX - Math.round(dx));
                        params.y = Math.max(AndroidUtilities.dp(24), startParamY + Math.round(dy));
                        try {
                            windowManager.updateViewLayout(rootView, params);
                        } catch (Throwable ignored) {}
                    }
                    return true;
                } else if (act == MotionEvent.ACTION_UP) {
                    if (!dragging && onTap != null) {
                        onTap.run();
                    }
                    return true;
                }
                return false;
            }
        });
    }

    private void setExpanded(boolean exp) {
        expanded = exp;
        if (collapsedPill != null) collapsedPill.setVisibility(exp ? View.GONE : View.VISIBLE);
        if (expandedCard != null) expandedCard.setVisibility(exp ? View.VISIBLE : View.GONE);
        if (exp) refreshContent();
        if (windowManager != null && rootView != null) {
            try {
                windowManager.updateViewLayout(rootView, params);
            } catch (Throwable ignored) {}
        }
    }

    private void toggleTimer() {
        timerRunning = !timerRunning;
        handler.removeCallbacks(timerTick);
        if (timerRunning) {
            handler.postDelayed(timerTick, 1000L);
        }
        updateTimerLabel();
    }

    private void updateTimerLabel() {
        if (timerText != null) {
            int m = elapsedSeconds / 60;
            int s = elapsedSeconds % 60;
            timerText.setText(String.format(Locale.US, "Sayaç: %02d:%02d", m, s));
        }
        if (timerBtn != null) {
            timerBtn.setText(timerRunning ? "Duraklat" : "Başlat");
        }
    }

    private RoutineHubFragment.RoutineItem getCurrentRoutine(ArrayList<RoutineHubFragment.RoutineItem> list) {
        if (list == null || list.isEmpty()) return null;
        if (activeRoutineIdx < 0 || activeRoutineIdx >= list.size()) activeRoutineIdx = 0;
        return list.get(activeRoutineIdx);
    }

    private void refreshContent() {
        ArrayList<RoutineHubFragment.RoutineItem> list = RoutineHubFragment.loadRoutines();
        int curAcc = UserConfig.selectedAccount;
        RoutineHubFragment.DueTaskRef due = RoutineHubFragment.findNextDueTask(curAcc);
        int pending = due != null ? due.totalDue : 0;

        if (pillText != null) {
            pillText.setText(pending > 0 ? ("Rutin: " + pending + " hazır") : "Rutinler: Tamam");
        }
        if (list.isEmpty()) {
            if (cardTitle != null) cardTitle.setText("Kayıtlı Rutin Yok");
            if (cardMeta != null) cardMeta.setText("TEStgram > Günlük Rutinler'den görev ekle");
            rebuildSteps(null);
            return;
        }
        RoutineHubFragment.RoutineItem item = getCurrentRoutine(list);
        if (item == null) return;
        int targetAcc = item.account == -1 ? curAcc : item.account;
        long rem = item.getRemainingMs(targetAcc, System.currentTimeMillis());

        if (cardTitle != null) cardTitle.setText(item.title);
        if (cardMeta != null) {
            cardMeta.setText(RoutineHubFragment.getAccountLabel(targetAcc)
                    + " · " + (rem <= 0 ? "HAZIR" : RoutineHubFragment.formatRemaining(rem))
                    + " (" + (activeRoutineIdx + 1) + "/" + list.size() + ")");
        }
        if (doneBtn != null) doneBtn.setText(rem <= 0 ? "Tamam" : "Geri Al");
        if (!item.id.equals(lastRoutineId)) {
            lastRoutineId = item.id;
            rebuildSteps(item);
        }
    }

    private void rebuildSteps(RoutineHubFragment.RoutineItem item) {
        if (stepsContainer == null) return;
        stepsContainer.removeAllViews();
        stepChecked.clear();

        final int textCol = safeThemeColor(Theme.key_windowBackgroundWhiteBlackText, Color.WHITE);
        final int subCol = safeThemeColor(Theme.key_windowBackgroundWhiteGrayText, 0xFF9CA3AF);
        final int accentCol = safeThemeColor(Theme.key_featuredStickers_addButton, 0xFF3B82F6);

        ArrayList<String> steps = new ArrayList<>();
        if (item != null) {
            if (item.steps != null && !item.steps.isEmpty()) {
                steps.addAll(item.steps);
            } else if (item.note != null && !item.note.trim().isEmpty()) {
                String[] parts = item.note.split("[\\n;]+");
                for (String p : parts) {
                    String s = p.trim();
                    if (!s.isEmpty()) steps.add(s);
                }
            }
        }
        if (steps.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Adım listesi boş. Düzenle ekranından özel adımlar ekleyebilirsin.");
            empty.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f);
            empty.setTextColor(subCol);
            empty.setPadding(AndroidUtilities.dp(4), AndroidUtilities.dp(4), AndroidUtilities.dp(4), AndroidUtilities.dp(4));
            stepsContainer.addView(empty);
            return;
        }

        int maxVisible = Math.min(steps.size(), 8);
        for (int i = 0; i < maxVisible; i++) {
            final int idx = i;
            stepChecked.add(false);
            final String label = steps.get(i);
            final TextView row = new TextView(this);
            row.setText("[ ]  " + label);
            row.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
            row.setTextColor(textCol);
            row.setPadding(AndroidUtilities.dp(6), AndroidUtilities.dp(5), AndroidUtilities.dp(6), AndroidUtilities.dp(5));
            GradientDrawable rbg = new GradientDrawable();
            rbg.setCornerRadius(AndroidUtilities.dp(8));
            rbg.setColor(Theme.multAlpha(subCol, 0.10f));
            row.setBackground(rbg);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    boolean next = !stepChecked.get(idx);
                    stepChecked.set(idx, next);
                    row.setText((next ? "[X]  " : "[ ]  ") + label);
                    row.setTextColor(next ? accentCol : textCol);
                    try { v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); } catch (Throwable ignored) {}
                }
            });
            stepsContainer.addView(row, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 3));
        }
    }

    private void openCurrentTarget() {
        ArrayList<RoutineHubFragment.RoutineItem> list = RoutineHubFragment.loadRoutines();
        RoutineHubFragment.RoutineItem item = getCurrentRoutine(list);
        if (item == null) return;
        int curAcc = UserConfig.selectedAccount;
        int targetAcc = item.account == -1 ? curAcc : item.account;
        if (LaunchActivity.instance != null) {
            org.telegram.ui.ActionBar.BaseFragment last = LaunchActivity.getLastFragment();
            if (last != null) {
                RoutineHubFragment.openRoutineTarget(last, item, targetAcc);
            }
        }
    }

    private void markCurrentDone() {
        ArrayList<RoutineHubFragment.RoutineItem> list = RoutineHubFragment.loadRoutines();
        RoutineHubFragment.RoutineItem item = getCurrentRoutine(list);
        if (item == null) return;
        int curAcc = UserConfig.selectedAccount;
        int targetAcc = item.account == -1 ? curAcc : item.account;
        boolean wasDue = item.getRemainingMs(targetAcc, System.currentTimeMillis()) <= 0L;
        RoutineHubFragment.markRoutineDone(item.id, targetAcc, wasDue);
        try {
            if (rootView != null) rootView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        } catch (Throwable ignored) {}
        if (wasDue && list.size() > 1) {
            activeRoutineIdx = (activeRoutineIdx + 1) % list.size();
        }
        refreshContent();
    }

    private void cycleNextRoutine() {
        ArrayList<RoutineHubFragment.RoutineItem> list = RoutineHubFragment.loadRoutines();
        if (list.isEmpty()) return;
        activeRoutineIdx = (activeRoutineIdx + 1) % list.size();
        refreshContent();
    }
}
