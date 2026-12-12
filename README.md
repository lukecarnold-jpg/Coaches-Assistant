# Coaches Assistant

Coaches Assistant is a coach-focused Android app for managing team rosters, tracking live game events, and exporting post-game data — across 17 team sports: Basketball, Netball, Soccer, AFL, Rugby Union, Rugby League, Futsal, Field Hockey, Ice Hockey, Touch Football, Water Polo, Handball, Lacrosse, Gaelic Football, Flag Football, Ultimate Frisbee, and Cricket.

The app is built with Kotlin, Jetpack Compose, Room, and an optional AI-powered training assistant (Google Gemini, Anthropic Claude, OpenAI ChatGPT, or any other OpenAI-compatible provider — your choice, for every sport). It is designed for local, in-season use and keeps the workflow lightweight: roster setup, live substitutions, score tracking, attendance, and exportable game records.

## Project status

- Android app (`:app`), plus a `:baselineprofile` module that generates its baseline profile (see "Baseline profile")
- Application ID and Kotlin package: `com.lonrad.coachesassistant`
- Multi-sport: a landing screen lets the user pick from 17 supported team sports (categorized into Court, Field, and Ice & Water sports); each sport gets its own roster and game history, plus sport-correct on-court size, scoring values, and period defaults (see "Sport support" below)
- UI: Jetpack Compose + Material 3
- Persistence: Room database (schema version 15)
- AI drills: user picks a provider on the Settings tab — Google Gemini (`gemini-3.8-flash` by default), Anthropic Claude (`claude-sonnet-5` by default), OpenAI ChatGPT (`gpt-5.5` by default; each model can be changed in Settings, e.g. once one is retired), or "Other" (any OpenAI-compatible endpoint the user configures, e.g. OpenRouter, Groq, Mistral, Azure OpenAI, or a self-hosted Ollama/vLLM server) — and supplies that provider's API key (debug builds of Gemini also fall back to `GEMINI_API_KEY` from `local.properties` if none is saved in-app)
- Build status: validated with the existing Gradle test task (`BUILD SUCCESSFUL`); a GitHub Actions workflow runs unit tests, lint, and a minified release build on every push/PR to `master`; Dependabot (`.github/dependabot.yml`) opens weekly PRs for dependency and Actions updates, which CI checks the same way

## Core features

- Sport support
  - Landing screen to pick from 17 team sports across Court, Field, and Ice & Water categories (Rugby prompts a "which code?" dialog for Union vs League)
  - Each sport gets its own roster and game history — players and games are tagged by sport and never mix across sports
  - One shared rotation-tracking engine, configured per sport (`ui/SportConfig.kt`) rather than a separate implementation per sport: on-court size (5 for Basketball up to 18 for AFL), optional squad positions (e.g. Netball's GS/GA/WA/C/WD/GD/GK), default period structure and duration, sport-correct scoring buttons (from a single "Goal" worth 1 point up to Rugby's Try/Conversion/Penalty/Drop Goal), and the label used for the per-player infraction counter (Foul, Penalty, Card, or Free Kick)
  - "Switch sport" in Settings returns to the landing screen without clearing any sport's data; the app remembers the last-picked sport across restarts
  - Position is an optional, informational label on a roster player — the app does not enforce sport-specific positional legality, interchange caps, or replacement rules
- Cricket
  - Recorded as a scorecard per player rather than live with a clock: no periods, lineups, or substitutions, so the Game tab is its own (`ui/CricketGameScreen.kt`)
  - Each player's batting (how out, runs, balls, 4s, 6s), bowling (overs such as 3.4, maidens, runs conceded, wickets), and fielding (catches, run-outs, stumpings), entered during the game or afterwards from the scorebook
  - Our score is the batters' runs plus extras, with wickets from how each batter was out; the other team's runs and wickets are entered. Scores show as runs/wickets ("Us 145/6 – 140/9 Hawks")
  - A field plan per game: tap a position on the field diagram (25 positions, from wicketkeeper and slips to long-on, mirrored for a left-handed batter) or a player in the list to place them; change it between overs, or start from the last game's field
  - The History tab's season summary for cricket: each player's innings, runs, high score, batting average and strike rate; overs, wickets, best bowling, bowling average and economy; and catches, run-outs, and stumpings
  - The game CSV export for cricket is the scorecard: one row per player, with both teams' scores and each player's field position
- Roster management
  - Add, edit, and remove players
  - Optional jersey number and optional sport-appropriate position
  - CSV import and CSV export (per sport; the columns are id, name, jersey number and position, and position is optional on import)
