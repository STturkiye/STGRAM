package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.SystemClock;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.RecyclerView;
import java.util.Random;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.utils.SafeModeGuard;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.ChatActivityEnterView;
import org.telegram.ui.Components.EditTextCaption;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.SnowflakesEffect;

/**
 * Interactive Winter Chat Scene Overlay (zero raw Unicode emojis, 100% procedural Canvas & Theme.key_*):
 *  - Scroll-reactive snowfall: fast bottom-to-top swipe speeds snow up; downward scroll slows it down,
 *    followed by a progressive density surge on sustained scrolling.
 *  - Gyroscope & tilt counter-wind: turning/tilting the phone left or right blows snow in the opposite
 *    direction; stopping movement smoothly straightens snowfall back to vertical.
 *  - Foreground snow falling over messages + frosted snowdrift caps accumulating on message bubbles
 *    and along the message composer ledge.
 *  - Living 2.5D procedural snowman with articulated wooden twig arms, rotatable head & torso,
 *    message-reading gaze, and "watching you" eye-contact mode.
 *  - Two ways to clear snow/snowman: tap the message input field, or grab the mini handle bar / snowman
 *    and fling it right off the edge of the phone screen.
 */
public final class WinterChatSceneOverlay extends View implements SensorEventListener {
    private static final String TAG_OVERLAY = "stgram_winter_chat_scene_overlay";

    private static final int MAX_FG_FLAKES = 78;
    private static final int BASE_FG_FLAKES = 42;
    private static final int MAX_BURST_PARTICLES = 44;

    private static final int BEHAVIOR_IDLE_SWAY = 0;
    private static final int BEHAVIOR_READ_CHAT = 1;
    private static final int BEHAVIOR_WATCH_USER = 2;
    private static final int BEHAVIOR_HAPPY_HOP = 3;

    private final ChatActivity chatActivity;
    private final Random rng = new Random();

    // Paints
    private final Paint snowFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint snowShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint flakeLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint twigPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint scarfPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint detailPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint handlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path driftPath = new Path();
    private final Path scarfPath = new Path();
    private final Path carrotPath = new Path();
    private final RectF tmpRect = new RectF();

    // Foreground snowflakes
    private final float[] flakeX = new float[MAX_FG_FLAKES];
    private final float[] flakeY = new float[MAX_FG_FLAKES];
    private final float[] flakeSize = new float[MAX_FG_FLAKES];
    private final float[] flakeSpeed = new float[MAX_FG_FLAKES];
    private final float[] flakePhase = new float[MAX_FG_FLAKES];
    private final float[] flakeAlpha = new float[MAX_FG_FLAKES];
    private final boolean[] flakeCrystal = new boolean[MAX_FG_FLAKES];
    private boolean flakesSeeded = false;

    // Snow puff / burst particles (when clearing or flinging snowman)
    private final float[] burstX = new float[MAX_BURST_PARTICLES];
    private final float[] burstY = new float[MAX_BURST_PARTICLES];
    private final float[] burstVx = new float[MAX_BURST_PARTICLES];
    private final float[] burstVy = new float[MAX_BURST_PARTICLES];
    private final float[] burstLife = new float[MAX_BURST_PARTICLES];
    private final float[] burstRadius = new float[MAX_BURST_PARTICLES];

    // Scroll & reactive snow physics
    private float speedFactor = 1.0f;
    private float targetSpeedFactor = 1.0f;
    private float densityBoost = 0.0f;
    private float sustainedScrollSec = 0.0f;
    private long lastScrollUptimeMs = 0L;
    private int lastScrollDy = 0;

    // Gyroscope & accelerometer counter-wind
    private SensorManager sensorManager;
    private Sensor gyroSensor;
    private Sensor accelSensor;
    private boolean sensorsRegistered = false;
    private boolean hasAccelBaseline = false;
    private float accelBaselineX = 0.0f;
    private float gyroWindImpulse = 0.0f;
    private float tiltWindTarget = 0.0f;
    private float windX = 0.0f;
    private float subtlePupilTiltX = 0.0f;

    // Snow accumulation on bubbles & ledge
    private float snowCover = 0.24f;
    private long clearedUntilMs = 0L;

    // Snowman state & 2.5D kinematics
    private boolean snowmanPresent = true;
    private boolean snowmanFlung = false;
    private long snowmanRespawnAtMs = 0L;
    private float snowmanSpawnScale = 1.0f;

    private float anchorX = 0.0f;
    private float anchorY = 0.0f;
    private float snowmanX = 0.0f;
    private float snowmanY = 0.0f;
    private float flingVx = 0.0f;
    private float flingVy = 0.0f;
    private float snowmanRotationDeg = 0.0f;
    private float flingSpinDegPerSec = 0.0f;

    private int behaviorState = BEHAVIOR_IDLE_SWAY;
    private float behaviorTimerSec = 2.2f;
    private float phaseTime = 0.0f;

    private float bodyYaw = -0.15f;
    private float targetBodyYaw = -0.15f;
    private float headYaw = -0.2f;
    private float targetHeadYaw = -0.2f;
    private float headPitch = 0.0f;
    private float targetHeadPitch = 0.0f;
    private float headRollDeg = 0.0f;
    private float targetHeadRollDeg = 0.0f;

    private float blinkProgress = 0.0f;
    private float nextBlinkSec = 2.6f;
    private float hopOffsetPx = 0.0f;
    private float hopVelocityPx = 0.0f;

    // Drag / fling interaction
    private boolean draggingSnowman = false;
    private float dragDownX = 0.0f;
    private float dragDownY = 0.0f;
    private float dragOffsetX = 0.0f;
    private float dragOffsetY = 0.0f;
    private boolean movedBeyondTapSlop = false;
    private VelocityTracker velocityTracker;

    // Attached hooks flags
    private boolean listScrollHooked = false;
    private boolean editFieldHooked = false;
    private long lastFrameMs = 0L;

    private final RecyclerView.OnScrollListener scrollListener = new RecyclerView.OnScrollListener() {
        @Override
        public void onScrolled(RecyclerView recyclerView, int dx, int dy) {
            if (dy == 0) {
                return;
            }
            long now = SystemClock.uptimeMillis();
            lastScrollUptimeMs = now;
            lastScrollDy = dy;
            float absDp = Math.abs(dy) / Math.max(1.0f, AndroidUtilities.density);
            if (dy > 0) {
                // Fast upward swipe (bottom-to-top) -> accelerate snowfall
                float boost = Math.min(1.75f, absDp * 0.075f);
                targetSpeedFactor = Math.max(targetSpeedFactor, 1.18f + boost);
            } else {
                // Downward scroll -> slow snowfall down smoothly
                float slow = Math.min(0.64f, absDp * 0.045f);
                targetSpeedFactor = Math.min(1.0f, Math.max(0.35f, 0.86f - slow));
            }
            sustainedScrollSec = Math.min(4.0f, sustainedScrollSec + Math.min(0.38f, absDp * 0.014f));

            // Make snowman glance up toward scrolling messages if not currently staring at user or dragged
            if (!draggingSnowman && snowmanPresent && !snowmanFlung && behaviorState != BEHAVIOR_WATCH_USER) {
                behaviorState = BEHAVIOR_READ_CHAT;
                behaviorTimerSec = 2.0f;
                targetHeadPitch = dy > 0 ? -0.42f : -0.25f;
                targetHeadYaw = (rng.nextFloat() - 0.5f) * 0.75f;
                targetBodyYaw = targetHeadYaw * 0.55f;
            }
            invalidate();
        }
    };

