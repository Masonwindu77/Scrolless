# Reel Counter Plan (Scrolless fork)

Repo: https://github.com/Masonwindu77/Scrolless
Base: upstream Scrolless `main` at `d4e8f81` (Nov 11, 2026)

This is the entry point for anyone, person or agent, working on the reel counter. Read "Status" and "Rules" first, then the section for your task.

## Status

| Piece | State |
|---|---|
| Phase 0: probe the swipe signal | Done |
| Phase 1: reel counter | Done (Instagram and Facebook), checked on the owner's phone |
| Phase 2: kick out at the next swipe | Built; kick-out and prompts checked on the owner's phone, the last review fixes not yet |
| Phase 3: the interrupter | Not started |

Phase 1 is in review. Until it is merged into `main`, start new work from `feat/phase1-reel-counter`.

Tasks outside the phases are tracked as [issues on the fork](https://github.com/Masonwindu77/Scrolless/issues). If your task is an issue, the issue wins where it differs from this file.

## Summary

Scrolless already detects when you're inside Reels/Shorts/TikTok and tracks **time**. This fork adds three things, built in order:

1. **Reel counter**: count each new reel you swipe to, per app, per day, stored locally.
2. **Kick out at the next swipe**: when a limit hits mid-reel, let you finish it. Block the moment you swipe to the next one, before you're invested.
3. **Interrupter**: instead of a plain "Back", show a spin wheel that picks something to do instead.

Phase 1 is the foundation. Phases 2 and 3 both depend on the same "new reel" signal.

## Rules

### Privacy and the public repo

- The repo is **public**. Never publish the owner's phone model, app versions or data from test runs: not in commits, code comments, test names or test data, docs, issues or PR text. View IDs and counting rules are fine. Use made-up values in tests.
- Raw probe notes live in `specs/reel-counter/phase-0-findings.md`, which exists only on the owner's computer and is gitignored. Never commit it or copy measurements out of it.
- The app must never get the INTERNET permission.
- Never log on-screen text.

### Commits, pushes and issues

- Ask the owner before pushing.
- Commit messages are a short plain summary with no `feat:` style prefix, ending with the attribution line. Keep the history short: combine step commits before opening a PR.
- Issues and PRs go to the fork, never upstream. `gh` can default to upstream on a fork, so always pass `-R Masonwindu77/Scrolless`.
- Don't `git add -A`. Stage files by name.

### Code

- Build the `oss` flavor for personal use (`play` pulls in the Play review library).
- Put new logic in new files where possible so upstream fixes merge cleanly.
- One phase or issue per branch. Write the failing test first.
- Every new file needs the GPL copyright header.
- The database uses `fallbackToDestructiveMigration(true)`. A missing or wrong migration **wipes all usage history**. Test every upgrade over existing data on a phone.

### Checks

- `./gradlew spotlessApply`, then `./gradlew spotlessCheck test :app:assembleOssDebug :app:lintOssDebug`.
- If Gradle can't find the SDK (a new worktree has no `local.properties`), set `ANDROID_HOME`.
- On the phone, use the Android SDK's `adb` and check `adb get-state` first.

---

## Phase 0: the swipe signal (done)

A temporary debug logger found these signals. It has been removed. The service handles `TYPE_VIEW_SCROLLED` first and returns, so scroll events never reach the window scan.

| App | Signal that changes once per swipe |
|---|---|
| Instagram Reels | `fromIndex` on `com.instagram.android:id/clips_viewer_view_pager` |
| Facebook Reels | `fromIndex` on the reels `RecyclerView`. No meaningful view ID |
| YouTube Shorts | None found, [issue #2](https://github.com/Masonwindu77/Scrolless/issues/2) |
| Snapchat Spotlight | None found, [issue #2](https://github.com/Masonwindu77/Scrolless/issues/2) |
| TikTok | Not probed, [issue #1](https://github.com/Masonwindu77/Scrolless/issues/1) |
| Lite apps | Not probed |

To probe another app, restore the logger and follow [phase-0-plan.md](phase-0-plan.md). Don't assume one app behaves like another.

---

## Phase 1: reel counter (done)

**Scope:** Instagram (`BlockableApp.REELS`) and Facebook (`BlockableApp.FACEBOOK`). An app without a signal records **no count at all**, not even 1 for opening.

### Counting rules (owner approved)

1. A new pager position (`fromIndex`) is a new reel. Positions already seen don't count again, so swiping back and forward adds nothing. `fromIndex = -1` is ignored.
2. Ads count as reels.
3. Ignore scroll distance, and don't debounce by time (it would drop fast swipes).
4. Filter by package and pager. Comment and feed lists also scroll while a reels session is active.
5. A visit survives a short gap: reset only if the same app's next session starts more than 60 s after the last one ended. Opening comments can end a session.
6. The opening reel counts exactly once:
   - Instagram reports its position, sometimes just before the session starts. Hold that report briefly and count it when the visit starts.
   - Facebook reports no position for it. Count 1 when the visit starts, and treat positions below the first one reported as already seen.
7. A visit blocked on entry doesn't count. Neither does a Stories viewer, which also starts a `REELS` or `FACEBOOK` session when the Stories setting is on.

Instagram is filtered by view ID only, not by height. Facebook needs all of: its package, a Facebook visit in progress, a nearly full screen source (at least 0.75 of screen height), class `androidx.recyclerview.widget.RecyclerView`, and its literal view ID.

### How it is built

- **Detector:** `app/.../accessibility/ReelBoundaryDetector.kt`, plain Kotlin that takes a small `ScrollSignal` instead of `AccessibilityEvent`, so tests run on the JVM. Its state is per app and outlives a `ContentSession`.
- **Service:** `ScrollessBlockAccessibilityService` feeds the detector from scroll events and starts and ends visits (`syncReelVisit`). `countReel(app)` is the one place a reel is counted.
- **Storage:** table `reel_counts` (`date`, `app`, `count`), one row per app per day, through `ReelCountStore`. Database version 13. Nothing deletes old days.
- **Home screen:** `ReelCountCard` shows today's total and a daily average. Tapping it opens today split by app and the last seven days. The average includes today and starts at the first recorded day in those seven.
- **Timeline entries:** `ContentSession` holds the reels counted while viewing, and they are saved with the duration in `session_segments.reelCount` (database version 15). A viewing across midnight shares them by time on each side. Entries with 0 show the time only. Visits under 3 s are not recorded, so they count toward neither the timeline nor the limits.
- **Privacy lock:** the manifest removes the INTERNET permission.
- The new strings are English only.

Check after changing any of this: 20 swiped reels show as 20 (±1) on both Instagram and Facebook, including opening and closing comments, the count survives a reboot, watching Stories adds nothing, and usage history survives a database upgrade.

### Known limits

- Comments left open longer than 60 s start a new count.
- Positions can restart at 0. A restart inside the 60 s window counts low.
- A swipe may send no position, so counts can read slightly low.

---

## Phase 2: kick out at the next swipe

**Goal:** never cut you off mid-reel. When time is up, block at the next swipe, when you're least invested.

### Decisions (owner approved)

- Only `BlockableApp.REELS` and `BlockableApp.FACEBOOK` get the grace period, because only they have a swipe signal. Stories, Lite apps and the other apps block at once, as before. A grace period for them is deferred until they have a signal ([issue #1](https://github.com/Masonwindu77/Scrolless/issues/1), [issue #2](https://github.com/Masonwindu77/Scrolless/issues/2)).
- Any swipe away from the current reel triggers the kick-out, backwards or forwards. There is no time limit: a reel left looping stays until the user swipes.
- The swipe that gets you kicked out is not counted.
- Leaving the reel while armed ends the grace period. Coming back blocks at once.
- The reel-count limit is deferred.
- Time spent in the grace period counts as viewing time.
- Prompts sit in the middle of the screen with large text, dim and block the rest of it, and stay until tapped.
- Every block that sends the user back then says why, every time.

### 2a. Setting
Boolean `finishCurrentReel` (default true) on `UserSettingsEntity` (database version 14), with a toggle in `SettingsScreen.kt` ("Let me finish the current reel"). [Issue #3](https://github.com/Masonwindu77/Scrolless/issues/3) mentions a 13 to 14 migration; it took 14 to 15.

### 2b. Arm instead of block
- `KickOutGate.kt`, plain Kotlin, decides whether a viewing can wait.
- The service arms it in `blockNowOrAtNextReel`, called only from the periodic check (`videoCheckRunnable`). `reconsiderVisibleContent` and the entry check block at once: they run when the next video is already on screen (for example after swiping away from a video sent by DM).
- While armed, stop asking `BlockingManager`. Repeated checks in Block All mode trip its loop guard, which answers `Continue`.
- `ReelBoundaryDetector.reelLeftBy` reports the swipe. Facebook's first position in a visit, resumed or not, counts as one.
- Facebook swipes are only seen in a nearly full screen pager, so in split screen or a small window it blocks at once.
- Clear on exit, pause, or a settings change that makes content allowed again.

### 2c. Prompts
`BlockCardOverlayManager.kt` draws both. The new strings are English only.
- "Time's up." with **Leave now** and **After this reel**, shown on arming.
- After Back, the reason with **OK** (`BlockedMessage.kt`): daily limit, time until the interval resets, or "Reels are blocked." Apps that use a cover (TikTok) keep the cover instead.

### 2d. Reel-count limit (deferred)
- New `BlockOption.ReelLimit` plus `ReelLimitBlockHandler` in `core/domain/.../blocking/handler/` (follow `DayLimitBlockHandler`).
- "Block after N reels a day." Hitting N arms the kick-out.

**Done when:** the limit hits mid-reel, the reel keeps playing, and the next swipe exits.

Check on a phone, on both Instagram and Facebook, with Daily Limit and with Time Interval: the pop-up appears and stays; **After this reel** leaves it playing; a swipe forward or back exits and adds nothing to the count; **Leave now** exits; the blocked message appears and **OK** closes it, also each time reels are opened again; a pause clears the pop-up; turning the setting off blocks at once. YouTube Shorts blocks at once and shows the message.

---

## Phase 3: the interrupter

**Goal:** something more rewarding than the next reel. Breaks the "doomscroll mind" rather than just closing the app.

### 3a. Interrupt screen
- New `InterruptActivity` (Compose) in `app/`, launched from the service with `FLAG_ACTIVITY_NEW_TASK` when a kick-out fires (instead of, or right after, Back). The service already starts activities in `bringAppToForeground()`.
- Screen: a spin wheel of alternatives. Tap to spin; it lands on one.
- Buttons:
  - **Do it**: closes to the home screen and logs the choice.
  - **Spin again**: limit to 1 or 2 re-spins.
  - **5 more reels**: costs something, like a 15 s countdown before it unlocks, and only twice a day.

### 3b. Alternatives list
- Defaults, for example: 10 pushups, drink water, step outside for 5 min, text a friend, 5 min of piano or drawing.
- User-editable in Settings (add, remove, toggle).
- Store in a new `alternatives` table (`id`, `label`, `enabled`).

### 3c. Outcome log
- New table `interrupt_events` (`timestamp`, `alternative`, `outcome`: did_it / snoozed / dismissed).
- Home screen stat: "Picked an alternative 7 of 10 times this week."

### 3d. Optional: dimmer
- As you near the limit (last 20%), fade in a dark overlay over the player.
- The `nikhilmaity00/Scrolless` fork has a "progressive screen dimmer overlay for Instagram" worth reading first.

---

## Later (not planned yet)
- More in the blocked message than the reason, such as other things to do or the day's numbers.
- Shareable daily card (count + week chart) sent through your own messaging apps. No server. See `MiguelParece/ScrollesswithFriends-Android` gift links for the offline pattern.
- Friends and leaderboards.
- Opt-in ads (would break the no-INTERNET rule; needs its own decision).
- iPhone (time-based only; iOS can't see reels).

---

## Working on a phase

1. Read the phase section here and check it against the code. Fold fixes back into this file.
2. Write a short TDD plan: each step names the failing test first, then the smallest code to pass it. Show the owner, and ask about anything open.
3. Build one step at a time: test fails, code, checks pass, commit.
4. Test on the phone with the owner, then update "Status" here.

To hand a task to an agent: "Read `specs/reel-counter/plan.md`, then do Phase N (or issue #N) on a new branch."

## Key files

- `app/src/main/java/com/scrolless/app/accessibility/ScrollessBlockAccessibilityService.kt`: event loop, sessions, blocking
- `app/src/main/java/com/scrolless/app/accessibility/ContentSession.kt`: one viewing session
- `app/src/main/java/com/scrolless/app/accessibility/ReelBoundaryDetector.kt`: what counts as a new reel
- `core/domain/src/main/java/com/scrolless/app/core/model/BlockableApp.kt`: per-app detection
- `core/data/src/main/java/com/scrolless/app/core/data/database/ScrollessDatabase.kt`: Room database
- `core/data/src/main/java/com/scrolless/app/core/data/di/DataDiModule.kt`: database wiring and migrations
- `feature/home/src/main/java/com/scrolless/app/feature/home/HomeViewModel.kt` and `HomeScreen.kt`: home screen
- `app/src/main/java/com/scrolless/app/ui/overlay/TimerOverlayManager.kt`: overlay pattern to copy

Test patterns to copy: detection in `app/src/test/.../accessibility/` (Robolectric, XML fixtures in `app/src/test/resources/`), stores in `core/data/src/test/.../SessionSegmentStoreImplTest.kt`, blocking rules in `core/domain/src/test/.../handler/DayLimitBlockHandlerTest.kt`. Domain tests control time with `TestSchedulerTimeProvider` (`core/domain/src/testFixtures`).
