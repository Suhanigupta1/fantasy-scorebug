package com.fantasyoverlay.tv.model;

import java.util.Locale;

/** An NFL player as described by the league provider's player catalog. */
public final class PlayerInfo {
    /** Providers give a team defense its team's abbreviation as player ID (e.g. "BUF"). */
    private static final java.util.regex.Pattern TEAM_DEFENSE_ID = java.util.regex.Pattern.compile("[A-Z]{2,3}");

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
        this.firstName = firstName == null ? "" : firstName.trim();
        this.lastName = lastName == null ? "" : lastName.trim();
        this.fullName = displayName(id, fullName, this.firstName, this.lastName);
        this.team = team == null ? "" : team.trim().toUpperCase(Locale.US);
        this.position = position == null ? "" : position.trim();
    }

    /** Sleeper lists team defenses with only a first and last name ("Buffalo", "Bills"). */
    private static String displayName(String id, String fullName, String firstName, String lastName) {
        if (fullName != null && !fullName.trim().isEmpty()) {
            return fullName.trim();
        }
        String joined = (firstName + " " + lastName).trim();
        return joined.isEmpty() ? id : joined;
    }

    /** True for a team defense's player ID, whose picture is a team logo rather than a headshot. */
    public static boolean isTeamDefenseId(String playerId) {
        return playerId != null && TEAM_DEFENSE_ID.matcher(playerId).matches();
    }

    /** A placeholder used when the player catalog is unavailable or does not know the ID. */
    public static PlayerInfo unknown(String id) {
        return new PlayerInfo(id, id, "", "", "", "");
    }
}
