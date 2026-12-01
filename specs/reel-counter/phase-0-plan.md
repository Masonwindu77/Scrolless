# Probing an app's swipe signal

How to find out whether an app sends something that changes exactly once per reel swipe. Used for Phase 0, and again for any app not yet counted. Background and results: [plan.md](plan.md).

The logger was removed from the app after Phase 0. Restore it first (below). In debug builds, `ReelProbeLogger.kt` logs each `TYPE_VIEW_SCROLLED` event from a monitored app with tag `ReelProbe`: class, view ID, source height, `fromIndex`, `toIndex`, `itemCount`, scroll values and session state. It never logs on-screen text.

These steps need a person with the phone.

## Restore the logger

On a throwaway branch, bring the file back from the commit before it was deleted:

```sh
f=app/src/main/java/com/scrolless/app/accessibility/ReelProbeLogger.kt
git checkout "$(git log -1 --format=%h --diff-filter=D -- $f)^" -- $f
```

Then add this as the first line inside the `TYPE_VIEW_SCROLLED` branch of `ScrollessBlockAccessibilityService.onAccessibilityEvent`:

```kotlin
if (BuildConfig.DEBUG) ReelProbeLogger.log(event, contentSession)
```

Don't merge either change back.

## Set up

1. `./gradlew :app:installOssDebug` with the phone connected (USB debugging on).
2. Turn on **Scrolless (debug)** in Android's accessibility settings. It's a separate app from the release one.
3. Pause the release Scrolless and any other blocker, so nothing interrupts the run.
4. In the debug app, choose a mode that never blocks.

## Record one app

```sh
adb logcat -c
adb logcat -s ReelProbe:D > probe-<app>.txt
```

Wait about 3 s between actions so each one is a separate group in the log:

1. Open the reels feed.
2. Swipe forward 10 times.
3. Do 2 fast flings back to back (the 250 ms `notificationTimeout` keeps only the latest event in each window).
4. Swipe back once, then forward once.
5. Do a half swipe that snaps back (must not count).
6. Open comments, scroll them, close them (noise).
7. Leave reels for the main feed and scroll it (noise outside a session).

Press Ctrl+C and write down the order of actions.

## Read the log

Answer for the app:

- Which class and view ID send the pager's scroll events?
- Does `fromIndex` go up by exactly 1 per swipe, and down on a swipe back?
- What does a half swipe send?
- Do fast flings give two events or one?
- What else scrolls, and how can it be told apart?

If there is no usable signal, record "none". Don't build a workaround without asking the owner.

## Save the result

- `probe-*.txt` captures and any notes with measurements stay on the owner's computer. They are gitignored. Never commit or paste them into an issue or PR.
- In [plan.md](plan.md), update only the signal table: the app and the field and view that work, or "none". No phone model, app versions or run data.
