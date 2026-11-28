package com.fantasyoverlay.tv.plays;

import com.fantasyoverlay.tv.model.Alert;
import com.fantasyoverlay.tv.model.PlayerInfo;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Conservative recognition of big plays in ESPN play-by-play.
 *
 * <p>A play becomes an alert only when exactly one starter on the right NFL team matches
 * the play text. Ambiguous or unsupported plays are ignored. The first scan of each game is
 * a baseline, so plays that happened before the scorebug started are never shown.
 */
public final class PlayMonitor {
    private static final int MAX_REMEMBERED_PLAYS = 3_000;

    /** A starter prepared for matching: "Stefon Diggs" on BUF becomes token "S.Diggs". */
    static final class Candidate {
        final PlayerInfo player;
        final String team;
        final String token;

        Candidate(PlayerInfo player) {
            this.player = player;
            this.team = normalizeTeam(player.team);
            this.token = player.firstName.length() > 0 && player.lastName.length() > 1
                    ? player.firstName.charAt(0) + "." + player.lastName.replace(" ", "-")
                    : "";
        }
    }

    private final Set<String> primedGames = new HashSet<>();
    private final LinkedHashSet<String> seenPlays = new LinkedHashSet<>();

    /** ESPN and Sleeper disagree on a few abbreviations; map both onto one spelling. */
    public static String normalizeTeam(String team) {
        if (team == null) {
            return null;
        }
        String upper = team.toUpperCase(Locale.US);
        switch (upper) {
            case "WSH":
                return "WAS";
            case "JAX":
                return "JAC";
            case "LA":
                return "LAR";
            default:
                return upper;
        }
    }

    /**
     * @param gameId     ESPN event ID
     * @param plays      every play in the game so far
     * @param teamsById  ESPN team ID to team abbreviation for this game
     * @param starters   starters from both fantasy teams
     * @param minYards   distance a non-scoring play needs to count as "big"
     */
    public List<Alert> scan(String gameId, JSONArray plays, Map<String, String> teamsById,
                            Collection<PlayerInfo> starters, int minYards) {
        List<Alert> out = new ArrayList<>();
        if (plays == null) {
            return out;
        }
        List<Candidate> candidates = new ArrayList<>();
        for (PlayerInfo player : starters) {
            candidates.add(new Candidate(player));
        }
        boolean baseline = !primedGames.contains(gameId);
        for (int i = 0; i < plays.length(); i++) {
            JSONObject play = plays.optJSONObject(i);
            if (play == null || !remember(gameId, play.optString("id", "")) || baseline) {
                continue;
            }
            Alert alert = recognize(play, teamsById, candidates, minYards);
            if (alert != null) {
                out.add(alert);
            }
        }
        primedGames.add(gameId);
        return out;
    }

    /** Returns true the first time a play is seen. */
    private boolean remember(String gameId, String playId) {
        if (playId.isEmpty() || !seenPlays.add(gameId + ":" + playId)) {
            return false;
        }
        while (seenPlays.size() > MAX_REMEMBERED_PLAYS) {
            seenPlays.remove(seenPlays.iterator().next());
        }
        return true;
    }

    private static Alert recognize(JSONObject play, Map<String, String> teamsById,
                                   List<Candidate> candidates, int minYards) {
        JSONObject type = play.optJSONObject("type");
        JSONObject start = play.optJSONObject("start");
        JSONObject teamObject = start == null ? null : start.optJSONObject("team");
        if (type == null || teamObject == null) {
            return null;
        }
        String team = normalizeTeam(teamsById.get(teamObject.optString("id")));
        if (team == null) {
            return null;
        }
        String kind = type.optString("text", "").toLowerCase(Locale.US);
        boolean touchdown = kind.contains("touchdown") && play.optBoolean("scoringPlay", false);
        boolean reception = kind.contains("reception")
                || kind.contains("receiving touchdown")
                || kind.contains("passing touchdown");
        boolean rush = kind.contains("rush") || kind.contains("rushing touchdown");
        int yards = play.optInt("statYardage", 0);
        if ((!reception && !rush) || (!touchdown && yards < minYards)) {
            return null;
        }
        Candidate match = uniqueMatch(play.optString("text", ""), team, candidates, reception);
        if (match == null) {
            return null;
        }
        Alert.Kind alertKind = touchdown ? Alert.Kind.TOUCHDOWN
                : reception ? Alert.Kind.BIG_RECEPTION
                : Alert.Kind.BIG_RUN;
        return Alert.play(alertKind, match.player.id, match.player.fullName, Math.max(yards, 0));
    }

    /** The single candidate named in {@code description}, or {@code null} if zero or several. */
    private static Candidate uniqueMatch(String description, String team,
                                         List<Candidate> candidates, boolean reception) {
        Candidate found = null;
        int count = 0;
        for (Candidate candidate : candidates) {
            if (candidate.token.isEmpty() || !team.equals(candidate.team)) {
                continue;
            }
            String token = Pattern.quote(candidate.token);
            String pattern = reception
                    ? "(?i)\\bto\\s+" + token + "(?![A-Za-z])"
                    : "(?i)(?:^|[ )])" + token + "\\s+(?:left|right|up|for|scrambles|sacked)\\b";
            if (Pattern.compile(pattern).matcher(description).find()) {
                found = candidate;
                count++;
            }
        }
        return count == 1 ? found : null;
    }
}