    public static void attach(final ChatActivity chat) {
        if (chat == null || SafeModeGuard.isSafeModeActive()) {
            return;
        }
        if (!Settings.getSnowEffectEnabled() || !Settings.getWinterChatSceneEnabled()) {
            return;
        }
        View root = chat.getFragmentView();
        if (!(root instanceof ViewGroup)) {
            return;
        }
        ViewGroup container = (ViewGroup) root;
        if (container.findViewWithTag(TAG_OVERLAY) != null) {
            return;
        }
        Context ctx = chat.getParentActivity() != null ? chat.getParentActivity() : container.getContext();
        if (ctx == null) {
            return;
        }
        WinterChatSceneOverlay overlay = new WinterChatSceneOverlay(ctx, chat);
        overlay.setTag(TAG_OVERLAY);
        FrameLayout.LayoutParams lp = LayoutHelper.createFrame(
                LayoutHelper.MATCH_PARENT,
                LayoutHelper.MATCH_PARENT,
                Gravity.TOP | Gravity.LEFT
        );
        container.addView(overlay, lp);
    }

    private WinterChatSceneOverlay(Context context, ChatActivity chat) {
        super(context);
        this.chatActivity = chat;
        setWillNotDraw(false);
        setClickable(false);
        setFocusable(false);

        flakeLinePaint.setStyle(Paint.Style.STROKE);
        flakeLinePaint.setStrokeCap(Paint.Cap.ROUND);

        twigPaint.setStyle(Paint.Style.STROKE);
        twigPaint.setStrokeCap(Paint.Cap.ROUND);
        twigPaint.setStrokeJoin(Paint.Join.ROUND);

        try {
            sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
            if (sensorManager != null) {
                gyroSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
                accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            }
        } catch (Throwable ignored) {}
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        lastFrameMs = SystemClock.uptimeMillis();
        ensureChatHooks();
        updateSensorRegistration();
    }

    @Override
    protected void onDetachedFromWindow() {
        unregisterSensors();
        SnowflakesEffect.resetReactivePhysics();
        if (listScrollHooked) {
            try {
                RecyclerListView rv = chatActivity.getChatListView();
                if (rv != null) {
                    rv.removeOnScrollListener(scrollListener);
                }
            } catch (Throwable ignored) {}
            listScrollHooked = false;
        }
        recycleVelocityTracker();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (visibility == View.VISIBLE) {
            lastFrameMs = SystemClock.uptimeMillis();
            updateSensorRegistration();
        } else {
            unregisterSensors();
            SnowflakesEffect.resetReactivePhysics();
        }
    }

    private void updateSensorRegistration() {
        if (!Settings.getSnowEffectEnabled() || !Settings.getWinterChatSceneEnabled() || !Settings.getGyroSnowEnabled()) {
            unregisterSensors();
            return;
        }
        if (sensorsRegistered || sensorManager == null) {
            return;
        }
        try {
            if (gyroSensor != null) {
                sensorManager.registerListener(this, gyroSensor, SensorManager.SENSOR_DELAY_GAME);
            }
            if (accelSensor != null) {
                sensorManager.registerListener(this, accelSensor, SensorManager.SENSOR_DELAY_GAME);
            }
            sensorsRegistered = true;
        } catch (Throwable ignored) {}
    }

    private void unregisterSensors() {
        if (!sensorsRegistered || sensorManager == null) {
            return;
        }
        try {
            sensorManager.unregisterListener(this);
        } catch (Throwable ignored) {}
        sensorsRegistered = false;
        hasAccelBaseline = false;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event == null || event.sensor == null) {
            return;
        }
        int type = event.sensor.getType();
        if (type == Sensor.TYPE_GYROSCOPE && event.values.length >= 3) {
            float omegaY = event.values[1]; // positive when turning phone face left-to-right
            float omegaZ = event.values[2]; // negative when rolling phone top clockwise (to the right)
            // Counter-direction wind: turning/rolling right blows snow LEFT (< 0); turning left blows snow RIGHT (> 0)
            float impulse = (-omegaY * 16.5f) + (omegaZ * 12.0f);
            if (Math.abs(impulse) > 0.45f) {
                gyroWindImpulse = Utilities.clamp(gyroWindImpulse * 0.72f + impulse * 0.58f, 38.0f, -38.0f);
                invalidate();
            }
        } else if (type == Sensor.TYPE_ACCELEROMETER && event.values.length >= 2) {
            float ax = event.values[0]; // positive when tilted left, negative when tilted right
            if (!hasAccelBaseline) {
                accelBaselineX = ax;
                hasAccelBaseline = true;
            }
            // High-pass adaptive baseline so holding the phone steady at any angle decays wind back to straight vertical
            accelBaselineX += (ax - accelBaselineX) * 0.055f;
            float deltaTilt = ax - accelBaselineX;
            if (Math.abs(deltaTilt) < 0.18f) {
                tiltWindTarget = 0.0f;
            } else {
                // Tilting right (deltaTilt < 0) -> windX < 0 (leftward); tilting left (deltaTilt > 0) -> windX > 0 (rightward)
                tiltWindTarget = Utilities.clamp(deltaTilt * 6.8f, 32.0f, -32.0f);
            }
            subtlePupilTiltX = Utilities.clamp(-ax * 0.12f, 0.85f, -0.85f);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No-op
    }

    private void ensureChatHooks() {
        if (!listScrollHooked) {
            try {
                RecyclerListView rv = chatActivity.getChatListView();
                if (rv != null) {
                    rv.removeOnScrollListener(scrollListener);
                    rv.addOnScrollListener(scrollListener);
                    listScrollHooked = true;
                }
            } catch (Throwable ignored) {}
        }
        if (!editFieldHooked) {
            try {
                ChatActivityEnterView enterView = chatActivity.getChatActivityEnterView();
                if (enterView != null) {
                    EditTextCaption editField = enterView.getEditField();
                    if (editField != null) {
                        editField.addTextChangedListener(new TextWatcher() {
                            @Override
                            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                            @Override
                            public void onTextChanged(CharSequence s, int start, int before, int count) {
                                if (snowCover > 0.06f || (snowmanPresent && !snowmanFlung)) {
                                    clearSnowFromInputTap();
                                }
                            }

                            @Override
                            public void afterTextChanged(Editable s) {}
                        });
                        editFieldHooked = true;
                    }
                }
            } catch (Throwable ignored) {}
        }
    }

    private void clearSnowFromInputTap() {
        long now = SystemClock.uptimeMillis();
        boolean hadVisibleSnow = snowCover > 0.05f || (snowmanPresent && !snowmanFlung);
        snowCover = 0.0f;
        clearedUntilMs = now + 22000L;
        if (snowmanPresent && !snowmanFlung) {
            spawnSnowBurst(snowmanX, snowmanY - AndroidUtilities.dp(24), 24, 1.0f);
            snowmanPresent = false;
            snowmanFlung = false;
            snowmanRespawnAtMs = now + 26000L;
        } else if (hadVisibleSnow) {
            spawnSnowBurst(getWidth() * 0.5f, anchorY, 16, 0.8f);
        }
        invalidate();
    }

