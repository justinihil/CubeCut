# Roadmap

This page holds the planned work. The owner listed the items on 2026-11-12. On 2026-11-23 they were ordered into versions and phases, and the decisions marked **Decided** below were made then. Anything else is still open: it gets asked at the start of its phase.

Each phase lists:
- its items, numbered as in the owner's list (`#n`);
- what has been decided;
- the open questions to ask first;
- where to start in the code;
- the rules that limit it;
- its status: ⬜ to do, 🔶 in progress, ✅ done.

When a phase ships, its changes go into `CHANGELOG.md` and the phase is marked ✅ here. When a whole version is released, its section is deleted.

## How to run a phase

**One phase per thread.** Every phase starts in a new Claude Code thread, so each thread reads only what it needs. Also start a new thread:
- after about two fix rounds that didn't work (begin it with a short "where we are");
- for any visual glitch.

Use `/effort medium` for docs-only, release-prep and small phases.

**To start a version** (the first phase of it):
```
Start v4.0: create dev-v4.0.0 from dev, then Phase 4.0-0.
```
**To start a phase** (change the phase id and the branch):
```
Phase 4.0-0 from docs/roadmap.md, branch dev-v4.0.0.
Read CLAUDE.md, then that phase section, then only the files it names.
Ask me the phase's open questions first. Then build it, update the owning docs + CHANGELOG in the same commit,
run assembleDebug + testDebugUnitTest, commit, and give me numbered phone test steps.
```
**During the phase:**
- `Phone test: step 4 failed — <what I saw>` (attach a screen recording for anything visual).
- `All steps pass — close the phase`: Claude marks the phase ✅ here and commits.

**To end a version** (its `-Z` phase):
```
Release prep for v4.0 (phase 4.0-Z).
```
This phase:
- bumps `versionCode` / `versionName`;
- turns `[Unreleased]` in the CHANGELOG into the version entry;
- tidies [known-issues](known-issues.md) and this page;
- lists a full phone test pass;
- opens the PR `dev-vX.Y.0 → dev`.

