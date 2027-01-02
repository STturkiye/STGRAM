package ni.shikatu.re_extera.settings;

import android.content.SharedPreferences;
import ni.shikatu.re_extera.Main;

public final class Settings {
    public static final String PREFS_NAME = "re_extera";
    private static volatile SharedPreferences cachedPrefs;

    private Settings() {
    }

    public enum SendSilence {
        NO(0),
        YES(1),
        ONLY_WITH_GHOST(2);

        private final int type;

        SendSilence(int type) {
            this.type = type;
        }

        public int getType() {
            return this.type;
        }

        public static SendSilence getValue(int value) {
            for (SendSilence s : values()) {
                if (s.type == value) {
                    return s;
                }
            }
            return NO;
        }
    }

    public enum UseScheduleMode {
        NO(0),
        YES(1),
        ONLY_WITH_GHOST(2);

        private final int type;

        UseScheduleMode(int type) {
            this.type = type;
        }

        public int getType() {
            return this.type;
        }

        public static UseScheduleMode getValue(int value) {
            for (UseScheduleMode s : values()) {
                if (s.type == value) {
                    return s;
                }
            }
            return NO;
        }
    }

    private static SharedPreferences prefs() {
        SharedPreferences sharedPreferences;
        SharedPreferences local = cachedPrefs;
        if (local != null) {
            return local;
        }
        synchronized (Settings.class) {
            if (cachedPrefs == null) {
                cachedPrefs = Main.getApplicationContext().getSharedPreferences(PREFS_NAME, 0);
            }
            sharedPreferences = cachedPrefs;
        }
        return sharedPreferences;
    }

    private static int getInt(String key, int def) {
        return prefs().getInt(key, def);
    }

    private static long getLong(String key, long def) {
        return prefs().getLong(key, def);
    }

    private static String getString(String key, String def) {
        return prefs().getString(key, def);
    }

    private static float getFloat(String key, float def) {
        return prefs().getFloat(key, def);
    }

    private static boolean getBool(String key, boolean def) {
        return prefs().getBoolean(key, def);
    }

    private static void putInt(String key, int value) {
        prefs().edit().putInt(key, value).apply();
    }

    private static void putLong(String key, long value) {
        prefs().edit().putLong(key, value).apply();
    }

    private static void putString(String key, String value) {
        prefs().edit().putString(key, value).apply();
    }

    private static void putFloat(String key, float value) {
        prefs().edit().putFloat(key, value).apply();
    }

    private static void putBool(String key, boolean value) {
        prefs().edit().putBoolean(key, value).apply();
    }

    public static float getChevronPosX() {
        return getFloat("stgram_chevron_pos_x", -1.0f);
    }

    public static float getChevronPosY() {
        return getFloat("stgram_chevron_pos_y", -1.0f);
    }

    public static void setChevronPos(float normX, float normY) {
        putFloat("stgram_chevron_pos_x", normX);
        putFloat("stgram_chevron_pos_y", normY);
    }

    public static float getAtBtnPosX() {
        return getFloat("stgram_at_btn_pos_x", -1.0f);
    }

    public static float getAtBtnPosY() {
        return getFloat("stgram_at_btn_pos_y", -1.0f);
    }

    public static void setAtBtnPos(float normX, float normY) {
        putFloat("stgram_at_btn_pos_x", normX);
        putFloat("stgram_at_btn_pos_y", normY);
    }

    public static float getSnowmanPosX() {
        return getFloat("stgram_snowman_pos_x", -1.0f);
    }

    public static float getSnowmanPosY() {
        return getFloat("stgram_snowman_pos_y", -1.0f);
    }

    public static void setSnowmanPos(float normX, float normY) {
        putFloat("stgram_snowman_pos_x", normX);
        putFloat("stgram_snowman_pos_y", normY);
    }

    // Companion mode: 0 = Snowman + Pony, 1 = Snowman only, 2 = Pony only, 3 = Off (default: Off), 4 = Dual Ponies
    public static int getCompanionMode() {
        return Math.max(0, Math.min(4, getInt("stgram_companion_mode", 3)));
    }

    public static void setCompanionMode(int mode) {
        putInt("stgram_companion_mode", Math.max(0, Math.min(4, mode)));
    }

    // Secondary pony ID for Dual Pony Companion mode (0..5)
    public static int getSecondaryPonyId() {
        int primary = getActivePonyId();
        int sec = Math.max(0, Math.min(5, getInt("stgram_secondary_pony_id", 1)));
        if (sec == primary) {
            sec = (primary + 1) % 6;
        }
        return sec;
    }

    public static void setSecondaryPonyId(int id) {
        putInt("stgram_secondary_pony_id", Math.max(0, Math.min(5, id)));
    }

    public static float getSecondaryPonyPosX() {
        return getFloat("stgram_sec_pony_pos_x", -1.0f);
    }

    public static float getSecondaryPonyPosY() {
        return getFloat("stgram_sec_pony_pos_y", -1.0f);
    }

    public static void setSecondaryPonyPos(float normX, float normY) {
        putFloat("stgram_sec_pony_pos_x", normX);
        putFloat("stgram_sec_pony_pos_y", normY);
    }

    // Wardrobe accessory ID: 0 = None, 1..12 = 12 vector accessories
    public static int getCompanionAccessory() {
        return Math.max(0, Math.min(12, getInt("stgram_companion_accessory", 0)));
    }

    public static void setCompanionAccessory(int accId) {
        putInt("stgram_companion_accessory", Math.max(0, Math.min(12, accId)));
    }

    // Per-character wardrobe accessory override (-1 = use global accessory)
    public static int getPonyAccessory(int ponyId) {
        int v = getInt("stgram_pony_acc_" + ponyId, -1);
        return v < 0 ? getCompanionAccessory() : Math.max(0, Math.min(12, v));
    }

    public static void setPonyAccessory(int ponyId, int accId) {
        putInt("stgram_pony_acc_" + ponyId, Math.max(-1, Math.min(12, accId)));
    }

    // Mood mode: 0 = Automatic Dynamic Mood, 1..16 = Fixed Mood
    public static int getCompanionMoodMode() {
        return Math.max(0, Math.min(16, getInt("stgram_companion_mood_mode", 0)));
    }

    public static void setCompanionMoodMode(int moodMode) {
        putInt("stgram_companion_mood_mode", Math.max(0, Math.min(16, moodMode)));
    }

    // Reaction presentation style:
    // 0 = Full Cartoon (Mime + Speech + Particles + Haptic)
    // 1 = Visual Body Language Only (No Speech Bubbles)
    // 2 = Tap-Only Passive Companion
    // 3 = Quiet / Night / Focus Gentle Mode
    public static int getCompanionReactionStyle() {
        return Math.max(0, Math.min(3, getInt("stgram_companion_reaction_style", 0)));
    }

    public static void setCompanionReactionStyle(int style) {
        putInt("stgram_companion_reaction_style", Math.max(0, Math.min(3, style)));
    }

    // Character scale preset: 0 = Compact (0.78x), 1 = Normal (1.0x), 2 = Large (1.22x)
    public static int getCompanionScalePreset() {
        return Math.max(0, Math.min(2, getInt("stgram_companion_scale_preset", 1)));
    }

    public static void setCompanionScalePreset(int preset) {
        putInt("stgram_companion_scale_preset", Math.max(0, Math.min(2, preset)));
    }

