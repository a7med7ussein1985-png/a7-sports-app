# PRIVACY

## What stays on the phone

- Favourites, their order, mute flags and the date each team was added.
- Settings: language, theme, accent colour, text size, region, time zone, notification choices, data saver, hidden leagues, the optional news feed address, the optional TheSportsDB key.
- Predictions, private match notes, liked and saved headlines, reminder flags.
- A cache of the last responses (fixtures, tables, scorers, news, crest images) so screens open instantly and work offline.
- A crash log written only when the app crashes, capped at 60,000 characters, shared only when the member taps share.

Android backup is off, so none of the above is copied to a cloud backup or to another device by the system. Nothing above leaves the phone unless the member exports a settings file themselves.

## What is sent, and to whom

| Destination | What is sent | Why |
|-------------|--------------|-----|
| api.football-data.org | The API key and the date range or competition being asked for | Fixtures, results, tables, scorers |
| www.thesportsdb.com | The league id or round being asked for | Arab and African fixtures and tables |
| News feed servers | A normal request for that feed's RSS file | Headlines |
| api.github.com | Nothing about the member | The update check reads the latest release tag |
| Crest servers | A normal image request | Team and league badges |

No account, no sign-in, no advertising identifier, no analytics and no third-party crash or tracking SDK. No code in the app uploads the member's data.

## Location

Coarse location is asked for once and used only to pick the nearest supported region and its time zone. The calculation happens on the phone; the coordinates are never sent anywhere. The member can refuse it and choose a region by hand.

## Text to speech

Read aloud uses the phone's own text-to-speech engine. Whether that engine works offline depends on the phone and the engine installed; the app itself sends nothing.

## Deleting it

Clearing the app's storage in Android settings removes every file above. An exported settings file lives wherever the member saved it.
