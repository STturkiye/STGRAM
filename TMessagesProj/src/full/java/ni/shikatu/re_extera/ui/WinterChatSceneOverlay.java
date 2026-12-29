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
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.RecyclerView;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Random;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.utils.SafeModeGuard;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MediaController;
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
 * Interactive Winter Chat Scene Overlay v2 (zero raw Unicode emojis, 100% procedural Canvas & Theme.key_*):
 *  - Pixel-accurate window-space alignment: snow accumulates strictly on the TOP outer rim of visible
 *    ChatMessageCell bubbles (never across text) and directly on top of the composer ("Mesaj yazin") bar.
 *  - Starts at ZERO snow on chat entry; real falling flakes land one-by-one and pile up organically
 *    over ~1-3 minutes into a tall, plush, multi-layered snowbank (up to ~24dp).
 *  - Scroll-reactive snowfall (fixed for ChatActivity reverseLayout):
 *      * Top-to-bottom swipe (dy > 0) slows snowfall smoothly, then swells density on sustained scroll;
 *      * Bottom-to-top fast swipe (dy < 0) accelerates snowfall and boosts density.
 *  - Gyroscope + high-pass accelerometer counter-wind: turning/tilting right blows snow left and vice versa;
 *    stopping movement smoothly straightens snowfall back to vertical.
 *  - Studio-grade living 2.5D procedural Snowman perched directly on top of the Send/Composer bar:
 *      * Articulated gnarled wooden twig arms with dual-tone bark lighting & 3 forked fingers,
 *      * 2.5D rotating torso & head, animated eyebrows, eyes tracking user tilt ("watching you"),
 *      * Real-time SNOWBALL THROWING (tap snowman or autonomous): scoops snow, winds up twig arm,
 *        and throws a 3D spinning snowball either straight at the screen glass (frosted melting splat)
 *        or in an arc onto a visible message bubble!
 *      * Mini grab/fling handle bar: drag & throw the snowman right off the phone edge to clear snow.
 */
public final class WinterChatSceneOverlay extends View implements SensorEventListener {
    private static final String TAG_OVERLAY = "stgram_winter_chat_scene_overlay";

    private static final int MAX_FG_FLAKES = 84;
    private static final int BASE_FG_FLAKES = 46;
    private static final int MAX_BURST_PARTICLES = 56;
    private static final int COMPOSER_BINS = 26;
    private static final int MAX_SPLATS = 3;

    private static final int BEHAVIOR_IDLE_SWAY = 0;
    private static final int BEHAVIOR_READ_CHAT = 1;
    private static final int BEHAVIOR_WATCH_USER = 2;
    private static final int BEHAVIOR_THROW_SNOWBALL = 3;

    private final ChatActivity chatActivity;
    private final Random rng = new Random();

    // Reusable window location arrays (zero per-frame allocation)
    private final int[] overlayWinLoc = new int[2];
    private final int[] tmpWinLoc = new int[2];

    // Paints
    private final Paint snowFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint snowHighlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint snowShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint flakeLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint twigPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint scarfPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint detailPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint handlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path driftPath = new Path();
    private final Path highlightPath = new Path();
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

    // Snow burst particles
    private final float[] burstX = new float[MAX_BURST_PARTICLES];
    private final float[] burstY = new float[MAX_BURST_PARTICLES];
    private final float[] burstVx = new float[MAX_BURST_PARTICLES];
    private final float[] burstVy = new float[MAX_BURST_PARTICLES];
    private final float[] burstLife = new float[MAX_BURST_PARTICLES];
    private final float[] burstRadius = new float[MAX_BURST_PARTICLES];

    // Flake-by-flake real snow accumulation (starts at 0.0 on chat entry; grows over ~1-3 minutes!)
    private final float[] composerBins = new float[COMPOSER_BINS]; // normalized 0.0 .. 1.0 (1.0 = ~25dp tall)
    private final HashMap<Integer, Float> bubbleSnowMap = new HashMap<>();
    private float globalSnowMaturity = 0.0f; // 0 -> 1 over ~120s average

    // Scroll & reactive snow physics
    private float speedFactor = 1.0f;
    private float targetSpeedFactor = 1.0f;
    private float densityBoost = 0.0f;
    private float sustainedScrollSec = 0.0f;
    private long lastScrollUptimeMs = 0L;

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

    // Snowman state & 2.5D kinematics
    private boolean snowmanPresent = true;
    private boolean snowmanFlung = false;
    private long snowmanRespawnAtMs = 0L;
    private float snowmanSpawnScale = 0.08f;

    // Real snow landing directly ON the snowman's hat & shoulders
    private float snowmanHatSnow = 0.0f;
    private float snowmanShoulderSnow = 0.0f;

    // User-placed custom snowman position (normalized 0..1; < 0 means default Send button dock)
    private float customSnowmanNormX = -1.0f;
    private float customSnowmanNormY = -1.0f;
    private boolean customPosLoaded = false;

    private float composerLeftX = 0.0f;
    private float composerRightX = 0.0f;
    private float composerTopY = 0.0f;
    private float anchorX = 0.0f;
    private float anchorY = 0.0f;
    private float snowmanX = 0.0f;
    private float snowmanY = 0.0f;
    private float flingVx = 0.0f;
    private float flingVy = 0.0f;
    private float snowmanRotationDeg = 0.0f;
    private float flingSpinDegPerSec = 0.0f;

    // Finger snow shoveling state
    private boolean shovelingSnow = false;
    private float lastShovelX = 0.0f;
    private float lastShovelY = 0.0f;

    // Night lantern & voice/music beat dance + double-tap reset
    private boolean isNightHours = false;
    private long lastHourCheckMs = 0L;
    private boolean musicPlayingNow = false;
    private long lastAudioCheckMs = 0L;
    private long lastSnowmanTapMs = 0L;

    private int behaviorState = BEHAVIOR_IDLE_SWAY;
    private float behaviorTimerSec = 2.6f;
    private float phaseTime = 0.0f;

    private float bodyYaw = -0.14f;
    private float targetBodyYaw = -0.14f;
    private float headYaw = -0.18f;
    private float targetHeadYaw = -0.18f;
    private float headPitch = 0.0f;
    private float targetHeadPitch = 0.0f;
    private float headRollDeg = 0.0f;
    private float targetHeadRollDeg = 0.0f;

    private float blinkProgress = 0.0f;
    private float nextBlinkSec = 2.5f;
    private float hopOffsetPx = 0.0f;
    private float hopVelocityPx = 0.0f;

    // Snowball throw state & flying projectile + glass splat decals
    private float throwAnimProgress = 0.0f; // 0..1 during throw wind-up & follow-through
    private boolean throwReleased = false;
    private boolean nextThrowAtScreen = true;
    private float nextAutoThrowSec = 11.0f;

    private boolean ballActive = false;
    private boolean ballAtScreen = false;
    private float ballTime = 0.0f;
    private float ballDuration = 0.62f;
    private float ballStartX = 0.0f;
    private float ballStartY = 0.0f;
    private float ballTargetX = 0.0f;
    private float ballTargetY = 0.0f;
    private int ballTargetMsgId = -1;

    // Glass screen splats (when snowman hits the viewer's screen!)
    private final float[] splatX = new float[MAX_SPLATS];
    private final float[] splatY = new float[MAX_SPLATS];
    private final float[] splatRadius = new float[MAX_SPLATS];
    private final float[] splatLife = new float[MAX_SPLATS];
    private final int[] splatSeed = new int[MAX_SPLATS];

    // Drag / fling interaction
    private boolean draggingSnowman = false;
    private float dragDownX = 0.0f;
    private float dragDownY = 0.0f;
    private float dragOffsetX = 0.0f;
    private float dragOffsetY = 0.0f;
    private boolean movedBeyondTapSlop = false;
    private VelocityTracker velocityTracker;

    private boolean listScrollHooked = false;
    private long lastFrameMs = 0L;

    // Cached visible bubble geometry for flake landing & snowball targeting
    private static final int MAX_VISIBLE_BUBBLES = 24;
    private final float[] visLeft = new float[MAX_VISIBLE_BUBBLES];
    private final float[] visRight = new float[MAX_VISIBLE_BUBBLES];
    private final float[] visTop = new float[MAX_VISIBLE_BUBBLES];
    private final int[] visMsgId = new int[MAX_VISIBLE_BUBBLES];
    private int visBubbleCount = 0;

