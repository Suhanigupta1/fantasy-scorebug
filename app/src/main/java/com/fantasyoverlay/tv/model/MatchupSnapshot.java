package com.fantasyoverlay.tv.model;

import java.util.ArrayList;
import java.util.List;

/** Everything the scorebug shows for one refresh: your team, your opponent, and the week. */
public final class MatchupSnapshot {
    public final String leagueName;
    public final int week;
    public final TeamSide mine;
    /** {@code null} on a bye week. */
    public final TeamSide opponent;

    public MatchupSnapshot(String leagueName, int week, TeamSide mine, TeamSide opponent) {
        this.leagueName = leagueName;
        this.week = week;
        this.mine = mine;
        this.opponent = opponent;
    }

    public boolean isBye() {
        return opponent == null;
    }

    /** Every filled starter slot on both sides, used to match ESPN plays to players. */
    public List<PlayerInfo> allStarterPlayers() {
        List<PlayerInfo> out = new ArrayList<>();
        addPlayers(mine, out);
        addPlayers(opponent, out);
        return out;
    }

    private static void addPlayers(TeamSide side, List<PlayerInfo> out) {
        if (side == null) {
            return;
        }
        for (StarterLine line : side.starters) {
            if (!line.isEmptySlot()) {
                out.add(line.player);
            }
        }
    }
}
