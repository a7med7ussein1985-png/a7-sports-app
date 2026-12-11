## One spacing scale, one heading style (item 6)

- Every gap on the screens now comes from the spacing tokens in `Theme.kt` instead of one-off numbers. Padding, list spacing and spacer sizes read `Space.xs` through `Space.xxl`, and a few named steps (`card`, `section`, `list`, `rowGap`, `screen`) say what each gap is for, so a change to the rhythm lands on every screen at once.
- Section headings got a single definition: a small accent bar, the title taken from the type scale instead of a fixed 16 sp, and the same air above every heading. Pages read as groups now instead of one long column.
- Off-scale gaps (6, 10 and 14 dp) were folded into the nearest step so nothing drifts.

## One search, wherever you start it (item 7)

- The home screen now has the same search box as the matches screen. Typing a team, a player or a competition there and pressing search opens the matches screen with that query already filled in and the local results shown, so a search does not depend on which tab the member happened to be on.
- Search is still entirely local: it reads the fixtures and scorer tables already on the phone, and makes no network call.

## The widget carries two matches (item 42)

- The home-screen widget is now a 4x2 block with two matches instead of one: the next match of a followed team first, then the next match after it, each with both club names, the score when there is one, and the competition with the kick-off time. When only one match is known the second line hides itself instead of showing a blank row.
- Items 3 and 43 were already true: a news card opens in the in-app reader, and a goal alert already names the scorer and the minute when the Arabic event feed has them.

## One scope control across the three screens (item 2)

- Home now has the same three-way control the matches screen already had: everything, global leagues, or the local ones. It filters by which football, not by language, using the same `isLocalComp` rule, so a screen cannot disagree with another about what counts as local. News already had the equivalent control from the feed's own local flag.
- Item 32 was already true for the half that is ours to control: the image loader caps memory at 10% and the disk cache at 48 MB, and images fade in instead of popping. WebP is decided by the source server, not by the app, so that part is not something the app can promise.

## A prediction hint from the last five results (item 27)

- The match sheet now shows one line above the prediction chips: "From the last five results: Al Ahly. An estimate, not a guarantee." It is worked out on the phone from matches already stored, by a small pure rule that compares the two teams' last five results, and it only appears before kickoff.
- Item 26 is partly built and stays that way honestly: the reminder lead time is already adjustable in Settings (10, 15, 30 or 60 minutes), but the suggested lead based on the stadium distance is not built, because the app does not hold reliable venue coordinates to measure it.

## A follow button you can see and hit (item 28)

- The match sheet now has one full-width button per team: "Follow Al Ahly" or "Following Al Ahly", at least 48dp tall with the team name on it, instead of only the small star on the card. The star stays on the card for a quick tap.
- Item 11 was already true: the matches list is grouped by competition with a pinned header that stays while the group scrolls, and the groups are ordered by importance. Nothing was changed for it.

## Contrast checked by arithmetic, and the same story kept once (items 39 and 23)

- Item 39: `contrastRatio` in Pure.kt computes the WCAG ratio between two colours, and a JVM test measures every accent against the surface it is drawn on, in both themes, plus the body text. The gold accent in the light theme measured 4.21:1 on the light background, under the 4.5 body-text bar, so it is now #8A6000 at 5.03:1. The test would have caught it; now it does.
- Item 23: the news list now runs through `dedupeNews`, which normalises the headline and keeps the first copy when two feeds carry the same story. The helper existed but nothing called it, so a duplicate could still reach the list.

## A fresh stamp on the home list, and a day with nothing on (items 35 and 29)

- Item 35: the home screen says when the list was last refreshed ("Updated 21:04"), so nobody has to guess whether what they are reading is current. The stamp only appears after a real network answer, never for the cached copy.
- Item 29: a day with no matches used to be a blank stretch. It now says so in one line, explains that the next day's matches arrive as soon as the feeds have them, and offers a button that goes to the matches screen.
- Items 4 and 19 were already true: the news card shows the headline, the date and the three buttons, and no source name or filler text. Nothing to change, so nothing was invented to tick the box.

## The home card tested on the JVM (item 46)

- Robolectric (free, Apache 2.0) now runs the real match card on the JVM with the app's own strings and colours: no device, no emulator, no network.
- Three tests: the card is one sentence for a screen reader, it shows both club names, and tapping it opens the match. The build workflow runs the unit tests before it publishes, so a broken card cannot reach the download link.

