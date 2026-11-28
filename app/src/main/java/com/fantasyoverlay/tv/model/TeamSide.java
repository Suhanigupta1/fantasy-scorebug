package com.fantasyoverlay.tv.model;

import java.util.Collections;
import java.util.List;

/** One fantasy team in a weekly matchup. */
public final class TeamSide {
    public final int rosterId;
    public final String teamName;
    /** Full HTTPS URL of the team's avatar, or empty when there is none. */
    public final String avatarUrl;
    public final double points;
    public final List<StarterLine> starters;

    public TeamSide(int rosterId, String teamName, String avatarUrl, double points,
                    List<StarterLine> starters) {
        this.rosterId = rosterId;
        this.teamName = teamName;
        this.avatarUrl = avatarUrl == null ? "" : avatarUrl;
        this.points = points;
        this.starters = Collections.unmodifiableList(starters);
    }
}
