# Profiling notes

How to check the app for slow screens, jank and memory use. Everything here uses tools that come with Android Studio, so nothing is added to the app.

## Before you start

- Use a release-like build on a real phone, not the emulator, because the emulator hides real slowdowns.
- Turn on developer options and set "Profile HWUI rendering" to "On screen as bars" to see dropped frames.
- Close other apps and keep the phone on the same network for every run.

## Screens to check

1. Home: the first load with the trivia card, the live list and the "my matches" list.
2. Matches: scroll a full day with many leagues. The countdown refreshes every 30 seconds, so watch for dropped frames there.
3. News: scroll with images on, then with the hide-images setting on, and compare.
4. Favourites: reorder several teams and check that the list does not jump.

## Steps

1. Open Android Studio, then View, Tool Windows, Profiler. Pick the phone and the app.
2. CPU: record 30 seconds while scrolling Matches. Look for long calls in the app's own code (names starting with com.a7.sports).
3. Memory: record while opening and leaving News ten times. If the memory line keeps climbing and never drops after a garbage collection, note the screen.
4. Network: open News and Matches once with data on, then once with data-saver on. Compare the number of requests and the bytes received.
5. Layout: in the Layout Inspector, check the match card and news card depth on a long list.

## What to write down

- Phone model and Android version.
- Screen and action.
- Dropped frames or the longest call, with the approximate time in milliseconds.
- Whether data-saver or hide-images changed the result.

## Known things to watch

- Score change animation runs only when a score changes.
- The countdown on Matches recomposes the list every 30 seconds. If scrolling stutters, the countdown is the first suspect.
- Images are loaded with a shared image loader; check that the memory cache is not growing without limit on long news scrolls.
