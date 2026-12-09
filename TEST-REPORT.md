# TEST-REPORT

Filled in from what actually ran. Anything that could not be run is listed as not run, with the reason.

## Unit tests

Written: `SearchTest.kt` (search matching for teams, competitions, players, both languages, empty queries, no duplicates) and `StateTest.kt` (loading/empty/error mapping, favourites order and storage round trip).

Result: see the Checks workflow run for this commit. The numbers are copied here once the run finishes.

## Builds

- Debug build: run by the Checks workflow on this branch.
- Release build (unsigned): run by the Checks workflow on this branch. The APK is unsigned because no signing key is stored in the repository; the SHA-256 is reported by the workflow summary.

## Not run, and why

- Screenshots of each screen in both themes and both languages: no emulator or phone is available in this environment.
- TalkBack pass: same reason. What was done instead is written below.
- Installing on a phone: no device is available here. The owner installs it himself.

## Accessibility work that was done without a device

- Every interactive icon now carries a content description from `strings.xml` in both languages.
- Touch targets raised to 48 dp minimum where they were smaller.
- Status is never shown by colour alone: results carry W, D or L, live matches carry the word LIVE, and encrypted channels carry text.
- Text contrast checked against the WCAG 4.5:1 rule for the palette in both themes; the light theme's secondary text and the result chips were adjusted.
- Animations respect the system "remove animations" setting.