The owner then merges `dev → main` and tags the release by hand ([release steps](android.md#release-process)).

## Overview

| Version | Branch | Theme | DB |
|---|---|---|---|
| **4.0** | `dev-v4.0.0` | Import several videos; Find solves runs in the background; select several sessions; tags and filters | v9–v11 |

The owner's list had three versions (v3.1, v3.2, v4.0). The first was split in two so that the quick wins, which need no database change, ship first. The owner's "v3.2" (Find solves) became 3.3, released 2026-11-26.

---

## v4.0: Find solves in the background

The plan was agreed with the owner on 2026-11-26: their additions were folded in, with answers A1–E3 of that review. **The owner asked for the whole version to be built in one go and tested at the end.** Each phase is still its own commit, with its docs, CHANGELOG, `assembleDebug` and unit tests. The phone test list comes at the end, grouped by phase (4.0-T). The prerequisite (3.3 measured on several fonts) is met.

What changes for the user: **importing no longer opens the editor and no longer asks "a session or one solve?"**. The user picks one or more videos. Each is scanned in the background, and its result shows on its card.

**Built to change easily** (owner): the tag kinds are one list, giving each kind's choices, whether a clip may differ and whether import asks for it. Every limit is a `private const val` at the top of its file.

### 4.0-0 Remove the setup by hand ✅
Owner, 2026-11-25 ([ADR-0017](adr/0017-finder-first-setup-by-hand-as-backup.md)). It comes first in 4.0, so 4.0-B has no engine to move. Go given on 2026-11-26 (E2): timers the finder doesn't read yet (Stackmat, GAN, phone timer apps) are added by hand in the editor.
- Goes: `TimerSetupScreen`, `TimerReader`, `DisplayReaders`, the scan in `SolveAnalyzer` (its constants move to `FinderScan`), *Read timer here*, the *Backup* part of the Setup box, and the "by hand" half of the scan report.
- Stays: the solves found with it, and the timer columns, which hold the place of a found timer.
- OpenCV goes too: `FrameSource` hands out `GrayPic`s with the same grey values (OpenCV's formula and rounding), so the readers see the same pictures. Debug APK 66 → 40 MB.
- **Built 2026-11-26**; phone test in 4.0-T. The *Which one is your timer?* question offers *Neither of them* instead of the setup by hand: the solves are then added by hand. A found timer now replaces the place of an old setup by hand.

### 4.0-A Rename "Footage" to "Sessions" ✅
Owner (C1, C2). Done early, so all new 4.0 text uses the new word.
- Renamed: the Gallery tab, its ⋮ menu, messages, the user guide, README, glossary and ARCHITECTURE. The README's "Footage: 1080p…" rows are about recording quality, so they say *Video* instead.
- **The code keeps `Footage`** (the class, the `footage` table, `footageId`). Renaming it would touch 626 uses in 13 files and the database table, with no visible change. The glossary maps the two names.
- CHANGELOG entries of released versions stay as written. ADRs stay as written too (they record what was true then).
- **Built 2026-11-26**; phone test in 4.0-T.

### 4.0-B Background analysis (ADR and refactor) ✅
- Move Find solves out of `EditorScreen` (`runFindSolves`) into an app-wide analysis queue: a Kotlin `object` whose work runs in the foreground service.
- A new ADR supersedes [ADR-0011](adr/0011-foreground-service-for-notification-only.md). It also touches [ADR-0003](adr/0003-single-module-plain-compose-state.md).
- Invariant 1 becomes a **per-video lock**: only actions on the video being scanned are disabled.
- Engine ownership (`startUsing` / `stopUsing` / `retireEngine`) moves with the scan.
- The editor's *Find solves* puts its video in the same queue.
- **Built 2026-11-26** ([ADR-0018](adr/0018-app-wide-analysis-queue.md)); phone test in 4.0-T. There was no engine left to move (4.0-0). The extra-time sliders are off while the video is scanned, because the scan saves them.

### 4.0-C Import: several videos, no question, scan by itself ✅
The owner's additions "import several videos at once" and "no difference between a session and one solve". Answers A1–A4 and B1–B4.
- **Several at once** (A2): the same document picker, with several files allowed. There is no limit; the videos queue. Picking one file works as before.
- **No question** (B): `ImportKindDialog` goes. Every video is scanned, and every found solve is cut and exported the same way, whatever the length of the video (**B3a**, owner 2026-11-26). A one-solve video is a session with one solve: it opens in the editor like any other, and its clip is a copy in `Movies/CubeCut`, so a penalty renames it. To save space, the user can delete the original after export.
  - Why not "the whole file is the clip" (B3b, weighed and dropped): the saving only holds for untrimmed clips. It needs a length rule, which breaks on big puzzles. A single solve couldn't get a missed second solve. The same video could end up as two different kinds. Every later feature would need two kinds of one-solve video.
- **No timer found** (B2), whatever the length: the card says *Timer not found*. Tapping it opens the editor, where the user adds the solves by hand.
- **Imported before** (A1): when several videos are picked, known ones are skipped, and the end says "N were already imported". When one is picked, *Imported before* asks as now.
- **Progress and results** (A3): a slim bar in the app. Expanded, it shows each video as waiting, scanning (with progress), or done with its result ("12 solves", "1 solve", "Timer not found", "2 places to check"). Results stay until cleared, and a *Timer not found* mark stays on the session card.
- A notification says when the queue is done. The app stays navigable; only the actions that would disturb a scan are disabled.
- **Single solves** (B1): the old ones (3.2-F) keep working as they are, and are now listed under Sessions too. The Sessions tab gets a switch at the top: **All · Sessions · Single solves**. *Single solves* means the old ones plus every video with exactly one solve, and the Clips tab's *Single solves* switch means the same. `KnownSingleDialog` stays for when one picked video is an old single solve.
- **The editor's own *Import video* goes** (A4). Import is only in the Gallery.
- Competition videos (B4) mostly hold one solve, so they are one-solve sessions. Their timer (often a Stackmat) is untested.
- **Built 2026-11-26**; phone test in 4.0-T. DB v9 (`footage.scan_state`): waiting scans are queued again after a restart, and *Timer not found* stays on the card. The progress panel sits above the tabs; its rows offer *Cancel*, *Choose*, *Add by hand* and *Open*. A new video's puzzle is no longer asked at import (4.0-F asks it, for one video).

### 4.0-D "New" badge ✅
DB v10 (`cuts.seen_ms`). It comes before the test rounds (E3), so each batch's results stand out.
- The badge goes away when the clip is opened in the viewer or exported, or with *Mark all as seen*.
- A *New* filter chip.
- **Built 2026-11-26**; phone test in 4.0-T. The badge is blue, on the clip's picture (and "New" in list rows); the filter is *Only new clips*; *Mark all as seen* is in the Gallery's ⋮ menu. A cut you changed or added is never new, and the upgrade marks every saved clip as seen.

### 4.0-E Sessions: select several ✅
The owner's addition of 2026-11-26.
- **Ticking on the Sessions tab**, as on the Clips tab: a long press starts it, and taps tick cards.
- **Forget** and **Delete video** for all ticked sessions, behind one warning with totals. *Delete video* trashes only the videos (owner): exported clips stay and keep playing, and clips that were not exported leave the Gallery, as for one video. One Android confirmation covers all of them. Videos that can't be trashed (missing, or picked from a folder view) are skipped and named.
- **The last copy of a solve** (owner): an exported clip whose original video is gone already stays in the Clips tab and keeps playing (*Export only*), and *Forget* stays as it is. Its *Delete file* warning now says so: a red note "This is the last copy of this solve. Its original video is deleted." If the original is still in the trash, it says "Restore the video to keep the solve." Then: "Restore within about 30 days, then it's gone for good." It no longer says "the solve stays in CubeCut", which isn't true here. It isn't called irreversible: the file goes to the phone's trash ([ADR-0008](adr/0008-never-delete-permanently.md)).
- **Built 2026-11-26**; phone test in 4.0-T. Also (not asked, flagged to the owner): the Clips tab's *Delete N exported files?* says in red how many are the last copy of their solve, and drops "Solves stay in CubeCut" when none of them does.

### 4.0-F Tags and filters ✅
DB v11. The owner's additions of penalty, home/competition and cube filters. Answers D1–D7.
- **One list of tag kinds** in `Tags.kt`: puzzle, type, cube and place. Each entry gives its choices, whether a clip may differ and whether import asks for it. A new tag kind is one entry, plus its column.
- **Cube** (D1): the cube model ("GAN 12", "RS3M"…), from the user's own list: typed once, then picked. A clip may differ from its video (D6), as with the puzzle.
- **Place** (D2): *Home*, *Competition* or *Other*. It is set on the video only (D6).
- **Penalty filter** (D5): Any / With penalty / +2 / DNF / No penalty. It covers only penalties set by hand, because the scan doesn't read them.
- **Asked on import of one video** (D3): the scan starts at once, and meanwhile a sheet asks for the puzzle, type, cube and place. *Skip* closes it. With several videos, nothing is asked.
- **Tag many at once** (D4): tick several sessions on the Sessions tab (4.0-E), then *Set tags*.
- The new filters are on the Clips tab only (D7), with the existing ones.
- **Built 2026-11-26**; phone test in 4.0-T. The tag window is the old puzzle window with more sections (`TagKind`). A cube name is typed once with *New cube*; the names already used are the choices. The editor's Setup box sets all four for the video. The cube isn't in exported file names.

### 4.0-G Review possible missed solves ✅
The hints came in 3.3: they are found without the editor and saved with the video, and a hint's card is its own composable.
- **No popup on its own** (E1, replacing the popup of 2026-11-25): the card and the result list say "2 places to check", and tapping that opens the popup. The editor opens, at that place, only if the user takes a hint up. *Nothing here* works from the popup too.
- **Built 2026-11-26**; phone test in 4.0-T. The card shows an amber "N places to check" (grid: a badge; list: a button), the progress list *Check N*. *Go there* opens the editor with the playhead exactly at the hint. The editor still shows its hints in the list, as in 3.3.

### 4.0-H The editor as manual mode ✅
- What CubeCut can't read is added here by hand, since the setup by hand is gone (4.0-0).
- The editor stays for clipping by hand. It is reached from Sessions ⋮ *Open in editor* and from a *Timer not found* card (4.0-C).
- **Built 2026-11-26**; phone test in 4.0-T. The editor shows *Couldn't find the timer* at once for a video whose background scan found none (also after a restart), with the way to add solves by hand. The card's *Timer not found* goes once solves were added.

### 4.0-I Clip settings for many clips at once ✅
The owner's addition of 2026-11-26, before testing: the scramble and the extra time were per clip (viewer) or per video (editor).
- **The Clip settings button** (light blue with a gear, at the right of *Sort* / *Filter* on both tabs; hidden while ticking, so the bar's *Clip settings…* is the only one; owner, 2026-11-26/27, moved out of *⋮ → Settings*): what new videos start with, and, ticked, *Also apply to all videos now*, after the warning lines.
- **Ticked clips or ticked sessions → Clip settings…**: the same for just those. The sliders show at once (owner); the extra time changes only if one is moved, and *Keep as it is* leaves the scramble.
- **Clips with their own setting are overwritten** (owner): whole videos take it as their video setting, so every clip follows it again (no `edited`); clips of a partly ticked video are changed one by one (`edited`).
- **Exported files don't change** (owner: point it out): the window says how many are exported and that exporting again updates them.
- Old single solves are left out (their clip is their trim).
- **Built 2026-11-26**; phone test steps 39 to 44.

### 4.0-J The owner's notes before testing ✅
The owner's notes of 2026-11-26, after the first phone test step:
- **The batch as a whole:** the slim bar and the notification show "1 scanning, 3 waiting · 34%" (the share weighted by video length), not one video. It said "2 of 10 videos done" until 2026-11-27: after a second pick the owner read it as videos added that weren't picked. Each video's own progress is a thin bar on its card.
- **"It's fine" in the viewer** looks as in the editor: the amber outlined button, then a green "✓ Checked" (`ItsFineButton`, `CheckedMark`, shared).
- **A cancelled video stays in Sessions** (owner: makes sense, preferred), and its row offers **Scan again** besides *Open*. **Find solves** for ticked sessions; **Cancel all** while a batch runs (asks first; the videos stay).
- **Hold and drag** to tick sessions, as on the Clips tab.
- **A filter on the Sessions tab** (owner; the tag filters stay on the Clips tab, D7): *Not scanned*, *Timer not found*, *To check* (the last two added alongside, flagged to the owner). (Owner, 2026-11-27) *To check* covers solves to check as well as places to check: both need the same look.
- **The selection bar on the Sessions tab** (owner, after a first try): ✕, count, All/None (of what the filter shows) and **Find solves** filled; below, *Set tags…* and *Clip settings…* as light blue (tonal) buttons side by side; then, each half the width, *Delete videos* (red outline with the bin) and *Forget* (red outline), away from Find solves. Colours (owner, 2026-11-27): filled blue does the work, light blue changes things, red outline removes something; the solid red button is only in the warning window. The Clips tab's bar matches: *Export* alone on the top row, *Set tags…* and *Clip settings…*, then one full-width *Delete exported files*. A delete that can't happen says why when tapped, like the viewer's *Delete file* (owner).
- **Built 2026-11-26**; phone test steps 45 to 50.
- **Owner notes of 2026-11-27:** the editor's Setup box is gone (padding with *Clip settings*, tags with *Set tags…* in the Gallery); "Extra time" is now **Padding**, with an ⓘ; the viewer's *Delete exported file* (a tap with nothing to delete points to the editor for a find that isn't a solve); **Not a solve** next to *It's fine* in the viewer (red outline, a warning, then the solve goes; no Undo); left-over finds are never saved (DB v12 deletes the saved ones). Phone test steps 56 to 64.

### 4.0-S Faster Find solves (owner, 2026-11-27) ✅
- **Step 1, measured on the phone (2026-11-27):** the timing split in the debug *Scan report*; only the timer's area made for found timers; frames nothing needs left out ([algorithms § 2](algorithms.md#2-where-frames-come-from)). csTimer 01 106.8 → 96.9 s, QiYi 01 151.4 → 139.8 s, same results; the decoder takes two thirds of it.
- **Step 2, built (2026-11-27), not measured on the phone:** the report says which picture source was used and why (the check now tries all three moments); the QiYi tracker gets the part around the timer; the progress panel's **Copy report** tells, for every video, where its time went. **Half-second steps taking the nearest frame of the video's lower layers**: first switched off (one false solve on QiYi 01, one cut 2 frames off on flowtimer 01), both causes fixed, now on ([algorithms § 2](algorithms.md#2-where-frames-come-from)). PC check: QiYi 01 old code 21.1 s reading, new 21.4 s, so the window costs nothing; on the phone the run after step 1 was slower all over (the unchanged timer search 75 % slower), so totals can't be compared between those two runs.
- **Next, one at a time, each against all reference videos** (they change which pictures are read): the cut search starting where the running clock says the stop is (about 10 frames instead of 30 per solve); 4 s instead of 2 s steps while a found time is held (reset, scramble and solve take at least 6 s); longer steps while the timer runs with the same start (weakens the clock check and the hints, so last).
- **Step 3 (2026-11-27):** the timer of the video before is looked for first (`TimerHint`): on the phone every one of five single solves was found that way, but finding still took 15 to 20 s, so after a hint the learning no longer searches for more runs, and watching and learning read the timer's area only. The next picture made while this one is read (`PrefetchSource`): measured, switched off ([algorithms § 2](algorithms.md#2-where-frames-come-from)).
- **Phone, build 4a93095 (2026-11-27):** five single csTimer solves in a row: finding 8.5 to 10.4 s from the 2nd video on (16 to 22 s before), the batch 129 → 91 s, nothing changed in the solves. Earlier: csTimer 01 scan 106.8 → 71.6 s, QiYi 01 151.4 → 135.8 s (decoder 61 → 46 s, grey 28 → 2 s).
- **Parked** (owner agreed, 2026-11-27: testing first): with a hint, walk the video forward instead of jumping between places (2 to 3 s per short video); a second try at reading ahead with a bigger area made ahead.
- Not planned: fewer block sizes when reading, reusing a reading when the picture looks the same, halving the gap for the cut (blended frames), smaller pictures.

### 4.0-S2 Find solves: videos without a timer (owner, 2026-11-28) ✅
The owner: Find solves is the heart of the app; a video whose timer isn't found must not take minutes and look stuck. All of it in 4.0. The current search is drawn in https://claude.ai/artifact/FuyTuEpfSWfMSzXfdvMBy6 (steps F0 to F7).
- **Before (2026-11-28).** Phone, a batch of 10 (`D:\CubeCutRef\work\m0`): the three videos without a readable timer took 694 of 1134 s and gave nothing (a 30 s competition clip with a hidden Stackmat 470 s, `ref_notimer_01` 180 s, Messenger 45 s). Almost all of it is reading, not getting pictures (19 of 470 s). PC, the app's order (`ReferenceVideoTest.measuresFindingLikeTheApp`): about 500 whole pictures for each of them, against 16 to 174 for a found timer; the seven-segment rows (F4) are 70 % of the 30 s clip (0.5 s a picture on a busy picture). The phone reads about 8 to 9 times slower than the PC.
- **Order agreed:** 1 a bar that moves while looking, and the report's missing parts; 2 stop early when nothing digit-like is seen; 3 a cheaper F4; 4 the hybrid (find the place by any number that changes, final times too, at one picture a place; then make sure it runs); 5 lower limits, set from what 4 needs; 6 fewer places for short videos if still needed; 7 the Stackmat clip.
- **Step 1, built (2026-11-28):** while looking, the bar shows the share of every place the search would look at if it found nothing (`solidPlaceBudget`, `segmentPlaceBudget`); it was 0 to 10 % before. A batch weighs each video as about 20 s of looking plus 0.12 s per second of video (`scanCostSec`), not by its length alone. The *Copy report* adds *Getting ready*, the seven-segment part of finding, *Last check* and *Saving*: about 126 s of the 30 s clip and 76 s of csTimer 01 were in none of its lines.
- **Steps 5 and 3a, built (2026-11-28; owner: about twice what the hardest reference video needed):** normal digits look at 40 places at half size and 16 at full size (were 160 and 64; the hardest needed 19, none needed full size), seven segments at 68 + 20 blurred (were 120 + 40; the hardest QiYi needed 34). A video without a timer: about 124 places instead of up to 384. PC (`work/s7`): every reference video the same (normal digits also with steps 2 frames off either way, final times 75/75 both ways, QiYi 55/55, 30/30, 6/9, digital 4 4/4, camera moves on csTimer 01 25/25); the ten videos: `ref_notimer_01` 20 → 8 s and 563 → 178 pictures, Messenger 5 → 2 s, the 30 s clip 61 → 42 s (it pays for F4 on a busy picture), found videos unchanged and every solve the same.
- **Report, built (2026-11-28):** the phone's step-1 batch had 49 s, 50 s and 19 s in no line (Saving and Last check were under 0.05 s). The *Copy report* now also says *Waiting to start*, *Closing the video*, *Back to the queue*, *In none of these lines*, the battery's temperature at the start and the end and the worst heat status (no permission needed), and the build in its first line (`BuildConfig.COMMIT`, "+" = uncommitted changes).
- **Phone after the limits (build 667156b):** `ref_notimer_01` 180 → 98 s, Messenger 45 → 25 s, the 30 s clip 470 → 389 s, of which F4 349 s; no gap in the report any more; heat none or light. Found videos were slower than in the first run with the same pictures: the phone's speed varies, so runs are compared by pictures and shares.
- **Step 3b, a cheaper F4, built (2026-11-28; owner: "up to you", before D):** a profile showed reading the chained rows is 85 to 95 % of F4 (23 leans × every blob × 13 shapes). The same arithmetic done faster (bit-for-bit the same rows, −13 %), leans tried coarse-to-fine (the same rows worth checking, −25 to −40 %), places at least 1.5 s apart. A cut-off on the first leans was measured and dropped: real rows scored as low as noise. PC (`work/s9`): the 30 s clip 61 s at the start of the day → 42 s with the limits → 16 s; `ref_notimer_01` 20 → 6 s; the QiYis found the same, scanned 55/55, 30/30, 6/9; digital 4 4/4; every solve of the ten the same.
- **Phone, build da3b499 (2026-11-28):** the 30 s clip 389 → 85 s (seven segments 349 → 42 s), `ref_notimer_01` 98 → 52 s, Messenger 25 → 15 s, single solves 12 to 25 s, with the phone warm ("moderate"). But csTimer 01 took 1239 s: the decoder failed 45 s in, with no message, and the old way read the rest; and 153 s were in no line.
- **Found and built (2026-11-28):** the parts of the report are timed with a clock that stops while the phone sleeps, "Took" with one that doesn't: every gap was the phone **asleep**, the scan standing still (nothing kept the processor awake). The queue now holds a wake lock while it runs (owner: yes; [ADR-0019](adr/0019-keep-the-processor-awake-while-scanning.md)), and the report says *Phone asleep N s*. A failed decoder is started again (twice at most) before the old way takes over (not asked; flagged), and the report names the error.
- **Phone, build 4ea228c (2026-11-28), screen off:** no time asleep and no gap; 814 s for the ten (1134 in the first run): the 30 s clip 155 s, `ref_notimer_01` 106 s, csTimer 01 110 s. With the screen off the same work took about twice as long as with it on (Android gives a background app slower cores); not in CubeCut's hands.
- **Step D, built (2026-11-28):** F4 stops when no row was worth checking in its first 20 places (twice the latest first row of a real display, place 10). PC (`work/s10`): `ref_notimer_01` 563 pictures in the morning → 110, Messenger 494 → 110; the QiYis, digital 4 and every solve of the ten the same.
- **Phone, build cf27dcf (2026-11-28):** 728 s for the ten (1134 in the first run): the 30 s clip 71 s (470 in the first run), `ref_notimer_01` 21 s (180), csTimer 01 83 s. digital 1 and the single solves read the same pictures but took 2 to 3 times as long as in the first run; the report now says how long the screen was off.
- **Step 4, the hybrid, built (2026-11-28) as "the rest of a run around its first numbers":** only the first picture of a place is read whole (see [algorithms § 3](algorithms.md#3-reading-the-timer)). PC (`work/s11`): every reference video the same at exact and shifted steps, final times 75/75, camera moves 25/25, QiYi and digital 4 the same, every solve of the ten and of the single clips the same; whole pictures while finding 30 to 55 % fewer. Finding a spot by final times first was not needed for this: a timer that hides its running time still shows its numbers in every first picture.
- **Phone, build a341be9 (2026-11-29), screen on, phone cool:** 490 s for the ten (1134 in the first run, 728 in the last). The 30 s clip 82 s, `ref_notimer_01` 24 s, Messenger 10 s: the three videos without a readable timer 116 of 490 s (694 of 1134 in the first run). The single solves and digital 1 read the same pictures as in the last run in a third of the time: the last run's slow videos were the phone's state (the screen going off fits), not the code. Against the first run, the found videos' *Finding the timer* is the same or about 10 % slower; on the PC the hybrid takes 20 % of the reading time off QiYi 01 and digital 1 only (5.3 → 4.0 s, 6.1 → 5.0 s), less than the phone's own variation. **Done (owner, 2026-11-29):** A (fewer places for short videos) not needed; C (the Stackmat clip) became 4.0-L.

### 4.0-L A timer held up at the end: competition videos (owner, 2026-11-29) ✅
In a competition video the timer (a Stackmat) is small and behind your hands while you solve; afterwards you pick up the phone and hold it over the display. Mostly one solve per video (a disclaimer about it comes later, with the other disclaimers; not yet). Owner: no *Competition* tag shortcut; it runs for every video, only when nothing else was found. **Built (2026-11-29, `EndDisplay.kt`):** the time is read in the last 3 s with the seven-segment reader at half size, at least 2 pictures agreeing, minutes too; where the solve ended is where the still picture of the solve first changed for good. The solve was always marked to check (`END_NOTE`); owner, 2026-11-29: not any more, the note only gives the clip its extra 4 s. PC, 12 competition videos (`D:\CubeCutRef\competition`, 11 new + the 30 s clip): 9 times right, 0 wrong, the end of the solve within 1 s of where the hands went to the timer; nothing found in any other video. Not read: a display whose unlit segments are nearly as dark as the lit ones at that angle, a very sharp one, and another Stackmat model at a slant ([algorithms § 3](algorithms.md#3-reading-the-timer)). Owner, the same day: such a clip starts 4 s earlier than its padding (about the time to show the display; assumed shown as soon as possible), and the video's place becomes *Competition* when empty; catches told: it only changes clips without the scramble, covers a late end up to about 6.5 s, and signing first can make it later. **Phone, build 1090f67 (2026-11-29):** the same 9 of 12 as the PC, nothing wrong; but 2298 s for the 12 (82 to 325 s each) and the phone 33 → 41 °C: nearly all of it the usual search failing on the patterned mat before the end was looked at (4 to 34 s). The clips didn't show the display: they were cut at the guessed end of the solve. **Owner, then:** the cut is where the time is shown (the clip ends on the display plus padding), the 4 s go before; the end is looked at first, and taken first when the video is at most the time read + 60 s (not a fixed length: a 5x5 solve alone can be over 2 minutes); the catches go into the disclaimers below. Next: the owner's phone test; more competition videos in the test rounds; videos where the score sheet is signed first.

### Disclaimers to write (owner, 2026-11-29) 🔶
**Owner, 2026-12-03:** first the ideal set-ups, as an animated guide; each caveat below shows where its case comes up, not in the guide. **Built (2026-12-03, `FilmingGuide.kt`):** *How to film*, three pages (timer app on a screen, timer on the desk, competition solve), each a looping drawing made in code and two or three lines of a few words (owner: long text gets skipped). It opens by itself on the first launch (also the first after updating), then from the ⓘ next to *Import video* and from the editor's *Couldn't find the timer*. Prototype: an HTML page, three rounds of the owner's notes (other screen apps depend on the font; a tablet or phone screen is fine; the competition camera across the table, brought close and turned 180°; "camera", not "phone"). Changed when it was built (owner OK, 2026-12-03): the size line says "3 mm+ in the preview" (24 px of a 1920-pixel picture is about 2 mm on a camera's screen), and the desk page says "QiYi works best. Stackmat, GAN: should also work." (owner; only QiYis were tested on the desk). **The second caveat** (shown late) is `ShownLateNote`: over the padding of a solve read at the end whose clip leaves the scramble out, in the viewer and the Edit window. Owner, 2026-12-03: a question without a reason (late can be signing, celebrating, anything), *Did the clip start before your solve?*, and over the video like a pop-up: `ClipViewer.asksStart`, 2.5 s after the clip's first picture, *Yes* saves it as checked (`markCutReviewed`, so a re-scan leaves it alone), *No* says to add padding before with *Show padding* (opens the sheet there), and the clip's own padding ends it too; asked until answered, not for a solve that needs a check for another reason, not on every clip while choosing clips to export (owner, same day: one warning instead): *Export N clips?* says how many ticked competition clips are still open (`mayStartLate`, not those that need a check for another reason), and *Watch them* opens just those in the viewer, where the question is asked below the tick and the scramble; a clip answered *Yes* or given its own padding drops out. Owner, 2026-12-04: the window also counts ticked clips that still need a check (a misread competition time, 13.609 read as 3.609, is flagged and skipped by the question), and *Watch them* opens those too; no warning on the viewer's own *Export* (you are watching the clip there). **The last caveat** (owner: keep it, visible but discreet): *CubeCut can miss a solve or misread a time. Some timers aren't read.* under the editor's last solve and in its *Solve cards* ⓘ, and *CubeCut can still miss or misread a solve.* under the dots of *How to film*. The others below: not placed yet. **Dropped (owner, 2026-12-03):** a short video of two or three quick solves ending with a seven-segment timer held up close being taken as a competition video (only its last solve found), and a competition video filmed from more than a minute before the solve taking longer to scan (the usual search first, about 1½–2 minutes on the owner's phone; the result is the same). Both stay in [known-issues](known-issues.md).
- **Competition videos:** mostly one solve per video. Show the timer to the camera as soon as you can after the solve, and keep it there for a second or two before you stop recording; the clip ends there.
- If you wait longer before showing it (signing the score sheet), a clip without the scramble may miss the start of the solve. It isn't marked to check (owner, 2026-11-29): look at it once if you leave the scramble out.
- (Owner, 2026-11-30) **Before you export a competition solve:** its cut can be too late, so the clip may not start at the start of the solve. Fix it with the padding before the solve; *Up to the start of the video* lets it go past 8 s. With the scramble included, the clip already starts at 0:00.
- Some displays aren't read (unlit segments nearly as dark as lit ones at an angle, very sharp close-ups, some timer models): add the solve by hand. (Placed, see above.)

### 4.0-M The owner's notes after using it (2026-11-30) ✅
- **Event instead of Puzzle and Solve type:** one tag, so *3x3* and *3x3 OH* are two groups, and a relay isn't tied to one puzzle. Choices: 3x3, 3x3 OH, 3x3 BLD, 2x2, 4x4 to 7x7, Megaminx, Pyraminx, Skewb, Square-1, Clock, FTO, Relay, PLL attack, or *Other* typed. Stored in the `puzzle` columns; DB v13 and old backups turn a puzzle and a type into an event (`eventOf`, `clipEventOf`: "3x3" + "OH" → "3x3 OH", Normal is left out), so every clip shows what it showed. The logo is the puzzle's the event starts with (`logoPuzzle`; Relay and other names a plain cube). *Group by Puzzle* is *Group by Event*; the solve type's filter is gone. Owner: convert, not drop (3.3 users have tags); "Event" kept (cubers say it at home too).
- **Icons:** *Set tags…* has a tag, *Clip settings…* the gear, on both selection bars (`SettingButton`, `TagIcon`).
- **The viewer's tags** are a button right under the clip's title ("3x3 OH · GAN 12 · Competition", or *Add tags*), with the tag icon; a tap opens the tag window. They were under *Solve*, which the owner didn't find; *Solve* now holds the penalty only.
- **Before the solve past 8 s:** the switch *Up to the start of the video* under *Before* (the viewer and the editor's Edit window only, owner: not in *Clip settings* for many clips, each clip has its own room). On, the slider goes to the start of the video with − / + for 0.5 s; off, more than 8 s goes back to 8. For a timer shown late (a score sheet signed first). Nothing new is stored: the switch is on while Before is over 8 s.
- **Select all per group:** while ticking, each group heading has *Select all* / *Unselect*, on both tabs; it also ticks the clips of a folded group (its heading says how many).
- **Built 2026-11-30**; phone test steps 105 to 118.

### 4.0-N When a search is no longer worth going on (owner, 2026-11-30) ✅
The owner's big batch: about a third *Timer not found*, and those took most of its time; about 90 % of them showed a timer the owner found clear (reading those better is parked until the owner can share such videos). Owner: a smart way to stop a search once going on isn't worth it; measure first.
- **Built (2026-11-30): the search log** (`SearchLog.kt`), debug builds only; it changes nothing in the search. For every place each search looks at: the work so far (seconds, pictures) and what it saw there (normal digits: the numbers in the first picture, in how many of the 4 pictures, the longest chain rising with the clock, runs; seven segments: rows, rows worth checking, the best likeness, grids checked, how many pictures one rose, final-time readings, the rows' time), the end check, the final-times checks and learning, and which stage and place found the timer. (2026-12-02) `sights` lines: the numbers each place added for the final-times search. The phone keeps it for every video (`SearchLogFile`) and *Save log* in the progress panel saves it; the PC writes the same for the reference videos (`ReferenceVideoTest.logsTheSearchLikeTheApp`). `D:\CubeCutRef\tools\searchlog.py` reads both: how many long searches end with a timer, where timers are found, what a stop rule would have saved and lost.
- Work is counted in places and pictures as well as seconds: the same video took 2 to 3 times as long on a warm phone.
- **PC, 33 videos (2026-11-30, `D:\CubeCutRef\work\searchlog\pc-20261130-1328.txt`):** 28 found, 5 not. Every found timer within 11 s of work (normal digits at half size by place 19 of 40, by final times after place 16, seven segments at places 3, 19 and 34, digital 4 by final times after the whole search). The 3 unread competition videos took 21 to 31 s, 60 to 70 % of it the seven-segment search; in them no grid ever rose with the clock for 2 pictures and nothing read as a final time, while every found seven-segment timer had a final-time reading by place 3. A rule "stop the seven-segment search at place 10 when neither was seen" halves those 3 (to 10 to 15 s) and loses none of the 28; too few videos to choose it on: the phone log decides.
- **Phone, the owner's batch of 163 videos (2026-12-01, build 5cc733c, `D:\CubeCutRef\CubeCut-search-log-5cc733c-2026-12-01-0752.txt`):** 15300 s in all. 52 not found (all with a timer, owner; the competition ones held up at the end) took 11700 s: seven segments 7800 s, normal digits 3300 s (full size 1900 s, which found nothing in the batch), the end 260 s. Found: 34 at the end, 64 where the video before's timer was (places 3 to 31), 7 seven-segment ones the same way, 5 QiYis by the seven-segment search (places 3 to 25, after 36 to 67 s of normal-digit search), 1 at half size (place 11). Of the searches past 100 s, 0 of 40 found a timer; past 60 s, 2 of 49. Picture limits lose found timers (150: 6, 250: 3).
- **Built (2026-12-01): the seven-segment search stops at place 10 without a sign of a timer** ([algorithms §3](algorithms.md#3-reading-the-timer)): on the batch it saves about 5500 s and loses none.
- **Temporary (2026-12-01, owner), debug builds only:** *Share N videos (test builds)* in the Sessions tab's selection bar opens Android's share window with the ticked videos' files, to send the videos whose timer wasn't found to the PC. Removed at 4.0-Z (2026-12-04).
- **Why the 52 weren't read (2026-12-01, the owner's videos in `D:\CubeCutRef\notfound`, sorted in `classes.txt`):** A 17 held up close at the end and not read (5 of them another Stackmat model, with *SAVE*), B 4 held up a few seconds before the end, C 20 + 2 never held up (the Stackmat small on the mat), D 6 short clips of the owner's screen timer (seen running, digits not learned), E 3 edited videos of several solves. Owner: only A and B, mostly A; C, D and E are out. **A wrong time:** `20260919_155054` was read 41.520 (47.520 by the results card in *My movie 13*); on the PC also 00.700 (58.700) and 13.00 (13.609) in group A. Causes seen: of two overlapping reads the taller is kept (its grid a little high: the 7 loses its top bar); a digit missing from the first row ("652" of 6.520, while all four are clean blobs), and a grid needs 4; thin slanted digits read with a likeness under END_ROW_WORTH. **Built (2026-12-01):** reads that disagree give nothing (`END_CLEAR`, 3f855fd), and a row of 3 digits is read too (`gridsThrough`): group A 2 of 14 right (15.416, 1:03.430), 0 wrong; competition 9 of 12, 0 wrong; every other video nothing. Next for group A: thin slanted digits (rows judged under 0.72 though every digit is a clean blob: the row likeness, not the threshold; lowering it read a wrong time) and the other Stackmat model (segments in separate bars).
- **Phone, the same 163 videos with the seven-segment stop (2026-12-02, build ee34920, `D:\CubeCutRef\CubeCut-search-log-ee34920-2026-12-02-0742.txt`):** 15300 → 9570 s, the same solves in all 163. The 52 not-found 11730 → 6150 s, seven segments 7780 → 2240 s. Left: `20261121_154851` (523 s: a mat row rose for 2 pictures at place 9, so it searched on), and the normal-digit search on the not-found videos (half size 1480 s, full size 1910 s).
- **Built (2026-12-02, owner): two times read at the end** give the longest, marked to check (`END_UNSURE_NOTE`, 87b28ca): group A 4 of 14 right, 1 wrong but marked, none wrong unmarked; competition 9 of 12, all sure.
- **Built (2026-12-02, owner): the normal-digit search gives up after 30 places without a running number or a clue of a timer that hides its running time** ([algorithms §3](algorithms.md#3-reading-the-timer)): about 1800 s on the batch, none lost; PC, 33 videos: the same timers at the same places. First built (afb1c2d) for videos whose camera moved at the end, after 15 places (about 2650 s); dropped, as home videos end with the phone picked up too. **Phone** (build 8b568ea, `D:\CubeCutRef\CubeCut-search-log-8b568ea-2026-12-02-1648.txt`, the same 163 videos): the 52 not-found ones 6153 → 5203 s, their normal-digit search 3534 → 2088 s (71 → 31 s a video, the middle one); 48 of the 50 still not found stopped at 30 places; no timer lost, 2 more read at the end (3c1784c). The whole batch took longer (9570 → 10658 s) because the phone was slower all through: the found videos, which this doesn't touch, took 1.6 times as long in every stage (screen on half the time, up to 38 °C). Stopping every video at 15 (2750 s) lost csTimer digital 1 and whole seconds on the PC.
- **Built (2026-12-02): group A's thin slanted digits** ([algorithms §3](algorithms.md#3-reading-the-timer)): the display's row took in the Stackmat's power button; a row's end piece too wide to be a digit is now left out (end reader only). Group A 4 → 8 of 14 right, 143409 13.605 to check (was 13.00); competition 9 → 10 of 12, 0 wrong; all other times together can make a time unsure; 0.000 is no time. Left in group A: the *SAVE* model (4), 18.286 (blurred).
- **Built (2026-12-02, owner: the G4 is common at competitions up to 2026): the Stackmat G4 (*SAVE*)** ([algorithms §3](algorithms.md#3-reading-the-timer)): its digits sit on an arch; when nothing is read straight in the last second, the pictures are read made straight for 3 bends. Its 5 videos: 4 right (2 to check), 13.072 read 17.077 (to check); nothing else read anywhere; a video without a display 0.3 s more on the PC.
- **Built (2026-12-02): group B, a timer held up a few seconds before the end** ([algorithms §3](algorithms.md#3-reading-the-timer)): when nothing is read in the last second, the stretch where the camera kept moving (up to 6 s back) is read too. Group B 4 of 4; also 20.626 (`20261121_170308`) and 48.574 (`20260919_154516`); nothing read anywhere else. Left of the not-found videos with a time held up: 18.286 (blurred), `20260919_183352` (unlit segments).

### 4.0-T Phone test and test rounds ✅
- First, one numbered phone test list for 4.0-0 to 4.0-H, grouped by phase: given to the owner on 2026-11-26 and kept in `D:\CubeCutRef\v4.0-phone-test.md` (54 steps).
- Then the owner imports batches of videos and puts the ones that didn't work in `D:\CubeCutRef`. Claude finds out why (answer first), and the fixes follow as separate commits. Each round starts a new thread: `Test round: <files and what happened>`.
- The scan, the reader and `computeClips` change only in these rounds, and are checked against the known-good footage ([algorithms §8](algorithms.md#8-reference-measurements)).
- The first thing to measure is whether the finder trusts a timer it sees for only one solve.

### 4.0-K Groups and the time filter ✅
The owner's notes of 2026-11-27, wanted in 4.0. *Sort → Group by* None / Session / Puzzle (Event since 4.0-M) / Time on the Clips tab;
 *Group by month* in the Sessions *Sort* menu. Headings fold on a tap (remembered). Time bands by the size of the time, one rule for every puzzle (1 s below 20 s, 5 s below 1:00, 10 s below 2:00, then 1 min). *Filter → Faster than [__] s*. Also: *Type* became *Solve type*, a clip's tag window says the place is set per session, the progress bar counts what is left. Not asked, flagged: *Clear all* didn't clear the 4.0 filters (new only, cube, place, penalty) and didn't count them; it does now. (Owner, 2026-11-29) *Fold all* / *Open all* at the right of the line under *Clip settings*, only while grouped.

### 4.0-Z Release 4.0 🔶
- Done (2026-12-04): removed the temporary *Share N videos (test builds)* button (4.0-N, `shareVideos`); `versionName` 4.0.0, `versionCode` 8; the CHANGELOG's `[Unreleased]` is `[4.0.0] - 2026-12-04`. Phone test passed (owner, 2026-12-04; the emulator pass and the owner's phone list are in `D:\CubeCutRef\v4.0-phone-test.md`).
- Left: the owner builds the signed APK and checks it (About says *Version 4.0.0* without "test build"; no *Scan report* or *Save log*; *Copy report* still there), the PRs `dev-v4.0.0 → dev → main`, the tag `v4.0.0`, a GitHub Release with the APK. Then this v4.0 section is deleted.

---

## Parked: clips in every scenario (owner, 2026-11-28)
Tabled for after 4.0. CubeCut works very well on the owner's videos; a rough try on other people's videos was not promising. No single signal is foolproof, so the idea is several, cross-checked: a solve two signals agree on is trusted, one only one signal sees is flagged.
- **The timer's own record:** a csTimer session export (times and when each ended; CubeCut already reads its CSV for test keys), later Bluetooth smart timers. Exact; the scan then only has to find where each known time is.
- **Reading the display:** what CubeCut does now.
- **The solve itself, no timer needed:** sound (turning clicks, the Stackmat slap), motion (a burst of hand movement), the cube (mixed colours before, one colour per face after). Start and end within a fraction of a second, not the official time.
- Estimated cost (not measured): sound about 0.5 to 1 s per minute of video, motion 10 to 20 % on top of today's scan, colours a few frames per solve. Suggested order: times import, then a sound prototype on the competition clip.
- **Planned (owner, 2026-11-28): the first test round after the speed work (4.0-S2) is other people's videos**, to see why they fail (timer kind, font, angle, covered). That decides whether better readers are enough or the signals above are needed.

- **Home sessions with the timer held up after each solve** (owner, 2026-12-03: hold off, for a later build). Like a competition video, but several times in one session: after the usual search finds no running timer and the time at the end doesn't fit one solve, look back through the whole video for each time the camera is brought close and read the display there. Estimate from the owner's phone log (not measured): about 1½ to 3½ minutes more per 10 minutes of such a video (one pass to find the moments, about 5 s per minute of video; about 0.12 s per picture to read each one, a G4 about 3x more); other videos pay nothing. Needs a test video of 5 or 6 solves filmed that way.

## Deferred earlier (not planned)
- Keep every export copy. Both delete buttons would then need to delete all copies.
- A "too short" time check. Rejected, because some solvers get very short times.
- Remember deleted cuts, so a re-scan can't bring them back.
- Permanent cut ids.
- Large-gallery speed: `canOpen` runs on every resume, and the editor list isn't lazy.
- Splitting `Gallery.kt` and `EditorScreen`.
- TalkBack labels and 48 dp touch targets.
- An exact (re-encoding) export option.
- A cropped ORB search near the last position (declined).
