# CHANGES

Branch `enhancements/all-features`, started from `main` at commit `dec514b`.
Nothing on `main` is touched by this branch, so the APK link already in use keeps working.

## Part A status

| # | Item | Status | What it is now |
|---|------|--------|----------------|
| 1 | Live scores and fixtures by day | PARTLY | Fixtures and live scores come from football-data.org for the competitions its free tier covers, and Arab and African fixtures from TheSportsDB's free tier. Neither free tier carries per-match event detail. |
| 2 | Standings tables | PARTLY | Tables and top scorers work for the configured competitions. Full coverage of every Arab and African league is limited by what the free tiers return. |
| 3 | Goal and match alerts, reminders | PARTLY | A WorkManager check about every 15 minutes plus exact-time reminders, both on the phone. No server push and no paid service. |
| 4 | Offline, empty and error states on every screen | BUILT | `StateViews.kt` gives one loading view, one empty view and one error view with retry, used on Home, Matches, Tables, News, Predictions, Favourites and Saved. The error view says plainly when the phone is offline. No screen can be blank. |
| 5 | Favourites for teams and leagues | IMPROVED | Persistence moved behind tested helpers (`favOrder`, `favSerialize`, `favParse`). Order, mute and add-date behaviour unchanged. |
| 6 | News feed and saved news | PARTLY | Headline, source name and link only, never article text. Feed terms are in LICENCES.md. |
| 7 | Next-match widget | IMPROVED | Empty and offline wording added. |
| 8 | Team and player profiles and stats | NEEDS SOURCE | Team sheet shows recent form and next matches from loaded fixtures. Player statistics have no free source that allows this use, so the section shows an honest "no data yet" note. |
| 9 | Lineups and match event timeline | NEEDS SOURCE | Data layer and screen section in place behind an interface, showing "no data yet". No free source qualifies. |
| 10 | Local search for teams, players and matches | BUILT | `Search.kt` plus the search box on Matches: fixtures already loaded, both team names in both languages, competition names, venues, and players from scorer tables already cached. No network calls at all. |
| 11 | Highlight videos | NEEDS SOURCE | Link-out to a YouTube search for the fixture. Nothing embedded. |
| 12 | Transfers news | NEEDS SOURCE | Data layer in place behind an interface, showing "no data yet". No free source qualifies. |
| 13 | Shot charts and heatmaps | NOT PLANNED | No code, no screen, no link. |
| 14 | Live video or TV streaming | NOT PLANNED | No code. The app holds no broadcast rights. |
| 15 | Predictions marketplace with purchases | NOT PLANNED | The existing free predictions game stays as it is. |
| 16 | Betting odds and betting pages | NOT PLANNED | No code, no link. |
| 17 | Sign-in and accounts | DEFERRED | The app works with no account. |
| 18 | Ads and consent management | NOT PLANNED | No advertising or analytics SDK. |
| 19 | Themes, language, RTL and LTR | IMPROVED | Light, dark and system themes, Arabic and English, RTL supported, contrast and touch targets raised to the Part B numbers. |
| 20 | Onboarding and intro screens | IMPROVED | Tour is skippable and now states the privacy position in one screen. |
| 21 | Backup of favourites | DONE | Manual export and restore in Settings. Android auto backup is off by decision below. |
| 22 | Wear OS companion | DEFERRED | Needs its own module. |
| 23 | Crash reporting | KEPT | The app's own crash log on the phone, shared only when the member taps share. No third party SDK. |
| 24 | Trivia and text-to-speech | KEPT | Unchanged. Smoke tested only. |

## Decisions taken on this branch

The owner delegated these. Each one is written down with its reason.

1. **Debuggable in release builds: off.** Set explicitly with `isDebuggable = false` in the release build type so no later change can switch it on by accident. Reason: a debuggable release exposes the process to any app on the phone.
2. **Android backup: off.** `android:allowBackup="false"` plus extraction rules that exclude cloud backup and device transfer. Reason: everything the app keeps is local and personal, and the spec asks for no personal data leaving the phone by default. What it means for favourites: they stay on this phone only, so a new phone starts empty unless the member uses Settings, Backup, Save and then Restore on the new phone.
3. **CI keeps committing the APK.** Reason: the raw download link the owner already uses depends on it, and he asked for it to keep working. The cost is recorded under the open item below, because that APK carries the API key.
4. **Free data sources.** football-data.org free tier for fixtures, live scores, tables and scorers where it covers them; TheSportsDB free tier for Arab and African fixtures and tables. Neither free tier allows lineups, match event timelines, player statistics or transfer data at this scale, so those four are built as interfaces with a stub that says "no data yet" and never shows invented data. No paid source is used anywhere.
5. **News feeds stay as they are.** Headline, source and link only. The terms of the newspaper feeds are written in LICENCES.md; trimming that list is a one-line change if the owner wants it.

## Open item for the owner: the football-data.org API key

Not rotated, not deleted, not touched. It is exposed in two places: the value is injected by CI into `BuildConfig.FD_KEY` and compiled into the APK, and that APK is committed at `out/A7-SPORTS.apk` in a public repository. Anyone who downloads the APK can read the key and spend the owner's quota.

What he has to do: sign in at football-data.org, create a new key, and replace the repository secret `FOOTBALL_DATA_KEY` with it. The old key should be treated as public from that moment. No code change is needed for this.

## Changes in this branch, with the file each one touches

1. `StateViews.kt` (new) - loading, empty and error views, an offline strip, `isOnline()`, `reducedMotion()`.
2. `Search.kt` (new) - `localSearch()` over loaded fixtures and cached scorers.
3. `Pure.kt` - `UiState`/`uiState()`, `favOrder()`, `favSerialize()`, `favParse()`.
4. `Data.kt` - `Api.cachedPlayers()`.
5. `Reminders.kt` - `Favs` uses the tested helpers.
6. `Screens.kt` - search results grouped into Teams, Players and Matches; empty and error states; accessibility labels; theme tokens.
7. `Theme.kt` (new) - colours, type and spacing defined once (Part C).
8. `Sources.kt` (new) - interfaces and honest stubs for the NEEDS SOURCE items.
9. `values/strings.xml` and `values-ar/strings.xml` - every new string in both languages.
10. `AndroidManifest.xml` - `ACCESS_NETWORK_STATE`, backup off.
11. `res/xml/data_extraction_rules.xml` (new) - no cloud backup, no device transfer.
12. `app/build.gradle.kts` - `isDebuggable = false` in release.
13. `SearchTest.kt`, `StateTest.kt` (new) - unit tests.
14. `.github/workflows/checks.yml` (new) - unit tests plus debug and unsigned release builds on `enhancements/**` only.
15. `CHANGES.md`, `LICENCES.md`, `PRIVACY.md`, `INSTALL.md`, `TEST-REPORT.md`.

## Not done, and why

- Screenshots and a TalkBack pass need a running emulator or a phone. Neither is available here, so TEST-REPORT.md says so instead of pretending.
