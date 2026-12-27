package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.text.TextUtils;
import android.util.LongSparseArray;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import java.util.ArrayList;
import java.util.Random;
import ni.shikatu.re_extera.Main;
import ni.shikatu.re_extera.settings.Settings;
import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stars;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Stars.StarsController;

/**
 * Native TEStgram equivalent of Vvisual-editor-pro:
 *  - Per-profile local name / @username / bio / hide-real-gifts overrides
 *  - Local StarGift / NFT collection injection into StarsController.GiftsList
 *  - Local intercept of SendGiftSheet.buyStarGift() (never hits Telegram servers)
 */
public final class LocalProfileEditor {
    private static final LongSparseArray<TL_stars.StarGift> CACHED_GIFT_OBJS = new LongSparseArray<>();
    private static final Random RANDOM = new Random();
    private static int localGiftSeq = -900000;

    private LocalProfileEditor() {}

    private static JSONObject loadRoot() {
        try {
            String raw = Settings.getLocalProfilesJson();
            if (!TextUtils.isEmpty(raw)) {
                return new JSONObject(raw);
            }
        } catch (Throwable ignored) {}
        return new JSONObject();
    }

    private static void saveRoot(JSONObject root) {
        Settings.setLocalProfilesJson(root.toString());
    }

    public static JSONObject getProfileOverride(long dialogId) {
        return loadRoot().optJSONObject(String.valueOf(dialogId));
    }

    private static JSONObject ensureProfileOverride(JSONObject root, long dialogId) {
        String key = String.valueOf(dialogId);
        JSONObject o = root.optJSONObject(key);
        if (o == null) {
            o = new JSONObject();
            try { root.put(key, o); } catch (Throwable ignored) {}
        }
        return o;
    }

