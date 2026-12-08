# Architecture

Fantasy Scorebug is a small, dependency-free Android app written in plain Java. This page is the map you need before changing it.

## Package layout

```
com.fantasyoverlay.tv
├── MainActivity            Setup screen (league, scoreboard controls, look & feel, alerts, remote)
├── setup/
│   ├── FormBuilder         Builds the setup screen's sections, inputs and pickers in code
│   └── LaunchConfig        Applies adb launch extras (username, league, season, start)
├── settings/
│   └── AppSettings         Typed access to every preference; defaults from res/values/config.xml
├── league/
│   ├── LeagueProvider      Interface for a fantasy platform  ← add new platforms here
│   ├── LeagueProviders     Picks the provider for a username
│   ├── SleeperProvider     Sleeper's public API
│   ├── DemoProvider        Fictional league for demos, screenshots and off-season development
│   └── LeagueException     User-actionable errors ("user not found", …)
├── model/                  Immutable data: MatchupSnapshot, TeamSide, StarterLine, PlayerInfo, Alert, …
├── scoring/
│   └── ScoreTracker        Diffs successive snapshots into "points update" alerts
├── plays/
│   ├── EspnPlayFeed        Finds live games with your starters and fetches their plays
│   └── PlayMonitor         Matches plays to starters (conservatively) → big play / TD alerts
├── overlay/
│   ├── OverlayService      Foreground service: owns the windows and the refresh loop
│   ├── ScoreboardPanel     The always-on score chip and starters card
│   ├── AlertPresenter      Queues and animates alert cards
│   ├── Avatar              Round photo with an initials fallback (fits team logos for defenses)
│   ├── Initials            "Jordan Vale" → "JV"
│   ├── ImageLoader         Memory + disk cache for avatars, headshots and team logos
│   └── Ui                  View helpers (dp, text, pill and rounded backgrounds, overlay window params)
├── remote/
│   └── RemoteShortcutService  Optional accessibility service for remote-button shortcuts
└── net/
    ├── JsonSource          "Fetch this URL" abstraction, so tests can use fixtures
    └── Http                HttpURLConnection implementation (HTTPS only)
```

## One refresh, step by step

```mermaid
sequenceDiagram
    participant Loop as OverlayService (main thread)
    participant IO as Background thread
    participant P as LeagueProvider
    participant T as ScoreTracker
    participant E as EspnPlayFeed
    participant UI as Panel + Alerts

    Loop->>IO: every refresh interval
    IO->>P: currentSeason()
    IO->>P: loadMatchup(username, leagueId, week)
    P-->>IO: MatchupSnapshot
    IO->>T: update(leagueId, snapshot, threshold)
    T-->>IO: points alerts
    IO->>UI: post render(snapshot) + enqueue(alerts)
    opt play alerts on and not demo
        IO->>E: poll(season, week, starters, minYards)
        E-->>IO: big play / touchdown alerts
        IO->>UI: post enqueue(alerts)
    end
```

Rules that keep this simple and safe:

- **Threads.** Network and parsing happen on one background executor; views are only touched on the main thread via `Handler.post`. Image downloads use their own small pool so a slow headshot never delays a score.
- **Baselines.** Both `ScoreTracker` and `PlayMonitor` treat the first observation as a baseline, so starting mid-game never replays old points or plays.
- **Failure isolation.** A Sleeper failure shows "OFFLINE" and keeps the last score; an ESPN failure is logged and skipped while Sleeper updates continue.
- **Input validation.** Usernames, league IDs, seasons, player IDs and image URLs are validated before they're put into a URL. Only HTTPS is allowed, and images only from `sleepercdn.com`.

## Network calls

| Host | Path | When |
|---|---|---|
| `api.sleeper.app` | `/v1/state/nfl` | Every refresh |
| | `/v1/user/<username>` | Once per username |
| | `/v1/user/<id>/leagues/nfl/<season>` | **FIND MY LEAGUES** |
| | `/v1/league/<id>`, `/rosters`, `/users`, `/matchups/<week>` | Every refresh (league name once) |
| | `/v1/players/nfl` | Once per service start (large; names and teams) |
| `sleepercdn.com` | avatars, headshots and team logos | Once per image, then cached on disk |
| `site.api.espn.com` | NFL scoreboard and game summaries | Every refresh, only for live games with your starters |

No analytics, no crash reporting, no accounts.

## Adding a league provider

1. Implement [`LeagueProvider`](../app/src/main/java/com/fantasyoverlay/tv/league/LeagueProvider.java). Return `PlayerInfo` with first name, last name and NFL team where you can, so ESPN play matching works.
2. Route to it in [`LeagueProviders.forUser`](../app/src/main/java/com/fantasyoverlay/tv/league/LeagueProviders.java), or add a "platform" setting to `AppSettings` and the setup screen.
3. Inject a `JsonSource` and add fixture-based tests like `SleeperProviderTest`.

CONTRIBUTING.md has a fuller walkthrough.

## Design decisions

| Decision | Why |
|---|---|
| `targetSdk 25` | Fire OS 6 / Android 7.1 is the primary target. It keeps the classic overlay window type and avoids notification channels and foreground-service types that old Fire TVs don't need. Lint's target-SDK warnings are disabled on purpose. |
| No libraries | Smaller APK, faster cold start on low-end TV hardware, nothing to keep patched. |
| Views built in code | One screen and two overlay views don't justify a layout system. `FormBuilder` keeps it tidy. |
| App ID `com.fantasyoverlay.tv` | Kept from the project's earlier "Fantasy Tracker" builds so existing installs upgrade in place. |
