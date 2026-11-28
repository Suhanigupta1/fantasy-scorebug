package com.fantasyoverlay.tv.scoring;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.fantasyoverlay.tv.model.Alert;
import com.fantasyoverlay.tv.model.MatchupSnapshot;
import com.fantasyoverlay.tv.model.PlayerInfo;
import com.fantasyoverlay.tv.model.StarterLine;
import com.fantasyoverlay.tv.model.TeamSide;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class ScoreTrackerTest {
    private static final PlayerInfo SWIFT = new PlayerInfo("9001", "Sam Swift", "Sam", "Swift", "BUF", "WR");
    private static final PlayerInfo RUNNER = new PlayerInfo("9002", "Riley Runner", "Riley", "Runner", "KC", "RB");

    private static MatchupSnapshot snapshot(int week, double swift, Double runner) {
        TeamSide mine = new TeamSide(1, "Mine", "", swift, Arrays.asList(new StarterLine(SWIFT, swift)));
        TeamSide theirs = new TeamSide(2, "Theirs", "", 0, Arrays.asList(new StarterLine(RUNNER, runner)));
        return new MatchupSnapshot("Test League", week, mine, theirs);
    }

    @Test
    public void firstSnapshotIsABaselineWithNoAlerts() {
        ScoreTracker tracker = new ScoreTracker();

        assertTrue(tracker.update("L", snapshot(7, 10, 4.0), 0.1).isEmpty());
    }

    @Test
    public void pointGainsAboveThresholdBecomeAlertsForBothTeams() {
        ScoreTracker tracker = new ScoreTracker();
        tracker.update("L", snapshot(7, 10, 4.0), 0.1);

        List<Alert> alerts = tracker.update("L", snapshot(7, 16.5, 10.0), 0.1);

        assertEquals(2, alerts.size());
        for (Alert alert : alerts) {
            assertEquals(Alert.Kind.POINTS, alert.kind);
            if (alert.playerId.equals("9001")) {
                assertEquals(6.5, alert.pointsDelta, 0.001);
                assertEquals(16.5, alert.pointsTotal, 0.001);
            }
        }
    }

    @Test
    public void smallGainsAndLossesAreIgnored() {
        ScoreTracker tracker = new ScoreTracker();
        tracker.update("L", snapshot(7, 10, 4.0), 1.0);

        assertTrue(tracker.update("L", snapshot(7, 10.5, 2.0), 1.0).isEmpty());
    }

    @Test
    public void newWeekOrLeagueStartsAFreshBaseline() {
        ScoreTracker tracker = new ScoreTracker();
        tracker.update("L", snapshot(7, 10, 4.0), 0.1);

        assertTrue(tracker.update("L", snapshot(8, 30, 30.0), 0.1).isEmpty());
        assertTrue(tracker.update("Other", snapshot(8, 40, 40.0), 0.1).isEmpty());
    }

    @Test
    public void playersWithoutPointsYetAreSkipped() {
        ScoreTracker tracker = new ScoreTracker();
        tracker.update("L", snapshot(7, 10, null), 0.1);

        List<Alert> alerts = tracker.update("L", snapshot(7, 10, 12.0), 0.1);

        assertTrue(alerts.isEmpty());
    }
}
