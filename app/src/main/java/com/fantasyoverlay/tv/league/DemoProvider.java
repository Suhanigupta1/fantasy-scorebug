package com.fantasyoverlay.tv.league;

import com.fantasyoverlay.tv.model.LeagueSummary;
import com.fantasyoverlay.tv.model.MatchupSnapshot;
import com.fantasyoverlay.tv.model.PlayerInfo;
import com.fantasyoverlay.tv.model.SeasonState;
import com.fantasyoverlay.tv.model.StarterLine;
import com.fantasyoverlay.tv.model.TeamSide;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * A fictional league whose scores tick up on every refresh. Enter "demo" as the username
 * to try the scorebug without an account, take screenshots, or develop in the off-season.
 * Every team and player here is made up.
 */
public final class DemoProvider implements LeagueProvider {
    public static final String USERNAME = "demo";
    public static final String LEAGUE_ID = "1";
    static final String LEAGUE_NAME = "Demo League";
    private static final int WEEK = 7;
    private static final int MAX_GAINS_PER_REFRESH = 2;
    private static final double MAX_GAIN = 6.5;

    private static final String[][] MY_STARTERS = {
            {"d1", "Jordan Vale", "QB"}, {"d2", "Marcus Hale", "RB"}, {"d3", "Tyrese Banks", "RB"},
            {"d4", "Devon Price", "WR"}, {"d5", "Eli Navarro", "WR"}, {"d6", "Owen Clarke", "TE"},
            {"d7", "Andre Fields", "FLEX"}, {"d8", "Luca Moretti", "K"}, {"BUF", "Buffalo Bills", "DEF"},
    };
    private static final String[][] THEIR_STARTERS = {
            {"d11", "Cam Whitfield", "QB"}, {"d12", "Isaiah Cole", "RB"}, {"d13", "Ray Dorsey", "RB"},
            {"d14", "Nico Alvarez", "WR"}, {"d15", "Grant Holloway", "WR"}, {"d16", "Sam Ortega", "TE"},
            {"d17", "Victor Lane", "FLEX"}, {"d18", "Theo Brandt", "K"}, {"KC", "Kansas City Chiefs", "DEF"},
    };

    private final Random random;
    private final double[] myPoints;
    private final double[] theirPoints;

    public DemoProvider() {
        this(new Random());
    }

    DemoProvider(Random random) {
        this.random = random;
        myPoints = new double[] {14.2, 9.8, 6.1, 11.4, 3.9, 5.0, 7.3, 4.0, 6.0};
        theirPoints = new double[] {17.6, 12.3, 2.8, 8.9, 10.1, 1.7, 6.6, 3.0, 2.0};
    }

    @Override
    public SeasonState currentSeason() {
        return new SeasonState(String.valueOf(Calendar.getInstance().get(Calendar.YEAR)), WEEK, "regular");
    }

    @Override
    public List<LeagueSummary> findLeagues(String username, String season) {
        return Collections.singletonList(new LeagueSummary(LEAGUE_ID, LEAGUE_NAME, season));
    }

    @Override
    public MatchupSnapshot loadMatchup(String username, String leagueId, int week) {
        score(myPoints);
        score(theirPoints);
        TeamSide mine = side(1, "Couch Commanders", MY_STARTERS, myPoints);
        TeamSide theirs = side(2, "Remote Control Raiders", THEIR_STARTERS, theirPoints);
        return new MatchupSnapshot(LEAGUE_NAME, WEEK, mine, theirs);
    }

    @Override
    public String playerPhotoUrl(String playerId) {
        // Demo players are fictional and have no photos; the demo defenses are real teams.
        return SleeperProvider.teamLogoUrl(playerId);
    }

    /** A couple of random starters gain between 0.5 and 6.5 points. */
    private void score(double[] points) {
        int gains = random.nextInt(MAX_GAINS_PER_REFRESH + 1);
        for (int i = 0; i < gains; i++) {
            int slot = random.nextInt(points.length);
            double gain = 0.5 + random.nextDouble() * (MAX_GAIN - 0.5);
            points[slot] = Math.round((points[slot] + gain) * 10) / 10.0;
        }
    }

    private static TeamSide side(int rosterId, String name, String[][] roster, double[] points) {
        List<StarterLine> starters = new ArrayList<>();
        double total = 0;
        for (int i = 0; i < roster.length; i++) {
            String[] parts = roster[i][1].split(" ", 2);
            String team = "DEF".equals(roster[i][2]) ? roster[i][0] : "";
            PlayerInfo player = new PlayerInfo(roster[i][0], roster[i][1], parts[0], parts[1], team, roster[i][2]);
            starters.add(new StarterLine(player, points[i]));
            total += points[i];
        }
        return new TeamSide(rosterId, name, "", Math.round(total * 100) / 100.0, starters);
    }
}
