package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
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
 * Interactive Winter Chat Scene & AI Pony Companion Overlay (v5).
 *  - Spring-damped, non-repeating skeletal animation on the Snowman (zero robotic loop snaps!).
 *  - 48-bin mass-preserving real-time snow shoveling with linear brush interpolation,
 *    glowing frosted sweep ribbon trail, and gravity-falling snow clumps.
 *  - 6 unique procedural AI Pony Companions (Bilge Yildiz, Gokkusagi Ruzgari, Nese Balonu,
 *    Gunes Hasadi, Orman Melodisi, Safir Elmas) with distinct silhouettes, wings/horn/hat,
 *    live contextual speech bubbles, drag-anywhere persistence, and interactive AI helper panel.
 *  - Zero raw Unicode emojis, pure procedural Canvas & Theme.key_* UI integration.
 */
public final class WinterChatSceneOverlay extends View implements SensorEventListener {
    private static final String TAG_OVERLAY = "stgram_winter_chat_scene_overlay";

    private static final int MAX_FG_FLAKES = 84;
    private static final int BASE_FG_FLAKES = 46;
    private static final int MAX_BURST_PARTICLES = 72;
    private static final int MAX_TRAIL_POINTS = 18;
    private static final int MAX_RAINBOW_TRAIL = 14;
    private static final int MAX_HOOF_PRINTS = 12;
    private static final int MAX_BREATH_PUFFS = 6;
    private static final int COMPOSER_BINS = 48;
    private static final int MAX_SPLATS = 3;
    private static final int MAX_VISIBLE_BUBBLES = 24;

    private static final int STATE_IDLE = 0;
    private static final int STATE_READ_CHAT = 1;
    private static final int STATE_WATCH_USER = 2;
    private static final int STATE_THROW_BALL = 3;
    private static final int STATE_WATCH_PONY = 4;

    private final ChatActivity chatActivity;
    private final Random rng = new Random();
    private final PonyCompanionRenderer ponyRenderer = new PonyCompanionRenderer();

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
    private final Paint trailPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

    private final Path driftPath = new Path();
    private final Path highlightPath = new Path();
    private final Path scarfPath = new Path();
    private final Path carrotPath = new Path();
    private final RectF tmpRect = new RectF();
    private final Matrix shaderMatrix = new Matrix();

    // Cached zero-allocation unit RadialGradients (eliminates per-frame GC churn at 120Hz)
    private RadialGradient cachedSnowSphereGrad;
    private int cachedSnowBright = 0, cachedSnowMid = 0, cachedSnowShade = 0;
    private RadialGradient cachedLanternGrad;

    // Foreground snowflakes
    private final float[] flakeX = new float[MAX_FG_FLAKES];
    private final float[] flakeY = new float[MAX_FG_FLAKES];
    private final float[] flakeSize = new float[MAX_FG_FLAKES];
    private final float[] flakeSpeed = new float[MAX_FG_FLAKES];
    private final float[] flakePhase = new float[MAX_FG_FLAKES];
    private final float[] flakeAlpha = new float[MAX_FG_FLAKES];
    private final float[] flakeDepth = new float[MAX_FG_FLAKES];
    private final boolean[] flakeCrystal = new boolean[MAX_FG_FLAKES];
    private boolean flakesSeeded = false;
    private long lastHatShakeMs = 0L;

    // Snow / confetti / sparkle burst particles
    private final float[] burstX = new float[MAX_BURST_PARTICLES];
    private final float[] burstY = new float[MAX_BURST_PARTICLES];
    private final float[] burstVx = new float[MAX_BURST_PARTICLES];
    private final float[] burstVy = new float[MAX_BURST_PARTICLES];
    private final float[] burstLife = new float[MAX_BURST_PARTICLES];
    private final float[] burstRadius = new float[MAX_BURST_PARTICLES];
    private final int[] burstColor = new int[MAX_BURST_PARTICLES];

    // Frosted finger-sweep ribbon trail when shoveling snow
    private final float[] trailX = new float[MAX_TRAIL_POINTS];
    private final float[] trailY = new float[MAX_TRAIL_POINTS];
    private final float[] trailLife = new float[MAX_TRAIL_POINTS];
    private int trailHead = 0;

    // 48-bin high-resolution real snow accumulation (starts at 0 on entry; builds in ~1-3 min)
    private final float[] composerBins = new float[COMPOSER_BINS];
    private final HashMap<Integer, Float> bubbleSnowMap = new HashMap<>();

    // Cached visible bubbles
    private final float[] visLeft = new float[MAX_VISIBLE_BUBBLES];
    private final float[] visRight = new float[MAX_VISIBLE_BUBBLES];
    private final float[] visTop = new float[MAX_VISIBLE_BUBBLES];
    private final int[] visMsgId = new int[MAX_VISIBLE_BUBBLES];
    private int visBubbleCount = 0;

    // Scroll & gyro physics
    private float speedFactor = 1.0f;
    private float targetSpeedFactor = 1.0f;
    private float densityBoost = 0.0f;
    private float sustainedScrollSec = 0.0f;
    private long lastScrollUptimeMs = 0L;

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

    // Composer geometry
    private float composerLeftX = 0.0f;
    private float composerRightX = 0.0f;
    private float composerTopY = 0.0f;
    private float rawComposerTopY = 0.0f;
    private boolean composerInitialized = false;

    // Snowman frosty breath puffs
    private final float[] breathX = new float[MAX_BREATH_PUFFS];
    private final float[] breathY = new float[MAX_BREATH_PUFFS];
    private final float[] breathLife = new float[MAX_BREATH_PUFFS];
    private final float[] breathSize = new float[MAX_BREATH_PUFFS];
    private float nextBreathPuffSec = 3.2f;

    // Time & environment
    private float clockSec = 0.0f;
    private long lastFrameMs = 0L;
    private boolean isNightHours = false;
    private long lastHourCheckMs = 0L;
    private boolean musicPlayingNow = false;
    private long lastAudioCheckMs = 0L;

    // ===== SNOWMAN SPRING-DAMPED NON-REPEATING SKELETON =====
    private boolean snowmanPresent = true;
    private boolean snowmanFlung = false;
    private long snowmanRespawnAtMs = 0L;
    private float snowmanSpawnScale = 0.08f;
    private float snowmanHatSnow = 0.0f;
    private float snowmanShoulderSnow = 0.0f;

    private float customSnowmanNormX = -1.0f;
    private float customSnowmanNormY = -1.0f;
    private boolean customPosLoaded = false;

    private float anchorX = 0.0f;
    private float anchorY = 0.0f;
    private float snowmanX = 0.0f;
    private float snowmanY = 0.0f;
    private float snowmanVy = 0.0f; // real gravity drop when snow beneath is shoveled out!
    private float flingVx = 0.0f;
    private float flingVy = 0.0f;
    private float snowmanRotDeg = 0.0f;
    private float flingSpin = 0.0f;

    // Spring-damped continuous joint angles (NO abrupt snaps ever!)
    private float bodyYaw = 0f, bodyYawVel = 0f, tBodyYaw = -0.1f;
    private float headYaw = 0f, headYawVel = 0f, tHeadYaw = -0.15f;
    private float headPitch = 0f, headPitchVel = 0f, tHeadPitch = 0f;
    private float headRoll = 0f, headRollVel = 0f, tHeadRoll = 0f;
    private float shL = -152f, shLVel = 0f;
    private float elL = -172f, elLVel = 0f;
    private float shR = -32f, shRVel = 0f;
    private float elR = -12f, elRVel = 0f;
    private float squashY = 1.0f, squashVel = 0.0f;
    private float hopY = 0.0f, hopVel = 0.0f;

    private int snowState = STATE_IDLE;
    private float snowStateTimer = 3.2f;
    private float blinkVal = 0.0f;
    private int pendingDoubleBlinks = 0;
    private float nextBlinkSec = 2.8f;

    // Snowball throw
    private float throwProg = 0.0f;
    private boolean throwReleased = false;
    private int throwTargetMode = 0; // 0 = screen glass, 1 = bubble, 2 = near pony
    private boolean ballDeflected = false;
    private float nextAutoThrowSec = 14.0f;
    private boolean ballActive = false;
    private float ballTime = 0.0f;
    private float ballDuration = 0.62f;
    private float ballStartX = 0f, ballStartY = 0f;
    private float ballTargetX = 0f, ballTargetY = 0f;
    private int ballTargetMsgId = -1;

    private final float[] splatX = new float[MAX_SPLATS];
    private final float[] splatY = new float[MAX_SPLATS];
    private final float[] splatRadius = new float[MAX_SPLATS];
    private final float[] splatLife = new float[MAX_SPLATS];
    private final int[] splatSeed = new int[MAX_SPLATS];

    // ===== PONY AI COMPANION STATE =====
    private float ponyX = 0f, ponyY = 0f;
    private float ponyAnchorX = 0f, ponyAnchorY = 0f;
    private float ponyTargetOffsetX = 0f;
    private float ponyRoamTargetX = -1f;
    private float ponyRoamTargetY = -1f;
    private boolean ponyAirborne = false;
    private float ponyFacing = 1.0f;
    private float ponyWalkPhase = 0.0f;
    private float ponyWalkAmt = 0.0f;
    private float ponyWingDeg = 0.0f;
    private float ponyHeadPitch = 0.0f;
    private float ponyBlink = 0.0f;
    private float ponyNextBlink = 3.1f;
    private float ponySnowHead = 0.0f;
    private float ponyMagicGlow = 0.35f;
    private float ponyHopY = 0f, ponyHopVel = 0f;
    private float ponyWanderTimer = 2.6f;
    private float customPonyNormX = -1.0f;
    private float customPonyNormY = -1.0f;
    private String ponySpeechText = null;
    private float ponySpeechLife = 0.0f;
    private float ponyNextSpeechSec = 7.5f;
    private float ponyShieldLife = 0.0f;
    private float rainbowGustLife = 0.0f;
    private float rainbowEmitTimer = 0.0f;
    private float hoofEmitTimer = 0.0f;
    private float spindriftTimer = 0.0f;
    private boolean ponyPlowingActive = false;
    private float ponyPlowTargetX = 0.0f;
    private float ponyPlowPrevX = 0.0f;
    private float ponyAutoPlowCooldown = 22.0f;
    private float pinkieAmbientTimer = 7.5f;
    private int lastSeenTopMsgId = -1;
    private long lastMsgHopMs = 0L;
    private float mutualGreetCooldown = 12.0f;

    // Rainbow flight trail (Gokkusagi Ruzgari)
    private final float[] rbX = new float[MAX_RAINBOW_TRAIL];
    private final float[] rbY = new float[MAX_RAINBOW_TRAIL];
    private final float[] rbLife = new float[MAX_RAINBOW_TRAIL];
    private int rbHead = 0;

    // Hoof prints on snowbank (Gunes Hasadi)
    private final float[] hoofX = new float[MAX_HOOF_PRINTS];
    private final float[] hoofY = new float[MAX_HOOF_PRINTS];
    private final float[] hoofLife = new float[MAX_HOOF_PRINTS];
    private int hoofHead = 0;

    // Unified touch interaction
    private static final int DRAG_NONE = 0;
    private static final int DRAG_SNOWMAN = 1;
    private static final int DRAG_PONY = 2;
    private static final int DRAG_SHOVEL = 3;
    private static final int DRAG_SEC_PONY = 4;

    public static final int EVENT_INCOMING_MSG = 1;
    public static final int EVENT_OUTGOING_MSG = 2;
    public static final int EVENT_DELETED_MSG = 3;

    private final SeasonWeatherEngine weatherEngine = new SeasonWeatherEngine();
    private int lastEffectiveSeason = -1;
    private final int[] tapBurstColorOut = new int[1];

    // Live mood & 40-trigger reaction state
    private int activeAutoMood = CompanionWardrobe.MOOD_CHEERFUL;
    private float moodEmoteLife = 0.0f;
    private long lastUserInteractionMs = SystemClock.uptimeMillis();
    private boolean wasChargingState = false;
    private boolean wasTypingActive = false;
    private float lastShakeCheckMs = 0f;
    private float prevAccelMag = 9.81f;

