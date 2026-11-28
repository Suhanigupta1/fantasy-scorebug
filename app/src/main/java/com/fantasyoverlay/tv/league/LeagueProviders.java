package com.fantasyoverlay.tv.league;

import com.fantasyoverlay.tv.net.JsonSource;

/** The single place that decides which {@link LeagueProvider} the app uses. */
public final class LeagueProviders {
    private LeagueProviders() {
    }

    /**
     * The provider for {@code username}: the built-in demo league for "demo", Sleeper
     * otherwise. Register a new platform here (for example, by a username prefix or a new
     * "platform" setting) once you have implemented {@link LeagueProvider}.
     */
    public static LeagueProvider forUser(String username, JsonSource source) {
        return isDemo(username) ? new DemoProvider() : new SleeperProvider(source);
    }

    public static boolean isDemo(String username) {
        return username != null && DemoProvider.USERNAME.equalsIgnoreCase(username.trim());
    }
}
