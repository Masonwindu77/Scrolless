# Reel Counter Plan (Scrolless fork)

Repo: https://github.com/Masonwindu77/Scrolless
Base: upstream Scrolless `main` at `503eee8` (Nov 29, 2026)

This is the entry point for anyone, person or agent, working on the reel counter. Read "Status" and "Rules" first, then the section for your task.

## Status

| Piece | State |
|---|---|
| Phase 0: probe the swipe signal | Done |
| Phase 1: reel counter | Done (Instagram and Facebook), checked on the owner's phone. TikTok ([issue #37](https://github.com/Masonwindu77/Scrolless/issues/37)), YouTube Shorts ([issue #38](https://github.com/Masonwindu77/Scrolless/issues/38)) and Snapchat Spotlight ([issue #39](https://github.com/Masonwindu77/Scrolless/issues/39)) built, counts checked on the owner's phone |
| Phase 2: kick out at the next swipe | Built; kick-out and prompts checked on the owner's phone, the last review fixes not yet. Grace period for TikTok, YouTube Shorts and Spotlight built and tried on the owner's phone, as is the "Still watching the same reel?" question. The fix for Snapchat staying on Spotlight ([issue #48](https://github.com/Masonwindu77/Scrolless/issues/48)) is checked on the owner's phone; the same fix for the YouTube mini player is not yet confirmed |
| Phase 3: the interrupter | Round 1 done, checked on the owner's phone. Round 2 (your own list) and the growing "Go to sleep" slice from [issue #14](https://github.com/Masonwindu77/Scrolless/issues/14) built, not yet checked on a phone. Round 3 not started |
| Feed videos | Instagram Home built from the original project's unmerged `feat/instagram-home-reel-covers` ([issue #6](https://github.com/Masonwindu77/Scrolless/issues/6)) and tried on the owner's phone: covers work well enough, not perfectly, and the full checklist is not confirmed. Facebook ([issue #60](https://github.com/Masonwindu77/Scrolless/issues/60)) not started: its feed has not been probed |
| Several limits at once ([issue #34](https://github.com/Masonwindu77/Scrolless/issues/34)) | Built, not yet checked on a phone; in [PR #64](https://github.com/Masonwindu77/Scrolless/pull/64) |

Everything marked done or built above, except several limits at once, is merged into `main`. Start new work from `main`.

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
| YouTube Shorts | `collectionItemInfo.rowIndex` on the on-screen `com.google.android.youtube:id/reel_player_page_container`. Not in scroll events, so it is read from the screen. Counted for `com.google.android.youtube` only |
| Snapchat Spotlight | A content change flagged `CONTENT_CHANGE_TYPE_CONTENT_DESCRIPTION` from a full-screen `FrameLayout` with no view ID. Once per swipe at a normal pace; fast swiping still needs checking. No position, so swiping back looks new. Counted |
| TikTok | `scrollY` divided by pager height on `com.zhiliaoapp.musically:id/viewpager`. `fromIndex` is always -1. Counted for this package only |
| Lite apps | Not probed |

To probe another app, restore the logger and follow [phase-0-plan.md](phase-0-plan.md). Don't assume one app behaves like another.

---

## Phase 1: reel counter (done)

**Scope:** Instagram (`BlockableApp.REELS`), Facebook (`BlockableApp.FACEBOOK`), TikTok (`BlockableApp.TIKTOK`, package `com.zhiliaoapp.musically` only), YouTube Shorts (`BlockableApp.SHORTS`, package `com.google.android.youtube` only) and Snapchat Spotlight (`BlockableApp.SNAPCHAT`). An app without a signal records **no count at all**, not even 1 for opening.

### Counting rules (owner approved)

1. A new pager position (`fromIndex`) is a new reel. Positions already seen don't count again, so swiping back and forward adds nothing. `fromIndex = -1` is ignored.
2. Ads count as reels.
3. Ignore scroll distance, and don't debounce by time (it would drop fast swipes).
4. Filter by package and pager. Comment and feed lists also scroll while a reels session is active.
5. A visit survives a short gap: reset only if the same app's next session starts more than 60 s after the last one ended. Opening comments can end a session.
6. The opening reel counts exactly once:
   - Instagram reports its position, sometimes just before the session starts. Hold that report briefly and count it when the visit starts.
   - Facebook reports no position for it. Count 1 when the visit starts, and treat positions below the first one reported as already seen.
   - TikTok sends nothing for it either, so it follows Facebook's rule.
   - YouTube Shorts counts it with the first position read.
   - Spotlight sends nothing for it, so count 1 when the visit starts.
7. A visit blocked on entry doesn't count. Neither does a Stories viewer, which also starts a `REELS` or `FACEBOOK` session when the Stories setting is on.

TikTok is filtered by package and view ID, and a position counts only when `scrollY` is a whole number of pager heights. Covering a TikTok video ends the visit.

A LIVE in the TikTok feed counts toward time limits and as a reel (owner approved, [issue #40](https://github.com/Masonwindu77/Scrolless/issues/40)). It is detected by `tv_live_nickname` or `tv_live_tips` inside the innermost `viewpager`, which is also the area covered. A swipe that arrives while the visit is briefly dropped is held for 2 s and counted when the visit resumes.

YouTube Shorts is read from the screen during the window scan, from the page that fills at least 0.9 of the height of `reel_recycler`. A read that skipped videos counts each one passed.

Spotlight has no position, so every flagged change during a visit counts, swipes back included (an exception to rule 1, owner approved). It needs all of: package, class, no view ID, a source filling at least 0.9 of the screen each way, and a visit running both before and after that event's window scan. There is no time debounce.

Instagram is filtered by view ID only, not by height. Facebook needs all of: its package, a Facebook visit in progress, a nearly full screen source (at least 0.75 of screen height), class `androidx.recyclerview.widget.RecyclerView`, and its literal view ID.

### How it is built

- **Detector:** `app/.../accessibility/ReelBoundaryDetector.kt`, plain Kotlin that takes a small `ScrollSignal` instead of `AccessibilityEvent`, so tests run on the JVM. Its state is per app and outlives a `ContentSession`.
- **Service:** `ScrollessBlockAccessibilityService` feeds the detector from scroll events and starts and ends visits (`syncReelVisit`). `countReel(app)` is the one place a reel is counted.
- **Storage:** table `reel_counts` (`date`, `app`, `count`), one row per app per day, through `ReelCountStore`. Database version 13. Nothing deletes old days.
- **Home screen:** a slim card under the circle shows the selected day's reel total, including 0, and the timeline header shows it too when above 0. The per-entry counts stay on the timeline. A daily average comes back in [issue #13](https://github.com/Masonwindu77/Scrolless/issues/13).
- **Timeline entries:** `ContentSession` holds the reels counted while viewing, and they are saved with the duration in `session_segments.reelCount` (database version 15). A viewing across midnight shares them by time on each side. Entries with 0 show the time only. Visits under 1 s are not recorded, so they count toward neither the timeline nor the limits.
- **Privacy lock:** the manifest removes the INTERNET permission.
- The new strings are English only.

Check after changing any of this: 20 swiped reels show as 20 (±1) on each counted app, including opening and closing comments, the count survives a reboot, watching Stories adds nothing, and usage history survives a database upgrade.

### Known limits

- Comments left open longer than 60 s start a new count.
- Positions can restart at 0. A restart inside the 60 s window counts low.
- A swipe may send no position, so counts can read slightly low.
- A half swipe on TikTok's first video can add 1, and kicks the user out if time has run out.
- YouTube Shorts starts at 0 on a new visit, so returning within 60 s counts low. A jump ahead within a visit counts everything between.
- Spotlight relies on a view with no ID, so an app update could break it. Fast swiping may count twice; not yet checked.
- Detection of a LIVE in the TikTok feed was built from the view IDs seen as one entered and left the screen. LIVEs come up rarely, so it is not fully checked on a phone, [issue #40](https://github.com/Masonwindu77/Scrolless/issues/40).
- A TikTok LIVE room (opened by tapping into a LIVE) is not detected or counted on its own, [issue #52](https://github.com/Masonwindu77/Scrolless/issues/52).

---

## Phase 2: kick out at the next swipe

**Goal:** never cut you off mid-reel. When time is up, block at the next swipe, when you're least invested.

### Decisions (owner approved)

- Every counted app gets the grace period (see Phase 1 scope), because it has a swipe signal. Stories, Lite apps and uncounted packages block at once.
- Any swipe away from the current reel triggers the kick-out, backwards or forwards. Waiting never ends in a block on its own. In case the swipe signal broke ([issue #23](https://github.com/Masonwindu77/Scrolless/issues/23)), the app asks "Still watching the same reel?": 5 minutes after time runs out, or on YouTube Shorts after 60 s without reading the Short's position. **Yes** asks again 5 minutes later; **No, I've swiped** blocks. A swipe or leaving the reels ends the wait and closes the question (owner approved).
- The swipe that gets you kicked out is not counted.
- Leaving the reel while armed ends the grace period. Coming back blocks at once.
- The reel-count limit came later, see 2d.
- Time spent in the grace period counts as viewing time.
- Prompts sit in the middle of the screen with large text, dim and block the rest of it, and stay until tapped.
- Every block that sends the user back then says why, every time. Except **Leave now**: the user chose to go, so it only goes back.

### 2a. Setting
Boolean `finishCurrentReel` (default true) on `UserSettingsEntity` (database version 14), with a toggle in `SettingsScreen.kt` ("Let me finish the current reel"). [Issue #3](https://github.com/Masonwindu77/Scrolless/issues/3) mentions a 13 to 14 migration; it took 14 to 15.

### 2b. Arm instead of block
- `KickOutGate.kt`, plain Kotlin, decides whether a viewing can wait.
- The service arms it in `blockNowOrAtNextReel`, called only from the periodic check (`videoCheckRunnable`). `reconsiderVisibleContent` and the entry check block at once: they run when the next video is already on screen (for example after swiping away from a video sent by DM).
- While armed, stop asking `BlockingManager`. Repeated checks in Block All mode trip its loop guard, which answers `Continue`.
- The swipe is reported by `ReelBoundaryDetector.reelLeftBy` (Instagram, Facebook, TikTok), `leavesPosition` (YouTube Shorts) or `onContentSwap` (Spotlight). The first position scrolled to in a Facebook or TikTok visit, resumed or not, counts as one.
- Facebook and Spotlight swipes are only seen in a nearly full screen view, so in split screen or a small window they block at once.
- Clear on exit, pause, or a settings change that makes content allowed again.

### 2c. Prompts
`BlockCardOverlayManager.kt` draws both. The new strings are English only.
- "Time's up." with **Leave now** and **After this reel**, shown on arming.
- "Still watching the same reel?" with **Yes** and **No, I've swiped**, shown while waiting for a swipe that hasn't been seen (see the decisions above).
- After Back (not after **Leave now**), the reason with **OK** (`BlockedMessage.kt`; counted apps that send the user back show the wheel instead, see Phase 3): daily limit, reel limit, time until the interval resets, or "Reels are blocked." With several limits reached, it names the one that blocks longest. Apps that use a cover (TikTok) keep the cover instead.

### 2d. Reel-count limit ([issue #16](https://github.com/Masonwindu77/Scrolless/issues/16))
- `BlockOption.ReelLimit` and `ReelLimitBlockHandler` in `core/domain/.../blocking/handler/`, with N saved in `user_settings.reel_limit` (database version 17).
- "Block after N reels a day." Hitting N arms the kick-out, like running out of time. The check runs every second, and the swipe that kicks the user out isn't counted, so the user sees exactly N reels. With "Let me finish the current reel" off, the Nth reel is cut right as it starts.
- One total across every counted app, read from `reel_counts` for today's date. A newly counted app joins it (owner approved, [issue #33](https://github.com/Masonwindu77/Scrolless/issues/33)).
- Apps that aren't counted (other TikTok and YouTube packages, Lite apps) ignore the reel limit, before or after N. Other limits still apply there (owner approved, [issue #33](https://github.com/Masonwindu77/Scrolless/issues/33)).
- Stories shown through the Stories setting follow the total in counted apps, Snapchat included, though they never add to it.
- The home screen has a fourth "Reel Limit" button. Its config tab opens a dialog for N (1 to 9999).

**Done when:** the limit hits mid-reel, the reel keeps playing, and the next swipe exits.

Check on a phone, on both Instagram and Facebook, with Daily Limit and with Time Interval: the pop-up appears and stays; **After this reel** leaves it playing; a swipe forward or back exits and adds nothing to the count; **Leave now** exits with nothing shown after; opening reels again shows the wheel; a pause clears the pop-up; turning the setting off blocks at once. Repeat on YouTube Shorts and Spotlight. On TikTok, the swipe covers the video. Opening comments on Spotlight must not kick out. After **After this reel**, leave an Instagram reel for 5 minutes: the question appears, **Yes** keeps playing and asks again 5 minutes later, **No, I've swiped** blocks and shows the wheel, and leaving the app closes the question. A looping Short whose position can be read is never asked about.

---

## Phase 3: the interrupter

**Goal:** something more rewarding than the next reel. Breaks the "doomscroll mind" rather than just closing the app.

### Decisions (owner approved)

- The wheel shows for Instagram reels, Facebook reels, YouTube Shorts and Spotlight. Stories and uncounted apps keep the blocked message, and TikTok keeps its cover.
- It shows when the user tries to keep going: swiping after **After this reel**, or opening reels once time is out. Also when time runs out and there is no reel to finish. Not after **Leave now**.
- It replaces the blocked message there, with the reason at the top.
- On YouTube Shorts and Spotlight it opens 1 s after Back, so Back can finish first.
- There is no option to keep watching: no extra reels, no snooze.
- Spin again is allowed twice.
- Interrupters are short, generic and need little effort. Prefer ones with research behind them. The user can add their own.
- "Go to sleep" joins the wheel from 10 pm to 5 am, and "Actually get outta bed" from 5 am to 9 am.
- The "Go to sleep" slice grows through the night: the same size as the others at 10 pm, one step bigger each hour, half the wheel in the hour before 5 am. The chance of landing on it follows the slice size.
- "Finish your shit" is in the wheel only in the daytime (5 am to 10 pm), with an **I'm not shitting** button that spins again without using one of the two re-spins. It doesn't come back on that screen.
- Different days can have different lists (round 2).

### Rounds

1. **Wheel with a built-in list.** No database change.
2. **Your own list.** Add, remove and toggle in Settings. Each item has the days it shows on. New `alternatives` table (`id`, `label`, `enabled`, `days`), database version 16 ([issue #3](https://github.com/Masonwindu77/Scrolless/issues/3) takes 15). Owner's answers: days are chosen one by one (one bit per day, Monday first); every built-in can be turned off or limited to some days, and its row is only added when the user first changes it (an extra `builtin` column names it); a custom item shows one generic emoji on the wheel; if nothing is left on for the hour and day, the built-in list comes back so the wheel is never empty. Limits: at most 12 items switched on, at most 20 in the list (built-ins count), and the wheel never has fewer than 3 on any day or hour. Settings refuses a change that breaks one, and the wheel itself tops up with built-ins or cuts off the end as a backstop. The Settings section is called "Spin wheel" (users don't know the word interrupter), is a card that is collapsed until tapped, and shows how many are switched on out of 12 (for example 8/12), and how many are in the list out of 20 when open. Your own items are 3 to 40 characters: the box stops taking text at 40 and shows "Max length reached (40)." under it only once the limit is hit (no running counter, which pushed the box off the Add button), and a longer saved label is cut when shown.
3. **Outcome log.** New `interrupt_events` table (`timestamp`, `alternative`, `outcome`: did_it / dismissed). Home screen stat: "Picked an alternative 7 of 10 times this week."
4. **Dimmer (later, optional).** Fade in a dark overlay in the last 20% before the limit. The `nikhilmaity00/Scrolless` fork is worth reading first.

### Round 1 screen

- `InterruptActivity` (Compose) in `app/`, started from the service with `FLAG_ACTIVITY_NEW_TASK` after Back, in its own task and left out of Recents.
- The reason from `BlockedMessage.kt`, the wheel, and a line saying what it is for. Nothing spins until the user taps.
- Before the first spin: **Spin** or **Leave**.
- After it lands: a yes button, **Spin again** (twice at most) and **Leave**. The yes button's words are picked at random from `interrupt_affirmations` ("I'm on it", "Bet" and so on).
- The yes button, **Leave** and the back gesture all go to the home screen, never back to the app.
- A screen never lands on the same interrupter twice.

### Built-in interrupters

| Interrupter | Backed by |
|---|---|
| Go for a short walk | Physical activity, exercise |
| Get up and move for a minute | Physical activity, exercise |
| Look at something green | Green roof study |
| Take a few slow breaths | Breathing trial |
| Put your phone down for 5 minutes | Short breaks |
| Go to sleep (10 pm to 5 am) | Bedtime phone trial |
| Actually get outta bed (5 am to 9 am) | None, owner's pick |
| Drink some water | None found, owner's pick |
| Finish your shit (5 am to 10 pm) | None, for fun |

### Research behind the list

Taken from search summaries, not full papers. Nothing found tests a spin wheel, or compares which activity best gets people off an app.

| Finding | Source | Limit |
|---|---|---|
| A pause with a way to back out cut app use. The option to back out mattered most, a delay helped, and a message alone did not. | [one sec study](https://www.pnas.org/doi/full/10.1073/pnas.2213114120) | The app's maker co-authored it |
| More physical activity lowered daily smartphone use. | [Lifestyle intervention experiment](https://www.ncbi.nlm.nih.gov/pmc/articles/PMC9909154/) | A program over days, not a single prompt |
| Short exercise lowers cravings for a while. | [Meta-analysis](https://pubmed.ncbi.nlm.nih.gov/22861822/) | Smoking, not phones |
| Short breaks slightly raise energy and lower fatigue. | [Micro-break meta-analysis](https://pubmed.ncbi.nlm.nih.gov/36044424/) | Not about phones |
| A 40 second view of greenery helped attention. | [Green roof study](https://www.ltl.org.uk/wp-content/uploads/2019/02/40-second-green-roof-views-sustain-attention.pdf) | Pictures, not about phones |
| 5 minutes a day of long-exhale breathing improved mood over a month. | [Breathing trial](https://pmc.ncbi.nlm.nih.gov/articles/PMC9873947) | A few breaths is untested |
| Avoiding the phone for 30 minutes before bed improved sleep and mood. | [Bedtime phone trial](https://pmc.ncbi.nlm.nih.gov/articles/PMC7010281/) | A pilot with 38 poor sleepers |

### How round 1 is built

All in `app/.../interrupt/`:

- `Interrupter.kt`: the built-in list and the hours each item is offered.
- `InterrupterWheel.kt`: spins, re-spins and the free toilet re-spin. Plain Kotlin. The hour is read when the screen opens.
- `ShowsInterrupter.kt`: which blocks get the wheel.
- `InterruptActivity.kt` and `InterruptScreen.kt`: the screen. Slices show an emoji; the words appear below once it lands. Leaving the screen any way closes it. New strings are English only.

Check on a phone, on Instagram, Facebook, YouTube Shorts and Spotlight: the wheel stays up after Back (Back must not close it); the reason is right; two re-spins only; **I'm not shitting** doesn't use one; every button and the back gesture go home; reopening reels is blocked and shows a new wheel; **Leave now** leaves the reels with no wheel; Stories still show the message.

---

## Feed videos ([issue #6](https://github.com/Masonwindu77/Scrolless/issues/6), Facebook in [issue #60](https://github.com/Masonwindu77/Scrolless/issues/60))

- Videos play while there is time left. Once time is out, or in Block All, each video on Instagram Home is covered. Photos and scrolling stay usable, and touches pass through the cover.
- Feed videos add no time and no reels (owner approved). They are not a viewing session: `FeedHider.kt` runs only when there is none, and checks once a second whether time is out.
- Home is recognised by the selected `tab_icon` inside `feed_tab`. Covers are clipped between `action_bar_LinearLayout` and `tab_bar`, which sit over the feed list (`android:id/list`). Video posts are `video_container`.
- Video lists opened from a profile or elsewhere are not Home and are not covered.
- `InstagramFeedScreenDetector` is registered as `feedDetector`, not `coverDetector`, so blocking in the full-screen reels viewer is unchanged.

Check on a phone: with time left nothing is covered; once time is out each feed video is covered and stays covered while scrolling; photos, Stories, Search, Inbox and Profile are untouched; a pause or more time uncovers; opening a covered video is blocked as a reel; leaving Instagram leaves no cover behind; the timeline and reel count gain nothing from the feed.

---

## Several limits at once ([issue #34](https://github.com/Masonwindu77/Scrolless/issues/34))

### Decisions (owner approved)

- Each limit has its own switch, and content is blocked as soon as any one is reached.
- Block All is its own switch and overrides the others, which keep their state.
- The ring shows the reached limit that blocks longest, else the one with the highest share used. The others are short lines under it.
- The block message names the limit that blocks longest. Daily and reel limits both end at midnight; the daily one is named.
- The timer overlay shows the time limit with less left when viewing starts, and doesn't switch during that viewing.
- Every limit that is on has the same small edit tab under its button. The Interval card is gone.
- Cover text on TikTok and the Instagram feed stays general.

### How it is built

- `CombinedBlockHandler` wraps the handlers of the limits that are on. With Block All on, only its handler decides, so its guard against repeated Back presses keeps working. Every handler hears about each finished session.
- `reachedLimits` in `core/domain` is the one answer to which limits block now, used by the block message and the home screen.
- Database version 18: one switch column per limit replaces `active_block_option`.

Check on a phone: upgrading over existing data keeps the history, the settings and the selected limit as its switch; each limit alone behaves as before; with all three on, each can be reached first, the interval reopens after its window and a reached daily or reel limit stays; finishing the current video works whichever limit was reached; an uncounted app follows the time limits but not the reel limit; the TikTok cover and Instagram feed covers still appear and clear; the ring, lines and edit tabs fit the screen.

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
