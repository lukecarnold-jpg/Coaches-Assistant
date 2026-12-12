# Project Structure

Coaches Assistant is an Android application (`:app`) built with Kotlin,
Jetpack Compose, Room, and optional AI-generated training drills. Its data
layer is in a library module, `:shared`; `:wear` is a Wear OS companion app
that shows the phone's substitution alerts; and `:baselineprofile` generates
the phone app's baseline profile. The application supports 17 sports while
sharing the same roster, game, event, export, and persistence infrastructure.

## Top-level layout

```text
.
├── .github/
│   ├── dependabot.yml                 # Weekly dependency and Actions update PRs
│   └── workflows/
│       └── android-ci.yml             # Tests, lint, release and transition builds on pushes/PRs to master
├── app/
│   ├── schemas/                       # Exported Room database schemas
│   ├── proguard-rules.pro             # Release R8 rules (keeps line numbers for crash reports)
│   ├── build.gradle.kts               # Android module configuration and dependencies
│   └── src/
│       ├── main/                      # Production Android application
│       ├── release/generated/baselineProfiles/  # Generated baseline profile (see README)
│       ├── test/                      # Unit and UI tests (JVM, Robolectric)
│       └── androidTest/               # On-device smoke test (emulator only)
├── shared/                            # Data layer library (Room, repositories, backup, CSV), used by app and wear
│   └── src/
│       ├── main/                      # data/ package and its string resources
│       └── test/                      # Data-layer tests (JVM, Robolectric)
├── wear/                              # Wear OS companion app: substitution alerts only (see "Watch app")
│   └── src/
│       ├── main/                      # The alert screen, its notification, and the Data Layer listener
│       └── test/                      # Unit tests (JVM)
├── baselineprofile/                   # Generates the baseline profile; startup benchmark
├── docs/
│   └── privacy-policy.md              # Privacy policy draft for the Play listing
├── user-guide/
│   ├── Coaches_Assistant_User_Guide.docx  # Coach-facing guide with screenshots for each sport
│   └── screenshots/                   # Emulator screenshots used in the guide (sample data)
├── gradle/
│   ├── libs.versions.toml             # Central dependency and plugin versions
│   └── wrapper/                       # Gradle wrapper configuration
├── build.gradle.kts                   # Root plugin declarations
├── settings.gradle.kts                # Project and repository configuration
├── gradle.properties                  # Gradle build properties (build and configuration cache on)
├── gradlew / gradlew.bat              # Gradle wrapper entry points
├── README.md                          # Product overview, setup, and feature documentation
├── DEVELOPMENT_HISTORY.md             # Version and implementation history
└── STRUCTURE.md                       # This guide
```

Generated build output is written to `build/` and each module's `build/`. Local
configuration such as `local.properties` is not committed.

## Application source

Production code lives under:

```text
app/src/main/java/com/lonrad/coachesassistant/
```

### Application entry point

- `MainActivity.kt` initializes the Compose content and routes between the
  sport-selection screen and the sport-specific application shell.
- `SportApp` owns the top-level tab navigation (back returns to the main tab
  before leaving the app), responsive navigation rail or
  bottom navigation, the view models, and screen composition.

### `ui/` - Compose screens and presentation logic

The UI package contains the screens, reusable components, view models, and
presentation helpers:

- `SportSelectionScreen.kt` - landing screen for choosing one of the 17 sports.
- `RosterScreen.kt` - roster management, CSV import, and CSV export.
- `GameScreen.kt` - top-level live-game screen.
- `GameActions.kt` - everything the Game tab can ask for, as one interface that
  `MainActivity` implements with the sport's `AppViewModel` and `DataViewModel`.
