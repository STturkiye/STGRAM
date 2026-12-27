package ni.shikatu.re_extera.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteStatement;
import android.os.Handler;
import android.os.HandlerThread;
import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import ni.shikatu.re_extera.Defaults;
import ni.shikatu.re_extera.Main;
import ni.shikatu.re_extera.settings.Settings;
import org.telegram.messenger.MessageObject;
import org.telegram.tgnet.SerializedData;
import org.telegram.tgnet.TLRPC;

public final class ReExteraDb {
    private static final int BATCH_IN_SIZE = 500;
    public static final String DB_NAME = "re_extera.db";
    public static final int DB_VERSION = 14;
    private static final long DELETED_KEYS_TTL_MS = TimeUnit.DAYS.toMillis(30);
    private static volatile ReExteraDb instance;
    private final Handler dbHandler;
    private final HandlerThread dbThread;
    private final Helper helper;
    private final java.util.concurrent.ConcurrentHashMap<Long, Integer> lastOnlineCache = new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.concurrent.ConcurrentHashMap<Long, Boolean> filterExceptionsCache = new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.concurrent.ConcurrentHashMap<Long, Integer> deletedExceptionsCache = new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.concurrent.ConcurrentHashMap<Long, DialogExclusion> exceptionCache = new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.Set<Long> dirtyExceptionKeys = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final Object exceptionCacheLock = new Object();
    private volatile boolean exceptionCacheLoaded;
    private volatile boolean deletedKeysLoaded;
    private final java.util.concurrent.ConcurrentHashMap<Long, java.util.Set<Integer>> deletedKeysCache = new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.concurrent.ConcurrentHashMap<String, Integer> oneTimeTtlCache = new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.concurrent.ConcurrentHashMap<String, SpamState> spamStateMap = new java.util.concurrent.ConcurrentHashMap<>();

    private static final class SpamState {
        long windowStartMs;
        int burstCount;
        String lastText;
        int repeatCount;
    }

    public static final class ChatVisitEntry {
        public final long did;
        public final String title;
        public final String username;
        public final long lastVisitMs;
        public final int visitCount;

        public ChatVisitEntry(long did, String title, String username, long lastVisitMs, int visitCount) {
            this.did = did;
            this.title = title;
            this.username = username;
            this.lastVisitMs = lastVisitMs;
            this.visitCount = visitCount;
        }
    }

    public static final class MentionEntry {
        public final long did;
        public final int mid;
        public final long senderId;
        public final String senderName;
        public final String chatTitle;
        public final String msgText;
        public final int date;

        public MentionEntry(long did, int mid, long senderId, String senderName, String chatTitle, String msgText, int date) {
            this.did = did;
            this.mid = mid;
            this.senderId = senderId;
            this.senderName = senderName;
            this.chatTitle = chatTitle;
            this.msgText = msgText;
            this.date = date;
        }
    }

    public static final class ChatStatEntry {
        public final long did;
        public final long senderId;
        public final String senderName;
        public final int msgCount;
        public final int mediaCount;
        public final int spamHits;
        public final int lastDate;

        public ChatStatEntry(long did, long senderId, String senderName, int msgCount, int mediaCount, int spamHits, int lastDate) {
            this.did = did;
            this.senderId = senderId;
            this.senderName = senderName;
            this.msgCount = msgCount;
            this.mediaCount = mediaCount;
            this.spamHits = spamHits;
            this.lastDate = lastDate;
        }
    }

    public static final class DialogStatEntry {
        public final long did;
        public final int totalMessages;
        public final int totalMedia;
        public final int totalSpam;
        public final int uniqueSenders;

        public DialogStatEntry(long did, int totalMessages, int totalMedia, int totalSpam, int uniqueSenders) {
            this.did = did;
            this.totalMessages = totalMessages;
            this.totalMedia = totalMedia;
            this.totalSpam = totalSpam;
            this.uniqueSenders = uniqueSenders;
        }
    }