    public static String getOverrideName(long userId) {
        try {
            JSONObject o = getProfileOverride(userId);
            if (o != null) {
                String n = o.optString("name", "");
                if (!TextUtils.isEmpty(n)) {
                    return n;
                }
            }
            if (Settings.getLocalProfileNameEnabled() && userId == UserConfig.getInstance(UserConfig.selectedAccount).getClientUserId()) {
                String n = Settings.getLocalProfileName();
                if (!TextUtils.isEmpty(n)) {
                    return n;
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    public static String getOverrideUsername(long userId) {
        try {
            JSONObject o = getProfileOverride(userId);
            if (o != null) {
                String u = o.optString("username", "");
                if (!TextUtils.isEmpty(u)) {
                    return u.replace("@", "");
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    public static String getOverrideBio(long userId) {
        try {
            JSONObject o = getProfileOverride(userId);
            if (o != null) {
                String b = o.optString("bio", "");
                if (!TextUtils.isEmpty(b)) {
                    return b;
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    public static boolean isLocalVerified(long userId) {
        try {
            JSONObject o = getProfileOverride(userId);
            return o != null && o.optBoolean("localVerified", false);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean shouldHideRealGifts(long dialogId) {
        try {
            JSONObject o = getProfileOverride(dialogId);
            return o != null && o.optBoolean("hideGifts", false);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static void injectLocalProfileGifts(long dialogId, ArrayList<TL_stars.SavedStarGift> target, boolean[] hideRealOut) {
        if (target == null) return;
        try {
            if (hideRealOut != null && hideRealOut.length > 0) {
                hideRealOut[0] = shouldHideRealGifts(dialogId);
            }
            if (shouldHideRealGifts(dialogId)) {
                target.clear();
            }
            JSONObject o = getProfileOverride(dialogId);
            if (o == null) return;
            JSONArray arr = o.optJSONArray("gifts");
            if (arr == null || arr.length() == 0) return;

            for (int i = arr.length() - 1; i >= 0; i--) {
                JSONObject g = arr.optJSONObject(i);
                if (g == null) continue;
                long savedId = g.optLong("savedId", 0L);
                if (savedId != 0) {
                    boolean dup = false;
                    for (TL_stars.SavedStarGift ex : target) {
                        if (ex != null && ex.saved_id == savedId) {
                            dup = true;
                            break;
                        }
                    }
                    if (dup) continue;
                }
                TL_stars.TL_savedStarGift sg = new TL_stars.TL_savedStarGift();
                sg.saved_id = savedId != 0 ? savedId : (System.currentTimeMillis() + i);
                sg.date = g.optInt("date", ConnectionsManager.getInstance(UserConfig.selectedAccount).getCurrentTime());
                sg.convert_stars = g.optLong("stars", 50L);
                sg.pinned_to_top = g.optBoolean("pinned", true);
                sg.name_hidden = g.optBoolean("anonymous", false);
                long fromId = g.optLong("fromId", 0L);
                if (fromId > 0) {
                    TLRPC.TL_peerUser p = new TLRPC.TL_peerUser();
                    p.user_id = fromId;
                    sg.from_id = p;
                }
                String note = g.optString("note", "");
                if (!TextUtils.isEmpty(note)) {
                    TLRPC.TL_textWithEntities tw = new TLRPC.TL_textWithEntities();
                    tw.text = note;
                    sg.message = tw;
                }
                long giftId = g.optLong("giftId", 0L);
                TL_stars.StarGift cached = CACHED_GIFT_OBJS.get(giftId);
                if (cached == null) {
                    try {
                        ArrayList<TL_stars.StarGift> catalog = StarsController.getInstance(UserConfig.selectedAccount).gifts;
                        if (catalog != null && !catalog.isEmpty()) {
                            for (TL_stars.StarGift cg : catalog) {
                                if (cg != null && cg.id == giftId) {
                                    cached = cg;
                                    break;
                                }
                            }
                            if (cached == null) {
                                cached = catalog.get(Math.abs((int) (giftId % catalog.size())));
                            }
                        }
                    } catch (Throwable ignored) {}
                }
                if (cached != null) {
                    sg.gift = cached;
                } else {
                    TL_stars.TL_starGiftUnique fake = new TL_stars.TL_starGiftUnique();
                    fake.id = giftId != 0 ? giftId : sg.saved_id;
                    fake.title = g.optString("title", "Test Hediye");
                    fake.num = g.optInt("num", Math.abs(RANDOM.nextInt(99999)) + 1);
                    fake.slug = g.optString("slug", "local-" + fake.num);
                    fake.availability_issued = fake.num;
                    fake.availability_total = 100000;
                    sg.gift = fake;
                }
                target.add(0, sg);
            }
        } catch (Throwable t) {
            Main.log("injectLocalProfileGifts error: %s", t.getMessage());
        }
    }

    public static boolean interceptSendStarGift(
            int account,
            long dialogId,
            Object starGiftObj,
            boolean anonymous,
            boolean upgrade,
            Object messageObj,
            Runnable onDone
    ) {
        if (!Settings.getLocalGiftsEnabled() || !(starGiftObj instanceof TL_stars.StarGift)) {
            return false;
        }
        try {
            TL_stars.StarGift starGift = (TL_stars.StarGift) starGiftObj;
            long price = starGift.stars + (upgrade ? starGift.upgrade_stars : 0);
            if (Settings.getLocalStarsEnabled()) {
                long next = Settings.getLocalStarsBalance() - price;
                if (next < 0) {
                    android.widget.Toast.makeText(
                            org.telegram.messenger.ApplicationLoader.applicationContext,
                            "Yetersiz yerel test yıldız bakiyesi!",
                            android.widget.Toast.LENGTH_SHORT
                    ).show();
                    return true;
                }
                Settings.setLocalStarsBalance(next);
                NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.starBalanceUpdated);
            }

            long selfId = UserConfig.getInstance(account).getClientUserId();
            long targetDid = dialogId == 0 ? selfId : dialogId;
            String note = "";
            if (messageObj instanceof TLRPC.TL_textWithEntities) {
                note = ((TLRPC.TL_textWithEntities) messageObj).text != null ? ((TLRPC.TL_textWithEntities) messageObj).text : "";
            }
            long giftId = starGift.id != 0 ? starGift.id : System.currentTimeMillis();
            CACHED_GIFT_OBJS.put(giftId, starGift);

            String title = !TextUtils.isEmpty(starGift.title) ? starGift.title : "Yıldız Hediyesi";
            addLocalGiftRecord(targetDid, giftId, title, price, selfId, note, anonymous, starGift.num);

            // Insert local service message bubble inside chat (never hits server!)
            TLRPC.TL_messageService msg = new TLRPC.TL_messageService();
            msg.id = --localGiftSeq;
            msg.out = true;
            msg.flags = 256 | 2;
            msg.date = ConnectionsManager.getInstance(account).getCurrentTime();
            msg.dialog_id = targetDid;
            msg.peer_id = MessagesController.getInstance(account).getPeer(targetDid);
            TLRPC.TL_peerUser from = new TLRPC.TL_peerUser();
            from.user_id = selfId;
            msg.from_id = from;
            TLRPC.TL_messageActionStarGift action = new TLRPC.TL_messageActionStarGift();
            action.gift = starGift;
            action.name_hidden = anonymous;
            action.saved = true;
            action.convert_stars = starGift.stars;
            if (!TextUtils.isEmpty(note)) {
                TLRPC.TL_textWithEntities tw = new TLRPC.TL_textWithEntities();
                tw.text = note;
                action.message = tw;
            }
            msg.action = action;

            ArrayList<MessageObject> list = new ArrayList<>(1);
            list.add(new MessageObject(account, msg, true, true));
            NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.didReceiveNewMessages, targetDid, list, false, 0);

            // Refresh StarsController GiftsList so Profile -> Hediyeler displays immediately!
            StarsController.GiftsList gl = StarsController.getInstance(account).getProfileGiftsList(targetDid, false);
            if (gl != null) {
                boolean[] hideOut = new boolean[1];
                injectLocalProfileGifts(targetDid, gl.gifts, hideOut);
                gl.totalCount = Math.max(gl.totalCount, gl.gifts.size());
                gl.notifyUpdate();
            }
            if (onDone != null) {
                onDone.run();
            }
            return true;
        } catch (Throwable t) {
            Main.log("interceptSendStarGift error: %s", t.getMessage());
            return false;
        }
    }

    public static void addLocalGiftRecord(long dialogId, long giftId, String title, long stars, long fromId, String note, boolean anonymous, int num) {
        try {
            JSONObject root = loadRoot();
            JSONObject o = ensureProfileOverride(root, dialogId);
            JSONArray arr = o.optJSONArray("gifts");
            if (arr == null) {
                arr = new JSONArray();
                o.put("gifts", arr);
            }
            JSONObject g = new JSONObject();
            g.put("savedId", System.currentTimeMillis());
            g.put("giftId", giftId);
            g.put("title", title);
            g.put("stars", stars);
            g.put("fromId", fromId);
            g.put("note", note != null ? note : "");
            g.put("anonymous", anonymous);
            g.put("pinned", true);
            g.put("num", num > 0 ? num : (Math.abs(RANDOM.nextInt(99999)) + 1));
            g.put("date", (int) (System.currentTimeMillis() / 1000L));
            arr.put(g);
            saveRoot(root);
        } catch (Throwable t) {
            Main.log("addLocalGiftRecord error: %s", t.getMessage());
        }
    }

    public static void showProfileEditorDialog(final BaseFragment fragment, final long userId) {
        if (fragment == null || fragment.getParentActivity() == null || userId == 0) return;
        final Context ctx = fragment.getParentActivity();
        final int account = fragment.getCurrentAccount();
        final JSONObject existing = getProfileOverride(userId);
        final String curName = existing != null ? existing.optString("name", "") : "";
        final String curUser = existing != null ? existing.optString("username", "") : "";
        final String curBio = existing != null ? existing.optString("bio", "") : "";
        final boolean curVerified = existing != null && existing.optBoolean("localVerified", false);
        final boolean curHideGifts = existing != null && existing.optBoolean("hideGifts", false);

        CharSequence[] items = {
                "Yerel Adı Değiştir" + (curName.isEmpty() ? "" : " (" + curName + ")"),
                "Yerel @Kullanıcı Adı Değiştir" + (curUser.isEmpty() ? "" : " (@" + curUser + ")"),
                "Yerel Biyografi (Hakkında) Değiştir" + (curBio.isEmpty() ? "" : " (Ayarlandı)"),
                curVerified ? "Yerel Doğrulanmış Rozetini Kaldır" : "Yerel Doğrulanmış Rozeti Ekle (Test)",
                "Yerel Test Hediyesi Ekle (Profile)",
                curHideGifts ? "Gerçek Hediyeleri Göster" : "Gerçek Hediyeleri Gizle",
                "Yerel Profil Özetini Gör",
                "Yerel Profil Değişikliklerini Sıfırla"
        };
        int[] icons = {
                org.telegram.messenger.R.drawable.msg_edit,
                org.telegram.messenger.R.drawable.msg_mention,
                org.telegram.messenger.R.drawable.msg_log,
                org.telegram.messenger.R.drawable.msg_fave,
                org.telegram.messenger.R.drawable.msg_gift_premium,
                org.telegram.messenger.R.drawable.menu_hide_gift,
                org.telegram.messenger.R.drawable.msg_info,
                org.telegram.messenger.R.drawable.msg_clear
        };

        org.telegram.ui.ActionBar.BottomSheet.Builder sheet = new org.telegram.ui.ActionBar.BottomSheet.Builder(ctx, false, fragment.getResourceProvider());
        sheet.setTitle("Yerel Profil & Hediye Editörü", true);
        sheet.setItems(items, icons, (dialog, which) -> {
            switch (which) {
                case 0:
                    showTextEdit(fragment, userId, "name", "Yerel Ad (Test)", curName);
                    break;
                case 1:
                    showTextEdit(fragment, userId, "username", "Yerel @Kullanıcı Adı (Test)", curUser);
                    break;
                case 2:
                    showTextEdit(fragment, userId, "bio", "Yerel Biyografi / Hakkında (Test)", curBio);
                    break;
                case 3: {
                    JSONObject root = loadRoot();
                    JSONObject o = ensureProfileOverride(root, userId);
                    boolean nextVer = !curVerified;
                    try {
                        TLRPC.User u = MessagesController.getInstance(account).getUser(userId);
                        if (u != null && !o.has("origVerified")) {
                            o.put("origVerified", u.verified);
                        }
                        o.put("localVerified", nextVer);
                        if (u != null) {
                            u.verified = nextVer || o.optBoolean("origVerified", false);
                        }
                    } catch (Throwable ignored) {}
                    saveRoot(root);
                    refreshProfile(account, userId);
                    showBulletin(fragment, nextVer ? "Yerel doğrulanmış rozeti etkinleştirildi." : "Yerel doğrulanmış rozeti kaldırıldı.");
                    break;
                }
                case 4:
                    showQuickAddGift(fragment, userId);
                    break;
                case 5: {
                    JSONObject root = loadRoot();
                    JSONObject o = ensureProfileOverride(root, userId);
                    try { o.put("hideGifts", !curHideGifts); } catch (Throwable ignored) {}
                    saveRoot(root);
                    refreshProfile(account, userId);
                    showBulletin(fragment, !curHideGifts ? "Gerçek hediyeler yerelde gizlendi." : "Gerçek hediyeler yeniden gösteriliyor.");
                    break;
                }
                case 6: {
                    showProfileSummary(ctx, userId, existing);
                    break;
                }
                case 7: {
                    try {
                        TLRPC.User u = MessagesController.getInstance(account).getUser(userId);
                        if (u != null && existing != null && existing.has("origVerified")) {
                            u.verified = existing.optBoolean("origVerified", false);
                        }
                    } catch (Throwable ignored) {}
                    JSONObject root = loadRoot();
                    root.remove(String.valueOf(userId));
                    saveRoot(root);
                    refreshProfile(account, userId);
                    showBulletin(fragment, "Yerel profil değişiklikleri sıfırlandı.");
                    break;
                }
            }
        });
        fragment.showDialog(sheet.create());
    }

    private static void showProfileSummary(Context ctx, long userId, JSONObject o) {
        int giftCount = 0;
        if (o != null && o.optJSONArray("gifts") != null) {
            giftCount = o.optJSONArray("gifts").length();
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Kullanıcı ID: ").append(userId).append("\n");
        sb.append("Yerel Ad: ").append(o != null && !o.optString("name", "").isEmpty() ? o.optString("name") : "(Varsayılan)").append("\n");
        sb.append("Yerel Kullanıcı Adı: ").append(o != null && !o.optString("username", "").isEmpty() ? "@" + o.optString("username") : "(Varsayılan)").append("\n");
        sb.append("Yerel Biyografi: ").append(o != null && !o.optString("bio", "").isEmpty() ? o.optString("bio") : "(Varsayılan)").append("\n");
        sb.append("Yerel Doğrulanmış Rozeti: ").append(o != null && o.optBoolean("localVerified", false) ? "Aktif" : "Kapalı").append("\n");
        sb.append("Gerçek Hediyeleri Gizle: ").append(o != null && o.optBoolean("hideGifts", false) ? "Evet" : "Hayır").append("\n");
        sb.append("Eklenen Yerel Hediye Sayısı: ").append(giftCount);
        new AlertDialog.Builder(ctx)
                .setTitle("Yerel Profil Özeti")
                .setMessage(sb.toString())
                .setPositiveButton("Tamam", null)
                .show();
    }

    private static void showTextEdit(final BaseFragment fragment, final long userId, final String field, String title, String current) {
        final Context ctx = fragment.getParentActivity();
        final EditTextBoldCursor input = new EditTextBoldCursor(ctx);
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        input.setBackground(Theme.createEditTextDrawable(ctx, false));
        input.setText(current);
        input.setSelection(current.length());

        FrameLayout wrap = new FrameLayout(ctx);
        wrap.addView(input, LayoutHelper.createFrame(-1, -2, 0, 24, 12, 24, 0));

        new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setMessage("Yalnızca bu cihazda görünür; sunucuya gönderilmez.")
                .setView(wrap)
                .setPositiveButton("Kaydet", (d, w) -> {
                    String v = input.getText().toString().trim();
                    JSONObject root = loadRoot();
                    JSONObject o = ensureProfileOverride(root, userId);
                    try { o.put(field, v); } catch (Throwable ignored) {}
                    saveRoot(root);
                    refreshProfile(fragment.getCurrentAccount(), userId);
                    showBulletin(fragment, "Yerel profil güncellendi.");
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private static void showQuickAddGift(final BaseFragment fragment, final long userId) {
        final Context ctx = fragment.getParentActivity();
        final int account = fragment.getCurrentAccount();
        final StarsController sc = StarsController.getInstance(account);
        if (sc != null && (sc.gifts == null || sc.gifts.isEmpty())) {
            try { sc.loadStarGifts(); } catch (Throwable ignored) {}
        }
        final ArrayList<TL_stars.StarGift> catalog = (sc != null && sc.gifts != null && !sc.gifts.isEmpty()) ? new ArrayList<>(sc.gifts) : null;
        final String[] fallbackNames = {"Santa Hat", "Mavi Elmas", "Kraliyet Tacı", "Peluş Ayıcık", "Kırmızı Gül", "Uzay Roketi"};
        final long[] fallbackPrices = {150, 100, 500, 15, 50, 50};
        final int count = catalog != null ? Math.min(catalog.size(), 10) : fallbackNames.length;
        final String[] labels = new String[count];
        for (int i = 0; i < count; i++) {
            if (catalog != null) {
                TL_stars.StarGift g = catalog.get(i);
                String t = !TextUtils.isEmpty(g.title) ? g.title : ("Yıldız Hediyesi #" + (i + 1));
                labels[i] = t + " (" + g.stars + " Yıldız)";
            } else {
                labels[i] = fallbackNames[i] + " (" + fallbackPrices[i] + " Yıldız)";
            }
        }
        new AlertDialog.Builder(ctx)
                .setTitle("Profile Yerel Hediye Ekle")
                .setItems(labels, (d, which) -> {
                    long selfId = UserConfig.getInstance(account).getClientUserId();
                    long giftId;
                    String title;
                    long price;
                    if (catalog != null && which < catalog.size()) {
                        TL_stars.StarGift picked = catalog.get(which);
                        giftId = picked.id != 0 ? picked.id : System.currentTimeMillis();
                        CACHED_GIFT_OBJS.put(giftId, picked);
                        title = !TextUtils.isEmpty(picked.title) ? picked.title : labels[which];
                        price = picked.stars;
                    } else {
                        giftId = System.currentTimeMillis();
                        title = fallbackNames[which];
                        price = fallbackPrices[which];
                    }
                    addLocalGiftRecord(userId, giftId, title, price, selfId, "TEStgram yerel test hediyesi", false, 0);
                    StarsController.GiftsList gl = StarsController.getInstance(account).getProfileGiftsList(userId, true);
                    if (gl != null) {
                        boolean[] hideOut = new boolean[1];
                        injectLocalProfileGifts(userId, gl.gifts, hideOut);
                        gl.totalCount = Math.max(gl.totalCount, gl.gifts.size());
                        gl.notifyUpdate();
                    }
                    showBulletin(fragment, title + " profile yerel olarak eklendi.");
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private static void refreshProfile(int account, long userId) {
        NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.updateInterfaces, MessagesController.UPDATE_MASK_NAME | MessagesController.UPDATE_MASK_USER_PRINT | MessagesController.UPDATE_MASK_STATUS);
        NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.mainUserInfoChanged);
        try {
            TLRPC.UserFull full = MessagesController.getInstance(account).getUserFull(userId);
            if (full != null) {
                NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.userInfoDidLoad, userId, full);
            }
        } catch (Throwable ignored) {}
        StarsController.GiftsList gl = StarsController.getInstance(account).getProfileGiftsList(userId, false);
        if (gl != null) {
            gl.invalidate(false);
        }
    }

    private static void showBulletin(BaseFragment fragment, String msg) {
        try {
            BulletinFactory.of(fragment).createSimpleBulletin(org.telegram.messenger.R.raw.info, msg).show();
        } catch (Throwable ignored) {}
    }
}