- Game management
  - Create, select, and delete games
  - Flexible periods (2 halves, 3 periods, or 4 quarters) with configurable durations, defaulted per sport (e.g. 3 periods for Ice Hockey)
  - Starting lineup selection from the players who are here (not marked absent), sized to the sport's on-court count; when everyone here plays (a full side with no subs, or fewer), they start ticked
  - Short-handed play: with fewer players here than a full side, the team can still take the field down to the sport's minimum (e.g. 7 for soccer under IFAB Law 3, 13 for Gaelic football, 5 for basketball), and the app says so when there aren't enough. Each sport's minimum defaults to its rules and can be changed in Settings for competitions that differ
  - Live substitutions and multi-sub workflows, with numbered badges showing which bench player is paired with which outgoing court player
  - Uneven changes: a player can come on without a swap (e.g. arriving late to a short-handed side, up to a full side) or go off without a replacement (e.g. injured), with a note when that leaves the side below its minimum; these show in the event log as "comes on" / "goes off" and can be undone like any substitution
  - Countdown timer with start, stop, reset, and manual adjustment; it stops itself when the period runs out, and game time is never counted past the end of a period
  - Team timeouts (basketball, 2 per half): the Timeout button shows how many are left in the current half, logs the timeout in the event log, and stops a running clock. Once a half's timeouts are used the button is disabled, and the count resets at the next half. Only our team's timeouts are counted, and the other sports don't have timeouts yet
  - Per-player on-court shift timer that starts from 0 the moment a player is subbed on and freezes when they're subbed off, tracked against the game clock rather than wall-clock time
  - Game stats cards lead with an ON COURT/BENCH status badge and a live time (current shift length while on court, elapsed bench time since their last sub-off while benched)
  - Equal-share playing-time targets: each available (non-absent) player's share of the game's on-court time, shown on player cards and game stats with how far they are behind or ahead of an even share so far; the substitution list puts the bench player furthest behind first
  - Substitution suggestions: when a player on court is 2 minutes ahead of an even share and one on the bench is 2 minutes behind, a banner on the Game tab suggests swapping them ("#1 Ava off (02:30 ahead) · #6 Fay on (12:30 behind)"), with Sub now (undoable) and Later (hides that pair for another 2 minutes of play). Optionally also as a notification with a Sub now button, while the clock runs
  - Team and opponent score tracking, with the sport's scoring buttons available for both sides, and opponent-score events in the event log labeled with the actual opponent team name (falling back to "Opponent" only when no name was entered)
  - Per-player infraction logging (labeled Foul/Penalty/Card/Free Kick per sport) and MVP vote tracking
  - Per-game attendance management
  - Coaching notes with TXT export
  - Event editing and deletion
  - Undo from the snackbar after a score, team or opponent adjustment, infraction, MVP vote, timeout, or substitution (a batch of subs undoes as one); a substitution is only undone if its players are still where it put them
  - End-game workflow
  - Game Day mode (Android 10+): a button on the Game screen silences notifications until that game's End Game (or the game is deleted). It's the app's own "Game day" Do Not Disturb mode, letting through calls from starred contacts, repeat callers, and alarms; the first time, the app explains and opens the system screen to grant Do Not Disturb (Modes) access
- Game history
  - Dedicated History tab listing all finished games, newest first
  - Season summary at the top: win/loss/tie record, points for and against (with per-game averages), and each roster player's games played, total and average minutes, points, infractions, and MVP votes across every finished game for the sport
  - Win/loss/tie badge, final score, and end date/time per game
  - View (jumps to the read-only game on the Game tab), export, and delete actions
  - Finished games are removed from the active "Games" list on the Game tab once ended
- Exports
  - Roster CSV
  - Game event CSV
  - Coaching notes TXT
- Adaptive layouts
  - Compact layout with bottom navigation
  - Back returns to the main tab (Game during a game, otherwise Roster) before leaving the app
  - Expanded screens with navigation rail and split panels
- Training tab (every sport)
  - Age-group drill generation via a user-chosen AI provider: Google Gemini, Anthropic Claude, OpenAI ChatGPT, or a custom OpenAI-compatible endpoint
  - A request in progress can be cancelled (e.g. a slow local server), which stops the network call and puts back the drills that were showing
  - A reply that isn't from an AI (e.g. a web page from a mistyped "Other" endpoint URL, or hotel Wi-Fi's sign-in page) gets its own message naming the server, and a reply cut off at the model's length limit is reported rather than shown with its last drill half-written
  - Each drill has a Report button, as Google Play requires for AI-generated content: the coach picks a reason (offensive, unsafe, wrong, or something else) and can add details, then the drill comes off the list and their email app opens with a report to the developer (`ai/DrillReport.kt`). It holds the drill, the reason, how it was generated (sport, age group, provider, model), and the app and Android versions, but never the API key or an "Other" endpoint's address. With no email app, the dialog stays open and gives the address instead
