# LICENCES

Everything the app uses and the terms it is used under. No paid service is used anywhere.

## Libraries in the build

| Library | Version | Licence |
|---------|---------|---------|
| AndroidX / Jetpack Compose (ui, material3, activity, lifecycle, core) | compose-bom 2024.06.00, activity-compose 1.9.1 | Apache License 2.0 |
| Material Icons Extended | via the same BOM | Apache License 2.0 |
| Coil and Coil SVG | 2.6.0 | Apache License 2.0 |
| WorkManager (`work-runtime-ktx`) | 2.9.0 | Apache License 2.0 |
| kotlinx-coroutines-android | 1.8.1 | Apache License 2.0 |
| Android Gradle Plugin / Kotlin plugin (build only) | 8.5.2 / 1.9.24 | Apache License 2.0 |
| JUnit (test only) | 4.13.2 | Eclipse Public License 1.0 |
| org.json (test only) | 20240303 | JSON License |

No library was added by this change; this is what the app already ships with.

## Icons, fonts, artwork

- Icons: Material icons, Apache License 2.0.
- App icon, intro animation, intro sound and notification chime: made for this app. The sound files are original and ship in `res/raw`.
- No font file is bundled; the system font is used.

## Data sources

| Source | What it gives | Terms and why it qualifies |
|--------|---------------|----------------------------|
| football-data.org, free tier | Fixtures, live scores, results, tables, top scorers for its covered competitions | Free for non-commercial use with a registered key, rate limited to a handful of calls a minute. The app caches for 45 seconds to stay inside that. |
| TheSportsDB, free tier | Arab and African league fixtures and tables | Free tier, rate limited, attribution expected. The shared test key returns partial data; a personal key can be entered in Settings. |
| Crest images from `crests.football-data.org` and `r2.thesportsdb.com` | Team and league badges | Served by the two sources above under the same terms. |
| League and broadcaster logos in the Channels screen | Channel list | Approved by the owner for personal testing only, not for store publishing. |

## Sources that were checked and rejected for the NEEDS SOURCE items

| Item | Why no free source qualifies |
|------|------------------------------|
| Lineups | The free tiers of both sources return squads only for paid plans; anything else is scraped, which their terms forbid. |
| Match event timeline (goals, cards, substitutions) | Same reason. football-data.org returns a final score, not the events. |
| Player statistics | TheSportsDB's free tier has player lookups but rate limits them to a level where a profile screen would fail most of the time, and it does not carry season statistics. |
| Transfers | No free tier carries transfer data. |

These four are built as interfaces with a stub that shows "no data yet". Nothing is invented.

## News feeds

Only the headline, the source name and a link are shown; article text is never republished.

| Feed | Position |
|------|----------|
| BBC Sport, BBC Africa | Public RSS. The BBC's terms restrict reuse of its content outside the BBC. |
| Sky Sports, CBS Sports, FourFourTwo, talkSPORT, Mirror, Telegraph, Football Italia, Marca | Newspaper and broadcaster RSS. Intended for reading; redistribution of the text is not allowed, which is why only the headline and the link are shown. |
| اليوم السابع, Sky News Arabia, CNN Arabic | Arabic feeds under the same position. |
| A feed added in Settings | The member's own choice. |

Removing any of these is a one-line change in `FEEDS` in `Data.kt`.

## Music and video

No music or video is bundled. Highlight links open a YouTube search in the browser; nothing is embedded.

## How articles are shown

News headlines come from the publishers' own public RSS feeds: headline, link, date and the thumbnail the feed carries. Tapping a headline opens the publisher's own page inside the app's reader (a WebView with JavaScript off). The app does not copy, strip or republish article text, and the feed is only used to point at the publisher's page. If a publisher's terms do not allow even that, removing the feed is a one-line change in `FEEDS`.
