# INSTALL

## Which file

`A7-SPORTS.apk`, a debug build signed with the build machine's debug key.

## First install

1. Open the download link on the phone.
2. Android asks whether to allow installing from this source; allow it for the browser used.
3. Open the downloaded file and tap Install.
4. If Play Protect warns about an unknown app, choose Install anyway. The app is not on Play.

## Updating over an older copy

The build machine makes a new debug signing key on every run, so a new APK is signed differently from the copy already installed. Android then refuses with "App not installed".

Fix: uninstall the old A7 SPORTS first, then install the new file. Uninstalling loses settings and favourites, so export them first (Settings, Backup, Save) and restore after installing.

## What the app needs

- Android 8.0 (API 26) or newer.
- Internet for fixtures, tables and news. What is already loaded keeps working offline.
- Notification permission for alerts. Alerts are a background check about every 15 minutes, not instant.
- Coarse location is optional and only picks the region and time zone.
- A football-data.org key, for live scores, tables and top scorers. See the next section.

## Live scores need your own free key

The APK on the download link carries no key, on purpose: it is a public file, so a key inside it would be public too. Until a key is entered, those screens say there is no data yet instead of showing something wrong.

1. Sign up at football-data.org and copy the free key from your account page.
2. In the app: More, Settings, Data source, the field labelled "football-data.org key (optional)".
3. Paste the key. It is stored on this phone only and is never written to the repository or the APK.

The Arab and African fixtures from TheSportsDB do not need this key.

## Rolling back

Install the previous APK the same way, after uninstalling.
