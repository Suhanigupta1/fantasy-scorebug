package com.fantasyoverlay.tv.league;

/** A problem the user can act on, such as an unknown username or a league they are not in. */
public class LeagueException extends Exception {
    public LeagueException(String message) {
        super(message);
    }

    public LeagueException(String message, Throwable cause) {
        super(message, cause);
    }
}
