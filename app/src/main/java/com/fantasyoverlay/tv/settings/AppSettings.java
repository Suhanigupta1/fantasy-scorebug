package com.fantasyoverlay.tv.settings;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Resources;

import com.fantasyoverlay.tv.R;

/**
 * Typed access to every user setting. Defaults come from {@code res/values/config.xml}.
 *
 * <p>Several keys ("size", "duration", "animation", "threshold", "yards", "key_hide",
 * "key_compact") predate this class; they are kept so existing installs keep their choices.
 */
public final class AppSettings {
    public static final String PREFS_NAME = "settings";

    private static final String KEY_USERNAME = "sleeper_username";
    private static final String KEY_LEAGUE_ID = "league_id";
    private static final String KEY_LEAGUE_NAME = "league_name";
    private static final String KEY_SEASON = "season";
    private static final String KEY_CORNER = "overlay_corner";
    private static final String KEY_SHOW_STARTERS = "show_starters";
    private static final String KEY_PLAY_ALERTS = "play_alerts";
    private static final String KEY_WIDTH = "size";
    private static final String KEY_DURATION = "duration";
    private static final String KEY_ANIMATION = "animation";
    private static final String KEY_POINTS_THRESHOLD = "threshold";
    private static final String KEY_BIG_PLAY_YARDS = "yards";
    private static final String KEY_LEARNING = "learning";
    private static final String KEY_LEARNING_UNTIL = "learning_until";

    private static final int DEFAULT_WIDTH_PERCENT = 100;
    private static final int DEFAULT_ALERT_SECONDS = 5;
    private static final float DEFAULT_POINTS_THRESHOLD = 0.1f;
    private static final int DEFAULT_BIG_PLAY_YARDS = 20;
    private static final int MIN_REFRESH_SECONDS = 30;
    private static final int NO_KEY = -1;

    public enum Corner { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

    public enum Animation {
        OFF("Off"), REDUCED("Reduced"), NORMAL("Normal");

        /** The value stored in preferences (kept for compatibility with earlier versions). */
        final String stored;

        Animation(String stored) {
            this.stored = stored;
        }

        static Animation fromStored(String value) {
            for (Animation a : values()) {
                if (a.stored.equals(value)) {
                    return a;
                }
            }
            return NORMAL;
        }
    }

    /** Remote-button shortcuts handled by the accessibility service. */
    public enum Shortcut {
        TOGGLE_OVERLAY("hide", "key_hide"),
        TOGGLE_STARTERS("compact", "key_compact");

        final String learningValue;
        final String prefKey;

        Shortcut(String learningValue, String prefKey) {
            this.learningValue = learningValue;
            this.prefKey = prefKey;
        }
    }

    private final SharedPreferences prefs;
    private final Resources res;

    public AppSettings(Context context) {
        Context app = context.getApplicationContext();
        prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        res = app.getResources();
    }

    // ---- League ----------------------------------------------------------------------------

    public String sleeperUsername() {
        return prefs.getString(KEY_USERNAME,
                res.getString(R.string.config_default_sleeper_username)).trim();
    }

    /** Saves the username; switching to a different user forgets the chosen league. */
    public void setSleeperUsername(String username) {
        String clean = username == null ? "" : username.trim();
        SharedPreferences.Editor edit = prefs.edit().putString(KEY_USERNAME, clean);
        if (!clean.equalsIgnoreCase(sleeperUsername())) {
            edit.remove(KEY_LEAGUE_NAME).putString(KEY_LEAGUE_ID, "");
        }
        edit.apply();
    }

    public String leagueId() {
        return prefs.getString(KEY_LEAGUE_ID,
                res.getString(R.string.config_default_league_id)).trim();
    }

    public String leagueName() {
        return prefs.getString(KEY_LEAGUE_NAME, "");
    }

    public void setLeague(String id, String name) {
        prefs.edit().putString(KEY_LEAGUE_ID, id == null ? "" : id.trim())
                .putString(KEY_LEAGUE_NAME, name == null ? "" : name).apply();
    }

    public void setLeagueName(String name) {
        prefs.edit().putString(KEY_LEAGUE_NAME, name).apply();
    }

    /** Four-digit season the user pinned, or empty to follow the current season. */
    public String seasonOverride() {
        return prefs.getString(KEY_SEASON, res.getString(R.string.config_default_season)).trim();
    }

    public void setSeasonOverride(String season) {
        prefs.edit().putString(KEY_SEASON, season == null ? "" : season.trim()).apply();
    }

    public boolean isConfigured() {
        return !sleeperUsername().isEmpty() && !leagueId().isEmpty();
    }

    // ---- Scorebug --------------------------------------------------------------------------

