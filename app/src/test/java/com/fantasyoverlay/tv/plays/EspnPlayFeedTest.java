package com.fantasyoverlay.tv.plays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.fantasyoverlay.tv.FakeSource;
import com.fantasyoverlay.tv.model.Alert;
import com.fantasyoverlay.tv.model.PlayerInfo;

import org.json.JSONObject;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class EspnPlayFeedTest {
    private static final String BASE = "https://site.api.espn.com/apis/site/v2/sports/football/nfl";
    private static final String SCOREBOARD = BASE + "/scoreboard?seasontype=2&week=7&season=2026";
    private static final String SUMMARY_401 = BASE + "/summary?event=401";
    private static final List<PlayerInfo> STARTERS = Arrays.asList(
            new PlayerInfo("9001", "Sam Swift", "Sam", "Swift", "BUF", "WR"),
            new PlayerInfo("9002", "Riley Runner", "Riley", "Runner", "KC", "RB"));

    @Test
    public void reportsNewPlaysFromLiveGamesWithStarters() throws Exception {
        FakeSource source = new FakeSource()
                .route(SCOREBOARD, "espn/scoreboard.json")
                .route(SUMMARY_401, "espn/summary-401-before.json");
        EspnPlayFeed feed = new EspnPlayFeed(source);

        assertTrue("first poll is a baseline", feed.poll("2026", 7, STARTERS, 20).isEmpty());

        source.route(SUMMARY_401, "espn/summary-401-after.json");
        List<Alert> alerts = feed.poll("2026", 7, STARTERS, 20);

        assertEquals(1, alerts.size());
        assertEquals(Alert.Kind.TOUCHDOWN, alerts.get(0).kind);
        assertEquals("Sam Swift", alerts.get(0).playerName);
    }

    @Test
    public void skipsFinishedGamesAndGamesWithoutStarters() throws Exception {
        FakeSource source = new FakeSource()
                .route(SCOREBOARD, "espn/scoreboard.json")
                .route(SUMMARY_401, "espn/summary-401-before.json");

        new EspnPlayFeed(source).poll("2026", 7, STARTERS, 20);

        // 402 (KC) is final and 403 has no starters: only 401 is fetched.
        assertFalse(source.requested.contains(BASE + "/summary?event=402"));
        assertFalse(source.requested.contains(BASE + "/summary?event=403"));
        assertTrue(source.requested.contains(SUMMARY_401));
    }

    @Test
    public void ignoresAScoreboardForADifferentWeek() throws Exception {
        FakeSource source = new FakeSource().route(BASE + "/scoreboard?seasontype=2&week=8&season=2026",
                "espn/scoreboard.json");

        assertTrue(new EspnPlayFeed(source).poll("2026", 8, STARTERS, 20).isEmpty());
        assertEquals(1, source.requested.size());
    }

    @Test
    public void invalidSeasonMakesNoRequests() throws Exception {
        FakeSource source = new FakeSource();

        assertTrue(new EspnPlayFeed(source).poll("20x6", 7, STARTERS, 20).isEmpty());
        assertTrue(source.requested.isEmpty());
    }

    @Test
    public void playsOfFlattensPreviousAndCurrentDrives() throws Exception {
        JSONObject summary = new JSONObject(FakeSource.read("espn/summary-401-after.json"));

        assertEquals(2, EspnPlayFeed.playsOf(summary).length());
    }
}
