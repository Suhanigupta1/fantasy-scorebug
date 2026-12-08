package com.fantasyoverlay.tv.league;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.fantasyoverlay.tv.FakeSource;
import com.fantasyoverlay.tv.model.LeagueSummary;
import com.fantasyoverlay.tv.model.MatchupSnapshot;
import com.fantasyoverlay.tv.model.SeasonState;
import com.fantasyoverlay.tv.model.StarterLine;

import org.junit.Before;
import org.junit.Test;

import java.util.List;

public class SleeperProviderTest {
    private static final String API = SleeperProvider.API;
    private static final String LEAGUE = "555000111";

    private FakeSource source;
    private SleeperProvider provider;

    @Before
    public void setUp() {
        source = new FakeSource()
                .route(API + "/user/test_coach", "sleeper/user.json")
                .route(API + "/state/nfl", "sleeper/state.json")
                .route(API + "/user/1001/leagues/nfl/2026", "sleeper/leagues.json")
                .route(API + "/league/" + LEAGUE, "sleeper/league.json")
                .route(API + "/league/" + LEAGUE + "/rosters", "sleeper/rosters.json")
                .route(API + "/league/" + LEAGUE + "/users", "sleeper/users.json")
                .route(API + "/league/" + LEAGUE + "/matchups/7", "sleeper/matchups.json")
                .route(API + "/players/nfl", "sleeper/players.json");
        provider = new SleeperProvider(source);
    }

    @Test
    public void currentSeasonReadsWeekAndYear() throws Exception {
        SeasonState state = provider.currentSeason();

        assertEquals("2026", state.season);
        assertEquals(7, state.week);
    }

    @Test
    public void preseasonAlwaysShowsWeekOne() throws Exception {
        source.body(API + "/state/nfl", "{\"week\": 0, \"season\": \"2026\", \"season_type\": \"pre\"}");

        assertEquals(1, provider.currentSeason().week);
    }

    @Test
    public void findLeaguesListsEveryLeagueForTheSeason() throws Exception {
        List<LeagueSummary> leagues = provider.findLeagues("Test_Coach", "2026");

        assertEquals(2, leagues.size());
        assertEquals("Gridiron Legends", leagues.get(0).name);
        assertEquals("555000222", leagues.get(1).id);
    }

    @Test
    public void loadMatchupFindsCoOwnedRosterAndOpponent() throws Exception {
        MatchupSnapshot snapshot = provider.loadMatchup("test_coach", LEAGUE, 7);

        assertEquals("Gridiron Legends", snapshot.leagueName);
        assertEquals(2, snapshot.mine.rosterId);
        assertEquals("Shared Squad", snapshot.mine.teamName);
        assertEquals(101.25, snapshot.mine.points, 0.001);
        assertEquals("Ron's Rockets", snapshot.opponent.teamName);
        assertEquals("https://sleepercdn.com/uploads/team-ron.jpg", snapshot.opponent.avatarUrl);
        assertEquals(88.5, snapshot.opponent.points, 0.001);
    }

    @Test
    public void startersIncludeNamesPointsEmptySlotsAndUnknownPlayers() throws Exception {
        List<StarterLine> starters = provider.loadMatchup("test_coach", LEAGUE, 7).mine.starters;

        assertEquals(3, starters.size());
        assertEquals("Riley Runner", starters.get(0).player.fullName);
        assertEquals(31.25, starters.get(0).points, 0.001);
        assertTrue(starters.get(1).isEmptySlot());
        assertEquals("9999", starters.get(2).player.fullName);
        assertNull(starters.get(2).points);
    }

    @Test
    public void allStarterPlayersSkipsEmptySlots() throws Exception {
        MatchupSnapshot snapshot = provider.loadMatchup("test_coach", LEAGUE, 7);

        assertEquals(4, snapshot.allStarterPlayers().size());
    }

    @Test
    public void rosterWithoutMatchupIdIsABye() throws Exception {
        source.body(API + "/user/bye_bill", "{\"user_id\": \"4004\"}");

        MatchupSnapshot snapshot = provider.loadMatchup("bye_bill", LEAGUE, 7);

        assertTrue(snapshot.isBye());
        assertNull(snapshot.opponent);
    }

    @Test
    public void unknownUsernameGivesAClearError() {
        source.body(API + "/user/nobody", "null");

        try {
            provider.loadMatchup("nobody", LEAGUE, 7);
            fail("Expected LeagueException");
        } catch (LeagueException e) {
            assertTrue(e.getMessage().contains("not found"));
        } catch (Exception e) {
            fail("Unexpected " + e);
        }
    }

    @Test
    public void userWithoutATeamInTheLeagueGivesAClearError() {
        source.body(API + "/user/outsider", "{\"user_id\": \"7777\"}");

        try {
            provider.loadMatchup("outsider", LEAGUE, 7);
            fail("Expected LeagueException");
        } catch (LeagueException e) {
            assertTrue(e.getMessage().contains("don't own a team"));
        } catch (Exception e) {
            fail("Unexpected " + e);
        }
    }

    @Test
    public void invalidInputIsRejectedBeforeAnyNetworkCall() {
        try {
            provider.loadMatchup("test_coach", "12/../../evil", 7);
            fail("Expected LeagueException");
        } catch (LeagueException expected) {
            assertTrue(source.requested.isEmpty());
        } catch (Exception e) {
            fail("Unexpected " + e);
        }
    }

    @Test
    public void lookupsAreCachedBetweenRefreshes() throws Exception {
        provider.loadMatchup("test_coach", LEAGUE, 7);
        int firstRound = source.requested.size();
        provider.loadMatchup("test_coach", LEAGUE, 7);

        // Second refresh skips the user, league name and player catalog lookups.
        assertEquals(firstRound - 3, source.requested.size() - firstRound);
    }

    @Test
    public void playerPhotoUrlRejectsUnsafeIds() {
        assertEquals("https://sleepercdn.com/content/nfl/players/thumb/9001.jpg", provider.playerPhotoUrl("9001"));
        assertEquals("", provider.playerPhotoUrl("0"));
        assertEquals("", provider.playerPhotoUrl("../x"));
    }

    @Test
    public void defensesUseTheirTeamLogo() {
        assertEquals("https://sleepercdn.com/images/team_logos/nfl/buf.png", provider.playerPhotoUrl("BUF"));
        assertEquals("https://sleepercdn.com/images/team_logos/nfl/kc.png", provider.playerPhotoUrl("KC"));
    }
}