    private void spawnSnowBurst(float cx, float cy, int count, float power) {
        int spawned = 0;
        for (int i = 0; i < MAX_BURST_PARTICLES && spawned < count; i++) {
            if (burstLife[i] <= 0.01f) {
                double ang = rng.nextDouble() * Math.PI * 2.0;
                float spd = AndroidUtilities.dp(42 + rng.nextInt(135)) * power;
                burstX[i] = cx + (rng.nextFloat() - 0.5f) * AndroidUtilities.dp(18);
                burstY[i] = cy + (rng.nextFloat() - 0.5f) * AndroidUtilities.dp(18);
                burstVx[i] = (float) Math.cos(ang) * spd;
                burstVy[i] = (float) Math.sin(ang) * spd - AndroidUtilities.dp(48) * power;
                burstRadius[i] = AndroidUtilities.dpf2(2.0f + rng.nextFloat() * 3.4f);
                burstLife[i] = 0.55f + rng.nextFloat() * 0.45f;
                spawned++;
            }
        }
    }

    private void seedForegroundFlakes(int w, int h) {
        if (w <= 0 || h <= 0) {
            return;
        }
        for (int i = 0; i < MAX_FG_FLAKES; i++) {
            resetFlake(i, w, h, true);
        }
        flakesSeeded = true;
    }

    private void resetFlake(int i, int w, int h, boolean randomY) {
        flakeX[i] = rng.nextFloat() * Math.max(1, w);
        flakeY[i] = randomY ? (rng.nextFloat() * Math.max(1, h)) : (-AndroidUtilities.dp(8 + rng.nextInt(28)));
        flakeCrystal[i] = (i % 3 == 0);
        flakeSize[i] = flakeCrystal[i]
                ? AndroidUtilities.dpf2(3.6f + rng.nextFloat() * 3.4f)
                : AndroidUtilities.dpf2(1.7f + rng.nextFloat() * 2.3f);
        flakeSpeed[i] = AndroidUtilities.dpf2(34.0f + rng.nextFloat() * 48.0f);
        flakePhase[i] = rng.nextFloat() * 6.283f;
        flakeAlpha[i] = 0.42f + rng.nextFloat() * 0.46f;
    }

    private boolean isTouchOnMessageInput(float overlayX, float overlayY) {
        try {
            ChatActivityEnterView enterView = chatActivity.getChatActivityEnterView();
            if (enterView == null || enterView.getVisibility() != View.VISIBLE) {
                return false;
            }
            EditTextCaption editField = enterView.getEditField();
            if (editField == null || editField.getVisibility() != View.VISIBLE) {
                return false;
            }
            int[] overlayLoc = new int[2];
            int[] editLoc = new int[2];
            getLocationOnScreen(overlayLoc);
            editField.getLocationOnScreen(editLoc);
            float sx = overlayLoc[0] + overlayX;
            float sy = overlayLoc[1] + overlayY;
            return sx >= editLoc[0] && sx <= editLoc[0] + editField.getWidth()
                    && sy >= editLoc[1] - AndroidUtilities.dp(6) && sy <= editLoc[1] + editField.getHeight() + AndroidUtilities.dp(6);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private boolean hitTestSnowmanOrBar(float x, float y) {
        if (!snowmanPresent || snowmanFlung || anchorY <= 0) {
            return false;
        }
        float left = snowmanX - AndroidUtilities.dp(38);
        float right = snowmanX + AndroidUtilities.dp(38);
        float top = snowmanY - AndroidUtilities.dp(84);
        float bottom = snowmanY + AndroidUtilities.dp(18);
        return x >= left && x <= right && y >= top && y <= bottom;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event == null || !Settings.getSnowEffectEnabled() || !Settings.getWinterChatSceneEnabled()) {
            return false;
        }
        int action = event.getActionMasked();
        float x = event.getX();
        float y = event.getY();

        if (action == MotionEvent.ACTION_DOWN) {
            if (!hitTestSnowmanOrBar(x, y)) {
                if (isTouchOnMessageInput(x, y)) {
                    clearSnowFromInputTap();
                }
                return false;
            }
            draggingSnowman = true;
            movedBeyondTapSlop = false;
            dragDownX = x;
            dragDownY = y;
            dragOffsetX = snowmanX - x;
            dragOffsetY = snowmanY - y;
            recycleVelocityTracker();
            velocityTracker = VelocityTracker.obtain();
            velocityTracker.addMovement(event);
            if (getParent() != null) {
                getParent().requestDisallowInterceptTouchEvent(true);
            }
            try {
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            } catch (Throwable ignored) {}
            invalidate();
            return true;
        }

        if (!draggingSnowman) {
            return false;
        }

        if (velocityTracker != null) {
            velocityTracker.addMovement(event);
        }

        if (action == MotionEvent.ACTION_MOVE) {
            float dx = x - dragDownX;
            float dy = y - dragDownY;
            if (!movedBeyondTapSlop && Math.hypot(dx, dy) > AndroidUtilities.dp(7)) {
                movedBeyondTapSlop = true;
            }
            if (movedBeyondTapSlop) {
                snowmanX = x + dragOffsetX;
                snowmanY = y + dragOffsetY;
                snowmanRotationDeg = Utilities.clamp(dx * 0.14f, 28.0f, -28.0f);
            }
            invalidate();
            return true;
        }

        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            float vx = 0.0f;
            float vy = 0.0f;
            if (velocityTracker != null) {
                velocityTracker.computeCurrentVelocity(1000, AndroidUtilities.dp(3200));
                vx = velocityTracker.getXVelocity();
                vy = velocityTracker.getYVelocity();
            }
            recycleVelocityTracker();
            draggingSnowman = false;

            int w = getWidth();
            int h = getHeight();
            float speed = (float) Math.hypot(vx, vy);
            boolean nearOuterEdge = snowmanX < AndroidUtilities.dp(42)
                    || snowmanX > w - AndroidUtilities.dp(42)
                    || snowmanY < AndroidUtilities.dp(64)
                    || snowmanY > h - AndroidUtilities.dp(28);

            if (!movedBeyondTapSlop) {
                // Friendly tap -> snowman jumps, turns directly to the user, and waves its twig arms
                hopVelocityPx = -AndroidUtilities.dp(135);
                behaviorState = BEHAVIOR_WATCH_USER;
                behaviorTimerSec = 4.2f;
                targetBodyYaw = 0.0f;
                targetHeadYaw = 0.0f;
                targetHeadPitch = 0.04f;
                targetHeadRollDeg = 8.0f;
                spawnSnowBurst(snowmanX, snowmanY - AndroidUtilities.dp(18), 10, 0.55f);
            } else if (speed > AndroidUtilities.dp(320) || nearOuterEdge) {
                // Fling off the phone screen and sweep snow clean!
                snowmanFlung = true;
                if (speed < AndroidUtilities.dp(320)) {
                    float dirX = snowmanX < w * 0.5f ? -1.0f : 1.0f;
                    vx = dirX * AndroidUtilities.dp(640);
                    vy = -AndroidUtilities.dp(220);
                }
                flingVx = vx * 1.12f;
                flingVy = vy * 1.05f - AndroidUtilities.dp(90);
                flingSpinDegPerSec = (vx >= 0 ? 1.0f : -1.0f) * (340.0f + Math.min(540.0f, speed * 0.25f));
                snowCover = 0.0f;
                clearedUntilMs = SystemClock.uptimeMillis() + 26000L;
                snowmanRespawnAtMs = SystemClock.uptimeMillis() + 30000L;
                spawnSnowBurst(snowmanX, snowmanY - AndroidUtilities.dp(26), 28, 1.15f);
                try {
                    performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                } catch (Throwable ignored) {}
            } else {
                // Soft release inside screen -> settle back onto the composer ledge with a little bounce
                snowmanRotationDeg = 0.0f;
                hopVelocityPx = -AndroidUtilities.dp(85);
            }
            invalidate();
            return true;
        }
        return false;
    }

