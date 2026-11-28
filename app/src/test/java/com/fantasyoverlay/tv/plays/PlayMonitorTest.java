package com.fantasyoverlay.tv.plays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.fantasyoverlay.tv.model.Alert;
import com.fantasyoverlay.tv.model.PlayerInfo;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PlayMonitorTest {
    private static final PlayerInfo SWIFT = new PlayerInfo("42", "Sam Swift", "Sam", "Swift", "BUF", "WR");
    private static final List<PlayerInfo> STARTERS = Collections.singletonList(SWIFT);

    private PlayMonitor monitor;
    private Map<String, String> teams;

    @Before
    public void setUp() throws Exception {
        monitor = new PlayMonitor();
        teams = new HashMap<>();
        teams.put("2", "BUF");
        // Prime the game so later scans report new plays.
        monitor.scan("game", plays(play("0", "Kickoff", "Opening kickoff", 0, false)), teams, STARTERS, 20);
    }

    private static JSONObject play(String id, String kind, String text, int yards, boolean scoring) throws Exception {
        return new JSONObject()
                .put("id", id)
                .put("type", new JSONObject().put("text", kind))
                .put("start", new JSONObject().put("team", new JSONObject().put("id", "2")))
                .put("text", text)
                .put("statYardage", yards)
                .put("scoringPlay", scoring);
    }

    private static JSONArray plays(JSONObject... plays) {
        return new JSONArray(Arrays.asList(plays));
    }

    @Test
    public void firstScanOfAGameNeverReplaysOldPlays() throws Exception {
        PlayMonitor fresh = new PlayMonitor();
        JSONArray old = plays(play("1", "Pass Reception", "J.Passer pass to S.Swift for 25 yards", 25, false));

        assertTrue(fresh.scan("g2", old, teams, STARTERS, 20).isEmpty());
    }

    @Test
    public void confirmedTouchdownIsReportedOnce() throws Exception {
        JSONArray feed = plays(play("2", "Receiving Touchdown", "J.Passer pass to S.Swift for 30 yards TOUCHDOWN", 30, true));

        List<Alert> first = monitor.scan("game", feed, teams, STARTERS, 20);
        List<Alert> second = monitor.scan("game", feed, teams, STARTERS, 20);

        assertEquals(1, first.size());
        assertEquals(Alert.Kind.TOUCHDOWN, first.get(0).kind);
        assertEquals("42", first.get(0).playerId);
        assertEquals(30, first.get(0).yards);
        assertTrue(second.isEmpty());
    }

    @Test
    public void bigReceptionAndBigRunAreRecognized() throws Exception {
        PlayerInfo runner = new PlayerInfo("7", "Riley Runner", "Riley", "Runner", "BUF", "RB");
        JSONArray feed = plays(
                play("3", "Pass Reception", "J.Passer pass to S.Swift for 22 yards", 22, false),
                play("4", "Rush", "R.Runner left end for 35 yards", 35, false));

        List<Alert> alerts = monitor.scan("game", feed, teams, Arrays.asList(SWIFT, runner), 20);

        assertEquals(2, alerts.size());
        assertEquals(Alert.Kind.BIG_RECEPTION, alerts.get(0).kind);
        assertEquals(Alert.Kind.BIG_RUN, alerts.get(1).kind);
    }

    @Test
    public void playsUnderTheYardThresholdAreIgnored() throws Exception {
        JSONArray feed = plays(play("5", "Pass Reception", "J.Passer pass to S.Swift for 10 yards", 10, false));

        assertTrue(monitor.scan("game", feed, teams, STARTERS, 20).isEmpty());
    }

    @Test
    public void unknownPlayersAreIgnored() throws Exception {
        JSONArray feed = plays(play("6", "Passing Touchdown", "J.Passer pass to K.Unknown for 30 yards", 30, true));

        assertTrue(monitor.scan("game", feed, teams, STARTERS, 20).isEmpty());
    }

    @Test
    public void touchdownTypeWithoutScoringFlagIsNotTrusted() throws Exception {
        JSONArray feed = plays(play("7", "Receiving Touchdown", "J.Passer pass to S.Swift for 5 yards", 5, false));

        assertTrue(monitor.scan("game", feed, teams, STARTERS, 20).isEmpty());
    }

    @Test
    public void ambiguousMatchesAreIgnored() throws Exception {
        PlayerInfo twin = new PlayerInfo("43", "Sid Swift", "Sid", "Swift", "BUF", "WR");
        JSONArray feed = plays(play("8", "Pass Reception", "J.Passer pass to S.Swift for 40 yards", 40, false));

        assertTrue(monitor.scan("game", feed, teams, Arrays.asList(SWIFT, twin), 20).isEmpty());
    }

    @Test
    public void teamAbbreviationsAreNormalized() throws Exception {
        assertEquals("WAS", PlayMonitor.normalizeTeam("WSH"));
        assertEquals("JAC", PlayMonitor.normalizeTeam("jax"));
        assertEquals("LAR", PlayMonitor.normalizeTeam("LA"));
        assertEquals("BUF", PlayMonitor.normalizeTeam("BUF"));
    }
}
