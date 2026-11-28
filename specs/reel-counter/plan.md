# Reel Counter Plan (Scrolless fork)

Repo: https://github.com/Masonwindu77/Scrolless
Base: upstream Scrolless `main` at `d4e8f81` (Nov 11, 2026)

## Summary

Scrolless already detects when you're inside Reels/Shorts/TikTok and tracks **time**. This fork adds three things, built in order:

1. **Reel counter**: count each new reel you swipe to, per app, per day, stored locally.
2. **Kick out at the next swipe**: when a limit hits mid-reel, let you finish it. Block the moment you swipe to the next one, before you're invested.
3. **Interrupter**: instead of a plain "Back", show a spin wheel that picks something to do instead.

Phase 1 is the foundation. Phases 2 and 3 both depend on the same "new reel" signal.

Rules for every phase:
- No network. The app must never get the INTERNET permission.
- Build the `oss` flavor for personal use (`play` pulls in the Play review library).
- Put new logic in new files where possible so upstream fixes merge cleanly.
- One phase per branch. Each step should build and pass `./gradlew test` before moving on.

---

## Phase 0: Probe the swipe signal (do this first)

**Why:** detection is the riskiest part. Find out what each app actually sends when you swipe before writing the real logic.

Steps:
1. In `app/src/main/res/xml/accessibility_service_config.xml`, add `typeViewScrolled` to `android:accessibilityEventTypes`.
2. In `ScrollessBlockAccessibilityService.onAccessibilityEvent`, when `BuildConfig.DEBUG` and `event.eventType == TYPE_VIEW_SCROLLED`, log with tag `ReelProbe`:
   - `packageName`, `className`, `source?.viewIdResourceName`
   - `fromIndex`, `toIndex`, `itemCount`
   - `scrollY`, `maxScrollY`, and on API 28+ `scrollDeltaY`
   - whether `contentSession` is non-null and not covered
3. Install `ossDebug` on the phone. Swipe 10 reels in Instagram, YouTube Shorts and TikTok, scrolling back once in each.
4. Run `adb logcat -s ReelProbe` and write down which field changes exactly once per swipe for each app. Put the findings in a comment at the top of the detector file from Phase 1.

Done when: you know which signal works for each app.

---

## Phase 1: Reel counter

### 1a. Boundary detector (pure Kotlin, testable)
New file: `app/src/main/java/com/scrolless/app/accessibility/ReelBoundaryDetector.kt`

- Input: a small data class `ScrollSignal(packageName, fromIndex, toIndex, itemCount, scrollDeltaY, timestampMillis)` mapped from `AccessibilityEvent`. Don't pass `AccessibilityEvent` itself, so tests can run on the JVM.
- Output: `true` when the user just landed on a new reel.
- Logic, in order of preference (use what Phase 0 showed works for each app):
  1. **Pager index changed.** `fromIndex` differs from the last one seen. Keep a `Set<Int>` of indices seen this session so scrolling back doesn't double-count.
  2. **Scroll distance.** Add up `scrollDeltaY` (API 28+ only, minSdk is 24). Once it passes about 60% of the player height, count a new reel and reset.
  3. **Debounce.** Ignore boundaries within 600 ms of the last one.
- `reset()` when a content session ends.
- The first reel on entering content counts as 1.
- Tests: `app/src/test/.../ReelBoundaryDetectorTest.kt` with synthetic signals (one swipe, burst of events per swipe, scroll back, re-entry).

### 1b. Wire into the service
File: `ScrollessBlockAccessibilityService.kt`

- Keep one `ReelBoundaryDetector` per content session.
- In `onBlockedContentEntered()`: reset the detector, count 1.
- In `onAccessibilityEvent`: on `TYPE_VIEW_SCROLLED` from the session's package while `viewingSession != null`, feed the detector. On `true`, call `reelCountStore.increment(app)` and `onNewReel(session)` (empty for now; Phase 2 uses it).
- In `onBlockedContentExited()`: reset the detector.
- Covered sessions (TikTok cover) don't count.

### 1c. Storage (Room)
Follow the pattern of `SessionSegmentEntity` / `SessionSegmentDao` / `SessionSegmentStoreImpl`.