## One reader for every page the app opens (item 17)

- The in-app reader is now hosted above the whole app, not only inside the news tab, so the Kora Plus links on a match page and on the 365scores match sheet open there too instead of throwing the member out to a browser.
- JavaScript stays off in the reader, so a page cannot run scripts on the phone, and the top bar keeps the one way out to the browser for a page that refuses to render. Video links still open in the browser, because a video player is not a reader.

## Share a table as a picture (item 16)

- Next to the CSV share there is now "Share as image". It draws the table onto a picture with the app's own colours, the table name, the date and the club names, then hands it to the share sheet, so it can go straight into a group chat where a CSV would be useless.
- Plain Android drawing, no library and no network. The picture is written to the app cache and handed out through a FileProvider link, so nothing else on the phone can read the folder.

## A team page that works offline (item 15)

- Tapping a team name in a table opens that team's page. It is built only from matches already on the phone: no network call, so it opens instantly and works with no connection.
- The page shows the next matches and the previous ones with date, score or kick-off, both team names and the competition. When the phone has not seen that team's matches yet, each list says so in one line instead of showing an empty screen.

## Data saver, reduced motion, and a guard on the published file

- Item 36: with data saver on, the background worker keeps the one matches call the alerts are built from and drops the event-feed and news fetches. Alerts keep working; the extra detail waits until the app is open.
- Item 41: reduced motion now covers the intro animation, the live pulse on the home card and the live bar, not just the score bump. The intro still shows, it just does not move.
- Item 49: `tools/check-apk-no-key.sh` reads the built APK, not the source, and fails the build if a 32-hex string turns up that is not one of the two constants Android itself puts in every app. It runs as a step before the APK is uploaded or committed. A false alarm blocks publishing on purpose; the fix is to add the constant to the allowlist in the script.
- Item 37 (a match card read as one sentence by TalkBack) is the same work as item 40 and is covered by it.

## Items 40 and 47, and the free tier covered honestly

- Item 40: a match card now carries one spoken sentence for a screen reader (teams, score or kick-off time, competition, live or finished) instead of six separate pieces read one after another.
- Item 47: a goal alert names the scorer and the minute when the Arabic event feed has them, and stays as it was when it does not.
- The football-data free tier is a fixed set of twelve competitions. The app asks it only for eight of them (PL, PD, SA, BL1, FL1, CL, DED, PPL); the Brazilian league (BSA) and the English Championship (ELC), two more of the twelve, are now in the tables screen as well, so nothing it shows can reach a paid tier.
- Every other competition keeps its own source on the same screens: the Egyptian league (tables and fixtures) and the Egyptian professionals league come from the Arabic feed, and the Saudi, UAE, Qatari, Moroccan, Tunisian and Algerian leagues from TheSportsDB. The Europa League and the Conference League have no free source at all, so they are not listed rather than shown empty.

## A proxy Worker for the data key (item 50)

- `worker/` holds a Cloudflare Worker that keeps the football-data.org key on the server: it answers only GET on the five read-only paths the app uses, caches for 60 seconds, logs nothing and never returns the key. The key is a Worker secret, never a file in this repo.
- The app has one switch: `Config.workerBase`. While it is blank the app behaves exactly as before (direct calls, its own key if the member set one). Once the Worker is deployed the base is filled in and the app sends no key at all; `Fd.hasKey` then reports true so every screen stops asking for a key.
- Not deployed yet: waiting on the account token from the vault. Nothing in the current APK depends on the Worker.

## Egyptian league table and scorers, from the Arabic feed

- The tables screen now opens on الدوري المصري (feed competition 552) and دوري المحترفين المصري (6994), with the table and the scorers list from the same 365scores feed. football-data.org carries no Egyptian competition at all, so these two were absent before. Checked live: 20 rows for 552 with Arabic club names, played, won, drawn, lost, goal difference and points, and a ranked scorers table.
- The scorers list shows the player and his goals; the feed does not give the club on that row, so the club line stays empty rather than guessed.
- Arabic club names extended with the clubs that appear in the Arabic feed and were missing from the map (بلدية المحلة, أسوان, الترسانة, ميجا سبورت, بروكسي, ديروط, أبو قير للأسمدة and others). One map, not a second one.

