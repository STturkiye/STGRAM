package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;

/**
 * Lazy, zero-reallocation static cache for TEStgram's studio-illustrated
 * Snowman and 6 Pony Companion transparent WebP sprites (512x512 HD RGBA).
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

    private static Bitmap snowmanBitmap;
    private static boolean snowmanAttempted = false;
    private static final Bitmap[] ponyBitmaps = new Bitmap[PONY_RES_IDS.length];
    private static final boolean[] ponyAttempted = new boolean[PONY_RES_IDS.length];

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