    private java.util.Set<Integer> getOrCreateDeletedSet(long did) {
        java.util.Set<Integer> set = deletedKeysCache.get(did);
        if (set == null) {
            java.util.Set<Integer> newSet = java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<Integer, Boolean>());
            java.util.Set<Integer> oldSet = deletedKeysCache.putIfAbsent(did, newSet);
            set = oldSet != null ? oldSet : newSet;
        }
        return set;
    }

    public static synchronized ReExteraDb init(Context context) {
        if (instance == null) {
            instance = new ReExteraDb(context);
        }
        return instance;
    }

    public static ReExteraDb get() {
        return instance;
    }

    private ReExteraDb(Context context) {
        File dbFile = new File(context.getFilesDir(), DB_NAME);
        this.helper = new Helper(context, dbFile.getAbsolutePath());
        this.dbThread = new HandlerThread("re_extera_db");
        this.dbThread.start();
        this.dbHandler = new Handler(this.dbThread.getLooper());
        this.dbHandler.postDelayed(new Runnable() { 
            @Override // java.lang.Runnable
            public final void run() {
                pruneStaleEntries();
            }
        }, TimeUnit.SECONDS.toMillis(30L));
        this.dbHandler.post(new Runnable() {
            @Override
            public void run() {
                loadExceptionCache();
                loadDeletedKeysCache();
                loadOneTimeTtlCache();
            }
        });
    }

    private void loadExceptionCache() {
        synchronized (exceptionCacheLock) {
            android.database.sqlite.SQLiteDatabase db = this.helper.getReadableDatabase();
            android.database.Cursor c = null;
            boolean loaded = false;
            try {
                c = db.rawQuery("SELECT did, exception_reading, exception_typing, exception_filter, exception_deleted FROM exception_users WHERE exception_reading != 0 OR exception_typing != 0 OR exception_filter != 0 OR exception_deleted != 0", null);
                if (c.moveToFirst()) {
                    do {
                        long did = c.getLong(0);
                        // A setter already wrote a newer value while the cache was
                        // loading. Do not overwrite it with the stale DB snapshot.
                        if (dirtyExceptionKeys.contains(Long.valueOf(did))) {
                            continue;
                        }
                        DialogExclusion entry = new DialogExclusion(did, c.getInt(1), c.getInt(2), c.getInt(3), c.getInt(4));
                        exceptionCache.put(did, entry);
                        if (entry.filterExclusion != 0) {
                            filterExceptionsCache.put(did, Boolean.TRUE);
                        }
                        if (entry.deletedExclusion != 0) {
                            deletedExceptionsCache.put(did, entry.deletedExclusion);
                        }
                    } while (c.moveToNext());
                }
                loaded = true;
            } catch (Throwable e) {
                ni.shikatu.re_extera.Main.log("Failed to load exceptionCache", e);
            } finally {
                if (c != null) {
                    c.close();
                }
                dirtyExceptionKeys.clear();
                exceptionCacheLoaded = loaded;
            }
        }
    }

    private void loadDeletedKeysCache() {
        android.database.sqlite.SQLiteDatabase db = this.helper.getReadableDatabase();
        android.database.Cursor c = null;
        boolean loaded = false;
        try {
            c = db.rawQuery("SELECT did, mid FROM deleted_keys", null);
            if (c.moveToFirst()) {
                do {
                    long did = c.getLong(0);
                    int mid = c.getInt(1);
                    getOrCreateDeletedSet(did).add(mid);
                } while (c.moveToNext());
            }
            loaded = true;
        } catch (Throwable e) {
            ni.shikatu.re_extera.Main.log("Failed to load deletedKeysCache: %s", e.getMessage());
        } finally {
            if (c != null) {
                c.close();
            }
            deletedKeysLoaded = loaded;
        }
    }

    public void postToDbThread(Runnable r) {
        this.dbHandler.post(r);
    }

    /* JADX INFO: renamed from: putDeletedMessage, reason: merged with bridge method [inline-methods] */
    public void lambda$putDeletedMessageAsync$0(long did, int mid) {
        SQLiteDatabase db = this.helper.getWritableDatabase();
        try {
            SQLiteStatement st = db.compileStatement("INSERT OR IGNORE INTO deleted_keys(did, mid, ts) VALUES(?, ?, ?)");
            try {
                st.bindLong(1, did);
                st.bindLong(2, mid);
                st.bindLong(3, System.currentTimeMillis());
                st.executeInsert();
                if (st != null) {
                    st.close();
                }
            } catch (Throwable th) {
                if (st != null) {
                    try {
                        st.close();
                    } catch (Throwable th2) {
                        Throwable.class.getDeclaredMethod("addSuppressed", Throwable.class).invoke(th, th2);
                    }
                }
                throw th;
            }
        } catch (Exception e) {
            Main.log("putDeletedMessage error: %s", e.getMessage());
        }
    }

    public void putDeletedMessageAsync(final long did, final int mid) {
        getOrCreateDeletedSet(did).add(mid);
        postToDbThread(new Runnable() { 
            @Override // java.lang.Runnable
            public final void run() {
                lambda$putDeletedMessageAsync$0(did, mid);
            }
        });
    }

    /* JADX INFO: renamed from: batchPutDeletedMessages, reason: merged with bridge method [inline-methods] */
    public void lambda$batchPutDeletedMessagesAsync$1(long did, Collection<Integer> mids) {
        if (mids == null || mids.isEmpty()) {
            return;
        }
        SQLiteDatabase db = this.helper.getWritableDatabase();
        db.beginTransaction();
        try {
            try {
                SQLiteStatement st = db.compileStatement("INSERT OR IGNORE INTO deleted_keys(did, mid, ts) VALUES(?, ?, ?)");
                try {
                    long now = System.currentTimeMillis();
                    Iterator<Integer> it = mids.iterator();
                    while (it.hasNext()) {
                        int mid = it.next().intValue();
                        st.clearBindings();
                        st.bindLong(1, did);
                        st.bindLong(2, mid);
                        st.bindLong(3, now);
                        st.executeInsert();
                    }
                    db.setTransactionSuccessful();
                    if (st != null) {
                        st.close();
                    }
                    db.endTransaction();
                } catch (Throwable th) {
                    if (st != null) {
                        try {
                            st.close();
                        } catch (Throwable th2) {
                            Throwable.class.getDeclaredMethod("addSuppressed", Throwable.class).invoke(th, th2);
                        }
                    }
                    throw th;
                }
            } catch (Exception e) {
                Main.log("batchPutDeletedMessages error: %s", e.getMessage());
            }
        } catch (Throwable th3) {
            db.endTransaction();
            throw th3;
        }
    }

    public void batchPutDeletedMessagesAsync(final long did, Collection<Integer> mids) {
        if (mids == null || mids.isEmpty()) {
            return;
        }
        getOrCreateDeletedSet(did).addAll(mids);
        final ArrayList<Integer> copy = new ArrayList<>(mids);
        postToDbThread(new Runnable() { 
            @Override // java.lang.Runnable
            public final void run() {
                lambda$batchPutDeletedMessagesAsync$1(did, copy);
            }
        });
    }

    public boolean messageIsDeleted(long did, int mid) {
        java.util.Set<Integer> set = deletedKeysCache.get(did);
        if (set != null && set.contains(mid)) {
            return true;
        }
        if (did != 0) {
            java.util.Set<Integer> altSet = deletedKeysCache.get(-did);
            if (altSet != null && altSet.contains(mid)) {
                return true;
            }
        }
        if (deletedKeysLoaded) {
            return false;
        }
        SQLiteDatabase db = this.helper.getReadableDatabase();
        try {
            Cursor c = db.rawQuery("SELECT 1 FROM deleted_keys WHERE (did=? OR did=?) AND mid=? LIMIT 1", new String[]{String.valueOf(did), String.valueOf(-did), String.valueOf(mid)});
            try {
                boolean zMoveToFirst = c.moveToFirst();
                if (zMoveToFirst) {
                    getOrCreateDeletedSet(did).add(mid);
                }
                if (c != null) {
                    c.close();
                }
                return zMoveToFirst;
            } catch (Throwable th) {
                if (c != null) {
                    try {
                        c.close();
                    } catch (Throwable th2) {
                        Throwable.class.getDeclaredMethod("addSuppressed", Throwable.class).invoke(th, th2);
                    }
                }
                throw th;
            }
        } catch (Exception e) {
            Main.log("messageIsDeleted error: %s", e.getMessage());
            return false;
        }
    }

    public boolean messageIsDeleted(MessageObject msg) {
        if (msg == null) {
            return false;
        }
        return messageIsDeleted(msg.getDialogId(), msg.getId());
    }

    public List<Long> getDialogIdWithSavedMessages() {
        SQLiteDatabase db = this.helper.getReadableDatabase();
        ArrayList<Long> result = new ArrayList<>();
        try {
            Cursor c = db.rawQuery("SELECT DISTINCT did FROM deleted_keys", null);
            while (c.moveToNext()) {
                try {
                    result.add(Long.valueOf(c.getLong(0)));
                } catch (Throwable th) {
                    if (c != null) {
                        try {
                            c.close();
                        } catch (Throwable th2) {
                            Throwable.class.getDeclaredMethod("addSuppressed", Throwable.class).invoke(th, th2);
                        }
                    }
                    throw th;
                }
            }
            if (c != null) {
                c.close();
            }
        } catch (Exception e) {
            Main.log("getDialogIdWithSavedMessages error: %s", e.getMessage());
        }
        return result;
    }

    public ArrayList<Integer> allMessageIdsByDid(long did) {
        java.util.Set<Integer> set = deletedKeysCache.get(did);
        if (set != null && !set.isEmpty()) {
            return new ArrayList<>(set);
        }
        if (did != 0) {
            java.util.Set<Integer> altSet = deletedKeysCache.get(-did);
            if (altSet != null && !altSet.isEmpty()) {
                return new ArrayList<>(altSet);
            }
        }
        SQLiteDatabase db = this.helper.getReadableDatabase();
        ArrayList<Integer> result = new ArrayList<>();
        try {
            Cursor c = db.rawQuery("SELECT mid FROM deleted_keys WHERE did=?", new String[]{String.valueOf(did)});
            while (c.moveToNext()) {
                result.add(Integer.valueOf(c.getInt(0)));
            }
            c.close();
            if (result.isEmpty() && did != 0) {
                Cursor c2 = db.rawQuery("SELECT mid FROM deleted_keys WHERE did=?", new String[]{String.valueOf(-did)});
                while (c2.moveToNext()) {
                    result.add(Integer.valueOf(c2.getInt(0)));
                }
                c2.close();
            }
        } catch (Exception e) {
            Main.log("allMessageIdsByDid error: %s", e.getMessage());
        }
        return result;
    }

    public void clearMessages(long did, List<Integer> mids) {
        if (mids == null || mids.isEmpty()) {
            return;
        }
        java.util.Set<Integer> set = deletedKeysCache.get(did);
        if (set != null) {
            set.removeAll(mids);
        }
        SQLiteDatabase db = this.helper.getWritableDatabase();
        db.beginTransaction();
        try {
            try {
                String didStr = String.valueOf(did);
                for (int from = 0; from < mids.size(); from += BATCH_IN_SIZE) {
                    int to = Math.min(from + BATCH_IN_SIZE, mids.size());
                    List<Integer> slice = mids.subList(from, to);
                    String placeholders = buildPlaceholders(slice.size());
                    String[] args = buildInArgs(didStr, slice);
                    db.execSQL("DELETE FROM deleted_keys WHERE did=? AND mid IN (" + placeholders + ")", args);
                    db.execSQL("DELETE FROM message_edits WHERE did=? AND mid IN (" + placeholders + ")", args);
                }
                db.setTransactionSuccessful();
            } catch (Exception e) {
                Main.log("clearMessages error: %s", e.getMessage());
            }
        } finally {
            db.endTransaction();
        }
    }

    public boolean messageHasSavedEdits(long did, long mid) {
        SQLiteDatabase db = this.helper.getReadableDatabase();
        try {
            Cursor c = db.rawQuery("SELECT MAX(ver) FROM message_edits WHERE did=? AND mid=?", new String[]{String.valueOf(did), String.valueOf(mid)});
            try {
                boolean z = c.moveToFirst() && !c.isNull(0) && c.getInt(0) > 0;
                if (c != null) {
                    c.close();
                }
                return z;
            } catch (Throwable th) {
                if (c != null) {
                    try {
                        c.close();
                    } catch (Throwable th2) {
                        Throwable.class.getDeclaredMethod("addSuppressed", Throwable.class).invoke(th, th2);
                    }
                }
                throw th;
            }
        } catch (Exception e) {
            Main.log("messageHasSavedEdits error: %s", e.getMessage());
            return false;
        }
    }

    public boolean messageHasSavedEdits(MessageObject obj) {
        return messageHasSavedEdits(obj.getDialogId(), obj.getId());
    }

    /* JADX INFO: renamed from: saveOriginalMessage, reason: merged with bridge method [inline-methods] */
    public void lambda$saveOriginalMessageAsync$2(long did, int mid, TLRPC.Message message) {
        SQLiteDatabase db = this.helper.getWritableDatabase();
        try {
            SQLiteStatement st = db.compileStatement("INSERT OR IGNORE INTO message_edits(did, mid, ver, date, data) VALUES(?, ?, 0, ?, ?)");
            try {
                st.bindLong(1, did);
                st.bindLong(2, mid);
                st.bindLong(3, System.currentTimeMillis());
                byte[] blob = serializeMessage(message);
                st.bindBlob(4, blob != null ? blob : new byte[0]);
                st.executeInsert();
                if (st != null) {
                    st.close();
                }
            } catch (Throwable th) {
                if (st != null) {
                    try {
                        st.close();
                    } catch (Throwable th2) {
                        Throwable.class.getDeclaredMethod("addSuppressed", Throwable.class).invoke(th, th2);
                    }
                }
                throw th;
            }
        } catch (Exception e) {
            Main.log("saveOriginalMessage error: %s", e.getMessage());
        }
    }

    public void saveOriginalMessageAsync(final long did, final int mid, final TLRPC.Message message) {
        postToDbThread(new Runnable() { 
            @Override // java.lang.Runnable
            public final void run() {
                lambda$saveOriginalMessageAsync$2(did, mid, message);
            }
        });
    }

    /* JADX INFO: renamed from: saveNewVersionMessage, reason: merged with bridge method [inline-methods] */
    public void lambda$saveNewVersionMessageAsync$3(long did, int mid, TLRPC.Message msg) {
        SQLiteDatabase db = this.helper.getWritableDatabase();
        db.beginTransaction();
        int nextVer = 1;
        try {
            try {
                Cursor c = db.rawQuery("SELECT MAX(ver) FROM message_edits WHERE did=? AND mid=?", new String[]{String.valueOf(did), String.valueOf(mid)});
                try {
                    if (c.moveToFirst() && !c.isNull(0)) {
                        nextVer = Math.max(1, c.getInt(0) + 1);
                    }
                    if (c != null) {
                        c.close();
                    }
                    SQLiteStatement st = db.compileStatement("INSERT INTO message_edits(did, mid, ver, date, data) VALUES(?, ?, ?, ?, ?)");
                    try {
                        st.bindLong(1, did);
                        st.bindLong(2, mid);
                        st.bindLong(3, nextVer);
                        st.bindLong(4, System.currentTimeMillis());
                        byte[] blob = serializeMessage(msg);
                        st.bindBlob(5, blob != null ? blob : new byte[0]);
                        st.executeInsert();
                        if (st != null) {
                            st.close();
                        }
                        db.setTransactionSuccessful();
                        db.endTransaction();
                    } catch (Throwable th) {
                        if (st != null) {
                            try {
                                st.close();
                            } catch (Throwable th2) {
                                Throwable.class.getDeclaredMethod("addSuppressed", Throwable.class).invoke(th, th2);
                            }
                        }
                        throw th;
                    }
                } catch (Throwable th3) {
                    if (c != null) {
                        try {
                            c.close();
                        } catch (Throwable th4) {
                            Throwable.class.getDeclaredMethod("addSuppressed", Throwable.class).invoke(th3, th4);
                        }
                    }
                    throw th3;
                }
            } catch (Exception e) {
                Main.log("saveNewVersionMessage error: %s", e.getMessage());
            }
        } catch (Throwable th5) {
            db.endTransaction();
            throw th5;
        }
    }

    public void saveNewVersionMessageAsync(final long did, final int mid, final TLRPC.Message msg) {
        postToDbThread(new Runnable() { 
            @Override // java.lang.Runnable
            public final void run() {
                lambda$saveNewVersionMessageAsync$3(did, mid, msg);
            }
        });
    }

    public ArrayList<TLRPC.Message> listVersionsOfEditedMessage(long did, int mid) {
        SQLiteDatabase db = this.helper.getReadableDatabase();
        ArrayList<TLRPC.Message> out = new ArrayList<>();
        try {
            Cursor c = db.rawQuery("SELECT ver, date, data FROM message_edits WHERE did=? AND mid=? ORDER BY ver ASC", new String[]{String.valueOf(did), String.valueOf(mid)});
            while (c.moveToNext()) {
                try {
                    TLRPC.Message m = deserializeMessage(c.getBlob(2));
                    if (m != null) {
                        out.add(m);
                    }
                } catch (Throwable th) {
                    if (c != null) {
                        try {
                            c.close();
                        } catch (Throwable th2) {
                            Throwable.class.getDeclaredMethod("addSuppressed", Throwable.class).invoke(th, th2);
                        }
                    }
                    throw th;
                }
            }
            if (c != null) {
                c.close();
            }
        } catch (Exception e) {
            Main.log("listVersionsOfEditedMessage error: %s", e.getMessage());
        }
        return out;
    }

    public List<DialogExclusion> getActiveExceptions() {
        if (exceptionCacheLoaded) {
            return new ArrayList<>(exceptionCache.values());
        }
        SQLiteDatabase db = this.helper.getReadableDatabase();
        ArrayList<DialogExclusion> result = new ArrayList<>();
        try {
            Cursor c = db.rawQuery("SELECT did, exception_reading, exception_typing, exception_filter, exception_deleted FROM exception_users WHERE exception_reading != 0 OR exception_typing != 0 OR exception_filter != 0 OR exception_deleted != 0", null);
            while (c.moveToNext()) {
                try {
                    result.add(new DialogExclusion(c.getLong(0), c.getInt(1), c.getInt(2), c.getInt(3), c.getInt(4)));
                } catch (Throwable th) {
                    if (c != null) {
                        try {
                            c.close();
                        } catch (Throwable th2) {
                            Throwable.class.getDeclaredMethod("addSuppressed", Throwable.class).invoke(th, th2);
                        }
                    }
                    throw th;
                }
            }
            if (c != null) {
                c.close();
            }
        } catch (Exception e) {
            Main.log("getActiveExceptions error: %s", e.getMessage());
        }
        return result;
    }

    public DialogExclusion getException(long dialogId) {
        if (exceptionCacheLoaded) {
            return exceptionCache.get(dialogId);
        }
        SQLiteDatabase db = this.helper.getReadableDatabase();
        try {
            Cursor c = db.rawQuery("SELECT did, exception_reading, exception_typing, exception_filter, exception_deleted FROM exception_users WHERE did = ?", new String[]{String.valueOf(dialogId)});
            try {
                if (c.moveToFirst()) {
                    DialogExclusion dialogExclusion = new DialogExclusion(c.getLong(0), c.getInt(1), c.getInt(2), c.getInt(3), c.getInt(4));
                    if (c != null) {
                        c.close();
                    }
                    return dialogExclusion;
                }
                if (c != null) {
                    c.close();
                    return null;
                }
                return null;
            } catch (Throwable th) {
                if (c != null) {
                    try {
                        c.close();
                    } catch (Throwable th2) {
                        Throwable.class.getDeclaredMethod("addSuppressed", Throwable.class).invoke(th, th2);
                    }
                }
                throw th;
            }
        } catch (Exception e) {
            // removed
            return null;
        }
    }

    public int getDialogReading(long did) {
        return getExceptionColumn(did, "exception_reading");
    }

    public int getDialogTyping(long did) {
        return getExceptionColumn(did, "exception_typing");
    }

    public int getDialogFilter(long did) {
        return getExceptionColumn(did, "exception_filter");
    }

    public int getDialogDeleted(long did) {
        Integer cached = deletedExceptionsCache.get(did);
        if (cached != null) {
            return cached.intValue();
        }
        return getExceptionColumn(did, "exception_deleted");
    }

    public boolean shouldSaveDeletedMessages(long did) {
        if (did != 0) {
            int status = getDialogDeleted(did);
            if (status == Defaults.NEVER) {
                return false;
            }
            if (status == Defaults.ALWAYS) {
                return true;
            }
        }
        return Settings.getSaveDeletedMessages();
    }

    public boolean isFilterExcluded(long did) {
        return filterExceptionsCache.containsKey(did);
    }

    private int getExceptionColumn(long did, String column) {
        DialogExclusion entry = exceptionCache.get(did);
        if (entry == null) {
            return 0;
        }
        if ("exception_reading".equals(column)) {
            return entry.readExclusion;
        }
        if ("exception_typing".equals(column)) {
            return entry.typeExclusion;
        }
        if ("exception_filter".equals(column)) {
            return entry.filterExclusion;
        }
        if ("exception_deleted".equals(column)) {
            return entry.deletedExclusion;
        }
        return 0;
    }

    private void updateExceptionCache(long did, String column, int value) {
        synchronized (exceptionCacheLock) {
            if (!exceptionCacheLoaded) {
                dirtyExceptionKeys.add(Long.valueOf(did));
            }
            exceptionCache.compute(did, (dialogId, old) -> {
                int reading = old != null ? old.readExclusion : 0;
                int typing = old != null ? old.typeExclusion : 0;
                int filter = old != null ? old.filterExclusion : 0;
                int deleted = old != null ? old.deletedExclusion : 0;
                if ("exception_reading".equals(column)) {
                    reading = value;
                } else if ("exception_typing".equals(column)) {
                    typing = value;
                } else if ("exception_filter".equals(column)) {
                    filter = value;
                } else if ("exception_deleted".equals(column)) {
                    deleted = value;
                }
                if (reading == 0 && typing == 0 && filter == 0 && deleted == 0) {
                    return null;
                }
                return new DialogExclusion(dialogId, reading, typing, filter, deleted);
            });
            if ("exception_filter".equals(column)) {
                if (value != 0) {
                    filterExceptionsCache.put(did, Boolean.TRUE);
                } else {
                    filterExceptionsCache.remove(did);
                }
            } else if ("exception_deleted".equals(column)) {
                if (value != 0) {
                    deletedExceptionsCache.put(did, Integer.valueOf(value));
                } else {
                    deletedExceptionsCache.remove(did);
                }
            }
        }
    }

    /* JADX INFO: renamed from: setDialogReading, reason: merged with bridge method [inline-methods] */
    public void lambda$setDialogReadingAsync$4(long did, int value) {
        lambda$upsertExceptionAsync(did, "exception_reading", value);
    }

    public void setDialogReadingAsync(final long did, final int value) {
        updateExceptionCache(did, "exception_reading", value);
        postToDbThread(new Runnable() { 
            @Override // java.lang.Runnable
            public final void run() {
                lambda$setDialogReadingAsync$4(did, value);
            }
        });
    }

    /* JADX INFO: renamed from: setDialogTyping, reason: merged with bridge method [inline-methods] */
    public void lambda$setDialogTypingAsync$5(long did, int value) {
        lambda$upsertExceptionAsync(did, "exception_typing", value);
    }

    public void setDialogTypingAsync(final long did, final int value) {
        updateExceptionCache(did, "exception_typing", value);
        postToDbThread(new Runnable() { 
            @Override // java.lang.Runnable
            public final void run() {
                lambda$setDialogTypingAsync$5(did, value);
            }
        });
    }

    /* JADX INFO: renamed from: setDialogFilter, reason: merged with bridge method [inline-methods] */
    public void lambda$setDialogFilterAsync$6(long did, int value) {
        lambda$upsertExceptionAsync(did, "exception_filter", value);
    }

    public void setDialogFilterAsync(final long did, final int value) {
        updateExceptionCache(did, "exception_filter", value);
        postToDbThread(new Runnable() { 
            @Override // java.lang.Runnable
            public final void run() {
                lambda$setDialogFilterAsync$6(did, value);
            }
        });
    }

    /* JADX INFO: renamed from: setDialogDeleted, reason: merged with bridge method [inline-methods] */
    public void lambda$setDialogDeletedAsync$7(long did, int value) {
        lambda$upsertExceptionAsync(did, "exception_deleted", value);
    }

    public void setDialogDeletedAsync(final long did, final int value) {
        updateExceptionCache(did, "exception_deleted", value);
        postToDbThread(new Runnable() { 
            @Override
            public final void run() {
                lambda$setDialogDeletedAsync$7(did, value);
            }
        });
    }

    public void lambda$upsertExceptionAsync(long did, String column, int value) {
        updateExceptionCache(did, column, value);
        SQLiteDatabase db = this.helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues cv = new ContentValues();
            cv.put(column, Integer.valueOf(value));
            int upd = db.update("exception_users", cv, "did = ?", new String[]{String.valueOf(did)});
            if (upd == 0) {
                cv.put("did", Long.valueOf(did));
                cv.put("exception_reading", (Integer) 0);
                cv.put("exception_typing", (Integer) 0);
                cv.put("exception_filter", (Integer) 0);
                cv.put("exception_deleted", (Integer) 0);
                cv.put(column, Integer.valueOf(value));
                db.insert("exception_users", null, cv);
            }
            db.setTransactionSuccessful();
        } catch (Exception e) {
            Main.log("upsertException(%s) error: %s", column, e.getMessage());
        } finally {
            db.endTransaction();
        }
    }

    public void addRegexFilter(String pattern) {
        SQLiteDatabase db = this.helper.getWritableDatabase();
        try {
            SQLiteStatement st = db.compileStatement("INSERT OR IGNORE INTO regex_filters(regex) VALUES(?)");
            try {
                st.bindString(1, pattern);
                st.executeInsert();
                if (st != null) {
                    st.close();
                }
            } catch (Throwable th) {
                if (st != null) {
                    try {
                        st.close();
                    } catch (Throwable th2) {
                        Throwable.class.getDeclaredMethod("addSuppressed", Throwable.class).invoke(th, th2);
                    }
                }
                throw th;
            }
        } catch (Exception e) {
            Main.log("addRegexFilter error: %s", e.getMessage());
        }
    }

    public void updateRegexFilter(String oldPattern, String newPattern) {
        SQLiteDatabase db = this.helper.getWritableDatabase();
        db.beginTransaction();
        try {
            try {
                db.delete("regex_filters", "regex = ?", new String[]{oldPattern});
                SQLiteStatement st = db.compileStatement("INSERT OR IGNORE INTO regex_filters(regex) VALUES(?)");
                try {
                    st.bindString(1, newPattern);
                    st.executeInsert();
                    if (st != null) {
                        st.close();
                    }
                    db.setTransactionSuccessful();
                    db.endTransaction();
                } catch (Throwable th) {
                    if (st != null) {
                        try {
                            st.close();
                        } catch (Throwable th2) {
                            Throwable.class.getDeclaredMethod("addSuppressed", Throwable.class).invoke(th, th2);
                        }
                    }
                    throw th;
                }
            } catch (Exception e) {
                Main.log("updateRegexFilter error: %s", e.getMessage());
            }
        } catch (Throwable th3) {
            db.endTransaction();
            throw th3;
        }
    }

    public void deleteRegexFilter(String pattern) {
        SQLiteDatabase db = this.helper.getWritableDatabase();
        try {
            db.delete("regex_filters", "regex = ?", new String[]{pattern});
        } catch (Exception e) {
            Main.log("deleteRegexFilter error: %s", e.getMessage());
        }
    }

    public int addRegexFiltersBatch(List<String> patterns) {
        if (patterns == null || patterns.isEmpty()) {
            return 0;
        }
        SQLiteDatabase db = this.helper.getWritableDatabase();
        int added = 0;
        db.beginTransaction();
        try {
            for (String pattern : patterns) {
                if (pattern == null || pattern.trim().isEmpty()) {
                    continue;
                }
                ContentValues cv = new ContentValues();
                cv.put("regex", pattern.trim());
                long rowId = db.insertWithOnConflict("regex_filters", null, cv, SQLiteDatabase.CONFLICT_IGNORE);
                if (rowId != -1) {
                    added++;
                }
            }
            db.setTransactionSuccessful();
        } catch (Exception e) {
            Main.log("addRegexFiltersBatch error: %s", e.getMessage());
        } finally {
            db.endTransaction();
        }
        return added;
    }

    public List<String> getAllRegexFilters() {
        SQLiteDatabase db = this.helper.getReadableDatabase();
        ArrayList<String> result = new ArrayList<>();
        try {
            Cursor c = db.rawQuery("SELECT regex FROM regex_filters ORDER BY regex ASC", null);
            while (c.moveToNext()) {
                try {
                    result.add(c.getString(0));
                } catch (Throwable th) {
                    if (c != null) {
                        try {
                            c.close();
                        } catch (Throwable th2) {
                            Throwable.class.getDeclaredMethod("addSuppressed", Throwable.class).invoke(th, th2);
                        }
                    }
                    throw th;
                }
            }
            if (c != null) {
                c.close();
            }
        } catch (Exception e) {
            Main.log("getAllRegexFilters error: %s", e.getMessage());
        }
        return result;
    }

    public boolean hasRegexFilter(String pattern) {
        SQLiteDatabase db = this.helper.getReadableDatabase();
        try {
            Cursor c = db.rawQuery("SELECT 1 FROM regex_filters WHERE regex = ? LIMIT 1", new String[]{pattern});
            try {
                boolean zMoveToFirst = c.moveToFirst();
                if (c != null) {
                    c.close();
                }
                return zMoveToFirst;
            } catch (Throwable th) {
                if (c != null) {
                    try {
                        c.close();
                    } catch (Throwable th2) {
                        Throwable.class.getDeclaredMethod("addSuppressed", Throwable.class).invoke(th, th2);
                    }
                }
                throw th;
            }
        } catch (Exception e) {
            Main.log("hasRegexFilter error: %s", e.getMessage());
            return false;
        }
    }

    /* JADX INFO: renamed from: addShadowban, reason: merged with bridge method [inline-methods] */
    public void lambda$addShadowbanAsync$6(long userId, boolean hideDialog, boolean hideInGroups) {
        SQLiteDatabase db = this.helper.getWritableDatabase();
        try {
            SQLiteStatement st = db.compileStatement("INSERT OR REPLACE INTO shadowban_users(user_id, hide_dialog, hide_in_groups, added_ts) VALUES(?, ?, ?, ?)");
            try {
                st.bindLong(1, userId);
                long j = 1;
                st.bindLong(2, hideDialog ? 1L : 0L);
                if (!hideInGroups) {
                    j = 0;
                }
                st.bindLong(3, j);
                st.bindLong(4, System.currentTimeMillis());
                st.executeInsert();
                if (st != null) {
                    st.close();
                }
            } catch (Throwable th) {
                if (st != null) {
                    try {
                        st.close();
                    } catch (Throwable th2) {
                        Throwable.class.getDeclaredMethod("addSuppressed", Throwable.class).invoke(th, th2);
                    }
                }
                throw th;
            }
        } catch (Exception e) {
            Main.log("addShadowban error: %s", e.getMessage());
        }
    }

    public void addShadowbanAsync(final long userId, final boolean hideDialog, final boolean hideInGroups) {
        postToDbThread(new Runnable() { 
            @Override // java.lang.Runnable
            public final void run() {
                lambda$addShadowbanAsync$6(userId, hideDialog, hideInGroups);
            }
        });
    }

    /* JADX INFO: renamed from: removeShadowban, reason: merged with bridge method [inline-methods] */
    public void lambda$removeShadowbanAsync$7(long userId) {
        SQLiteDatabase db = this.helper.getWritableDatabase();
        try {
            db.delete("shadowban_users", "user_id = ?", new String[]{String.valueOf(userId)});
        } catch (Exception e) {
            Main.log("removeShadowban error: %s", e.getMessage());
        }
    }

    public void removeShadowbanAsync(final long userId) {
        postToDbThread(new Runnable() { 
            @Override // java.lang.Runnable
            public final void run() {
                lambda$removeShadowbanAsync$7(userId);
            }
        });
    }

    public boolean isShadowbanned(long userId) {
        SQLiteDatabase db = this.helper.getReadableDatabase();
        try {
            Cursor c = db.rawQuery("SELECT 1 FROM shadowban_users WHERE user_id = ? LIMIT 1", new String[]{String.valueOf(userId)});
            try {
                boolean zMoveToFirst = c.moveToFirst();
                if (c != null) {
                    c.close();
                }
                return zMoveToFirst;
            } catch (Throwable th) {
                if (c != null) {
                    try {
                        c.close();
                    } catch (Throwable th2) {
                        Throwable.class.getDeclaredMethod("addSuppressed", Throwable.class).invoke(th, th2);
                    }
                }
                throw th;
            }
        } catch (Exception e) {
            Main.log("isShadowbanned error: %s", e.getMessage());
            return false;
        }
    }

    public ShadowbanEntry getShadowban(long userId) {
        SQLiteDatabase db = this.helper.getReadableDatabase();
        try {
            Cursor c = db.rawQuery("SELECT user_id, hide_dialog, hide_in_groups, added_ts FROM shadowban_users WHERE user_id = ?", new String[]{String.valueOf(userId)});
            try {
                if (c.moveToFirst()) {
                    ShadowbanEntry shadowbanEntry = new ShadowbanEntry(c.getLong(0), c.getInt(1) == 1, c.getInt(2) == 1, c.getLong(3));
                    if (c != null) {
                        c.close();
                    }
                    return shadowbanEntry;
                }
                if (c != null) {
                    c.close();
                    return null;
                }
                return null;
            } catch (Throwable th) {
                if (c == null) {
                    throw th;
                }
                try {
                    c.close();
                    throw th;
                } catch (Throwable th2) {
                    Throwable.class.getDeclaredMethod("addSuppressed", Throwable.class).invoke(th, th2);
                    throw th;
                }
            }
        } catch (Exception e) {
            // removed
            return null;
        }
    }

    public List<ShadowbanEntry> getAllShadowbanned() {
        SQLiteDatabase db = this.helper.getReadableDatabase();
        ArrayList<ShadowbanEntry> result = new ArrayList<>();
        try {
            Cursor c = db.rawQuery("SELECT user_id, hide_dialog, hide_in_groups, added_ts FROM shadowban_users ORDER BY added_ts DESC", null);
            while (c.moveToNext()) {
                try {
                    result.add(new ShadowbanEntry(c.getLong(0), c.getInt(1) == 1, c.getInt(2) == 1, c.getLong(3)));
                } catch (Throwable th) {
                    if (c == null) {
                        throw th;
                    }
                    try {
                        c.close();
                        throw th;
                    } catch (Throwable th2) {
                        Throwable.class.getDeclaredMethod("addSuppressed", Throwable.class).invoke(th, th2);
                        throw th;
                    }
                }
            }
            if (c != null) {
                c.close();
            }
        } catch (Exception e) {
            Main.log("getAllShadowbanned error: %s", e.getMessage());
        }
        return result;
    }

    public void lambda$saveLastOnlineAsync$90(long userId, int ts) {
        SQLiteDatabase db = this.helper.getWritableDatabase();
        try {
            Cursor cursor = db.rawQuery("SELECT online_ts FROM last_online_users WHERE user_id = ?", new String[]{String.valueOf(userId)});
            int storedTimestamp = 0;
            try {
                if (cursor.moveToFirst()) {
                    storedTimestamp = cursor.getInt(0);
                }
            } finally {
                cursor.close();
            }
            int latestTimestamp = Math.max(storedTimestamp, ts);
            if (latestTimestamp != storedTimestamp) {
                SQLiteStatement st = db.compileStatement("INSERT OR REPLACE INTO last_online_users(user_id, online_ts) VALUES(?, ?)");
                try {
                    st.bindLong(1, userId);
                    st.bindLong(2, latestTimestamp);
                    st.executeInsert();
                } finally {
                    st.close();
                }
            }
            synchronized (lastOnlineCache) {
                Integer cachedTimestamp = lastOnlineCache.get(userId);
                if (cachedTimestamp == null || latestTimestamp > cachedTimestamp) {
                    lastOnlineCache.put(userId, latestTimestamp);
                }
            }
        } catch (Exception e) {
            Main.log("saveLastOnline error: %s", e.getMessage());
        }
    }

    public void saveLastOnlineAsync(final long userId, final int ts) {
        if (userId <= 0 || ts <= 0) {
            return;
        }
        synchronized (lastOnlineCache) {
            Integer cachedTimestamp = lastOnlineCache.get(userId);
            if (cachedTimestamp != null && cachedTimestamp >= ts) {
                return;
            }
            lastOnlineCache.put(userId, ts);
        }
        postToDbThread(new Runnable() { 
            @Override // java.lang.Runnable
            public final void run() {
                lambda$saveLastOnlineAsync$90(userId, ts);
            }
        });
    }

    public int getLastOnline(long userId) {
        Integer cached = lastOnlineCache.get(userId);
        if (cached != null) {
            return cached;
        }
        SQLiteDatabase db = this.helper.getReadableDatabase();
        try {
            Cursor c = db.rawQuery("SELECT online_ts FROM last_online_users WHERE user_id = ?", new String[]{String.valueOf(userId)});
            try {
                int i = (c.moveToFirst() && !c.isNull(0)) ? c.getInt(0) : 0;
                if (c != null) {
                    c.close();
                }
                if (i > 0) {
                    lastOnlineCache.put(userId, i);
                }
                return i;
            } catch (Throwable th) {
                if (c != null) {
                    try {
                        c.close();
                    } catch (Throwable th2) {
                        Throwable.class.getDeclaredMethod("addSuppressed", Throwable.class).invoke(th, th2);
                    }
                }
                throw th;
            }
        } catch (Exception e) {
            Main.log("getLastOnline error: %s", e.getMessage());
            return 0;
        }
    }

    public void lambda$saveReadEventAsync$9(long did, int maxId) {
        SQLiteDatabase db = this.helper.getWritableDatabase();
        try {
            SQLiteStatement st = db.compileStatement("INSERT OR IGNORE INTO read_events(did, max_id, date) VALUES(?, ?, ?)");
            try {
                st.bindLong(1, did);
                st.bindLong(2, maxId);
                st.bindLong(3, System.currentTimeMillis() / 1000L);
                st.executeInsert();
                if (st != null) {
                    st.close();
                }
            } catch (Throwable th) {
                if (st != null) {
                    try {
                        st.close();
                    } catch (Throwable th2) {
                        Throwable.class.getDeclaredMethod("addSuppressed", Throwable.class).invoke(th, th2);
                    }
                }
                throw th;
            }
        } catch (Exception e) {
            Main.log("saveReadEvent error: %s", e.getMessage());
        }
    }

    public void saveReadEventAsync(final long did, final int maxId) {
        postToDbThread(new Runnable() { 
            @Override // java.lang.Runnable
            public final void run() {
                lambda$saveReadEventAsync$9(did, maxId);
            }
        });
    }

    public int getReadDate(long did, int mid) {
        SQLiteDatabase db = this.helper.getReadableDatabase();
        try {
            Cursor c = db.rawQuery("SELECT MIN(date) FROM read_events WHERE did = ? AND max_id >= ?", new String[]{String.valueOf(did), String.valueOf(mid)});
            try {
                int i = (c.moveToFirst() && !c.isNull(0)) ? c.getInt(0) : 0;
                if (c != null) {
                    c.close();
                }
                return i;
            } catch (Throwable th) {
                if (c != null) {
                    try {
                        c.close();
                    } catch (Throwable th2) {
                        Throwable.class.getDeclaredMethod("addSuppressed", Throwable.class).invoke(th, th2);
                    }
                }
                throw th;
            }
        } catch (Exception e) {
            Main.log("getReadDate error: %s", e.getMessage());
            return 0;
        }
    }

    /* JADX INFO: renamed from: updateShadowban, reason: merged with bridge method [inline-methods] */
    public void lambda$updateShadowbanAsync$10(long userId, boolean hideDialog, boolean hideInGroups) {
        SQLiteDatabase db = this.helper.getWritableDatabase();
        db.beginTransaction();
        try {
            try {
                ContentValues cv = new ContentValues();
                cv.put("hide_dialog", Integer.valueOf(hideDialog ? 1 : 0));
                cv.put("hide_in_groups", Integer.valueOf(hideInGroups ? 1 : 0));
                db.update("shadowban_users", cv, "user_id = ?", new String[]{String.valueOf(userId)});
                db.setTransactionSuccessful();
            } catch (Exception e) {
                Main.log("updateShadowban error: %s", e.getMessage());
            }
        } finally {
            db.endTransaction();
        }
    }

    public void updateShadowbanAsync(final long userId, final boolean hideDialog, final boolean hideInGroups) {
        postToDbThread(new Runnable() { 
            @Override // java.lang.Runnable
            public final void run() {
                lambda$updateShadowbanAsync$10(userId, hideDialog, hideInGroups);
            }
        });
    }

    public void clearDatabaseOnly() {
        deletedKeysCache.clear();
        lastOnlineCache.clear();
        SQLiteDatabase db = this.helper.getWritableDatabase();
        db.beginTransaction();
        try {
            try {
                db.delete("deleted_keys", null, null);
                db.delete("message_edits", null, null);
                db.delete("read_events", null, null);
                db.delete("last_online_users", null, null);
                db.setTransactionSuccessful();
            } catch (Exception e) {
                Main.log("clearDatabaseOnly error: %s", e.getMessage());
            }
        } finally {
            db.endTransaction();
        }
    }

    public void pruneStaleEntries() {
        SQLiteDatabase db = this.helper.getWritableDatabase();
        long cutoff = System.currentTimeMillis() - DELETED_KEYS_TTL_MS;
        try {
            SQLiteStatement st = db.compileStatement("DELETE FROM deleted_keys WHERE ts < ?");
            try {
                st.bindLong(1, cutoff);
                int removed = st.executeUpdateDelete();
                if (removed > 0) {
                    Main.log("pruneStaleEntries: removed %d old deleted_keys entries", Integer.valueOf(removed));
                    deletedKeysLoaded = false;
                    deletedKeysCache.clear();
                    loadDeletedKeysCache();
                }
                if (st != null) {
                    st.close();
                }
            } catch (Throwable th) {
                if (st != null) {
                    try {
                        st.close();
                    } catch (Throwable th2) {
                        Throwable.class.getDeclaredMethod("addSuppressed", Throwable.class).invoke(th, th2);
                    }
                }
                throw th;
            }
        } catch (Exception e) {
            Main.log("pruneStaleEntries error: %s", e.getMessage());
        }
    }

    private static byte[] serializeMessage(TLRPC.Message m) {
        if (m == null) {
            return null;
        }
        SerializedData sd = new SerializedData(m.getObjectSize());
        m.serializeToStream(sd);
        byte[] out = sd.toByteArray();
        sd.cleanup();
        return out;
    }

    private static TLRPC.Message deserializeMessage(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return null;
        }
        SerializedData sd = new SerializedData(bytes);
        int constructor = sd.readInt32(false);
        TLRPC.Message msg = TLRPC.Message.TLdeserialize(sd, constructor, false);
        sd.cleanup();
        return msg;
    }

    private static String buildPlaceholders(int n) {
        StringBuilder sb = new StringBuilder(n * 2);
        for (int i = 0; i < n; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append('?');
        }
        return sb.toString();
    }

    private static String[] buildInArgs(String first, List<Integer> rest) {
        String[] args = new String[rest.size() + 1];
        args[0] = first;
        for (int i = 0; i < rest.size(); i++) {
            args[i + 1] = String.valueOf(rest.get(i));
        }
        return args;
    }

    public static final int DATABASE_VERSION = 14;

    private static final class Helper extends SQLiteOpenHelper {
        Helper(Context context, String path) {
            super(context, path, (SQLiteDatabase.CursorFactory) null, DATABASE_VERSION);
            setWriteAheadLoggingEnabled(true);
        }

        @Override // android.database.sqlite.SQLiteOpenHelper
        public void onConfigure(SQLiteDatabase db) {
            super.onConfigure(db);
            db.setForeignKeyConstraintsEnabled(true);
        }

        @Override // android.database.sqlite.SQLiteOpenHelper
        public void onCreate(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS deleted_keys(did INTEGER NOT NULL,mid INTEGER NOT NULL,ts INTEGER NOT NULL,PRIMARY KEY(did, mid))");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_deleted_ts ON deleted_keys(ts)");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_deleted_did ON deleted_keys(did)");
            db.execSQL("CREATE TABLE IF NOT EXISTS message_edits(did INTEGER NOT NULL,mid INTEGER NOT NULL,ver INTEGER NOT NULL,date INTEGER NOT NULL,data BLOB NOT NULL,PRIMARY KEY(did, mid, ver))");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_edits_did_mid ON message_edits(did, mid)");
            db.execSQL("CREATE TABLE IF NOT EXISTS exception_users(did INTEGER NOT NULL,exception_reading INTEGER DEFAULT 0 NOT NULL,exception_typing INTEGER DEFAULT 0 NOT NULL,exception_filter INTEGER DEFAULT 0 NOT NULL,exception_deleted INTEGER DEFAULT 0 NOT NULL,PRIMARY KEY(did))");
            db.execSQL("CREATE TABLE IF NOT EXISTS regex_filters(regex TEXT NOT NULL,PRIMARY KEY(regex))");
            db.execSQL("CREATE TABLE IF NOT EXISTS shadowban_users(user_id INTEGER PRIMARY KEY,hide_dialog INTEGER DEFAULT 1,hide_in_groups INTEGER DEFAULT 1,added_ts INTEGER NOT NULL)");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_shadowban_added_ts ON shadowban_users(added_ts)");
            db.execSQL("CREATE TABLE IF NOT EXISTS read_events(did INTEGER NOT NULL, max_id INTEGER NOT NULL, date INTEGER NOT NULL, PRIMARY KEY(did, max_id))");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_read_events_did ON read_events(did)");
            db.execSQL("CREATE TABLE IF NOT EXISTS last_online_users(user_id INTEGER PRIMARY KEY, online_ts INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE IF NOT EXISTS one_time_media(did INTEGER NOT NULL, mid INTEGER NOT NULL, ttl INTEGER NOT NULL, media_blob BLOB, ts INTEGER NOT NULL, PRIMARY KEY(did, mid))");
            db.execSQL("CREATE TABLE IF NOT EXISTS chat_visits(did INTEGER PRIMARY KEY, title TEXT, username TEXT, last_visit INTEGER NOT NULL, visit_count INTEGER NOT NULL DEFAULT 1)");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_chat_visits_ts ON chat_visits(last_visit)");
            db.execSQL("CREATE TABLE IF NOT EXISTS mention_logs(id INTEGER PRIMARY KEY AUTOINCREMENT, did INTEGER NOT NULL, mid INTEGER NOT NULL, sender_id INTEGER NOT NULL, sender_name TEXT, chat_title TEXT, msg_text TEXT, date INTEGER NOT NULL, UNIQUE(did, mid))");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_mentions_date ON mention_logs(date)");
            db.execSQL("CREATE TABLE IF NOT EXISTS chat_stats(did INTEGER NOT NULL, sender_id INTEGER NOT NULL, sender_name TEXT, msg_count INTEGER NOT NULL DEFAULT 0, media_count INTEGER NOT NULL DEFAULT 0, spam_hits INTEGER NOT NULL DEFAULT 0, last_date INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(did, sender_id))");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_chat_stats_did ON chat_stats(did, msg_count)");
        }

        @Override // android.database.sqlite.SQLiteOpenHelper
        public void onOpen(SQLiteDatabase db) {
            super.onOpen(db);
            onCreate(db);
            ensureColumns(db);
        }

        private void ensureColumns(SQLiteDatabase db) {
            try {
                db.execSQL("ALTER TABLE exception_users ADD COLUMN exception_filter INTEGER DEFAULT 0 NOT NULL");
            } catch (Exception ignore) {}
            try {
                db.execSQL("ALTER TABLE exception_users ADD COLUMN exception_deleted INTEGER DEFAULT 0 NOT NULL");
            } catch (Exception ignore) {}
        }

        @Override // android.database.sqlite.SQLiteOpenHelper
        public void onUpgrade(SQLiteDatabase db, int oldV, int newV) {
            if (oldV < 3) {
                db.execSQL("DROP TABLE IF EXISTS message_edits");
                db.execSQL("CREATE TABLE IF NOT EXISTS message_edits(did INTEGER NOT NULL,mid INTEGER NOT NULL,ver INTEGER NOT NULL,date INTEGER NOT NULL,data BLOB NOT NULL,PRIMARY KEY(did, mid, ver))");
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_edits_did_mid ON message_edits(did, mid)");
            }
            if (oldV < 4) {
                db.execSQL("CREATE TABLE IF NOT EXISTS exception_users(did INTEGER NOT NULL,exception_reading INTEGER DEFAULT 0 NOT NULL,exception_typing INTEGER DEFAULT 0 NOT NULL,PRIMARY KEY(did))");
            }
            if (oldV < 7) {
                db.execSQL("CREATE TABLE IF NOT EXISTS regex_filters(regex TEXT NOT NULL,PRIMARY KEY(regex))");
            }
            if (oldV < 8) {
                db.execSQL("CREATE TABLE IF NOT EXISTS shadowban_users(user_id INTEGER PRIMARY KEY,hide_dialog INTEGER DEFAULT 1,hide_in_groups INTEGER DEFAULT 1,added_ts INTEGER NOT NULL)");
            }
            if (oldV < 9) {
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_deleted_ts ON deleted_keys(ts)");
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_deleted_did ON deleted_keys(did)");
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_edits_did_mid ON message_edits(did, mid)");
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_shadowban_added_ts ON shadowban_users(added_ts)");
            }
            if (oldV < 10) {
                db.execSQL("CREATE TABLE IF NOT EXISTS read_events(did INTEGER NOT NULL, max_id INTEGER NOT NULL, date INTEGER NOT NULL, PRIMARY KEY(did, max_id))");
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_read_events_did ON read_events(did)");
            }
            if (oldV < 11) {
                db.execSQL("CREATE TABLE IF NOT EXISTS last_online_users(user_id INTEGER PRIMARY KEY, online_ts INTEGER NOT NULL)");
            }
            if (oldV < 12) {
                try {
                    db.execSQL("ALTER TABLE exception_users ADD COLUMN exception_filter INTEGER DEFAULT 0 NOT NULL");
                } catch (Exception ignore) {}
            }
            if (oldV < 13) {
                try {
                    db.execSQL("ALTER TABLE exception_users ADD COLUMN exception_filter INTEGER DEFAULT 0 NOT NULL");
                } catch (Exception ignore) {}
            }
            if (oldV < 14) {
                try {
                    db.execSQL("ALTER TABLE exception_users ADD COLUMN exception_deleted INTEGER DEFAULT 0 NOT NULL");
                } catch (Exception ignore) {}
            }
        }

        @Override // android.database.sqlite.SQLiteOpenHelper
        public void onDowngrade(SQLiteDatabase db, int oldV, int newV) {
            Main.log("ReExteraDb: downgrade from %d to %d", oldV, newV);
            onCreate(db);
            ensureColumns(db);
        }
    }

    private void loadOneTimeTtlCache() {
        Cursor c = null;
        try {
            SQLiteDatabase db = this.helper.getReadableDatabase();
            c = db.rawQuery("SELECT did, mid, ttl FROM one_time_media", null);
            while (c.moveToNext()) {
                long did = c.getLong(0);
                int mid = c.getInt(1);
                int ttl = c.getInt(2);
                if (ttl > 0) {
                    oneTimeTtlCache.put(did + ":" + mid, ttl);
                }
            }
        } catch (Throwable t) {
            Main.log("loadOneTimeTtlCache error: %s", t.getMessage());
        } finally {
            if (c != null) {
                try { c.close(); } catch (Throwable ignored) {}
            }
        }
    }

    public int getOneTimeTtl(long did, int mid) {
        if (did == 0 || mid <= 0) {
            return 0;
        }
        Integer v = oneTimeTtlCache.get(did + ":" + mid);
        return v != null ? v : 0;
    }

    public void saveOneTimeMedia(final long did, final int mid, final int ttl, final TLRPC.MessageMedia media) {
        if (did == 0 || mid <= 0 || ttl <= 0) {
            return;
        }
        oneTimeTtlCache.put(did + ":" + mid, ttl);
        byte[] blob = null;
        if (media != null && !(media.photo instanceof TLRPC.TL_photoEmpty) && !(media.document instanceof TLRPC.TL_documentEmpty)) {
            try {
                SerializedData sd = new SerializedData(media.getObjectSize());
                media.serializeToStream(sd);
                blob = sd.toByteArray();
                sd.cleanup();
            } catch (Throwable t) {
                Main.log("saveOneTimeMedia serialize error: %s", t.getMessage());
            }
        }
        final byte[] finalBlob = blob;
        this.dbHandler.post(() -> {
            try {
                SQLiteDatabase db = this.helper.getWritableDatabase();
                ContentValues cv = new ContentValues();
                cv.put("did", did);
                cv.put("mid", mid);
                cv.put("ttl", ttl);
                if (finalBlob != null) {
                    cv.put("media_blob", finalBlob);
                }
                cv.put("ts", System.currentTimeMillis());
                if (finalBlob != null) {
                    db.insertWithOnConflict("one_time_media", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
                } else {
                    int updated = db.update("one_time_media", cv, "did=? AND mid=?", new String[]{String.valueOf(did), String.valueOf(mid)});
                    if (updated == 0) {
                        db.insertWithOnConflict("one_time_media", null, cv, SQLiteDatabase.CONFLICT_IGNORE);
                    }
                }
            } catch (Throwable t) {
                Main.log("saveOneTimeMedia db error: %s", t.getMessage());
            }
        });
    }

    public TLRPC.MessageMedia getSavedOneTimeMediaSync(long did, int mid) {
        if (did == 0 || mid <= 0) {
            return null;
        }
        Cursor c = null;
        try {
            SQLiteDatabase db = this.helper.getReadableDatabase();
            c = db.rawQuery("SELECT media_blob FROM one_time_media WHERE did=? AND mid=? LIMIT 1", new String[]{String.valueOf(did), String.valueOf(mid)});
            if (c.moveToFirst()) {
                byte[] blob = c.getBlob(0);
                if (blob != null && blob.length > 4) {
                    SerializedData sd = new SerializedData(blob);
                    int constructor = sd.readInt32(false);
                    TLRPC.MessageMedia media = TLRPC.MessageMedia.TLdeserialize(sd, constructor, false);
                    sd.cleanup();
                    if (media != null && !(media.photo instanceof TLRPC.TL_photoEmpty) && !(media.document instanceof TLRPC.TL_documentEmpty)) {
                        media.ttl_seconds = 0;
                        return media;
                    }
                }
            }
        } catch (Throwable t) {
            Main.log("getSavedOneTimeMediaSync error: %s", t.getMessage());
        } finally {
            if (c != null) {
                try { c.close(); } catch (Throwable ignored) {}
            }
        }
        return null;
    }

    public void recordChatVisitAsync(final long did, final String title, final String username) {
        if (did == 0 || !Settings.getTrackChatVisits()) {
            return;
        }
        final long now = System.currentTimeMillis();
        final String safeTitle = title != null ? title : "";
        final String safeUser = username != null ? username : "";
        this.dbHandler.post(() -> {
            try {
                SQLiteDatabase db = this.helper.getWritableDatabase();
                db.execSQL(
                        "INSERT INTO chat_visits(did, title, username, last_visit, visit_count) VALUES(?, ?, ?, ?, 1) " +
                        "ON CONFLICT(did) DO UPDATE SET title=CASE WHEN excluded.title != '' THEN excluded.title ELSE chat_visits.title END, " +
                        "username=CASE WHEN excluded.username != '' THEN excluded.username ELSE chat_visits.username END, " +
                        "last_visit=excluded.last_visit, visit_count=chat_visits.visit_count + 1",
                        new Object[]{did, safeTitle, safeUser, now}
                );
            } catch (Throwable t) {
                Main.log("recordChatVisitAsync error: %s", t.getMessage());
            }
        });
    }

    public List<ChatVisitEntry> getChatVisitsSync(int limit) {
        List<ChatVisitEntry> list = new ArrayList<>();
        Cursor c = null;
        try {
            SQLiteDatabase db = this.helper.getReadableDatabase();
            c = db.rawQuery("SELECT did, title, username, last_visit, visit_count FROM chat_visits ORDER BY last_visit DESC LIMIT ?", new String[]{String.valueOf(limit)});
            while (c.moveToNext()) {
                list.add(new ChatVisitEntry(c.getLong(0), c.getString(1), c.getString(2), c.getLong(3), c.getInt(4)));
            }
        } catch (Throwable t) {
            Main.log("getChatVisitsSync error: %s", t.getMessage());
        } finally {
            if (c != null) {
                try { c.close(); } catch (Throwable ignored) {}
            }
        }
        return list;
    }

    public void clearChatVisitsAsync() {
        this.dbHandler.post(() -> {
            try {
                this.helper.getWritableDatabase().delete("chat_visits", null, null);
            } catch (Throwable t) {
                Main.log("clearChatVisitsAsync error: %s", t.getMessage());
            }
        });
    }

    public void deleteChatVisitAsync(final long did) {
        this.dbHandler.post(() -> {
            try {
                this.helper.getWritableDatabase().delete("chat_visits", "did = ?", new String[]{String.valueOf(did)});
            } catch (Throwable t) {
                Main.log("deleteChatVisitAsync error: %s", t.getMessage());
            }
        });
    }

    public void recordMentionAsync(final long did, final int mid, final long senderId, final String senderName, final String chatTitle, final String msgText, final int date) {
        if (did == 0 || mid <= 0 || !Settings.getTrackMentions()) {
            return;
        }
        final String sName = senderName != null ? senderName : "";
        final String cTitle = chatTitle != null ? chatTitle : "";
        final String preview = msgText != null ? (msgText.length() > 280 ? msgText.substring(0, 277) + "..." : msgText) : "";
        this.dbHandler.post(() -> {
            try {
                SQLiteDatabase db = this.helper.getWritableDatabase();
                ContentValues cv = new ContentValues();
                cv.put("did", did);
                cv.put("mid", mid);
                cv.put("sender_id", senderId);
                cv.put("sender_name", sName);
                cv.put("chat_title", cTitle);
                cv.put("msg_text", preview);
                cv.put("date", date);
                db.insertWithOnConflict("mention_logs", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
            } catch (Throwable t) {
                Main.log("recordMentionAsync error: %s", t.getMessage());
            }
        });
    }

    public List<MentionEntry> getMentionsSync(int limit) {
        List<MentionEntry> list = new ArrayList<>();
        Cursor c = null;
        try {
            SQLiteDatabase db = this.helper.getReadableDatabase();
            c = db.rawQuery("SELECT did, mid, sender_id, sender_name, chat_title, msg_text, date FROM mention_logs ORDER BY date DESC, id DESC LIMIT ?", new String[]{String.valueOf(limit)});
            while (c.moveToNext()) {
                list.add(new MentionEntry(c.getLong(0), c.getInt(1), c.getLong(2), c.getString(3), c.getString(4), c.getString(5), c.getInt(6)));
            }
        } catch (Throwable t) {
            Main.log("getMentionsSync error: %s", t.getMessage());
        } finally {
            if (c != null) {
                try { c.close(); } catch (Throwable ignored) {}
            }
        }
        return list;
    }

    public void clearMentionsAsync() {
        this.dbHandler.post(() -> {
            try {
                this.helper.getWritableDatabase().delete("mention_logs", null, null);
            } catch (Throwable t) {
                Main.log("clearMentionsAsync error: %s", t.getMessage());
            }
        });
    }

    public void recordChatMessageStatAsync(final long did, final long senderId, final String senderName, final boolean hasMedia, final String text, final int date) {
        if (did == 0 || senderId == 0 || !Settings.getTrackChatStats()) {
            return;
        }
        int spamInc = 0;
        String key = did + ":" + senderId;
        SpamState st = spamStateMap.get(key);
        long nowMs = System.currentTimeMillis();
        if (st == null) {
            st = new SpamState();
            st.windowStartMs = nowMs;
            st.burstCount = 1;
            st.lastText = text != null ? text.trim() : "";
            st.repeatCount = 1;
            spamStateMap.put(key, st);
        } else {
            synchronized (st) {
                if (nowMs - st.windowStartMs <= 5000L) {
                    st.burstCount++;
                    if (st.burstCount >= 4) {
                        spamInc = 1;
                    }
                } else {
                    st.windowStartMs = nowMs;
                    st.burstCount = 1;
                }
                String norm = text != null ? text.trim() : "";
                if (!norm.isEmpty() && norm.equalsIgnoreCase(st.lastText)) {
                    st.repeatCount++;
                    if (st.repeatCount >= 3) {
                        spamInc = 1;
                    }
                } else {
                    st.lastText = norm;
                    st.repeatCount = 1;
                }
            }
        }
        final int finalSpam = spamInc;
        final int mediaInc = hasMedia ? 1 : 0;
        final String safeName = senderName != null ? senderName : "";
        this.dbHandler.post(() -> {
            try {
                SQLiteDatabase db = this.helper.getWritableDatabase();
                db.execSQL(
                        "INSERT INTO chat_stats(did, sender_id, sender_name, msg_count, media_count, spam_hits, last_date) VALUES(?, ?, ?, 1, ?, ?, ?) " +
                        "ON CONFLICT(did, sender_id) DO UPDATE SET " +
                        "sender_name=CASE WHEN excluded.sender_name != '' THEN excluded.sender_name ELSE chat_stats.sender_name END, " +
                        "msg_count=chat_stats.msg_count + 1, " +
                        "media_count=chat_stats.media_count + excluded.media_count, " +
                        "spam_hits=chat_stats.spam_hits + excluded.spam_hits, " +
                        "last_date=MAX(chat_stats.last_date, excluded.last_date)",
                        new Object[]{did, senderId, safeName, mediaInc, finalSpam, date}
                );
            } catch (Throwable t) {
                Main.log("recordChatMessageStatAsync error: %s", t.getMessage());
            }
        });
    }

    public List<ChatStatEntry> getTopSendersSync(long did, int limit) {
        List<ChatStatEntry> list = new ArrayList<>();
        Cursor c = null;
        try {
            SQLiteDatabase db = this.helper.getReadableDatabase();
            if (did != 0) {
                c = db.rawQuery(
                        "SELECT did, sender_id, sender_name, msg_count, media_count, spam_hits, last_date FROM chat_stats WHERE did=? ORDER BY msg_count DESC LIMIT ?",
                        new String[]{String.valueOf(did), String.valueOf(limit)}
                );
            } else {
                c = db.rawQuery(
                        "SELECT 0, sender_id, MAX(sender_name), SUM(msg_count), SUM(media_count), SUM(spam_hits), MAX(last_date) FROM chat_stats GROUP BY sender_id ORDER BY SUM(msg_count) DESC LIMIT ?",
                        new String[]{String.valueOf(limit)}
                );
            }
            while (c.moveToNext()) {
                list.add(new ChatStatEntry(c.getLong(0), c.getLong(1), c.getString(2), c.getInt(3), c.getInt(4), c.getInt(5), c.getInt(6)));
            }
        } catch (Throwable t) {
            Main.log("getTopSendersSync error: %s", t.getMessage());
        } finally {
            if (c != null) {
                try { c.close(); } catch (Throwable ignored) {}
            }
        }
        return list;
    }

    public List<DialogStatEntry> getTopDialogsSync(int limit) {
        List<DialogStatEntry> list = new ArrayList<>();
        Cursor c = null;
        try {
            SQLiteDatabase db = this.helper.getReadableDatabase();
            c = db.rawQuery(
                    "SELECT did, SUM(msg_count), SUM(media_count), SUM(spam_hits), COUNT(DISTINCT sender_id) FROM chat_stats GROUP BY did ORDER BY SUM(msg_count) DESC LIMIT ?",
                    new String[]{String.valueOf(limit)}
            );
            while (c.moveToNext()) {
                list.add(new DialogStatEntry(c.getLong(0), c.getInt(1), c.getInt(2), c.getInt(3), c.getInt(4)));
            }
        } catch (Throwable t) {
            Main.log("getTopDialogsSync error: %s", t.getMessage());
        } finally {
            if (c != null) {
                try { c.close(); } catch (Throwable ignored) {}
            }
        }
        return list;
    }

    public void clearChatStatsAsync(final long did) {
        this.dbHandler.post(new Runnable() {
            @Override
            public void run() {
                try {
                    SQLiteDatabase db = helper.getWritableDatabase();
                    if (did != 0) {
                        db.delete("chat_stats", "did=?", new String[]{String.valueOf(did)});
                    } else {
                        db.delete("chat_stats", null, null);
                    }
                } catch (Throwable t) {
                    Main.log("clearChatStatsAsync error: %s", t.getMessage());
                }
            }
        });
    }

    public static final class PruneResult {
        public int oneTimeDeleted;
        public int editsDeleted;
        public int mentionsDeleted;
        public int visitsDeleted;
        public boolean vacuumed;
        public long bytesBefore;
        public long bytesAfter;

        public int totalDeleted() {
            return oneTimeDeleted + editsDeleted + mentionsDeleted + visitsDeleted;
        }
    }

    public interface PruneCallback {
        void onComplete(PruneResult result);
    }

    public long getDatabaseSizeBytes() {
        long total = 0L;
        try {
            SQLiteDatabase db = this.helper.getReadableDatabase();
            String path = db != null ? db.getPath() : null;
            if (path != null && !path.isEmpty()) {
                File f = new File(path);
                if (f.exists() && f.isFile()) total += f.length();
                File wal = new File(path + "-wal");
                if (wal.exists() && wal.isFile()) total += wal.length();
                File shm = new File(path + "-shm");
                if (shm.exists() && shm.isFile()) total += shm.length();
            }
        } catch (Throwable ignored) {}
        return total;
    }

    /**
     * Deletes expired records (including large BLOBs) from one_time_media, message_edits,
     * mention_logs, and chat_visits, then runs WAL checkpoint + VACUUM when needed.
     * Safe to invoke from the background dbHandler thread.
     */
    public PruneResult pruneOldRecords(int retentionDays, boolean allowVacuum) {
        PruneResult res = new PruneResult();
        res.bytesBefore = getDatabaseSizeBytes();
        if (retentionDays <= 0) {
            res.bytesAfter = res.bytesBefore;
            return res;
        }
        long nowMs = System.currentTimeMillis();
        long cutoffMs = nowMs - TimeUnit.DAYS.toMillis(retentionDays);
        long cutoffSec = cutoffMs / 1000L;
        try {
            SQLiteDatabase db = this.helper.getWritableDatabase();
            db.beginTransaction();
            try {
                res.oneTimeDeleted = db.delete("one_time_media", "ts > 0 AND ts < ?", new String[]{String.valueOf(cutoffMs)});
                res.editsDeleted = db.delete(
                        "message_edits",
                        "(date >= 10000000000 AND date < ?) OR (date > 0 AND date < 10000000000 AND date < ?)",
                        new String[]{String.valueOf(cutoffMs), String.valueOf(cutoffSec)}
                );
                res.mentionsDeleted = db.delete("mention_logs", "date > 0 AND date < ?", new String[]{String.valueOf(cutoffSec)});
                res.visitsDeleted = db.delete("chat_visits", "last_visit > 0 AND last_visit < ?", new String[]{String.valueOf(cutoffMs)});
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }

            if (res.oneTimeDeleted > 0) {
                oneTimeTtlCache.clear();
                loadOneTimeTtlCache();
            }

            boolean shouldVacuum = allowVacuum && res.totalDeleted() > 0;
            if (!shouldVacuum && allowVacuum) {
                Cursor fc = null;
                try {
                    fc = db.rawQuery("PRAGMA freelist_count", null);
                    if (fc.moveToFirst() && fc.getInt(0) >= 64) {
                        shouldVacuum = true;
                    }
                } catch (Throwable ignored) {
                } finally {
                    if (fc != null) {
                        try { fc.close(); } catch (Throwable ignored) {}
                    }
                }
            }
            if (shouldVacuum) {
                try {
                    Cursor cp = db.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null);
                    if (cp != null) cp.close();
                } catch (Throwable ignored) {}
                try {
                    db.execSQL("VACUUM");
                    res.vacuumed = true;
                } catch (Throwable t) {
                    Main.log("pruneOldRecords VACUUM error: %s", t.getMessage());
                }
            }
            res.bytesAfter = getDatabaseSizeBytes();
            Main.log("pruneOldRecords(%dd): ot=%d edits=%d mentions=%d visits=%d vacuum=%s (%d -> %d B)",
                    retentionDays, res.oneTimeDeleted, res.editsDeleted, res.mentionsDeleted, res.visitsDeleted,
                    res.vacuumed, res.bytesBefore, res.bytesAfter);
        } catch (Throwable t) {
            Main.log("pruneOldRecords error: %s", t.getMessage());
            res.bytesAfter = getDatabaseSizeBytes();
        }
        return res;
    }

    public void pruneOldRecordsAsync(final int retentionDays, final boolean allowVacuum, final PruneCallback callback) {
        this.dbHandler.post(new Runnable() {
            @Override
            public void run() {
                final PruneResult r = pruneOldRecords(retentionDays, allowVacuum);
                if (callback != null) {
                    org.telegram.messenger.AndroidUtilities.runOnUIThread(new Runnable() {
                        @Override
                        public void run() {
                            callback.onComplete(r);
                        }
                    });
                }
            }
        });
    }

    public void scheduleStartupPrune() {
        final int days = Settings.getAutoPruneDays();
        if (days <= 0) {
            return;
        }
        this.dbHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                pruneOldRecords(days, true);
            }
        }, 4000L);
    }

    /**
     * Exports user configuration tables (exception_users, regex_filters, shadowban_users) into JSON
     * for unified TEStgram backup files (.json / .stgram).
     */
    public org.json.JSONObject exportConfigTablesJson() {
        org.json.JSONObject out = new org.json.JSONObject();
        try {
            SQLiteDatabase db = this.helper.getReadableDatabase();

            org.json.JSONArray excArr = new org.json.JSONArray();
            Cursor c1 = null;
            try {
                c1 = db.rawQuery("SELECT did, exception_reading, exception_typing, exception_filter, exception_deleted FROM exception_users", null);
                while (c1.moveToNext()) {
                    org.json.JSONObject o = new org.json.JSONObject();
                    o.put("did", c1.getLong(0));
                    o.put("reading", c1.getInt(1));
                    o.put("typing", c1.getInt(2));
                    o.put("filter", c1.getInt(3));
                    o.put("deleted", c1.getInt(4));
                    excArr.put(o);
                }
            } finally {
                if (c1 != null) { try { c1.close(); } catch (Throwable ignored) {} }
            }
            out.put("exception_users", excArr);

            org.json.JSONArray regArr = new org.json.JSONArray();
            Cursor c2 = null;
            try {
                c2 = db.rawQuery("SELECT regex FROM regex_filters", null);
                while (c2.moveToNext()) {
                    String rx = c2.getString(0);
                    if (rx != null && !rx.isEmpty()) {
                        regArr.put(rx);
                    }
                }
            } finally {
                if (c2 != null) { try { c2.close(); } catch (Throwable ignored) {} }
            }
            out.put("regex_filters", regArr);

            org.json.JSONArray sbArr = new org.json.JSONArray();
            Cursor c3 = null;
            try {
                c3 = db.rawQuery("SELECT user_id, hide_dialog, hide_in_groups, added_ts FROM shadowban_users", null);
                while (c3.moveToNext()) {
                    org.json.JSONObject o = new org.json.JSONObject();
                    o.put("user_id", c3.getLong(0));
                    o.put("hide_dialog", c3.getInt(1));
                    o.put("hide_in_groups", c3.getInt(2));
                    o.put("added_ts", c3.getLong(3));
                    sbArr.put(o);
                }
            } finally {
                if (c3 != null) { try { c3.close(); } catch (Throwable ignored) {} }
            }
            out.put("shadowban_users", sbArr);
        } catch (Throwable t) {
            Main.log("exportConfigTablesJson error: %s", t.getMessage());
        }
        return out;
    }

    /**
     * Imports exception_users, regex_filters, and shadowban_users from a unified TEStgram backup JSON.
     */
    public int importConfigTablesJson(org.json.JSONObject dbObj) {
        if (dbObj == null) {
            return 0;
        }
        int restored = 0;
        try {
            SQLiteDatabase db = this.helper.getWritableDatabase();
            db.beginTransaction();
            try {
                org.json.JSONArray excArr = dbObj.optJSONArray("exception_users");
                if (excArr != null) {
                    for (int i = 0; i < excArr.length(); i++) {
                        org.json.JSONObject o = excArr.optJSONObject(i);
                        if (o == null) continue;
                        long did = o.optLong("did", 0L);
                        if (did == 0L) continue;
                        ContentValues cv = new ContentValues();
                        cv.put("did", did);
                        cv.put("exception_reading", o.optInt("reading", 0));
                        cv.put("exception_typing", o.optInt("typing", 0));
                        cv.put("exception_filter", o.optInt("filter", 0));
                        cv.put("exception_deleted", o.optInt("deleted", 0));
                        db.insertWithOnConflict("exception_users", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
                        restored++;
                    }
                }
                org.json.JSONArray regArr = dbObj.optJSONArray("regex_filters");
                if (regArr != null) {
                    for (int i = 0; i < regArr.length(); i++) {
                        String rx = regArr.optString(i, "");
                        if (rx == null || rx.isEmpty()) continue;
                        ContentValues cv = new ContentValues();
                        cv.put("regex", rx);
                        db.insertWithOnConflict("regex_filters", null, cv, SQLiteDatabase.CONFLICT_IGNORE);
                        restored++;
                    }
                }
                org.json.JSONArray sbArr = dbObj.optJSONArray("shadowban_users");
                if (sbArr != null) {
                    for (int i = 0; i < sbArr.length(); i++) {
                        org.json.JSONObject o = sbArr.optJSONObject(i);
                        if (o == null) continue;
                        long uid = o.optLong("user_id", 0L);
                        if (uid <= 0L) continue;
                        ContentValues cv = new ContentValues();
                        cv.put("user_id", uid);
                        cv.put("hide_dialog", o.optInt("hide_dialog", 1));
                        cv.put("hide_in_groups", o.optInt("hide_in_groups", 1));
                        cv.put("added_ts", o.optLong("added_ts", System.currentTimeMillis()));
                        db.insertWithOnConflict("shadowban_users", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
                        restored++;
                    }
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
            synchronized (exceptionCacheLock) {
                exceptionCacheLoaded = false;
                exceptionCache.clear();
            }
            filterExceptionsCache.clear();
            deletedExceptionsCache.clear();
        } catch (Throwable t) {
            Main.log("importConfigTablesJson error: %s", t.getMessage());
        }
        return restored;
    }
}
