# TEST-REPORT

Filled in from what actually ran. Anything that could not be run is listed as not run, with the reason.

Everything below ran on commit `4bd9eb5` on branch `enhancements/all-features`.

- Checks run #3: https://github.com/a7med7ussein1985-png/a7-sports-app/actions/runs/48423564342 - success.
- Build APK run #22: https://github.com/a7med7ussein1985-png/a7-sports-app/actions/runs/48423564376 - success.

## Unit tests

19 tests, 19 passed, 0 failed, 0 skipped.

| Test class | Tests | Covers |
|---|---|---|
| `SearchTest` | 6 | Team names in both languages, competition and venue names, cached scorers, empty query, no duplicate hits |
| `StateTest` | 6 | Loading, empty and error mapping, and favourites order plus storage round trip |
| `PureTest` | 5 | Version compare, CSV quoting, standings CSV, news topic, team mention |
| `ParseTest` | 2 | Feed and fixture parsing |

One of those, `PureTest.newsCategoryFindsTopics`, was already failing before this branch. It had never run in CI, because the old workflow only assembled the app. The cause was real: `newsCategory()` matched "signs" and "signing" but not "sign", so "Club sign new striker" came back with no topic. Fixed in `Pure.kt`; the test passes now.

## Builds

| Build | Result | Size | SHA-256 |
|---|---|---|---|
| Debug APK | success | 17,827,935 bytes | `280a14ae7fafa011fb94b4960042e7bd6311e19dc243655aa94019fcb91e135a` |
| Release APK (unsigned) | success | reported in run #3 summary | see the "SHA-256" section of run #3 |

The release build also runs Gradle's release lint pass, which reported nothing fatal. The release APK is unsigned on purpose: no signing key is kept in the repository, so it cannot be installed until it is signed.

An installable debug build of this branch is committed by CI at
https://github.com/a7med7ussein1985-png/a7-sports-app/raw/enhancements/all-features/out/A7-SPORTS.apk
The size and SHA-256 above belong to commit `4bd9eb5`; every push rebuilds this file, so its hash changes with each build. It is debug-signed, so the phone has to remove the current app before installing it, and favourites have to be saved from Settings, Backup, Save first and restored afterwards.

## Not run, and why

- Screenshots of each screen in both themes and both languages: there is no emulator or phone in this environment, and no display to render Compose into. Not run.
- TalkBack pass on a screen: same reason. What was checked instead is below.
- Installing on a phone: no device here. The owner installs it himself.
- Layout check at 200 percent text size: the app applies the member's text scale on top of the system scale and its screens scroll instead of clipping, but that is a reading of the code, not a measurement on a screen.

## Accessibility work that was done without a device

- Contrast was computed from the exact colour values in `Theme.kt`, not judged by eye. The table is in CHANGES.md. The lowest pair in the app is now the light-mode gold accent at 4.69:1; the light-mode green was moved from `#00985F` (3.71:1) to `#007A4C` (5.40:1) to clear the 4.5:1 rule.
- Touch targets: the favourite star was 32 dp and is now 48 dp. Every other tappable control is a Material button, chip, card row or icon button at its default size, which is at least 48 dp.
- Icons that carry an action get a description from `strings.xml` in both languages; icons that only repeat a visible label next to them stay silent so a screen reader does not read everything twice.
- Status is never colour alone: a live match says "Live", a finished match says "FT", a postponed match says so, and a scored prediction carries a tick or a cross with a spoken "right" or "wrong".
- The score bump and the pulsing live dot stop when the phone's animations are switched off.
- Known exception to "no text in Kotlin": the brand marks "A7", "SPORTS" and "A7MED7USSEIN", the "#" column header and data values that come from the feeds are written in code. Everything a member reads as a sentence comes from `strings.xml` in both languages.
