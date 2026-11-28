package com.fantasyoverlay.tv.model;

import java.util.Locale;

/** An NFL player as described by the league provider's player catalog. */
public final class PlayerInfo {
    public final String id;
    public final String fullName;
    public final String firstName;
    public final String lastName;
    /** Team abbreviation, upper case (e.g. "BUF"). Empty for free agents. */
    public final String team;
    /** Position (e.g. "WR"). May be empty. */
    public final String position;

    public PlayerInfo(String id, String fullName, String firstName, String lastName,
                      String team, String position) {
        this.id = id;
        this.fullName = fullName == null || fullName.isEmpty() ? id : fullName;
        this.firstName = firstName == null ? "" : firstName.trim();
        this.lastName = lastName == null ? "" : lastName.trim();
        this.team = team == null ? "" : team.trim().toUpperCase(Locale.US);
        this.position = position == null ? "" : position.trim();
    }

    /** A placeholder used when the player catalog is unavailable or does not know the ID. */
    public static PlayerInfo unknown(String id) {
        return new PlayerInfo(id, id, "", "", "", "");
    }
}