- Settings tab
  - "Switch sport" returns to the sport landing screen
  - "Language": the phone's language, English, Español, Français, or Italiano; the app switches straight away, and AI drills are generated in the chosen language. On Android 13+ the same choice is also in the phone's per-app language settings
  - "Minimum players to field a team" for the current sport, from 1 to a full side, defaulting to the sport's rules
  - Substitutions: "Suggest substitutions" (on by default) and "Notify me when it's time to sub" (off by default; asks for the notifications permission on Android 13+). While a clock runs with notifications on, a foreground service (shown as a silent "Sub reminders on" notification) checks every 15 seconds, so reminders keep coming with the phone locked and the app in the background; it stops when the clock stops. Game Day mode silences it like any other app's, unless the coach allows Coaches Assistant in that mode's settings. With the watch app installed, the alert also goes to the paired watch (see "Watch app")
  - "Keep screen on while the clock runs" (on by default) stops the phone locking mid-game; the normal screen timeout returns as soon as the clock stops
  - "Show the running clock in notifications" (off by default; asks for the notifications permission on Android 13+): while a clock runs, a silent notification shows the game, period, score, and a live countdown, with a Stop clock button. On the lock screen only the clock shows. The system counts it down, so it stays right with the app closed, and it disappears when the clock stops or the period ends
  - Choose which AI provider generates drills, and add, update, or remove that provider's API key directly in the app, encrypted at rest on-device with an AES-256-GCM key held in the Android Keystore, usable only while the phone is unlocked on Android 9 and later (`ai/AiSettingsStore.kt`)
  - Each provider requires its own API key; the app does not support signing in with a Gemini, Claude, or ChatGPT account (see "AI provider access" below for why)
  - A Gemini key saved in-app takes priority over any build-time `GEMINI_API_KEY` (debug builds only); Anthropic, OpenAI, and the "Other" provider have no build-time fallback
  - Gemini, Anthropic, and OpenAI each have a default model and an optional "Model name" to use another (e.g. once the default is retired), without an app update
  - "Other" also requires an endpoint URL and model name, since it can point at any OpenAI-compatible service
  - "Other" endpoints must use `https://`, except servers on the local network (localhost, private IP ranges including Tailscale's `100.64.0.0/10`, and `.local`/`.lan`/single-label hostnames), which may use plain `http://` and can be used without an API key — e.g. `http://192.168.1.20:11434/v1/chat/completions` for Ollama
  - On Android 17+, reaching a server on the local network needs the "local network access" (Nearby devices) permission; the app asks for it when a local endpoint is saved or used, and explains how to turn it on if it was declined
  - Back up all data (every sport's players, games, events, and lineups) to a JSON file, and restore it on this or another device; a restore replaces all current data after a confirmation, and a file that can't be read leaves everything unchanged. API keys aren't included. A backup can be protected with a password: it's then encrypted with AES-256-GCM under a key derived from the password (PBKDF2-HMAC-SHA256, 600,000 iterations), and it can't be opened without that password. A backup that holds basketball timeouts is marked so that older app versions refuse it rather than reading the timeouts as scores. Showing an API key, backing up or restoring, and deleting data ask for the phone's unlock when a screen lock is set. Android's own backup covers the display, substitution, and sport settings (not API keys). Rosters and games are included in Android's cloud backup only on Android 12 and later, and only when the phone's backup is end-to-end encrypted (which needs a screen lock)
  - Selectively delete the current sport's players, games, or events (other sports are untouched), or delete everything across every sport

## Watch app

A Wear OS companion (`wear/`) shows the phone's substitution alerts on the coach's wrist. It's a first version, so that's all it does: the game clock, scores, and lineup stay on the phone.

- The alert shows who to take off and who to put on, with how far each is from an even share, as a notification (it buzzes) and on the app's screen. Sub now makes the swap on the phone; the watch then says whether it was made, or that the lineup changed on the phone first, and buzzes once or twice to match.
- It needs the paired phone, with Coaches Assistant, and the phone's "Notify me when it's time to sub" setting on, since the phone works out each suggestion. The watch keeps no game data of its own.
- An alert goes away when the suggestion does, or when its game ends. The watch also hides any alert older than 30 minutes, in case the phone couldn't remove it.
- The phone's own sub notification isn't forwarded to the watch, so each alert arrives once.
- English, Spanish, French, and Italian, like the phone app.

## Tech stack

Every dependency and plugin version is in `gradle/libs.versions.toml`.

- Kotlin (Compose compiler plugin `2.5.0`)
- Android Gradle Plugin 9.5.3
- Gradle wrapper 9.9.3
- Java 17
- Jetpack Compose BOM `2026.12.00`
- ViewModel / lifecycle patterns; screens collect state with `collectAsStateWithLifecycle`, so nothing is queried while the app is in the background
- Room `2.8.5` + KSP `2.3.15`
- OkHttp `5.5.1` (direct REST calls to every AI provider: Gemini, Anthropic, OpenAI, and OpenAI-compatible endpoints), with `okhttp-coroutines` so a request is cancelled along with its coroutine
- Watch app: Play services Wearable `20.0.1` (the Wear Data Layer, also used by the phone app) and Wear Compose Material 3 `1.7.1`
- AndroidX Biometric `1.4.0` — asks for the phone's unlock before showing an API key, backing up or restoring, or deleting data (`ui/DeviceAuth.kt`)
- AndroidX Security Crypto `1.1.0` — deprecated upstream. Only the transition build (`-PlegacyAppId`) includes it, to move API keys saved by pre-4.2 builds out of `EncryptedSharedPreferences` on first launch (`src/legacy`). The published app doesn't include it

## Requirements

From the current Gradle configuration:

- `compileSdk` 37.1 (API 37 with minor API level 1, which Compose 1.13 needs)
- `targetSdk = 37`
- `minSdk = 26` (the watch app: `minSdk = 30`, Wear OS 3 or later)
- JDK 17
- Android Studio with Android SDK Platform 37.1 installed (Gradle downloads it if it's missing)

## Setup

1. Clone or open the project in Android Studio.
2. Ensure JDK 17 is configured for Gradle.
3. Add an optional API key for whichever AI provider you want the Training tab to use, either:
   - In-app: open the Settings tab, pick a provider chip (Google Gemini, Anthropic Claude, OpenAI ChatGPT, or Other), and paste its key into "AI training assistant" (no rebuild required; for Gemini this takes priority over the build-time key), or
   - At build time, in `local.properties` at the project root (Gemini, debug builds only — release builds never include it, since a key in the APK can be extracted):

```properties
GEMINI_API_KEY=your_key_here
```

If no key is set for the selected provider, the app still builds, but the Training tab will show an error when generating AI drills.

## Moving from the old app

The app ID is `com.lonrad.coachesassistant`. Earlier builds used other IDs, and Android can't update an install to a different ID. One app can't read another's data, so the old and new apps install side by side, and data moves across through a backup file.

### From 4.0–4.2 (`com.lukearnold.coachesassistant`)

These versions already have backup and restore, so no special build is needed:

1. In the old app (installed first, so both show as "Coaches Assistant"), go to **Settings → Backup → Back up all data**.
2. Install the new app, go to **Settings → Restore from backup**, and pick that file.
3. Re-enter your AI API keys in the new app (backups never include them), then uninstall the old one.

### From before the rename (`com.example.basketballrotation`)

Those versions have no backup, so the move goes through a transition build:

1. With the device connected, install the transition build over the old app: `./gradlew installDebug -PlegacyAppId` (Windows: `gradlew.bat installDebug -PlegacyAppId`). It's today's code under the old app ID, so it installs as an update: your data is migrated and kept. It shows up as "Old Coaches Assistant".
2. Open it and go to **Settings → Backup → Back up all data**.
3. Open the new Coaches Assistant app, go to **Settings → Restore from backup**, and pick that file.
4. Re-enter your AI API keys in the new app (backups never include them), then uninstall "Old Coaches Assistant".

## AI provider access

The app requires each user's own API key per provider (entered in Settings) rather than a "log in with your Gemini/Claude/ChatGPT account" option. This is deliberate: as of the time this was implemented, Google and Anthropic have both made it a Terms of Service violation for a third-party app to use a consumer subscription's login (Gemini Advanced/Ultra, Claude Pro/Max) instead of billed API access, with real account suspensions enforced — including paying subscribers. OpenAI's "Sign in with ChatGPT" is scoped to its own Codex tooling, not general third-party apps. API keys are the only supported, ToS-compliant path for a third-party app like this one.

The fourth "Other" provider extends this to any additional service by having the user supply their own endpoint URL, model name, and API key, rather than the app adding a named integration for every possible provider. It's scoped specifically to services that speak the OpenAI chat-completions request/response shape (the de facto standard most third-party and self-hosted providers use), not an arbitrary-schema client.

## Running locally

Use the Gradle wrapper from the repo root (on Windows, run `gradlew.bat` instead of `./gradlew`):

```sh
./gradlew testDebugUnitTest   # unit and Compose UI tests (JVM, via Robolectric; no emulator needed)
./gradlew lintDebug
./gradlew spotlessCheck       # formatting (ktlint); ./gradlew spotlessApply fixes it
./gradlew assembleDebug
./gradlew installDebug        # install on a connected device or running emulator
```

Release builds have R8 minification and resource shrinking enabled (`./gradlew assembleRelease`). No release signing config is checked in, so the APK is unsigned. To try one on an emulator, sign it with the debug keystore; it then installs over a debug build without losing data:

```sh
./gradlew assembleRelease
BT=$ANDROID_HOME/build-tools/<version>
$BT/zipalign -f -p 4 app/build/outputs/apk/release/app-release-unsigned.apk aligned.apk
$BT/apksigner sign --ks ~/.android/debug.keystore --ks-pass pass:android --ks-key-alias androiddebugkey --key-pass pass:android --out release.apk aligned.apk
adb install -r release.apk
```

`versionCode` is the number of commits in the checked-out history (`git rev-list --count HEAD`), so it goes up with every commit on `master`, whose history is linear because PRs are rebase-merged. Build from a full clone: a shallow clone gets a too-low code (with a warning), and a copy with no `.git` falls back to `1`. To set it explicitly, pass `-PversionCode=N`, e.g. `./gradlew assembleRelease -PversionCode=150`. `versionName` comes from the latest `vX.Y.Z` git tag (see Publishing → Releasing). The watch app (`wear/`) uses the same numbers, except that its `versionCode` is the phone's plus 1,000,000,000, since Play needs each upload in a listing to have its own. Both are signed with the same release key, which the Wear Data Layer needs before they can talk. These are set once, in the root `build.gradle.kts`.

## Publishing

### Releasing

`versionName` comes from git tags: tag the commit you release as `vX.Y.Z` and builds of it are named `X.Y.Z`; builds of later commits are named e.g. `X.Y.Z-dev.3` (three commits past the release), so they can't be mistaken for it. With no tag yet it's `1.0`; `-PversionName=...` overrides it.

```sh
git tag v1.0.0 && git push origin v1.0.0
./gradlew bundleRelease   # from the tagged commit
```

This builds two bundles: the phone app's (`app/build/outputs/bundle/release/`) and the watch app's (`wear/build/outputs/bundle/release/`). They share the application ID, so both go to the same Play listing: the watch bundle to its Wear OS release track.

### Signing

Google Play needs release builds signed with your **upload key**. Create one once and keep it, and its passwords, somewhere safe and out of this repo (with Play App Signing, Google holds the actual app-signing key and a lost upload key can be reset):

```sh
keytool -genkeypair -keystore ~/keys/coaches-assistant-upload.jks -alias upload \
  -keyalg RSA -keysize 2048 -validity 10000
```

Then give the build four values, from any one of: `~/.gradle/gradle.properties` (outside the repo), environment variables, or the gitignored `local.properties`:

```properties
RELEASE_STORE_FILE=/Users/you/keys/coaches-assistant-upload.jks
RELEASE_STORE_PASSWORD=...
RELEASE_KEY_ALIAS=upload
RELEASE_KEY_PASSWORD=...
```

`./gradlew bundleRelease` then produces a signed `app/build/outputs/bundle/release/app-release.aab` to upload to Play. With none of the values set, release builds stay unsigned; with only some set, the build stops and says which are missing.

To have CI build the signed bundle on every push to `master`, add these repository secrets (Settings → Secrets and variables → Actions): `RELEASE_KEYSTORE_BASE64` (the output of `base64 -i ~/keys/coaches-assistant-upload.jks`), `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, and `RELEASE_KEY_PASSWORD`. The bundle is attached to the workflow run as the `release-bundle` artifact. Without the secrets, that step is skipped.

### Crash reports from release builds

Release builds are obfuscated by R8 but keep line numbers (`app/proguard-rules.pro`), so a stack trace can be turned back into real names with that build's `app/build/outputs/mapping/release/mapping.txt`. A bundle built with `./gradlew bundleRelease` carries its mapping inside it, so Play Console deobfuscates its crash reports on its own. For anything else, keep the mapping from the build you shipped: CI attaches it to every run as the `r8-mapping` artifact, and `retrace` (in the Android SDK's `cmdline-tools`) applies it, e.g. `retrace mapping.txt stacktrace.txt`.

### Memory and DEX requirements

Google Play's product requirements for memory and DEX code apply from **15 February 2027**. After each release, check both apps (phone and watch) in Play Console:

- **Memory:** in Android vitals, the daily P90 memory metrics (anonymous RSS plus swap, and bitmap memory) must stay below Play's documented P90 thresholds on phones and tablets. In December 2026, a release-like build (`./gradlew :app:assembleBenchmarkRelease`) used about 70 MB of anonymous RSS plus swap on a Pixel 10 Pro emulator (Android 17), with no rise after 1,500 random taps or in the background. Read it yourself with `adb shell dumpsys meminfo com.lonrad.coachesassistant` and the `RssAnon` and `VmSwap` lines of `/proc/<pid>/status`. The app draws no bitmaps, and its screens stop collecting data 5 seconds after they're hidden (`SharingStarted.WhileSubscribed(5_000)`). Keep both true when adding features.
- **DEX:** the app bundle explorer shows each bundle's DEX size. The rule applies only above 10 MB of DEX, which then needs at least 25% coverage from optimization, shrinking, and obfuscation. In December 2026 the phone app had 3.7 MB and the watch app 1.8 MB, with R8 (`proguard-android-optimize`) renaming 98% of classes in each. Keep `proguard-rules.pro` keep rules narrow; a broad `-keep` or `-dontoptimize` lowers that coverage.

### Privacy policy and Play listing

Play requires a privacy policy URL. The policy is [`docs/privacy-policy.md`](docs/privacy-policy.md), and since this repository is public it can be linked directly: <https://github.com/lukecarnold-jpg/Coaches-Assistant/blob/master/docs/privacy-policy.md>. GitHub Pages would give it a shorter address. Update its effective date whenever it changes.

For Play's **Data safety** form, the relevant facts (review them against Google's current definitions before submitting):

- Everything the coach enters (rosters, games, notes) stays on the device, apart from the watch alerts below; the app has no server, accounts, ads, analytics, or crash reporting.
- The only internet traffic the app makes itself is generating drills: the selected sport and age group (and the app's language, when it isn't English), plus the user's own API key, go to the AI provider the user chose. No player or game data is sent with it.
- With the watch app installed and substitution notifications on, each substitution alert goes to the coach's own paired watch: two players' names and jersey numbers, how far each is from an even share of playing time, and the game's ID. Google Play services' Wear Data Layer carries it, directly over Bluetooth or Wi-Fi, or through Google's servers when the watch isn't connected to the phone directly. It never reaches the developer.
- Backups saved with a password are encrypted (AES-256-GCM); the password isn't stored or sent anywhere.
- Data is encrypted in transit (all built-in providers use HTTPS; plain HTTP is only allowed to a server on the user's local network).
- Users can delete their data in the app (Settings → Delete data) or by uninstalling.
- Reporting a drill opens the user's own email app with the report; the app itself sends nothing, and the user decides whether to send the email.

The app declares a **foreground service** of type `specialUse` (`ui/SubReminderService.kt`), so Play Console's App content → Foreground service permissions needs a declaration. What it does: while a game clock the coach started is running and substitution notifications are on, it checks playing time every 15 seconds and notifies when a substitution would even out minutes; it stops when the clock stops. Play may ask for a short video of the feature.

## Testing

CI (`.github/workflows/android-ci.yml`) runs on every push and PR to `master`: a formatting check (Spotless/ktlint), the unit and UI tests, lint, and a minified release build, whose R8 mapping is kept as the `r8-mapping` artifact. It also builds the transition build (`-PlegacyAppId`) and checks that the release build doesn't include the deprecated Security Crypto library.

The automated tests cover:

- Game logic: the player time/points/bench calculator (including legacy events past the period end), playing-time targets, season totals, clock rules (auto-stop, never moving before recorded events), and confirmation messages
- Data: `GameRepository`'s transactions and undo against an in-memory Room database, every Room migration against the exported schemas, backup/restore round trips, and CSV import/export
- AI: request/response parsing for each provider (including replies cut off at the length limit), the real request path against a local mock server (non-JSON and error replies), local-network endpoint rules, and settings storage
- View models: lineup checks and failed writes being reported (`AppViewModel`, against an in-memory database), Game Day mode following every sport's games (`GameSyncViewModel`), and drill generation's key, model, and error handling (`TrainingViewModel`, with a fake provider)
- Screens (Compose UI tests on Robolectric): confirmation dialogs, toggling rows by their label, the clock editor, and cancelling drill generation

One instrumented smoke test (`app/src/androidTest/.../CoachSmokeTest.kt`) plays a whole game in the real app on a device: picks Basketball, adds six players, creates a game, sets the lineup, makes a substitution, ends the game, and finds it in History. It isn't run by CI, which has no emulator. Run it with an emulator running:

```sh
./gradlew connectedDebugAndroidTest
```

It deletes the app's data first so it always starts from an empty app, and so it only runs on an emulator (on a phone it's skipped).

Last checked by hand on the Pixel 10 Pro emulator (API 37) in September 2026:

- A live game: clock auto-stop and keep-screen-on, playing-time labels, scoring and substitution undo, End Game and other confirmations
- Substitutions: joining a short court without a swap, going off without a replacement (below the minimum), and undoing it
- Fielding: the lineup offering only players who are here, pre-ticking them when all play, too few to field a team, and a short-handed lineup after lowering the minimum
- Substitution suggestions: the banner naming the pair at the predicted times, the notification arriving with the clock running, and its Sub now making the swap from the notification shade
- The game clock notification: the permission prompt, the live countdown in the shade, and Stop clock stopping the app's clock
- Game Day mode: granting Modes access, silencing (priority-only Do Not Disturb), staying on after the app is closed, and turning off from its button, End Game, or deleting the game
- Backup and restore, including onto a wiped app; the transition build migrating the old app's data and restoring it into the new app
- The Other provider against a local Ollama server over plain http, including the Android 17 local network permission
- Light and dark mode, and the minified release build (signed with the debug key) through the flows above

### Baseline profile

Release builds ship with a baseline profile (`app/src/release/generated/baselineProfiles/`): the code a coach's usual path through the app runs, which Android compiles ahead of time for a faster start and smoother first use. Play applies it on install; `profileinstaller` applies it for other installs. It's generated by the `:baselineprofile` module, which drives the app through launch, adding a player, creating a game, scrolling the Game tab, and every tab.

Regenerate it after significant UI changes, with an emulator or phone connected (Android 9+; this reinstalls the app, clearing its data on that device):

```bash
./gradlew :app:generateReleaseBaselineProfile
```

To measure what it saves, time cold starts with and without it (a real phone gives the truest numbers; an emulator's are only indicative):

```bash
./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.lonrad.coachesassistant.baselineprofile.StartupBenchmark
```

The class filter matters: without it the run also includes the profile generator's tests, which skip themselves outside profile generation, and Gradle counts those skips as failures. Neither command runs in CI, which builds with the committed profile.

## High-level project structure

- Watch app (`wear/`, Wear OS): shows only the phone's substitution alerts for now. The phone computes each suggestion and sends it over the Wear Data Layer (`app/.../ui/WatchSubAlerts.kt`); the watch shows it as a notification and a screen, and its Sub now action sends the swap back, which the phone makes (`app/.../ui/WatchSubNowService.kt`). The shared message format is in `shared/.../data/WatchContract.kt`. The watch needs the phone connected, and alerts follow the phone's substitution notification setting.
- App entry
  - `app/src/main/java/com/lonrad/coachesassistant/MainActivity.kt` — routes between the sport landing screen and the per-sport app shell (`SportApp`), and creates the view models (sport-keyed `AppViewModel` and `DataViewModel`, plus `SettingsViewModel` and `TrainingViewModel`, and one app-wide `GameSyncViewModel` that keeps Game Day mode, the clock notification, and sub reminders in step with every sport's games)
- Sport layer
  - `shared/src/main/java/com/lonrad/coachesassistant/data/Sport.kt` — the `Sport` enum (domain concept, shared by the DAOs/repository and the UI)
  - `app/src/main/java/com/lonrad/coachesassistant/ui/SportConfig.kt` — per-sport rotation/scoring configuration (on-court size, squad positions, period defaults, scoring options, infraction label)
  - `app/src/main/java/com/lonrad/coachesassistant/ui/SportSelectionScreen.kt` — the landing screen, including the Rugby Union/League picker dialog
  - `app/src/main/java/com/lonrad/coachesassistant/ui/SportPreferences.kt` — remembers the last-picked sport across app restarts
- UI screens
  - `app/src/main/java/com/lonrad/coachesassistant/ui/RosterScreen.kt`
  - `app/src/main/java/com/lonrad/coachesassistant/ui/GameScreen.kt` — top-level Game tab layout; delegates to:
    - `GameControlPanel.kt` (clock/score controls, lineup, substitution)
    - `GameStatsPanel.kt` (game creation/list, stats, event log)
    - `PlayerActionCard.kt` (per-player on-court action card)
    - `GameDialogs.kt` (attendance and event-edit dialogs)
    - `GameNotesPanel.kt` (coaching notes panel and dialog)
    - `GameFormatting.kt` (event description, period label, and time formatting helpers)
  - `app/src/main/java/com/lonrad/coachesassistant/ui/GameHistoryScreen.kt`
  - `app/src/main/java/com/lonrad/coachesassistant/ui/TrainingScreen.kt`
  - `app/src/main/java/com/lonrad/coachesassistant/ui/SettingsScreen.kt`
  - Shared components: `app/src/main/java/com/lonrad/coachesassistant/ui/Components.kt` (includes `GameListCard`, used by both the Game and Game History screens)
  - Theme: `app/src/main/java/com/lonrad/coachesassistant/ui/Theme.kt`
  - Shared file-export launcher: `app/src/main/java/com/lonrad/coachesassistant/ui/FileExport.kt`
- State and logic
  - `app/src/main/java/com/lonrad/coachesassistant/ui/AppViewModel.kt`, with the pure `calculatePlayerGameStats` function in `PlayerGameStats.kt`
  - `app/src/main/java/com/lonrad/coachesassistant/ui/DataViewModel.kt` (backup, CSV, clearing data) and `SettingsViewModel.kt` (display and substitution settings)
  - `app/src/main/java/com/lonrad/coachesassistant/ui/TrainingViewModel.kt`
  - `app/src/main/java/com/lonrad/coachesassistant/ui/SubReminderService.kt` — the foreground service behind substitution reminders
- AI provider layer (`app/src/main/java/com/lonrad/coachesassistant/ai/`)
  - `AiProvider.kt` — the Gemini/Anthropic/OpenAI/Other enum, each provider's preferences key, display strings, and default model
  - `CustomEndpointConfig.kt` — user-supplied endpoint URL and model name for the "Other" provider
  - `Drill.kt` — the parsed-drill domain model
  - `DrillParsing.kt` — pure prompt-building and response-parsing functions (unit tested)
  - `DrillTextGenerators.kt` — one `DrillTextGenerator` implementation per provider, each a direct REST call (Other and OpenAI share an `openAiCompatibleRequest` helper)
- Data layer (the `:shared` module, which has no screens, so a companion app can reuse it; its unit tests run with `./gradlew :shared:testDebugUnitTest`)
  - Entities: `shared/src/main/java/com/lonrad/coachesassistant/data/Entities.kt`
  - DAOs: `shared/src/main/java/com/lonrad/coachesassistant/data/Dao.kt`
  - Repository: `shared/src/main/java/com/lonrad/coachesassistant/data/GameRepository.kt`
  - Database: `shared/src/main/java/com/lonrad/coachesassistant/data/AppDatabase.kt`
  - MVP-vote serialization: `shared/src/main/java/com/lonrad/coachesassistant/data/MvpVotes.kt`
  - Room schema exports: `app/schemas/com.lonrad.coachesassistant.data.AppDatabase/`

## Data model summary

- `players`: roster entries (`id`, `name`, optional `jerseyNumber`, `sport`, optional `position`)
- `games`: game metadata and state (score and MVP totals derived from events, timer, `periodCount` and period length, notes, `isFinished` flag and `finishedAt` timestamp, `sport`, `onCourtSize`; for cricket, `extras`, `teamWickets`, and `opponentWickets`)
- `cricket_scorecards`: one player's batting, bowling (in balls, so partial overs add up), and fielding in one cricket game; deleting the player keeps the row (its runs still count), deleting the game removes it
- `cricket_field_positions`: each cricket game's field plan, one player per position
- `game_players`: each game's on-court and absent players, one row per player; rows cascade-delete with their game or player
- `game_events`: event timeline entries (lineup, substitutions, team score, opponent score, per-player infractions, MVP votes, period changes, team timeouts, game end) — the `FOUL` event type is shared across sports and relabeled per sport in the UI (Foul/Penalty/Card/Free Kick)

## CSV and TXT notes

- Roster CSV columns:
  - `id,name,jerseyNumber,position` (position may be left out; files from before it existed still import)
- Game export data includes metadata and event detail such as:
  - `gameId,gameTitle,opponent,createdAt,teamScoreAtExport,gameNotes,...`
- Coaching notes export is plain text and includes a header plus the game notes body.
- A CSV value starting with `=`, `+`, `-`, or `@` is written with a leading `'`, so a spreadsheet shows it as text instead of running it as a formula; roster import removes the `'` again. See `SECURITY.md`.

## Known notes and risks

- Destructive migration is intentionally enabled for downgrades in `AppDatabase.kt`; this protects the normal upgrade workflow but will clear local data if the app is downgraded.
- The database file is still named `basketball_rotation.db` from before the app covered other sports: renaming it would strand existing installs' data and the files Android's backup rules name, so it stays.
- A game's score and MVP totals are stored on the game row for quick display, but are always recomputed from its events (the source of truth) whenever events change.
- The project is local-first and does not currently include a backend, cross-device sync, or account-based auth system.
- The game clock is timed against the phone's wall-clock time, so it survives the app being closed or the phone restarting. If the phone's time is set back while a clock runs, no time is taken off what was already played; if it's set forward, the clock jumps forward too (never past the end of the period). Timing against `elapsedRealtime` as well would need a schema change and isn't done.

## Roadmap and history

See `DEVELOPMENT_HISTORY.md` for the version-by-version background leading up to the current project state.

## License

There is currently no license file in this repository. If you plan to distribute or publish the app, add a `LICENSE` file and update this section appropriately.
