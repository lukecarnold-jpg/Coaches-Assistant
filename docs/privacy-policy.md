# Coaches Assistant — Privacy Policy

_Effective: 10 December 2026_

Coaches Assistant is an app for sports coaches to manage team rosters, track games, and generate training drills. This policy explains what information the app handles and where it goes.

## Summary

- Your rosters, games, and notes stay on your device.
- The app has no accounts, no advertising, no analytics, and no crash reporting.
- If you use the Coaches Assistant watch app, substitution alerts (two players' names, and how far each is from an even share of playing time) go from your phone to your paired watch.
- The only information the app itself sends over the internet is when you generate training drills: the sport and age group you pick (and the app's language, if it isn't English) go to the AI provider you chose, using your own API key.
- If you report a drill, your email app opens with a report for you to send us. Nothing is sent unless you send it.

## Information stored on your device

The app stores what you enter, only on your device:

- **Rosters:** player names, and optionally jersey numbers and positions.
- **Games:** scores, substitutions, fouls, playing time, attendance, MVP votes, and coaching notes.
- **Settings:** your chosen sport, display preferences, and AI provider settings. API keys you enter are encrypted on the device.

This information is not sent to us or to anyone else. We do not operate a server and cannot see your data.

## Training drills and AI providers

When you tap **Generate AI Drills**, the app sends a request to the AI provider you selected in Settings (Google Gemini, Anthropic Claude, OpenAI ChatGPT, or another OpenAI-compatible service you configure). The request contains:

- the **sport** and the **age group** you selected, in a short instruction asking for drills;
- the **language** the app is shown in, if it isn't English, so the drills come back in that language; and
- **your API key** for that provider, which it needs to accept the request.

No player names, game data, notes, or other information from the app is included. The provider's own privacy policy governs how it handles these requests. If you configure a server on your local network (for example, one you run yourself), the request goes only to that server.

## Reporting a drill

If a generated drill is offensive, unsafe, or wrong, you can tap **Report** on it. You choose a reason and can add details, and then your email app opens with a message to us. The message contains:

- the drill, the reason you chose, and any details you added;
- the sport, age group, AI provider, and model the drill came from; and
- the app version and Android version.

It doesn't include your API key, player names, game data, or the address of a server you configured. Nothing is sent unless you send that email yourself, and we receive whatever your email app sends with it, such as your email address. We use reports only to look into the problem and improve the drills, and we don't share them.

## Watch app

If you install the Coaches Assistant app on a Wear OS watch and turn on "Notify me when it's time to sub", each substitution alert is sent from your phone to your paired watch, so you can see it and make the swap from your wrist. An alert contains the names (as the app shows them, with jersey numbers) of the player to take off and the player to put on, how far each is from an even share of playing time, and an ID for the game.

Google Play services carries the alert between your phone and watch: directly when they're connected over Bluetooth or Wi-Fi, or through Google's servers when they aren't. Google's privacy policy governs that transfer. The alert is removed when it no longer applies or the game ends, and the watch hides it after 30 minutes in any case; the watch app keeps no other data. It isn't sent to us.

## Backups and exports

- **Android backup:** if you have Android's backup turned on, your sport and display settings are included in your device's backup (for example, to your Google account). Your rosters and games are included only on Android 12 and later, and only when that backup is end-to-end encrypted, which needs a screen lock on your phone; otherwise they're left out. Moving to a new phone with a direct transfer from your old one also copies them. API keys and AI provider settings are never included.
- **Backup passwords:** when you save a backup, you can protect it with a password. The backup is then encrypted, and nobody can read the names and games in it without that password. The app doesn't keep the password, and we never receive it, so it can't be recovered: if you lose it, the backup can't be opened.
- **Files you create:** backups, roster CSVs, game CSVs, and notes you export are saved where you choose. CSVs, notes, and backups saved without a password are plain text that anyone with the file can read. What happens to those files afterwards is up to you.

## Permissions

- **Internet:** to reach the AI provider when you generate drills.
- **Local network access (Android 17 and later):** only requested if you set up an AI server on your local network, so the app can reach it.
- **Notifications (Android 13 and later):** only requested if you turn on the game clock notification or substitution notifications. The watch app asks when it's first opened, to show substitution alerts.
- **Vibration (watch app):** to buzz when a substitution you made from the watch was made, or wasn't.
- **Do Not Disturb access:** only requested if you use Game Day mode, so the app can silence notifications during a game. The app turns on its own "Game day" mode and never reads your notifications.

## Children

The app is intended for coaches. Coaches may enter the names of players, who may be children; that information stays on the coach's device as described above, except that a substitution alert sends two players' names to the coach's own paired watch if the coach uses the watch app (see "Watch app"). It is never sent to us or anyone else.

## Deleting your data

You can delete players, games, or all data at any time in **Settings → Delete data**. Uninstalling the app removes everything it stored on the device (other than files you exported or backups you made).

## Changes

If this policy changes, the new version will be posted at this address with a new effective date.

## Contact

Questions about this policy: lonrad.apps@gmail.com