    private final RecyclerView.OnScrollListener scrollListener = new RecyclerView.OnScrollListener() {
        @Override
        public void onScrolled(RecyclerView recyclerView, int dx, int dy) {
            if (dy == 0) {
                return;
            }
            lastScrollUptimeMs = SystemClock.uptimeMillis();
            float absDp = Math.abs(dy) / Math.max(1.0f, AndroidUtilities.density);
            // ChatActivity uses reverseLayout=true:
            //   dy > 0 -> user swiping TOP-TO-BOTTOM (yukaridan asagiya) -> SLOW DOWN snowfall!
            //   dy < 0 -> user swiping BOTTOM-TO-TOP (asagidan yukariya) -> SPEED UP snowfall!
            if (dy < 0) {
                float boost = Math.min(1.85f, absDp * 0.082f);
                targetSpeedFactor = Math.max(targetSpeedFactor, 1.22f + boost);
            } else {
                float slow = Math.min(0.68f, absDp * 0.052f);
                targetSpeedFactor = Math.min(0.95f, Math.max(0.32f, 0.84f - slow));
            }
            sustainedScrollSec = Math.min(4.2f, sustainedScrollSec + Math.min(0.42f, absDp * 0.015f));

            if (!draggingSnowman && snowmanPresent && !snowmanFlung
                    && behaviorState != BEHAVIOR_WATCH_USER && behaviorState != BEHAVIOR_THROW_SNOWBALL) {
                behaviorState = BEHAVIOR_READ_CHAT;
                behaviorTimerSec = 2.2f;
                targetHeadPitch = dy > 0 ? -0.34f : -0.46f;
                targetHeadYaw = -0.52f + rng.nextFloat() * 0.90f;
                targetBodyYaw = targetHeadYaw * 0.52f;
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

        snowHighlightPaint.setStyle(Paint.Style.STROKE);
        snowHighlightPaint.setStrokeCap(Paint.Cap.ROUND);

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
        ensureScrollHook();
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
            invalidate();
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
            float omegaY = event.values[1];
            float omegaZ = event.values[2];
            // Counter-direction wind: turning/rolling right blows snow LEFT (< 0); turning left blows snow RIGHT (> 0)
            float impulse = (-omegaY * 17.0f) + (omegaZ * 12.5f);
            if (Math.abs(impulse) > 0.42f) {
                gyroWindImpulse = Utilities.clamp(gyroWindImpulse * 0.72f + impulse * 0.58f, 38.0f, -38.0f);
                invalidate();
            }
        } else if (type == Sensor.TYPE_ACCELEROMETER && event.values.length >= 2) {
            float ax = event.values[0];
            if (!hasAccelBaseline) {
                accelBaselineX = ax;
                hasAccelBaseline = true;
            }
            accelBaselineX += (ax - accelBaselineX) * 0.055f;
            float deltaTilt = ax - accelBaselineX;
            if (Math.abs(deltaTilt) < 0.16f) {
                tiltWindTarget = 0.0f;
            } else {
                tiltWindTarget = Utilities.clamp(deltaTilt * 7.0f, 34.0f, -34.0f);
            }
            subtlePupilTiltX = Utilities.clamp(-ax * 0.14f, 0.90f, -0.90f);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    private void ensureScrollHook() {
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
    }

    private void clearAllSnow() {
        for (int i = 0; i < COMPOSER_BINS; i++) {
            composerBins[i] = 0.0f;
        }
        bubbleSnowMap.clear();
        globalSnowMaturity = 0.0f;
        snowmanHatSnow = 0.0f;
        snowmanShoulderSnow = 0.0f;
        for (int i = 0; i < MAX_SPLATS; i++) {
            splatLife[i] = 0.0f;
        }
    }

    private boolean isTouchOnShovelableSnow(float x, float y) {
        // 1. Check accumulated snowbank on the "Mesaj yazin" composer bar
        if (x >= composerLeftX - AndroidUtilities.dp(10) && x <= composerRightX + AndroidUtilities.dp(10)) {
            float snowH = sampleComposerSnowHeightPx(x);
            if (snowH > AndroidUtilities.dpf2(2.2f)
                    && y >= composerTopY - snowH - AndroidUtilities.dp(18)
                    && y <= composerTopY + AndroidUtilities.dp(12)) {
                return true;
            }
        }
        // 2. Check snowy top rims of visible message bubbles
        for (int i = 0; i < visBubbleCount; i++) {
            Float depthObj = bubbleSnowMap.get(visMsgId[i]);
            if (depthObj != null && depthObj.floatValue() > 0.08f) {
                float snowH = AndroidUtilities.dpf2(1.4f + 12.6f * depthObj.floatValue());
                if (x >= visLeft[i] - AndroidUtilities.dp(8) && x <= visRight[i] + AndroidUtilities.dp(8)
                        && y >= visTop[i] - snowH - AndroidUtilities.dp(14) && y <= visTop[i] + AndroidUtilities.dp(10)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void shovelSnowAt(float x, float y, float dx) {
        // 1. Carve composer snowbank & push displaced snow softly to the sides!
        if (x >= composerLeftX - AndroidUtilities.dp(16) && x <= composerRightX + AndroidUtilities.dp(16)
                && y >= composerTopY - AndroidUtilities.dp(44) && y <= composerTopY + AndroidUtilities.dp(22)) {
            float span = Math.max(1.0f, composerRightX - composerLeftX);
            float t = Utilities.clamp((x - composerLeftX) / span, 0.999f, 0.0f);
            int centerBin = Math.round(t * (COMPOSER_BINS - 1));
            float removedTotal = 0.0f;
            for (int b = Math.max(0, centerBin - 2); b <= Math.min(COMPOSER_BINS - 1, centerBin + 2); b++) {
                float factor = (b == centerBin) ? 0.55f : (Math.abs(b - centerBin) == 1 ? 0.35f : 0.18f);
                float cut = composerBins[b] * factor;
                if (cut > 0.005f) {
                    composerBins[b] = Math.max(0.0f, composerBins[b] - cut);
                    removedTotal += cut;
                }
            }
            if (removedTotal > 0.01f) {
                // Push a little bit of snow in the direction of finger motion like a real shovel!
                int pushDir = dx >= 0 ? 3 : -3;
                int pileBin = Utilities.clamp(centerBin + pushDir, COMPOSER_BINS - 1, 0);
                composerBins[pileBin] = Math.min(1.0f, composerBins[pileBin] + removedTotal * 0.22f);
                spawnSnowBurst(x, composerTopY - AndroidUtilities.dp(6), 6, 0.62f);
            }
        }

        // 2. Brush snow off any snowy message bubble rim touched by the finger
        for (int i = 0; i < visBubbleCount; i++) {
            Float depthObj = bubbleSnowMap.get(visMsgId[i]);
            if (depthObj != null && depthObj.floatValue() > 0.03f) {
                if (x >= visLeft[i] - AndroidUtilities.dp(12) && x <= visRight[i] + AndroidUtilities.dp(12)
                        && y >= visTop[i] - AndroidUtilities.dp(24) && y <= visTop[i] + AndroidUtilities.dp(14)) {
                    float next = Math.max(0.0f, depthObj.floatValue() - 0.35f);
                    if (next <= 0.02f) {
                        bubbleSnowMap.remove(visMsgId[i]);
                    } else {
                        bubbleSnowMap.put(visMsgId[i], next);
                    }
                    spawnSnowBurst(x, visTop[i] - AndroidUtilities.dp(3), 7, 0.58f);
                }
            }
        }
    }

    private void startSnowballThrow(boolean preferScreen) {
        if (!snowmanPresent || snowmanFlung || draggingSnowman || ballActive) {
            return;
        }
        behaviorState = BEHAVIOR_THROW_SNOWBALL;
        behaviorTimerSec = 1.45f;
        throwAnimProgress = 0.0f;
        throwReleased = false;
        nextThrowAtScreen = preferScreen;
        if (preferScreen) {
            targetBodyYaw = 0.0f;
            targetHeadYaw = 0.0f;
            targetHeadPitch = 0.05f;
            targetHeadRollDeg = -6.0f;
        } else {
            targetBodyYaw = -0.35f;
            targetHeadYaw = -0.45f;
            targetHeadPitch = -0.38f;
            targetHeadRollDeg = -5.0f;
        }
    }

    private void launchSnowballProjectile(int viewW, int viewH, float topClip) {
        ballActive = true;
        ballTime = 0.0f;
        ballStartX = snowmanX + AndroidUtilities.dp(15);
        ballStartY = snowmanY - AndroidUtilities.dp(36);
        ballTargetMsgId = -1;

        boolean canHitBubble = (!nextThrowAtScreen && visBubbleCount > 0);
        if (canHitBubble) {
            int pick = rng.nextInt(visBubbleCount);
            ballAtScreen = false;
            ballDuration = 0.68f;
            ballTargetX = visLeft[pick] + (visRight[pick] - visLeft[pick]) * (0.25f + rng.nextFloat() * 0.5f);
            ballTargetY = visTop[pick];
            ballTargetMsgId = visMsgId[pick];
        } else {
            ballAtScreen = true;
            ballDuration = 0.52f;
            ballTargetX = viewW * (0.24f + rng.nextFloat() * 0.52f);
            ballTargetY = topClip + (Math.max(topClip + AndroidUtilities.dp(120), composerTopY) - topClip) * (0.24f + rng.nextFloat() * 0.44f);
        }
        spawnSnowBurst(ballStartX, ballStartY, 8, 0.45f);
    }

    private void addGlassSplat(float x, float y) {
        int slot = 0;
        float minLife = Float.MAX_VALUE;
        for (int i = 0; i < MAX_SPLATS; i++) {
            if (splatLife[i] <= 0.01f) {
                slot = i;
                break;
            }
            if (splatLife[i] < minLife) {
                minLife = splatLife[i];
                slot = i;
            }
        }
        splatX[slot] = x;
        splatY[slot] = y;
        splatRadius[slot] = AndroidUtilities.dpf2(20.0f + rng.nextFloat() * 10.0f);
        splatLife[slot] = 3.8f;
        splatSeed[slot] = rng.nextInt(999);
    }

    private void spawnSnowBurst(float cx, float cy, int count, float power) {
        int spawned = 0;
        for (int i = 0; i < MAX_BURST_PARTICLES && spawned < count; i++) {
            if (burstLife[i] <= 0.01f) {
                double ang = rng.nextDouble() * Math.PI * 2.0;
                float spd = AndroidUtilities.dp(44 + rng.nextInt(145)) * power;
                burstX[i] = cx + (rng.nextFloat() - 0.5f) * AndroidUtilities.dp(16);
                burstY[i] = cy + (rng.nextFloat() - 0.5f) * AndroidUtilities.dp(16);
                burstVx[i] = (float) Math.cos(ang) * spd;
                burstVy[i] = (float) Math.sin(ang) * spd - AndroidUtilities.dp(52) * power;
                burstRadius[i] = AndroidUtilities.dpf2(2.0f + rng.nextFloat() * 3.5f);
                burstLife[i] = 0.55f + rng.nextFloat() * 0.45f;
                spawned++;
            }
        }
    }

    private void seedForegroundFlakes(int w, int h, float topClip) {
        if (w <= 0 || h <= 0) {
            return;
        }
        for (int i = 0; i < MAX_FG_FLAKES; i++) {
            resetFlake(i, w, h, topClip, true);
        }
        flakesSeeded = true;
    }

    private void resetFlake(int i, int w, int h, float topClip, boolean randomY) {
        flakeX[i] = rng.nextFloat() * Math.max(1, w);
        flakeY[i] = randomY
                ? (topClip + rng.nextFloat() * Math.max(1.0f, h - topClip))
                : (topClip - AndroidUtilities.dp(6 + rng.nextInt(26)));
        flakeCrystal[i] = (i % 3 == 0);
        flakeSize[i] = flakeCrystal[i]
                ? AndroidUtilities.dpf2(3.8f + rng.nextFloat() * 3.6f)
                : AndroidUtilities.dpf2(1.8f + rng.nextFloat() * 2.4f);
        flakeSpeed[i] = AndroidUtilities.dpf2(34.0f + rng.nextFloat() * 48.0f);
        flakePhase[i] = rng.nextFloat() * 6.283f;
        flakeAlpha[i] = 0.48f + rng.nextFloat() * 0.44f;
    }

    private boolean hitTestSnowmanOrBar(float x, float y) {
        if (!snowmanPresent || snowmanFlung || anchorY <= 0) {
            return false;
        }
        float left = snowmanX - AndroidUtilities.dp(42);
        float right = snowmanX + AndroidUtilities.dp(42);
        float top = snowmanY - AndroidUtilities.dp(92);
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
            // Check tap-to-wipe on any active glass snowball splat first
            for (int i = 0; i < MAX_SPLATS; i++) {
                if (splatLife[i] > 0.05f && Math.hypot(x - splatX[i], y - splatY[i]) <= splatRadius[i] * 1.15f) {
                    spawnSnowBurst(splatX[i], splatY[i], 14, 0.72f);
                    splatLife[i] = 0.0f;
                    invalidate();
                    return true;
                }
            }
            if (hitTestSnowmanOrBar(x, y)) {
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
            if (isTouchOnShovelableSnow(x, y)) {
                shovelingSnow = true;
                lastShovelX = x;
                lastShovelY = y;
                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                shovelSnowAt(x, y, 0.0f);
                invalidate();
                return true;
            }
            return false;
        }

        if (shovelingSnow) {
            if (action == MotionEvent.ACTION_MOVE) {
                float dx = x - lastShovelX;
                if (Math.hypot(dx, y - lastShovelY) > AndroidUtilities.dp(3)) {
                    shovelSnowAt(x, y, dx);
                    lastShovelX = x;
                    lastShovelY = y;
                    invalidate();
                }
                return true;
            }
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                shovelingSnow = false;
                return true;
            }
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
            if (!movedBeyondTapSlop && Math.hypot(dx, dy) > AndroidUtilities.dp(8)) {
                movedBeyondTapSlop = true;
                // Shake loose snow off hat & shoulders when picked up!
                if (snowmanHatSnow > 0.15f || snowmanShoulderSnow > 0.15f) {
                    spawnSnowBurst(snowmanX, snowmanY - AndroidUtilities.dp(62), 10, 0.5f);
                    snowmanHatSnow *= 0.45f;
                    snowmanShoulderSnow *= 0.45f;
                }
            }
            if (movedBeyondTapSlop) {
                int w = getWidth();
                int h = getHeight();
                float minX = AndroidUtilities.dp(26);
                float maxX = Math.max(minX, w - AndroidUtilities.dp(26));
                float minY = AndroidUtilities.dp(88);
                float maxY = Math.max(minY, h - AndroidUtilities.dp(18));
                snowmanX = Utilities.clamp(x + dragOffsetX, maxX, minX);
                snowmanY = Utilities.clamp(y + dragOffsetY, maxY, minY);
                snowmanRotationDeg = Utilities.clamp(dx * 0.12f, 24.0f, -24.0f);
            }
            invalidate();
            return true;
        }

        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            float vx = 0.0f;
            float vy = 0.0f;
            if (velocityTracker != null) {
                velocityTracker.computeCurrentVelocity(1000, AndroidUtilities.dp(3400));
                vx = velocityTracker.getXVelocity();
                vy = velocityTracker.getYVelocity();
            }
            recycleVelocityTracker();
            draggingSnowman = false;

            int w = getWidth();
            int h = getHeight();
            float speed = (float) Math.hypot(vx, vy);

            if (!movedBeyondTapSlop) {
                long nowTap = SystemClock.uptimeMillis();
                if (customSnowmanNormX >= 0.0f && (nowTap - lastSnowmanTapMs) < 380L) {
                    // Double-tap resets custom snowman placement smoothly back to the Send button!
                    customSnowmanNormX = -1.0f;
                    customSnowmanNormY = -1.0f;
                    Settings.setSnowmanPos(-1.0f, -1.0f);
                    hopVelocityPx = -AndroidUtilities.dp(150);
                    spawnSnowBurst(snowmanX, snowmanY - AndroidUtilities.dp(24), 16, 0.7f);
                    lastSnowmanTapMs = 0L;
                } else {
                    lastSnowmanTapMs = nowTap;
                    // Tap snowman -> hops happily, shakes a little hat snow, locks eyes on user & throws a snowball!
                    hopVelocityPx = -AndroidUtilities.dp(140);
                    if (snowmanHatSnow > 0.12f) {
                        spawnSnowBurst(snowmanX, snowmanY - AndroidUtilities.dp(64), 8, 0.45f);
                        snowmanHatSnow *= 0.6f;
                    }
                    startSnowballThrow(rng.nextInt(100) < 68);
                    spawnSnowBurst(snowmanX, snowmanY - AndroidUtilities.dp(20), 10, 0.55f);
                }
            } else if (speed > AndroidUtilities.dp(1150)) {
                // Only an explicit VERY FAST flick flings it off-screen — bringing it near edges NEVER makes it vanish!
                snowmanFlung = true;
                flingVx = vx * 1.12f;
                flingVy = vy * 1.05f - AndroidUtilities.dp(95);
                flingSpinDegPerSec = (vx >= 0 ? 1.0f : -1.0f) * (360.0f + Math.min(540.0f, speed * 0.25f));
                clearAllSnow();
                snowmanRespawnAtMs = SystemClock.uptimeMillis() + 30000L;
                spawnSnowBurst(snowmanX, snowmanY - AndroidUtilities.dp(28), 32, 1.2f);
                try {
                    performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                } catch (Throwable ignored) {}
            } else {
                // Drop ANYWHERE on screen -> stays right where the user placed it and remembers across chats!
                snowmanRotationDeg = 0.0f;
                hopVelocityPx = -AndroidUtilities.dp(75);
                if (w > 0 && h > 0) {
                    // If placed very close to the Send button default spot, snap cleanly to auto-dock
                    float defaultX = w - AndroidUtilities.dp(44);
                    if (Math.hypot(snowmanX - defaultX, snowmanY - composerTopY) < AndroidUtilities.dp(34)) {
                        customSnowmanNormX = -1.0f;
                        customSnowmanNormY = -1.0f;
                    } else {
                        customSnowmanNormX = Utilities.clamp(snowmanX / (float) w, 0.94f, 0.06f);
                        customSnowmanNormY = Utilities.clamp(snowmanY / (float) h, 0.95f, 0.14f);
                    }
                    Settings.setSnowmanPos(customSnowmanNormX, customSnowmanNormY);
                }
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
        ensureScrollHook();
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

        getLocationInWindow(overlayWinLoc);
        float topClip = resolveTopClipY();
        resolveComposerGeometry(w, h, topClip);
        collectVisibleBubbles(topClip);

        if (!flakesSeeded) {
            seedForegroundFlakes(w, h, topClip);
        }

        long now = SystemClock.uptimeMillis();
        float dt = (lastFrameMs == 0L) ? 0.016f : Math.min(0.05f, Math.max(0.004f, (now - lastFrameMs) / 1000.0f));
        lastFrameMs = now;
        phaseTime += dt;

        updatePhysicsAndAI(dt, now, w, h, topClip);

        // 1. Frosted plush snowdrifts on TOP outer rim of visible message bubbles
        drawMessageBubbleSnowCaps(canvas, w, topClip);

        // 2. Real flake-accumulated snowbank right on TOP of the "Mesaj yazin" composer bar
        drawComposerSnowbank(canvas);

        // 3. Foreground snow falling gently over messages & landing flake-by-flake
        drawForegroundSnowfall(canvas, dt, w, h, topClip);

        // 4. Living 2.5D studio Snowman perched directly on top of the Send button / composer bar
        if (snowmanPresent) {
            drawLivingSnowmanAndBar(canvas);
        }

        // 5. Flying thrown snowball + melting glass splats
        drawSnowballAndSplats(canvas, dt, w, h);

        // 6. Snow burst puff particles
        drawSnowBursts(canvas, dt);

        if (getWindowVisibility() == View.VISIBLE) {
            postInvalidateOnAnimation();
        }
    }

    private float resolveTopClipY() {
        float topClip = 0.0f;
        try {
            ActionBar ab = chatActivity.getActionBar();
            if (ab != null && ab.getVisibility() == View.VISIBLE && ab.getHeight() > 0) {
                ab.getLocationInWindow(tmpWinLoc);
                topClip = Math.max(topClip, (tmpWinLoc[1] - overlayWinLoc[1]) + ab.getHeight());
            }
            RecyclerListView listView = chatActivity.getChatListView();
            if (listView != null && listView.getVisibility() == View.VISIBLE) {
                listView.getLocationInWindow(tmpWinLoc);
                float listTop = (tmpWinLoc[1] - overlayWinLoc[1]) + listView.getPaddingTop();
                if (listTop > topClip && listTop < getHeight() * 0.45f) {
                    topClip = listTop;
                }
            }
        } catch (Throwable ignored) {}
        return Math.max(0.0f, topClip);
    }

    private void resolveComposerGeometry(int viewW, int viewH, float topClip) {
        composerLeftX = AndroidUtilities.dp(12);
        composerRightX = viewW - AndroidUtilities.dp(12);
        composerTopY = viewH - AndroidUtilities.dp(56);
        anchorX = viewW - AndroidUtilities.dp(44);

        try {
            ChatActivityEnterView enterView = chatActivity.getChatActivityEnterView();
            if (enterView != null && enterView.getVisibility() == View.VISIBLE) {
                EditTextCaption editField = enterView.getEditField();
                if (editField != null && editField.getVisibility() == View.VISIBLE && editField.getHeight() > 0) {
                    editField.getLocationInWindow(tmpWinLoc);
                    float editTop = (tmpWinLoc[1] - overlayWinLoc[1]) - AndroidUtilities.dp(5);
                    if (editTop > topClip + AndroidUtilities.dp(40) && editTop < viewH - AndroidUtilities.dp(20)) {
                        composerTopY = editTop;
                    }
                } else if (enterView.getHeight() > 0) {
                    enterView.getLocationInWindow(tmpWinLoc);
                    float evTop = (tmpWinLoc[1] - overlayWinLoc[1]) + AndroidUtilities.dp(4);
                    if (evTop > topClip + AndroidUtilities.dp(40) && evTop < viewH - AndroidUtilities.dp(20)) {
                        composerTopY = evTop;
                    }
                }

                View sendBtn = enterView.getSendButton();
                if (sendBtn != null && sendBtn.getVisibility() == View.VISIBLE && sendBtn.getWidth() > 0) {
                    sendBtn.getLocationInWindow(tmpWinLoc);
                    float sendCenterX = (tmpWinLoc[0] - overlayWinLoc[0]) + sendBtn.getWidth() * 0.5f;
                    float sendTopY = (tmpWinLoc[1] - overlayWinLoc[1]);
                    if (sendCenterX > AndroidUtilities.dp(44) && sendCenterX < viewW - AndroidUtilities.dp(16)) {
                        anchorX = Math.min(viewW - AndroidUtilities.dp(42), sendCenterX);
                    }
                    if (sendTopY > topClip + AndroidUtilities.dp(40) && sendTopY < composerTopY + AndroidUtilities.dp(12)) {
                        composerTopY = Math.min(composerTopY, sendTopY);
                    }
                }
            }
        } catch (Throwable ignored) {}

        if (!customPosLoaded) {
            customSnowmanNormX = Settings.getSnowmanPosX();
            customSnowmanNormY = Settings.getSnowmanPosY();
            customPosLoaded = true;
        }

        // Lift snowman base smoothly on top of composer snowbank when docked, or honor user's custom position anywhere on screen!
        if (customSnowmanNormX >= 0.0f && customSnowmanNormY >= 0.0f) {
            float minX = AndroidUtilities.dp(28);
            float maxX = Math.max(minX, viewW - AndroidUtilities.dp(28));
            float minY = Math.max(topClip + AndroidUtilities.dp(74), AndroidUtilities.dp(88));
            float maxY = Math.max(minY, composerTopY + AndroidUtilities.dp(2));
            anchorX = Utilities.clamp(customSnowmanNormX * viewW, maxX, minX);
            float desiredY = Utilities.clamp(customSnowmanNormY * viewH, maxY, minY);
            // If placed right along the composer bar, still rise with the snowbank!
            if (Math.abs(desiredY - composerTopY) < AndroidUtilities.dp(20)) {
                float localSnowHeight = sampleComposerSnowHeightPx(anchorX);
                anchorY = composerTopY - localSnowHeight * 0.72f + AndroidUtilities.dp(2);
            } else {
                anchorY = desiredY;
            }
        } else {
            float localSnowHeight = sampleComposerSnowHeightPx(anchorX);
            anchorY = composerTopY - localSnowHeight * 0.72f + AndroidUtilities.dp(2);
        }
    }

    private void collectVisibleBubbles(float topClip) {
        visBubbleCount = 0;
        RecyclerListView listView = chatActivity.getChatListView();
        if (listView == null || listView.getChildCount() == 0) {
            return;
        }
        int childCount = listView.getChildCount();
        for (int i = 0; i < childCount && visBubbleCount < MAX_VISIBLE_BUBBLES; i++) {
            View child = listView.getChildAt(i);
            if (!(child instanceof ChatMessageCell) || child.getVisibility() != View.VISIBLE || child.getAlpha() < 0.25f) {
                continue;
            }
            ChatMessageCell cell = (ChatMessageCell) child;
            cell.getLocationInWindow(tmpWinLoc);
            float cellLeftWin = tmpWinLoc[0] - overlayWinLoc[0];
            float cellTopWin = tmpWinLoc[1] - overlayWinLoc[1];

            float bTop = cellTopWin + cell.getBackgroundDrawableTop();
            if (bTop < topClip + AndroidUtilities.dp(6) || bTop > composerTopY - AndroidUtilities.dp(14)) {
                continue;
            }
            float bLeft = cellLeftWin + cell.getBackgroundDrawableLeft() + AndroidUtilities.dp(8);
            float bRight = cellLeftWin + cell.getBackgroundDrawableRight() - AndroidUtilities.dp(8);
            if (bRight - bLeft < AndroidUtilities.dp(44)) {
                continue;
            }
            int msgId = (cell.getMessageObject() != null) ? cell.getMessageObject().getId() : (100000 + i);
            visLeft[visBubbleCount] = bLeft;
            visRight[visBubbleCount] = bRight;
            visTop[visBubbleCount] = bTop;
            visMsgId[visBubbleCount] = msgId;
            visBubbleCount++;
        }
    }

    private float sampleComposerSnowHeightPx(float x) {
        float span = Math.max(1.0f, composerRightX - composerLeftX);
        float t = Utilities.clamp((x - composerLeftX) / span, 0.999f, 0.0f);
        int bin = (int) (t * (COMPOSER_BINS - 1));
        return composerBins[bin] * AndroidUtilities.dpf2(24.0f);
    }

    private void depositComposerSnowAt(float x, float amount) {
        float span = Math.max(1.0f, composerRightX - composerLeftX);
        float t = Utilities.clamp((x - composerLeftX) / span, 0.999f, 0.0f);
        int bin = Math.round(t * (COMPOSER_BINS - 1));
        // Soft Gaussian-like spread across 3 neighboring bins so drifts look organic & fluffy
        composerBins[bin] = Math.min(1.0f, composerBins[bin] + amount);
        if (bin > 0) {
            composerBins[bin - 1] = Math.min(1.0f, composerBins[bin - 1] + amount * 0.55f);
        }
        if (bin < COMPOSER_BINS - 1) {
            composerBins[bin + 1] = Math.min(1.0f, composerBins[bin + 1] + amount * 0.55f);
        }
        if (bin > 1) {
            composerBins[bin - 2] = Math.min(1.0f, composerBins[bin - 2] + amount * 0.22f);
        }
        if (bin < COMPOSER_BINS - 2) {
            composerBins[bin + 2] = Math.min(1.0f, composerBins[bin + 2] + amount * 0.22f);
        }
    }

    private void depositBubbleSnow(int msgId, float amount) {
        Float prev = bubbleSnowMap.get(msgId);
        float cur = (prev != null) ? prev.floatValue() : 0.0f;
        float next = Math.min(1.0f, cur + amount);
        if (bubbleSnowMap.size() > 140) {
            bubbleSnowMap.clear();
        }
        bubbleSnowMap.put(msgId, next);
    }

    private void updatePhysicsAndAI(float dt, long now, int w, int h, float topClip) {
        // Periodic night-lantern (20:00-06:59) & voice/music playback check
        if (now - lastHourCheckMs > 30000L || lastHourCheckMs == 0L) {
            lastHourCheckMs = now;
            try {
                int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
                isNightHours = (hour >= 20 || hour < 7);
            } catch (Throwable ignored) {}
        }
        if (now - lastAudioCheckMs > 350L || lastAudioCheckMs == 0L) {
            lastAudioCheckMs = now;
            try {
                MediaController mc = MediaController.getInstance();
                musicPlayingNow = (mc != null && mc.getPlayingMessageObject() != null && !mc.isMessagePaused());
            } catch (Throwable ignored) {
                musicPlayingNow = false;
            }
        }

        // Scroll speed & delayed density surge
        boolean recentlyScrolled = (now - lastScrollUptimeMs) < 340L;
        if (!recentlyScrolled) {
            targetSpeedFactor += (1.0f - targetSpeedFactor) * Math.min(1.0f, dt * 2.6f);
            sustainedScrollSec = Math.max(0.0f, sustainedScrollSec - dt * 0.70f);
        }
        speedFactor += (targetSpeedFactor - speedFactor) * Math.min(1.0f, dt * 7.5f);

        float targetDensityBoost = 0.0f;
        if (sustainedScrollSec > 0.68f) {
            targetDensityBoost = Utilities.clamp((sustainedScrollSec - 0.68f) * 0.44f, 0.90f, 0.0f);
        }
        densityBoost += (targetDensityBoost - densityBoost) * Math.min(1.0f, dt * (targetDensityBoost > densityBoost ? 2.5f : 1.0f));

        // Gyroscope & tilt counter-wind with auto-straighten when phone is still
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

        SnowflakesEffect.setReactivePhysics(speedFactor, densityBoost, windX);

        // Track overall snow maturity (~1-3 minutes: 0.0 -> 1.0 over ~135s)
        globalSnowMaturity = Math.min(1.0f, globalSnowMaturity + dt * (1.0f / 135.0f) * (1.0f + densityBoost * 0.65f));

        // Gentle relaxation smoothing between adjacent composer snow bins so snowbank looks plush
        for (int i = 1; i < COMPOSER_BINS - 1; i++) {
            float avg = (composerBins[i - 1] + composerBins[i] + composerBins[i + 1]) / 3.0f;
            composerBins[i] += (avg - composerBins[i]) * Math.min(0.25f, dt * 1.4f);
        }

        if (!snowmanPresent) {
            if (now >= snowmanRespawnAtMs && snowmanRespawnAtMs > 0L) {
                snowmanPresent = true;
                snowmanFlung = false;
                snowmanSpawnScale = 0.06f;
                snowmanX = anchorX;
                snowmanY = anchorY;
                snowmanRotationDeg = 0.0f;
                behaviorState = BEHAVIOR_WATCH_USER;
                behaviorTimerSec = 3.8f;
                targetBodyYaw = 0.0f;
                targetHeadYaw = 0.0f;
                targetHeadPitch = 0.05f;
                spawnSnowBurst(anchorX, anchorY - AndroidUtilities.dp(16), 14, 0.65f);
            }
            return;
        }

        if (snowmanX == 0.0f && snowmanY == 0.0f) {
            snowmanX = anchorX;
            snowmanY = anchorY;
        }
        snowmanSpawnScale += (1.0f - snowmanSpawnScale) * Math.min(1.0f, dt * 5.5f);

        if (snowmanFlung) {
            snowmanX += flingVx * dt;
            snowmanY += flingVy * dt;
            flingVy += AndroidUtilities.dp(900) * dt;
            snowmanRotationDeg += flingSpinDegPerSec * dt;
            if (snowmanX < -AndroidUtilities.dp(120) || snowmanX > w + AndroidUtilities.dp(120)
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
            hopVelocityPx += AndroidUtilities.dp(540) * dt;
            if (hopOffsetPx > 0.0f) {
                hopOffsetPx = 0.0f;
                hopVelocityPx = 0.0f;
            }
        }

        // Blink timer
        nextBlinkSec -= dt;
        if (nextBlinkSec <= 0.0f) {
            blinkProgress = 1.0f;
            nextBlinkSec = 2.3f + rng.nextFloat() * 3.8f;
        }
        if (blinkProgress > 0.0f) {
            blinkProgress = Math.max(0.0f, blinkProgress - dt * 6.8f);
        }

        // Snowball throw animation progression
        if (behaviorState == BEHAVIOR_THROW_SNOWBALL) {
            throwAnimProgress += dt * 1.45f;
            if (!throwReleased && throwAnimProgress >= 0.48f) {
                throwReleased = true;
                launchSnowballProjectile(w, h, topClip);
            }
            if (throwAnimProgress >= 1.15f) {
                behaviorState = BEHAVIOR_WATCH_USER;
                behaviorTimerSec = 2.6f;
                targetBodyYaw = 0.0f;
                targetHeadYaw = 0.0f;
                targetHeadPitch = 0.05f;
                targetHeadRollDeg = 6.0f;
            }
        } else if (!draggingSnowman) {
            // Autonomous playful snowball throw timer
            nextAutoThrowSec -= dt;
            if (nextAutoThrowSec <= 0.0f && !ballActive && globalSnowMaturity > 0.08f) {
                nextAutoThrowSec = 13.0f + rng.nextFloat() * 12.0f;
                startSnowballThrow(rng.nextInt(100) < 55);
            } else {
                behaviorTimerSec -= dt;
                if (behaviorTimerSec <= 0.0f) {
                    int roll = rng.nextInt(100);
                    if (roll < 42) {
                        // Watch YOU dead-center
                        behaviorState = BEHAVIOR_WATCH_USER;
                        behaviorTimerSec = 3.4f + rng.nextFloat() * 2.6f;
                        targetBodyYaw = 0.0f;
                        targetHeadYaw = 0.0f;
                        targetHeadPitch = 0.06f;
                        targetHeadRollDeg = (rng.nextBoolean() ? 1.0f : -1.0f) * (5.0f + rng.nextFloat() * 5.0f);
                    } else if (roll < 78) {
                        // Read messages up in chat
                        behaviorState = BEHAVIOR_READ_CHAT;
                        behaviorTimerSec = 2.5f + rng.nextFloat() * 2.4f;
                        targetHeadYaw = -0.68f + rng.nextFloat() * 1.15f;
                        targetBodyYaw = targetHeadYaw * 0.56f;
                        targetHeadPitch = -0.28f - rng.nextFloat() * 0.34f;
                        targetHeadRollDeg = targetHeadYaw * 6.0f;
                    } else {
                        behaviorState = BEHAVIOR_IDLE_SWAY;
                        behaviorTimerSec = 2.0f + rng.nextFloat() * 2.2f;
                        targetBodyYaw = (rng.nextFloat() - 0.5f) * 0.45f;
                        targetHeadYaw = targetBodyYaw + (rng.nextFloat() - 0.5f) * 0.35f;
                        targetHeadPitch = -0.04f;
                        targetHeadRollDeg = 0.0f;
                        if (rng.nextInt(3) == 0) {
                            hopVelocityPx = -AndroidUtilities.dp(80);
                        }
                    }
                }
            }
        }

        float desiredHeadYaw = targetHeadYaw;
        if (behaviorState == BEHAVIOR_WATCH_USER) {
            desiredHeadYaw = Utilities.clamp(subtlePupilTiltX * 0.28f, 0.30f, -0.30f);
        } else if (Math.abs(windX) > 6.0f) {
            desiredHeadYaw = Utilities.clamp(targetHeadYaw + (windX / 48.0f), 0.92f, -0.92f);
        }

        bodyYaw += (targetBodyYaw - bodyYaw) * Math.min(1.0f, dt * 4.0f);
        headYaw += (desiredHeadYaw - headYaw) * Math.min(1.0f, dt * 5.4f);
        headPitch += (targetHeadPitch - headPitch) * Math.min(1.0f, dt * 5.0f);
        headRollDeg += (targetHeadRollDeg - headRollDeg) * Math.min(1.0f, dt * 4.6f);
    }

    private void drawMessageBubbleSnowCaps(Canvas canvas, int viewW, float topClip) {
        if (visBubbleCount == 0 || bubbleSnowMap.isEmpty()) {
            return;
        }
        int baseSnow = ColorUtils.blendARGB(Color.WHITE, Theme.getColor(Theme.key_windowBackgroundWhite), 0.05f);
        int frostShadow = ColorUtils.blendARGB(Color.rgb(172, 200, 228), Theme.getColor(Theme.key_windowBackgroundWhiteBlueText), 0.18f);

        int save = canvas.save();
        canvas.clipRect(0, topClip, viewW, composerTopY);

        for (int i = 0; i < visBubbleCount; i++) {
            Float depthObj = bubbleSnowMap.get(visMsgId[i]);
            if (depthObj == null || depthObj.floatValue() <= 0.015f) {
                continue;
            }
            float depth = depthObj.floatValue(); // 0 .. 1.0 over 1-3 minutes
            float bLeft = visLeft[i];
            float bRight = visRight[i];
            float bTop = visTop[i];

            // Plush snow mound sitting strictly ABOVE the bubble's top rim (never covering message text!)
            float thickness = AndroidUtilities.dpf2(1.4f + 12.6f * depth);
            int alpha = (int) (242 * Utilities.clamp(depth * 2.2f, 1.0f, 0.0f));

            buildOrganicBubbleSnowPath(driftPath, bLeft, bRight, bTop, thickness, visMsgId[i]);

            snowShadowPaint.setColor(ColorUtils.setAlphaComponent(frostShadow, (int) (alpha * 0.50f)));
            canvas.save();
            canvas.translate(0, AndroidUtilities.dpf2(1.4f));
            canvas.drawPath(driftPath, snowShadowPaint);
            canvas.restore();

            snowFillPaint.setColor(ColorUtils.setAlphaComponent(baseSnow, alpha));
            canvas.drawPath(driftPath, snowFillPaint);
        }
        canvas.restoreToCount(save);
    }

    private void buildOrganicBubbleSnowPath(Path out, float left, float right, float topRimY, float thickness, int seed) {
        out.reset();
        float span = right - left;
        int humps = Math.max(2, Math.min(6, (int) (span / AndroidUtilities.dp(46))));
        float step = span / humps;
        // Bottom edge hugs the exact top rim (+1.8dp max overlap) so message text inside is NEVER obscured!
        float baseEdgeY = topRimY + AndroidUtilities.dpf2(1.6f);

        out.moveTo(left, baseEdgeY);
        for (int h = 0; h < humps; h++) {
            float x0 = left + h * step;
            float x1 = x0 + step;
            float xm = (x0 + x1) * 0.5f;
            float wave = 0.68f + 0.38f * (float) Math.sin((seed * 1.37f) + h * 2.25f);
            float crestY = topRimY - thickness * wave;
            out.quadTo(xm, crestY, x1, topRimY - thickness * 0.24f);
        }
        out.quadTo(right + AndroidUtilities.dpf2(1.5f), baseEdgeY, right - AndroidUtilities.dpf2(2.0f), baseEdgeY);
        out.lineTo(left, baseEdgeY);
        out.close();
    }

    private void drawComposerSnowbank(Canvas canvas) {
        float maxBin = 0.0f;
        for (int i = 0; i < COMPOSER_BINS; i++) {
            if (composerBins[i] > maxBin) {
                maxBin = composerBins[i];
            }
        }
        if (maxBin <= 0.012f) {
            return;
        }
        float span = Math.max(1.0f, composerRightX - composerLeftX);
        float step = span / (COMPOSER_BINS - 1);
        float maxSnowPx = AndroidUtilities.dpf2(25.0f);
        float baseLineY = composerTopY + AndroidUtilities.dpf2(3.0f);

        driftPath.reset();
        highlightPath.reset();

        float firstX = composerLeftX;
        float firstY = composerTopY - composerBins[0] * maxSnowPx;
        driftPath.moveTo(firstX, baseLineY);
        driftPath.lineTo(firstX, firstY);
        highlightPath.moveTo(firstX, firstY);

        for (int i = 0; i < COMPOSER_BINS - 1; i++) {
            float x0 = composerLeftX + i * step;
            float y0 = composerTopY - composerBins[i] * maxSnowPx;
            float x1 = composerLeftX + (i + 1) * step;
            float y1 = composerTopY - composerBins[i + 1] * maxSnowPx;
            float mx = (x0 + x1) * 0.5f;
            float my = (y0 + y1) * 0.5f;
            driftPath.quadTo(x0, y0, mx, my);
            highlightPath.quadTo(x0, y0, mx, my);
        }
        float lastX = composerRightX;
        float lastY = composerTopY - composerBins[COMPOSER_BINS - 1] * maxSnowPx;
        driftPath.lineTo(lastX, lastY);
        driftPath.lineTo(lastX, baseLineY);
        driftPath.close();
        highlightPath.lineTo(lastX, lastY);

        int alpha = (int) (244 * Utilities.clamp(maxBin * 3.0f, 1.0f, 0.0f));
        int snowTopColor = Color.rgb(252, 254, 255);
        int snowBaseShade = Color.rgb(206, 224, 242);

        snowShadowPaint.setColor(ColorUtils.setAlphaComponent(snowBaseShade, (int) (alpha * 0.65f)));
        canvas.save();
        canvas.translate(0, AndroidUtilities.dpf2(2.0f));
        canvas.drawPath(driftPath, snowShadowPaint);
        canvas.restore();

        snowFillPaint.setColor(ColorUtils.setAlphaComponent(snowTopColor, alpha));
        canvas.drawPath(driftPath, snowFillPaint);

        snowHighlightPaint.setColor(ColorUtils.setAlphaComponent(Color.WHITE, alpha));
        snowHighlightPaint.setStrokeWidth(AndroidUtilities.dpf2(1.4f));
        canvas.drawPath(highlightPath, snowHighlightPaint);
    }

    private void drawForegroundSnowfall(Canvas canvas, float dt, int w, int h, float topClip) {
        int activeCount = Math.min(MAX_FG_FLAKES, BASE_FG_FLAKES + Math.round((MAX_FG_FLAKES - BASE_FG_FLAKES) * (densityBoost / 0.90f)));
        int flakeTint = ColorUtils.blendARGB(Color.WHITE, Theme.getColor(Theme.key_windowBackgroundWhiteBlueText), Theme.isCurrentThemeDark() ? 0.06f : 0.22f);

        int save = canvas.save();
        canvas.clipRect(0, topClip, w, h);

        float lateralPxPerSec = windX * AndroidUtilities.dpf2(8.8f);
        for (int i = 0; i < activeCount; i++) {
            float prevY = flakeY[i];
            flakePhase[i] += dt * (1.5f + (i % 4) * 0.35f);
            float sway = (float) Math.sin(flakePhase[i]) * AndroidUtilities.dpf2(10.0f);
            flakeX[i] += (sway + lateralPxPerSec) * dt;
            flakeY[i] += flakeSpeed[i] * speedFactor * dt;

            if (flakeX[i] < -AndroidUtilities.dp(12)) {
                flakeX[i] += w + AndroidUtilities.dp(24);
            } else if (flakeX[i] > w + AndroidUtilities.dp(12)) {
                flakeX[i] -= w + AndroidUtilities.dp(24);
            }

            // 1. Check flake-by-flake landing on visible message bubble top rims!
            boolean landed = false;
            if (visBubbleCount > 0 && flakeY[i] > topClip + AndroidUtilities.dp(6)) {
                for (int b = 0; b < visBubbleCount; b++) {
                    if (prevY <= visTop[b] && flakeY[i] >= visTop[b]
                            && flakeX[i] >= visLeft[b] && flakeX[i] <= visRight[b]) {
                        // ~24% of flakes crossing a bubble top stick & grow that bubble's snowdrift
                        if ((i + b) % 4 == 0) {
                            depositBubbleSnow(visMsgId[b], 0.022f);
                            landed = true;
                            break;
                        }
                    }
                }
            }

            // 1.5 Check flake-by-flake landing directly ON TOP of the Snowman's hat & shoulders ("karlar uzerine konsun")!
            if (!landed && snowmanPresent && !snowmanFlung) {
                float hatTopY = snowmanY + hopOffsetPx - AndroidUtilities.dp(72);
                float shoulderY = snowmanY + hopOffsetPx - AndroidUtilities.dp(42);
                if (Math.abs(flakeX[i] - snowmanX) < AndroidUtilities.dp(15)
                        && prevY <= hatTopY + AndroidUtilities.dp(4) && flakeY[i] >= hatTopY - AndroidUtilities.dp(2)) {
                    snowmanHatSnow = Math.min(1.0f, snowmanHatSnow + 0.055f);
                    spawnSnowBurst(flakeX[i], hatTopY, 2, 0.25f);
                    landed = true;
                } else if (Math.abs(flakeX[i] - snowmanX) < AndroidUtilities.dp(22)
                        && prevY <= shoulderY + AndroidUtilities.dp(4) && flakeY[i] >= shoulderY - AndroidUtilities.dp(2)) {
                    snowmanShoulderSnow = Math.min(1.0f, snowmanShoulderSnow + 0.045f);
                    spawnSnowBurst(flakeX[i], shoulderY, 2, 0.22f);
                    landed = true;
                }
            }

            // 2. Check flake-by-flake landing directly onto the "Mesaj yazin" composer bar!
            if (!landed && flakeX[i] >= composerLeftX && flakeX[i] <= composerRightX) {
                float surfaceY = composerTopY - sampleComposerSnowHeightPx(flakeX[i]);
                if (prevY <= surfaceY + AndroidUtilities.dp(4) && flakeY[i] >= surfaceY) {
                    // Calibrated so continuous snowfall builds a big 24dp snowbank in ~1-3 minutes!
                    depositComposerSnowAt(flakeX[i], 0.0044f * (1.0f + densityBoost * 0.4f));
                    landed = true;
                }
            }

            if (landed || flakeY[i] > h + AndroidUtilities.dp(12)) {
                resetFlake(i, w, h, topClip, false);
                continue;
            }

            int a = (int) (255 * flakeAlpha[i]);
            if (flakeCrystal[i]) {
                flakeLinePaint.setColor(ColorUtils.setAlphaComponent(flakeTint, a));
                flakeLinePaint.setStrokeWidth(AndroidUtilities.dpf2(1.2f));
                drawSixBranchCrystal(canvas, flakeX[i], flakeY[i], flakeSize[i], flakePhase[i] * 0.38f);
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
        int accentLight = ColorUtils.blendARGB(accentColor, Color.WHITE, 0.30f);
        int accentDark = ColorUtils.blendARGB(accentColor, Color.BLACK, 0.30f);

        int snowBright = Color.rgb(254, 255, 255);
        int snowMid = Color.rgb(228, 240, 250);
        int snowShade = Color.rgb(174, 198, 222);
        int barkDark = Color.rgb(88, 54, 34);
        int barkLight = Color.rgb(138, 92, 60);
        int coalColor = Color.rgb(28, 33, 40);
        int carrotDark = Color.rgb(228, 96, 24);
        int carrotLight = Color.rgb(255, 158, 56);

        float breath = (float) Math.sin(phaseTime * (musicPlayingNow ? 7.8f : 2.6f));
        float musicBobY = musicPlayingNow ? Math.abs((float) Math.sin(phaseTime * 6.4f)) * (-AndroidUtilities.dpf2(3.6f)) : 0.0f;
        float swayX = draggingSnowman ? 0.0f : ((float) Math.sin(phaseTime * (musicPlayingNow ? 3.2f : 1.55f)) * AndroidUtilities.dpf2(musicPlayingNow ? 3.2f : 1.8f) + windX * AndroidUtilities.dpf2(0.16f));
        float watchZoom = (behaviorState == BEHAVIOR_WATCH_USER && !draggingSnowman && !snowmanFlung) ? 1.06f : 1.0f;

        canvas.save();
        canvas.translate(snowmanX + swayX, snowmanY + hopOffsetPx + musicBobY);
        canvas.rotate(snowmanRotationDeg);
        canvas.scale(scale * watchZoom, scale * watchZoom);

        // Sleek translucent mini fling handle bar directly under snowman base
        if (!snowmanFlung) {
            float barW = AndroidUtilities.dpf2(36.0f);
            float barH = AndroidUtilities.dpf2(5.2f);
            tmpRect.set(-barW * 0.5f, AndroidUtilities.dpf2(2.5f), barW * 0.5f, AndroidUtilities.dpf2(2.5f) + barH);
            handlePaint.setColor(ColorUtils.setAlphaComponent(accentColor, draggingSnowman ? 245 : 175));
            canvas.drawRoundRect(tmpRect, barH * 0.5f, barH * 0.5f, handlePaint);
            handlePaint.setColor(ColorUtils.setAlphaComponent(Color.WHITE, 220));
            for (int d = -1; d <= 1; d++) {
                canvas.drawCircle(d * AndroidUtilities.dpf2(5.5f), tmpRect.centerY(), AndroidUtilities.dpf2(1.1f), handlePaint);
            }
        }

        // Ground contact shadow on composer/snowbank
        snowShadowPaint.setColor(Color.argb(64, 18, 36, 58));
        tmpRect.set(-AndroidUtilities.dpf2(20.0f), -AndroidUtilities.dpf2(3.0f), AndroidUtilities.dpf2(20.0f), AndroidUtilities.dpf2(3.2f));
        canvas.drawOval(tmpRect, snowShadowPaint);

        // Studio-proportioned 3 snow spheres (~1.35x richer!)
        float rBottom = AndroidUtilities.dpf2(18.5f);
        float cyBottom = -rBottom + AndroidUtilities.dpf2(2.0f);

        float rMid = AndroidUtilities.dpf2(14.0f);
        float cyMid = cyBottom - rBottom - rMid * 0.64f + breath * AndroidUtilities.dpf2(0.65f);
        float cxMid = bodyYaw * AndroidUtilities.dpf2(2.4f);

        float rHead = AndroidUtilities.dpf2(11.0f);
        float cyHead = cyMid - rMid - rHead * 0.64f + breath * AndroidUtilities.dpf2(1.05f);
        float cxHead = cxMid + headYaw * AndroidUtilities.dpf2(2.8f);

        // 1. Back twig arm pass
        drawTwigArms(canvas, cxMid, cyMid, rMid, barkDark, barkLight, true);

        // 2. Bottom snow sphere + ambient occlusion shadow under torso
        drawShadedSnowSphere(canvas, 0.0f, cyBottom, rBottom, snowBright, snowMid, snowShade);
        snowShadowPaint.setColor(Color.argb(46, 118, 152, 188));
        tmpRect.set(cxMid - rMid * 0.78f, cyMid + rMid * 0.52f, cxMid + rMid * 0.78f, cyMid + rMid * 1.15f);
        canvas.drawOval(tmpRect, snowShadowPaint);

        // 3. Torso snow sphere + real snow resting on shoulders + 2.5D rotating coal buttons
        drawShadedSnowSphere(canvas, cxMid, cyMid, rMid, snowBright, snowMid, snowShade);
        if (snowmanShoulderSnow > 0.04f) {
            int sAlpha = (int) (245 * Math.min(1.0f, snowmanShoulderSnow * 1.4f));
            float sThick = AndroidUtilities.dpf2(1.4f + 3.8f * snowmanShoulderSnow);
            snowFillPaint.setColor(ColorUtils.setAlphaComponent(snowBright, sAlpha));
            tmpRect.set(cxMid - rMid * 0.96f, cyMid - rMid * 0.56f - sThick * 0.5f, cxMid - rMid * 0.34f, cyMid - rMid * 0.14f + sThick * 0.5f);
            canvas.drawOval(tmpRect, snowFillPaint);
            tmpRect.set(cxMid + rMid * 0.34f, cyMid - rMid * 0.56f - sThick * 0.5f, cxMid + rMid * 0.96f, cyMid - rMid * 0.14f + sThick * 0.5f);
            canvas.drawOval(tmpRect, snowFillPaint);
        }
        float torsoShiftX = (float) Math.sin(bodyYaw * 0.92f) * (rMid * 0.52f);
        drawCoalButton(canvas, cxMid + torsoShiftX, cyMid - AndroidUtilities.dpf2(3.0f), AndroidUtilities.dpf2(1.85f), coalColor);
        drawCoalButton(canvas, cxMid + torsoShiftX * 0.92f, cyMid + AndroidUtilities.dpf2(3.2f), AndroidUtilities.dpf2(1.85f), coalColor);
        drawCoalButton(canvas, torsoShiftX * 0.68f, cyBottom - AndroidUtilities.dpf2(4.0f), AndroidUtilities.dpf2(1.95f), coalColor);

        // 4. Front twig arm pass (including snowball in hand during wind-up!)
        drawTwigArms(canvas, cxMid, cyMid, rMid, barkDark, barkLight, false);

        // 5. Detailed knitted scarf with stripe bands & fluttering tail
        float neckY = (cyMid - rMid * 0.72f + cyHead + rHead * 0.72f) * 0.5f;
        scarfPaint.setColor(accentColor);
        tmpRect.set(cxMid - rMid * 0.90f, neckY - AndroidUtilities.dpf2(3.3f), cxMid + rMid * 0.90f, neckY + AndroidUtilities.dpf2(3.4f));
        canvas.drawRoundRect(tmpRect, AndroidUtilities.dpf2(3.5f), AndroidUtilities.dpf2(3.5f), scarfPaint);
        // Knit highlight stripes on scarf collar
        scarfPaint.setColor(accentLight);
        for (int s = -2; s <= 2; s++) {
            float sx = cxMid + s * AndroidUtilities.dpf2(4.4f);
            canvas.drawRect(sx - AndroidUtilities.dpf2(0.8f), neckY - AndroidUtilities.dpf2(3.0f), sx + AndroidUtilities.dpf2(0.8f), neckY + AndroidUtilities.dpf2(3.1f), scarfPaint);
        }
        // Fluttering scarf tail
        float tailFlutter = (float) Math.sin(phaseTime * 4.4f) * AndroidUtilities.dpf2(2.6f) + windX * AndroidUtilities.dpf2(0.32f);
        float knotX = cxMid + torsoShiftX * 0.55f + AndroidUtilities.dpf2(4.4f);
        scarfPath.reset();
        scarfPath.moveTo(knotX - AndroidUtilities.dpf2(2.6f), neckY + AndroidUtilities.dpf2(1.6f));
        scarfPath.quadTo(knotX + AndroidUtilities.dpf2(3.6f) + tailFlutter * 0.5f, neckY + AndroidUtilities.dpf2(9.0f), knotX + AndroidUtilities.dpf2(2.0f) + tailFlutter, neckY + AndroidUtilities.dpf2(15.5f));
        scarfPath.lineTo(knotX - AndroidUtilities.dpf2(3.4f) + tailFlutter, neckY + AndroidUtilities.dpf2(14.5f));
        scarfPath.close();
        scarfPaint.setColor(accentDark);
        canvas.drawPath(scarfPath, scarfPaint);

        // 6. Rotatable 2.5D Studio Head
        canvas.save();
        canvas.translate(cxHead, cyHead);
        canvas.rotate(headRollDeg);

        drawShadedSnowSphere(canvas, 0.0f, 0.0f, rHead, snowBright, snowMid, snowShade);

        float faceShiftX = (float) Math.sin(headYaw * 1.05f) * (rHead * 0.50f);
        float faceShiftY = headPitch * (rHead * 0.34f);
        float eyeSpacing = rHead * 0.37f * (0.72f + 0.28f * (float) Math.cos(headYaw));
        float eyeY = -rHead * 0.16f + faceShiftY;
        float leftEyeX = faceShiftX - eyeSpacing;
        float rightEyeX = faceShiftX + eyeSpacing;

        boolean staringAtUser = (behaviorState == BEHAVIOR_WATCH_USER && !draggingSnowman);
        float eyeRadius = AndroidUtilities.dpf2(staringAtUser ? 2.25f : 1.95f);

        // Expressive animated eyebrows
        twigPaint.setColor(coalColor);
        twigPaint.setStrokeWidth(AndroidUtilities.dpf2(1.2f));
        float browLift = staringAtUser ? AndroidUtilities.dpf2(0.9f) : (draggingSnowman ? AndroidUtilities.dpf2(1.5f) : 0.0f);
        canvas.drawLine(leftEyeX - eyeRadius, eyeY - eyeRadius - AndroidUtilities.dpf2(1.6f) - browLift,
                leftEyeX + eyeRadius * 0.8f, eyeY - eyeRadius - AndroidUtilities.dpf2(2.1f) - browLift * 0.5f, twigPaint);
        canvas.drawLine(rightEyeX - eyeRadius * 0.8f, eyeY - eyeRadius - AndroidUtilities.dpf2(2.1f) - browLift * 0.5f,
                rightEyeX + eyeRadius, eyeY - eyeRadius - AndroidUtilities.dpf2(1.6f) - browLift, twigPaint);

        if (blinkProgress > 0.35f) {
            twigPaint.setColor(coalColor);
            twigPaint.setStrokeWidth(AndroidUtilities.dpf2(1.5f));
            canvas.drawLine(leftEyeX - eyeRadius, eyeY, leftEyeX + eyeRadius, eyeY, twigPaint);
            canvas.drawLine(rightEyeX - eyeRadius, eyeY, rightEyeX + eyeRadius, eyeY, twigPaint);
        } else {
            detailPaint.setColor(coalColor);
            canvas.drawCircle(leftEyeX, eyeY, eyeRadius, detailPaint);
            canvas.drawCircle(rightEyeX, eyeY, eyeRadius, detailPaint);

            // Dual glossy catchlights tracking user's phone tilt
            float glintX = staringAtUser
                    ? subtlePupilTiltX * AndroidUtilities.dpf2(0.85f)
                    : Utilities.clamp(headYaw * AndroidUtilities.dpf2(0.75f), 1.2f, -1.2f);
            float glintY = staringAtUser ? -AndroidUtilities.dpf2(0.45f) : (headPitch * AndroidUtilities.dpf2(0.55f) - AndroidUtilities.dpf2(0.4f));
            detailPaint.setColor(Color.WHITE);
            canvas.drawCircle(leftEyeX + glintX, eyeY + glintY, AndroidUtilities.dpf2(0.82f), detailPaint);
            canvas.drawCircle(rightEyeX + glintX, eyeY + glintY, AndroidUtilities.dpf2(0.82f), detailPaint);
            canvas.drawCircle(leftEyeX - glintX * 0.4f, eyeY + AndroidUtilities.dpf2(0.65f), AndroidUtilities.dpf2(0.36f), detailPaint);
            canvas.drawCircle(rightEyeX - glintX * 0.4f, eyeY + AndroidUtilities.dpf2(0.65f), AndroidUtilities.dpf2(0.36f), detailPaint);
        }

        // Soft rosy winter cheeks
        detailPaint.setColor(Color.argb(staringAtUser ? 82 : 46, 245, 114, 126));
        canvas.drawCircle(leftEyeX - AndroidUtilities.dpf2(2.0f), eyeY + AndroidUtilities.dpf2(3.2f), AndroidUtilities.dpf2(2.1f), detailPaint);
        canvas.drawCircle(rightEyeX + AndroidUtilities.dpf2(2.0f), eyeY + AndroidUtilities.dpf2(3.2f), AndroidUtilities.dpf2(2.1f), detailPaint);

        // Mouth: surprised O-mouth when dragged/flung, warm coal-dot smile otherwise
        detailPaint.setColor(coalColor);
        float smileY = eyeY + AndroidUtilities.dpf2(5.6f);
        if (draggingSnowman || snowmanFlung) {
            twigPaint.setColor(coalColor);
            twigPaint.setStrokeWidth(AndroidUtilities.dpf2(1.4f));
            canvas.drawCircle(faceShiftX, smileY, AndroidUtilities.dpf2(2.1f), twigPaint);
        } else {
            for (int s = -2; s <= 2; s++) {
                float sx = faceShiftX + s * AndroidUtilities.dpf2(1.75f) * (0.78f + 0.22f * (float) Math.cos(headYaw));
                float sy = smileY - (4 - s * s) * AndroidUtilities.dpf2(-0.22f);
                canvas.drawCircle(sx, sy, AndroidUtilities.dpf2(0.75f), detailPaint);
            }
        }

        // 2.5D Carrot Nose (foreshortens straight at viewer when watching you, elongates in profile)
        float noseBaseX = faceShiftX;
        float noseBaseY = eyeY + AndroidUtilities.dpf2(2.5f);
        if (Math.abs(headYaw) < 0.16f) {
            detailPaint.setColor(carrotDark);
            canvas.drawCircle(noseBaseX, noseBaseY + AndroidUtilities.dpf2(0.4f), AndroidUtilities.dpf2(2.5f), detailPaint);
            detailPaint.setColor(carrotLight);
            canvas.drawCircle(noseBaseX + subtlePupilTiltX * AndroidUtilities.dpf2(0.55f), noseBaseY, AndroidUtilities.dpf2(1.35f), detailPaint);
        } else {
            float noseOutX = noseBaseX + (float) Math.sin(headYaw * 1.15f) * AndroidUtilities.dpf2(9.2f);
            float noseOutY = noseBaseY + AndroidUtilities.dpf2(0.8f) + headPitch * AndroidUtilities.dpf2(2.6f);
            carrotPath.reset();
            carrotPath.moveTo(noseBaseX, noseBaseY - AndroidUtilities.dpf2(1.9f));
            carrotPath.lineTo(noseOutX, noseOutY);
            carrotPath.lineTo(noseBaseX, noseBaseY + AndroidUtilities.dpf2(1.9f));
            carrotPath.close();
            detailPaint.setColor(carrotDark);
            canvas.drawPath(carrotPath, detailPaint);
            snowHighlightPaint.setColor(carrotLight);
            snowHighlightPaint.setStrokeWidth(AndroidUtilities.dpf2(1.0f));
            canvas.drawLine(noseBaseX, noseBaseY - AndroidUtilities.dpf2(0.7f), noseOutX * 0.85f + noseBaseX * 0.15f, noseOutY - AndroidUtilities.dpf2(0.3f), snowHighlightPaint);
        }

        // Cozy winter earmuffs / headphones when voice note or music is playing!
        if (musicPlayingNow) {
            twigPaint.setColor(accentColor);
            twigPaint.setStrokeWidth(AndroidUtilities.dpf2(2.4f));
            tmpRect.set(-rHead * 1.08f, -rHead * 1.08f, rHead * 1.08f, rHead * 0.92f);
            canvas.drawArc(tmpRect, -172.0f, 164.0f, false, twigPaint);
            scarfPaint.setColor(accentColor);
            canvas.drawCircle(-rHead * 1.04f, -rHead * 0.06f, AndroidUtilities.dpf2(3.4f), scarfPaint);
            canvas.drawCircle(rHead * 1.04f, -rHead * 0.06f, AndroidUtilities.dpf2(3.4f), scarfPaint);
            detailPaint.setColor(accentLight);
            canvas.drawCircle(-rHead * 1.04f, -rHead * 0.06f, AndroidUtilities.dpf2(1.7f), detailPaint);
            canvas.drawCircle(rHead * 1.04f, -rHead * 0.06f, AndroidUtilities.dpf2(1.7f), detailPaint);
        }

        // Studio winter top hat with curved brim, theme band & snow dusting on crown
        float hatBaseY = -rHead * 0.76f;
        detailPaint.setColor(coalColor);
        tmpRect.set(-rHead * 1.02f, hatBaseY - AndroidUtilities.dpf2(2.2f), rHead * 1.02f, hatBaseY + AndroidUtilities.dpf2(1.5f));
        canvas.drawRoundRect(tmpRect, AndroidUtilities.dpf2(2.4f), AndroidUtilities.dpf2(2.4f), detailPaint);
        tmpRect.set(-rHead * 0.68f, hatBaseY - AndroidUtilities.dpf2(11.4f), rHead * 0.68f, hatBaseY);
        canvas.drawRoundRect(tmpRect, AndroidUtilities.dpf2(2.8f), AndroidUtilities.dpf2(2.8f), detailPaint);
        scarfPaint.setColor(accentColor);
        tmpRect.set(-rHead * 0.68f, hatBaseY - AndroidUtilities.dpf2(4.2f), rHead * 0.68f, hatBaseY - AndroidUtilities.dpf2(1.4f));
        canvas.drawRect(tmpRect, scarfPaint);
        // Real flake-accumulated plush snow crest resting on top of the hat & brim!
        if (snowmanHatSnow > 0.03f) {
            int hatAlpha = (int) (248 * Math.min(1.0f, snowmanHatSnow * 1.6f));
            float crestH = AndroidUtilities.dpf2(1.8f + 5.8f * snowmanHatSnow);
            snowFillPaint.setColor(ColorUtils.setAlphaComponent(snowBright, hatAlpha));
            tmpRect.set(-rHead * 0.68f, hatBaseY - AndroidUtilities.dpf2(11.4f) - crestH, rHead * 0.66f, hatBaseY - AndroidUtilities.dpf2(9.2f));
            canvas.drawOval(tmpRect, snowFillPaint);
            // Tiny snow puffs on hat brim edges
            tmpRect.set(-rHead * 1.00f, hatBaseY - AndroidUtilities.dpf2(2.6f) - crestH * 0.35f, -rHead * 0.52f, hatBaseY - AndroidUtilities.dpf2(0.8f));
            canvas.drawOval(tmpRect, snowFillPaint);
            tmpRect.set(rHead * 0.52f, hatBaseY - AndroidUtilities.dpf2(2.6f) - crestH * 0.35f, rHead * 1.00f, hatBaseY - AndroidUtilities.dpf2(0.8f));
            canvas.drawOval(tmpRect, snowFillPaint);
        }

        canvas.restore(); // end head
        canvas.restore(); // end snowman root
    }

    private void drawCoalButton(Canvas canvas, float cx, float cy, float r, int coalColor) {
        detailPaint.setColor(coalColor);
        canvas.drawCircle(cx, cy, r, detailPaint);
        detailPaint.setColor(Color.argb(120, 255, 255, 255));
        canvas.drawCircle(cx - r * 0.32f, cy - r * 0.32f, r * 0.32f, detailPaint);
    }

    private void drawShadedSnowSphere(Canvas canvas, float cx, float cy, float r, int bright, int mid, int shade) {
        RadialGradient grad = new RadialGradient(
                cx - r * 0.34f,
                cy - r * 0.36f,
                r * 1.42f,
                new int[]{bright, mid, shade},
                new float[]{0.0f, 0.64f, 1.0f},
                Shader.TileMode.CLAMP
        );
        bodyPaint.setShader(grad);
        canvas.drawCircle(cx, cy, r, bodyPaint);
        bodyPaint.setShader(null);

        // Subtle crisp winter rim highlight
        snowHighlightPaint.setColor(Color.argb(150, 255, 255, 255));
        snowHighlightPaint.setStrokeWidth(AndroidUtilities.dpf2(1.1f));
        tmpRect.set(cx - r + AndroidUtilities.dpf2(1.2f), cy - r + AndroidUtilities.dpf2(1.2f), cx + r - AndroidUtilities.dpf2(1.2f), cy + r - AndroidUtilities.dpf2(1.2f));
        canvas.drawArc(tmpRect, -155.0f, 70.0f, false, snowHighlightPaint);
    }

    private void drawTwigArms(Canvas canvas, float cxMid, float cyMid, float rMid, int barkDark, int barkLight, boolean backPass) {
        boolean leftIsBack = bodyYaw > 0.05f;
        boolean drawLeft = (backPass == leftIsBack);
        boolean drawRight = (backPass != leftIsBack);
        if (Math.abs(bodyYaw) <= 0.05f) {
            if (backPass) {
                return;
            }
            drawLeft = true;
            drawRight = true;
        }

        float shoulderY = cyMid - rMid * 0.22f;
        float idleWave = (float) Math.sin(phaseTime * 2.8f) * 9.0f;
        float dragFlail = draggingSnowman ? (float) Math.sin(phaseTime * 19.0f) * 36.0f : 0.0f;

        if (drawLeft) {
            float sx = cxMid - rMid * 0.86f;
            float shDeg = -152.0f + idleWave + dragFlail;
            float elDeg = shDeg - 22.0f + (float) Math.sin(phaseTime * 3.4f) * 10.0f;
            if (musicPlayingNow && !draggingSnowman) {
                float beat = (float) Math.sin(phaseTime * 6.4f) * 24.0f;
                shDeg = -132.0f + beat * 0.55f;
                elDeg = -115.0f + beat;
            } else if (behaviorState == BEHAVIOR_READ_CHAT && !draggingSnowman) {
                shDeg = -132.0f + headPitch * 28.0f;
                elDeg = shDeg - 28.0f;
            }
            drawSingleTwigLimb(canvas, sx, shoulderY, shDeg, elDeg, barkDark, barkLight, false, isNightHours && !draggingSnowman && !snowmanFlung);
        }

        if (drawRight) {
            float sx = cxMid + rMid * 0.86f;
            float shDeg = -28.0f - idleWave - dragFlail;
            float elDeg = shDeg + 20.0f;
            boolean holdingBall = false;
            if (behaviorState == BEHAVIOR_THROW_SNOWBALL && !draggingSnowman) {
                if (throwAnimProgress < 0.48f) {
                    // Scoop & wind up arm back while holding a bright snowball!
                    float p = throwAnimProgress / 0.48f;
                    shDeg = 18.0f - p * 98.0f;
                    elDeg = shDeg - 32.0f;
                    holdingBall = true;
                } else {
                    // Crisp forward throwing follow-through!
                    float p = Math.min(1.0f, (throwAnimProgress - 0.48f) / 0.35f);
                    shDeg = -80.0f - p * 46.0f;
                    elDeg = shDeg - 18.0f;
                }
            } else if (musicPlayingNow && !draggingSnowman) {
                float beat = (float) Math.sin(phaseTime * 6.4f + 1.2f) * 24.0f;
                shDeg = -48.0f + beat * 0.55f;
                elDeg = -65.0f + beat;
            } else if (behaviorState == BEHAVIOR_WATCH_USER && !draggingSnowman) {
                float wave = (float) Math.sin(phaseTime * 7.6f) * 24.0f;
                shDeg = -52.0f + wave * 0.45f;
                elDeg = -70.0f + wave;
            }
            drawSingleTwigLimb(canvas, sx, shoulderY, shDeg, elDeg, barkDark, barkLight, holdingBall, false);
        }
    }

    private void drawSingleTwigLimb(Canvas canvas, float sx, float sy, float upperDeg, float foreDeg, int barkDark, int barkLight, boolean holdingSnowball, boolean holdingLantern) {
        float len1 = AndroidUtilities.dpf2(12.0f);
        float len2 = AndroidUtilities.dpf2(10.8f);
        float twigLen = AndroidUtilities.dpf2(5.2f);

        double r1 = Math.toRadians(upperDeg);
        float ex = sx + (float) Math.cos(r1) * len1;
        float ey = sy + (float) Math.sin(r1) * len1;

        double r2 = Math.toRadians(foreDeg);
        float hx = ex + (float) Math.cos(r2) * len2;
        float hy = ey + (float) Math.sin(r2) * len2;

        // Pass 1: dark bark base
        twigPaint.setColor(barkDark);
        twigPaint.setStrokeWidth(AndroidUtilities.dpf2(2.7f));
        canvas.drawLine(sx, sy, ex, ey, twigPaint);
        twigPaint.setStrokeWidth(AndroidUtilities.dpf2(2.15f));
        canvas.drawLine(ex, ey, hx, hy, twigPaint);

        // Pass 2: warm sunlit wood highlight along upper grain
        twigPaint.setColor(barkLight);
        twigPaint.setStrokeWidth(AndroidUtilities.dpf2(1.0f));
        canvas.drawLine(sx, sy - AndroidUtilities.dpf2(0.5f), ex, ey - AndroidUtilities.dpf2(0.5f), twigPaint);
        canvas.drawLine(ex, ey - AndroidUtilities.dpf2(0.4f), hx, hy - AndroidUtilities.dpf2(0.4f), twigPaint);

        // Bark offshoot & 3 forked wooden twig fingers
        twigPaint.setColor(barkDark);
        twigPaint.setStrokeWidth(AndroidUtilities.dpf2(1.45f));
        double spurAng = r1 + 0.65;
        canvas.drawLine(
                (sx + ex) * 0.5f,
                (sy + ey) * 0.5f,
                (sx + ex) * 0.5f + (float) Math.cos(spurAng) * AndroidUtilities.dpf2(4.2f),
                (sy + ey) * 0.5f + (float) Math.sin(spurAng) * AndroidUtilities.dpf2(4.2f),
                twigPaint
        );
        for (int f = -1; f <= 1; f++) {
            double fang = r2 + f * 0.48;
            canvas.drawLine(hx, hy, hx + (float) Math.cos(fang) * twigLen, hy + (float) Math.sin(fang) * twigLen, twigPaint);
        }

        // Bright 3D snowball held in hand during wind-up!
        if (holdingSnowball) {
            drawShadedSnowSphere(canvas, hx, hy, AndroidUtilities.dpf2(4.5f), Color.WHITE, Color.rgb(228, 240, 252), Color.rgb(176, 200, 224));
        }
        // Warm glowing miniature winter night lantern (20:00-06:59)!
        if (holdingLantern) {
            float lx = hx;
            float ly = hy + AndroidUtilities.dpf2(6.5f);
            float flicker = 0.88f + 0.12f * (float) Math.sin(phaseTime * 9.5f);
            float glowR = AndroidUtilities.dpf2(19.0f) * flicker;
            RadialGradient aura = new RadialGradient(
                    lx, ly, glowR,
                    new int[]{Color.argb(125, 255, 214, 112), Color.argb(46, 255, 176, 64), Color.argb(0, 255, 160, 40)},
                    new float[]{0.0f, 0.52f, 1.0f},
                    Shader.TileMode.CLAMP
            );
            bodyPaint.setShader(aura);
            canvas.drawCircle(lx, ly, glowR, bodyPaint);
            bodyPaint.setShader(null);

            // Lantern wire & dark metal cap/base + warm amber core
            twigPaint.setColor(Color.rgb(52, 56, 64));
            twigPaint.setStrokeWidth(AndroidUtilities.dpf2(1.0f));
            canvas.drawLine(hx, hy, lx, ly - AndroidUtilities.dpf2(3.6f), twigPaint);
            detailPaint.setColor(Color.rgb(255, 224, 128));
            tmpRect.set(lx - AndroidUtilities.dpf2(3.1f), ly - AndroidUtilities.dpf2(3.4f), lx + AndroidUtilities.dpf2(3.1f), ly + AndroidUtilities.dpf2(3.6f));
            canvas.drawRoundRect(tmpRect, AndroidUtilities.dpf2(1.6f), AndroidUtilities.dpf2(1.6f), detailPaint);
            detailPaint.setColor(Color.rgb(46, 50, 58));
            canvas.drawRect(lx - AndroidUtilities.dpf2(3.8f), ly - AndroidUtilities.dpf2(4.4f), lx + AndroidUtilities.dpf2(3.8f), ly - AndroidUtilities.dpf2(3.0f), detailPaint);
            canvas.drawRect(lx - AndroidUtilities.dpf2(3.6f), ly + AndroidUtilities.dpf2(3.2f), lx + AndroidUtilities.dpf2(3.6f), ly + AndroidUtilities.dpf2(4.4f), detailPaint);
        }
    }

    private void drawSnowballAndSplats(Canvas canvas, float dt, int w, int h) {
        // 1. Melting frosted glass splats on screen
        for (int i = 0; i < MAX_SPLATS; i++) {
            if (splatLife[i] <= 0.01f) {
                continue;
            }
            splatLife[i] -= dt;
            if (splatLife[i] <= 0.0f) {
                continue;
            }
            splatY[i] += dt * AndroidUtilities.dpf2(5.5f); // melts slowly downward!
            float lifeFrac = Utilities.clamp(splatLife[i] / 3.8f, 1.0f, 0.0f);
            int a = (int) (198 * Math.min(1.0f, lifeFrac * 1.45f));
            float r = splatRadius[i] * (0.78f + 0.22f * lifeFrac);

            snowFillPaint.setColor(ColorUtils.setAlphaComponent(Color.rgb(244, 250, 255), a));
            canvas.drawCircle(splatX[i], splatY[i], r * 0.72f, snowFillPaint);
            // Organic snow splat droplets around center
            for (int d = 0; d < 7; d++) {
                double ang = (splatSeed[i] * 0.7) + d * (Math.PI * 2.0 / 7.0);
                float dist = r * (0.62f + ((d % 3) * 0.18f));
                float dr = r * (0.20f + ((d % 2) * 0.10f));
                canvas.drawCircle(
                        splatX[i] + (float) Math.cos(ang) * dist,
                        splatY[i] + (float) Math.sin(ang) * dist,
                        dr,
                        snowFillPaint
                );
            }
        }

        // 2. Flying snowball projectile
        if (!ballActive) {
            return;
        }
        ballTime += dt;
        float t = Utilities.clamp(ballTime / Math.max(0.15f, ballDuration), 1.0f, 0.0f);
        float arcLift = ballAtScreen
                ? ((float) Math.sin(t * Math.PI) * AndroidUtilities.dp(46))
                : ((float) Math.sin(t * Math.PI) * AndroidUtilities.dp(92));
        float bx = ballStartX + (ballTargetX - ballStartX) * t;
        float by = ballStartY + (ballTargetY - ballStartY) * t - arcLift;
        float br = ballAtScreen
                ? AndroidUtilities.dpf2(4.8f + 13.5f * (t * t)) // 3D perspective zoom straight toward screen!
                : AndroidUtilities.dpf2(5.8f - 1.2f * t);

        drawShadedSnowSphere(canvas, bx, by, br, Color.WHITE, Color.rgb(228, 240, 252), Color.rgb(172, 196, 222));

        if (t >= 1.0f) {
            ballActive = false;
            spawnSnowBurst(bx, by, 24, ballAtScreen ? 1.15f : 0.78f);
            if (ballAtScreen) {
                addGlassSplat(bx, by);
            } else if (ballTargetMsgId != -1) {
                depositBubbleSnow(ballTargetMsgId, 0.24f);
            }
        }
    }

    private void drawSnowBursts(Canvas canvas, float dt) {
        int snowWhite = ColorUtils.blendARGB(Color.WHITE, Theme.getColor(Theme.key_windowBackgroundWhiteBlueText), 0.08f);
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
            burstVy[i] += AndroidUtilities.dp(270) * dt;
            int a = (int) (242 * Utilities.clamp(burstLife[i], 1.0f, 0.0f));
            snowFillPaint.setColor(ColorUtils.setAlphaComponent(snowWhite, a));
            canvas.drawCircle(burstX[i], burstY[i], burstRadius[i], snowFillPaint);
        }
    }
}
