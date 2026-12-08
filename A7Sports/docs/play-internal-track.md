# Play Console internal testing track

This is a checklist for you to upload a build. The app code does not upload anything, and the upload needs your Google Play developer account.

## Before the upload

1. Make a signed release bundle (.aab) from the release build. Keep the signing key file and its passwords in your own password manager, never in the project folder or in messages.
2. Raise the version number in the app settings (version code must be higher than the last upload).
3. Read the new text in the About and Settings screens on a real phone, in both Arabic and English.

## Upload steps

1. Sign in to the Google Play Console with your developer account.
2. Open the app, then Testing, then Internal testing.
3. Create a new release, then upload the .aab file.
4. Add a short release note in English and Arabic (what changed, in plain words).
5. Check the list of testers, then press Review and roll out to the internal track.
6. Wait for the review to finish, then share the testers link only with people you trust.

## After the upload

- Install from the testers link on one phone and open the app once with a clean install.
- Check the privacy text is linked in the store listing, and that the data safety form matches what the About screen says.