    public static float getCompanionScaleMultiplier() {
        int p = getCompanionScalePreset();
        return p == 0 ? 0.78f : (p == 2 ? 1.22f : 1.0f);
    }

    public static String getCompanionUserNickname() {
        return getString("stgram_companion_nickname", "");
    }

    public static void setCompanionUserNickname(String nick) {
        putString("stgram_companion_nickname", nick != null ? nick.trim() : "");
    }

    // 8-Season + Auto Weather Engine:
    // 0 = Kapali (Off - default), 1 = Kis Kari, 2 = Tipi Firtinasi, 3 = Kiraz Cicegi,
    // 4 = Yaz Ates Bocegi, 5 = Sonbahar Yapragi, 6 = Gece Yagmuru, 7 = Gokkusagi Sisi,
    // 8 = Yildiz Yagmuru, 9 = Zaman Dongulu Otomatik
    public static int getSceneSeason() {
        int raw = getInt("stgram_scene_season", -1);
        if (raw == -1) {
            return (getSnowEffectEnabled() && getWinterChatSceneEnabled()) ? 1 : 0;
        }
        return Math.max(0, Math.min(9, raw));
    }

    public static void setSceneSeason(int season) {
        int clamped = Math.max(0, Math.min(9, season));
        putInt("stgram_scene_season", clamped);
        if (clamped == 1 || clamped == 2) {
            setSnowEffectEnabled(true);
            setWinterChatSceneEnabled(true);
        } else if (clamped == 0) {
            setWinterChatSceneEnabled(false);
        }
    }

    // Performance profile: 0 = Eco / Redmi 9A, 1 = Balanced (default), 2 = Ultra 120Hz
    public static int getScenePerfProfile() {
        return Math.max(0, Math.min(2, getInt("stgram_scene_perf_profile", 1)));
    }

    public static void setScenePerfProfile(int profile) {
        putInt("stgram_scene_perf_profile", Math.max(0, Math.min(2, profile)));
    }

    // Scene particle opacity preset: 0 = 42%, 1 = 68%, 2 = 88% (default), 3 = 100%
    public static int getSceneOpacityPreset() {
        return Math.max(0, Math.min(3, getInt("stgram_scene_opacity_preset", 2)));
    }

    public static void setSceneOpacityPreset(int preset) {
        putInt("stgram_scene_opacity_preset", Math.max(0, Math.min(3, preset)));
    }

    public static float getSceneOpacityFactor() {
        int p = getSceneOpacityPreset();
        return p == 0 ? 0.42f : (p == 1 ? 0.68f : (p == 3 ? 1.0f : 0.88f));
    }

    public static boolean getSceneLowBatteryPause() {
        return getBool("stgram_scene_low_bat_pause", true);
    }

    public static void setSceneLowBatteryPause(boolean v) {
        putBool("stgram_scene_low_bat_pause", v);
    }

    public static boolean getSceneTouchWave() {
        return getBool("stgram_scene_touch_wave", true);
    }

    public static void setSceneTouchWave(boolean v) {
        putBool("stgram_scene_touch_wave", v);
    }

    public static boolean isAnyChatSceneActive() {
        return getSceneSeason() != 0 || getCompanionMode() != 3;
    }

    // ===== Paket 2 (13.2.2.43): Offline AI Memory, Daily Quests, Pomodoro & Arcade High Scores =====
    public static String getCompanionMemoryJson() {
        return getString("stgram_companion_mem_json", "[]");
    }

    public static void setCompanionMemoryJson(String json) {
        putString("stgram_companion_mem_json", json != null ? json : "[]");
    }

