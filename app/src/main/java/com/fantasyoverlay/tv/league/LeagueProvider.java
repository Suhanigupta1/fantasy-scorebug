package com.fantasyoverlay.tv.league;

import com.fantasyoverlay.tv.model.LeagueSummary;
import com.fantasyoverlay.tv.model.MatchupSnapshot;
import com.fantasyoverlay.tv.model.SeasonState;

import java.io.IOException;
import java.util.List;

/**
 * A fantasy platform the scorebug can read from.
 *
 * <p>{@link SleeperProvider} reads real leagues and {@link DemoProvider} serves a fictional
 * one. To add another platform (Yahoo, ESPN Fantasy, a self-hosted league...), implement
 * this interface and return it from {@link LeagueProviders#forUser}. See CONTRIBUTING.md
 * for a walkthrough.
 *
 * <p>All methods are called on a background thread and may block on the network.
 */
public interface LeagueProvider {

    /** The current NFL season and week. */
    SeasonState currentSeason() throws IOException, LeagueException;

    /** Leagues {@code username} belongs to in {@code season} (a four-digit year). */
    List<LeagueSummary> findLeagues(String username, String season)
            throws IOException, LeagueException;

    /** {@code username}'s matchup in league {@code leagueId} for {@code week}. */
    MatchupSnapshot loadMatchup(String username, String leagueId, int week)
            throws IOException, LeagueException;

    /** HTTPS URL of a player headshot, or empty if the platform has none. */
    String playerPhotoUrl(String playerId);
}