## Head-to-head, recent form and per-match TV: tested, nothing to ship

- Head-to-head and recent form: the game record flags both, but the data is not in the game response, the meetings endpoint answers 404, and a competitors query returns an empty summary with no matches. Nothing real came back, so nothing was built.
- Per-match TV networks: the game record has no such field on the Egyptian fixture, and none of the 100 matches in today's feed has it set. Empty, so the rights map stays the only broadcaster route and nothing changed.

## Match events, scorers and today's fixtures (365scores, Arabic)

- A second match source, read from 365scores' public JSON feed in Arabic. It is called only for the feed itself: no page is parsed, no login, no paywall, nothing embedded. Verified live against real fixtures before any code was written: Smouha vs Zamalek on 14 December, plus 15 named events on a finished Egyptian league match (goals, cards and substitutions with player names and minutes).
- Cached 60 seconds while a match is in play and 10 minutes otherwise. When the feed fails, the screen says «الأحداث مش متاحة دلوقتي» instead of showing an empty list.
- The score card names the last scorer and the minute. The match sheet lists the whole timeline, and a "مباشر الآن" section on Home shows what is being played. A fixtures screen under More lists today's matches grouped by competition, which also covers the Egyptian league football-data.org does not carry at all.
- Three hand-kept maps, one JSON file each in `assets`: `match_teams.json` (their Arabic club name to our name), `event_types.json` (their type id to the Arabic label, so their "Substitution" reads تبديل), and `koraplus.json` (the Kora Plus numbers).
- Kora Plus is linked, never embedded, and never read as data: their match pages serve stale scores, so they are a link only. Shapes verified live with redirects followed, and every link the app ships was checked to return 200: a competition is `koraplus.com/championships/matches/<n>/x` (215 Egyptian league, 216 Egyptian professionals, 221 UCL, 208 CAF Champions League, 209 Confederation, 239 Saudi), a club is `koraplus.com/team/<n>/x` for the eight clubs we have numbers for, and anything unmapped falls back to `koraplus.com/matches`. The trailing `x` is decoration: their server redirects to the canonical address.
- Not built, on purpose: per-match Kora Plus deep links (their match pages would have to be read), lineups and statistics (the feed returns them empty), and anything that embeds their player.

## Cache trimming and a remembered tab

- The cache folder is trimmed on launch: anything older than 7 days is deleted. Before this the folder only grew, so a phone that had used the app for months kept every stale response. The decision is a pure function (`isStale`) with a unit test, so the trim cannot delete a fresh entry by accident.
- The app reopens on the tab the member was on last time. An unknown or out-of-range saved value falls back to Home (`startTab`, unit tested).

## Broadcaster provider: tested, not wired

An unofficial per-match broadcaster source was tested against real Egyptian Premier League fixtures before any code was written. TheSportsDB, the one free source the app already calls, returned the fixture (Smouha vs Zamalek, 14 December) with an empty `strVideo` field and no channel field at all. No free source tested returns a per-match channel, and the TV-listing sites forbid scraping in their terms. So nothing was wired: the curated rights map in `assets/broadcasters.json` stays the only broadcaster route, and it keeps saying "usually carried by" rather than claiming a per-match confirmation.

# CHANGES

Branch `enhancements/all-features`, started from `main` at commit `dec514b`.
Nothing on `main` is touched by this branch, so the APK link already in use keeps working.

## Part A status

