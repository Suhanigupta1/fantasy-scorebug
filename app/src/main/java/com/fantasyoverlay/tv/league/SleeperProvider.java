package com.fantasyoverlay.tv.league;

import android.util.Log;

import com.fantasyoverlay.tv.model.LeagueSummary;
import com.fantasyoverlay.tv.model.MatchupSnapshot;
import com.fantasyoverlay.tv.model.PlayerInfo;
import com.fantasyoverlay.tv.model.SeasonState;
import com.fantasyoverlay.tv.model.StarterLine;
import com.fantasyoverlay.tv.model.TeamSide;
import com.fantasyoverlay.tv.net.JsonSource;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Reads leagues and matchups from Sleeper's public, read-only API (no key needed).
 * API reference: https://docs.sleeper.com
 */
public final class SleeperProvider implements LeagueProvider {
    private static final String TAG = "SleeperProvider";
    static final String API = "https://api.sleeper.app/v1";
    private static final String AVATAR_THUMBS = "https://sleepercdn.com/avatars/thumbs/";
    private static final String PLAYER_THUMBS = "https://sleepercdn.com/content/nfl/players/thumb/";
    private static final String TEAM_LOGOS = "https://sleepercdn.com/images/team_logos/nfl/";
    private static final String CDN_PREFIX = "https://sleepercdn.com/";

    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_.-]{1,40}");
    private static final Pattern NUMERIC_ID = Pattern.compile("[0-9]{1,30}");
    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9_-]{1,64}");
    private static final Pattern SEASON = Pattern.compile("[0-9]{4}");

    private static final int FIRST_WEEK = 1;
    private static final int LAST_WEEK = 18;
    private static final int NO_ROSTER = -1;

    private final JsonSource source;
    private final Map<String, String> userIds = new HashMap<>();
    private final Map<String, Integer> rosterIds = new HashMap<>();
    private final Map<String, String> leagueNames = new HashMap<>();
    /** Lazily loaded; retried on the next refresh if the download fails. */
    private Map<String, PlayerInfo> players;

    public SleeperProvider(JsonSource source) {
        this.source = source;
    }

    @Override
    public SeasonState currentSeason() throws IOException, LeagueException {
        JSONObject state = object("/state/nfl");
        String type = state.optString("season_type", "");
        int week = "pre".equals(type)
                ? FIRST_WEEK
                : clamp(state.optInt("week", FIRST_WEEK), FIRST_WEEK, LAST_WEEK);
        return new SeasonState(state.optString("season", ""), week, type);
    }

    @Override
    public List<LeagueSummary> findLeagues(String username, String season)
            throws IOException, LeagueException {
        if (!SEASON.matcher(season).matches()) {
            throw new LeagueException("Season must be a four-digit year, e.g. 2026");
        }
        JSONArray leagues = array("/user/" + userId(username) + "/leagues/nfl/" + season);
        List<LeagueSummary> out = new ArrayList<>();
        for (int i = 0; i < leagues.length(); i++) {
            JSONObject league = leagues.optJSONObject(i);
            if (league == null) {
                continue;
            }
            String id = league.optString("league_id", "");
            String name = league.optString("name", "").trim();
            if (NUMERIC_ID.matcher(id).matches()) {
                out.add(new LeagueSummary(id, name.isEmpty() ? id : name, season));
                leagueNames.put(id, name.isEmpty() ? id : name);
            }
        }
        return out;
    }

    @Override
    public MatchupSnapshot loadMatchup(String username, String leagueId, int week)
            throws IOException, LeagueException {
        if (!NUMERIC_ID.matcher(leagueId).matches()) {
            throw new LeagueException("League ID should be digits only");
        }
        String userId = userId(username);
        String prefix = "/league/" + leagueId;
        JSONArray rosters = array(prefix + "/rosters");
        int rosterId = rosterId(leagueId, userId, rosters);
        JSONArray matchups = array(prefix + "/matchups/" + week);
        JSONObject mine = findByRoster(matchups, rosterId);
        if (mine == null) {
            throw new LeagueException("No matchup found for week " + week);
        }
        JSONObject opponent = findOpponent(matchups, mine, rosterId);
        JSONArray users = array(prefix + "/users");
        Map<String, PlayerInfo> catalog = players();
        TeamSide mySide = side(mine, rosters, users, catalog);
        TeamSide theirSide = opponent == null ? null : side(opponent, rosters, users, catalog);
        return new MatchupSnapshot(leagueName(leagueId), week, mySide, theirSide);
    }

    @Override
    public String playerPhotoUrl(String playerId) {
        if (PlayerInfo.isTeamDefenseId(playerId)) {
            return teamLogoUrl(playerId);
        }
        return SAFE_ID.matcher(playerId).matches() && !"0".equals(playerId)
                ? PLAYER_THUMBS + playerId + ".jpg"
                : "";
    }

    /** The NFL team's logo on Sleeper's CDN, for an abbreviation such as "BUF". */
    static String teamLogoUrl(String team) {
        return PlayerInfo.isTeamDefenseId(team) ? TEAM_LOGOS + team.toLowerCase(java.util.Locale.US) + ".png" : "";
    }

    // ---- Lookups (cached for the life of the provider) -------------------------------------

    private String userId(String username) throws IOException, LeagueException {
        String key = username.trim().toLowerCase(java.util.Locale.US);
        if (!USERNAME.matcher(key).matches()) {
            throw new LeagueException("That doesn't look like a Sleeper username");
        }
        String cached = userIds.get(key);
        if (cached != null) {
            return cached;
        }
        String body = source.get(API + "/user/" + key);
        if (body == null || body.trim().isEmpty() || "null".equals(body.trim())) {
            throw new LeagueException("Sleeper user \"" + username.trim() + "\" not found");
        }
        String id = parseObject(body).optString("user_id", "");
        if (!NUMERIC_ID.matcher(id).matches()) {
            throw new LeagueException("Sleeper user \"" + username.trim() + "\" not found");
        }
        userIds.put(key, id);
        return id;
    }

    private int rosterId(String leagueId, String userId, JSONArray rosters) throws LeagueException {
        String key = leagueId + ":" + userId;
        Integer cached = rosterIds.get(key);
        if (cached != null) {
            return cached;
        }
        int found = findRosterId(rosters, userId);
        if (found == NO_ROSTER) {
            throw new LeagueException("You don't own a team in this league");
        }
        rosterIds.put(key, found);
        return found;
    }

    private String leagueName(String leagueId) throws IOException, LeagueException {
        String cached = leagueNames.get(leagueId);
        if (cached != null) {
            return cached;
        }
        String name = object("/league/" + leagueId).optString("name", "").trim();
        String resolved = name.isEmpty() ? "League " + leagueId : name;
        leagueNames.put(leagueId, resolved);
        return resolved;
    }

    private Map<String, PlayerInfo> players() {
        if (players != null) {
            return players;
        }
        try {
            players = parsePlayers(parseObject(source.get(API + "/players/nfl")));
            return players;
        } catch (IOException | LeagueException e) {
            Log.w(TAG, "Player catalog unavailable; showing player IDs for now", e);
            return Collections.emptyMap();
        }
    }

    // ---- Parsing (package-private for unit tests) ------------------------------------------

    static int findRosterId(JSONArray rosters, String userId) {
        for (int i = 0; i < rosters.length(); i++) {
            JSONObject roster = rosters.optJSONObject(i);
            if (roster == null) {
                continue;
            }
            boolean owns = userId.equals(roster.optString("owner_id"));
            JSONArray coOwners = roster.optJSONArray("co_owners");
            if (coOwners != null) {
                for (int j = 0; j < coOwners.length() && !owns; j++) {
                    owns = userId.equals(coOwners.optString(j));
                }
            }
            if (owns) {
                return roster.optInt("roster_id", NO_ROSTER);
            }
        }
        return NO_ROSTER;
    }

    static JSONObject findByRoster(JSONArray matchups, int rosterId) {
        for (int i = 0; i < matchups.length(); i++) {
            JSONObject matchup = matchups.optJSONObject(i);
            if (matchup != null && matchup.optInt("roster_id", NO_ROSTER) == rosterId) {
                return matchup;
            }
        }
        return null;
    }

    /** The other roster sharing {@code mine}'s matchup_id, or {@code null} on a bye. */
    static JSONObject findOpponent(JSONArray matchups, JSONObject mine, int rosterId) {
        if (mine.isNull("matchup_id")) {
            return null;
        }
        int matchupId = mine.optInt("matchup_id", -1);
        if (matchupId < 0) {
            return null;
        }
        for (int i = 0; i < matchups.length(); i++) {
            JSONObject other = matchups.optJSONObject(i);
            if (other != null
                    && other.optInt("roster_id", NO_ROSTER) != rosterId
                    && !other.isNull("matchup_id")
                    && other.optInt("matchup_id", -2) == matchupId) {
                return other;
            }
        }
        return null;
    }

    static TeamSide side(JSONObject matchup, JSONArray rosters, JSONArray users,
                         Map<String, PlayerInfo> catalog) {
        int rosterId = matchup.optInt("roster_id", NO_ROSTER);
        JSONObject owner = ownerOf(rosterId, rosters, users);
        return new TeamSide(rosterId, teamName(owner), avatarUrl(owner),
                matchup.optDouble("points", 0), starters(matchup, catalog));
    }

    static List<StarterLine> starters(JSONObject matchup, Map<String, PlayerInfo> catalog) {
        List<StarterLine> out = new ArrayList<>();
        JSONArray starters = matchup.optJSONArray("starters");
        JSONObject points = matchup.optJSONObject("players_points");
        if (starters == null) {
            return out;
        }
        for (int i = 0; i < starters.length(); i++) {
            String id = starters.optString(i, "");
            PlayerInfo player = catalog.get(id);
            Double scored = points != null && points.has(id) ? points.optDouble(id, 0) : null;
            out.add(new StarterLine(player == null ? PlayerInfo.unknown(id) : player, scored));
        }
        return out;
    }

    static Map<String, PlayerInfo> parsePlayers(JSONObject all) {
        Map<String, PlayerInfo> out = new HashMap<>();
        Iterator<String> keys = all.keys();
        while (keys.hasNext()) {
            String id = keys.next();
            JSONObject p = all.optJSONObject(id);
            if (p != null) {
                out.put(id, new PlayerInfo(id, p.optString("full_name", ""),
                        p.optString("first_name", ""), p.optString("last_name", ""),
                        p.optString("team", ""), p.optString("position", "")));
            }
        }
        return out;
    }

    private static JSONObject ownerOf(int rosterId, JSONArray rosters, JSONArray users) {
        String ownerId = "";
        for (int i = 0; i < rosters.length(); i++) {
            JSONObject roster = rosters.optJSONObject(i);
            if (roster != null && roster.optInt("roster_id", NO_ROSTER) == rosterId) {
                ownerId = roster.optString("owner_id", "");
            }
        }
        for (int i = 0; i < users.length(); i++) {
            JSONObject user = users.optJSONObject(i);
            if (user != null && !ownerId.isEmpty() && ownerId.equals(user.optString("user_id"))) {
                return user;
            }
        }
        return null;
    }

    /** The team name if the owner set one, otherwise their display name. */
    static String teamName(JSONObject user) {
        if (user == null) {
            return "Unknown";
        }
        JSONObject metadata = user.optJSONObject("metadata");
        String team = metadata == null ? "" : metadata.optString("team_name", "").trim();
        return team.isEmpty() ? user.optString("display_name", "Unknown") : team;
    }

    /** A team-specific avatar URL if set, otherwise the owner's account avatar. */
    static String avatarUrl(JSONObject user) {
        if (user == null) {
            return "";
        }
        JSONObject metadata = user.optJSONObject("metadata");
        String teamAvatar = metadata == null ? "" : metadata.optString("avatar", "");
        if (teamAvatar.startsWith(CDN_PREFIX)) {
            return teamAvatar;
        }
        String avatarId = user.optString("avatar", "");
        return SAFE_ID.matcher(avatarId).matches() && !"null".equals(avatarId)
                ? AVATAR_THUMBS + avatarId
                : "";
    }

    // ---- Helpers ---------------------------------------------------------------------------

    private JSONObject object(String path) throws IOException, LeagueException {
        return parseObject(source.get(API + path));
    }

    private JSONArray array(String path) throws IOException, LeagueException {
        String body = source.get(API + path);
        if (body == null || "null".equals(body.trim())) {
            return new JSONArray();
        }
        try {
            return new JSONArray(body);
        } catch (JSONException e) {
            throw new LeagueException("Unexpected response from Sleeper", e);
        }
    }

    private static JSONObject parseObject(String body) throws LeagueException {
        try {
            return new JSONObject(body);
        } catch (JSONException e) {
            throw new LeagueException("Unexpected response from Sleeper", e);
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
