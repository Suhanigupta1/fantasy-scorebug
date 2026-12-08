package com.fantasyoverlay.tv.league;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.fantasyoverlay.tv.model.MatchupSnapshot;
import com.fantasyoverlay.tv.net.JsonSource;

import org.junit.Test;

import java.util.Random;

public class DemoProviderTest {

    @Test
    public void demoUsernameSelectsTheDemoProvider() {
        JsonSource unused = url -> {
            throw new AssertionError("demo mode must not touch the network");
        };

        assertTrue(LeagueProviders.forUser(" Demo ", unused) instanceof DemoProvider);
        assertTrue(LeagueProviders.forUser("someone", unused) instanceof SleeperProvider);
        assertFalse(LeagueProviders.isDemo(null));
    }

    @Test
    public void listsOneLeagueThatLoadsAFullMatchup() {
        DemoProvider demo = new DemoProvider(new Random(1));

        assertEquals(1, demo.findLeagues("demo", "2026").size());
        MatchupSnapshot snapshot = demo.loadMatchup("demo", DemoProvider.LEAGUE_ID, 7);

        assertEquals(9, snapshot.mine.starters.size());
        assertFalse(snapshot.isBye());
        assertEquals(18, snapshot.allStarterPlayers().size());
    }

    @Test
    public void scoresNeverGoDownAndTotalsMatchStarters() {
        DemoProvider demo = new DemoProvider(new Random(42));
        double before = demo.loadMatchup("demo", "1", 7).mine.points;

        for (int i = 0; i < 20; i++) {
            MatchupSnapshot next = demo.loadMatchup("demo", "1", 7);
            double sum = 0;
            for (int s = 0; s < next.mine.starters.size(); s++) {
                sum += next.mine.starters.get(s).points;
            }
            assertTrue(next.mine.points >= before);
            assertEquals(sum, next.mine.points, 0.01);
            before = next.mine.points;
        }
    }
}
