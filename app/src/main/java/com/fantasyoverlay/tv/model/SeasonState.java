package com.fantasyoverlay.tv.model;

/** Where the NFL calendar is right now, according to the league provider. */
public final class SeasonState {
    /** Four-digit season year, e.g. "2026". */
    public final String season;
    /** The fantasy week to show, already clamped to a sensible range. */
    public final int week;
    /** Provider-specific phase, e.g. "pre", "regular" or "post". */
    public final String seasonType;

    public SeasonState(String season, int week, String seasonType) {
        this.season = season;
        this.week = week;
        this.seasonType = seasonType;
    }
}
