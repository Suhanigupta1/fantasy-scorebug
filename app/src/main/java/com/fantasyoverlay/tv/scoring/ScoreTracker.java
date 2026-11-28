package com.fantasyoverlay.tv.scoring;

import com.fantasyoverlay.tv.model.Alert;
import com.fantasyoverlay.tv.model.MatchupSnapshot;
import com.fantasyoverlay.tv.model.StarterLine;
import com.fantasyoverlay.tv.model.TeamSide;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns successive matchup snapshots into "points update" alerts.
 *
 * <p>The first snapshot for a league and week is a baseline and produces no alerts, so
 * starting the scorebug mid-game never replays points that were already scored.
 */
public final class ScoreTracker {
    private Map<String, Double> previous = new HashMap<>();
    private String baselineKey;

    public List<Alert> update(String leagueId, MatchupSnapshot snapshot, double threshold) {
        Map<String, Double> current = new HashMap<>();
        Map<String, StarterLine> lines = new HashMap<>();
        collect(snapshot.mine, current, lines);
        collect(snapshot.opponent, current, lines);

        String key = leagueId + "#" + snapshot.week;
        List<Alert> alerts = new ArrayList<>();
        if (key.equals(baselineKey)) {
            for (Map.Entry<String, Double> entry : current.entrySet()) {
                Double before = previous.get(entry.getKey());
                if (before == null) {
                    continue;
                }
                double delta = entry.getValue() - before;
                if (delta >= threshold) {
                    StarterLine line = lines.get(entry.getKey());
                    alerts.add(Alert.points(line.player.id, line.player.fullName,
                            delta, entry.getValue()));
                }
            }
        }
        previous = current;
        baselineKey = key;
        return alerts;
    }

    private static void collect(TeamSide side, Map<String, Double> points,
                                Map<String, StarterLine> lines) {
        if (side == null) {
            return;
        }
        for (StarterLine line : side.starters) {
            if (line.points != null && !line.isEmptySlot()) {
                String key = side.rosterId + ":" + line.player.id;
                points.put(key, line.points);
                lines.put(key, line);
            }
        }
    }
}
