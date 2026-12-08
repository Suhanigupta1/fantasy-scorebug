# Configuration

Fantasy Scorebug can be configured in three places:

1. **On the TV**, in the setup screen. Changes apply when you press **START / APPLY SCOREBOARD**.
2. **From a computer**, with `adb` launch options. Handy because typing on a remote is slow.
3. **At build time**, in resource files, for your own builds and forks.

## On-screen settings

| Setting | Options | Default | Notes |
|---|---|---|---|
| Sleeper username | text | — | Your login username. `demo` loads the fictional demo league. |
| Season | 4-digit year or blank | blank | Blank follows Sleeper's current season. Used to list leagues and to ask ESPN for the right week. |
| League | picker | — | Filled by **FIND MY LEAGUES**. Auto-selected if you're in exactly one. |
| Position | Top left · Top right · Bottom left · Bottom right | Top left | Points and big-play cards stack beside the scorebug; touchdowns appear bottom-centre. |
| Scorebug size | 75% · 100% · 125% | 100% | Scales the score chip, starters card and alerts. The starters card and alert cards are capped at one third of the screen width. |
| Alert duration | 3 · 5 · 8 · 12 seconds | 5 seconds | How long each card stays up. Cards queue (up to 30). |
| Animation | Off · Reduced · Normal | Normal | Off disables the score fade and card slide entirely. |
| ESPN play-by-play alerts | On · Off | On | Big receptions, big runs and touchdowns. Skipped in demo mode. |
| Minimum player points change | 0.1 · 0.5 · 1.0 · 2.0 | 0.1 | A starter's gain between two refreshes must reach this to trigger an alert. |
| Big play minimum distance | 15 · 20 · 30 · 40 yards | 20 yards | Touchdowns always qualify. |
| Remote shortcuts | assigned buttons | none | See [INSTALL.md](INSTALL.md#5-optional-remote-shortcuts). |

## adb launch options

Pass any of these to the setup screen. They are validated, saved, and applied immediately.

| Extra | Type | Example | Effect |
|---|---|---|---|
| `sleeper_username` | `--es` | `--es sleeper_username jane_doe` | Sets the username. A different user clears the saved league. |
| `league_id` | `--es` | `--es league_id 998877665544332211` | Sets the league (digits only). |
| `season` | `--es` | `--es season 2026` | Pins a season; `--es season ""` returns to automatic. |
| `start` | `--ez` | `--ez start true` | Starts (or restarts) the scorebug once settings are applied. |

```bash
adb shell am start -n com.fantasyoverlay.tv/.MainActivity \
  --es sleeper_username jane_doe --es league_id 998877665544332211 --ez start true
```

### Controlling a running scorebug

```bash
# Hide / show the whole scorebug
adb shell am startservice -n com.fantasyoverlay.tv/.overlay.OverlayService -a com.fantasyoverlay.tv.TOGGLE_OVERLAY
# Collapse / expand the starters list
adb shell am startservice -n com.fantasyoverlay.tv/.overlay.OverlayService -a com.fantasyoverlay.tv.TOGGLE_STARTERS
```

The overlay service isn't exported, so these work from `adb` (as the shell user) but not from other apps.

## Build-time defaults

### `app/src/main/res/values/config.xml`

| Resource | Default | Purpose |
|---|---|---|
| `config_default_sleeper_username` | empty | Pre-fill the username, for a TV that works out of the box. |
| `config_default_league_id` | empty | Pre-select a league. |
| `config_default_season` | empty | Pin a season. |
| `config_default_corner` | `TOP_LEFT` | `TOP_LEFT`, `TOP_RIGHT`, `BOTTOM_LEFT` or `BOTTOM_RIGHT`. |
| `config_default_show_starters` | `true` | Starters list expanded on first run. |
| `config_default_play_alerts` | `true` | ESPN play alerts on first run. |
| `config_refresh_interval_seconds` | `60` | Minimum 30. Please be gentle with free APIs. |
| `config_panel_width_dp` | `300` | Starters card width at 100% size. The score chip sizes itself. |
| `config_suggested_player_app` | "your streaming app" | Wording in "Started. Press Home and open …". |

Saved on-screen choices always win over these defaults.

### `colors.xml`

Every colour used by the setup screen, the scorebug and the three alert styles (points, big play, touchdown), named by where it appears. Alpha is the first byte (`#CD101827` is about 80% opaque).

### `strings.xml`

All on-screen text. To translate, copy it to `app/src/main/res/values-<language>/strings.xml` (for example `values-es`) and translate the values; Android picks the right file automatically. Leave format markers such as `%1$s` and `%1$d` intact.

### App icon and TV banner

`app/src/main/res/drawable/app_icon.xml` (192×192) and `app_banner.xml` (320×180) are vector drawables. Replace their paths, or swap in PNGs of the same name under `drawable-xhdpi/`.

## Where settings are stored

All settings live in the app's private `settings` shared preferences on the TV, and the last displayed score in `cache` (shown instantly while the first refresh loads). Nothing is sent anywhere except the API requests listed in [ARCHITECTURE.md](ARCHITECTURE.md#network-calls). Uninstalling the app removes everything.