    private static int todayDayKey() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        return c.get(java.util.Calendar.YEAR) * 1000 + c.get(java.util.Calendar.DAY_OF_YEAR);
    }

    public static boolean isDailyQuestDone(int questIdx) {
        return getInt("stgram_dquest_" + questIdx + "_day", 0) == todayDayKey();
    }

    public static void markDailyQuestDone(int questIdx) {
        int today = todayDayKey();
        String key = "stgram_dquest_" + questIdx + "_day";
        if (getInt(key, 0) != today) {
            putInt(key, today);
            addPonyBondXp(getActivePonyId(), 15);
        }
    }

    public static boolean isDailyChestClaimedToday() {
        return getInt("stgram_daily_chest_day", 0) == todayDayKey();
    }

    public static void claimDailyChestToday() {
        putInt("stgram_daily_chest_day", todayDayKey());
        markDailyQuestDone(2);
    }

    // gameId: 0 = Snowball Star Target, 1 = 15s Sweep Rush, 2 = Word Chain Streak, 3 = Fast Math Duel
    public static int getArcadeHighScore(int gameId) {
        return Math.max(0, getInt("stgram_arcade_hi_" + gameId, 0));
    }

    public static boolean recordArcadeScore(int gameId, int score) {
        markDailyQuestDone(1);
        int prev = getArcadeHighScore(gameId);
        if (score > prev) {
            putInt("stgram_arcade_hi_" + gameId, score);
            return true;
        }
        return false;
    }

    public static long getPomodoroEndMs() {
        return getLong("stgram_pomodoro_end_ms", 0L);
    }

    public static boolean isPomodoroBreakPhase() {
        return getBool("stgram_pomodoro_is_break", false);
    }

    public static void setPomodoroState(long endMs, boolean isBreak) {
        putLong("stgram_pomodoro_end_ms", Math.max(0L, endMs));
        putBool("stgram_pomodoro_is_break", isBreak);
    }

    // ===== 13.2.2.44: Multi-Account Human-in-the-Loop Daily Routine Manager =====
    public static String getDailyRoutinesJson() {
        return getString("stgram_daily_routines_json", "[]");
    }

    public static void setDailyRoutinesJson(String json) {
        putString("stgram_daily_routines_json", json != null ? json : "[]");
    }

    public static boolean getRoutineOverlayEnabled() {
        return getBool("stgram_routine_overlay_enabled", false);
    }

    public static void setRoutineOverlayEnabled(boolean enabled) {
        putBool("stgram_routine_overlay_enabled", enabled);
    }

    // ===== 13.2.2.46 Paket 3 Cilalar: Customizable Shake Gesture Action =====
    public static int getShakeGestureAction() {
        return getInt("stgram_shake_gesture_action", 0);
    }

    public static void setShakeGestureAction(int action) {
        putInt("stgram_shake_gesture_action", action);
    }

    // ===== 13.2.2.47 Paket 4: Privacy, Crypto & Media Safety =====
    public static boolean getClipboardAutoClearEnabled() {
        return getBool("stgram_clip_autoclear_enabled", false);
    }

    public static void setClipboardAutoClearEnabled(boolean enabled) {
        putBool("stgram_clip_autoclear_enabled", enabled);
    }

    // ===== 13.2.2.48 Paket 5: Search Templates, Local Notification History & Accessibility =====
    public static String getSearchTemplatesJson() {
        return getString("stgram_search_templates_json", "[]");
    }

    public static void setSearchTemplatesJson(String json) {
        putString("stgram_search_templates_json", json != null ? json : "[]");
    }

    public static boolean getNotifHistoryEnabled() {
        return getBool("stgram_notif_history_enabled", false);
    }

    public static void setNotifHistoryEnabled(boolean enabled) {
        putBool("stgram_notif_history_enabled", enabled);
    }

    public static String getNotifHistoryJson() {
        return getString("stgram_notif_history_json", "[]");
    }

    public static void setNotifHistoryJson(String json) {
        putString("stgram_notif_history_json", json != null ? json : "[]");
    }

    public static boolean getReduceAnimations() {
        return getBool("stgram_reduce_animations", false);
    }

    public static void setReduceAnimations(boolean enabled) {
        putBool("stgram_reduce_animations", enabled);
    }

    // ===== 13.2.2.51: Categorized Message Templates & Snippet Vault =====
    public static String getMsgTemplatesJson() {
        return getString("stgram_msg_templates_json", "[]");
    }

    public static void setMsgTemplatesJson(String json) {
        putString("stgram_msg_templates_json", json != null ? json : "[]");
    }

    // ===== 13.2.2.53: Active URL Safety Open Prompt (default OFF) =====
    public static boolean getUrlSafetyPromptEnabled() {
        return getBool("stgram_url_safety_prompt", false);
    }

    public static void setUrlSafetyPromptEnabled(boolean enabled) {
        putBool("stgram_url_safety_prompt", enabled);
    }

    // ===== 13.2.2.44 Paket 3: Local IF-THEN Automation Rule Engine =====
    public static boolean getAutomationEnabled() {
        return getBool("stgram_auto_rules_enabled", false);
    }

    public static void setAutomationEnabled(boolean enabled) {
        putBool("stgram_auto_rules_enabled", enabled);
    }

    public static String getAutomationRulesJson() {
        return getString("stgram_auto_rules_json", "[]");
    }

    public static void setAutomationRulesJson(String json) {
        putString("stgram_auto_rules_json", json != null ? json : "[]");
    }

    public static String getAutomationLogJson() {
        return getString("stgram_auto_log_json", "[]");
    }

    public static void setAutomationLogJson(String json) {
        putString("stgram_auto_log_json", json != null ? json : "[]");
    }

    // Active pony character ID (0..5)
    public static int getActivePonyId() {
        return Math.max(0, Math.min(5, getInt("stgram_active_pony_id", 0)));
    }

    public static void setActivePonyId(int id) {
        putInt("stgram_active_pony_id", Math.max(0, Math.min(5, id)));
    }

    public static boolean getCompanionSpeechBubbles() {
        return getBool("stgram_companion_speech", true);
    }

    public static void setCompanionSpeechBubbles(boolean enabled) {
        putBool("stgram_companion_speech", enabled);
    }

    public static float getPonyPosX() {
        return getFloat("stgram_pony_pos_x", -1.0f);
    }

    public static float getPonyPosY() {
        return getFloat("stgram_pony_pos_y", -1.0f);
    }

    public static void setPonyPos(float normX, float normY) {
        putFloat("stgram_pony_pos_x", normX);
        putFloat("stgram_pony_pos_y", normY);
    }

    public static int getPonyBondXp(int id) {
        return Math.max(0, getInt("stgram_pony_xp_" + id, 0));
    }

    public static int addPonyBondXp(int id, int delta) {
        int next = Math.max(0, Math.min(5000, getPonyBondXp(id) + delta));
        putInt("stgram_pony_xp_" + id, next);
        return next;
    }

    public static boolean getGhostModeEnabledGlobal() {
        return getBool("ghost_mode_enabled", true);
    }

    public static void setGhostModeEnabledGlobal(boolean v) {
        putBool("ghost_mode_enabled", v);
    }

    public static boolean getHideOnline() {
        return getBool("hide_online", true);
    }

    public static void setHideOnline(boolean v) {
        putBool("hide_online", v);
    }

    public static boolean getHideTyping() {
        return getBool("hide_typing", true);
    }

    public static void setHideTyping(boolean v) {
        putBool("hide_typing", v);
    }

    public static boolean getHideReading() {
        return getBool("hide_reading", true);
    }

    public static void setHideReading(boolean v) {
        putBool("hide_reading", v);
    }

    public static boolean getNoReadStories() {
        return getBool("no_read_stories", true);
    }

    public static void setNoReadStories(boolean v) {
        putBool("no_read_stories", v);
    }

    public static boolean getImmediateOffline() {
        return getBool("immediate_offline", true);
    }

    public static void setImmediateOffline(boolean v) {
        putBool("immediate_offline", v);
    }

    public static boolean getReadOnInteract() {
        return getBool("read_on_interact", false);
    }

    public static void setReadOnInteract(boolean v) {
        putBool("read_on_interact", v);
    }

    public static boolean getClientSideRead() {
        return getBool("client_side_read", true);
    }

    public static void setClientSideRead(boolean v) {
        putBool("client_side_read", v);
    }

    public static int getStoryGhostMode() {
        return getInt("story_ghost_mode", 0);
    }

    public static void setStoryGhostMode(int v) {
        putInt("story_ghost_mode", v);
    }

    public static int getSendSilence() {
        return getInt("send_silence", SendSilence.NO.getType());
    }

    public static void setSendSilence(SendSilence value) {
        putInt("send_silence", value.getType());
    }

    public static boolean getHideOnlineLocked() {
        return getBool("hide_online_locked", false);
    }

    public static void setHideOnlineLocked(boolean v) {
        putBool("hide_online_locked", v);
    }

    public static boolean getHideTypingLocked() {
        return getBool("hide_typing_locked", false);
    }

    public static void setHideTypingLocked(boolean v) {
        putBool("hide_typing_locked", v);
    }

    public static boolean getHideReadingLocked() {
        return getBool("hide_reading_locked", false);
    }

    public static void setHideReadingLocked(boolean v) {
        putBool("hide_reading_locked", v);
    }

    public static boolean getNoReadStoriesLocked() {
        return getBool("no_read_stories_locked", false);
    }

    public static void setNoReadStoriesLocked(boolean v) {
        putBool("no_read_stories_locked", v);
    }

    public static boolean getImmediateOfflineLocked() {
        return getBool("immediate_offline_locked", false);
    }

    public static void setImmediateOfflineLocked(boolean v) {
        putBool("immediate_offline_locked", v);
    }

    public static boolean getHideOnlineWithGhost() {
        return getHideOnline() && (getGhostModeEnabledGlobal() || getHideOnlineLocked());
    }

    public static boolean getHideTypingWithGhost() {
        return getHideTyping() && (getGhostModeEnabledGlobal() || getHideTypingLocked());
    }

    public static boolean getHideReadingWithGhost() {
        return getHideReading() && (getGhostModeEnabledGlobal() || getHideReadingLocked());
    }

    public static boolean getNoReadStoriesWithGhost() {
        return getNoReadStories() && (getGhostModeEnabledGlobal() || getNoReadStoriesLocked());
    }

    public static boolean getImmediateOfflineWithGhost() {
        return getImmediateOffline() && (getGhostModeEnabledGlobal() || getImmediateOfflineLocked());
    }

    public static boolean getGhostExcludeGroups() {
        return getBool("ghost_exclude_groups", false);
    }

    public static void setGhostExcludeGroups(boolean v) {
        putBool("ghost_exclude_groups", v);
    }

    public static boolean getGhostExcludeChannels() {
        return getBool("ghost_exclude_channels", false);
    }

    public static void setGhostExcludeChannels(boolean v) {
        putBool("ghost_exclude_channels", v);
    }

    public static boolean getGhostExcludePMs() {
        return getBool("ghost_exclude_pms", false);
    }

    public static void setGhostExcludePMs(boolean v) {
        putBool("ghost_exclude_pms", v);
    }

    public static int getShowServerReadStatus() {
        return getInt("show_server_read_status", 0); // 0: Disabled, 1: In Ghost Mode, 2: Always
    }

    public static void setShowServerReadStatus(int v) {
        putInt("show_server_read_status", v);
    }

    public static int getServerReadStatusStyle() {
        return getInt("server_read_status_style", 0); // 0: Only Unread, 1: Unread and Read
    }

    public static void setServerReadStatusStyle(int v) {
        putInt("server_read_status_style", v);
    }

    public static int countOfGhost() {
        int c = getHideOnline() ? 0 + 1 : 0;
        if (getHideTyping()) {
            c++;
        }
        if (getHideReading()) {
            c++;
        }
        if (getNoReadStories()) {
            c++;
        }
        return getImmediateOffline() ? c + 1 : c;
    }

    public static boolean getSaveDeletedMessages() {
        return getBool("save_deleted_messages", true);
    }

    public static void setSaveDeletedMessages(boolean v) {
        putBool("save_deleted_messages", v);
    }

    public static boolean getSaveBotChats() {
        return getBool("save_bot_chats", false);
    }

    public static void setSaveBotChats(boolean v) {
        putBool("save_bot_chats", v);
    }

    public static boolean getSaveReadDate() {
        return getBool("save_read_date", true);
    }

    public static void setSaveReadDate(boolean v) {
        putBool("save_read_date", v);
    }

    public static boolean getSaveLastOnline() {
        return getBool("save_last_online", true);
    }

    public static void setSaveLastOnline(boolean v) {
        putBool("save_last_online", v);
    }

    public static boolean getSaveEditedMessages() {
        return getBool("save_edited_messages", true);
    }

    public static void setSaveEditedMessages(boolean v) {
        putBool("save_edited_messages", v);
    }

    public static boolean getSaveManuallyDeleted() {
        return getBool("save_manually_deleted", true);
    }

    public static void setSaveManuallyDeleted(boolean v) {
        putBool("save_manually_deleted", v);
    }

    public static boolean getSaveOneTimeMessages() {
        return getBool("save_one_time_messages", true);
    }

    public static void setSaveOneTimeMessages(boolean v) {
        putBool("save_one_time_messages", v);
    }

    public static String getCustomPrefix() {
        return getString("custom_prefix", "");
    }

    public static void setCustomPrefix(String v) {
        putString("custom_prefix", v);
    }

    public static long getDeletedMarkEmojiId() {
        return getLong("deleted_mark_emoji_id", 0L);
    }

    public static void setDeletedMarkEmojiId(long v) {
        putLong("deleted_mark_emoji_id", v);
    }

    public static int getDeletedMarkColor() {
        return getInt("deleted_mark_color", 0);
    }

    public static void setDeletedMarkColor(int v) {
        putInt("deleted_mark_color", v);
    }

    public static int getDeletedMarkCustomColor() {
        return getInt("deleted_mark_custom_color", 0);
    }

    public static void setDeletedMarkCustomColor(int v) {
        putInt("deleted_mark_custom_color", v);
    }

    public static boolean getUseExpandableBlockQuote() {
        return getBool("use_expandable_blockquote", false);
    }

    public static void setUseExpandableBlockQuote(boolean v) {
        putBool("use_expandable_blockquote", v);
    }

    public static boolean noForward() {
        return getBool("no_forward", true);
    }

    public static void setNoForward(boolean v) {
        putBool("no_forward", v);
    }

    public static boolean getRemoveFlagSecure() {
        return getBool("remove_flag_secure", true);
    }

    public static void setRemoveFlagSecure(boolean v) {
        putBool("remove_flag_secure", v);
    }

    public static boolean getSaveProtectedStories() {
        return getBool("save_protected_stories", true);
    }

    public static void setSaveProtectedStories(boolean v) {
        putBool("save_protected_stories", v);
    }

    public static int getUseSchedule() {
        return getInt("use_schedule_mode", UseScheduleMode.NO.getType());
    }

    public static void setUseSchedule(UseScheduleMode value) {
        putInt("use_schedule_mode", value.getType());
    }

    public static boolean getFiltersEnabled() {
        return getBool("filters_enabled", false);
    }

    public static void setFiltersEnabled(boolean v) {
        putBool("filters_enabled", v);
    }

    public static boolean getShowCheckFiltersInMenu() {
        return getBool("show_check_filters_in_menu", true);
    }

    public static void setShowCheckFiltersInMenu(boolean v) {
        putBool("show_check_filters_in_menu", v);
    }

    public static boolean getShowAddToFiltersInMenu() {
        return getBool("show_add_to_filters_in_menu", true);
    }

    public static void setShowAddToFiltersInMenu(boolean v) {
        putBool("show_add_to_filters_in_menu", v);
    }

    public static boolean getShowFilteredPostsInChat() {
        return getBool("show_filtered_posts_in_chat", true);
    }

    public static void setShowFilteredPostsInChat(boolean v) {
        putBool("show_filtered_posts_in_chat", v);
    }

    public static boolean getShowFilterSettingsInChat() {
        return getBool("show_filter_settings_in_chat", true);
    }

    public static void setShowFilterSettingsInChat(boolean v) {
        putBool("show_filter_settings_in_chat", v);
    }

    public static boolean getAddGhostToDrawer() {
        return getBool("add_ghost_to_drawer", true);
    }

    public static void setAddGhostToDrawer(boolean v) {
        putBool("add_ghost_to_drawer", v);
    }

    public static boolean getShowSettingsInDrawer() {
        return getBool("show_settings_in_drawer", true);
    }

    public static void setShowSettingsInDrawer(boolean v) {
        putBool("show_settings_in_drawer", v);
    }

    public static boolean getLocalPremium() {
        return getBool("local_premium", false);
    }

    public static void setLocalPremium(boolean v) {
        putBool("local_premium", v);
    }

    public static int getRealPremium(int account) {
        return getInt("real_premium_" + account, -1);
    }

    public static void setRealPremium(int account, boolean v) {
        putInt("real_premium_" + account, v ? 1 : 0);
    }

    public static String getCachedPremiumField(int account, String fieldKey) {
        return getString("premium_cache_" + account + "_" + fieldKey, null);
    }

    public static void setCachedPremiumField(int account, String fieldKey, String base64Value) {
        putString("premium_cache_" + account + "_" + fieldKey, base64Value);
    }

    public static long getLocalPremiumEmojiStatusId(int account) {
        return getLong("local_premium_emoji_status_" + account, Long.MIN_VALUE);
    }

    public static int getLocalPremiumEmojiStatusUntil(int account) {
        return getInt("local_premium_emoji_status_until_" + account, 0);
    }

    public static void setLocalPremiumEmojiStatus(int account, long documentId, int until) {
        putLong("local_premium_emoji_status_" + account, documentId);
        putInt("local_premium_emoji_status_until_" + account, until);
    }

    public static boolean getDisableAds() {
        return getBool("disable_ads", true);
    }

    public static void setDisableAds(boolean v) {
        putBool("disable_ads", v);
    }

    public static boolean getDisableColoredReplies() {
        return getBool("disable_colored_replies", false);
    }

    public static void setDisableColoredReplies(boolean z) {
        putBool("disable_colored_replies", z);
    }

    public static boolean getTransparentDeletedMessages() {
        return getBool("re_extera_transparent_deleted_messages", false);
    }

    public static void setTransparentDeletedMessages(boolean z) {
        putBool("re_extera_transparent_deleted_messages", z);
    }

    public static float getTransparentDeletedMessagesAlpha() {
        return getFloat("re_extera_transparent_deleted_messages_alpha", 0.5f);
    }

    public static void setTransparentDeletedMessagesAlpha(float alpha) {
        putFloat("re_extera_transparent_deleted_messages_alpha", alpha);
    }

    public static boolean getWorkInBackground() {
        return getBool("re_extera_work_in_background", false);
    }

    public static void setWorkInBackground(boolean z) {
        putBool("re_extera_work_in_background", z);
    }

    public static boolean getSaveAttachments() {
        return getBool("re_extera_save_attachments", true);
    }

    public static void setSaveAttachments(boolean z) {
        putBool("re_extera_save_attachments", z);
    }

    public static long getAttachmentsMaxSize() {
        return getLong("re_extera_attachments_max_size", 500L * 1024 * 1024); // 500 MB default
    }

    public static void setAttachmentsMaxSize(long size) {
        putLong("re_extera_attachments_max_size", size);
    }

    public static boolean getGhostInMainMenu() {
        return getBool("ghost_in_main_menu", false);
    }

    public static void setGhostInMainMenu(boolean v) {
        putBool("ghost_in_main_menu", v);
    }

    public static int getGhostMenuIndex() {
        return getInt("ghost_menu_index", 0);
    }

    public static void setGhostMenuIndex(int v) {
        putInt("ghost_menu_index", v);
    }

    public static boolean isGhostPositionInitialized() {
        return getBool("ghost_position_initialized", false);
    }

    public static void setGhostPositionInitialized(boolean v) {
        putBool("ghost_position_initialized", v);
    }

    public static boolean getShowGhostInTitle() {
        return getBool("stgram_show_ghost_in_title", true);
    }

    public static void setShowGhostInTitle(boolean v) {
        putBool("stgram_show_ghost_in_title", v);
    }

    public static boolean getBlockScreenshotNotice() {
        return getBool("stgram_block_screenshot_notice", true);
    }

    public static void setBlockScreenshotNotice(boolean v) {
        putBool("stgram_block_screenshot_notice", v);
    }

    public static boolean getShowMessageDetailsInMenu() {
        return getBool("stgram_show_message_details_menu", true);
    }

    public static void setShowMessageDetailsInMenu(boolean v) {
        putBool("stgram_show_message_details_menu", v);
    }

    public static boolean getTrackChatVisits() {
        return getBool("track_chat_visits", false);
    }

    public static void setTrackChatVisits(boolean v) {
        putBool("track_chat_visits", v);
    }

    public static boolean getTrackMentions() {
        return getBool("stgram_track_mentions", true);
    }

    public static void setTrackMentions(boolean v) {
        putBool("stgram_track_mentions", v);
    }

    public static boolean getTrackChatStats() {
        return getBool("track_chat_stats", false);
    }

    public static void setTrackChatStats(boolean v) {
        putBool("track_chat_stats", v);
    }

    public static boolean getLabModeEnabled() {
        return getBool("lab_mode_enabled", false);
    }

    public static void setLabModeEnabled(boolean v) {
        putBool("lab_mode_enabled", v);
    }

    public static boolean isLocalMessageEditActive() {
        return getLabModeEnabled() && getLocalMessageEditEnabled();
    }

    public static boolean isLocalStarsActive() {
        return getLabModeEnabled() && getLocalStarsEnabled();
    }

    public static boolean isLocalGiftsActive() {
        return getLabModeEnabled() && getLocalGiftsEnabled();
    }

    public static boolean isLocalProfileNameActive() {
        return getLabModeEnabled() && getLocalProfileNameEnabled();
    }

    // Auto-prune retention days: 7, 30 (default), 90, 0 (Never)
    public static int getAutoPruneDays() {
        return getInt("stgram_auto_prune_days", 30);
    }

    public static void setAutoPruneDays(int days) {
        putInt("stgram_auto_prune_days", Math.max(0, days));
    }

    public static boolean getContactsLongPressHistory() {
        return getBool("stgram_contacts_lp_history", true);
    }

    public static void setContactsLongPressHistory(boolean v) {
        putBool("stgram_contacts_lp_history", v);
    }

    public static boolean getLocalMessageEditEnabled() {
        return getBool("stgram_local_msg_edit", true);
    }

    public static void setLocalMessageEditEnabled(boolean v) {
        putBool("stgram_local_msg_edit", v);
    }

    public static boolean getLocalStarsEnabled() {
        return getBool("stgram_local_stars_enabled", false);
    }

    public static void setLocalStarsEnabled(boolean v) {
        putBool("stgram_local_stars_enabled", v);
    }

    public static long getLocalStarsBalance() {
        return getLong("stgram_local_stars_balance", 1000L);
    }

    public static void setLocalStarsBalance(long v) {
        putLong("stgram_local_stars_balance", Math.max(0L, v));
    }

    public static boolean getLocalGiftsEnabled() {
        return getBool("stgram_local_gifts_enabled", false);
    }

    public static void setLocalGiftsEnabled(boolean v) {
        putBool("stgram_local_gifts_enabled", v);
    }

    public static String getLocalGiftsJson() {
        return getString("stgram_local_gifts_json", "[]");
    }

    public static void setLocalGiftsJson(String json) {
        putString("stgram_local_gifts_json", json != null ? json : "[]");
    }

    public static boolean getLocalProfileNameEnabled() {
        return getBool("stgram_local_profile_name_enabled", false);
    }

    public static void setLocalProfileNameEnabled(boolean v) {
        putBool("stgram_local_profile_name_enabled", v);
    }

    public static String getLocalProfileName() {
        return getString("stgram_local_profile_name", "");
    }

    public static void setLocalProfileName(String name) {
        putString("stgram_local_profile_name", name != null ? name : "");
    }

    public static String getLocalProfilesJson() {
        return getString("stgram_local_profiles_json", "{}");
    }

    public static void setLocalProfilesJson(String json) {
        putString("stgram_local_profiles_json", json != null ? json : "{}");
    }

    public static int getMarkedReadMsgId(long did) {
        return getInt("stgram_marked_read_" + did, 0);
    }

    public static void setMarkedReadMsgId(long did, int msgId) {
        if (msgId > getMarkedReadMsgId(did)) {
            putInt("stgram_marked_read_" + did, msgId);
        }
    }

    public static boolean getShowTopMentionsPanel() {
        return getBool("stgram_show_top_mentions_panel", true);
    }

    public static void setShowTopMentionsPanel(boolean v) {
        putBool("stgram_show_top_mentions_panel", v);
    }

    public static long getDismissedTopMentionKey() {
        return getLong("stgram_dismissed_top_mention_key", 0L);
    }

    public static void setDismissedTopMentionKey(long key) {
        putLong("stgram_dismissed_top_mention_key", key);
    }

    public static boolean getSnowEffectEnabled() {
        return getBool("stgram_snow_enabled", false);
    }

    public static void setSnowEffectEnabled(boolean v) {
        putBool("stgram_snow_enabled", v);
    }

    // 0 = Kar Yağışı, 1 = Yoğun Kar, 2 = Havai Fişek
    public static int getSnowMode() {
        return getInt("stgram_snow_mode", 0);
    }

    public static void setSnowMode(int mode) {
        putInt("stgram_snow_mode", mode);
    }

    public static boolean getSnowInChatBg() {
        return getBool("stgram_snow_chat_bg", true);
    }

    public static void setSnowInChatBg(boolean v) {
        putBool("stgram_snow_chat_bg", v);
    }

    public static boolean getSnowInActionBar() {
        return getBool("stgram_snow_action_bar", true);
    }

    public static void setSnowInActionBar(boolean v) {
        putBool("stgram_snow_action_bar", v);
    }

    public static String getQuickRepliesJson() {
        return getString("stgram_quick_replies_json", "[]");
    }

    public static void setQuickRepliesJson(String json) {
        putString("stgram_quick_replies_json", json != null ? json : "[]");
    }

    public static String getChatNotesJson() {
        return getString("stgram_chat_notes_json", "{}");
    }

    public static void setChatNotesJson(String json) {
        putString("stgram_chat_notes_json", json != null ? json : "{}");
    }

    // 0 = Kar Kristali, 1 = Beş Köşeli Yıldız, 2 = Elmas Parıltı, 3 = Vektör Kalp
    public static int getSnowShape() {
        return getInt("stgram_snow_shape", 0);
    }

    public static void setSnowShape(int shape) {
        putInt("stgram_snow_shape", Math.max(0, Math.min(3, shape)));
    }

    // 0 = Yavaş, 1 = Normal, 2 = Hızlı
    public static int getSnowSpeed() {
        return getInt("stgram_snow_speed", 1);
    }

    public static void setSnowSpeed(int speed) {
        putInt("stgram_snow_speed", Math.max(0, Math.min(2, speed)));
    }

    // 0 = Hafif, 1 = Dengeli, 2 = Yoğun
    public static int getSnowDensity() {
        return getInt("stgram_snow_density", 1);
    }

    public static void setSnowDensity(int density) {
        putInt("stgram_snow_density", Math.max(0, Math.min(2, density)));
    }

    public static boolean getVaultEnabled() {
        return getBool("stgram_vault_enabled", false);
    }

    public static void setVaultEnabled(boolean v) {
        putBool("stgram_vault_enabled", v);
    }

    public static String getVaultPinHash() {
        return getString("stgram_vault_pin_hash", "");
    }

    public static void setVaultPinHash(String hash) {
        putString("stgram_vault_pin_hash", hash != null ? hash : "");
    }

    public static String getVaultLockedChatsJson() {
        return getString("stgram_vault_locked_json", "[]");
    }

    public static void setVaultLockedChatsJson(String json) {
        putString("stgram_vault_locked_json", json != null ? json : "[]");
    }

    public static boolean getAutoReplyEnabled() {
        return getBool("stgram_autoreply_enabled", false);
    }

    public static void setAutoReplyEnabled(boolean v) {
        putBool("stgram_autoreply_enabled", v);
    }

    public static boolean getAutoReplyPrivateOnly() {
        return getBool("stgram_autoreply_private_only", true);
    }

    public static void setAutoReplyPrivateOnly(boolean v) {
        putBool("stgram_autoreply_private_only", v);
    }

    public static String getAutoReplyText() {
        return getString("stgram_autoreply_text", "Şu an müsait değilim, en kısa sürede dönüş yapacağım.");
    }

    public static void setAutoReplyText(String text) {
        putString("stgram_autoreply_text", text != null ? text : "");
    }

    public static String getAutoReplyKeyword() {
        return getString("stgram_autoreply_keyword", "");
    }

    public static void setAutoReplyKeyword(String kw) {
        putString("stgram_autoreply_keyword", kw != null ? kw : "");
    }

    public static int getAutoReplyCooldownMin() {
        return getInt("stgram_autoreply_cooldown_min", 30);
    }

    public static void setAutoReplyCooldownMin(int min) {
        putInt("stgram_autoreply_cooldown_min", Math.max(1, min));
    }

    public static String getBookmarksJson() {
        return getString("stgram_bookmarks_json", "[]");
    }

    public static void setBookmarksJson(String json) {
        putString("stgram_bookmarks_json", json != null ? json : "[]");
    }

    public static boolean getConfirmSendSticker() {
        return getBool("stgram_confirm_sticker", false);
    }

    public static void setConfirmSendSticker(boolean v) {
        putBool("stgram_confirm_sticker", v);
    }

    public static boolean getConfirmSendGif() {
        return getBool("stgram_confirm_gif", false);
    }

    public static void setConfirmSendGif(boolean v) {
        putBool("stgram_confirm_gif", v);
    }

    public static boolean getConfirmStartCall() {
        return getBool("stgram_confirm_call", false);
    }

    public static void setConfirmStartCall(boolean v) {
        putBool("stgram_confirm_call", v);
    }

    public static boolean getStreamerMode() {
        return getBool("stgram_streamer_mode", false);
    }

    public static void setStreamerMode(boolean v) {
        putBool("stgram_streamer_mode", v);
    }

    // 0=Varsayılan, 1=Yer İmine Kaydet, 2=Mesaj Bilgisi, 3=Metin Araçları, 4=Metni Kopyala, 5=Yerel Düzenle, 6=Hesap/DC Kartı, 7=Devre Dışı
    public static int getDoubleTapAction() {
        return getInt("stgram_double_tap_action", 0);
    }

    public static void setDoubleTapAction(int action) {
        putInt("stgram_double_tap_action", Math.max(0, Math.min(7, action)));
    }

    public static boolean getAutoMuteUnknown() {
        return getBool("stgram_auto_mute_unknown", false);
    }

    public static void setAutoMuteUnknown(boolean v) {
        putBool("stgram_auto_mute_unknown", v);
    }

    // 0=Varsayılan, 1=Okyanus, 2=Gece Moru, 3=Zümrüt, 4=Kızıl Alev, 5=Kehribar
    public static int getCardThemePreset() {
        return getInt("stgram_card_theme_preset", 0);
    }

    public static void setCardThemePreset(int preset) {
        putInt("stgram_card_theme_preset", Math.max(0, Math.min(5, preset)));
    }

    public static boolean isOneTimeViewedOnServer(long dialogId, int msgId) {
        return getBool("stgram_ot_burned_" + dialogId + "_" + msgId, false);
    }

    public static void setOneTimeViewedOnServer(long dialogId, int msgId) {
        putBool("stgram_ot_burned_" + dialogId + "_" + msgId, true);
    }

    public static long getFocusModeUntilMs() {
        return getLong("stgram_focus_until_ms", 0L);
    }

    public static void setFocusModeUntilMs(long untilMs) {
        putLong("stgram_focus_until_ms", Math.max(0L, untilMs));
    }

    public static boolean isFocusModeActive() {
        return getFocusModeUntilMs() > System.currentTimeMillis();
    }

    public static boolean getFocusQuietHoursEnabled() {
        return getBool("stgram_focus_quiet_enabled", false);
    }

    public static void setFocusQuietHoursEnabled(boolean v) {
        putBool("stgram_focus_quiet_enabled", v);
    }

    public static int getFocusQuietStartHour() {
        return getInt("stgram_focus_quiet_start", 23);
    }

    public static void setFocusQuietStartHour(int h) {
        putInt("stgram_focus_quiet_start", Math.max(0, Math.min(23, h)));
    }

    public static int getFocusQuietEndHour() {
        return getInt("stgram_focus_quiet_end", 7);
    }

    public static void setFocusQuietEndHour(int h) {
        putInt("stgram_focus_quiet_end", Math.max(0, Math.min(23, h)));
    }

    public static boolean getFocusAutoGhost() {
        return getBool("stgram_focus_auto_ghost", true);
    }

    public static void setFocusAutoGhost(boolean v) {
        putBool("stgram_focus_auto_ghost", v);
    }

    public static boolean isInQuietHoursNow() {
        int start = getFocusQuietStartHour();
        int end = getFocusQuietEndHour();
        int hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        if (start == end) return false;
        if (start < end) {
            return hour >= start && hour < end;
        }
        return hour >= start || hour < end;
    }

    public static boolean isFocusOrQuietActive() {
        return isFocusModeActive() || (getFocusQuietHoursEnabled() && isInQuietHoursNow());
    }

    public static boolean getKeywordAlertsEnabled() {
        return getBool("stgram_kw_alerts_enabled", false);
    }

    public static void setKeywordAlertsEnabled(boolean v) {
        putBool("stgram_kw_alerts_enabled", v);
    }

    public static String getKeywordListJson() {
        return getString("stgram_kw_list_json", "[]");
    }

    public static void setKeywordListJson(String json) {
        putString("stgram_kw_list_json", json != null ? json : "[]");
    }

    public static String getKeywordHitsJson() {
        return getString("stgram_kw_hits_json", "[]");
    }

    public static void setKeywordHitsJson(String json) {
        putString("stgram_kw_hits_json", json != null ? json : "[]");
    }

    // 0=Uygulama kapanana kadar, 1=Her girişte hemen, 60=1 dk, 300=5 dk, 900=15 dk
    public static int getVaultAutoLockSec() {
        return getInt("stgram_vault_autolock_sec", 300);
    }

    public static void setVaultAutoLockSec(int sec) {
        putInt("stgram_vault_autolock_sec", Math.max(0, sec));
    }

    // DevInspectorSuite (13.2.2.24)
    public static boolean getDevVoipHud() {
        return getBool("dev_voip_hud", false);
    }

    public static void setDevVoipHud(boolean v) {
        putBool("dev_voip_hud", v);
    }

    public static boolean getDevVoipForceRelay() {
        return getBool("dev_voip_force_relay", false);
    }

    public static void setDevVoipForceRelay(boolean v) {
        putBool("dev_voip_force_relay", v);
    }

    public static boolean getDevSnifferEnabled() {
        return getBool("dev_sniffer_enabled", false);
    }

    public static void setDevSnifferEnabled(boolean v) {
        putBool("dev_sniffer_enabled", v);
    }

    public static String getDevSnifferDroppedRpcsJson() {
        return getString("dev_sniffer_dropped_rpcs", "[]");
    }

    public static void setDevSnifferDroppedRpcsJson(String json) {
        putString("dev_sniffer_dropped_rpcs", json != null ? json : "[]");
    }

    public static int getDevDcWorkerMultiplier() {
        int m = getInt("dev_dc_worker_multiplier", 1);
        return (m == 4 || m == 8) ? m : 1;
    }

    public static void setDevDcWorkerMultiplier(int mult) {
        putInt("dev_dc_worker_multiplier", (mult == 4 || mult == 8) ? mult : 1);
    }

    public static int getDevSpoofProfile() {
        int p = getInt("dev_spoof_profile", 0);
        return (p >= 0 && p <= 3) ? p : 0;
    }

    public static void setDevSpoofProfile(int profile) {
        putInt("dev_spoof_profile", (profile >= 0 && profile <= 3) ? profile : 0);
    }

    public static String getDevSpoofDevice() {
        return getString("dev_spoof_device", "");
    }

    public static void setDevSpoofDevice(String v) {
        putString("dev_spoof_device", v != null ? v : "");
    }

    public static String getDevSpoofSys() {
        return getString("dev_spoof_sys", "");
    }

    public static void setDevSpoofSys(String v) {
        putString("dev_spoof_sys", v != null ? v : "");
    }

    public static String getDevSpoofApp() {
        return getString("dev_spoof_app", "");
    }

    public static void setDevSpoofApp(String v) {
        putString("dev_spoof_app", v != null ? v : "");
    }

    public static String getDevSpoofLang() {
        return getString("dev_spoof_lang", "");
    }

    public static void setDevSpoofLang(String v) {
        putString("dev_spoof_lang", v != null ? v : "");
    }

    // v1.0 RC Security & Feature Keys (13.2.2.25)
    public static boolean getEditWordDiffEnabled() {
        return getBool("stgram_edit_word_diff", true);
    }

    public static void setEditWordDiffEnabled(boolean v) {
        putBool("stgram_edit_word_diff", v);
    }

    public static boolean getVaultBiometricEnabled() {
        return getBool("stgram_vault_biometric", false);
    }

    public static void setVaultBiometricEnabled(boolean v) {
        putBool("stgram_vault_biometric", v);
    }

    public static String getVaultPinSalt() {
        return getString("stgram_vault_pin_salt", "");
    }

    public static void setVaultPinSalt(String salt) {
        putString("stgram_vault_pin_salt", salt != null ? salt : "");
    }

    public static int getVaultFailCount() {
        return getInt("stgram_vault_fail_count", 0);
    }

    public static void setVaultFailCount(int count) {
        putInt("stgram_vault_fail_count", Math.max(0, count));
    }

    public static long getVaultLockoutUntil() {
        return getLong("stgram_vault_lockout_until", 0L);
    }

    public static void setVaultLockoutUntil(long tsMs) {
        putLong("stgram_vault_lockout_until", Math.max(0L, tsMs));
    }

    public static boolean getConfirmVoiceNote() {
        return getBool("stgram_confirm_voice_note", false);
    }

    public static void setConfirmVoiceNote(boolean v) {
        putBool("stgram_confirm_voice_note", v);
    }

    public static boolean getDefaultDeleteForAll() {
        return getBool("stgram_default_delete_for_all", false);
    }

    public static void setDefaultDeleteForAll(boolean v) {
        putBool("stgram_default_delete_for_all", v);
    }

    // 13.2.2.26 — Delete Own Messages, Welcome Sheet & Functional Settings
    public static boolean getDeleteMyMessagesEnabled() {
        return getBool("stgram_delete_my_messages_enabled", false);
    }

    public static void setDeleteMyMessagesEnabled(boolean v) {
        putBool("stgram_delete_my_messages_enabled", v);
    }

    public static boolean getWelcomeEnabled() {
        return getBool("stgram_welcome_enabled", true);
    }

    public static void setWelcomeEnabled(boolean v) {
        putBool("stgram_welcome_enabled", v);
    }

    public static boolean isWelcomeShownForUser(long userId) {
        return getBool("stgram_welcome_shown_" + userId, false);
    }

    public static void setWelcomeShownForUser(long userId, boolean shown) {
        putBool("stgram_welcome_shown_" + userId, shown);
    }

    public static boolean getShowSecondsInTime() {
        return getBool("stgram_show_seconds_in_time", false);
    }

    public static void setShowSecondsInTime(boolean v) {
        putBool("stgram_show_seconds_in_time", v);
    }

    public static boolean getTrimOutgoingMessage() {
        return getBool("stgram_trim_outgoing_msg", false);
    }

    public static void setTrimOutgoingMessage(boolean v) {
        putBool("stgram_trim_outgoing_msg", v);
    }

    public static boolean getCleanUrlTrackers() {
        return getBool("stgram_clean_url_trackers", false);
    }

    public static void setCleanUrlTrackers(boolean v) {
        putBool("stgram_clean_url_trackers", v);
    }

    public static boolean getMsgSignatureEnabled() {
        return getBool("stgram_msg_sig_enabled", false);
    }

    public static void setMsgSignatureEnabled(boolean v) {
        putBool("stgram_msg_sig_enabled", v);
    }

    public static String getMsgSignatureText() {
        return getString("stgram_msg_sig_text", "— TEStgram");
    }

    public static void setMsgSignatureText(String s) {
        putString("stgram_msg_sig_text", s != null ? s : "");
    }

    public static boolean getForwardNoQuoteDefault() {
        return getBool("stgram_forward_no_quote_default", false);
    }

    public static void setForwardNoQuoteDefault(boolean v) {
        putBool("stgram_forward_no_quote_default", v);
    }

    public static float getVoiceSpeedPreset() {
        float v = getFloat("stgram_voice_speed_preset", 1.0f);
        return (v >= 0.5f && v <= 2.5f) ? v : 1.0f;
    }

    public static void setVoiceSpeedPreset(float v) {
        putFloat("stgram_voice_speed_preset", Math.max(0.5f, Math.min(2.5f, v)));
    }

    public static boolean getChatQuickButtonsEnabled() {
        return getBool("stgram_chat_quick_buttons", true);
    }

    public static void setChatQuickButtonsEnabled(boolean v) {
        putBool("stgram_chat_quick_buttons", v);
    }

    public static String getQuickRecentChatsJson() {
        return getString("stgram_quick_recent_json", "[]");
    }

    public static void setQuickRecentChatsJson(String json) {
        putString("stgram_quick_recent_json", json != null ? json : "[]");
    }

    public static String getQuickSavedItemsJson() {
        return getString("stgram_quick_saved_json", "[]");
    }

    public static void setQuickSavedItemsJson(String json) {
        putString("stgram_quick_saved_json", json != null ? json : "[]");
    }

    public static boolean getWinterChatSceneEnabled() {
        return getBool("stgram_winter_chat_scene", false);
    }

    public static void setWinterChatSceneEnabled(boolean v) {
        putBool("stgram_winter_chat_scene", v);
    }

    public static boolean getGyroSnowEnabled() {
        return getBool("stgram_gyro_snow", false);
    }

    public static void setGyroSnowEnabled(boolean v) {
        putBool("stgram_gyro_snow", v);
    }

    private static boolean isProtectedVaultKey(String key) {
        return key != null && (key.startsWith("stgram_vault_") || key.startsWith("vault_")
                || "stgram_notif_history_json".equals(key));
    }

    public static String exportAllSettingsJson() {
        try {
            org.json.JSONObject root = new org.json.JSONObject();
            org.json.JSONObject items = new org.json.JSONObject();
            java.util.Map<String, ?> all = prefs().getAll();
            for (java.util.Map.Entry<String, ?> e : all.entrySet()) {
                String k = e.getKey();
                if (isProtectedVaultKey(k)) continue;
                Object v = e.getValue();
                if (v == null) continue;
                org.json.JSONObject entry = new org.json.JSONObject();
                if (v instanceof Boolean) {
                    entry.put("t", "b").put("v", v);
                } else if (v instanceof Integer) {
                    entry.put("t", "i").put("v", v);
                } else if (v instanceof Long) {
                    entry.put("t", "l").put("v", v);
                } else if (v instanceof Float) {
                    double dv = ((Float) v).doubleValue();
                    if (!Double.isFinite(dv)) continue;
                    entry.put("t", "f").put("v", dv);
                } else if (v instanceof String) {
                    entry.put("t", "s").put("v", v);
                } else {
                    continue;
                }
                items.put(k, entry);
            }
            root.put("app", "TEStgram");
            root.put("version", 2);
            root.put("exported_at", System.currentTimeMillis());
            root.put("settings", items);

            org.json.JSONObject collections = new org.json.JSONObject();
            collections.put("bookmarks_json", getBookmarksJson());
            collections.put("chat_notes_json", getChatNotesJson());
            collections.put("keyword_alerts_json", getKeywordListJson());
            collections.put("keyword_hits_json", getKeywordHitsJson());
            root.put("collections", collections);

            ni.shikatu.re_extera.db.ReExteraDb db = ni.shikatu.re_extera.db.ReExteraDb.get();
            if (db != null) {
                org.json.JSONObject dbCfg = db.exportConfigTablesJson();
                if (dbCfg != null) {
                    root.put("db_config", dbCfg);
                }
            }
            return root.toString(2);
        } catch (Throwable t) {
            Main.log("exportAllSettingsJson error: %s", t.getMessage());
            return null;
        }
    }

    public static int importAllSettingsJson(String json) {
        try {
            if (json == null || json.isEmpty() || json.length() > 512 * 1024) {
                return -1;
            }
            org.json.JSONObject root = new org.json.JSONObject(json);
            String appTag = root.optString("app", "");
            if (!"TEStgram".equals(appTag) && !"".equals(appTag)) {
                return -1;
            }
            org.json.JSONObject items = root.optJSONObject("settings");
            if (items == null) {
                return -1;
            }
            SharedPreferences.Editor editor = prefs().edit();
            int count = 0;
            java.util.Iterator<String> keys = items.keys();
            while (keys.hasNext() && count < 400) {
                String k = keys.next();
                if (k == null || k.length() > 120 || isProtectedVaultKey(k)) continue;
                org.json.JSONObject entry = items.optJSONObject(k);
                if (entry == null) continue;
                String t = entry.optString("t", "");
                if ("b".equals(t)) {
                    editor.putBoolean(k, entry.optBoolean("v"));
                } else if ("i".equals(t)) {
                    editor.putInt(k, entry.optInt("v"));
                } else if ("l".equals(t)) {
                    editor.putLong(k, entry.optLong("v"));
                } else if ("f".equals(t)) {
                    double dv = entry.optDouble("v", Double.NaN);
                    if (!Double.isFinite(dv)) continue;
                    editor.putFloat(k, (float) dv);
                } else if ("s".equals(t)) {
                    String sv = entry.optString("v", "");
                    if (sv.length() > 200_000) continue;
                    editor.putString(k, sv);
                } else {
                    continue;
                }
                count++;
            }
            org.json.JSONObject collections = root.optJSONObject("collections");
            if (collections != null) {
                if (collections.has("bookmarks_json")) {
                    editor.putString("stgram_bookmarks_json", collections.optString("bookmarks_json", "[]"));
                }
                if (collections.has("chat_notes_json")) {
                    editor.putString("stgram_chat_notes_json", collections.optString("chat_notes_json", "{}"));
                }
                if (collections.has("keyword_alerts_json")) {
                    editor.putString("stgram_kw_list_json", collections.optString("keyword_alerts_json", "[]"));
                }
                if (collections.has("keyword_hits_json")) {
                    editor.putString("stgram_kw_hits_json", collections.optString("keyword_hits_json", "[]"));
                }
            }
            editor.apply();

            org.json.JSONObject dbCfg = root.optJSONObject("db_config");
            ni.shikatu.re_extera.db.ReExteraDb db = ni.shikatu.re_extera.db.ReExteraDb.get();
            if (dbCfg != null && db != null) {
                int dbCount = db.importConfigTablesJson(dbCfg);
                if (dbCount > 0) {
                    count += dbCount;
                }
            }
            return count;
        } catch (Throwable t) {
            Main.log("importAllSettingsJson error: %s", t.getMessage());
            return -1;
        }
    }
}