    // Long-press quick menu runnable
    private boolean longPressConsumed = false;
    private int longPressTarget = DRAG_NONE;
    private final Runnable longPressRunnable = new Runnable() {
        @Override
        public void run() {
            if (activeDrag == DRAG_NONE || movedPastSlop) return;
            int target = activeDrag;
            activeDrag = DRAG_NONE;
            longPressConsumed = true;
            recycleVelocityTracker();
            try { performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); } catch (Throwable ignored) {}
            int targetPonyId = (target == DRAG_SEC_PONY) ? Settings.getSecondaryPonyId() : Settings.getActivePonyId();
            openQuickSceneControlSheet(targetPonyId);
        }
    };

    // Secondary Pony state for Dual Pony Companion Mode (CompanionMode == 4)
    private float secPonyX = 0f, secPonyY = 0f;
    private float secPonyAnchorX = 0f, secPonyAnchorY = 0f;
    private float secPonyRoamX = -1f, secPonyRoamY = -1f;
    private boolean secPonyAirborne = false;
    private float secPonyFacing = -1.0f;
    private float secPonyWalkPhase = 1.7f;
    private float secPonyWalkAmt = 0.0f;
    private float secPonyWingDeg = 0.0f;
    private float secPonyBlink = 0.0f;
    private float secPonyNextBlink = 4.1f;
    private float secPonySnowHead = 0.0f;
    private float secPonyMagicGlow = 0.35f;
    private float secPonyHopY = 0f, secPonyHopVel = 0f;
    private float secPonyWanderTimer = 3.8f;
    private float customSecPonyNormX = -1.0f;
    private float customSecPonyNormY = -1.0f;
    private String secPonySpeechText = null;
    private float secPonySpeechLife = 0.0f;
    private String pendingSecReplyText = null;
    private float pendingSecReplyDelay = 0.0f;
    private float dualBanterCooldown = 14.0f;
    private long lastSecPonyTapMs = 0L;
    private int activeDrag = DRAG_NONE;
    private float downX = 0f, downY = 0f, lastMoveX = 0f, lastMoveY = 0f;
    private float dragOffX = 0f, dragOffY = 0f;
    private boolean movedPastSlop = false;
    private VelocityTracker velocityTracker;
    private long lastSnowmanTapMs = 0L;
    private long lastPonyTapMs = 0L;
    private long lastHapticMs = 0L;

    private boolean listScrollHooked = false;

    private final RecyclerView.OnScrollListener scrollListener = new RecyclerView.OnScrollListener() {
        @Override
        public void onScrolled(RecyclerView recyclerView, int dx, int dy) {
            if (dy == 0) return;
            lastScrollUptimeMs = SystemClock.uptimeMillis();
            float absDp = Math.abs(dy) / Math.max(1.0f, AndroidUtilities.density);
            // ChatActivity reverseLayout=true:
            //   dy > 0 (top-to-bottom swipe) -> SLOW snowfall
            //   dy < 0 (bottom-to-top fast swipe) -> ACCELERATE snowfall
            if (dy < 0) {
                targetSpeedFactor = Math.max(targetSpeedFactor, 1.22f + Math.min(1.85f, absDp * 0.082f));
            } else {
                targetSpeedFactor = Math.min(0.95f, Math.max(0.32f, 0.84f - Math.min(0.68f, absDp * 0.052f)));
            }
            sustainedScrollSec = Math.min(4.2f, sustainedScrollSec + Math.min(0.42f, absDp * 0.015f));

            if (activeDrag != DRAG_SNOWMAN && snowState != STATE_WATCH_USER && snowState != STATE_THROW_BALL) {
                snowState = STATE_READ_CHAT;
                snowStateTimer = 2.2f + rng.nextFloat() * 1.4f;
                tHeadPitch = dy > 0 ? -0.32f : -0.45f;
                tHeadYaw = -0.48f + rng.nextFloat() * 0.88f;
                tBodyYaw = tHeadYaw * 0.45f;
            }
            if (absDp > 28f && ponySpeechLife <= 0f && ponyNextSpeechSec < 12f) {
                sayAsPony(PonyCompanionData.pickContextualLine(PonyCompanionData.getProfile(Settings.getActivePonyId()), "scroll"), 3.2f);
            }
            if (absDp > 48f && isSnowmanEnabled() && snowmanPresent && !snowmanFlung && snowmanHatSnow > 0.18f) {
                long nowMs = SystemClock.uptimeMillis();
                if (nowMs - lastHatShakeMs > 2600L) {
                    lastHatShakeMs = nowMs;
                    spawnParticle(snowmanX, snowmanY + hopY - AndroidUtilities.dp(70), 7, 0.45f, Color.WHITE);
                    snowmanHatSnow = Math.max(0.05f, snowmanHatSnow - 0.16f);
                }
            }
            invalidate();
        }
    };

    public static void attach(final ChatActivity chat) {
        if (chat == null || SafeModeGuard.isSafeModeActive()) return;
        View root = chat.getFragmentView();
        if (!(root instanceof ViewGroup)) return;
        ViewGroup container = (ViewGroup) root;
        if (container.findViewWithTag(TAG_OVERLAY) != null) return;
        Context ctx = chat.getParentActivity() != null ? chat.getParentActivity() : container.getContext();
        if (ctx == null) return;
        WinterChatSceneOverlay overlay = new WinterChatSceneOverlay(ctx, chat);
        overlay.setTag(TAG_OVERLAY);
        container.addView(overlay, LayoutHelper.createFrame(-1, -1, Gravity.TOP | Gravity.LEFT));
    }

    /** Real-time event bridge called from message hooks (incoming, outgoing, deleted). */
    public static void notifyChatEvent(final ChatActivity chat, final int eventCode) {
        if (chat == null || !Settings.isAnyChatSceneActive()) return;
        AndroidUtilities.runOnUIThread(new Runnable() {
            @Override
            public void run() {
                try {
                    View root = chat.getFragmentView();
                    if (!(root instanceof ViewGroup)) return;
                    View v = ((ViewGroup) root).findViewWithTag(TAG_OVERLAY);
                    if (v instanceof WinterChatSceneOverlay) {
                        ((WinterChatSceneOverlay) v).onLiveChatEvent(eventCode);
                    }
                } catch (Throwable ignored) {}
            }
        });
    }

    private void onLiveChatEvent(int eventCode) {
        if (!Settings.isAnyChatSceneActive()) return;
        lastUserInteractionMs = SystemClock.uptimeMillis();
        PonyCompanionData.PonyProfile p = PonyCompanionData.getProfile(Settings.getActivePonyId());
        int style = Settings.getCompanionReactionStyle();
        if (eventCode == EVENT_INCOMING_MSG) {
            triggerAutoMood(CompanionWardrobe.MOOD_CURIOUS, 3.2f);
            if (isPonyEnabled() && style == 0 && ponySpeechLife <= 0f && rng.nextInt(3) == 0) {
                sayAsPony(PonyCompanionData.pickContextualLine(p, "incoming_msg"), 2.8f, false);
            }
        } else if (eventCode == EVENT_OUTGOING_MSG) {
            triggerAutoMood(CompanionWardrobe.MOOD_CHEERFUL, 3.0f);
            if (isPonyEnabled()) {
                ponyHopVel = -AndroidUtilities.dp(115);
                ponyMagicGlow = 0.92f;
                if (style == 0 && ponySpeechLife <= 0f && rng.nextInt(4) == 0) {
                    sayAsPony(PonyCompanionData.pickContextualLine(p, "outgoing_msg"), 2.6f, false);
                }
            }
            if (isSnowmanEnabled() && snowmanPresent && !snowmanFlung) {
                hopVel = -AndroidUtilities.dp(90);
                squashY = 0.88f;
            }
        } else if (eventCode == EVENT_DELETED_MSG) {
            triggerAutoMood(CompanionWardrobe.MOOD_SURPRISED, 3.8f);
            if (isPonyEnabled()) {
                ponyHopVel = -AndroidUtilities.dp(135);
                if (style == 0) {
                    sayAsPony(PonyCompanionData.pickContextualLine(p, "deleted_msg"), 3.4f, false);
                }
            }
        }
        invalidate();
    }

    private void triggerAutoMood(int mood, float durationSec) {
        activeAutoMood = mood;
        moodEmoteLife = Math.max(moodEmoteLife, durationSec);
    }

    private int resolveDisplayedMood() {
        int fixed = Settings.getCompanionMoodMode();
        if (fixed >= 1 && fixed <= 16) {
            return fixed;
        }
        return activeAutoMood;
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
        trailPaint.setStyle(Paint.Style.STROKE);
        trailPaint.setStrokeCap(Paint.Cap.ROUND);
        trailPaint.setStrokeJoin(Paint.Join.ROUND);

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
                if (rv != null) rv.removeOnScrollListener(scrollListener);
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
        if (!Settings.isAnyChatSceneActive() || !Settings.getGyroSnowEnabled()) {
            unregisterSensors();
            return;
        }
        if (sensorsRegistered || sensorManager == null) return;
        try {
            if (gyroSensor != null) sensorManager.registerListener(this, gyroSensor, SensorManager.SENSOR_DELAY_GAME);
            if (accelSensor != null) sensorManager.registerListener(this, accelSensor, SensorManager.SENSOR_DELAY_GAME);
            sensorsRegistered = true;
        } catch (Throwable ignored) {}
    }

    private void unregisterSensors() {
        if (!sensorsRegistered || sensorManager == null) return;
        try {
            sensorManager.unregisterListener(this);
        } catch (Throwable ignored) {}
        sensorsRegistered = false;
        hasAccelBaseline = false;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event == null || event.sensor == null) return;
        int type = event.sensor.getType();
        if (type == Sensor.TYPE_GYROSCOPE && event.values.length >= 3) {
            float impulse = (-event.values[1] * 17.0f) + (event.values[2] * 12.5f);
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
            tiltWindTarget = (Math.abs(deltaTilt) < 0.16f) ? 0.0f : Utilities.clamp(deltaTilt * 7.0f, 34.0f, -34.0f);
            subtlePupilTiltX = Utilities.clamp(-ax * 0.14f, 0.90f, -0.90f);

            // Gentle phone shake detector: shakes snow/petals/leaves off characters!
            if (event.values.length >= 3) {
                float ay = event.values[1], az = event.values[2];
                float mag = (float) Math.sqrt(ax * ax + ay * ay + az * az);
                float jerk = Math.abs(mag - prevAccelMag);
                prevAccelMag = mag;
                long nowMs = SystemClock.uptimeMillis();
                if (jerk > 12.5f && nowMs - lastShakeCheckMs > 2800f) {
                    lastShakeCheckMs = nowMs;
                    lastUserInteractionMs = nowMs;
                    onPhoneShaken();
                }
            }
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

    private final SeasonWeatherEngine.AccumulationHooks seasonHooks = new SeasonWeatherEngine.AccumulationHooks() {
        @Override
        public void onDepositBubble(int msgId, float amount) {
            depositBubbleSnow(msgId, amount);
        }

        @Override
        public void onDepositComposer(float x, float amount) {
            depositComposerSnowAt(x, amount);
        }

        @Override
        public float onSampleComposerHeightPx(float x) {
            return sampleComposerSnowHeightPx(x);
        }

        @Override
        public boolean onCheckCharacterHeadHit(float x, float prevY, float curY) {
            if (isSnowmanEnabled() && snowmanPresent && !snowmanFlung) {
                float hatY = snowmanY + hopY - AndroidUtilities.dp(72);
                if (Math.abs(x - snowmanX) < AndroidUtilities.dp(15) && prevY <= hatY + AndroidUtilities.dp(4) && curY >= hatY - AndroidUtilities.dp(2)) {
                    snowmanHatSnow = Math.min(1f, snowmanHatSnow + 0.055f);
                    return true;
                }
            }
            if (isPonyEnabled() && ponyX > 0f) {
                float py = ponyY + ponyHopY - AndroidUtilities.dp(50);
                if (Math.abs(x - ponyX) < AndroidUtilities.dp(20) && prevY <= py + AndroidUtilities.dp(4) && curY >= py - AndroidUtilities.dp(2)) {
                    ponySnowHead = Math.min(1f, ponySnowHead + 0.05f);
                    return true;
                }
            }
            if (isDualPonyEnabled() && secPonyX > 0f) {
                float sy = secPonyY + secPonyHopY - AndroidUtilities.dp(50);
                if (Math.abs(x - secPonyX) < AndroidUtilities.dp(20) && prevY <= sy + AndroidUtilities.dp(4) && curY >= sy - AndroidUtilities.dp(2)) {
                    secPonySnowHead = Math.min(1f, secPonySnowHead + 0.05f);
                    return true;
                }
            }
            return false;
        }
    };

    private void sayAsPony(String msg, float seconds) {
        sayAsPony(msg, seconds, false);
    }

    private void sayAsPony(String msg, float seconds, boolean fromDirectUserTap) {
        if (msg == null || msg.isEmpty()) return;
        int style = Settings.getCompanionReactionStyle();
        if (!Settings.getCompanionSpeechBubbles() || style == 1) return; // 1 = visual mime only
        if (style == 2 && !fromDirectUserTap) return; // 2 = tap-only passive
        if (style == 3 && !fromDirectUserTap && Settings.isFocusOrQuietActive()) return;
        ponySpeechText = msg;
        ponySpeechLife = seconds;
        ponyMagicGlow = 1.0f;
    }

    private void sayAsSecondaryPony(String msg, float seconds) {
        if (msg == null || msg.isEmpty()) return;
        int style = Settings.getCompanionReactionStyle();
        if (!Settings.getCompanionSpeechBubbles() || style == 1 || style == 2) return;
        secPonySpeechText = msg;
        secPonySpeechLife = seconds;
        secPonyMagicGlow = 1.0f;
    }

    private boolean isSnowmanEnabled() {
        int m = Settings.getCompanionMode();
        return m == 0 || m == 1;
    }

    private boolean isPonyEnabled() {
        int m = Settings.getCompanionMode();
        return m == 0 || m == 2 || m == 4;
    }

    private boolean isDualPonyEnabled() {
        return Settings.getCompanionMode() == 4;
    }

    private void onPhoneShaken() {
        if (ni.shikatu.re_extera.utils.GestureMapperHelper.handleShakeAction(getContext())) {
            return;
        }
        int effSeason = SeasonWeatherEngine.resolveEffectiveSeason(Settings.getSceneSeason());
        int burstCol = SeasonWeatherEngine.getSweepParticleColor(effSeason, rng);
        triggerAutoMood(CompanionWardrobe.MOOD_SURPRISED, 3.4f);
        if (isSnowmanEnabled() && snowmanPresent && !snowmanFlung) {
            hopVel = -AndroidUtilities.dp(155);
            squashY = 0.80f;
            snowmanHatSnow = 0f;
            snowmanShoulderSnow = 0f;
            spawnParticle(snowmanX, snowmanY - AndroidUtilities.dp(60), 14, 0.78f, burstCol);
        }
        if (isPonyEnabled() && ponyX > 0f) {
            ponyHopVel = -AndroidUtilities.dp(165);
            ponySnowHead = 0f;
            PonyCompanionData.PonyProfile p = PonyCompanionData.getProfile(Settings.getActivePonyId());
            spawnParticle(ponyX, ponyY - AndroidUtilities.dp(46), 14, 0.78f, burstCol);
            sayAsPony(PonyCompanionData.pickContextualLine(p, "shake"), 2.8f, false);
        }
        if (isDualPonyEnabled() && secPonyX > 0f) {
            secPonyHopVel = -AndroidUtilities.dp(155);
            secPonySnowHead = 0f;
            spawnParticle(secPonyX, secPonyY - AndroidUtilities.dp(46), 10, 0.72f, burstCol);
        }
        invalidate();
    }

    /** Executes the character's cartoon signature move (double-tap or quick menu). */
    private void triggerSignatureMove(int ponyId, boolean isSecondary) {
        PonyCompanionData.PonyProfile p = PonyCompanionData.getProfile(ponyId);
        Settings.addPonyBondXp(p.id, 4);
        triggerAutoMood(CompanionWardrobe.MOOD_CELEBRATING, 4.2f);
        float cx = isSecondary ? secPonyX : ponyX;
        float cy = isSecondary ? secPonyY : ponyY;

        switch (p.id) {
            case PonyCompanionData.PONY_RAINBOW: {
                rainbowGustLife = 1.6f;
                if (isSecondary) secPonyHopVel = -AndroidUtilities.dp(235);
                else ponyHopVel = -AndroidUtilities.dp(235);
                float gustDir = cx < getWidth() * 0.5f ? 1f : -1f;
                gyroWindImpulse = Utilities.clamp(gyroWindImpulse + gustDir * 32f, 38f, -38f);
                if (!isSecondary) {
                    ponyAirborne = true;
                    ponyRoamTargetX = Utilities.clamp(cx + gustDir * AndroidUtilities.dp(160),
                            Math.max(AndroidUtilities.dp(50), getWidth() - AndroidUtilities.dp(50)), AndroidUtilities.dp(50));
                    ponyRoamTargetY = Math.max(AndroidUtilities.dp(120), composerTopY - AndroidUtilities.dp(135));
                }
                shovelSnowSegment(cx - gustDir * AndroidUtilities.dp(24), composerTopY - AndroidUtilities.dp(8),
                        cx + gustDir * AndroidUtilities.dp(96), composerTopY - AndroidUtilities.dp(8));
                spawnCelebrationConfetti(cx, cy - AndroidUtilities.dp(34));
                break;
            }
            case PonyCompanionData.PONY_PINKIE: {
                if (isSecondary) secPonyHopVel = -AndroidUtilities.dp(250);
                else ponyHopVel = -AndroidUtilities.dp(250);
                spawnCelebrationConfetti(cx, cy - AndroidUtilities.dp(38));
                spawnCelebrationConfetti(cx, cy - AndroidUtilities.dp(52));
                break;
            }
            case PonyCompanionData.PONY_APPLEJACK: {
                if (!isSecondary) startPonyPlowWalk();
                else secPonyHopVel = -AndroidUtilities.dp(185);
                spawnParticle(cx, cy - AndroidUtilities.dp(28), 16, 0.85f, p.emblemColor);
                break;
            }
            case PonyCompanionData.PONY_FLUTTERSHY: {
                windX *= 0.25f;
                gyroWindImpulse = 0f;
                if (isSecondary) secPonyHopVel = -AndroidUtilities.dp(150);
                else ponyHopVel = -AndroidUtilities.dp(150);
                spawnParticle(cx, cy - AndroidUtilities.dp(38), 18, 0.72f, Color.rgb(252, 172, 212));
                spawnParticle(cx, cy - AndroidUtilities.dp(44), 12, 0.60f, Color.rgb(255, 236, 148));
                break;
            }
            case PonyCompanionData.PONY_RARITY:
            default: {
                ponyShieldLife = 1.45f;
                if (isSecondary) {
                    secPonyHopVel = -AndroidUtilities.dp(175);
                    secPonyMagicGlow = 1.0f;
                } else {
                    ponyHopVel = -AndroidUtilities.dp(175);
                    ponyMagicGlow = 1.0f;
                }
                spawnParticle(cx, cy - AndroidUtilities.dp(38), 22, 0.92f, p.emblemColor);
                spawnParticle(cx, cy - AndroidUtilities.dp(38), 12, 0.75f, Color.WHITE);
                break;
            }
        }
        String line = PonyCompanionData.pickContextualLine(p, "signature");
        if (isSecondary) sayAsSecondaryPony(line, 3.2f);
        else sayAsPony(line, 3.2f, true);
        if (Settings.getCompanionReactionStyle() != 3) {
            try { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); } catch (Throwable ignored) {}
        }
        invalidate();
    }

    private void openQuickSceneControlSheet(final int ponyId) {
        final boolean isSec = (isDualPonyEnabled() && ponyId == Settings.getSecondaryPonyId() && ponyId != Settings.getActivePonyId());
        CompanionSheetHelper.showQuickSceneMenu(chatActivity, ponyId, new CompanionSheetHelper.QuickSceneCallback() {
            @Override
            public void onSignatureMove() {
                triggerSignatureMove(ponyId, isSec);
            }

            @Override
            public void onRefreshScene() {
                int eff = SeasonWeatherEngine.resolveEffectiveSeason(Settings.getSceneSeason());
                if (!SeasonWeatherEngine.supportsAccumulation(eff)) {
                    clearAllSnow();
                }
                triggerAutoMood(CompanionWardrobe.MOOD_CHEERFUL, 3.2f);
                invalidate();
            }

            @Override
            public void onResetPositions() {
                customSnowmanNormX = -1f; customSnowmanNormY = -1f;
                customPonyNormX = -1f; customPonyNormY = -1f;
                customSecPonyNormX = -1f; customSecPonyNormY = -1f;
                Settings.setSnowmanPos(-1f, -1f);
                Settings.setPonyPos(-1f, -1f);
                Settings.setSecondaryPonyPos(-1f, -1f);
                ponyHopVel = -AndroidUtilities.dp(135);
                secPonyHopVel = -AndroidUtilities.dp(135);
                hopVel = -AndroidUtilities.dp(135);
                invalidate();
            }
        });
    }

    private void startPonyPlowWalk() {
        if (!isPonyEnabled() || composerRightX - composerLeftX < AndroidUtilities.dp(80)) return;
        float margin = AndroidUtilities.dp(34);
        float leftStop = composerLeftX + margin;
        float rightStop = Math.max(leftStop + AndroidUtilities.dp(20), composerRightX - margin - AndroidUtilities.dp(56));
        float distLeft = Math.abs(ponyX - leftStop);
        float distRight = Math.abs(ponyX - rightStop);
        ponyPlowTargetX = distLeft > distRight ? leftStop : rightStop;
        ponyPlowPrevX = ponyX;
        ponyPlowingActive = true;
        ponyAutoPlowCooldown = 36.0f;
    }

    private void clearAllSnow() {
        for (int i = 0; i < COMPOSER_BINS; i++) composerBins[i] = 0.0f;
        bubbleSnowMap.clear();
        snowmanHatSnow = 0.0f;
        snowmanShoulderSnow = 0.0f;
        ponySnowHead = 0.0f;
        for (int i = 0; i < MAX_SPLATS; i++) splatLife[i] = 0.0f;
    }

    private void spawnParticle(float cx, float cy, int count, float power, int colorRgb) {
        int spawned = 0;
        for (int i = 0; i < MAX_BURST_PARTICLES && spawned < count; i++) {
            if (burstLife[i] <= 0.01f) {
                double ang = rng.nextDouble() * Math.PI * 2.0;
                float spd = AndroidUtilities.dp(42 + rng.nextInt(145)) * power;
                burstX[i] = cx + (rng.nextFloat() - 0.5f) * AndroidUtilities.dp(14);
                burstY[i] = cy + (rng.nextFloat() - 0.5f) * AndroidUtilities.dp(14);
                burstVx[i] = (float) Math.cos(ang) * spd;
                burstVy[i] = (float) Math.sin(ang) * spd - AndroidUtilities.dp(50) * power;
                burstRadius[i] = AndroidUtilities.dpf2(2.0f + rng.nextFloat() * 3.4f);
                burstLife[i] = 0.55f + rng.nextFloat() * 0.45f;
                burstColor[i] = colorRgb;
                spawned++;
            }
        }
    }

    private void spawnCelebrationConfetti(float cx, float cy) {
        int[] palette = {
                Color.rgb(252, 82, 138), Color.rgb(252, 206, 54),
                Color.rgb(66, 198, 246), Color.rgb(122, 224, 118),
                Color.rgb(186, 112, 242)
        };
        for (int c : palette) {
            spawnParticle(cx, cy, 7, 1.1f, c);
        }
    }

    private void pushTrailPoint(float x, float y) {
        trailX[trailHead] = x;
        trailY[trailHead] = y;
        trailLife[trailHead] = 0.34f;
        trailHead = (trailHead + 1) % MAX_TRAIL_POINTS;
    }

    private void pushRainbowTrailPoint(float x, float y) {
        rbX[rbHead] = x;
        rbY[rbHead] = y;
        rbLife[rbHead] = 0.55f;
        rbHead = (rbHead + 1) % MAX_RAINBOW_TRAIL;
    }

    private void pushHoofPrint(float x, float y) {
        hoofX[hoofHead] = x;
        hoofY[hoofHead] = y;
        hoofLife[hoofHead] = 3.2f;
        hoofHead = (hoofHead + 1) % MAX_HOOF_PRINTS;
    }

    private boolean isTouchOnShovelableSnow(float x, float y) {
        // Generous composer snowbank touch zone
        if (x >= composerLeftX - AndroidUtilities.dp(14) && x <= composerRightX + AndroidUtilities.dp(14)) {
            float snowH = sampleComposerSnowHeightPx(x);
            if (snowH > AndroidUtilities.dpf2(1.4f)
                    && y >= composerTopY - snowH - AndroidUtilities.dp(24)
                    && y <= composerTopY + AndroidUtilities.dp(14)) {
                return true;
            }
        }
        // Generous visible message bubble top-rim touch zone
        for (int i = 0; i < visBubbleCount; i++) {
            Float depthObj = bubbleSnowMap.get(visMsgId[i]);
            if (depthObj != null && depthObj.floatValue() > 0.05f) {
                float snowH = AndroidUtilities.dpf2(1.4f + 13.0f * depthObj.floatValue());
                if (x >= visLeft[i] - AndroidUtilities.dp(12) && x <= visRight[i] + AndroidUtilities.dp(12)
                        && y >= visTop[i] - snowH - AndroidUtilities.dp(20) && y <= visTop[i] + AndroidUtilities.dp(12)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Smooth linearly interpolated mass-preserving snow shoveling!
     * Pushing your finger sideways literally carves a trough and piles displaced snow ahead.
     */
    private void shovelSnowSegment(float x0, float y0, float x1, float y1) {
        float dist = (float) Math.hypot(x1 - x0, y1 - y0);
        int steps = Math.max(1, Math.min(12, (int) (dist / Math.max(1f, AndroidUtilities.dp(6)))));
        float dxDir = x1 - x0;
        boolean carvedAny = false;

        for (int s = 0; s <= steps; s++) {
            float f = steps == 0 ? 1.0f : (s / (float) steps);
            float x = x0 + (x1 - x0) * f;
            float y = y0 + (y1 - y0) * f;

            if (x >= composerLeftX - AndroidUtilities.dp(18) && x <= composerRightX + AndroidUtilities.dp(18)
                    && y >= composerTopY - AndroidUtilities.dp(50) && y <= composerTopY + AndroidUtilities.dp(24)) {
                float span = Math.max(1.0f, composerRightX - composerLeftX);
                float t = Utilities.clamp((x - composerLeftX) / span, 0.999f, 0.0f);
                int center = Math.round(t * (COMPOSER_BINS - 1));
                float removed = 0.0f;
                for (int b = Math.max(0, center - 3); b <= Math.min(COMPOSER_BINS - 1, center + 3); b++) {
                    int ad = Math.abs(b - center);
                    float w = ad == 0 ? 0.56f : (ad == 1 ? 0.42f : (ad == 2 ? 0.24f : 0.10f));
                    float cut = composerBins[b] * w;
                    if (cut > 0.004f) {
                        composerBins[b] = Math.max(0.0f, composerBins[b] - cut);
                        removed += cut;
                    }
                }
                if (removed > 0.008f) {
                    carvedAny = true;
                    // Push displaced snow/leaves/petals into a visible rounded mound ahead of the finger!
                    int pushOff = dxDir >= 0 ? 5 : -5;
                    int mound = Utilities.clamp(center + pushOff, COMPOSER_BINS - 1, 0);
                    composerBins[mound] = Math.min(1.0f, composerBins[mound] + removed * 0.30f);
                    int m2 = Utilities.clamp(mound + (dxDir >= 0 ? 1 : -1), COMPOSER_BINS - 1, 0);
                    composerBins[m2] = Math.min(1.0f, composerBins[m2] + removed * 0.16f);
                    if (s == steps) {
                        int effS = SeasonWeatherEngine.resolveEffectiveSeason(Settings.getSceneSeason());
                        spawnParticle(x, composerTopY - AndroidUtilities.dp(6), 6, 0.72f,
                                SeasonWeatherEngine.getSweepParticleColor(effS, rng));
                    }
                }
            }

            // Brush snow/petals/leaves off any message bubble rim touched by the finger
            for (int i = 0; i < visBubbleCount; i++) {
                Float depthObj = bubbleSnowMap.get(visMsgId[i]);
                if (depthObj != null && depthObj.floatValue() > 0.03f) {
                    if (x >= visLeft[i] - AndroidUtilities.dp(14) && x <= visRight[i] + AndroidUtilities.dp(14)
                            && y >= visTop[i] - AndroidUtilities.dp(26) && y <= visTop[i] + AndroidUtilities.dp(14)) {
                        float next = Math.max(0.0f, depthObj.floatValue() - 0.38f);
                        if (next <= 0.02f) bubbleSnowMap.remove(visMsgId[i]);
                        else bubbleSnowMap.put(visMsgId[i], next);
                        carvedAny = true;
                        if (s == steps) {
                            int effS = SeasonWeatherEngine.resolveEffectiveSeason(Settings.getSceneSeason());
                            spawnParticle(x, visTop[i] - AndroidUtilities.dp(2), 6, 0.65f,
                                    SeasonWeatherEngine.getSweepParticleColor(effS, rng));
                        }
                    }
                }
            }
        }
        pushTrailPoint(x1, y1);
        if (carvedAny) {
            long now = SystemClock.uptimeMillis();
            if (now - lastHapticMs > 95L) {
                lastHapticMs = now;
                try {
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                } catch (Throwable ignored) {}
            }
        }
    }

    private boolean hitTestSnowman(float x, float y) {
        if (!isSnowmanEnabled() || !snowmanPresent || snowmanFlung) return false;
        float sc = Settings.getCompanionScaleMultiplier();
        return x >= snowmanX - AndroidUtilities.dp(40 * sc) && x <= snowmanX + AndroidUtilities.dp(40 * sc)
                && y >= snowmanY - AndroidUtilities.dp(90 * sc) && y <= snowmanY + AndroidUtilities.dp(18);
    }

    private boolean hitTestPony(float x, float y) {
        if (!isPonyEnabled() || ponyX <= 0f) return false;
        float sc = Settings.getCompanionScaleMultiplier();
        return x >= ponyX - AndroidUtilities.dp(34 * sc) && x <= ponyX + AndroidUtilities.dp(34 * sc)
                && y >= ponyY - AndroidUtilities.dp(66 * sc) && y <= ponyY + AndroidUtilities.dp(14);
    }

    private boolean hitTestSecondaryPony(float x, float y) {
        if (!isDualPonyEnabled() || secPonyX <= 0f) return false;
        float sc = Settings.getCompanionScaleMultiplier();
        return x >= secPonyX - AndroidUtilities.dp(34 * sc) && x <= secPonyX + AndroidUtilities.dp(34 * sc)
                && y >= secPonyY - AndroidUtilities.dp(66 * sc) && y <= secPonyY + AndroidUtilities.dp(14);
    }

    private void cancelPendingLongPress() {
        removeCallbacks(longPressRunnable);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event == null || !Settings.isAnyChatSceneActive()) return false;
        int action = event.getActionMasked();
        float x = event.getX();
        float y = event.getY();
        lastUserInteractionMs = SystemClock.uptimeMillis();
        if (activeAutoMood == CompanionWardrobe.MOOD_SLEEPY) {
            triggerAutoMood(CompanionWardrobe.MOOD_CHEERFUL, 2.5f);
        }

        if (action == MotionEvent.ACTION_POINTER_DOWN && activeDrag != DRAG_NONE) {
            cancelPendingLongPress();
            recycleVelocityTracker();
            activeDrag = DRAG_NONE;
            return false;
        }
        if (action == MotionEvent.ACTION_DOWN) {
            longPressConsumed = false;
            if (event.getPointerCount() > 1) return false;
            int effSeason = SeasonWeatherEngine.resolveEffectiveSeason(Settings.getSceneSeason());

            // 1. Tap-to-wipe glass snowball splats
            for (int i = 0; i < MAX_SPLATS; i++) {
                if (splatLife[i] > 0.05f && Math.hypot(x - splatX[i], y - splatY[i]) <= splatRadius[i] * 1.15f) {
                    spawnParticle(splatX[i], splatY[i], 14, 0.72f, Color.WHITE);
                    splatLife[i] = 0.0f;
                    triggerAutoMood(CompanionWardrobe.MOOD_SHY, 2.6f);
                    invalidate();
                    return true;
                }
            }
            // 1b. Tap glass raindrops or shooting meteors (+5 XP wish!)
            if (weatherEngine.handleInteractiveTap(x, y, effSeason, tapBurstColorOut)) {
                spawnParticle(x, y, 16, 0.85f, tapBurstColorOut[0]);
                if (effSeason == SeasonWeatherEngine.SEASON_STAR_SHOWER && isPonyEnabled()) {
                    triggerAutoMood(CompanionWardrobe.MOOD_GRATEFUL, 3.6f);
                    sayAsPony("Kayan yıldızı yakaladın! Dileğin kabul olsun (+5 XP).", 3.4f, true);
                }
                invalidate();
                return true;
            }
            // 2. Primary Pony AI Companion
            if (hitTestPony(x, y)) {
                activeDrag = DRAG_PONY;
                movedPastSlop = false;
                downX = x; downY = y; lastMoveX = x;
                dragOffX = ponyX - x; dragOffY = ponyY - y;
                postDelayed(longPressRunnable, 420L);
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                if (Settings.getCompanionReactionStyle() != 3) {
                    try { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); } catch (Throwable ignored) {}
                }
                invalidate();
                return true;
            }
            // 2b. Secondary Pony Friend (Dual Mode)
            if (hitTestSecondaryPony(x, y)) {
                activeDrag = DRAG_SEC_PONY;
                movedPastSlop = false;
                downX = x; downY = y; lastMoveX = x;
                dragOffX = secPonyX - x; dragOffY = secPonyY - y;
                postDelayed(longPressRunnable, 420L);
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                if (Settings.getCompanionReactionStyle() != 3) {
                    try { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); } catch (Throwable ignored) {}
                }
                invalidate();
                return true;
            }
            // 3. Snowman
            if (hitTestSnowman(x, y)) {
                activeDrag = DRAG_SNOWMAN;
                movedPastSlop = false;
                downX = x; downY = y;
                dragOffX = snowmanX - x; dragOffY = snowmanY - y;
                postDelayed(longPressRunnable, 450L);
                recycleVelocityTracker();
                velocityTracker = VelocityTracker.obtain();
                velocityTracker.addMovement(event);
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                if (Settings.getCompanionReactionStyle() != 3) {
                    try { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); } catch (Throwable ignored) {}
                }
                invalidate();
                return true;
            }
            // 4. Shovel accumulated snow / sakura petals / autumn leaves
            if (SeasonWeatherEngine.supportsAccumulation(effSeason) && isTouchOnShovelableSnow(x, y)) {
                activeDrag = DRAG_SHOVEL;
                lastMoveX = x; lastMoveY = y;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                shovelSnowSegment(x, y, x, y);
                triggerAutoMood(CompanionWardrobe.MOOD_PLAYFUL, 2.5f);
                invalidate();
                return true;
            }
            // 5. Passive touch air-wave repulsion on particles (does not consume chat scroll!)
            if (effSeason > SeasonWeatherEngine.SEASON_OFF) {
                weatherEngine.triggerTouchAirWave(x, y);
                invalidate();
            }
            return false;
        }

        if (longPressConsumed) {
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                longPressConsumed = false;
            }
            return true;
        }

        if (activeDrag == DRAG_NONE) return false;

        if (activeDrag == DRAG_SHOVEL) {
            if (action == MotionEvent.ACTION_MOVE) {
                shovelSnowSegment(lastMoveX, lastMoveY, x, y);
                lastMoveX = x; lastMoveY = y;
                invalidate();
                return true;
            }
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                activeDrag = DRAG_NONE;
                return true;
            }
            return true;
        }

        if (activeDrag == DRAG_SEC_PONY) {
            if (action == MotionEvent.ACTION_MOVE) {
                if (!movedPastSlop && Math.hypot(x - downX, y - downY) > AndroidUtilities.dp(8)) {
                    movedPastSlop = true;
                    cancelPendingLongPress();
                    if (secPonySnowHead > 0.1f) {
                        spawnParticle(secPonyX, secPonyY - AndroidUtilities.dp(50), 8, 0.5f, Color.WHITE);
                        secPonySnowHead *= 0.4f;
                    }
                }
                if (movedPastSlop) {
                    int w = getWidth(), h = getHeight();
                    secPonyFacing = (x >= lastMoveX) ? 1f : -1f;
                    lastMoveX = x;
                    secPonyX = Utilities.clamp(x + dragOffX, Math.max(AndroidUtilities.dp(28), w - AndroidUtilities.dp(28)), AndroidUtilities.dp(28));
                    secPonyY = Utilities.clamp(y + dragOffY, Math.max(AndroidUtilities.dp(88), h - AndroidUtilities.dp(18)), AndroidUtilities.dp(88));
                }
                invalidate();
                return true;
            }
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                cancelPendingLongPress();
                activeDrag = DRAG_NONE;
                int w = getWidth(), h = getHeight();
                if (!movedPastSlop) {
                    long nowTap = SystemClock.uptimeMillis();
                    int secId = Settings.getSecondaryPonyId();
                    if ((nowTap - lastSecPonyTapMs) < 380L) {
                        lastSecPonyTapMs = 0L;
                        triggerSignatureMove(secId, true);
                    } else {
                        lastSecPonyTapMs = nowTap;
                        secPonyHopVel = -AndroidUtilities.dp(145);
                        secPonyMagicGlow = 1.0f;
                        PonyCompanionData.PonyProfile secP = PonyCompanionData.getProfile(secId);
                        spawnParticle(secPonyX, secPonyY - AndroidUtilities.dp(34), 10, 0.72f, secP.emblemColor);
                        openCompanionSheetForPony(secId, true);
                    }
                } else if (w > 0 && h > 0) {
                    customSecPonyNormX = Utilities.clamp(secPonyX / (float) w, 0.94f, 0.06f);
                    customSecPonyNormY = Utilities.clamp(secPonyY / (float) h, 0.95f, 0.14f);
                    Settings.setSecondaryPonyPos(customSecPonyNormX, customSecPonyNormY);
                }
                invalidate();
                return true;
            }
            return true;
        }

        if (activeDrag == DRAG_PONY) {
            if (action == MotionEvent.ACTION_MOVE) {
                if (!movedPastSlop && Math.hypot(x - downX, y - downY) > AndroidUtilities.dp(8)) {
                    movedPastSlop = true;
                    cancelPendingLongPress();
                    if (ponySnowHead > 0.1f) {
                        spawnParticle(ponyX, ponyY - AndroidUtilities.dp(50), 8, 0.5f, Color.WHITE);
                        ponySnowHead *= 0.4f;
                    }
                }
                if (movedPastSlop) {
                    int w = getWidth(), h = getHeight();
                    ponyFacing = (x >= lastMoveX) ? 1f : -1f;
                    lastMoveX = x;
                    ponyX = Utilities.clamp(x + dragOffX, Math.max(AndroidUtilities.dp(28), w - AndroidUtilities.dp(28)), AndroidUtilities.dp(28));
                    ponyY = Utilities.clamp(y + dragOffY, Math.max(AndroidUtilities.dp(88), h - AndroidUtilities.dp(18)), AndroidUtilities.dp(88));
                }
                invalidate();
                return true;
            }
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                cancelPendingLongPress();
                activeDrag = DRAG_NONE;
                int w = getWidth(), h = getHeight();
                if (!movedPastSlop) {
                    long nowTap = SystemClock.uptimeMillis();
                    int activeId = Settings.getActivePonyId();
                    if ((nowTap - lastPonyTapMs) < 380L) {
                        lastPonyTapMs = 0L;
                        triggerSignatureMove(activeId, false);
                    } else {
                        lastPonyTapMs = nowTap;
                        ponyHopVel = -AndroidUtilities.dp(140);
                        ponyMagicGlow = 1.0f;
                        final PonyCompanionData.PonyProfile activeP = PonyCompanionData.getProfile(activeId);
                        spawnParticle(ponyX, ponyY - AndroidUtilities.dp(34), 10, 0.72f, activeP.emblemColor);
                        openCompanionSheetForPony(activeP.id, false);
                    }
                } else if (w > 0 && h > 0) {
                    customPonyNormX = Utilities.clamp(ponyX / (float) w, 0.94f, 0.06f);
                    customPonyNormY = Utilities.clamp(ponyY / (float) h, 0.95f, 0.14f);
                    Settings.setPonyPos(customPonyNormX, customPonyNormY);
                }
                invalidate();
                return true;
            }
            return true;
        }

        // DRAG_SNOWMAN
        if (velocityTracker != null) velocityTracker.addMovement(event);
        if (action == MotionEvent.ACTION_MOVE) {
            float dx = x - downX;
            if (!movedPastSlop && Math.hypot(dx, y - downY) > AndroidUtilities.dp(8)) {
                movedPastSlop = true;
                cancelPendingLongPress();
                if (snowmanHatSnow > 0.12f || snowmanShoulderSnow > 0.12f) {
                    spawnParticle(snowmanX, snowmanY - AndroidUtilities.dp(62), 10, 0.55f, Color.WHITE);
                    snowmanHatSnow *= 0.4f;
                    snowmanShoulderSnow *= 0.4f;
                }
            }
            if (movedPastSlop) {
                int w = getWidth(), h = getHeight();
                snowmanX = Utilities.clamp(x + dragOffX, Math.max(AndroidUtilities.dp(26), w - AndroidUtilities.dp(26)), AndroidUtilities.dp(26));
                snowmanY = Utilities.clamp(y + dragOffY, Math.max(AndroidUtilities.dp(88), h - AndroidUtilities.dp(18)), AndroidUtilities.dp(88));
                snowmanVy = 0f;
                snowmanRotDeg = Utilities.clamp(dx * 0.12f, 24f, -24f);
            }
            invalidate();
            return true;
        }

        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            cancelPendingLongPress();
            float vx = 0f, vy = 0f;
            if (velocityTracker != null) {
                velocityTracker.computeCurrentVelocity(1000, AndroidUtilities.dp(3400));
                vx = velocityTracker.getXVelocity();
                vy = velocityTracker.getYVelocity();
            }
            recycleVelocityTracker();
            activeDrag = DRAG_NONE;
            int w = getWidth(), h = getHeight();
            float speed = (float) Math.hypot(vx, vy);

            if (!movedPastSlop) {
                long nowTap = SystemClock.uptimeMillis();
                if (customSnowmanNormX >= 0f && (nowTap - lastSnowmanTapMs) < 380L) {
                    customSnowmanNormX = -1f; customSnowmanNormY = -1f;
                    Settings.setSnowmanPos(-1f, -1f);
                    hopVel = -AndroidUtilities.dp(155);
                    squashY = 0.80f;
                    spawnParticle(snowmanX, snowmanY - AndroidUtilities.dp(24), 16, 0.7f, Color.WHITE);
                    lastSnowmanTapMs = 0L;
                } else {
                    lastSnowmanTapMs = nowTap;
                    hopVel = -AndroidUtilities.dp(145);
                    squashY = 0.82f;
                    if (snowmanHatSnow > 0.1f) {
                        spawnParticle(snowmanX, snowmanY - AndroidUtilities.dp(64), 8, 0.45f, Color.WHITE);
                        snowmanHatSnow *= 0.55f;
                    }
                    int r = rng.nextInt(100);
                    int mode = (isPonyEnabled() && r < 28) ? 2 : (r < 72 ? 0 : 1);
                    startSnowballThrow(mode);
                }
            } else if (speed > AndroidUtilities.dp(1150)) {
                snowmanFlung = true;
                flingVx = vx * 1.12f;
                flingVy = vy * 1.05f - AndroidUtilities.dp(95);
                flingSpin = (vx >= 0 ? 1f : -1f) * (360f + Math.min(540f, speed * 0.25f));
                clearAllSnow();
                snowmanRespawnAtMs = SystemClock.uptimeMillis() + 30000L;
                spawnParticle(snowmanX, snowmanY - AndroidUtilities.dp(28), 32, 1.2f, Color.WHITE);
                try { performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); } catch (Throwable ignored) {}
            } else {
                snowmanRotDeg = 0f;
                squashY = 0.84f;
                hopVel = -AndroidUtilities.dp(80);
                if (w > 0 && h > 0) {
                    float defaultX = w - AndroidUtilities.dp(44);
                    if (Math.hypot(snowmanX - defaultX, snowmanY - composerTopY) < AndroidUtilities.dp(34)) {
                        customSnowmanNormX = -1f; customSnowmanNormY = -1f;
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

    private void openCompanionSheetForPony(final int targetId, final boolean isSec) {
        CompanionSheetHelper.showCompanionPanel(chatActivity, targetId, new CompanionSheetHelper.CompanionCallback() {
            @Override
            public void onRequestCelebrate() {
                float cx = isSec ? secPonyX : ponyX;
                float cy = isSec ? secPonyY : ponyY;
                spawnCelebrationConfetti(cx, cy - AndroidUtilities.dp(36));
                if (isSec) secPonyHopVel = -AndroidUtilities.dp(210);
                else ponyHopVel = -AndroidUtilities.dp(210);
                triggerAutoMood(CompanionWardrobe.MOOD_CELEBRATING, 4.0f);
                invalidate();
            }

            @Override
            public void onRequestSay(String text) {
                if (isSec) sayAsSecondaryPony(text, 4.4f);
                else sayAsPony(text, 4.4f, true);
                invalidate();
            }

            @Override
            public void onRequestCharacterChanged() {
                ponyPlowingActive = false;
                ponyMagicGlow = 1.0f;
                ponyHopVel = -AndroidUtilities.dp(150);
                spawnCelebrationConfetti(ponyX, ponyY - AndroidUtilities.dp(32));
                triggerAutoMood(CompanionWardrobe.MOOD_CHEERFUL, 3.5f);
                invalidate();
            }

            @Override
            public void onRequestPlowSnow() {
                startPonyPlowWalk();
                invalidate();
            }

            @Override
            public void onRequestRainbowGust() {
                triggerSignatureMove(PonyCompanionData.PONY_RAINBOW, isSec);
            }

            @Override
            public void onRequestResetPositions() {
                customSnowmanNormX = -1f; customSnowmanNormY = -1f;
                customPonyNormX = -1f; customPonyNormY = -1f;
                customSecPonyNormX = -1f; customSecPonyNormY = -1f;
                Settings.setSnowmanPos(-1f, -1f);
                Settings.setPonyPos(-1f, -1f);
                Settings.setSecondaryPonyPos(-1f, -1f);
                ponyPlowingActive = false;
                hopVel = -AndroidUtilities.dp(130);
                ponyHopVel = -AndroidUtilities.dp(130);
                secPonyHopVel = -AndroidUtilities.dp(130);
                spawnParticle(snowmanX, snowmanY - AndroidUtilities.dp(24), 12, 0.6f, Color.WHITE);
                invalidate();
            }
        });
    }

    private void recycleVelocityTracker() {
        if (velocityTracker != null) {
            try { velocityTracker.recycle(); } catch (Throwable ignored) {}
            velocityTracker = null;
        }
    }

    private void startSnowballThrow(int targetMode) {
        if (!snowmanPresent || snowmanFlung || activeDrag == DRAG_SNOWMAN || ballActive) return;
        snowState = STATE_THROW_BALL;
        snowStateTimer = 1.6f;
        throwProg = 0.0f;
        throwReleased = false;
        throwTargetMode = targetMode;
        if (targetMode == 0) {
            tBodyYaw = 0f; tHeadYaw = 0f; tHeadPitch = 0.05f; tHeadRoll = -6f;
        } else if (targetMode == 2 && isPonyEnabled()) {
            float dir = ponyX < snowmanX ? -0.5f : 0.5f;
            tBodyYaw = dir; tHeadYaw = dir * 1.1f; tHeadPitch = -0.1f; tHeadRoll = dir * 6f;
        } else {
            tBodyYaw = -0.32f; tHeadYaw = -0.45f; tHeadPitch = -0.38f; tHeadRoll = -5f;
        }
    }

    private void launchSnowballProjectile(int w, float topClip) {
        ballActive = true;
        ballDeflected = false;
        ballTime = 0f;
        ballStartX = snowmanX + AndroidUtilities.dp(15);
        ballStartY = snowmanY - AndroidUtilities.dp(36);
        ballTargetMsgId = -1;
        if (throwTargetMode == 2 && isPonyEnabled() && ponyX > 0f) {
            ballDuration = 0.65f;
            ballTargetX = ponyX;
            ballTargetY = ponyY - AndroidUtilities.dp(24);
        } else if (throwTargetMode == 1 && visBubbleCount > 0) {
            int pick = rng.nextInt(visBubbleCount);
            ballDuration = 0.68f;
            ballTargetX = visLeft[pick] + (visRight[pick] - visLeft[pick]) * (0.25f + rng.nextFloat() * 0.5f);
            ballTargetY = visTop[pick];
            ballTargetMsgId = visMsgId[pick];
        } else {
            throwTargetMode = 0;
            ballDuration = 0.52f;
            ballTargetX = w * (0.24f + rng.nextFloat() * 0.52f);
            ballTargetY = topClip + (Math.max(topClip + AndroidUtilities.dp(120), composerTopY) - topClip) * (0.24f + rng.nextFloat() * 0.44f);
        }
        spawnParticle(ballStartX, ballStartY, 8, 0.48f, Color.WHITE);
    }

    private void addGlassSplat(float x, float y) {
        int slot = 0;
        float minL = Float.MAX_VALUE;
        for (int i = 0; i < MAX_SPLATS; i++) {
            if (splatLife[i] <= 0.01f) { slot = i; break; }
            if (splatLife[i] < minL) { minL = splatLife[i]; slot = i; }
        }
        splatX[slot] = x;
        splatY[slot] = y;
        splatRadius[slot] = AndroidUtilities.dpf2(20f + rng.nextFloat() * 10f);
        splatLife[slot] = 4.2f;
        splatSeed[slot] = rng.nextInt(999);
    }

    private void seedForegroundFlakes(int w, int h, float topClip) {
        for (int i = 0; i < MAX_FG_FLAKES; i++) resetFlake(i, w, h, topClip, true);
        flakesSeeded = true;
    }

    private void resetFlake(int i, int w, int h, float topClip, boolean randomY) {
        float depth = 0.52f + rng.nextFloat() * 0.78f;
        flakeDepth[i] = depth;
        flakeX[i] = rng.nextFloat() * Math.max(1, w);
        flakeY[i] = randomY ? (topClip + rng.nextFloat() * Math.max(1f, h - topClip)) : (topClip - AndroidUtilities.dp(6 + rng.nextInt(26)));
        flakeCrystal[i] = (i % 3 == 0);
        flakeSize[i] = (flakeCrystal[i] ? AndroidUtilities.dpf2(3.4f + rng.nextFloat() * 2.8f) : AndroidUtilities.dpf2(1.6f + rng.nextFloat() * 1.9f)) * depth;
        flakeSpeed[i] = AndroidUtilities.dpf2(32f + rng.nextFloat() * 34f) * depth;
        flakePhase[i] = rng.nextFloat() * 6.283f;
        flakeAlpha[i] = Utilities.clamp(0.36f + depth * 0.44f, 0.94f, 0.34f);
    }

    private float sampleComposerSnowHeightPx(float x) {
        float span = Math.max(1.0f, composerRightX - composerLeftX);
        float t = Utilities.clamp((x - composerLeftX) / span, 0.999f, 0.0f);
        float fIdx = t * (COMPOSER_BINS - 1);
        int i0 = (int) fIdx;
        int i1 = Math.min(COMPOSER_BINS - 1, i0 + 1);
        float frac = fIdx - i0;
        return (composerBins[i0] * (1f - frac) + composerBins[i1] * frac) * AndroidUtilities.dpf2(25.0f);
    }

    private void depositComposerSnowAt(float x, float amount) {
        float span = Math.max(1.0f, composerRightX - composerLeftX);
        float t = Utilities.clamp((x - composerLeftX) / span, 0.999f, 0.0f);
        int bin = Math.round(t * (COMPOSER_BINS - 1));
        for (int off = -3; off <= 3; off++) {
            int bi = bin + off;
            if (bi < 0 || bi >= COMPOSER_BINS) continue;
            float w = off == 0 ? 1.0f : (Math.abs(off) == 1 ? 0.68f : (Math.abs(off) == 2 ? 0.34f : 0.14f));
            composerBins[bi] = Math.min(1.0f, composerBins[bi] + amount * w);
        }
    }

    private void depositBubbleSnow(int msgId, float amount) {
        Float prev = bubbleSnowMap.get(msgId);
        float next = Math.min(1.0f, (prev != null ? prev.floatValue() : 0.0f) + amount);
        if (bubbleSnowMap.size() > 140) bubbleSnowMap.clear();
        bubbleSnowMap.put(msgId, next);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (Settings.getReduceAnimations() || !Settings.isAnyChatSceneActive()) {
            if (sensorsRegistered) unregisterSensors();
            SnowflakesEffect.resetReactivePhysics();
            return;
        }
        ensureScrollHook();
        if (Settings.getGyroSnowEnabled() && !sensorsRegistered) updateSensorRegistration();
        else if (!Settings.getGyroSnowEnabled() && sensorsRegistered) unregisterSensors();

        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;

        weatherEngine.pollBatteryState(getContext());
        int effSeason = SeasonWeatherEngine.resolveEffectiveSeason(Settings.getSceneSeason());
        if (lastEffectiveSeason != effSeason) {
            if (lastEffectiveSeason != -1 && !SeasonWeatherEngine.supportsAccumulation(effSeason)) {
                clearAllSnow();
            }
            lastEffectiveSeason = effSeason;
        }

        getLocationInWindow(overlayWinLoc);
        float topClip = resolveTopClipY();
        resolveComposerGeometry(w, h, topClip);
        collectVisibleBubbles(topClip);
        if (!flakesSeeded) seedForegroundFlakes(w, h, topClip);

        long now = SystemClock.uptimeMillis();
        float dt = (lastFrameMs == 0L) ? 0.016f : Math.min(0.05f, Math.max(0.004f, (now - lastFrameMs) / 1000f));
        lastFrameMs = now;
        clockSec += dt;

        updateEnvironmentAndPhysics(dt, now, w, h, topClip, effSeason);
        if (isSnowmanEnabled()) updateSnowmanKinematics(dt, now, w, h, topClip);
        if (isPonyEnabled()) updatePonyCompanion(dt, w, h, topClip, effSeason);
        if (isDualPonyEnabled()) updateSecondaryPonyCompanion(dt, w, h, topClip);

        // 1. Accumulated piles on visible message bubbles & composer (Snow / Sakura / Autumn)
        if (SeasonWeatherEngine.supportsAccumulation(effSeason)) {
            drawMessageBubbleSnowCaps(canvas, w, topClip, effSeason);
            drawComposerSnowbank(canvas, effSeason);
        }

        // 2. Foreground atmosphere (Season 1 crisp Snow Crystals OR Seasons 2..8 Multi-Season Engine!)
        if (effSeason == SeasonWeatherEngine.SEASON_WINTER_SNOW && !weatherEngine.isLowBatteryPaused()) {
            drawForegroundSnowfall(canvas, dt, w, h, topClip);
        } else if (effSeason >= SeasonWeatherEngine.SEASON_BLIZZARD) {
            weatherEngine.updateAndDrawSeasonParticles(
                    canvas, effSeason, dt, clockSec, w, h, topClip,
                    composerLeftX, composerRightX, composerTopY,
                    windX, speedFactor, densityBoost,
                    flakeX, flakeY, flakeSize, flakeSpeed, flakePhase, flakeAlpha, flakeDepth, MAX_FG_FLAKES,
                    visLeft, visRight, visTop, visMsgId, visBubbleCount,
                    seasonHooks
            );
        }

        // 3. Shovel ribbon trail + pony snow hoof prints / rainbow trail
        drawShovelTrail(canvas, dt);
        ponyRenderer.drawHoofPrints(canvas, hoofX, hoofY, hoofLife, MAX_HOOF_PRINTS);
        ponyRenderer.drawRainbowTrail(canvas, rbX, rbY, rbLife, MAX_RAINBOW_TRAIL);

        float scaleMult = Settings.getCompanionScaleMultiplier();
        int dispMood = resolveDisplayedMood();
        float emoteAlpha = Settings.getCompanionMoodMode() > 0
                ? 0.92f
                : Utilities.clamp(moodEmoteLife / 1.1f, 1.0f, 0.0f);

        // 4. Secondary AI Pony Partner (Dual Pony Mode == 4)
        if (isDualPonyEnabled()) {
            int secId = Settings.getSecondaryPonyId();
            PonyCompanionData.PonyProfile secProfile = PonyCompanionData.getProfile(secId);
            ponyRenderer.drawPony(
                    canvas, secProfile,
                    secPonyX, secPonyY + secPonyHopY,
                    0.85f * scaleMult, secPonyFacing,
                    clockSec + 1.3f, secPonyWalkPhase, secPonyWalkAmt,
                    secPonyWingDeg, 0f, secPonyBlink,
                    secPonySnowHead, secPonyMagicGlow,
                    activeDrag == DRAG_SEC_PONY, musicPlayingNow,
                    secPonyAirborne || secPonyHopY < -AndroidUtilities.dp(8),
                    Settings.getPonyAccessory(secId),
                    dispMood, emoteAlpha * 0.85f,
                    secPonySpeechLife > 0.05f
            );
            if (secPonySpeechLife > 0.01f && secPonySpeechText != null) {
                ponyRenderer.drawSpeechBubble(canvas, secPonySpeechText, secPonyX,
                        secPonyY + secPonyHopY - AndroidUtilities.dp(56 * scaleMult), w);
            }
        }

        // 5. Primary AI Pony Companion (+ wardrobe + 16-mood emote + magic shield + live speech bubble)
        if (isPonyEnabled()) {
            int activeId = Settings.getActivePonyId();
            PonyCompanionData.PonyProfile profile = PonyCompanionData.getProfile(activeId);
            ponyRenderer.drawPony(
                    canvas, profile,
                    ponyX, ponyY + ponyHopY,
                    0.88f * scaleMult, ponyFacing,
                    clockSec, ponyWalkPhase, ponyWalkAmt,
                    ponyWingDeg, ponyHeadPitch, ponyBlink,
                    ponySnowHead, ponyMagicGlow,
                    activeDrag == DRAG_PONY, musicPlayingNow,
                    ponyAirborne || ponyHopY < -AndroidUtilities.dp(8),
                    Settings.getPonyAccessory(activeId),
                    dispMood, emoteAlpha,
                    ponySpeechLife > 0.05f
            );
            if (ponyShieldLife > 0.01f) {
                ponyRenderer.drawMagicShield(canvas, profile, ponyX, ponyY + ponyHopY - AndroidUtilities.dp(26 * scaleMult),
                        ponyShieldLife / 1.15f, clockSec);
            }
            if (isNightHours && activeDrag != DRAG_PONY) {
                ponyRenderer.drawNightMoonHalo(canvas, ponyX + ponyFacing * AndroidUtilities.dp(18 * scaleMult),
                        ponyY + ponyHopY - AndroidUtilities.dp(56 * scaleMult), clockSec);
            }
            if (ponySpeechLife > 0.01f && ponySpeechText != null) {
                ponyRenderer.drawSpeechBubble(canvas, ponySpeechText, ponyX,
                        ponyY + ponyHopY - AndroidUtilities.dp(56 * scaleMult), w);
            }
        }

        // 6. Living Spring-Damped Snowman (+ wearable Wardrobe Accessory!)
        if (isSnowmanEnabled() && snowmanPresent) {
            drawLivingSnowman(canvas, scaleMult);
        }

        // 7. Thrown snowball + melting splats
        drawSnowballAndSplats(canvas, dt, w);

        // 8. Burst particles + snowman frosty breath puffs
        drawBurstParticles(canvas, dt);
        if (effSeason == SeasonWeatherEngine.SEASON_WINTER_SNOW || effSeason == SeasonWeatherEngine.SEASON_BLIZZARD) {
            drawSnowmanBreathPuffs(canvas, dt);
        }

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
                if (listTop > topClip && listTop < getHeight() * 0.45f) topClip = listTop;
            }
        } catch (Throwable ignored) {}
        return Math.max(0.0f, topClip);
    }

    private void resolveComposerGeometry(int viewW, int viewH, float topClip) {
        composerLeftX = AndroidUtilities.dp(12);
        composerRightX = viewW - AndroidUtilities.dp(12);
        rawComposerTopY = viewH - AndroidUtilities.dp(56);
        float defaultSnowX = viewW - AndroidUtilities.dp(44);

        try {
            ChatActivityEnterView enterView = chatActivity.getChatActivityEnterView();
            if (enterView != null && enterView.getVisibility() == View.VISIBLE) {
                EditTextCaption editField = enterView.getEditField();
                if (editField != null && editField.getVisibility() == View.VISIBLE && editField.getHeight() > 0) {
                    editField.getLocationInWindow(tmpWinLoc);
                    float editTop = (tmpWinLoc[1] - overlayWinLoc[1]) - AndroidUtilities.dp(5);
                    if (editTop > topClip + AndroidUtilities.dp(40) && editTop < viewH - AndroidUtilities.dp(20)) rawComposerTopY = editTop;
                } else if (enterView.getHeight() > 0) {
                    enterView.getLocationInWindow(tmpWinLoc);
                    float evTop = (tmpWinLoc[1] - overlayWinLoc[1]) + AndroidUtilities.dp(4);
                    if (evTop > topClip + AndroidUtilities.dp(40) && evTop < viewH - AndroidUtilities.dp(20)) rawComposerTopY = evTop;
                }
                View sendBtn = enterView.getSendButton();
                if (sendBtn != null && sendBtn.getVisibility() == View.VISIBLE && sendBtn.getWidth() > 0) {
                    sendBtn.getLocationInWindow(tmpWinLoc);
                    float scx = (tmpWinLoc[0] - overlayWinLoc[0]) + sendBtn.getWidth() * 0.5f;
                    float st = tmpWinLoc[1] - overlayWinLoc[1];
                    if (scx > AndroidUtilities.dp(44) && scx < viewW - AndroidUtilities.dp(16)) {
                        defaultSnowX = Math.min(viewW - AndroidUtilities.dp(42), scx);
                    }
                    if (st > topClip + AndroidUtilities.dp(40) && st < rawComposerTopY + AndroidUtilities.dp(12)) rawComposerTopY = Math.min(rawComposerTopY, st);
                }
            }
        } catch (Throwable ignored) {}

        // Smooth glide tracking so keyboard open/close never snaps the snowbank abruptly
        if (!composerInitialized) {
            composerTopY = rawComposerTopY;
            composerInitialized = true;
        } else {
            composerTopY += (rawComposerTopY - composerTopY) * 0.30f;
            if (Math.abs(rawComposerTopY - composerTopY) < 0.75f) {
                composerTopY = rawComposerTopY;
            }
        }

        if (!customPosLoaded) {
            customSnowmanNormX = Settings.getSnowmanPosX();
            customSnowmanNormY = Settings.getSnowmanPosY();
            customPonyNormX = Settings.getPonyPosX();
            customPonyNormY = Settings.getPonyPosY();
            customSecPonyNormX = Settings.getSecondaryPonyPosX();
            customSecPonyNormY = Settings.getSecondaryPonyPosY();
            customPosLoaded = true;
        }

        if (customSnowmanNormX >= 0f && customSnowmanNormY >= 0f) {
            anchorX = Utilities.clamp(customSnowmanNormX * viewW, Math.max(AndroidUtilities.dp(28), viewW - AndroidUtilities.dp(28)), AndroidUtilities.dp(28));
            float desiredY = Utilities.clamp(customSnowmanNormY * viewH, Math.max(topClip + AndroidUtilities.dp(74), composerTopY + AndroidUtilities.dp(2)), Math.max(topClip + AndroidUtilities.dp(74), AndroidUtilities.dp(88)));
            anchorY = Math.abs(desiredY - composerTopY) < AndroidUtilities.dp(22)
                    ? composerTopY - sampleComposerSnowHeightPx(anchorX) * 0.72f + AndroidUtilities.dp(2)
                    : desiredY;
        } else {
            anchorX = defaultSnowX;
            anchorY = composerTopY - sampleComposerSnowHeightPx(anchorX) * 0.72f + AndroidUtilities.dp(2);
        }

        if (customPonyNormX >= 0f && customPonyNormY >= 0f) {
            ponyAnchorX = Utilities.clamp(customPonyNormX * viewW, Math.max(AndroidUtilities.dp(32), viewW - AndroidUtilities.dp(32)), AndroidUtilities.dp(32));
            float pDesiredY = Utilities.clamp(customPonyNormY * viewH, Math.max(topClip + AndroidUtilities.dp(74), composerTopY + AndroidUtilities.dp(2)), Math.max(topClip + AndroidUtilities.dp(74), AndroidUtilities.dp(88)));
            ponyAnchorY = Math.abs(pDesiredY - composerTopY) < AndroidUtilities.dp(22)
                    ? composerTopY - sampleComposerSnowHeightPx(ponyAnchorX) * 0.65f + AndroidUtilities.dp(2)
                    : pDesiredY;
        } else {
            float maxWander = Math.max(AndroidUtilities.dp(90), viewW - AndroidUtilities.dp(150));
            ponyAnchorX = Utilities.clamp(AndroidUtilities.dp(78) + ponyTargetOffsetX, maxWander, AndroidUtilities.dp(52));
            ponyAnchorY = composerTopY - sampleComposerSnowHeightPx(ponyAnchorX) * 0.65f + AndroidUtilities.dp(2);
        }

        if (customSecPonyNormX >= 0f && customSecPonyNormY >= 0f) {
            secPonyAnchorX = Utilities.clamp(customSecPonyNormX * viewW, Math.max(AndroidUtilities.dp(32), viewW - AndroidUtilities.dp(32)), AndroidUtilities.dp(32));
            float sDesiredY = Utilities.clamp(customSecPonyNormY * viewH, Math.max(topClip + AndroidUtilities.dp(74), composerTopY + AndroidUtilities.dp(2)), Math.max(topClip + AndroidUtilities.dp(74), AndroidUtilities.dp(88)));
            secPonyAnchorY = Math.abs(sDesiredY - composerTopY) < AndroidUtilities.dp(22)
                    ? composerTopY - sampleComposerSnowHeightPx(secPonyAnchorX) * 0.65f + AndroidUtilities.dp(2)
                    : sDesiredY;
        } else {
            secPonyAnchorX = Utilities.clamp(viewW - AndroidUtilities.dp(96), Math.max(AndroidUtilities.dp(90), viewW - AndroidUtilities.dp(52)), AndroidUtilities.dp(60));
            secPonyAnchorY = composerTopY - sampleComposerSnowHeightPx(secPonyAnchorX) * 0.65f + AndroidUtilities.dp(2);
        }
    }

    private void collectVisibleBubbles(float topClip) {
        visBubbleCount = 0;
        int maxMsgId = -1;
        RecyclerListView listView = chatActivity.getChatListView();
        if (listView == null || listView.getChildCount() == 0) return;
        int count = listView.getChildCount();
        for (int i = 0; i < count && visBubbleCount < MAX_VISIBLE_BUBBLES; i++) {
            View child = listView.getChildAt(i);
            if (!(child instanceof ChatMessageCell) || child.getVisibility() != View.VISIBLE || child.getAlpha() < 0.25f) continue;
            ChatMessageCell cell = (ChatMessageCell) child;
            cell.getLocationInWindow(tmpWinLoc);
            float bTop = (tmpWinLoc[1] - overlayWinLoc[1]) + cell.getBackgroundDrawableTop();
            if (bTop < topClip + AndroidUtilities.dp(6) || bTop > composerTopY - AndroidUtilities.dp(14)) continue;
            float bLeft = (tmpWinLoc[0] - overlayWinLoc[0]) + cell.getBackgroundDrawableLeft() + AndroidUtilities.dp(8);
            float bRight = (tmpWinLoc[0] - overlayWinLoc[0]) + cell.getBackgroundDrawableRight() - AndroidUtilities.dp(8);
            if (bRight - bLeft < AndroidUtilities.dp(44)) continue;
            int msgId = cell.getMessageObject() != null ? cell.getMessageObject().getId() : (100000 + i);
            if (msgId > 0 && msgId < 100000 && msgId > maxMsgId) maxMsgId = msgId;
            visLeft[visBubbleCount] = bLeft;
            visRight[visBubbleCount] = bRight;
            visTop[visBubbleCount] = bTop;
            visMsgId[visBubbleCount] = msgId;
            visBubbleCount++;
        }
        // Subtle cheerful reaction hop when a brand-new message arrives in the open chat
        if (maxMsgId > 0) {
            if (lastSeenTopMsgId > 0 && maxMsgId > lastSeenTopMsgId) {
                long now = SystemClock.uptimeMillis();
                if (now - lastMsgHopMs > 2800L && activeDrag == DRAG_NONE) {
                    lastMsgHopMs = now;
                    if (isSnowmanEnabled() && snowmanPresent && !snowmanFlung) {
                        hopVel = -AndroidUtilities.dp(95);
                        squashY = 0.90f;
                    }
                    if (isPonyEnabled()) {
                        ponyHopVel = -AndroidUtilities.dp(105);
                        ponyMagicGlow = Math.max(ponyMagicGlow, 0.85f);
                    }
                }
            }
            if (maxMsgId > lastSeenTopMsgId) lastSeenTopMsgId = maxMsgId;
        }
    }

    private void updateEnvironmentAndPhysics(float dt, long now, int w, int h, float topClip, int effSeason) {
        if (moodEmoteLife > 0f) {
            moodEmoteLife = Math.max(0f, moodEmoteLife - dt);
        }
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
            // Charging transition reaction
            boolean chargingNow = weatherEngine.isDeviceCharging();
            if (chargingNow && !wasChargingState) {
                wasChargingState = true;
                triggerAutoMood(CompanionWardrobe.MOOD_CHEERFUL, 3.6f);
                if (isPonyEnabled()) {
                    ponyHopVel = -AndroidUtilities.dp(135);
                    sayAsPony(PonyCompanionData.pickContextualLine(
                            PonyCompanionData.getProfile(Settings.getActivePonyId()), "charging"), 2.8f, false);
                }
            } else if (!chargingNow) {
                wasChargingState = false;
            }

            // Typing & focus observer
            boolean typingNow = false;
            try {
                ChatActivityEnterView ev = chatActivity.getChatActivityEnterView();
                if (ev != null && ev.getEditField() != null && ev.getEditField().getText() != null) {
                    typingNow = ev.getEditField().getText().length() > 0 && ev.getEditField().isFocused();
                }
            } catch (Throwable ignored) {}
            if (typingNow && !wasTypingActive) {
                wasTypingActive = true;
                lastUserInteractionMs = now;
                triggerAutoMood(CompanionWardrobe.MOOD_FOCUSED, 2.8f);
            } else if (!typingNow) {
                wasTypingActive = false;
            }
        }

        // Automatic mood progression (Sleepy after 40s idle, Shivering in Blizzard, Protective in Ghost)
        if (moodEmoteLife <= 0.05f) {
            if (effSeason == SeasonWeatherEngine.SEASON_BLIZZARD || Math.abs(windX) > 18f) {
                activeAutoMood = CompanionWardrobe.MOOD_SHIVERING;
                moodEmoteLife = 1.6f;
            } else if (now - lastUserInteractionMs > 40000L && !musicPlayingNow) {
                activeAutoMood = CompanionWardrobe.MOOD_SLEEPY;
                moodEmoteLife = 2.4f;
            } else if (weatherEngine.getCachedBatteryPct() <= 20 && !weatherEngine.isDeviceCharging()) {
                activeAutoMood = CompanionWardrobe.MOOD_RESTING;
            } else if (Settings.getGhostModeEnabledGlobal() && rng.nextInt(320) == 0) {
                activeAutoMood = CompanionWardrobe.MOOD_PROTECTIVE;
                moodEmoteLife = 2.2f;
            } else if (isNightHours) {
                activeAutoMood = CompanionWardrobe.MOOD_CALM;
            } else {
                activeAutoMood = CompanionWardrobe.MOOD_CHEERFUL;
            }
        }

        boolean recentlyScrolled = (now - lastScrollUptimeMs) < 340L;
        if (!recentlyScrolled) {
            targetSpeedFactor += (1.0f - targetSpeedFactor) * Math.min(1f, dt * 2.6f);
            sustainedScrollSec = Math.max(0f, sustainedScrollSec - dt * 0.70f);
        }
        speedFactor += (targetSpeedFactor - speedFactor) * Math.min(1f, dt * 7.5f);
        float targetDen = sustainedScrollSec > 0.68f ? Utilities.clamp((sustainedScrollSec - 0.68f) * 0.44f, 0.90f, 0f) : 0f;
        densityBoost += (targetDen - densityBoost) * Math.min(1f, dt * (targetDen > densityBoost ? 2.5f : 1.0f));

        float turbWind = weatherEngine.computeTurbulenceWind(dt, effSeason);
        if (Settings.getGyroSnowEnabled()) {
            gyroWindImpulse *= (float) Math.pow(0.14, dt);
            if (Math.abs(gyroWindImpulse) < 0.08f) gyroWindImpulse = 0f;
            tiltWindTarget *= (float) Math.pow(0.32, dt);
            float combined = Utilities.clamp(gyroWindImpulse + tiltWindTarget + turbWind, 38f, -38f);
            windX += (combined - windX) * Math.min(1f, dt * 8.0f);
            if (Math.abs(windX) < 0.05f && Math.abs(combined) < 0.05f) windX = 0f;
        } else {
            windX += (turbWind - windX) * Math.min(1f, dt * 5.0f);
        }
        SnowflakesEffect.setReactivePhysics(speedFactor, densityBoost, windX);

        // Soft settling, wind erosion & tall-peak gentle compaction across the 48 snow bins
        float windDiffBoost = 1.0f + Math.min(2.2f, Math.abs(windX) * 0.08f);
        float smoothStep = Math.min(0.22f, dt * 0.85f * windDiffBoost);
        for (int i = 1; i < COMPOSER_BINS - 1; i++) {
            float avg = (composerBins[i - 1] + composerBins[i] + composerBins[i + 1]) / 3f;
            composerBins[i] += (avg - composerBins[i]) * smoothStep;
            if (composerBins[i] > 0.72f) {
                composerBins[i] = Math.max(0.72f, composerBins[i] - dt * 0.0024f);
            }
        }

        // Wind-blown spindrift powder particles skimming off tall snowbank crests
        if (Math.abs(windX) > 4.2f) {
            spindriftTimer -= dt;
            if (spindriftTimer <= 0f) {
                spindriftTimer = Math.max(0.06f, 0.22f - Math.abs(windX) * 0.004f);
                int pickBin = rng.nextInt(COMPOSER_BINS);
                if (composerBins[pickBin] > 0.22f) {
                    float span = Math.max(1f, composerRightX - composerLeftX);
                    float sx = composerLeftX + (pickBin / (float) (COMPOSER_BINS - 1)) * span;
                    float sy = composerTopY - composerBins[pickBin] * AndroidUtilities.dpf2(25f);
                    for (int pIdx = 0; pIdx < MAX_BURST_PARTICLES; pIdx++) {
                        if (burstLife[pIdx] <= 0.01f) {
                            burstX[pIdx] = sx;
                            burstY[pIdx] = sy;
                            burstVx[pIdx] = windX * AndroidUtilities.dpf2(8.2f) + (rng.nextFloat() - 0.5f) * AndroidUtilities.dp(18);
                            burstVy[pIdx] = -AndroidUtilities.dp(24 + rng.nextInt(28));
                            burstRadius[pIdx] = AndroidUtilities.dpf2(1.4f + rng.nextFloat() * 1.6f);
                            burstLife[pIdx] = 0.42f + rng.nextFloat() * 0.28f;
                            burstColor[pIdx] = Color.WHITE;
                            break;
                        }
                    }
                }
            }
        }
    }

    /** Second-order spring integrator for buttery, non-robotic skeletal animation. */
    private static float spring(float cur, float target, float[] velOut, int idx, float stiffness, float damping, float dt) {
        float acc = (target - cur) * stiffness - velOut[idx] * damping;
        velOut[idx] += acc * dt;
        return cur + velOut[idx] * dt;
    }

    private void updateSnowmanKinematics(float dt, long now, int w, int h, float topClip) {
        if (!snowmanPresent) {
            if (now >= snowmanRespawnAtMs && snowmanRespawnAtMs > 0L) {
                snowmanPresent = true; snowmanFlung = false; snowmanSpawnScale = 0.08f;
                snowmanX = anchorX; snowmanY = anchorY; snowmanVy = 0f; snowmanRotDeg = 0f;
                squashY = 0.68f; hopVel = -AndroidUtilities.dp(145);
                snowState = STATE_WATCH_USER; snowStateTimer = 3.8f;
                spawnParticle(anchorX, anchorY - AndroidUtilities.dp(16), 18, 0.72f, Color.WHITE);
                if (isPonyEnabled()) {
                    sayAsPony("Tekrar hoş geldin!", 2.8f);
                }
            }
            return;
        }
        if (snowmanX == 0f && snowmanY == 0f) { snowmanX = anchorX; snowmanY = anchorY; }
        snowmanSpawnScale += (1f - snowmanSpawnScale) * Math.min(1f, dt * 5.2f);

        if (snowmanFlung) {
            snowmanX += flingVx * dt;
            snowmanY += flingVy * dt;
            flingVy += AndroidUtilities.dp(900) * dt;
            snowmanRotDeg += flingSpin * dt;
            if (snowmanX < -AndroidUtilities.dp(120) || snowmanX > w + AndroidUtilities.dp(120)
                    || snowmanY < -AndroidUtilities.dp(140) || snowmanY > h + AndroidUtilities.dp(140)) {
                snowmanPresent = false; snowmanFlung = false;
            }
            return;
        }

        if (activeDrag != DRAG_SNOWMAN) {
            snowmanX += (anchorX - snowmanX) * Math.min(1f, dt * 8.5f);
            // Real gravity drop when snow under the snowman is shoveled away!
            if (snowmanY < anchorY - AndroidUtilities.dp(1.5f)) {
                snowmanVy += AndroidUtilities.dp(680) * dt;
                snowmanY += snowmanVy * dt;
                if (snowmanY >= anchorY) {
                    snowmanY = anchorY;
                    if (snowmanVy > AndroidUtilities.dp(90)) {
                        squashY = 0.84f;
                        spawnParticle(snowmanX, snowmanY, 6, 0.35f, Color.WHITE);
                    }
                    snowmanVy = 0f;
                }
            } else {
                snowmanY += (anchorY - snowmanY) * Math.min(1f, dt * 11f);
                snowmanVy = 0f;
            }
            snowmanRotDeg += (0f - snowmanRotDeg) * Math.min(1f, dt * 9f);
        }

        // Hop & squash-and-stretch spring
        if (Math.abs(hopY) > 0.2f || Math.abs(hopVel) > 0.2f) {
            hopY += hopVel * dt;
            hopVel += AndroidUtilities.dp(560) * dt;
            if (hopY > 0f) {
                hopY = 0f; hopVel = 0f;
                squashY = 0.87f;
            }
        }
        float[] sv = {squashVel};
        squashY = spring(squashY, 1.0f, sv, 0, 140f, 13f, dt);
        squashVel = sv[0];

        // Natural blink & occasional double-blink
        nextBlinkSec -= dt;
        if (nextBlinkSec <= 0f) {
            blinkVal = 1.0f;
            if (pendingDoubleBlinks > 0) {
                pendingDoubleBlinks--;
                nextBlinkSec = 0.22f;
            } else {
                pendingDoubleBlinks = rng.nextInt(4) == 0 ? 1 : 0;
                nextBlinkSec = 2.6f + rng.nextFloat() * 4.5f;
            }
        }
        if (blinkVal > 0f) blinkVal = Math.max(0f, blinkVal - dt * 7.5f);

        // Non-repeating organic multi-octave drift (incommensurate frequencies!)
        float orgA = (float) Math.sin(clockSec * 0.43f) * 0.5f + (float) Math.sin(clockSec * 1.13f + 1.4f) * 0.5f;
        float orgB = (float) Math.sin(clockSec * 0.71f + 2.1f) * 0.5f + (float) Math.sin(clockSec * 1.67f) * 0.5f;

        // Target arm angles (smoothly spring-interpolated — ZERO jumps!)
        float tShL = -150f + orgA * 10f;
        float tElL = -170f + orgB * 14f;
        float tShR = -30f - orgA * 9f;
        float tElR = -10f - orgB * 12f;

        if (snowState == STATE_THROW_BALL) {
            throwProg += dt * 1.38f;
            if (throwProg < 0.50f) {
                float p = throwProg / 0.50f;
                tShR = 22f - p * 105f;
                tElR = tShR - 36f;
            } else {
                if (!throwReleased) {
                    throwReleased = true;
                    launchSnowballProjectile(w, topClip);
                }
                float p = Math.min(1f, (throwProg - 0.50f) / 0.36f);
                tShR = -83f - p * 44f;
                tElR = tShR - 18f;
            }
            if (throwProg >= 1.18f) {
                snowState = STATE_WATCH_USER;
                snowStateTimer = 2.6f + rng.nextFloat() * 2.2f;
                tBodyYaw = 0f; tHeadYaw = 0f; tHeadPitch = 0.04f; tHeadRoll = 4f;
            }
        } else if (activeDrag != DRAG_SNOWMAN) {
            nextAutoThrowSec -= dt;
            if (nextAutoThrowSec <= 0f && !ballActive && clockSec > 9f) {
                nextAutoThrowSec = 18f + rng.nextFloat() * 14f;
                int r = rng.nextInt(100);
                startSnowballThrow(isPonyEnabled() && r < 30 ? 2 : (r < 65 ? 0 : 1));
            } else {
                snowStateTimer -= dt;
                if (snowStateTimer <= 0f) {
                    int roll = rng.nextInt(100);
                    if (isPonyEnabled() && roll < 24) {
                        snowState = STATE_WATCH_PONY;
                        snowStateTimer = 3.2f + rng.nextFloat() * 2.6f;
                        float dir = ponyX < snowmanX ? -0.58f : 0.58f;
                        tBodyYaw = dir * 0.65f; tHeadYaw = dir; tHeadPitch = 0.02f; tHeadRoll = dir * 7f;
                    } else if (roll < 56) {
                        snowState = STATE_WATCH_USER;
                        snowStateTimer = 3.8f + rng.nextFloat() * 3.4f;
                        tBodyYaw = orgA * 0.08f; tHeadYaw = 0f; tHeadPitch = 0.05f;
                        tHeadRoll = (rng.nextBoolean() ? 1f : -1f) * (3.5f + rng.nextFloat() * 5.5f);
                    } else if (roll < 82) {
                        snowState = STATE_READ_CHAT;
                        snowStateTimer = 2.8f + rng.nextFloat() * 2.8f;
                        tHeadYaw = -0.7f + rng.nextFloat() * 1.25f;
                        tBodyYaw = tHeadYaw * 0.5f;
                        tHeadPitch = -0.26f - rng.nextFloat() * 0.34f;
                        tHeadRoll = tHeadYaw * 5.5f;
                    } else {
                        snowState = STATE_IDLE;
                        snowStateTimer = 2.6f + rng.nextFloat() * 3.0f;
                        tBodyYaw = (rng.nextFloat() - 0.5f) * 0.4f;
                        tHeadYaw = tBodyYaw + (rng.nextFloat() - 0.5f) * 0.35f;
                        tHeadPitch = -0.04f; tHeadRoll = 0f;
                    }
                }
            }
        }

        if (activeDrag == DRAG_SNOWMAN) {
            tShL = -165f + (float) Math.sin(clockSec * 14f) * 26f;
            tElL = -130f + (float) Math.sin(clockSec * 16f) * 28f;
            tShR = -15f - (float) Math.sin(clockSec * 15f) * 26f;
            tElR = -50f - (float) Math.sin(clockSec * 17f) * 28f;
        } else if (musicPlayingNow) {
            float beat = (float) Math.sin(clockSec * 6.4f) * 22f;
            tShL = -132f + beat * 0.55f; tElL = -114f + beat;
            tShR = -48f - beat * 0.55f; tElR = -66f - beat;
        } else if (snowState == STATE_WATCH_USER) {
            // Subtle slow wave instead of frantic looping
            float wv = (float) Math.sin(clockSec * 3.2f) * 16f + (float) Math.sin(clockSec * 1.1f) * 6f;
            tShR = -52f + wv * 0.45f; tElR = -70f + wv;
        } else if (snowState == STATE_READ_CHAT) {
            tShL = -132f + headPitch * 24f; tElL = tShL - 26f;
        }

        float desiredHeadYaw = snowState == STATE_WATCH_USER
                ? Utilities.clamp(subtlePupilTiltX * 0.28f + orgA * 0.08f, 0.30f, -0.30f)
                : Utilities.clamp(tHeadYaw + (Math.abs(windX) > 6f ? windX / 48f : 0f), 0.90f, -0.90f);

        float[] v = {bodyYawVel, headYawVel, headPitchVel, headRollVel, shLVel, elLVel, shRVel, elRVel};
        bodyYaw   = spring(bodyYaw, tBodyYaw, v, 0, 56f, 11f, dt);
        headYaw   = spring(headYaw, desiredHeadYaw, v, 1, 72f, 12f, dt);
        headPitch = spring(headPitch, tHeadPitch + orgB * 0.05f, v, 2, 68f, 12f, dt);
        headRoll  = spring(headRoll, tHeadRoll + orgA * 2.2f, v, 3, 64f, 11f, dt);
        shL       = spring(shL, tShL, v, 4, 82f, 11.5f, dt);
        elL       = spring(elL, tElL, v, 5, 76f, 11.0f, dt);
        shR       = spring(shR, tShR, v, 6, 82f, 11.5f, dt);
        elR       = spring(elR, tElR, v, 7, 76f, 11.0f, dt);
        bodyYawVel = v[0]; headYawVel = v[1]; headPitchVel = v[2]; headRollVel = v[3];
        shLVel = v[4]; elLVel = v[5]; shRVel = v[6]; elRVel = v[7];
    }

    private void updatePonyCompanion(float dt, int w, int h, float topClip, int effSeason) {
        if (ponyX == 0f && ponyY == 0f) { ponyX = ponyAnchorX; ponyY = ponyAnchorY; }
        ponyMagicGlow = Math.max(0.28f, ponyMagicGlow - dt * 0.45f);
        if (ponySpeechLife > 0f) ponySpeechLife = Math.max(0f, ponySpeechLife - dt);
        if (ponyShieldLife > 0f) ponyShieldLife = Math.max(0f, ponyShieldLife - dt);
        if (rainbowGustLife > 0f) rainbowGustLife = Math.max(0f, rainbowGustLife - dt);

        // Decay rainbow flight trail & snow hoof prints
        for (int i = 0; i < MAX_RAINBOW_TRAIL; i++) {
            if (rbLife[i] > 0f) rbLife[i] = Math.max(0f, rbLife[i] - dt);
        }
        for (int i = 0; i < MAX_HOOF_PRINTS; i++) {
            if (hoofLife[i] > 0f) hoofLife[i] = Math.max(0f, hoofLife[i] - dt);
        }

        PonyCompanionData.PonyProfile p = PonyCompanionData.getProfile(Settings.getActivePonyId());
        if (activeDrag != DRAG_PONY) {
            if (ponyPlowingActive) {
                float dx = ponyPlowTargetX - ponyX;
                if (Math.abs(dx) > AndroidUtilities.dp(5)) {
                    ponyFacing = dx > 0f ? 1f : -1f;
                    float move = Math.signum(dx) * Math.min(Math.abs(dx), AndroidUtilities.dp(74) * dt);
                    ponyX += move;
                    ponyY += ((composerTopY - sampleComposerSnowHeightPx(ponyX) * 0.55f + AndroidUtilities.dp(2)) - ponyY) * Math.min(1f, dt * 10f);
                    ponyWalkAmt = 1.0f;
                    ponyWalkPhase += dt * 10.5f;
                    if (Math.abs(ponyX - ponyPlowPrevX) > AndroidUtilities.dp(6)) {
                        float lead = ponyFacing * AndroidUtilities.dp(18);
                        shovelSnowSegment(ponyPlowPrevX + lead, composerTopY - AndroidUtilities.dp(8),
                                ponyX + lead, composerTopY - AndroidUtilities.dp(8));
                        ponyPlowPrevX = ponyX;
                    }
                } else {
                    ponyPlowingActive = false;
                    ponyHopVel = -AndroidUtilities.dp(120);
                    sayAsPony("Yol açıldı, tertemiz oldu!", 2.8f);
                }
            } else {
                if (p.id == PonyCompanionData.PONY_APPLEJACK && customPonyNormX < 0f) {
                    ponyAutoPlowCooldown -= dt;
                    if (ponyAutoPlowCooldown <= 0f) {
                        float maxSnow = 0f;
                        for (int i = 0; i < COMPOSER_BINS; i++) {
                            if (composerBins[i] > maxSnow) maxSnow = composerBins[i];
                        }
                        if (maxSnow > 0.78f) {
                            startPonyPlowWalk();
                            sayAsPony("Kar bayağı birikmiş, biraz kürüyeyim.", 3.0f);
                        } else {
                            ponyAutoPlowCooldown = 12.0f;
                        }
                    }
                }
                if (customPonyNormX < 0f) {
                    ponyWanderTimer -= dt;
                    if (ponyWanderTimer <= 0f || ponyRoamTargetX < 0f) {
                        ponyWanderTimer = 3.2f + rng.nextFloat() * 4.2f;
                        int pickRoll = rng.nextInt(100);
                        float safeLeft = AndroidUtilities.dp(44);
                        float safeRight = Math.max(safeLeft + AndroidUtilities.dp(40), w - AndroidUtilities.dp(56));
                        if (p.hasWings && pickRoll < 46 && visBubbleCount > 0) {
                            // Fly up & perch on a visible message bubble!
                            int b = rng.nextInt(visBubbleCount);
                            ponyRoamTargetX = Utilities.clamp((visLeft[b] + visRight[b]) * 0.5f, safeRight, safeLeft);
                            ponyRoamTargetY = Math.max(topClip + AndroidUtilities.dp(76), visTop[b] + AndroidUtilities.dp(2));
                            ponyAirborne = true;
                        } else if (p.hasWings && pickRoll < 68) {
                            // Free aerial glide across the chat sky!
                            ponyRoamTargetX = safeLeft + rng.nextFloat() * (safeRight - safeLeft);
                            float skyTop = topClip + AndroidUtilities.dp(92);
                            float skyBot = Math.max(skyTop + AndroidUtilities.dp(40), composerTopY - AndroidUtilities.dp(86));
                            ponyRoamTargetY = skyTop + rng.nextFloat() * (skyBot - skyTop);
                            ponyAirborne = true;
                        } else if (!p.hasWings && pickRoll < 30 && visBubbleCount > 0) {
                            // Earth/unicorn pony hops up onto the lowest visible message bubble!
                            int lowIdx = 0;
                            float bestY = -1f;
                            for (int bi = 0; bi < visBubbleCount; bi++) {
                                if (visTop[bi] > bestY && visTop[bi] < composerTopY - AndroidUtilities.dp(24)) {
                                    bestY = visTop[bi];
                                    lowIdx = bi;
                                }
                            }
                            if (bestY > topClip + AndroidUtilities.dp(72)) {
                                ponyRoamTargetX = Utilities.clamp((visLeft[lowIdx] + visRight[lowIdx]) * 0.5f, safeRight, safeLeft);
                                ponyRoamTargetY = bestY + AndroidUtilities.dp(2);
                                ponyHopVel = -AndroidUtilities.dp(170);
                                ponyAirborne = false;
                            } else {
                                ponyRoamTargetX = safeLeft + rng.nextFloat() * (safeRight - safeLeft);
                                ponyRoamTargetY = -1f;
                                ponyAirborne = false;
                            }
                        } else {
                            // Active cartoon trot across the full width of the composer bar!
                            ponyRoamTargetX = safeLeft + rng.nextFloat() * (safeRight - safeLeft);
                            ponyRoamTargetY = -1f;
                            ponyAirborne = false;
                        }
                    }
                } else {
                    ponyRoamTargetX = ponyAnchorX;
                    ponyRoamTargetY = ponyAnchorY;
                    ponyAirborne = false;
                }
                float destX = ponyRoamTargetX >= 0f ? ponyRoamTargetX : ponyAnchorX;
                float destY = ponyRoamTargetY >= 0f
                        ? Math.min(composerTopY, Math.max(topClip + AndroidUtilities.dp(74), ponyRoamTargetY))
                        : (composerTopY - sampleComposerSnowHeightPx(ponyX) * 0.65f + AndroidUtilities.dp(2));
                float dx = destX - ponyX;
                float dy = destY - ponyY;
                float dist = (float) Math.hypot(dx, dy);
                if (dist > AndroidUtilities.dp(4)) {
                    if (Math.abs(dx) > AndroidUtilities.dp(2)) {
                        ponyFacing = dx > 0f ? 1f : -1f;
                    }
                    float spd = (ponyAirborne ? AndroidUtilities.dp(88) : AndroidUtilities.dp(58)) * dt;
                    float ratio = Math.min(1f, spd / Math.max(1f, dist));
                    ponyX += dx * ratio;
                    ponyY += dy * ratio;
                    ponyWalkAmt = Math.min(1f, ponyWalkAmt + dt * 5f);
                    ponyWalkPhase += dt * (ponyAirborne ? 9.0f : 8.5f);
                } else {
                    ponyWalkAmt = Math.max(0f, ponyWalkAmt - dt * 4f);
                    if (ponyAirborne && Math.abs(ponyY - composerTopY) < AndroidUtilities.dp(18)) {
                        ponyAirborne = false;
                    }
                }
            }
        } else {
            ponyPlowingActive = false;
            ponyWalkPhase += dt * 11f;
            ponyWalkAmt = 1f;
        }

        if (Math.abs(ponyHopY) > 0.2f || Math.abs(ponyHopVel) > 0.2f) {
            ponyHopY += ponyHopVel * dt;
            ponyHopVel += AndroidUtilities.dp(560) * dt;
            if (ponyHopY > 0f) { ponyHopY = 0f; ponyHopVel = 0f; }
        }

        ponyWingDeg = p.hasWings
                ? (float) Math.sin(clockSec * ((ponyWalkAmt > 0.2f || rainbowGustLife > 0f) ? 11.5f : 3.4f)) * ((ponyWalkAmt > 0.2f || rainbowGustLife > 0f) ? 30f : 12f)
                : 0f;
        ponyHeadPitch = (float) Math.sin(clockSec * 0.88f) * 4.5f;

        // Emit rainbow flight trail behind Gokkusagi Ruzgari during flight or wing-gust
        if (p.id == PonyCompanionData.PONY_RAINBOW && (ponyWalkAmt > 0.25f || rainbowGustLife > 0f || activeDrag == DRAG_PONY)) {
            rainbowEmitTimer -= dt;
            if (rainbowEmitTimer <= 0f) {
                rainbowEmitTimer = 0.045f;
                pushRainbowTrailPoint(ponyX - ponyFacing * AndroidUtilities.dp(18), ponyY + ponyHopY - AndroidUtilities.dp(22));
            }
        }
        // Emit subtle snow hoof-prints behind Gunes Hasadi when trotting across snow
        if (p.id == PonyCompanionData.PONY_APPLEJACK && ponyWalkAmt > 0.35f && Math.abs(ponyY - composerTopY) < AndroidUtilities.dp(30)) {
            hoofEmitTimer -= dt;
            if (hoofEmitTimer <= 0f && sampleComposerSnowHeightPx(ponyX) > AndroidUtilities.dpf2(2.0f)) {
                hoofEmitTimer = 0.24f;
                pushHoofPrint(ponyX, ponyY + AndroidUtilities.dp(2));
            }
        }

        ponyNextBlink -= dt;
        if (ponyNextBlink <= 0f) { ponyBlink = 1f; ponyNextBlink = 2.9f + rng.nextFloat() * 4.2f; }
        if (ponyBlink > 0f) ponyBlink = Math.max(0f, ponyBlink - dt * 7.2f);

        // Gentle ambient pastel party specks for Nese Balonu
        if (p.id == PonyCompanionData.PONY_PINKIE && activeDrag != DRAG_PONY) {
            pinkieAmbientTimer -= dt;
            if (pinkieAmbientTimer <= 0f) {
                pinkieAmbientTimer = 7.2f + rng.nextFloat() * 4.5f;
                int[] cols = {Color.rgb(252, 118, 182), Color.rgb(252, 206, 54), Color.rgb(86, 198, 246)};
                spawnParticle(ponyX, ponyY + ponyHopY - AndroidUtilities.dp(34), 4, 0.42f, cols[rng.nextInt(cols.length)]);
            }
        }

        // Occasional spontaneous friendly AI speech bubble + mutual glance with Snowman
        mutualGreetCooldown = Math.max(0f, mutualGreetCooldown - dt);
        if (mutualGreetCooldown <= 0f && isSnowmanEnabled() && snowmanPresent && !snowmanFlung
                && activeDrag == DRAG_NONE && !ponyPlowingActive
                && Math.hypot(ponyX - snowmanX, ponyY - snowmanY) < AndroidUtilities.dp(88)) {
            mutualGreetCooldown = 34.0f;
            ponyFacing = snowmanX >= ponyX ? 1f : -1f;
            float sDir = ponyX < snowmanX ? -0.5f : 0.5f;
            snowState = STATE_WATCH_PONY;
            snowStateTimer = 3.0f;
            tBodyYaw = sDir * 0.5f;
            tHeadYaw = sDir;
            hopVel = -AndroidUtilities.dp(90);
            ponyHopVel = -AndroidUtilities.dp(95);
            spawnParticle((ponyX + snowmanX) * 0.5f, Math.min(ponyY, snowmanY) - AndroidUtilities.dp(32), 8, 0.5f, p.emblemColor);
        }

        ponyNextSpeechSec -= dt;
        if (ponyNextSpeechSec <= 0f && ponySpeechLife <= 0f) {
            ponyNextSpeechSec = 24f + rng.nextFloat() * 20f;
            String ctxKey = musicPlayingNow ? "music"
                    : (effSeason == SeasonWeatherEngine.SEASON_SAKURA ? "sakura"
                    : (effSeason == SeasonWeatherEngine.SEASON_AUTUMN ? "autumn"
                    : (effSeason == SeasonWeatherEngine.SEASON_NIGHT_RAIN ? "rain"
                    : (effSeason == SeasonWeatherEngine.SEASON_STAR_SHOWER ? "stars"
                    : (ponySnowHead > 0.25f ? "snow" : "time")))));
            sayAsPony(PonyCompanionData.pickContextualLine(p, ctxKey), 3.8f);
        }
    }

    /** Independent roaming, flight, perching & 2-turn banter for Secondary Pony (Dual Mode == 4). */
    private void updateSecondaryPonyCompanion(float dt, int w, int h, float topClip) {
        if (secPonyX == 0f && secPonyY == 0f) {
            secPonyX = secPonyAnchorX > 0f ? secPonyAnchorX : Math.max(AndroidUtilities.dp(80), w - AndroidUtilities.dp(90));
            secPonyY = secPonyAnchorY > 0f ? secPonyAnchorY : composerTopY;
        }
        secPonyMagicGlow = Math.max(0.28f, secPonyMagicGlow - dt * 0.45f);
        if (secPonySpeechLife > 0f) secPonySpeechLife = Math.max(0f, secPonySpeechLife - dt);
        if (pendingSecReplyText != null) {
            pendingSecReplyDelay -= dt;
            if (pendingSecReplyDelay <= 0f) {
                sayAsSecondaryPony(pendingSecReplyText, 3.6f);
                pendingSecReplyText = null;
                secPonyHopVel = -AndroidUtilities.dp(110);
            }
        }

        int secId = Settings.getSecondaryPonyId();
        PonyCompanionData.PonyProfile secP = PonyCompanionData.getProfile(secId);

        if (activeDrag != DRAG_SEC_PONY) {
            if (customSecPonyNormX < 0f) {
                secPonyWanderTimer -= dt;
                if (secPonyWanderTimer <= 0f || secPonyRoamX < 0f) {
                    secPonyWanderTimer = 3.6f + rng.nextFloat() * 4.4f;
                    float safeLeft = AndroidUtilities.dp(48);
                    float safeRight = Math.max(safeLeft + AndroidUtilities.dp(40), w - AndroidUtilities.dp(54));
                    int roll = rng.nextInt(100);
                    if (secP.hasWings && roll < 44 && visBubbleCount > 0) {
                        int b = rng.nextInt(visBubbleCount);
                        secPonyRoamX = Utilities.clamp((visLeft[b] + visRight[b]) * 0.5f, safeRight, safeLeft);
                        secPonyRoamY = Math.max(topClip + AndroidUtilities.dp(76), visTop[b] + AndroidUtilities.dp(2));
                        secPonyAirborne = true;
                    } else if (secP.hasWings && roll < 64) {
                        secPonyRoamX = safeLeft + rng.nextFloat() * (safeRight - safeLeft);
                        float skyTop = topClip + AndroidUtilities.dp(96);
                        float skyBot = Math.max(skyTop + AndroidUtilities.dp(40), composerTopY - AndroidUtilities.dp(86));
                        secPonyRoamY = skyTop + rng.nextFloat() * (skyBot - skyTop);
                        secPonyAirborne = true;
                    } else {
                        secPonyRoamX = safeLeft + rng.nextFloat() * (safeRight - safeLeft);
                        secPonyRoamY = -1f;
                        secPonyAirborne = false;
                    }
                }
            } else {
                secPonyRoamX = secPonyAnchorX;
                secPonyRoamY = secPonyAnchorY;
                secPonyAirborne = false;
            }
            float destX = secPonyRoamX >= 0f ? secPonyRoamX : secPonyAnchorX;
            float destY = secPonyRoamY >= 0f
                    ? Math.min(composerTopY, Math.max(topClip + AndroidUtilities.dp(74), secPonyRoamY))
                    : (composerTopY - sampleComposerSnowHeightPx(secPonyX) * 0.65f + AndroidUtilities.dp(2));
            float dx = destX - secPonyX;
            float dy = destY - secPonyY;
            float dist = (float) Math.hypot(dx, dy);
            if (dist > AndroidUtilities.dp(4)) {
                if (Math.abs(dx) > AndroidUtilities.dp(2)) secPonyFacing = dx > 0f ? 1f : -1f;
                float spd = (secPonyAirborne ? AndroidUtilities.dp(82) : AndroidUtilities.dp(54)) * dt;
                float ratio = Math.min(1f, spd / Math.max(1f, dist));
                secPonyX += dx * ratio;
                secPonyY += dy * ratio;
                secPonyWalkAmt = Math.min(1f, secPonyWalkAmt + dt * 5f);
                secPonyWalkPhase += dt * (secPonyAirborne ? 8.8f : 8.2f);
            } else {
                secPonyWalkAmt = Math.max(0f, secPonyWalkAmt - dt * 4f);
                if (secPonyAirborne && Math.abs(secPonyY - composerTopY) < AndroidUtilities.dp(18)) {
                    secPonyAirborne = false;
                }
            }
        } else {
            secPonyWalkPhase += dt * 11f;
            secPonyWalkAmt = 1f;
        }

        if (Math.abs(secPonyHopY) > 0.2f || Math.abs(secPonyHopVel) > 0.2f) {
            secPonyHopY += secPonyHopVel * dt;
            secPonyHopVel += AndroidUtilities.dp(560) * dt;
            if (secPonyHopY > 0f) { secPonyHopY = 0f; secPonyHopVel = 0f; }
        }
        secPonyWingDeg = secP.hasWings
                ? (float) Math.sin((clockSec + 0.9f) * (secPonyWalkAmt > 0.2f ? 11.2f : 3.4f)) * (secPonyWalkAmt > 0.2f ? 28f : 12f)
                : 0f;
        secPonyNextBlink -= dt;
        if (secPonyNextBlink <= 0f) { secPonyBlink = 1f; secPonyNextBlink = 3.1f + rng.nextFloat() * 4.0f; }
        if (secPonyBlink > 0f) secPonyBlink = Math.max(0f, secPonyBlink - dt * 7.2f);

        // Synchronized 2-pony greeting & authentic 2-turn banter when they meet!
        dualBanterCooldown = Math.max(0f, dualBanterCooldown - dt);
        if (dualBanterCooldown <= 0f && activeDrag == DRAG_NONE && !ponyPlowingActive
                && Math.hypot(ponyX - secPonyX, ponyY - secPonyY) < AndroidUtilities.dp(96)) {
            dualBanterCooldown = 28.0f + rng.nextFloat() * 12.0f;
            ponyFacing = secPonyX >= ponyX ? 1f : -1f;
            secPonyFacing = -ponyFacing;
            ponyHopVel = -AndroidUtilities.dp(115);
            secPonyHopVel = -AndroidUtilities.dp(115);
            triggerAutoMood(CompanionWardrobe.MOOD_GRATEFUL, 3.8f);
            spawnParticle((ponyX + secPonyX) * 0.5f, Math.min(ponyY, secPonyY) - AndroidUtilities.dp(34), 10, 0.58f, secP.emblemColor);
            String[] lines = PonyCompanionData.pickDualPonyDialogue(Settings.getActivePonyId(), secId);
            sayAsPony(lines[0], 3.2f, false);
            pendingSecReplyText = lines[1];
            pendingSecReplyDelay = 1.65f;
        }
    }

    private void drawMessageBubbleSnowCaps(Canvas canvas, int viewW, float topClip, int effSeason) {
        if (visBubbleCount == 0 || bubbleSnowMap.isEmpty()) return;
        boolean isDark = Theme.isCurrentThemeDark();
        int pileCol = SeasonWeatherEngine.getPileBaseColor(effSeason, isDark);
        int shadeCol = SeasonWeatherEngine.getPileShadowColor(effSeason, isDark);
        int baseSnow = ColorUtils.blendARGB(pileCol, Theme.getColor(Theme.key_windowBackgroundWhite), 0.05f);
        int frostShadow = ColorUtils.blendARGB(shadeCol, Theme.getColor(Theme.key_windowBackgroundWhiteBlueText), 0.16f);

        int save = canvas.save();
        canvas.clipRect(0, topClip, viewW, composerTopY);
        for (int i = 0; i < visBubbleCount; i++) {
            Float depthObj = bubbleSnowMap.get(visMsgId[i]);
            if (depthObj == null || depthObj.floatValue() <= 0.015f) continue;
            float depth = depthObj.floatValue();
            float thickness = AndroidUtilities.dpf2(1.4f + 13.0f * depth);
            int alpha = (int) (242 * Utilities.clamp(depth * 2.2f, 1f, 0f));

            buildBubbleSnowPath(driftPath, visLeft[i], visRight[i], visTop[i], thickness, visMsgId[i]);
            snowShadowPaint.setColor(ColorUtils.setAlphaComponent(frostShadow, (int) (alpha * 0.5f)));
            canvas.save();
            canvas.translate(0, AndroidUtilities.dpf2(1.4f));
            canvas.drawPath(driftPath, snowShadowPaint);
            canvas.restore();

            snowFillPaint.setColor(ColorUtils.setAlphaComponent(baseSnow, alpha));
            canvas.drawPath(driftPath, snowFillPaint);
        }
        canvas.restoreToCount(save);
    }

    private void buildBubbleSnowPath(Path out, float left, float right, float topRimY, float thickness, int seed) {
        out.reset();
        float span = right - left;
        int humps = Math.max(2, Math.min(6, (int) (span / AndroidUtilities.dp(46))));
        float step = span / humps;
        float baseEdgeY = topRimY + AndroidUtilities.dpf2(1.6f);
        out.moveTo(left, baseEdgeY);
        for (int h = 0; h < humps; h++) {
            float x0 = left + h * step;
            float x1 = x0 + step;
            float wave = 0.68f + 0.38f * (float) Math.sin((seed * 1.37f) + h * 2.25f);
            out.quadTo((x0 + x1) * 0.5f, topRimY - thickness * wave, x1, topRimY - thickness * 0.24f);
        }
        out.quadTo(right + AndroidUtilities.dpf2(1.5f), baseEdgeY, right - AndroidUtilities.dpf2(2f), baseEdgeY);
        out.lineTo(left, baseEdgeY);
        out.close();
    }

    private void drawComposerSnowbank(Canvas canvas, int effSeason) {
        float maxBin = 0f;
        for (int i = 0; i < COMPOSER_BINS; i++) if (composerBins[i] > maxBin) maxBin = composerBins[i];
        if (maxBin <= 0.01f) return;

        float span = Math.max(1f, composerRightX - composerLeftX);
        float step = span / (COMPOSER_BINS - 1);
        float maxSnowPx = AndroidUtilities.dpf2(25.0f);
        float baseLineY = composerTopY + AndroidUtilities.dpf2(3.0f);

        driftPath.reset();
        highlightPath.reset();
        float yStart = composerTopY - composerBins[0] * maxSnowPx;
        driftPath.moveTo(composerLeftX, baseLineY);
        driftPath.lineTo(composerLeftX, yStart);
        highlightPath.moveTo(composerLeftX, yStart);

        for (int i = 0; i < COMPOSER_BINS - 1; i++) {
            float x0 = composerLeftX + i * step;
            float y0 = composerTopY - composerBins[i] * maxSnowPx;
            float x1 = composerLeftX + (i + 1) * step;
            float y1 = composerTopY - composerBins[i + 1] * maxSnowPx;
            driftPath.quadTo(x0, y0, (x0 + x1) * 0.5f, (y0 + y1) * 0.5f);
            highlightPath.quadTo(x0, y0, (x0 + x1) * 0.5f, (y0 + y1) * 0.5f);
        }
        float yEnd = composerTopY - composerBins[COMPOSER_BINS - 1] * maxSnowPx;
        driftPath.lineTo(composerRightX, yEnd);
        driftPath.lineTo(composerRightX, baseLineY);
        driftPath.close();
        highlightPath.lineTo(composerRightX, yEnd);

        boolean isDark = Theme.isCurrentThemeDark();
        int pileCol = SeasonWeatherEngine.getPileBaseColor(effSeason, isDark);
        int shadeCol = SeasonWeatherEngine.getPileShadowColor(effSeason, isDark);
        int crestCol = ColorUtils.blendARGB(pileCol, Color.WHITE, 0.55f);

        int alpha = (int) (244 * Utilities.clamp(maxBin * 3.0f, 1f, 0f));
        snowShadowPaint.setColor(ColorUtils.setAlphaComponent(shadeCol, (int) (alpha * 0.65f)));
        canvas.save();
        canvas.translate(0, AndroidUtilities.dpf2(2.0f));
        canvas.drawPath(driftPath, snowShadowPaint);
        canvas.restore();

        snowFillPaint.setColor(ColorUtils.setAlphaComponent(pileCol, alpha));
        canvas.drawPath(driftPath, snowFillPaint);

        snowHighlightPaint.setColor(ColorUtils.setAlphaComponent(crestCol, alpha));
        snowHighlightPaint.setStrokeWidth(AndroidUtilities.dpf2(1.4f));
        canvas.drawPath(highlightPath, snowHighlightPaint);

        // Delicate 4-point diamond glints twinkling along tall snowbank crests
        drawSnowbankTwinkles(canvas, span, step, maxSnowPx);
    }

    private void drawSnowbankTwinkles(Canvas canvas, float span, float step, float maxSnowPx) {
        if (maxSnowPx <= 1f || span <= 10f) return;
        for (int b = 3; b < COMPOSER_BINS - 3; b += 7) {
            if (composerBins[b] < 0.26f) continue;
            float shimmer = (float) Math.sin(clockSec * 2.8f + b * 1.9f);
            if (shimmer < 0.55f) continue;
            float frac = (shimmer - 0.55f) / 0.45f;
            float sx = composerLeftX + b * step;
            float sy = composerTopY - composerBins[b] * maxSnowPx + AndroidUtilities.dpf2(2.2f);
            float r = AndroidUtilities.dpf2(1.8f + 2.4f * frac);
            snowHighlightPaint.setColor(ColorUtils.setAlphaComponent(Color.WHITE, (int) (235 * frac)));
            snowHighlightPaint.setStrokeWidth(AndroidUtilities.dpf2(1.0f));
            canvas.drawLine(sx - r, sy, sx + r, sy, snowHighlightPaint);
            canvas.drawLine(sx, sy - r, sx, sy + r, snowHighlightPaint);
        }
    }

    private void drawForegroundSnowfall(Canvas canvas, float dt, int w, int h, float topClip) {
        int perf = Settings.getScenePerfProfile();
        float perfMult = perf == 0 ? 0.55f : (perf == 2 ? 1.0f : 0.80f);
        float opacityMult = Settings.getSceneOpacityFactor();
        int activeCount = Math.max(12, Math.min(MAX_FG_FLAKES, Math.round((BASE_FG_FLAKES + (MAX_FG_FLAKES - BASE_FG_FLAKES) * (densityBoost / 0.90f)) * perfMult)));
        int flakeTint = ColorUtils.blendARGB(Color.WHITE, Theme.getColor(Theme.key_windowBackgroundWhiteBlueText), Theme.isCurrentThemeDark() ? 0.06f : 0.22f);

        int save = canvas.save();
        canvas.clipRect(0, topClip, w, h);
        float lat = windX * AndroidUtilities.dpf2(8.8f);
        for (int i = 0; i < activeCount; i++) {
            float prevY = flakeY[i];
            float d = flakeDepth[i] > 0.1f ? flakeDepth[i] : 1.0f;
            flakePhase[i] += dt * (1.4f + (i % 4) * 0.32f);
            flakeX[i] += ((float) Math.sin(flakePhase[i]) * AndroidUtilities.dpf2(9.5f * d) + lat * d) * dt;
            flakeY[i] += flakeSpeed[i] * speedFactor * dt;

            if (flakeX[i] < -AndroidUtilities.dp(12)) flakeX[i] += w + AndroidUtilities.dp(24);
            else if (flakeX[i] > w + AndroidUtilities.dp(12)) flakeX[i] -= w + AndroidUtilities.dp(24);

            boolean landed = false;
            if (visBubbleCount > 0 && flakeY[i] > topClip + AndroidUtilities.dp(6)) {
                for (int b = 0; b < visBubbleCount; b++) {
                    if (prevY <= visTop[b] && flakeY[i] >= visTop[b] && flakeX[i] >= visLeft[b] && flakeX[i] <= visRight[b]) {
                        if ((i + b) % 4 == 0) { depositBubbleSnow(visMsgId[b], 0.022f); landed = true; break; }
                    }
                }
            }
            if (!landed && isSnowmanEnabled() && snowmanPresent && !snowmanFlung) {
                float hatY = snowmanY + hopY - AndroidUtilities.dp(72);
                float shY = snowmanY + hopY - AndroidUtilities.dp(42);
                if (Math.abs(flakeX[i] - snowmanX) < AndroidUtilities.dp(15) && prevY <= hatY + AndroidUtilities.dp(4) && flakeY[i] >= hatY - AndroidUtilities.dp(2)) {
                    snowmanHatSnow = Math.min(1f, snowmanHatSnow + 0.055f); landed = true;
                } else if (Math.abs(flakeX[i] - snowmanX) < AndroidUtilities.dp(22) && prevY <= shY + AndroidUtilities.dp(4) && flakeY[i] >= shY - AndroidUtilities.dp(2)) {
                    snowmanShoulderSnow = Math.min(1f, snowmanShoulderSnow + 0.045f); landed = true;
                }
            }
            if (!landed && isPonyEnabled() && ponyX > 0f) {
                float py = ponyY + ponyHopY - AndroidUtilities.dp(50);
                if (Math.abs(flakeX[i] - ponyX) < AndroidUtilities.dp(20) && prevY <= py + AndroidUtilities.dp(4) && flakeY[i] >= py - AndroidUtilities.dp(2)) {
                    ponySnowHead = Math.min(1f, ponySnowHead + 0.05f); landed = true;
                }
            }
            if (!landed && flakeX[i] >= composerLeftX && flakeX[i] <= composerRightX) {
                float surfaceY = composerTopY - sampleComposerSnowHeightPx(flakeX[i]);
                if (prevY <= surfaceY + AndroidUtilities.dp(4) && flakeY[i] >= surfaceY) {
                    depositComposerSnowAt(flakeX[i], 0.0052f * (1f + densityBoost * 0.45f));
                    landed = true;
                }
            }
            if (landed || flakeY[i] > h + AndroidUtilities.dp(12)) {
                resetFlake(i, w, h, topClip, false);
                continue;
            }
            // Soft top & bottom edge fade so snowflakes never pop sharply into view
            float topFade = Utilities.clamp((flakeY[i] - topClip) / AndroidUtilities.dpf2(28f), 1.0f, 0.0f);
            float botFade = Utilities.clamp((h - flakeY[i]) / AndroidUtilities.dpf2(28f), 1.0f, 0.0f);
            int a = (int) (255 * flakeAlpha[i] * topFade * botFade * opacityMult);
            if (a <= 4) continue;
            if (flakeCrystal[i]) {
                flakeLinePaint.setColor(ColorUtils.setAlphaComponent(flakeTint, a));
                flakeLinePaint.setStrokeWidth(AndroidUtilities.dpf2(1.2f));
                for (int b = 0; b < 3; b++) {
                    double ang = flakePhase[i] * 0.38f + b * (Math.PI / 3.0);
                    float dx = (float) Math.cos(ang) * flakeSize[i];
                    float dy = (float) Math.sin(ang) * flakeSize[i];
                    canvas.drawLine(flakeX[i] - dx, flakeY[i] - dy, flakeX[i] + dx, flakeY[i] + dy, flakeLinePaint);
                }
            } else {
                snowFillPaint.setColor(ColorUtils.setAlphaComponent(flakeTint, a));
                canvas.drawCircle(flakeX[i], flakeY[i], flakeSize[i], snowFillPaint);
            }
        }
        canvas.restoreToCount(save);
    }

    private void drawShovelTrail(Canvas canvas, float dt) {
        for (int i = 0; i < MAX_TRAIL_POINTS; i++) {
            if (trailLife[i] <= 0.01f) continue;
            trailLife[i] -= dt;
            if (trailLife[i] <= 0f) continue;
            float frac = trailLife[i] / 0.34f;
            trailPaint.setColor(ColorUtils.setAlphaComponent(Color.WHITE, (int) (185 * frac)));
            trailPaint.setStrokeWidth(AndroidUtilities.dpf2(14f * frac));
            canvas.drawCircle(trailX[i], trailY[i], AndroidUtilities.dpf2(4.5f * frac), trailPaint);
        }
    }

    private void drawLivingSnowman(Canvas canvas, float userScaleMult) {
        float scale = snowmanSpawnScale * userScaleMult;
        if (scale <= 0.02f) return;

        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        int accentLight = ColorUtils.blendARGB(accent, Color.WHITE, 0.30f);
        int accentDark = ColorUtils.blendARGB(accent, Color.BLACK, 0.30f);
        int snowBright = Color.rgb(254, 255, 255);
        int snowMid = Color.rgb(228, 240, 250);
        int snowShade = Color.rgb(174, 198, 222);
        int barkDark = Color.rgb(88, 54, 34);
        int barkLight = Color.rgb(138, 92, 60);
        int coal = Color.rgb(28, 33, 40);

        float breath = (float) Math.sin(clockSec * 1.85f) * 0.65f + (float) Math.sin(clockSec * 0.77f) * 0.35f;
        float musicBob = musicPlayingNow ? Math.abs((float) Math.sin(clockSec * 6.4f)) * (-AndroidUtilities.dpf2(3.6f)) : 0f;
        float sxScale = scale * (2.0f - squashY);
        float syScale = scale * squashY;

        float windLeanDeg = (activeDrag == DRAG_SNOWMAN || snowmanFlung) ? 0f : Utilities.clamp(windX * 0.16f, 5.5f, -5.5f);
        canvas.save();
        canvas.translate(snowmanX + windX * AndroidUtilities.dpf2(0.14f), snowmanY + hopY + musicBob);
        canvas.rotate(snowmanRotDeg + windLeanDeg);
        canvas.scale(sxScale, syScale);

        // Sleek mini handle bar
        if (!snowmanFlung) {
            tmpRect.set(-AndroidUtilities.dpf2(18f), AndroidUtilities.dpf2(2.5f), AndroidUtilities.dpf2(18f), AndroidUtilities.dpf2(7.7f));
            handlePaint.setColor(ColorUtils.setAlphaComponent(accent, activeDrag == DRAG_SNOWMAN ? 245 : 175));
            canvas.drawRoundRect(tmpRect, AndroidUtilities.dpf2(2.6f), AndroidUtilities.dpf2(2.6f), handlePaint);
            handlePaint.setColor(ColorUtils.setAlphaComponent(Color.WHITE, 220));
            for (int d = -1; d <= 1; d++) canvas.drawCircle(d * AndroidUtilities.dpf2(5.5f), tmpRect.centerY(), AndroidUtilities.dpf2(1.1f), handlePaint);
        }

        // Shadow
        snowShadowPaint.setColor(Color.argb(64, 18, 36, 58));
        tmpRect.set(-AndroidUtilities.dpf2(20f), -AndroidUtilities.dpf2(3f), AndroidUtilities.dpf2(20f), AndroidUtilities.dpf2(3.2f));
        canvas.drawOval(tmpRect, snowShadowPaint);

        // Prefer high-craft studio-illustrated transparent WebP snowman sprite!
        Bitmap snowSprite = CompanionSprites.getSnowmanBitmap(getContext());
        if (snowSprite != null && !snowSprite.isRecycled()) {
            float sprSize = AndroidUtilities.dpf2(88f);
            float breathSx = 1.0f - breath * 0.014f;
            float breathSy = 1.0f + breath * 0.018f;
            float swayDeg = activeDrag == DRAG_SNOWMAN
                    ? (float) Math.sin(clockSec * 14f) * 8.5f
                    : (headRoll * 0.52f + (musicPlayingNow ? (float) Math.sin(clockSec * 6.4f) * 5.2f : 0f));
            float flipX = (snowState == STATE_WATCH_PONY && ponyX > snowmanX + AndroidUtilities.dp(10)) ? -1f : 1f;

            // Night lantern soft warm glow (20:00–07:00) near waving twig hand
            if (isNightHours && activeDrag != DRAG_SNOWMAN) {
                float lx = -sprSize * 0.36f * flipX;
                float ly = -sprSize * 0.52f;
                float fl = 0.88f + 0.12f * (float) Math.sin(clockSec * 9.5f);
                float gr = Math.max(2f, AndroidUtilities.dpf2(21f) * fl);
                if (cachedLanternGrad == null) {
                    cachedLanternGrad = new RadialGradient(
                            0f, 0f, 1.0f,
                            new int[]{Color.argb(128, 255, 214, 112), Color.argb(44, 255, 176, 64), Color.argb(0, 255, 160, 40)},
                            new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP
                    );
                }
                shaderMatrix.setScale(gr, gr);
                shaderMatrix.postTranslate(lx, ly);
                cachedLanternGrad.setLocalMatrix(shaderMatrix);
                bodyPaint.setShader(cachedLanternGrad);
                canvas.drawCircle(lx, ly, gr, bodyPaint);
                bodyPaint.setShader(null);
            }

            canvas.save();
            canvas.rotate(swayDeg);
            canvas.scale(flipX * breathSx, breathSy);
            tmpRect.set(-sprSize * 0.5f, -sprSize * 0.96f, sprSize * 0.5f, sprSize * 0.04f);
            canvas.drawBitmap(snowSprite, null, tmpRect, bitmapPaint);

            // Wearable Wardrobe Accessory on Snowman!
            int snowAcc = Settings.getCompanionAccessory();
            if (snowAcc == 0 && musicPlayingNow) snowAcc = CompanionWardrobe.ACC_HEADPHONES;
            if (snowAcc > 0) {
                ponyRenderer.getWardrobe().drawSnowmanAccessory(canvas, sprSize, snowAcc, clockSec);
            }

            // Real flake-accumulated extra snow dusting on top of hat
            if (snowmanHatSnow > 0.08f) {
                float ch = AndroidUtilities.dpf2(1.8f + 4.4f * snowmanHatSnow);
                snowFillPaint.setColor(ColorUtils.setAlphaComponent(snowBright, (int) (242 * Math.min(1f, snowmanHatSnow * 1.4f))));
                tmpRect.set(-sprSize * 0.12f, -sprSize * 0.89f - ch * 0.5f, sprSize * 0.16f, -sprSize * 0.85f + ch * 0.5f);
                canvas.drawOval(tmpRect, snowFillPaint);
            }

            // Snowball visible in waving hand during throw windup
            if (snowState == STATE_THROW_BALL && throwProg < 0.52f) {
                drawShadedSphere(canvas, sprSize * 0.34f, -sprSize * 0.42f, AndroidUtilities.dpf2(5.2f), Color.WHITE, snowMid, snowShade);
            }
            canvas.restore();
            canvas.restore();
            return;
        }

        float rBottom = AndroidUtilities.dpf2(18.5f);
        float cyBottom = -rBottom + AndroidUtilities.dpf2(2f);
        float rMid = AndroidUtilities.dpf2(14f);
        float cyMid = cyBottom - rBottom - rMid * 0.64f + breath * AndroidUtilities.dpf2(0.6f);
        float cxMid = bodyYaw * AndroidUtilities.dpf2(2.4f);
        float rHead = AndroidUtilities.dpf2(11f);
        float cyHead = cyMid - rMid - rHead * 0.64f + breath * AndroidUtilities.dpf2(1.0f);
        float cxHead = cxMid + headYaw * AndroidUtilities.dpf2(2.8f);

        // Back twig arm
        boolean leftIsBack = bodyYaw > 0.05f;
        if (leftIsBack) drawTwig(canvas, cxMid - rMid * 0.86f, cyMid - rMid * 0.22f, shL, elL, barkDark, barkLight, false, isNightHours && activeDrag != DRAG_SNOWMAN);
        else if (Math.abs(bodyYaw) > 0.05f) drawTwig(canvas, cxMid + rMid * 0.86f, cyMid - rMid * 0.22f, shR, elR, barkDark, barkLight, snowState == STATE_THROW_BALL && throwProg < 0.5f, false);

        // Bottom & middle snow spheres
        drawShadedSphere(canvas, 0f, cyBottom, rBottom, snowBright, snowMid, snowShade);
        drawShadedSphere(canvas, cxMid, cyMid, rMid, snowBright, snowMid, snowShade);

        if (snowmanShoulderSnow > 0.04f) {
            float sThick = AndroidUtilities.dpf2(1.4f + 3.8f * snowmanShoulderSnow);
            snowFillPaint.setColor(ColorUtils.setAlphaComponent(snowBright, (int) (244 * Math.min(1f, snowmanShoulderSnow * 1.4f))));
            tmpRect.set(cxMid - rMid * 0.96f, cyMid - rMid * 0.56f - sThick * 0.5f, cxMid - rMid * 0.34f, cyMid - rMid * 0.14f + sThick * 0.5f);
            canvas.drawOval(tmpRect, snowFillPaint);
            tmpRect.set(cxMid + rMid * 0.34f, cyMid - rMid * 0.56f - sThick * 0.5f, cxMid + rMid * 0.96f, cyMid - rMid * 0.14f + sThick * 0.5f);
            canvas.drawOval(tmpRect, snowFillPaint);
        }

        // Coal buttons
        float torsoShift = (float) Math.sin(bodyYaw * 0.92f) * (rMid * 0.52f);
        drawCoal(canvas, cxMid + torsoShift, cyMid - AndroidUtilities.dpf2(3f), AndroidUtilities.dpf2(1.85f), coal);
        drawCoal(canvas, cxMid + torsoShift * 0.92f, cyMid + AndroidUtilities.dpf2(3.2f), AndroidUtilities.dpf2(1.85f), coal);
        drawCoal(canvas, torsoShift * 0.68f, cyBottom - AndroidUtilities.dpf2(4f), AndroidUtilities.dpf2(1.95f), coal);

        // Front twig arm(s)
        if (!leftIsBack) drawTwig(canvas, cxMid - rMid * 0.86f, cyMid - rMid * 0.22f, shL, elL, barkDark, barkLight, false, isNightHours && activeDrag != DRAG_SNOWMAN);
        if (leftIsBack || Math.abs(bodyYaw) <= 0.05f) drawTwig(canvas, cxMid + rMid * 0.86f, cyMid - rMid * 0.22f, shR, elR, barkDark, barkLight, snowState == STATE_THROW_BALL && throwProg < 0.5f, false);

        // Scarf
        float neckY = (cyMid - rMid * 0.72f + cyHead + rHead * 0.72f) * 0.5f;
        scarfPaint.setColor(accent);
        tmpRect.set(cxMid - rMid * 0.9f, neckY - AndroidUtilities.dpf2(3.3f), cxMid + rMid * 0.9f, neckY + AndroidUtilities.dpf2(3.4f));
        canvas.drawRoundRect(tmpRect, AndroidUtilities.dpf2(3.5f), AndroidUtilities.dpf2(3.5f), scarfPaint);
        scarfPaint.setColor(accentLight);
        for (int s = -2; s <= 2; s++) {
            float sx = cxMid + s * AndroidUtilities.dpf2(4.4f);
            canvas.drawRect(sx - AndroidUtilities.dpf2(0.8f), neckY - AndroidUtilities.dpf2(3f), sx + AndroidUtilities.dpf2(0.8f), neckY + AndroidUtilities.dpf2(3.1f), scarfPaint);
        }
        // 3-segment organic S-curve scarf wave physics + crisp white pompon tip
        float wave1 = (float) Math.sin(clockSec * 3.8f) * AndroidUtilities.dpf2(2.0f) + windX * AndroidUtilities.dpf2(0.18f);
        float wave2 = (float) Math.sin(clockSec * 3.8f - 1.1f) * AndroidUtilities.dpf2(3.6f) + windX * AndroidUtilities.dpf2(0.36f);
        float wave3 = (float) Math.sin(clockSec * 3.8f - 2.1f) * AndroidUtilities.dpf2(4.4f) + windX * AndroidUtilities.dpf2(0.50f);
        float knotX = cxMid + torsoShift * 0.55f + AndroidUtilities.dpf2(4.4f);
        float tipX = knotX + wave3;
        float tipY = neckY + AndroidUtilities.dpf2(16.5f);
        scarfPath.reset();
        scarfPath.moveTo(knotX - AndroidUtilities.dpf2(2.6f), neckY + AndroidUtilities.dpf2(1.4f));
        scarfPath.cubicTo(
                knotX + AndroidUtilities.dpf2(2.6f) + wave1, neckY + AndroidUtilities.dpf2(6.5f),
                knotX + AndroidUtilities.dpf2(3.4f) + wave2, neckY + AndroidUtilities.dpf2(12.2f),
                tipX + AndroidUtilities.dpf2(2.4f), tipY
        );
        scarfPath.lineTo(tipX - AndroidUtilities.dpf2(3.0f), tipY - AndroidUtilities.dpf2(0.8f));
        scarfPath.cubicTo(
                knotX - AndroidUtilities.dpf2(1.6f) + wave2 * 0.85f, neckY + AndroidUtilities.dpf2(11.6f),
                knotX - AndroidUtilities.dpf2(2.2f) + wave1 * 0.85f, neckY + AndroidUtilities.dpf2(6.0f),
                knotX - AndroidUtilities.dpf2(2.6f), neckY + AndroidUtilities.dpf2(1.4f)
        );
        scarfPath.close();
        scarfPaint.setColor(accentDark);
        canvas.drawPath(scarfPath, scarfPaint);
        snowFillPaint.setColor(snowBright);
        canvas.drawCircle(tipX - AndroidUtilities.dpf2(0.3f), tipY + AndroidUtilities.dpf2(0.4f), AndroidUtilities.dpf2(2.0f), snowFillPaint);

        // Head
        canvas.save();
        canvas.translate(cxHead, cyHead);
        canvas.rotate(headRoll);
        drawShadedSphere(canvas, 0f, 0f, rHead, snowBright, snowMid, snowShade);

        float faceX = (float) Math.sin(headYaw * 1.05f) * (rHead * 0.50f);
        float faceY = headPitch * (rHead * 0.34f);
        float eyeSp = rHead * 0.37f * (0.72f + 0.28f * (float) Math.cos(headYaw));
        float eyeY = -rHead * 0.16f + faceY;
        float lx = faceX - eyeSp, rx = faceX + eyeSp;
        boolean watch = snowState == STATE_WATCH_USER && activeDrag != DRAG_SNOWMAN;
        float er = AndroidUtilities.dpf2(watch ? 2.25f : 1.95f);

        twigPaint.setColor(coal);
        twigPaint.setStrokeWidth(AndroidUtilities.dpf2(1.2f));
        float bl = activeDrag == DRAG_SNOWMAN ? AndroidUtilities.dpf2(1.5f) : (watch ? AndroidUtilities.dpf2(0.8f) : 0f);
        canvas.drawLine(lx - er, eyeY - er - AndroidUtilities.dpf2(1.6f) - bl, lx + er * 0.8f, eyeY - er - AndroidUtilities.dpf2(2.1f) - bl * 0.5f, twigPaint);
        canvas.drawLine(rx - er * 0.8f, eyeY - er - AndroidUtilities.dpf2(2.1f) - bl * 0.5f, rx + er, eyeY - er - AndroidUtilities.dpf2(1.6f) - bl, twigPaint);

        if (blinkVal > 0.35f) {
            twigPaint.setStrokeWidth(AndroidUtilities.dpf2(1.5f));
            canvas.drawLine(lx - er, eyeY, lx + er, eyeY, twigPaint);
            canvas.drawLine(rx - er, eyeY, rx + er, eyeY, twigPaint);
        } else {
            detailPaint.setColor(coal);
            canvas.drawCircle(lx, eyeY, er, detailPaint);
            canvas.drawCircle(rx, eyeY, er, detailPaint);
            float gx = watch ? subtlePupilTiltX * AndroidUtilities.dpf2(0.85f) : Utilities.clamp(headYaw * AndroidUtilities.dpf2(0.75f), 1.2f, -1.2f);
            float gy = watch ? -AndroidUtilities.dpf2(0.45f) : (headPitch * AndroidUtilities.dpf2(0.55f) - AndroidUtilities.dpf2(0.4f));
            detailPaint.setColor(Color.WHITE);
            canvas.drawCircle(lx + gx, eyeY + gy, AndroidUtilities.dpf2(0.82f), detailPaint);
            canvas.drawCircle(rx + gx, eyeY + gy, AndroidUtilities.dpf2(0.82f), detailPaint);
        }

        // Cheeks & smile
        detailPaint.setColor(Color.argb(watch ? 82 : 46, 245, 114, 126));
        canvas.drawCircle(lx - AndroidUtilities.dpf2(2f), eyeY + AndroidUtilities.dpf2(3.2f), AndroidUtilities.dpf2(2.1f), detailPaint);
        canvas.drawCircle(rx + AndroidUtilities.dpf2(2f), eyeY + AndroidUtilities.dpf2(3.2f), AndroidUtilities.dpf2(2.1f), detailPaint);
        detailPaint.setColor(coal);
        float smY = eyeY + AndroidUtilities.dpf2(5.6f);
        if (activeDrag == DRAG_SNOWMAN || snowmanFlung) {
            twigPaint.setStrokeWidth(AndroidUtilities.dpf2(1.4f));
            canvas.drawCircle(faceX, smY, AndroidUtilities.dpf2(2.1f), twigPaint);
        } else {
            for (int s = -2; s <= 2; s++) {
                float px = faceX + s * AndroidUtilities.dpf2(1.75f) * (0.78f + 0.22f * (float) Math.cos(headYaw));
                canvas.drawCircle(px, smY + (4 - s * s) * AndroidUtilities.dpf2(0.22f), AndroidUtilities.dpf2(0.75f), detailPaint);
            }
        }

        // Carrot nose
        float nbY = eyeY + AndroidUtilities.dpf2(2.5f);
        if (Math.abs(headYaw) < 0.16f) {
            detailPaint.setColor(Color.rgb(228, 96, 24));
            canvas.drawCircle(faceX, nbY + AndroidUtilities.dpf2(0.4f), AndroidUtilities.dpf2(2.5f), detailPaint);
            detailPaint.setColor(Color.rgb(255, 158, 56));
            canvas.drawCircle(faceX + subtlePupilTiltX * AndroidUtilities.dpf2(0.5f), nbY, AndroidUtilities.dpf2(1.35f), detailPaint);
        } else {
            float nox = faceX + (float) Math.sin(headYaw * 1.15f) * AndroidUtilities.dpf2(9.2f);
            float noy = nbY + AndroidUtilities.dpf2(0.8f) + headPitch * AndroidUtilities.dpf2(2.6f);
            carrotPath.reset();
            carrotPath.moveTo(faceX, nbY - AndroidUtilities.dpf2(1.9f));
            carrotPath.lineTo(nox, noy);
            carrotPath.lineTo(faceX, nbY + AndroidUtilities.dpf2(1.9f));
            carrotPath.close();
            detailPaint.setColor(Color.rgb(228, 96, 24));
            canvas.drawPath(carrotPath, detailPaint);
        }

        // Music headphones
        if (musicPlayingNow) {
            twigPaint.setColor(accent);
            twigPaint.setStrokeWidth(AndroidUtilities.dpf2(2.4f));
            tmpRect.set(-rHead * 1.08f, -rHead * 1.08f, rHead * 1.08f, rHead * 0.92f);
            canvas.drawArc(tmpRect, -172f, 164f, false, twigPaint);
            scarfPaint.setColor(accent);
            canvas.drawCircle(-rHead * 1.04f, -rHead * 0.06f, AndroidUtilities.dpf2(3.4f), scarfPaint);
            canvas.drawCircle(rHead * 1.04f, -rHead * 0.06f, AndroidUtilities.dpf2(3.4f), scarfPaint);
        }

        // Top hat + real accumulated hat snow
        float hatY = -rHead * 0.76f;
        detailPaint.setColor(coal);
        tmpRect.set(-rHead * 1.02f, hatY - AndroidUtilities.dpf2(2.2f), rHead * 1.02f, hatY + AndroidUtilities.dpf2(1.5f));
        canvas.drawRoundRect(tmpRect, AndroidUtilities.dpf2(2.4f), AndroidUtilities.dpf2(2.4f), detailPaint);
        tmpRect.set(-rHead * 0.68f, hatY - AndroidUtilities.dpf2(11.4f), rHead * 0.68f, hatY);
        canvas.drawRoundRect(tmpRect, AndroidUtilities.dpf2(2.8f), AndroidUtilities.dpf2(2.8f), detailPaint);
        scarfPaint.setColor(accent);
        tmpRect.set(-rHead * 0.68f, hatY - AndroidUtilities.dpf2(4.2f), rHead * 0.68f, hatY - AndroidUtilities.dpf2(1.4f));
        canvas.drawRect(tmpRect, scarfPaint);

        if (snowmanHatSnow > 0.03f) {
            float ch = AndroidUtilities.dpf2(1.8f + 5.8f * snowmanHatSnow);
            snowFillPaint.setColor(ColorUtils.setAlphaComponent(snowBright, (int) (248 * Math.min(1f, snowmanHatSnow * 1.6f))));
            tmpRect.set(-rHead * 0.68f, hatY - AndroidUtilities.dpf2(11.4f) - ch, rHead * 0.66f, hatY - AndroidUtilities.dpf2(9.2f));
            canvas.drawOval(tmpRect, snowFillPaint);
        }

        canvas.restore();
        canvas.restore();
    }

    private void drawCoal(Canvas canvas, float cx, float cy, float r, int coal) {
        detailPaint.setColor(coal);
        canvas.drawCircle(cx, cy, r, detailPaint);
        detailPaint.setColor(Color.argb(120, 255, 255, 255));
        canvas.drawCircle(cx - r * 0.32f, cy - r * 0.32f, r * 0.32f, detailPaint);
    }

    private void drawShadedSphere(Canvas canvas, float cx, float cy, float r, int bright, int mid, int shade) {
        if (cachedSnowSphereGrad == null || cachedSnowBright != bright || cachedSnowMid != mid || cachedSnowShade != shade) {
            cachedSnowBright = bright;
            cachedSnowMid = mid;
            cachedSnowShade = shade;
            cachedSnowSphereGrad = new RadialGradient(
                    0f, 0f, 1.0f,
                    new int[]{bright, mid, shade}, new float[]{0f, 0.64f, 1f}, Shader.TileMode.CLAMP
            );
        }
        float gr = Math.max(1f, r * 1.42f);
        shaderMatrix.setScale(gr, gr);
        shaderMatrix.postTranslate(cx - r * 0.34f, cy - r * 0.36f);
        cachedSnowSphereGrad.setLocalMatrix(shaderMatrix);
        bodyPaint.setShader(cachedSnowSphereGrad);
        canvas.drawCircle(cx, cy, r, bodyPaint);
        bodyPaint.setShader(null);
    }

    private void drawTwig(Canvas canvas, float sx, float sy, float upperDeg, float foreDeg, int barkDark, int barkLight, boolean holdingBall, boolean holdingLantern) {
        float l1 = AndroidUtilities.dpf2(12f), l2 = AndroidUtilities.dpf2(10.8f), tl = AndroidUtilities.dpf2(5.2f);
        double r1 = Math.toRadians(upperDeg), r2 = Math.toRadians(foreDeg);
        float ex = sx + (float) Math.cos(r1) * l1, ey = sy + (float) Math.sin(r1) * l1;
        float hx = ex + (float) Math.cos(r2) * l2, hy = ey + (float) Math.sin(r2) * l2;

        twigPaint.setColor(barkDark);
        twigPaint.setStrokeWidth(AndroidUtilities.dpf2(2.7f));
        canvas.drawLine(sx, sy, ex, ey, twigPaint);
        twigPaint.setStrokeWidth(AndroidUtilities.dpf2(2.15f));
        canvas.drawLine(ex, ey, hx, hy, twigPaint);

        twigPaint.setColor(barkLight);
        twigPaint.setStrokeWidth(AndroidUtilities.dpf2(1.0f));
        canvas.drawLine(sx, sy - AndroidUtilities.dpf2(0.5f), ex, ey - AndroidUtilities.dpf2(0.5f), twigPaint);

        twigPaint.setColor(barkDark);
        twigPaint.setStrokeWidth(AndroidUtilities.dpf2(1.45f));
        for (int f = -1; f <= 1; f++) {
            double fa = r2 + f * 0.48;
            canvas.drawLine(hx, hy, hx + (float) Math.cos(fa) * tl, hy + (float) Math.sin(fa) * tl, twigPaint);
        }

        if (holdingBall) {
            drawShadedSphere(canvas, hx, hy, AndroidUtilities.dpf2(4.5f), Color.WHITE, Color.rgb(228, 240, 252), Color.rgb(176, 200, 224));
        }
        if (holdingLantern) {
            float lx = hx, ly = hy + AndroidUtilities.dpf2(6.5f);
            float fl = 0.88f + 0.12f * (float) Math.sin(clockSec * 9.5f);
            float gr = Math.max(2f, AndroidUtilities.dpf2(19f) * fl);
            if (cachedLanternGrad == null) {
                cachedLanternGrad = new RadialGradient(
                        0f, 0f, 1.0f,
                        new int[]{Color.argb(125, 255, 214, 112), Color.argb(42, 255, 176, 64), Color.argb(0, 255, 160, 40)},
                        new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP
                );
            }
            shaderMatrix.setScale(gr, gr);
            shaderMatrix.postTranslate(lx, ly);
            cachedLanternGrad.setLocalMatrix(shaderMatrix);
            bodyPaint.setShader(cachedLanternGrad);
            canvas.drawCircle(lx, ly, gr, bodyPaint);
            bodyPaint.setShader(null);
            detailPaint.setColor(Color.rgb(255, 224, 128));
            tmpRect.set(lx - AndroidUtilities.dpf2(3.1f), ly - AndroidUtilities.dpf2(3.4f), lx + AndroidUtilities.dpf2(3.1f), ly + AndroidUtilities.dpf2(3.6f));
            canvas.drawRoundRect(tmpRect, AndroidUtilities.dpf2(1.6f), AndroidUtilities.dpf2(1.6f), detailPaint);
        }
    }

    private void drawSnowballAndSplats(Canvas canvas, float dt, int w) {
        for (int i = 0; i < MAX_SPLATS; i++) {
            if (splatLife[i] <= 0.01f) continue;
            splatLife[i] -= dt;
            if (splatLife[i] <= 0f) continue;
            splatY[i] += dt * AndroidUtilities.dpf2(5.2f);
            float lf = Utilities.clamp(splatLife[i] / 4.2f, 1f, 0f);
            float r = splatRadius[i] * (0.78f + 0.22f * lf);
            snowFillPaint.setColor(ColorUtils.setAlphaComponent(Color.rgb(244, 250, 255), (int) (198 * Math.min(1f, lf * 1.45f))));
            canvas.drawCircle(splatX[i], splatY[i], r * 0.72f, snowFillPaint);
            for (int d = 0; d < 7; d++) {
                double ang = splatSeed[i] * 0.7 + d * (Math.PI * 2.0 / 7.0);
                float dist = r * (0.62f + (d % 3) * 0.18f);
                canvas.drawCircle(splatX[i] + (float) Math.cos(ang) * dist, splatY[i] + (float) Math.sin(ang) * dist, r * (0.20f + (d % 2) * 0.10f), snowFillPaint);
            }
        }
        if (!ballActive) return;
        ballTime += dt;
        float t = Utilities.clamp(ballTime / Math.max(0.15f, ballDuration), 1f, 0f);
        float arc = (throwTargetMode == 0 ? 46f : 92f) * AndroidUtilities.density * (float) Math.sin(t * Math.PI);
        float bx = ballStartX + (ballTargetX - ballStartX) * t;
        float by = ballStartY + (ballTargetY - ballStartY) * t - arc;
        float br = throwTargetMode == 0 ? AndroidUtilities.dpf2(4.8f + 13.5f * t * t) : AndroidUtilities.dpf2(5.6f - t);
        drawShadedSphere(canvas, bx, by, br, Color.WHITE, Color.rgb(228, 240, 252), Color.rgb(172, 196, 222));

        if (t >= 1f) {
            if (ballDeflected) {
                ballActive = false;
                ballDeflected = false;
                spawnParticle(bx, by, 20, 0.92f, PonyCompanionData.getProfile(Settings.getActivePonyId()).emblemColor);
                spawnParticle(bx, by, 14, 0.72f, Color.WHITE);
                if (snowmanPresent && !snowmanFlung) {
                    hopVel = -AndroidUtilities.dp(135);
                    squashY = 0.76f;
                    snowmanHatSnow = Math.min(1f, snowmanHatSnow + 0.14f);
                }
                return;
            }
            ballActive = false;
            if (throwTargetMode == 0) {
                spawnParticle(bx, by, 22, 1.15f, Color.WHITE);
                addGlassSplat(bx, by);
            } else if (throwTargetMode == 1 && ballTargetMsgId != -1) {
                spawnParticle(bx, by, 20, 0.78f, Color.WHITE);
                depositBubbleSnow(ballTargetMsgId, 0.25f);
            } else if (throwTargetMode == 2 && isPonyEnabled()) {
                PonyCompanionData.PonyProfile activeP = PonyCompanionData.getProfile(Settings.getActivePonyId());
                ponyMagicGlow = 1.0f;
                if (activeP.id == PonyCompanionData.PONY_TWILIGHT || activeP.id == PonyCompanionData.PONY_RARITY) {
                    // Raise magic shield & deflect the snowball right back at the snowman!
                    ponyShieldLife = 1.15f;
                    spawnParticle(bx, by, 18, 0.85f, activeP.emblemColor);
                    if (snowmanPresent && !snowmanFlung) {
                        ballActive = true;
                        ballDeflected = true;
                        ballTime = 0f;
                        ballDuration = 0.56f;
                        ballStartX = bx;
                        ballStartY = by;
                        ballTargetX = snowmanX;
                        ballTargetY = snowmanY - AndroidUtilities.dp(46);
                    }
                    sayAsPony(activeP.id == PonyCompanionData.PONY_RARITY ? "Zarif bir büyü kalkanı!" : "Kalkan aktif! İade ediyorum.", 3.0f);
                } else if (activeP.id == PonyCompanionData.PONY_RAINBOW) {
                    // Rainbow wing-gust: pushes wind sideways & sweeps a streak of snow!
                    rainbowGustLife = 1.1f;
                    ponyHopVel = -AndroidUtilities.dp(175);
                    float gustDir = snowmanX < ponyX ? -1f : 1f;
                    gyroWindImpulse = Utilities.clamp(gyroWindImpulse + gustDir * 24f, 38f, -38f);
                    shovelSnowSegment(ponyX - gustDir * AndroidUtilities.dp(24), composerTopY - AndroidUtilities.dp(8),
                            ponyX + gustDir * AndroidUtilities.dp(62), composerTopY - AndroidUtilities.dp(8));
                    spawnCelebrationConfetti(bx, by);
                    sayAsPony("Gökkuşağı rüzgârı!", 2.8f);
                } else if (activeP.id == PonyCompanionData.PONY_PINKIE) {
                    // Confetti party burst!
                    ponyHopVel = -AndroidUtilities.dp(205);
                    spawnCelebrationConfetti(bx, by);
                    sayAsPony("Yaşasın! Parti konfetisi!", 2.9f);
                } else if (activeP.id == PonyCompanionData.PONY_APPLEJACK) {
                    // Shakes snow off & pushes a sturdy little snow mound
                    ponyHopVel = -AndroidUtilities.dp(135);
                    ponySnowHead *= 0.25f;
                    spawnParticle(bx, by, 18, 0.85f, Color.WHITE);
                    shovelSnowSegment(ponyX, composerTopY - AndroidUtilities.dp(6),
                            ponyX + ponyFacing * AndroidUtilities.dp(36), composerTopY - AndroidUtilities.dp(6));
                    sayAsPony("İyi atıştı, biraz kar küredim!", 2.8f);
                } else {
                    // Orman Melodisi gently calms the wind with soft pastel sparkles
                    ponyHopVel = -AndroidUtilities.dp(120);
                    windX *= 0.45f;
                    gyroWindImpulse *= 0.35f;
                    spawnParticle(bx, by, 16, 0.65f, activeP.emblemColor);
                    spawnParticle(bx, by, 10, 0.50f, Color.WHITE);
                    sayAsPony("Nazik olalım, rüzgârı yatıştırdım.", 3.0f);
                }
            }
        }
    }

    private void drawBurstParticles(Canvas canvas, float dt) {
        for (int i = 0; i < MAX_BURST_PARTICLES; i++) {
            if (burstLife[i] <= 0.01f) continue;
            burstLife[i] -= dt;
            if (burstLife[i] <= 0f) continue;
            burstX[i] += burstVx[i] * dt;
            burstY[i] += burstVy[i] * dt;
            burstVy[i] += AndroidUtilities.dp(275) * dt;
            snowFillPaint.setColor(ColorUtils.setAlphaComponent(burstColor[i], (int) (242 * Utilities.clamp(burstLife[i], 1f, 0f))));
            canvas.drawCircle(burstX[i], burstY[i], burstRadius[i], snowFillPaint);
        }
    }

    /** Delicate rising frosty vapor puffs from the snowman in cold weather. */
    private void drawSnowmanBreathPuffs(Canvas canvas, float dt) {
        if (isSnowmanEnabled() && snowmanPresent && !snowmanFlung && activeDrag != DRAG_SNOWMAN) {
            nextBreathPuffSec -= dt;
            if (nextBreathPuffSec <= 0f) {
                nextBreathPuffSec = 4.4f + rng.nextFloat() * 3.0f;
                for (int i = 0; i < MAX_BREATH_PUFFS; i++) {
                    if (breathLife[i] <= 0.01f) {
                        breathX[i] = snowmanX + headYaw * AndroidUtilities.dpf2(8f) + AndroidUtilities.dpf2(2f);
                        breathY[i] = snowmanY + hopY - AndroidUtilities.dpf2(51f);
                        breathSize[i] = AndroidUtilities.dpf2(3.2f);
                        breathLife[i] = 1.65f;
                        break;
                    }
                }
            }
        }
        for (int i = 0; i < MAX_BREATH_PUFFS; i++) {
            if (breathLife[i] <= 0.01f) continue;
            breathLife[i] -= dt;
            if (breathLife[i] <= 0f) continue;
            float frac = breathLife[i] / 1.65f;
            breathX[i] += (windX * AndroidUtilities.dpf2(0.8f) + AndroidUtilities.dpf2(7f)) * dt;
            breathY[i] -= AndroidUtilities.dpf2(15f) * dt;
            breathSize[i] += AndroidUtilities.dpf2(4.2f) * dt;
            snowFillPaint.setColor(ColorUtils.setAlphaComponent(Color.WHITE, (int) (92 * frac * (1f - Math.abs(frac - 0.55f)))));
            canvas.drawCircle(breathX[i], breathY[i], breathSize[i], snowFillPaint);
        }
    }
}
