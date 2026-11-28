package com.fantasyoverlay.tv.model;

/** A league the user belongs to, as listed on the setup screen. */
public final class LeagueSummary {
    public final String id;
    public final String name;
    public final String season;

    public LeagueSummary(String id, String name, String season) {
        this.id = id;
        this.name = name;
        this.season = season;
    }

    /** Shown directly in the league picker. */
    @Override
    public String toString() {
        return name;
    }
}
