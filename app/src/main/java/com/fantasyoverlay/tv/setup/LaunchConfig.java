package com.fantasyoverlay.tv.setup;

import android.content.Intent;

import com.fantasyoverlay.tv.settings.AppSettings;

import java.util.regex.Pattern;

/**
 * Applies settings passed on the launch intent, so a TV can be configured from a computer
 * without typing on the remote:
 *
 * <pre>
 * adb shell am start -n com.fantasyoverlay.tv/.MainActivity \
 *     --es sleeper_username YOUR_NAME --es league_id 1234567890 --ez start true
 * </pre>
 */
public final class LaunchConfig {
    static final String EXTRA_USERNAME = "sleeper_username";
    static final String EXTRA_LEAGUE_ID = "league_id";
    static final String EXTRA_SEASON = "season";
    static final String EXTRA_START = "start";

    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_.-]{1,40}");
    private static final Pattern LEAGUE_ID = Pattern.compile("[0-9]{1,30}");
    private static final Pattern SEASON = Pattern.compile("[0-9]{4}|");

    private LaunchConfig() {
    }

    /** @return true if any setting was applied. */
    public static boolean apply(Intent intent, AppSettings settings) {
        if (intent == null) {
            return false;
        }
        boolean changed = false;
        String username = intent.getStringExtra(EXTRA_USERNAME);
        if (username != null && USERNAME.matcher(username.trim()).matches()) {
            settings.setSleeperUsername(username);
            changed = true;
        }
        String leagueId = intent.getStringExtra(EXTRA_LEAGUE_ID);
        if (leagueId != null && LEAGUE_ID.matcher(leagueId.trim()).matches()) {
            settings.setLeague(leagueId, "");
            changed = true;
        }
        String season = intent.getStringExtra(EXTRA_SEASON);
        if (season != null && SEASON.matcher(season.trim()).matches()) {
            settings.setSeasonOverride(season);
            changed = true;
        }
        return changed;
    }

    public static boolean shouldStart(Intent intent) {
        return intent != null && intent.getBooleanExtra(EXTRA_START, false);
    }
}
