package com.fantasyoverlay.tv.plays;

import android.util.Log;

import com.fantasyoverlay.tv.model.Alert;
import com.fantasyoverlay.tv.model.PlayerInfo;
import com.fantasyoverlay.tv.net.JsonSource;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Polls ESPN's public NFL scoreboard and game summaries for in-progress games that involve
 * one of the matchup's starters, and hands their plays to {@link PlayMonitor}.
 *
 * <p>ESPN's feed is unofficial and undocumented. Any failure here is logged and skipped;
 * the scorebug keeps working from Sleeper alone.
 */
public final class EspnPlayFeed {
    private static final String TAG = "EspnPlayFeed";
    private static final String BASE = "https://site.api.espn.com/apis/site/v2/sports/football/nfl";
    private static final int REGULAR_SEASON = 2;
    private static final String IN_PROGRESS = "in";

    private final JsonSource source;
    private final PlayMonitor monitor = new PlayMonitor();

    public EspnPlayFeed(JsonSource source) {
        this.source = source;
    }

    public List<Alert> poll(String season, int week, Collection<PlayerInfo> starters,
                            int minYards) throws IOException {
        List<Alert> out = new ArrayList<>();
        if (starters.isEmpty() || !season.matches("[0-9]{4}")) {
            return out;
        }
        JSONObject board;
        try {
            board = new JSONObject(source.get(BASE + "/scoreboard?seasontype=" + REGULAR_SEASON
                    + "&week=" + week + "&season=" + season));
        } catch (JSONException e) {
            throw new IOException("Unexpected ESPN scoreboard response", e);
        }
        if (!isWeek(board, Integer.parseInt(season), week)) {
            return out;
        }
        Set<String> starterTeams = new HashSet<>();
        for (PlayerInfo player : starters) {
            starterTeams.add(PlayMonitor.normalizeTeam(player.team));
        }
        JSONArray games = board.optJSONArray("events");
        for (int i = 0; games != null && i < games.length(); i++) {
            JSONObject game = games.optJSONObject(i);
            Map<String, String> teams = new HashMap<>();
            if (game == null || !isRelevantLiveGame(game, starterTeams, teams)) {
                continue;
            }
            String gameId = game.optString("id", "");
            if (!gameId.matches("[0-9]+")) {
                continue;
            }
            try {
                JSONArray plays = playsOf(new JSONObject(source.get(BASE + "/summary?event=" + gameId)));
                out.addAll(monitor.scan(gameId, plays, teams, starters, minYards));
            } catch (IOException | JSONException e) {
                Log.w(TAG, "Game feed unavailable for event " + gameId, e);
            }
        }
        return out;
    }

    /** Guards against ESPN answering with a different season or week than we asked for. */
    private static boolean isWeek(JSONObject board, int season, int week) {
        JSONObject seasonObject = board.optJSONObject("season");
        JSONObject weekObject = board.optJSONObject("week");
        return seasonObject != null && seasonObject.optInt("year") == season
                && weekObject != null && weekObject.optInt("number") == week;
    }

    /** True for an in-progress game featuring a starter's team; fills {@code teams}. */
    private static boolean isRelevantLiveGame(JSONObject game, Set<String> starterTeams,
                                              Map<String, String> teams) {
        JSONArray competitions = game.optJSONArray("competitions");
        JSONObject competition = competitions == null ? null : competitions.optJSONObject(0);
        JSONObject status = competition == null ? null : competition.optJSONObject("status");
        JSONObject type = status == null ? null : status.optJSONObject("type");
        JSONArray sides = competition == null ? null : competition.optJSONArray("competitors");
        if (type == null || sides == null || !IN_PROGRESS.equals(type.optString("state"))) {
            return false;
        }
        boolean relevant = false;
        for (int i = 0; i < sides.length(); i++) {
            JSONObject side = sides.optJSONObject(i);
            JSONObject team = side == null ? null : side.optJSONObject("team");
            if (team == null) {
                continue;
            }
            String abbreviation = team.optString("abbreviation", "");
            teams.put(team.optString("id"), abbreviation);
            relevant |= starterTeams.contains(PlayMonitor.normalizeTeam(abbreviation));
        }
        return relevant;
    }

    /** Flattens previous drives plus the current drive into one list of plays. */
    static JSONArray playsOf(JSONObject summary) {
        JSONArray all = new JSONArray();
        JSONObject drives = summary.optJSONObject("drives");
        if (drives == null) {
            return all;
        }
        JSONArray previous = drives.optJSONArray("previous");
        for (int i = 0; previous != null && i < previous.length(); i++) {
            JSONObject drive = previous.optJSONObject(i);
            if (drive != null) {
                append(all, drive.optJSONArray("plays"));
            }
        }
        JSONObject current = drives.optJSONObject("current");
        if (current != null) {
            append(all, current.optJSONArray("plays"));
        }
        return all;
    }

    private static void append(JSONArray to, JSONArray from) {
        for (int i = 0; from != null && i < from.length(); i++) {
            to.put(from.opt(i));
        }
    }
}
