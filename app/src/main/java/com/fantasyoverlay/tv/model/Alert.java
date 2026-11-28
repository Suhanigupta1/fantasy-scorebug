package com.fantasyoverlay.tv.model;

/** A card that slides in at the bottom of the screen. */
public final class Alert {

    public enum Kind {
        POINTS,
        BIG_RECEPTION,
        BIG_RUN,
        TOUCHDOWN;

        /** Big plays and touchdowns get the larger card. */
        public boolean isBig() {
            return this != POINTS;
        }
    }

    public final Kind kind;
    /** Provider player ID used for the portrait. Empty for previews. */
    public final String playerId;
    public final String playerName;
    public final double pointsDelta;
    public final double pointsTotal;
    /** Yards gained on a play; 0 when unknown or not a play alert. */
    public final int yards;
    public final boolean preview;

    private Alert(Kind kind, String playerId, String playerName, double pointsDelta,
                  double pointsTotal, int yards, boolean preview) {
        this.kind = kind;
        this.playerId = playerId;
        this.playerName = playerName;
        this.pointsDelta = pointsDelta;
        this.pointsTotal = pointsTotal;
        this.yards = yards;
        this.preview = preview;
    }

    public static Alert points(String playerId, String playerName, double delta, double total) {
        return new Alert(Kind.POINTS, playerId, playerName, delta, total, 0, false);
    }

    public static Alert play(Kind kind, String playerId, String playerName, int yards) {
        return new Alert(kind, playerId, playerName, 0, 0, yards, false);
    }

    public static Alert preview(Kind kind, String sampleName) {
        return new Alert(kind, "", sampleName, 0, 0, 0, true);
    }
}
