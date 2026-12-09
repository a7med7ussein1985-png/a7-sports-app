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

## Rolling back

Install the previous APK the same way, after uninstalling.
