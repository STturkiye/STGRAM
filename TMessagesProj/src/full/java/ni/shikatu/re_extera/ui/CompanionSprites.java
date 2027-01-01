package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;

/**
 * Lazy, zero-reallocation static cache for TEStgram's studio-illustrated
 * Snowman and 6 Pony Companion transparent WebP sprites (512x512 HD idle +
 * 4-frame 384x384 cartoon walk/trot/fly/jump animation cycles).
 * Safely guards against OOM and returns null if a resource is unavailable.
 */
public final class CompanionSprites {
    private static final int[] PONY_RES_IDS = {
            R.drawable.stgram_sprite_pony_0,
            R.drawable.stgram_sprite_pony_1,
            R.drawable.stgram_sprite_pony_2,
            R.drawable.stgram_sprite_pony_3,
            R.drawable.stgram_sprite_pony_4,
            R.drawable.stgram_sprite_pony_5
    };

    private static final int[][] PONY_ANIM_FRAMES = {
            {
                    R.drawable.stgram_sprite_pony_0_f0,
                    R.drawable.stgram_sprite_pony_0_f1,
                    R.drawable.stgram_sprite_pony_0_f2,
                    R.drawable.stgram_sprite_pony_0_f3
            },
            {
                    R.drawable.stgram_sprite_pony_1_f0,
                    R.drawable.stgram_sprite_pony_1_f1,
                    R.drawable.stgram_sprite_pony_1_f2,
                    R.drawable.stgram_sprite_pony_1_f3
            },
            {
                    R.drawable.stgram_sprite_pony_2_f0,
                    R.drawable.stgram_sprite_pony_2_f1,
                    R.drawable.stgram_sprite_pony_2_f2,
                    R.drawable.stgram_sprite_pony_2_f3
            },
            {
                    R.drawable.stgram_sprite_pony_3_f0,
                    R.drawable.stgram_sprite_pony_3_f1,
                    R.drawable.stgram_sprite_pony_3_f2,
                    R.drawable.stgram_sprite_pony_3_f3
            },
            null, // pony_4 uses 512px HD sprite with real-time 6x6 mesh wing/leg animation
            {
                    R.drawable.stgram_sprite_pony_5_f0,
                    R.drawable.stgram_sprite_pony_5_f1,
                    R.drawable.stgram_sprite_pony_5_f2,
                    R.drawable.stgram_sprite_pony_5_f3
            }
    };

    private static Bitmap snowmanBitmap;
    private static boolean snowmanAttempted = false;
    private static final Bitmap[] ponyBitmaps = new Bitmap[PONY_RES_IDS.length];
    private static final boolean[] ponyAttempted = new boolean[PONY_RES_IDS.length];
    private static final Bitmap[][] ponyFrameBitmaps = new Bitmap[PONY_RES_IDS.length][4];
    private static final boolean[][] ponyFrameAttempted = new boolean[PONY_RES_IDS.length][4];

    private CompanionSprites() {}

    public static Bitmap getSnowmanBitmap(Context ctx) {
        if (snowmanBitmap != null && !snowmanBitmap.isRecycled()) {
            return snowmanBitmap;
        }
        if (snowmanAttempted) {
            return null;
        }
        snowmanAttempted = true;
        snowmanBitmap = decodeSafe(ctx, R.drawable.stgram_sprite_snowman);
        return snowmanBitmap;
    }

    public static Bitmap getPonyBitmap(Context ctx, int ponyId) {
        if (ponyId < 0 || ponyId >= PONY_RES_IDS.length) {
            return null;
        }
        Bitmap cached = ponyBitmaps[ponyId];
        if (cached != null && !cached.isRecycled()) {
            return cached;
        }
        if (ponyAttempted[ponyId]) {
            return null;
        }
        ponyAttempted[ponyId] = true;
        Bitmap decoded = decodeSafe(ctx, PONY_RES_IDS[ponyId]);
        ponyBitmaps[ponyId] = decoded;
        return decoded;
    }

    public static boolean hasAnimFrames(int ponyId) {
        return ponyId >= 0 && ponyId < PONY_ANIM_FRAMES.length && PONY_ANIM_FRAMES[ponyId] != null;
    }

    public static Bitmap getPonyFrameBitmap(Context ctx, int ponyId, int frameIdx) {
        if (!hasAnimFrames(ponyId) || frameIdx < 0 || frameIdx >= 4) {
            return getPonyBitmap(ctx, ponyId);
        }
        Bitmap cached = ponyFrameBitmaps[ponyId][frameIdx];
        if (cached != null && !cached.isRecycled()) {
            return cached;
        }
        if (ponyFrameAttempted[ponyId][frameIdx]) {
            return getPonyBitmap(ctx, ponyId);
        }
        ponyFrameAttempted[ponyId][frameIdx] = true;
        Bitmap decoded = decodeSafe(ctx, PONY_ANIM_FRAMES[ponyId][frameIdx]);
        ponyFrameBitmaps[ponyId][frameIdx] = decoded;
        return decoded != null ? decoded : getPonyBitmap(ctx, ponyId);
    }

    private static Bitmap decodeSafe(Context ctx, int resId) {
        try {
            Context appCtx = ctx != null ? ctx.getApplicationContext() : ApplicationLoader.applicationContext;
            if (appCtx == null) {
                appCtx = ApplicationLoader.applicationContext;
            }
            if (appCtx == null) {
                return null;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            opts.inScaled = false;
            return BitmapFactory.decodeResource(appCtx.getResources(), resId, opts);
        } catch (Throwable ignored) {
            return null;
        }
    }
}
