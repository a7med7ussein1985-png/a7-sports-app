# A7 SPORTS (Android, Kotlin + Jetpack Compose)

Football-only: matches (Yesterday/Today/Tomorrow), live scores, club/national/league logos (from the data API),
news (RSS), channels per competition, reminder notification 30 min before kick-off, English + Arabic (RTL), light + dark (follows system).

## Run
1. Open this folder in Android Studio (Koala or newer). Let it sync (it creates the Gradle wrapper).
2. Get a free key at football-data.org, put it in `gradle.properties` as FOOTBALL_DATA_KEY.
3. Run on a device/emulator, or Build > Build APK(s).

## Know before release
- Free football-data.org covers major European leagues, Champions League, World Cup, etc. Arab leagues need a paid/other API (e.g. API-Football); swap `Api.matches`.
- Broadcast channels, satellites and frequencies are NOT in any free API. Edit `app/src/main/assets/channels.json` by hand from official sources.
- News feeds in `Config` (both set to BBC Sport English). Add an Arabic feed you are allowed to use.
- Logo is an original slanted wordmark, deliberately not a copy of EA SPORTS (trademark). Replace with final art if wanted.
- Club/league logos are the property of their owners; check the API's terms before publishing to Play Store.
- Not compiled in the environment that wrote it (no Android SDK); first sync may need small fixes.