- `GameControlPanel.kt` - timer, scoring, lineup, and substitution controls.
- `GameStatsPanel.kt` - game selection, player statistics, and event display.
- `PlayerActionCard.kt` - per-player live game actions.
- `GameDialogs.kt` - attendance and event editing dialogs.
- `Confirmations.kt` - the confirmation dialog and its messages (ending a game, deleting a game or player, changing period, resetting the clock).
- `GameNotesPanel.kt` - coaching notes and TXT export.
- `GameFormatting.kt` - event descriptions, period labels, and time formatting.
- `LiveGameClock.kt` - the Game screen's single live clock ticker, shared by the game clock, player cards, and stats.
- `KeepScreenOn.kt` - keeps the screen awake while a game clock runs, and the setting that controls it.
- `GameClockNotification.kt` - the optional running-clock notification (a system-counted countdown with a Stop clock action) and its receiver.
- `GameDayMode.kt` - Game Day mode: the app's own Do Not Disturb rule, on from its button until the game ends, and the button with its access prompt.
- `PlayingTime.kt` - equal-share playing-time targets, pace labels, the bench substitution order, and substitution suggestions.
- `SubReminders.kt` - the substitution suggestion settings, the check for a suggestion, its notification and "Later" snooze, and the Sub now receiver.
- `SubReminderService.kt` - the foreground service that keeps checking for substitution reminders while a clock runs, even with the app in the background.
- `WatchSubAlerts.kt` - sends each substitution alert to a paired watch as a Wear Data Layer data item, and deletes it when the alert goes away.
- `WatchSubNowService.kt` - receives a watch's Sub now, makes the swap, and answers the watch with whether it was made.
- `Fielding.kt` - how many players a starting lineup can have given who's here (full side, short-handed down to the sport's minimum, or too few), and the per-sport minimum setting.
- `GameHistoryScreen.kt` - finished-game history, viewing, exporting, and deletion, with the season summary on top.
- `SeasonStats.kt` - season totals (team record and per-player totals) across a sport's finished games.
- `TrainingScreen.kt` - the AI training assistant (drills for the current sport and an age group).
- `SettingsScreen.kt` - sport switching, display, AI provider settings, backup and restore, and data clearing.
- `Components.kt` - shared Compose components, including game list cards.
- `ResponsiveLayout.kt` - compact and expanded layout decisions.
- `Theme.kt` - the app's Material 3 theme (dark mode and Android 12+ dynamic color).
- `FileExport.kt` - shared file-export launcher.
- `DeviceAuth.kt` - asks for the phone's unlock (`confirmDeviceUnlock`) before showing a key, moving a backup, or deleting data.
- `BackupPasswordDialog.kt` - asks for a backup's password, twice when saving.
- `SportConfig.kt` - sport-specific rules: players on court and the minimum to field a team, scoring, periods, positions, infractions, and team timeouts per half.
- `SportPreferences.kt` - remembers the last selected sport.
- `CricketGameScreen.kt` / `CricketField.kt` - cricket's Game tab: the score, a scorecard per player, and the field plan diagram.
- `CricketViewModel.kt` / `CricketStats.kt` - cricket's scorecards, field plans, and season totals (averages, strike rate, economy).
- `AppLanguage.kt` - the languages offered under Settings → Language, and switching between them.
- `AppViewModel.kt` - one sport's roster and live game: screen state, user actions, and repository coordination.
- `DataViewModel.kt` - backup and restore, CSV and notes files, and clearing data.
- `SettingsViewModel.kt` - the app-wide display and substitution settings.
- `GameSyncViewModel.kt` - one for the whole app: keeps Game Day mode, the game
  clock notification, and substitution reminders in step with every sport's games.
- `ViewModelActions.kt` - `launchSafely`, which turns a failed user action into a message instead of a crash.
- `PlayerGameStats.kt` - the per-game player stats calculator (`calculatePlayerGameStats`).
- `UiMessages.kt` - snackbar messages (with optional Undo) and their text, and
  `MessageQueue`, which holds each view model's messages until the screen shows them.
- `UiText.kt` - text built in code as a string resource and its arguments, resolved when shown.
- `TrainingViewModel.kt` - AI provider selection, endpoint configuration, the
  model chosen for each provider, API key state, and drill generation (which
  can be cancelled, cancelling its network call).

### `data/` - domain and persistence

The data package lives in the `:shared` module
(`shared/src/main/java/com/lonrad/coachesassistant/data/`), so the watch app
can use it too. It defines the multi-sport domain model and local Room database:

