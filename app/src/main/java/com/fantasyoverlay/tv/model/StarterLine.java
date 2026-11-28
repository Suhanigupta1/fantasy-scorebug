package com.fantasyoverlay.tv.model;

/** One starting lineup slot and the fantasy points it has scored so far. */
public final class StarterLine {
    /** Sleeper uses "0" (or an empty string) for a lineup slot nobody fills. */
    private static final String EMPTY_SLOT_ID = "0";

    public final PlayerInfo player;
    /** Points scored this week, or {@code null} when the provider has not reported any yet. */
    public final Double points;

    public StarterLine(PlayerInfo player, Double points) {
        this.player = player;
        this.points = points;
    }

    public boolean isEmptySlot() {
        return player.id.isEmpty() || EMPTY_SLOT_ID.equals(player.id);
    }
}