- Domain: `core/domain/.../repository/ReelCountStore.kt`
  - `suspend fun increment(app: BlockableApp)`
  - `fun observeDay(date: LocalDate): Flow<Map<BlockableApp, Int>>`
  - `fun observeRange(start: LocalDate, endInclusive: LocalDate): Flow<List<DailyReelCount>>`
- Data:
  - `core/data/.../database/model/ReelCountEntity.kt`: table `reel_counts`, columns `date` (LocalDate), `app` (BlockableApp), `count` (Int), primary key `(date, app)`.
  - `core/data/.../database/dao/ReelCountDao.kt`: increment inside a `@Transaction` as `INSERT OR IGNORE ... count 0`, then `UPDATE ... SET count = count + 1`. Don't use SQLite UPSERT; old devices don't support it.
  - `core/data/.../repository/ReelCountStoreImpl.kt`: use `TimeProvider` for today's date so tests can control midnight.
- `ScrollessDatabase.kt`: add the entity, bump `version` 12 → 13, add `MIGRATION_12_13` with `CREATE TABLE reel_counts ...`.
- `DataDiModule.kt`: register `MIGRATION_12_13` in `addMigrations(...)`, provide the DAO and store.
- **Warning:** the database uses `fallbackToDestructiveMigration(true)`. If the migration is missing or wrong, it **wipes all usage history**. Test the 12 → 13 upgrade on the phone with existing data.
- Tests: `core/data/src/test/.../ReelCountStoreImplTest.kt` following `SessionSegmentStoreImplTest`.

### 1d. Show it
- `HomeViewModel.kt`: add `reelsToday: Int`, `reelsTodayByApp: Map<BlockableApp, Int>` and `reelsLast7Days: List<DailyReelCount>` to `HomeUiState`, combined into `uiState`.
- `HomeScreen.kt`: a "Reels today" number near `UsageOverviewHeader`, with a per-app breakdown and a simple 7-day list.
- Optional: in `TimerOverlayManager`, show the live count next to the timer ("12:30 · 41 reels").