| # | Item | Status | What it is now |
|---|------|--------|----------------|
| 1 | Live scores and fixtures by day | PARTLY | Fixtures, schedules and scores come from football-data.org for the competitions its free tier covers, and Arab and African fixtures from TheSportsDB's free tier. The free tier's scores are delayed and true live scores are a paid plan there, so the app's "Live" label follows the feed's in-play status and can lag the match. Neither free tier carries per-match event detail. |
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
3. **CI keeps committing the APK, and CI builds it keyless.** Reason: the raw download link the owner already uses depends on it, and he asked for it to keep working. The build that produces that file no longer receives any credential, so what the link serves carries no key. Details under decision 6.
4. **Free data sources.** football-data.org free tier for fixtures, schedules, delayed scores, tables and scorers where it covers them (their pricing page lists live scores as a paid plan, and their docs put lineups, substitutions and cards behind paid headers); TheSportsDB free tier for Arab and African fixtures and tables. Neither free tier allows lineups, match event timelines, player statistics or transfer data at this scale, so those four are built as interfaces with a stub that says "no data yet" and never shows invented data. No paid source is used anywhere.
5. **News feeds stay as they are.** Headline, source and link only. The terms of the newspaper feeds are written in LICENCES.md; trimming that list is a one-line change if the owner wants it.
6. **No credential in anything published.** The CI build gets no football-data key at all: the `FOOTBALL_DATA_KEY` secret is no longer passed to Gradle in either workflow, so `BuildConfig.FD_KEY` is empty in every APK CI produces, including the one the public link serves. A key can still be used in two ways that stay off the public link: a local build passing `-PFOOTBALL_DATA_KEY=...`, or the member pasting their own free key in Settings, where it is stored on the phone only. With no key the app makes no football-data request and shows what is already cached instead of failing or inventing anything.

The tradeoff: the public APK shows fixtures, tables and scorers only after a key is entered on the phone. That is the price of not shipping a credential to anyone who downloads the file. The alternative considered and rejected was leaving the secret in the CI build and trusting a rotation; rotating and rebuilding the same way would have published the new key in the next public APK, which is the same problem again.

## Open item for the owner: the football-data.org API key

The key is not rotated, not deleted and not touched by me. It is already public: earlier builds compiled it into APKs that are committed in this repository, so it should be treated as exposed, and it stays in the git history of both `main` and this branch because rewriting history was ruled out.

What he has to do, in this order:

1. Revoke the old key at football-data.org if it is still active. Rotation alone is not enough, and a new key put into the CI secret would be published again the same way.
2. Live data that used that key may stop working until a new route is in place. On this branch the route is the member's own key typed in Settings, stored on the phone only. A server-side route that holds a key out of the app is a separate decision for him.
3. If he wants his own local build to have a key baked in, he can pass `-PFOOTBALL_DATA_KEY=...` on his machine; nothing in the repository or in CI does that.

## Changes in this branch, with the file each one touches

1. `StateViews.kt` (new) - loading, empty and error views, an offline strip, `isOnline()`, `reducedMotion()`.
2. `Search.kt` (new) - `localSearch()` over loaded fixtures and cached scorers.
3. `Pure.kt` - `UiState`/`uiState()`, `favOrder()`, `favSerialize()`, `favParse()`.
4. `Data.kt` - `Api.cachedPlayers()`.
5. `Reminders.kt` - `Favs` uses the tested helpers.
6. `Screens.kt` - search results grouped into Teams, Players and Matches; empty and error states; accessibility labels; 48 dp touch targets; the score animation and the live dot stop when the phone's animations are switched off; the prediction result icon now says right or wrong in words for a screen reader.
7. `Theme.kt` (new) - colours, type and spacing defined once (Part C), plus `Space`, `MinTouch` and `A7Type`. The light-mode green moved from `#00985F` to `#007A4C` so white text on it and green text on white both clear 4.5:1 (was 3.71:1).
8. `Sources.kt` (new) - interfaces and honest stubs for the NEEDS SOURCE items.
9. `values/strings.xml` and `values-ar/strings.xml` - every new string in both languages.
10. `AndroidManifest.xml` - `ACCESS_NETWORK_STATE`, backup off.
11. `res/xml/data_extraction_rules.xml` (new) - no cloud backup, no device transfer.
12. `app/build.gradle.kts` - `isDebuggable = false` in release.
13. `SearchTest.kt`, `StateTest.kt` (new) - unit tests.
14. `.github/workflows/checks.yml` (new) - unit tests plus debug and unsigned release builds on `enhancements/**` only.
15. `Alerts.kt` - the 15-minute check now waits for a connection instead of running on a dead network, and the news feeds are read at most every 90 minutes rather than every quarter of an hour.
16. `Tour.kt` - the third tour page is the privacy page, and Skip is on every page.
17. `Pure.kt` - `newsCategory()` matched "signs" and "signing" but not "sign", so a headline like "Club sign new striker" was filed under no topic. Fixed. The existing unit test for it had never run in CI and was failing; it passes now.
18. `MainActivity.kt` - the image loader caps its memory cache at 10 percent and its disk cache at 48 MB, so crests and thumbnails cannot fill an old phone.
19. `CHANGES.md`, `LICENCES.md`, `PRIVACY.md`, `INSTALL.md`, `TEST-REPORT.md`.