- `Sport.kt` - supported sport enum and sport metadata.
- `Entities.kt` - Room entities for players, games, game events, and each game's lineup (`game_players`: who's on court or absent), with the event helpers that need them: event periods, halves, and timeouts used per half.
- `Dao.kt` - Room data access objects.
- `AppDatabase.kt` - Room database, version 15, and migrations; secure delete on every open, and compaction after clearing data.
- `GameRepository.kt` - repository operations used by the view models.
- `Cricket.kt` / `CricketPosition.kt` / `CricketRepository.kt` - cricket's scorecards and field plans (entities, overs and totals helpers, the fielding positions and where they go on the field), and saving them.
- `Backup.kt` / `BackupIo.kt` - the whole-app backup file format (plain, or password-protected as format 2), and backing up to / restoring from a file the user picks.
- `BackupCrypto.kt` - password protection for backups: PBKDF2-HMAC-SHA256 for the key, AES-256-GCM for the contents.
- `ReadTextUpTo.kt` - reads a backup or roster file with a size limit, so a wrong file can't exhaust memory.
- `GameCsvIo.kt` - roster CSV import and export, game CSV export, and the coaching notes TXT export.
- `MvpVotes.kt` - serialization and parsing for MVP vote data.
- `UserFacingException.kt` - failures that carry a message (a string resource) for the user.
- `WatchContract.kt` - what the phone and watch send each other: the alert's Data Layer path and keys, the Sub now request and its result, and the capability the phone app declares (in `app/src/main/res/values/wear.xml`).

The database is local-first and is stored in a Room database named
`basketball_rotation.db`. Room schema snapshots are kept in
`app/schemas/com.lonrad.coachesassistant.data.AppDatabase/`.

### Watch app (`wear/`)

Code lives under `wear/src/main/java/com/lonrad/coachesassistant/wear/`. The
watch has no database: the phone works out each suggestion and the watch only
shows it and sends Sub now back.

- `MainActivity.kt` - the one screen, which asks for the notifications permission and waits for the phone's answer to a Sub now.
- `SubAlertScreen.kt` - the alert as a scrolling list with Sub now as the edge button, or "No sub due", with previews on small and large watches.
- `SubAlertListenerService.kt` - receives alerts from the phone (showing or clearing them) and the phone's answers to Sub now.
- `SubAlertState.kt` - the alert the phone last published, read from its data item.
- `SubAlertNotifier.kt` - the alert's notification with a Sub now action, the "Sub not made" notice, and the buzz for the phone's answer.
- `SubNow.kt` - sends a Sub now to the phone (only to a reachable device with the phone app), and the notification action's receiver.
- `SubNowState.kt` - where the last Sub now stands, from sending to the phone's answer.

### `ai/` - training assistant integrations

The AI package is used by the Training tab (every sport):

- `AiProvider.kt` - supported providers and provider metadata.
- `CustomEndpointConfig.kt` - configuration for an OpenAI-compatible endpoint.
- `Drill.kt` - parsed drill model.
- `DrillParsing.kt` - prompt construction and response parsing.
- `DrillTextGenerators.kt` - provider-specific text generation implementations
  for Gemini, Anthropic, OpenAI, and custom OpenAI-compatible services.
- `LegacyKeyImport.kt` - the hook for copying keys out of older storage. Only the transition build provides one, found through `ServiceLoader`.
- `AiSettingsStore.kt` - the selected provider, endpoint, and API keys, with
  keys encrypted by an Android Keystore key that's usable only while the phone
  is unlocked. Keys saved under the older key are moved to it once.
- `LocalNetworkAccess.kt` - when the Other provider points at a server on the
  local network, which needs Android 17's local network permission.

API keys are supplied by the user in Settings and encrypted on the device
(`AiSettingsStore`, which also moves over settings from older versions). Debug
builds can take a Gemini build-time fallback through `GEMINI_API_KEY` in
`local.properties`; release builds never include it.

## Android resources

Resources live under `app/src/main/res/`:

```text
res/
├── drawable/
│   ├── ic_launcher_background.xml
│   └── ic_launcher_foreground.xml
├── mipmap-anydpi/
│   ├── ic_launcher.xml
│   └── ic_launcher_round.xml
├── mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/
│   └── launcher bitmap assets
├── values/
│   ├── colors.xml
│   ├── strings.xml
│   ├── style.xml
│   └── themes.xml
├── values-night/
│   └── themes.xml
├── values-{es,fr,it}/
│   └── strings.xml                   # Spanish, French, and Italian translations
├── resources.properties              # The default strings' language (English)
└── xml/
    ├── backup_rules.xml
    ├── data_extraction_rules.xml
    └── network_security_config.xml
```