### 1e. Lock in privacy
- In `app/src/main/AndroidManifest.xml` add `<uses-permission android:name="android.permission.INTERNET" tools:node="remove" />` so no library can sneak it in.
- Check the merged manifest after `./gradlew :app:processOssDebugMainManifest` (or open it in Android Studio's Merged Manifest tab).

Done when: you swipe 20 reels, the home screen says 20 (±1), and the count survives a reboot.

---

## Phase 2: Kick out at the next swipe

**Goal:** never cut you off mid-reel. When time is up, block at the next swipe, when you're least invested.

### 2a. Setting
- New boolean `finishCurrentReel` (default true) on `UserSettingsEntity` with a migration, a getter/setter in `UserSettingsStore`, and a toggle in `SettingsScreen.kt` ("Let me finish the current reel").

### 2b. Arm instead of block
File: `ScrollessBlockAccessibilityService.kt`

- New state: `pendingKickOut: PendingKickOut?` holding `armedAtMillis` and `deadlineMillis`.
- Where the service currently calls `enforceBlocking(session)` because a **limit was reached mid-viewing** (the `BlockingResult.BlockNow` branch in `videoCheckRunnable` and in `reconsiderVisibleContent`):
  - if `finishCurrentReel` is on, call `armKickOut(session)` instead.
  - Leave the "already over the limit on enter" path (`onBlockedContentEntered`) blocking immediately, since no reel is in progress.
- `armKickOut` shows a small prompt (2c) and sets the deadline.
- `onNewReel(session)` from Phase 1: if `pendingKickOut != null`, call `enforceBlocking(session)` right away and clear it.
- Safety cap: if the deadline passes (default 90 s, since Shorts can run up to 3 min), enforce anyway.
- Clear `pendingKickOut` on exit, pause, or a settings change that makes content allowed again.

### 2c. "Now or next reel?" prompt
New file: `app/src/main/java/com/scrolless/app/ui/overlay/KickOutPromptOverlayManager.kt`, built like `TimerOverlayManager` (accessibility overlay window).

- Small bar at the bottom: "Time's up." with buttons **Leave now** and **After this reel**.
- Leave now → `enforceBlocking` immediately.
- After this reel, or no tap within 5 s → stays armed until the next swipe.
- Never blocks touches on the rest of the screen.

### 2d. Optional: reel-count limit
- New `BlockOption.ReelLimit` plus `ReelLimitBlockHandler` in `core/domain/.../blocking/handler/` (follow `DayLimitBlockHandler`).
- "Block after N reels a day." It lines up with swipe boundaries naturally: hitting N arms the kick-out.

Done when: the limit hits mid-reel, the reel keeps playing, and the next swipe exits.

---

## Phase 3: The interrupter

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
- Shareable daily card (count + week chart) sent through your own messaging apps. No server. See `MiguelParece/ScrollesswithFriends-Android` gift links for the offline pattern.
- Friends and leaderboards.
- Opt-in ads (would break the no-INTERNET rule; needs its own decision).
- iPhone (time-based only; iOS can't see reels).

---

## Workflow (spec-driven)
This file is the **spec**. Each stage writes its output next to it in `specs/reel-counter/`:

1. `plan.md` (this file): what and why.
2. `review.md`: a reviewer agent checks this plan against the code for wrong assumptions, missing edge cases and risky steps. Fold the fixes back into `plan.md`.
3. `tdd-plan.md`: a planner agent turns one phase into ordered red/green steps. Each step names the failing test first, then the smallest code to pass it.
4. Build: a builder agent does one `tdd-plan.md` step at a time (test fails → code → `./gradlew test` passes → commit). A reviewer agent checks each step's diff before the next one starts.

Do one phase at a time through stages 3 and 4. Phase 0 is a manual probe on your phone, not TDD.

## Existing tests and checks
- 139 `@Test`s across `app`, `core/domain`, `core/data` and `feature/home`.
- Stack: JUnit 4, MockK, Robolectric, kotlinx-coroutines-test. Domain tests use `TestSchedulerTimeProvider` (in `core/domain/src/testFixtures`) to control time.
- Patterns to copy:
  - Detection logic: `app/src/test/.../accessibility/*Test.kt` (Robolectric, XML fixtures in `app/src/test/resources/`)
  - Store/DB: `core/data/src/test/.../SessionSegmentStoreImplTest.kt`
  - Blocking rules: `core/domain/src/test/.../handler/DayLimitBlockHandlerTest.kt`
- CI (`.github/workflows/build.yaml`) runs `spotlessCheck`, `test`, `assembleOssDebug` and lint. On a fork, Actions stay off until you enable them in the repo's Actions tab.
- Every new file needs the GPL copyright header. Run `./gradlew spotlessApply` before committing or `spotlessCheck` fails.

## Using this with Claude Code
- Keep upstream as a remote: `git remote add upstream https://github.com/DuarteBarbosaDev/Scrolless`
- Start each session with: "Read specs/reel-counter/plan.md and do Phase N step X on branch `feat/...`."
- Do Phase 0 yourself on the phone. Claude Code can't see logcat from your device unless you paste it in.
- Key files:
  - `app/src/main/java/com/scrolless/app/accessibility/ScrollessBlockAccessibilityService.kt`: event loop, sessions, blocking
  - `app/src/main/java/com/scrolless/app/accessibility/ContentSession.kt`: one viewing session
  - `core/domain/src/main/java/com/scrolless/app/core/model/BlockableApp.kt`: per-app detection (Instagram uses view ID `clips_viewer_view_pager`, Shorts `reel_player_page_container`, TikTok `player_view`)
  - `core/data/src/main/java/com/scrolless/app/core/data/database/ScrollessDatabase.kt`: Room DB (version 12)
  - `core/data/src/main/java/com/scrolless/app/core/data/di/DataDiModule.kt`: DB wiring and migrations
  - `feature/home/src/main/java/com/scrolless/app/feature/home/HomeViewModel.kt` and `HomeScreen.kt`: home UI
  - `app/src/main/java/com/scrolless/app/ui/overlay/TimerOverlayManager.kt`: overlay pattern to copy
