# Contributing to Fantasy Scorebug

Thanks for helping! Bug reports, docs fixes, translations, new alert styles and new league providers are all welcome.

## Ways to help

- 🐛 **Report a bug** with the [bug report form](https://github.com/itsmfz/fantasy-scorebug/issues/new?template=bug_report.yml). Device model and Fire OS / Android version help a lot.
- 💡 **Suggest a feature** with the [feature request form](https://github.com/itsmfz/fantasy-scorebug/issues/new?template=feature_request.yml).
- 🌍 **Translate** `app/src/main/res/values/strings.xml` into `values-<language>/strings.xml`.
- 🔌 **Add a fantasy platform** by implementing `LeagueProvider` (see below).
- 🧪 **Test on your hardware.** Reports from different TVs and sticks are genuinely useful.

Issues labelled [`good first issue`](https://github.com/itsmfz/fantasy-scorebug/labels/good%20first%20issue) are a friendly place to start.

## Development setup

1. Install **JDK 17 or 21** and the **Android SDK**. Android Studio (any recent version) includes both.
2. Clone and build:

   ```bash
   git clone https://github.com/itsmfz/fantasy-scorebug.git
   cd fantasy-scorebug
   ./gradlew testDebugUnitTest lintDebug assembleDebug
   ```

3. Run it on a Fire TV / Android TV over `adb`, or on any Android emulator. A TV emulator image is closest to the real thing.
4. Use the **demo league** (`demo` / league `1`) to develop without an account or a live game. Scores tick up every refresh, so points alerts fire on their own.

Useful while developing:

```bash
# Start the scorebug in demo mode
adb shell am start -n com.fantasyoverlay.tv/.MainActivity --es sleeper_username demo --es league_id 1 --ez start true
# Fire a preview alert (TOUCHDOWN, BIG_RECEPTION, BIG_RUN or POINTS)
adb shell am startservice -n com.fantasyoverlay.tv/.overlay.OverlayService -a com.fantasyoverlay.tv.PREVIEW --es kind TOUCHDOWN
# Watch the app's logs
adb logcat | grep -E "OverlayService|SleeperProvider|EspnPlayFeed|AlertPresenter|ImageLoader"
```

## Project tour

Start with [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md). In short:

| You want to change… | Look in… |
|---|---|
| What the scorebug looks like | `overlay/ScoreboardPanel`, `res/values/colors.xml` |
| How alert cards look and animate | `overlay/AlertPresenter` |
| When points alerts fire | `scoring/ScoreTracker` |
| How plays are matched to players | `plays/PlayMonitor` |
| The setup screen | `MainActivity`, `setup/FormBuilder`, `res/values/strings.xml` |
| A new setting | `settings/AppSettings`, then `MainActivity`, then `docs/CONFIGURATION.md` |
| Where data comes from | `league/` |

## Adding a league provider

1. **Implement the interface** in `app/src/main/java/com/fantasyoverlay/tv/league/YourProvider.java`:

   ```java
   public final class YourProvider implements LeagueProvider {
       private final JsonSource source;
       public YourProvider(JsonSource source) { this.source = source; }

       @Override public SeasonState currentSeason() { ... }
       @Override public List<LeagueSummary> findLeagues(String username, String season) { ... }
       @Override public MatchupSnapshot loadMatchup(String username, String leagueId, int week) { ... }
       @Override public String playerPhotoUrl(String playerId) { return ""; }
   }
   ```

   - Fetch through the injected `JsonSource`, never `Http` directly, so it's testable.
   - Validate every value before putting it into a URL.
   - Throw `LeagueException` with a short, user-readable message for problems the user can fix.
   - Fill `PlayerInfo` first/last name and NFL team where possible, so ESPN play alerts work.
   - If you load images from a new host, add it to `ImageLoader`'s allow-list.

2. **Route to it** from `LeagueProviders.forUser`, or add a platform picker to `AppSettings` and the setup screen.

3. **Test it** with recorded (and anonymised!) responses in `app/src/test/resources/fixtures/<platform>/`, following `SleeperProviderTest`. Never commit real usernames, league IDs or team names.

## Coding guidelines

- **Java 11 language level, Android framework only.** Please discuss in an issue before adding a dependency.
- **Small, focused classes.** Methods under ~50 lines, files under ~400.
- **Threads:** network on a background executor, views on the main thread only.
- **No magic numbers:** name them as constants, or put them in `config.xml` if users might want to change them.
- **All user-visible text in `strings.xml`.**
- **Fail soft:** a broken feed should degrade a feature, never crash the overlay. Log with `Log.w`/`Log.e` and a clear tag.
- Formatting follows `.editorconfig` (4 spaces, LF line endings).

## Tests

```bash
./gradlew testDebugUnitTest     # JVM unit tests, about 10 seconds
./gradlew lintDebug             # Android lint; CI expects zero issues
```

New logic in `league/`, `scoring/` or `plays/` should come with unit tests. These packages are deliberately free of Android UI code so they can be tested on the JVM. UI changes should include a screenshot or short video in the PR.

## Pull requests

1. Fork, then create a branch: `git checkout -b feat/yahoo-provider`.
2. Keep each PR to one change; small PRs get reviewed faster.
3. Use [Conventional Commits](https://www.conventionalcommits.org/) for messages: `feat:`, `fix:`, `docs:`, `refactor:`, `test:`, `chore:`.
4. Make sure `./gradlew testDebugUnitTest lintDebug assembleDebug` passes.
5. Add a line to the **Unreleased** section of `CHANGELOG.md` for user-visible changes.
6. Open the PR and fill in the template.

By contributing you agree that your contributions are licensed under the [MIT License](LICENSE), and to follow the [Code of Conduct](CODE_OF_CONDUCT.md).