`values/strings.xml` holds all the app's text: screen text, messages, errors,
and sport data (sport names, positions, scoring buttons, infractions). Screens
read it with `stringResource(R.string...)`; text built in code (snackbar
messages, confirmations, event descriptions, errors) is a `UiText` (a resource
and its arguments) that's turned into words only when shown, so it follows a
change of language. The app is translated into Spanish, French, and Italian
(`values-es`, `values-fr`, `values-it`), chosen under Settings → Language
(`ui/AppLanguage.kt`; `MainActivity` is an `AppCompatActivity` so the choice
also applies before Android 13). `TranslationsTest` checks that each
translation has every string and plural with the same placeholders. To add a
language, add `values-<lang>/strings.xml` with the same names, add it to
`AppLanguage` and `TranslationsTest`, and keep lint clean (it checks plural
forms per language). Set its
`content_language_tag` to the language's tag (e.g. `fr`), so AI drills are
requested in that language. The build generates the list of the app's
languages from these folders (`generateLocaleConfig`, with English as the
default from `res/resources.properties`), so a new translation also appears in
Android's per-app language setting (Android 13+).

A few things stay in English on purpose: what's stored (players' position
codes, the event notes such as "Finished Period 2", which the event log shows
translated), CSV column headers, and the prompt sent to the AI provider.

`AndroidManifest.xml` declares the launcher activity, application label, icon,
backup behavior, network security config, and permissions: internet access for
the AI providers, local network access (Android 17+) for a server on the
local network, Do Not Disturb access for Game Day mode (granted by the user
in system settings), and notifications (Android 13+) for the optional game
clock notification. It also declares the receiver for that notification's
Stop clock action.

`network_security_config.xml` allows plain http so the Other provider can
reach a local server; `DrillTextGenerators.kt` refuses any plain http request
that isn't to the local network. The three built-in providers' hosts refuse
cleartext outright, and only system certificate authorities are trusted.

## Tests

Almost all tests are under `app/src/test/`, `shared/src/test/`, and
`wear/src/test/` and run on the JVM (`./gradlew testDebugUnitTest`), with no
emulator. Those needing Android use Robolectric:

- `ai/` - drill prompt and parsing, provider response parsing, requests
  against a local mock server (`DrillTextGeneratorsTest`), endpoint URL
  checks, local network detection, and the encrypted settings store.
- `data/` (in `:shared`, except the migration test, which reads the app's
  schema assets) - the repository against an in-memory Room database, database
  security settings, database migrations (from the exported schemas), backup
  format (plain and encrypted) and restore, CSV import and export, event types,
  game totals, MVP votes, team timeouts (`TimeoutTest`: the allowance per half and
  refusals), and the phone–watch message formats.
- `ui/` - player and season stats, playing-time targets, sport configuration,
  confirmation and other message text, the clock editor, keep-screen-on, the
  `AppViewModel`, `GameSyncViewModel`, and `TrainingViewModel` (with a fake AI provider), and
  Compose UI tests of screens (`ScreenBehaviourTest`), the device unlock check on
  Android 8, 10, and 11 (`DeviceAuthTest`), and sub alerts (their
  notification, clearing when the game ends, and the capability the watch
  looks for).
- `wear/` - reading an alert from its data item, and the Sub now states.