    private void recycleVelocityTracker() {
        if (velocityTracker != null) {
            try {
                velocityTracker.recycle();
            } catch (Throwable ignored) {}
            velocityTracker = null;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (!Settings.getSnowEffectEnabled() || !Settings.getWinterChatSceneEnabled()) {
            SnowflakesEffect.resetReactivePhysics();
            return;
        }
        ensureChatHooks();
        if (Settings.getGyroSnowEnabled() && !sensorsRegistered) {
            updateSensorRegistration();
        } else if (!Settings.getGyroSnowEnabled() && sensorsRegistered) {
            unregisterSensors();
        }

        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        if (!flakesSeeded) {
            seedForegroundFlakes(w, h);
        }

        long now = SystemClock.uptimeMillis();
        float dt = (lastFrameMs == 0L) ? 0.016f : Math.min(0.05f, Math.max(0.004f, (now - lastFrameMs) / 1000.0f));
        lastFrameMs = now;
        phaseTime += dt;

        // Determine safe vertical bounds between ActionBar and ChatActivityEnterView
        float topClip = 0.0f;
        ActionBar ab = chatActivity.getActionBar();
        if (ab != null && ab.getVisibility() == View.VISIBLE) {
            topClip = Math.max(0.0f, ab.getBottom() + ab.getTranslationY());
        }
        float enterTop = h - AndroidUtilities.dp(52);
        ChatActivityEnterView enterView = chatActivity.getChatActivityEnterView();
        if (enterView != null && enterView.getVisibility() == View.VISIBLE && enterView.getHeight() > 0) {
            enterTop = enterView.getY();
            if (enterTop <= topClip + AndroidUtilities.dp(36)) {
                enterTop = h - AndroidUtilities.dp(52);
            }
        }

        updatePhysicsAndAI(dt, now, w, h, topClip, enterTop);

        // 1. Frosted snow caps on visible message bubbles + input bar ledge
        if (snowCover > 0.015f) {
            drawMessageBubbleSnowCaps(canvas, w, topClip, enterTop);
            drawComposerLedgeSnow(canvas, w, enterTop);
        }

        // 2. Foreground snow falling gently OVER messages
        drawForegroundSnowfall(canvas, dt, w, h, topClip);

        // 3. Living 2.5D Snowman + mini throw handle bar
        if (snowmanPresent) {
            drawLivingSnowmanAndBar(canvas);
        }

        // 4. Snow burst puff particles
        drawSnowBursts(canvas, dt);

        postInvalidateOnAnimation();
    }

    private void updatePhysicsAndAI(float dt, long now, int w, int h, float topClip, float enterTop) {
        // Scroll speed & delayed density surge
        boolean recentlyScrolled = (now - lastScrollUptimeMs) < 320L;
        if (!recentlyScrolled) {
            targetSpeedFactor += (1.0f - targetSpeedFactor) * Math.min(1.0f, dt * 2.8f);
            sustainedScrollSec = Math.max(0.0f, sustainedScrollSec - dt * 0.75f);
        }
        speedFactor += (targetSpeedFactor - speedFactor) * Math.min(1.0f, dt * 7.5f);

        float targetDensityBoost = 0.0f;
        if (sustainedScrollSec > 0.72f) {
            targetDensityBoost = Utilities.clamp((sustainedScrollSec - 0.72f) * 0.42f, 0.88f, 0.0f);
        }
        densityBoost += (targetDensityBoost - densityBoost) * Math.min(1.0f, dt * (targetDensityBoost > densityBoost ? 2.4f : 1.1f));

        // Gyroscope & tilt counter-wind with auto-straighten when stationary
        if (Settings.getGyroSnowEnabled()) {
            gyroWindImpulse *= (float) Math.pow(0.14, dt);
            if (Math.abs(gyroWindImpulse) < 0.08f) {
                gyroWindImpulse = 0.0f;
            }
            tiltWindTarget *= (float) Math.pow(0.32, dt);
            float combinedTargetWind = Utilities.clamp(gyroWindImpulse + tiltWindTarget, 38.0f, -38.0f);
            windX += (combinedTargetWind - windX) * Math.min(1.0f, dt * 8.0f);
            if (Math.abs(windX) < 0.05f && Math.abs(combinedTargetWind) < 0.05f) {
                windX = 0.0f;
            }
        } else {
            windX += (0.0f - windX) * Math.min(1.0f, dt * 6.0f);
        }

        // Feed live physics into Telegram's background SnowflakesEffect too
        SnowflakesEffect.setReactivePhysics(speedFactor, densityBoost, windX);

        // Gradual snow accumulation on bubbles & composer ledge
        if (now > clearedUntilMs) {
            float growRate = (0.038f + densityBoost * 0.045f) * Math.max(0.75f, speedFactor * 0.7f);
            snowCover = Math.min(1.0f, snowCover + dt * growRate);
        }

        // Snowman anchor on composer top ledge (left of right-side send/mic buttons so nothing is blocked)
        anchorX = Math.max(AndroidUtilities.dp(74), w - AndroidUtilities.dp(96));
        anchorY = enterTop + AndroidUtilities.dp(2);

        if (!snowmanPresent) {
            if (now >= snowmanRespawnAtMs && snowmanRespawnAtMs > 0L) {
                snowmanPresent = true;
                snowmanFlung = false;
                snowmanSpawnScale = 0.05f;
                snowmanX = anchorX;
                snowmanY = anchorY;
                snowmanRotationDeg = 0.0f;
                behaviorState = BEHAVIOR_WATCH_USER;
                behaviorTimerSec = 3.6f;
                targetBodyYaw = 0.0f;
                targetHeadYaw = 0.0f;
                targetHeadPitch = 0.04f;
                spawnSnowBurst(anchorX, anchorY - AndroidUtilities.dp(14), 14, 0.65f);
            }
            return;
        }

        snowmanSpawnScale += (1.0f - snowmanSpawnScale) * Math.min(1.0f, dt * 6.5f);

        if (snowmanFlung) {
            snowmanX += flingVx * dt;
            snowmanY += flingVy * dt;
            flingVy += AndroidUtilities.dp(880) * dt;
            snowmanRotationDeg += flingSpinDegPerSec * dt;
            if (snowmanX < -AndroidUtilities.dp(110) || snowmanX > w + AndroidUtilities.dp(110)
                    || snowmanY < -AndroidUtilities.dp(140) || snowmanY > h + AndroidUtilities.dp(140)) {
                snowmanPresent = false;
                snowmanFlung = false;
            }
            return;
        }

        if (!draggingSnowman) {
            snowmanX += (anchorX - snowmanX) * Math.min(1.0f, dt * 11.0f);
            snowmanY += (anchorY - snowmanY) * Math.min(1.0f, dt * 13.0f);
            snowmanRotationDeg += (0.0f - snowmanRotationDeg) * Math.min(1.0f, dt * 9.0f);
        }

        // Hop physics
        if (Math.abs(hopOffsetPx) > 0.2f || Math.abs(hopVelocityPx) > 0.2f) {
            hopOffsetPx += hopVelocityPx * dt;
            hopVelocityPx += AndroidUtilities.dp(520) * dt;
            if (hopOffsetPx > 0.0f) {
                hopOffsetPx = 0.0f;
                hopVelocityPx = 0.0f;
            }
        }

        // Blink timer
        nextBlinkSec -= dt;
        if (nextBlinkSec <= 0.0f) {
            blinkProgress = 1.0f;
            nextBlinkSec = 2.4f + rng.nextFloat() * 3.8f;
        }
        if (blinkProgress > 0.0f) {
            blinkProgress = Math.max(0.0f, blinkProgress - dt * 6.8f);
        }

        // Autonomous living AI state machine: alternates between idle sway, reading messages, and staring straight at YOU
        behaviorTimerSec -= dt;
        if (behaviorTimerSec <= 0.0f) {
            int roll = rng.nextInt(100);
            if (roll < 38) {
                // Turn torso & head dead-center to stare directly at the viewer ("seni izliyormus hissi versin")
                behaviorState = BEHAVIOR_WATCH_USER;
                behaviorTimerSec = 3.2f + rng.nextFloat() * 2.6f;
                targetBodyYaw = 0.0f;
                targetHeadYaw = 0.0f;
                targetHeadPitch = 0.06f;
                targetHeadRollDeg = (rng.nextBoolean() ? 1.0f : -1.0f) * (5.5f + rng.nextFloat() * 5.0f);
            } else if (roll < 76) {
                // Look up and sideways at visible chat messages as if reading them
                behaviorState = BEHAVIOR_READ_CHAT;
                behaviorTimerSec = 2.4f + rng.nextFloat() * 2.4f;
                targetHeadYaw = -0.68f + rng.nextFloat() * 1.15f;
                targetBodyYaw = targetHeadYaw * 0.58f;
                targetHeadPitch = -0.28f - rng.nextFloat() * 0.34f;
                targetHeadRollDeg = targetHeadYaw * 6.0f;
            } else {
                // Playful idle sway / little hop
                behaviorState = BEHAVIOR_IDLE_SWAY;
                behaviorTimerSec = 2.0f + rng.nextFloat() * 2.2f;
                targetBodyYaw = (rng.nextFloat() - 0.5f) * 0.45f;
                targetHeadYaw = targetBodyYaw + (rng.nextFloat() - 0.5f) * 0.35f;
                targetHeadPitch = -0.05f;
                targetHeadRollDeg = 0.0f;
                if (rng.nextInt(3) == 0) {
                    hopVelocityPx = -AndroidUtilities.dp(75);
                }
            }
        }

        // Smoothly track user tilt with head/eyes when watching the user, or lean slightly against strong wind
        float desiredHeadYaw = targetHeadYaw;
        if (behaviorState == BEHAVIOR_WATCH_USER) {
            desiredHeadYaw = Utilities.clamp(subtlePupilTiltX * 0.25f, 0.28f, -0.28f);
        } else if (Math.abs(windX) > 6.0f) {
            desiredHeadYaw = Utilities.clamp(targetHeadYaw + (windX / 48.0f), 0.92f, -0.92f);
        }

        bodyYaw += (targetBodyYaw - bodyYaw) * Math.min(1.0f, dt * 3.8f);
        headYaw += (desiredHeadYaw - headYaw) * Math.min(1.0f, dt * 5.2f);
        headPitch += (targetHeadPitch - headPitch) * Math.min(1.0f, dt * 4.8f);
        headRollDeg += (targetHeadRollDeg - headRollDeg) * Math.min(1.0f, dt * 4.5f);
    }

    private void drawMessageBubbleSnowCaps(Canvas canvas, int viewW, float topClip, float enterTop) {
        RecyclerListView listView = chatActivity.getChatListView();
        if (listView == null || listView.getChildCount() == 0) {
            return;
        }
        int baseSnow = ColorUtils.blendARGB(Color.WHITE, Theme.getColor(Theme.key_windowBackgroundWhite), 0.08f);
        int frostShadow = ColorUtils.blendARGB(Color.rgb(188, 210, 234), Theme.getColor(Theme.key_windowBackgroundWhiteBlueText), 0.18f);

        int save = canvas.save();
        canvas.clipRect(0, topClip, viewW, enterTop);

        float listX = listView.getX();
        float listY = listView.getY();
        int childCount = listView.getChildCount();
        for (int i = 0; i < childCount; i++) {
            View child = listView.getChildAt(i);
            if (!(child instanceof ChatMessageCell) || child.getVisibility() != View.VISIBLE || child.getAlpha() < 0.2f) {
                continue;
            }
            ChatMessageCell cell = (ChatMessageCell) child;
            float cellTop = listY + cell.getY();
            float bubbleTop = cellTop + cell.getBackgroundDrawableTop();
            if (bubbleTop < topClip + AndroidUtilities.dp(6) || bubbleTop > enterTop - AndroidUtilities.dp(10)) {
                continue;
            }
            float bLeft = listX + cell.getX() + cell.getBackgroundDrawableLeft() + AndroidUtilities.dp(7);
            float bRight = listX + cell.getX() + cell.getBackgroundDrawableRight() - AndroidUtilities.dp(7);
            float bWidth = bRight - bLeft;
            if (bWidth < AndroidUtilities.dp(46)) {
                continue;
            }

            // Deterministic organic wave seed per message ID so each bubble's snowcap stays stable while scrolling
            int seed = (cell.getMessageObject() != null) ? cell.getMessageObject().getId() : i;
            float capThickness = AndroidUtilities.dpf2(2.4f + 4.8f * snowCover);
            int alpha = (int) (228 * Utilities.clamp(snowCover * 1.15f, 1.0f, 0.0f));

            buildOrganicSnowCapPath(driftPath, bLeft, bRight, bubbleTop, capThickness, seed);

            snowShadowPaint.setColor(ColorUtils.setAlphaComponent(frostShadow, (int) (alpha * 0.62f)));
            canvas.save();
            canvas.translate(0, AndroidUtilities.dpf2(1.3f));
            canvas.drawPath(driftPath, snowShadowPaint);
            canvas.restore();

            snowFillPaint.setColor(ColorUtils.setAlphaComponent(baseSnow, alpha));
            canvas.drawPath(driftPath, snowFillPaint);
        }
        canvas.restoreToCount(save);
    }

    private void buildOrganicSnowCapPath(Path out, float left, float right, float topY, float thickness, int seed) {
        out.reset();
        float span = right - left;
        int humps = Math.max(2, Math.min(6, (int) (span / AndroidUtilities.dp(48))));
        float step = span / humps;
        float lipDrop = thickness * 0.52f;

        out.moveTo(left, topY + lipDrop * 0.65f);
        for (int h = 0; h < humps; h++) {
            float x0 = left + h * step;
            float x1 = x0 + step;
            float xm = (x0 + x1) * 0.5f;
            float wave = 0.72f + 0.36f * (float) Math.sin((seed * 1.7f) + h * 2.1f);
            float crestY = topY - thickness * wave;
            out.quadTo(xm, crestY, x1, topY - thickness * 0.22f);
        }
        out.quadTo(right + AndroidUtilities.dpf2(1.5f), topY + lipDrop, right - AndroidUtilities.dpf2(2.0f), topY + lipDrop);
        for (int h = humps - 1; h >= 0; h--) {
            float x1 = left + (h + 1) * step;
            float x0 = left + h * step;
            float xm = (x0 + x1) * 0.5f;
            float drip = ((seed + h) % 3 == 0) ? lipDrop * 1.45f : lipDrop * 0.75f;
            out.quadTo(xm, topY + drip, x0, topY + lipDrop * 0.65f);
        }
        out.close();
    }

    private void drawComposerLedgeSnow(Canvas canvas, int viewW, float enterTop) {
        float thickness = AndroidUtilities.dpf2(2.6f + 4.8f * snowCover);
        int alpha = (int) (215 * Utilities.clamp(snowCover * 1.1f, 1.0f, 0.0f));
        int baseSnow = ColorUtils.blendARGB(Color.WHITE, Theme.getColor(Theme.key_windowBackgroundWhite), 0.06f);
        int frostShadow = ColorUtils.blendARGB(Color.rgb(180, 205, 230), Theme.getColor(Theme.key_windowBackgroundWhiteBlueText), 0.16f);

        buildOrganicSnowCapPath(driftPath, AndroidUtilities.dp(8), viewW - AndroidUtilities.dp(8), enterTop + AndroidUtilities.dp(1), thickness, 77);
        snowShadowPaint.setColor(ColorUtils.setAlphaComponent(frostShadow, (int) (alpha * 0.55f)));
        canvas.save();
        canvas.translate(0, AndroidUtilities.dpf2(1.4f));
        canvas.drawPath(driftPath, snowShadowPaint);
        canvas.restore();

        snowFillPaint.setColor(ColorUtils.setAlphaComponent(baseSnow, alpha));
        canvas.drawPath(driftPath, snowFillPaint);
    }

    private void drawForegroundSnowfall(Canvas canvas, float dt, int w, int h, float topClip) {
        int activeCount = Math.min(MAX_FG_FLAKES, BASE_FG_FLAKES + Math.round((MAX_FG_FLAKES - BASE_FG_FLAKES) * (densityBoost / 0.90f)));
        int flakeTint = ColorUtils.blendARGB(Color.WHITE, Theme.getColor(Theme.key_windowBackgroundWhiteBlueText), Theme.isCurrentThemeDark() ? 0.08f : 0.24f);

        int save = canvas.save();
        canvas.clipRect(0, topClip, w, h);

        float lateralPxPerSec = windX * AndroidUtilities.dpf2(8.5f);
        for (int i = 0; i < activeCount; i++) {
            flakePhase[i] += dt * (1.5f + (i % 4) * 0.35f);
            float sway = (float) Math.sin(flakePhase[i]) * AndroidUtilities.dpf2(10.0f);
            flakeX[i] += (sway + lateralPxPerSec) * dt;
            flakeY[i] += flakeSpeed[i] * speedFactor * dt;

            if (flakeX[i] < -AndroidUtilities.dp(12)) {
                flakeX[i] += w + AndroidUtilities.dp(24);
            } else if (flakeX[i] > w + AndroidUtilities.dp(12)) {
                flakeX[i] -= w + AndroidUtilities.dp(24);
            }
            if (flakeY[i] > h + AndroidUtilities.dp(12)) {
                resetFlake(i, w, h, false);
                flakeY[i] = topClip - AndroidUtilities.dp(8);
            }

            int a = (int) (255 * flakeAlpha[i]);
            if (flakeCrystal[i]) {
                flakeLinePaint.setColor(ColorUtils.setAlphaComponent(flakeTint, a));
                flakeLinePaint.setStrokeWidth(AndroidUtilities.dpf2(1.15f));
                drawSixBranchCrystal(canvas, flakeX[i], flakeY[i], flakeSize[i], flakePhase[i] * 0.35f);
            } else {
                snowFillPaint.setColor(ColorUtils.setAlphaComponent(flakeTint, a));
                canvas.drawCircle(flakeX[i], flakeY[i], flakeSize[i], snowFillPaint);
            }
        }
        canvas.restoreToCount(save);
    }

    private void drawSixBranchCrystal(Canvas canvas, float cx, float cy, float r, float rotRad) {
        for (int b = 0; b < 3; b++) {
            double ang = rotRad + b * (Math.PI / 3.0);
            float dx = (float) Math.cos(ang) * r;
            float dy = (float) Math.sin(ang) * r;
            canvas.drawLine(cx - dx, cy - dy, cx + dx, cy + dy, flakeLinePaint);
        }
    }

    private void drawLivingSnowmanAndBar(Canvas canvas) {
        float scale = snowmanSpawnScale;
        if (scale <= 0.02f) {
            return;
        }

        int accentColor = Theme.getColor(Theme.key_featuredStickers_addButton);
        int accentDark = ColorUtils.blendARGB(accentColor, Color.BLACK, 0.28f);
        int snowLight = Color.rgb(253, 254, 255);
        int snowMid = Color.rgb(228, 238, 248);
        int snowShade = Color.rgb(184, 204, 224);
        int barkColor = Color.rgb(104, 68, 44);
        int coalColor = Color.rgb(34, 39, 46);
        int carrotBase = Color.rgb(244, 124, 38);
        int carrotTip = Color.rgb(255, 162, 64);

        float breath = (float) Math.sin(phaseTime * 2.7f);
        float swayX = draggingSnowman ? 0.0f : ((float) Math.sin(phaseTime * 1.6f) * AndroidUtilities.dpf2(1.6f) + windX * AndroidUtilities.dpf2(0.14f));
        float watchZoom = (behaviorState == BEHAVIOR_WATCH_USER && !draggingSnowman && !snowmanFlung) ? 1.05f : 1.0f;

        canvas.save();
        canvas.translate(snowmanX + swayX, snowmanY + hopOffsetPx);
        canvas.rotate(snowmanRotationDeg);
        canvas.scale(scale * watchZoom, scale * watchZoom);

        // Mini translucent fling handle pill right below snowman base ("ustundeki kucuk bar")
        if (!snowmanFlung) {
            float barW = AndroidUtilities.dpf2(32.0f);
            float barH = AndroidUtilities.dpf2(4.6f);
            tmpRect.set(-barW * 0.5f, AndroidUtilities.dpf2(3.0f), barW * 0.5f, AndroidUtilities.dpf2(3.0f) + barH);
            handlePaint.setColor(ColorUtils.setAlphaComponent(accentColor, draggingSnowman ? 235 : 155));
            canvas.drawRoundRect(tmpRect, barH * 0.5f, barH * 0.5f, handlePaint);
            // Three tiny grip dots inside the mini bar
            handlePaint.setColor(ColorUtils.setAlphaComponent(Color.WHITE, 210));
            for (int d = -1; d <= 1; d++) {
                canvas.drawCircle(d * AndroidUtilities.dpf2(5.0f), tmpRect.centerY(), AndroidUtilities.dpf2(1.0f), handlePaint);
            }
        }

        // Soft ground contact shadow
        snowShadowPaint.setColor(Color.argb(58, 22, 40, 62));
        tmpRect.set(-AndroidUtilities.dpf2(16.0f), -AndroidUtilities.dpf2(2.5f), AndroidUtilities.dpf2(16.0f), AndroidUtilities.dpf2(3.0f));
        canvas.drawOval(tmpRect, snowShadowPaint);

        // Radii & centers of 3 snow spheres
        float rBottom = AndroidUtilities.dpf2(14.5f);
        float cyBottom = -rBottom + AndroidUtilities.dpf2(1.5f);

        float rMid = AndroidUtilities.dpf2(11.0f);
        float cyMid = cyBottom - rBottom - rMid * 0.66f + breath * AndroidUtilities.dpf2(0.55f);
        float cxMid = bodyYaw * AndroidUtilities.dpf2(2.0f);

        float rHead = AndroidUtilities.dpf2(8.6f);
        float cyHead = cyMid - rMid - rHead * 0.66f + breath * AndroidUtilities.dpf2(0.9f);
        float cxHead = cxMid + headYaw * AndroidUtilities.dpf2(2.4f);

        // 1. Back twig arm (drawn behind torso when body turns)
        drawTwigArms(canvas, cxMid, cyMid, rMid, barkColor, true);

        // 2. Bottom & Middle 3D shaded snow spheres
        drawShadedSnowSphere(canvas, 0.0f, cyBottom, rBottom, snowLight, snowMid, snowShade);
        drawShadedSnowSphere(canvas, cxMid, cyMid, rMid, snowLight, snowMid, snowShade);

        // Coal buttons following 2.5D torso yaw rotation
        float torsoShiftX = (float) Math.sin(bodyYaw * 0.9f) * (rMid * 0.52f);
        detailPaint.setColor(coalColor);
        canvas.drawCircle(cxMid + torsoShiftX, cyMid - AndroidUtilities.dpf2(2.5f), AndroidUtilities.dpf2(1.45f), detailPaint);
        canvas.drawCircle(cxMid + torsoShiftX * 0.92f, cyMid + AndroidUtilities.dpf2(2.6f), AndroidUtilities.dpf2(1.45f), detailPaint);
        canvas.drawCircle(torsoShiftX * 0.7f, cyBottom - AndroidUtilities.dpf2(3.2f), AndroidUtilities.dpf2(1.5f), detailPaint);

        // 3. Front twig arm (waving / flailing / gesturing)
        drawTwigArms(canvas, cxMid, cyMid, rMid, barkColor, false);

        // 4. Knitted theme-colored scarf around neck with fluttering tail
        float neckY = (cyMid - rMid * 0.72f + cyHead + rHead * 0.72f) * 0.5f;
        scarfPaint.setColor(accentColor);
        tmpRect.set(cxMid - rMid * 0.86f, neckY - AndroidUtilities.dpf2(2.6f), cxMid + rMid * 0.86f, neckY + AndroidUtilities.dpf2(2.8f));
        canvas.drawRoundRect(tmpRect, AndroidUtilities.dpf2(3.0f), AndroidUtilities.dpf2(3.0f), scarfPaint);

        float tailFlutter = (float) Math.sin(phaseTime * 4.5f) * AndroidUtilities.dpf2(2.2f) + windX * AndroidUtilities.dpf2(0.28f);
        float knotX = cxMid + torsoShiftX * 0.6f + AndroidUtilities.dpf2(3.5f);
        scarfPath.reset();
        scarfPath.moveTo(knotX - AndroidUtilities.dpf2(2.0f), neckY + AndroidUtilities.dpf2(1.5f));
        scarfPath.quadTo(
                knotX + AndroidUtilities.dpf2(3.0f) + tailFlutter * 0.5f,
                neckY + AndroidUtilities.dpf2(7.0f),
                knotX + AndroidUtilities.dpf2(1.5f) + tailFlutter,
                neckY + AndroidUtilities.dpf2(12.5f)
        );
        scarfPath.lineTo(knotX - AndroidUtilities.dpf2(2.6f) + tailFlutter, neckY + AndroidUtilities.dpf2(11.8f));
        scarfPath.close();
        scarfPaint.setColor(accentDark);
        canvas.drawPath(scarfPath, scarfPaint);

        // 5. Rotatable Head (yaw + pitch + curious tilt roll)
        canvas.save();
        canvas.translate(cxHead, cyHead);
        canvas.rotate(headRollDeg);

        drawShadedSnowSphere(canvas, 0.0f, 0.0f, rHead, snowLight, snowMid, snowShade);

        // 2.5D facial projection
        float faceShiftX = (float) Math.sin(headYaw * 1.05f) * (rHead * 0.52f);
        float faceShiftY = headPitch * (rHead * 0.36f);
        float eyeSpacing = rHead * 0.36f * (0.72f + 0.28f * (float) Math.cos(headYaw));
        float eyeY = -rHead * 0.16f + faceShiftY;
        float leftEyeX = faceShiftX - eyeSpacing;
        float rightEyeX = faceShiftX + eyeSpacing;

        boolean staringAtUser = (behaviorState == BEHAVIOR_WATCH_USER && !draggingSnowman);
        float eyeRadius = AndroidUtilities.dpf2(staringAtUser ? 1.85f : 1.55f);

        if (blinkProgress > 0.35f) {
            // Closed blinking eyes
            twigPaint.setColor(coalColor);
            twigPaint.setStrokeWidth(AndroidUtilities.dpf2(1.3f));
            canvas.drawLine(leftEyeX - eyeRadius, eyeY, leftEyeX + eyeRadius, eyeY, twigPaint);
            canvas.drawLine(rightEyeX - eyeRadius, eyeY, rightEyeX + eyeRadius, eyeY, twigPaint);
        } else {
            detailPaint.setColor(coalColor);
            canvas.drawCircle(leftEyeX, eyeY, eyeRadius, detailPaint);
            canvas.drawCircle(rightEyeX, eyeY, eyeRadius, detailPaint);

            // Glossy tracking catchlights ("seni izliyormus hissi versin")
            float glintOffsetX = staringAtUser
                    ? subtlePupilTiltX * AndroidUtilities.dpf2(0.65f)
                    : Utilities.clamp(headYaw * AndroidUtilities.dpf2(0.6f), 1.0f, -1.0f);
            float glintOffsetY = staringAtUser ? -AndroidUtilities.dpf2(0.35f) : (headPitch * AndroidUtilities.dpf2(0.5f) - AndroidUtilities.dpf2(0.35f));
            detailPaint.setColor(Color.WHITE);
            float glintR = AndroidUtilities.dpf2(staringAtUser ? 0.72f : 0.52f);
            canvas.drawCircle(leftEyeX + glintOffsetX, eyeY + glintOffsetY, glintR, detailPaint);
            canvas.drawCircle(rightEyeX + glintOffsetX, eyeY + glintOffsetY, glintR, detailPaint);
        }

        // Subtle rosy winter cheeks when watching user
        if (staringAtUser) {
            detailPaint.setColor(Color.argb(68, 245, 118, 128));
            canvas.drawCircle(leftEyeX - AndroidUtilities.dpf2(1.6f), eyeY + AndroidUtilities.dpf2(2.6f), AndroidUtilities.dpf2(1.7f), detailPaint);
            canvas.drawCircle(rightEyeX + AndroidUtilities.dpf2(1.6f), eyeY + AndroidUtilities.dpf2(2.6f), AndroidUtilities.dpf2(1.7f), detailPaint);
        }

        // Warm coal-dot smile
        detailPaint.setColor(coalColor);
        float smileY = eyeY + AndroidUtilities.dpf2(4.6f);
        for (int s = -2; s <= 2; s++) {
            float sx = faceShiftX + s * AndroidUtilities.dpf2(1.45f) * (0.78f + 0.22f * (float) Math.cos(headYaw));
            float sy = smileY - (4 - s * s) * AndroidUtilities.dpf2(-0.18f);
            canvas.drawCircle(sx, sy, AndroidUtilities.dpf2(0.62f), detailPaint);
        }

        // 2.5D Carrot Nose (foreshortens toward viewer when staring straight at screen, elongates in profile!)
        float noseBaseX = faceShiftX;
        float noseBaseY = eyeY + AndroidUtilities.dpf2(2.1f);
        float noseOutX = noseBaseX + (float) Math.sin(headYaw * 1.15f) * AndroidUtilities.dpf2(7.5f);
        float noseOutY = noseBaseY + AndroidUtilities.dpf2(0.7f) + headPitch * AndroidUtilities.dpf2(2.2f);
        carrotPath.reset();
        if (Math.abs(headYaw) < 0.16f) {
            // Facing straight at user: round foreshortened 3D carrot cone
            detailPaint.setColor(carrotBase);
            canvas.drawCircle(noseBaseX, noseBaseY + AndroidUtilities.dpf2(0.3f), AndroidUtilities.dpf2(2.0f), detailPaint);
            detailPaint.setColor(carrotTip);
            canvas.drawCircle(noseBaseX + subtlePupilTiltX * AndroidUtilities.dpf2(0.4f), noseBaseY + AndroidUtilities.dpf2(0.1f), AndroidUtilities.dpf2(1.1f), detailPaint);
        } else {
            carrotPath.moveTo(noseBaseX, noseBaseY - AndroidUtilities.dpf2(1.5f));
            carrotPath.lineTo(noseOutX, noseOutY);
            carrotPath.lineTo(noseBaseX, noseBaseY + AndroidUtilities.dpf2(1.5f));
            carrotPath.close();
            detailPaint.setColor(carrotBase);
            canvas.drawPath(carrotPath, detailPaint);
        }

        // Cozy winter top hat / beanie with theme ribbon
        float hatBaseY = -rHead * 0.76f;
        detailPaint.setColor(coalColor);
        tmpRect.set(-rHead * 0.95f, hatBaseY - AndroidUtilities.dpf2(1.8f), rHead * 0.95f, hatBaseY + AndroidUtilities.dpf2(1.2f));
        canvas.drawRoundRect(tmpRect, AndroidUtilities.dpf2(2.0f), AndroidUtilities.dpf2(2.0f), detailPaint);
        tmpRect.set(-rHead * 0.64f, hatBaseY - AndroidUtilities.dpf2(9.2f), rHead * 0.64f, hatBaseY);
        canvas.drawRoundRect(tmpRect, AndroidUtilities.dpf2(2.4f), AndroidUtilities.dpf2(2.4f), detailPaint);
        scarfPaint.setColor(accentColor);
        tmpRect.set(-rHead * 0.64f, hatBaseY - AndroidUtilities.dpf2(3.4f), rHead * 0.64f, hatBaseY - AndroidUtilities.dpf2(1.2f));
        canvas.drawRect(tmpRect, scarfPaint);

        canvas.restore(); // end head
        canvas.restore(); // end snowman root
    }

    private void drawShadedSnowSphere(Canvas canvas, float cx, float cy, float r, int light, int mid, int shade) {
        RadialGradient grad = new RadialGradient(
                cx - r * 0.32f,
                cy - r * 0.34f,
                r * 1.38f,
                new int[]{light, mid, shade},
                new float[]{0.0f, 0.66f, 1.0f},
                Shader.TileMode.CLAMP
        );
        bodyPaint.setShader(grad);
        canvas.drawCircle(cx, cy, r, bodyPaint);
        bodyPaint.setShader(null);
    }

    private void drawTwigArms(Canvas canvas, float cxMid, float cyMid, float rMid, int barkColor, boolean backPass) {
        // Determine which arm is slightly behind vs in front based on bodyYaw
        boolean leftIsBack = bodyYaw > 0.05f;
        boolean drawLeft = (backPass == leftIsBack);
        boolean drawRight = (backPass != leftIsBack);
        if (Math.abs(bodyYaw) <= 0.05f) {
            // Facing viewer: draw both arms on front pass
            if (backPass) {
                return;
            }
            drawLeft = true;
            drawRight = true;
        }

        float shoulderY = cyMid - rMid * 0.24f;
        float idleWave = (float) Math.sin(phaseTime * 2.8f) * 8.0f;
        float dragFlail = draggingSnowman ? (float) Math.sin(phaseTime * 18.0f) * 34.0f : 0.0f;

        if (drawLeft) {
            float sx = cxMid - rMid * 0.86f;
            float shDeg = -152.0f + idleWave + dragFlail;
            float elDeg = shDeg - 22.0f + (float) Math.sin(phaseTime * 3.4f) * 10.0f;
            if (behaviorState == BEHAVIOR_READ_CHAT && !draggingSnowman) {
                shDeg = -135.0f + headPitch * 25.0f;
                elDeg = shDeg - 28.0f;
            }
            drawSingleTwigLimb(canvas, sx, shoulderY, shDeg, elDeg, barkColor);
        }

        if (drawRight) {
            float sx = cxMid + rMid * 0.86f;
            float shDeg = -28.0f - idleWave - dragFlail;
            float elDeg = shDeg + 20.0f;
            if (behaviorState == BEHAVIOR_WATCH_USER && !draggingSnowman) {
                // Friendly raised twig-arm wave directly at the viewer!
                float wave = (float) Math.sin(phaseTime * 7.5f) * 22.0f;
                shDeg = -52.0f + wave * 0.45f;
                elDeg = -68.0f + wave;
            }
            drawSingleTwigLimb(canvas, sx, shoulderY, shDeg, elDeg, barkColor);
        }
    }

    private void drawSingleTwigLimb(Canvas canvas, float sx, float sy, float upperDeg, float foreDeg, int barkColor) {
        float len1 = AndroidUtilities.dpf2(9.5f);
        float len2 = AndroidUtilities.dpf2(8.5f);
        float twigLen = AndroidUtilities.dpf2(4.2f);

        double r1 = Math.toRadians(upperDeg);
        float ex = sx + (float) Math.cos(r1) * len1;
        float ey = sy + (float) Math.sin(r1) * len1;

        double r2 = Math.toRadians(foreDeg);
        float hx = ex + (float) Math.cos(r2) * len2;
        float hy = ey + (float) Math.sin(r2) * len2;

        twigPaint.setColor(barkColor);
        twigPaint.setStrokeWidth(AndroidUtilities.dpf2(2.0f));
        canvas.drawLine(sx, sy, ex, ey, twigPaint);

        twigPaint.setStrokeWidth(AndroidUtilities.dpf2(1.65f));
        canvas.drawLine(ex, ey, hx, hy, twigPaint);

        // Little bark offshoot near elbow + 3 forked wooden twig fingers
        twigPaint.setStrokeWidth(AndroidUtilities.dpf2(1.15f));
        double spurAng = r1 + 0.65;
        canvas.drawLine(
                (sx + ex) * 0.5f,
                (sy + ey) * 0.5f,
                (sx + ex) * 0.5f + (float) Math.cos(spurAng) * AndroidUtilities.dpf2(3.4f),
                (sy + ey) * 0.5f + (float) Math.sin(spurAng) * AndroidUtilities.dpf2(3.4f),
                twigPaint
        );
        for (int f = -1; f <= 1; f++) {
            double fang = r2 + f * 0.46;
            canvas.drawLine(
                    hx,
                    hy,
                    hx + (float) Math.cos(fang) * twigLen,
                    hy + (float) Math.sin(fang) * twigLen,
                    twigPaint
            );
        }
    }

    private void drawSnowBursts(Canvas canvas, float dt) {
        int snowWhite = ColorUtils.blendARGB(Color.WHITE, Theme.getColor(Theme.key_windowBackgroundWhiteBlueText), 0.1f);
        for (int i = 0; i < MAX_BURST_PARTICLES; i++) {
            if (burstLife[i] <= 0.01f) {
                continue;
            }
            burstLife[i] -= dt;
            if (burstLife[i] <= 0.0f) {
                continue;
            }
            burstX[i] += burstVx[i] * dt;
            burstY[i] += burstVy[i] * dt;
            burstVy[i] += AndroidUtilities.dp(260) * dt;
            int a = (int) (240 * Utilities.clamp(burstLife[i], 1.0f, 0.0f));
            snowFillPaint.setColor(ColorUtils.setAlphaComponent(snowWhite, a));
            canvas.drawCircle(burstX[i], burstY[i], burstRadius[i], snowFillPaint);
        }
    }
}