## Accessibility and contrast, as measured

Contrast ratios were computed from the exact colour values in `Theme.kt`, not eyeballed.

| Pair | Ratio | Target |
|---|---|---|
| Dark: text on background | 17.46:1 | 4.5:1 |
| Dark: text on cards | 15.52:1 | 4.5:1 |
| Dark: secondary text on cards | 9.79:1 | 4.5:1 |
| Dark: green accent on background | 13.77:1 | 4.5:1 |
| Dark: black text on the green accent | 14.61:1 | 4.5:1 |
| Light: text on background | 16.82:1 | 4.5:1 |
| Light: green accent on white | 5.40:1 | 4.5:1 |
| Light: gold accent on white | 4.69:1 | 4.5:1 |
| Light: blue accent on white | 5.75:1 | 4.5:1 |
| Light: red accent on white | 5.62:1 | 4.5:1 |
| Light: violet accent on white | 8.02:1 | 4.5:1 |

Touch targets: the favourite star was 32 dp and is now 48 dp. Every other tappable control is a Material button, chip, card row or icon button at the default size, which is at least 48 dp.

Text scaling: the app already applies the member's own text scale on top of the system scale, and screens scroll rather than clip.

Status is never shown by colour alone: a live match says "Live" in words, a finished match says "FT", a postponed one says so, and a scored prediction carries a tick or a cross plus a spoken label.

## Not done, and why

- Screenshots and a TalkBack pass need a running emulator or a phone. Neither is available here, so TEST-REPORT.md says so instead of pretending.

## Feedback round 1 (Dec 10, after he tested the build)

1. **Competition order.** `competitionRank()` in `Pure.kt` puts the global leagues in the order a fan checks them (Premier League, La Liga, Serie A, Bundesliga, Ligue 1, then the European cups and the rest), then the local competitions, Egyptian league first. A local marker wins over a global one, so the CAF Champions League sits with the local group instead of the global cups. `orderedComps()` is used for the Matches league chips, and the grouped match list follows the same order.
2. **Global and local is scope, not language.** Matches carries عالمي / محلي chips that filter by competition scope through `isLocalComp()`. News already split by `Feed.local`. The language setting stays the only thing that changes language; English headlines do not appear because something is "global".
3. **News opens inside the app.** `Reader.kt` opens the article's own page in a WebView with JavaScript off, a back arrow and an optional "open in browser" for the rare page that refuses. The browser handoff dialog is gone. The article is shown as the site's own page, never stripped and republished.
4. **No source names or filler.** The news card shows the date only, and the source chip row is gone, so no attribution or "powered by" text is left in the interface. The feed list stays in the code and in LICENCES.md where it belongs.
5. **Tests.** Three new unit tests for the ordering: global order, the Egyptian league in the local group, and `orderedComps()` output.

Also corrected in this round: the docs used to say the free tier gives live scores. football-data.org's own pricing page lists live scores as a paid plan and their free tier as delayed scores, so the wording now says delayed, and the interface keeps the feed's in-play label rather than promising real time.

Still open from this round: more than one licensed source for news and fixtures beyond the feeds already listed (being researched, each one needs its terms checked and written into LICENCES.md), the visual pass on hierarchy and score presentation, and the "smarter" defaults.

## Channels: what the map can and cannot say

The map is a rights map, not a fixture listing. It records which broadcaster normally holds a competition in a country, and that is all it can support. So:

- The match sheet says "usually carried by these broadcasters in this country", followed by "this is a rights map, not a listing for this match".
- The "checked" badge is reserved for a fixture-specific listing for that country. No such entry exists yet, so nothing on the sheet claims a per-match confirmation.
- An entry may only be shown as confirmed when it carries a fixture id, which `Broadcast.lookup` now requires before it sets the verified flag.
- The MBC 2 free-to-air row for the CAF Champions League was removed. It was a broad competition-level claim, and CAF's own where-to-watch notice for the AFCON 2027 qualifiers names beIN in MENA, Egypt included, without MBC 2. A rights row is not evidence of free access.