`app/src/androidTest/` holds one instrumented smoke test, `CoachSmokeTest`, which
plays a whole game in the real app (`./gradlew connectedDebugAndroidTest`, emulator
only, since it deletes the app's data first). CI
(`.github/workflows/android-ci.yml`) checks formatting, then runs the tests, lint, and a release
build on every push and pull request to master, builds the transition build
(`-PlegacyAppId`), checks that the release build has no deprecated storage library,
and builds a signed release bundle on pushes when the signing secrets are set (see
README, "Publishing").

## Build and dependency configuration

- `app/src/legacy/` holds the code and service registration that move keys out of the
  deprecated `EncryptedSharedPreferences` file. Only the transition build
  (`-PlegacyAppId`) adds that folder and the `androidx.security:security-crypto`
  dependency; the published app has neither.
- `settings.gradle.kts` configures plugin/dependency repositories and includes
  the `:app`, `:shared`, `:wear`, and `:baselineprofile` modules.
- Root `build.gradle.kts` declares shared Android, Kotlin Compose, and KSP
  plugins, and configures Spotless (ktlint) formatting: `./gradlew spotlessCheck`
  checks it and `./gradlew spotlessApply` fixes it. It also derives the version
  (`versionCode` from the commit count, `versionName` from the latest `vX.Y.Z`
  tag) and reads the release signing values, for both the phone and watch apps.
- `app/build.gradle.kts` configures SDK levels, application ID, build types,
  Compose, and runtime dependencies. It signs release builds when an upload key
  is supplied, and builds the transition build over the old app ID with
  `-PlegacyAppId`.
- `shared/build.gradle.kts` configures the data layer library and Room/KSP
  (its schemas export to `app/schemas`).
- `wear/build.gradle.kts` configures the watch app: the phone's application ID,
  `minSdk = 30`, the same signing, and a `versionCode` of the phone's plus
  1,000,000,000 so the two uploads never collide.
- `gradle/libs.versions.toml` centralizes every dependency and plugin version
  (including the Kotlin Compose compiler plugin and KSP) and their aliases.
- `gradle.properties` turns on Gradle's build cache and configuration cache, so
  repeat builds reuse task outputs and skip re-running the build scripts.
- Release builds use R8 minification and resource shrinking.

## Main runtime flow

```mermaid
flowchart LR
    MainActivity["MainActivity<br/>sport selection · SportApp tabs"]

    subgraph ui["ui/"]
        Screens["Roster · Game · Training<br/>History · Settings screens"]
        AppVM["AppViewModel · DataViewModel<br/>(one per sport)"]
        SettingsVM["SettingsViewModel"]
        SyncVM["GameSyncViewModel<br/>(one for the app)"]
        TrainingVM["TrainingViewModel"]
        SubService["SubReminderService<br/>(while a clock runs)"]
        WatchOut["WatchSubAlerts ·<br/>WatchSubNowService"]
    end

    subgraph wear["wear/ (watch)"]
        WatchListener["SubAlertListenerService"]
        WatchScreen["SubAlertScreen ·<br/>notification"]
    end

    subgraph data["data/"]
        Repo["GameRepository"]
        Files["BackupIo · GameCsvIo<br/>backup, CSV, notes files"]
        Room[("Room: basketball_rotation.db v15<br/>players · games · game_events · game_players<br/>cricket_scorecards · cricket_field_positions")]
    end

    subgraph ai["ai/"]
        Settings["AiSettingsStore<br/>Keystore-encrypted keys"]
        Generators["DrillTextGenerators<br/>Gemini · Anthropic · OpenAI · Other"]
    end

    MainActivity --> Screens
    MainActivity --> SyncVM
    Screens --> AppVM
    Screens --> TrainingVM
    Screens --> SettingsVM
    AppVM --> Repo
    AppVM --> Files
    SyncVM --> Repo
    SyncVM --> SubService
    SubService --> Repo
    SubService --> WatchOut
    WatchOut -- "alert (Data Layer)" --> WatchListener
    WatchListener --> WatchScreen
    WatchScreen -- "Sub now" --> WatchOut
    WatchOut --> Repo
    Repo --> Room
    Files --> Room
    TrainingVM --> Settings
    TrainingVM --> Generators
    Generators --> Providers(["AI provider API<br/>or a local server"])
```

The selected sport is persisted independently from roster and game data.
`AppViewModel` and `DataViewModel` instances are keyed by sport so each sport's state remains
isolated while using the same application screens and repository patterns. What follows every
sport's games at once (Game Day mode, the clock notification, sub reminders) lives in the single
`GameSyncViewModel` instead, so visiting several sports doesn't repeat it. Screens collect state
with `collectAsStateWithLifecycle`, so the view models' `WhileSubscribed` flows (and their Room
queries) stop a few seconds after the app goes into the background.