    public Corner corner() {
        String fallback = res.getString(R.string.config_default_corner);
        try {
            return Corner.valueOf(prefs.getString(KEY_CORNER, fallback));
        } catch (IllegalArgumentException e) {
            return Corner.TOP_LEFT;
        }
    }

    public void setCorner(Corner corner) {
        prefs.edit().putString(KEY_CORNER, corner.name()).apply();
    }

    public int widthPercent() {
        return prefs.getInt(KEY_WIDTH, DEFAULT_WIDTH_PERCENT);
    }

    public void setWidthPercent(int percent) {
        prefs.edit().putInt(KEY_WIDTH, percent).apply();
    }

    public boolean showStarters() {
        return prefs.getBoolean(KEY_SHOW_STARTERS,
                res.getBoolean(R.bool.config_default_show_starters));
    }

    public void setShowStarters(boolean show) {
        prefs.edit().putBoolean(KEY_SHOW_STARTERS, show).apply();
    }

    public int refreshSeconds() {
        return Math.max(MIN_REFRESH_SECONDS, res.getInteger(R.integer.config_refresh_interval_seconds));
    }

    public int panelWidthDp() {
        return res.getInteger(R.integer.config_panel_width_dp);
    }

    // ---- Alerts ----------------------------------------------------------------------------

    public int alertSeconds() {
        return prefs.getInt(KEY_DURATION, DEFAULT_ALERT_SECONDS);
    }

    public void setAlertSeconds(int seconds) {
        prefs.edit().putInt(KEY_DURATION, seconds).apply();
    }

    public Animation animation() {
        return Animation.fromStored(prefs.getString(KEY_ANIMATION, Animation.NORMAL.stored));
    }

    public void setAnimation(Animation animation) {
        prefs.edit().putString(KEY_ANIMATION, animation.stored).apply();
    }

    public float pointsThreshold() {
        return prefs.getFloat(KEY_POINTS_THRESHOLD, DEFAULT_POINTS_THRESHOLD);
    }

    public void setPointsThreshold(float points) {
        prefs.edit().putFloat(KEY_POINTS_THRESHOLD, points).apply();
    }

    public int bigPlayYards() {
        return prefs.getInt(KEY_BIG_PLAY_YARDS, DEFAULT_BIG_PLAY_YARDS);
    }

    public void setBigPlayYards(int yards) {
        prefs.edit().putInt(KEY_BIG_PLAY_YARDS, yards).apply();
    }

    public boolean playAlertsEnabled() {
        return prefs.getBoolean(KEY_PLAY_ALERTS, res.getBoolean(R.bool.config_default_play_alerts));
    }

    public void setPlayAlertsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_PLAY_ALERTS, enabled).apply();
    }

    // ---- Remote shortcuts ------------------------------------------------------------------

    public int shortcutKey(Shortcut shortcut) {
        return prefs.getInt(shortcut.prefKey, NO_KEY);
    }

    public void setShortcutKey(Shortcut shortcut, int keyCode) {
        prefs.edit().putInt(shortcut.prefKey, keyCode).remove(KEY_LEARNING).apply();
    }

    public void clearShortcuts() {
        SharedPreferences.Editor edit = prefs.edit().remove(KEY_LEARNING);
        for (Shortcut shortcut : Shortcut.values()) {
            edit.remove(shortcut.prefKey);
        }
        edit.apply();
    }

    /** The shortcut assigned to {@code keyCode}, or {@code null}. */
    public Shortcut shortcutFor(int keyCode) {
        for (Shortcut shortcut : Shortcut.values()) {
            if (shortcutKey(shortcut) == keyCode) {
                return shortcut;
            }
        }
        return null;
    }

    /** Waits for the next key press to assign {@code shortcut}, until {@code untilMillis}. */
    public void startLearning(Shortcut shortcut, long untilMillis) {
        prefs.edit().putString(KEY_LEARNING, shortcut.learningValue)
                .putLong(KEY_LEARNING_UNTIL, untilMillis).apply();
    }

    /** The shortcut waiting for a key press, or {@code null} if none or it timed out. */
    public Shortcut learningShortcut(long nowMillis) {
        String value = prefs.getString(KEY_LEARNING, "");
        if (value.isEmpty()) {
            return null;
        }
        if (nowMillis > prefs.getLong(KEY_LEARNING_UNTIL, 0L)) {
            stopLearning();
            return null;
        }
        for (Shortcut shortcut : Shortcut.values()) {
            if (shortcut.learningValue.equals(value)) {
                return shortcut;
            }
        }
        return null;
    }

    public void stopLearning() {
        prefs.edit().remove(KEY_LEARNING).apply();
    }
}
