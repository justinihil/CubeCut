# Algorithms

The behaviour that is hard to see from reading the code alone, plus the numbers it was tuned against. Constants are named so you can find them; their **values live in the code**, and the code wins if this page disagrees with it.

Contents:
1. Finding solves
2. Where frames come from
3. Reading the timer
4. Learning a timer (setup by hand, removed in 4.0)
5. Clips
6. Viewer still-to-video handover
7. Tuning map
8. Reference measurements

---

## 1. Finding solves

Entry point: *Find solves* calls `analyzeByItself` (`AutoScan.kt`). It finds the timer ([§ 3](#3-reading-the-timer)), then scans it. A scan only needs "the time shown at second t" (or nothing when unreadable), so its decision logic is tested without a phone. There are three scans, for the three kinds of timer:
- **a timer that shows its running time** (solid digits): `scanFoundTimer` (`FinderScan.kt`);
- **a seven-segment timer**: the same scan, through `SegmentTracker.scanSegments`;
- **a timer found by its final times** (running time hidden or in whole seconds): `scanHeldTimer` (`HeldScan.kt`);
- (4.0-L) **a timer held up to the camera at the end** (competition videos): no scan; `findEndDisplay` (`EndDisplay.kt`) gives one solve. It is looked for first, and taken first when the video is about one solve long; else only when nothing else was found ([§ 3](#3-reading-the-timer), *A timer held up at the end*).

All three share the idea and the steps at the top of `FinderScan.kt`. Until 4.0-0 they also had a fourth scan, for a timer set up by hand (`SolveAnalyzer`), from which these steps come:
1. **Coarse scan.** Read every `SCAN_STEP` (0.5 s). The step widens to `ZERO_STEP` (2 s) while the display shows zero, and to `HOLD_STEP` (2 s) while it still shows an already-found time. An unreadable frame keeps the 0.5 s step.
2. **Stopped timer.** The same time on at least `MIN_AGREE` (2) of the last `RECENT_N` (6) readable reads, within `AGREE_WINDOW_SEC` (6 s). A running timer never agrees with itself.
3. **Vote.** Read `LOCK_SEC` (3 s) more at 0.5 s steps. The time read most often wins; the running time before it can overrule that (start to now must fit). Under 60 % agreement adds the note "time not steady … check it".
4. **First frame.** Walk back in `COARSE_BACK_STEP` (0.5 s) steps to the nearest picture that shows something else, never more than `BACK_MAX_SEC` (4 s); then every frame of that gap ([§ 3](#3-reading-the-timer), *Scanning a found timer*). The result is `stopSec`: **the cut**.
5. **Left-over.** A time already on the display when the video starts (no earlier frame differs, within the first second) is switched off with a note starting `LEFTOVER_NOTE_START`. `isLeftover()` identifies it. Since 4.0 the app drops it before saving (`withoutLeftovers`, owner 2026-11-27: "almost certainly not a solve"); only the scan report still counts it. The clip maths still skips one like a deleted cut.

Cancellation: `isCancelled` is polled before every read and throws `ScanCancelled`. `ScanResult.readableFraction` below 25 % triggers the amber "timer hard to read" note.

### Checks after a scan

`checkCuts` (`RescanMerge.kt`) looks at the real solves in time order, skipping left-overs. It flags **both** solves of a pair:

| Check | Condition |
|---|---|
| **too close** | `computeClips` made no clip for the solve, because it ends less than 1 s after the previous clip |
| **overlap** | `stop − time < previous stop − SLACK_SEC` |
| **too fast** | Ends less than `MIN_SOLVE_CYCLE_SEC` (6 s) after the previous solve. Only reported when the pair has no other reason. |

A cut marked `reviewed` is not flagged again, except for "no clip". `CutItem.noteNeedsCheck()` and the warnings together decide "needs a check" everywhere: editor filter, status count, Gallery tag and timeline amber marker.

### Re-scan merge
`mergeRescan` matches found solves against saved cuts by overlapping **solve spans** (`stop − time` to `stop`). The slack is `SLACK_SEC` (0.3 s), or `SLACK_UNKNOWN_SEC` (1.5 s) when a time is unknown. The scramble is never used, because a missed solve can sit inside the next solve's scramble.

| Saved cut | What happens on re-scan |
|---|---|
| `edited` or exported | Kept as it is |
| Untouched | Takes the found values |
| Unmatched found solve | Added |
| Untouched and not found again | Kept, with `NOT_FOUND_AGAIN_NOTE` |

Deleted cuts leave no trace, so a re-scan can bring one back. That was a deliberate choice. Rationale: [ADR-0013](adr/0013-rescan-merge-keeps-user-edits.md).

## 2. Where frames come from

`GraySource.gray(t)` returns the whole upright grey picture as a `GrayPic` (plain bytes). Since 4.0-0 the app has no OpenCV; the grey values are worked out as OpenCV did (the same brightness weights, the same rounding, the same 16–235 stretch), so the readers see the same pictures as before. `openFrameSource` returns an `AutoSource`:

- **`CodecSource`**: one `MediaCodec` decoder that keeps running, with no surface. It reads the Y plane via `getOutputImage`, honouring the crop and stride, with no Bitmap.
  - It only jumps when the target is behind the decoder or more than `SEEK_PAYS_OFF_US` (0.3 s) ahead. A second extractor (`probe`) finds the keyframe.
  - Limited-range video (16–235) is stretched to 0–255.
  - The rotation tag is not applied by the decoder, so the picture is rotated here.
- **`RetrieverSource`**: `MediaMetadataRetriever.getFrameAtTime(OPTION_CLOSEST)`. It works everywhere but takes about 250 ms per read. It is the fallback and is also used by `calibrate`.
- **`calibrate`**: at 50 %, then 30 %, then 70 % of the video, it takes the first frame with detail (std-dev ≥ 10) and compares the two sources.
  - Both frames are shrunk to 96×96 by averaging (`CHECK_SIZE`) and compared by normalised correlation, at each of the 4 rotations.
  - It needs a match of at least 0.85 (`CHECK_MATCH`), which also settles the rotation.
  - If the check fails, the decoder throws, or it stalls for about 4 s, the scan switches to `RetrieverSource` for good.
  - Logcat tag `CubeCut`, lines starting `Frame source:`, say which source is used and why.

**Faster pictures (4.0, owner 2026-11-27).** Measured before on the phone: csTimer 01 spent 86.7 of its 106.8 s scan getting 3036 pictures (28 ms each), against 6.5 ms reading each. Two changes, neither of which changes a picture the readers see (`GrayPixelsTest` checks the pixels against the pre-4.0 code):
- **Only what is read is made.** The phone's videos are stored on their side (rotation tag −90), so every picture was stretched (2 million pixels) into one array and turned into a second. Now the decoder's plane is stretched and turned in one pass, in 64-pixel tiles (`uprightPart`, `GrayPixels.kt`), and a scan of a found timer (csTimer, phone apps, flowtimer, final times) asks for the timer's area only (`PicAt.area` → `GraySource.grayArea` → `AreaPic`): a few percent of the picture. The seven-segment tracker still takes whole pictures (its searches reach past the timer), made in the same one pass.
- **Frames nothing needs are left out** (`isDroppable`, `LEAVE_OUT_FRAMES`). The phone's HEVC is stored in four temporal layers (keyframe every 0.95 s); its top layer's non-reference frames (NAL type 2, TSA_N), 31 to 40 % of all frames in the reference videos, are never used to decode another frame. One before the frame asked for is not sent to the decoder at all. H.264: frames with `nal_ref_idc` 0. A frame's length now also comes from the frames sent in (`noteInput`), since the frames that come out are no longer next to each other.
- The debug *Scan report* says where the time went: `Pictures while scanning: decoder … s (N frames, M left out, J jumps), grey … s` (`FrameStats`).
- **Measured on the owner's phone** (2026-11-27, after the two changes above): csTimer 01 scan 96.9 s (was 106.8 s), of it decoder 63.6 s for 40,759 frames, grey 4.7 s, reading 28.4 s; QiYi 01 scan 139.8 s (was 151.4 s), decoder 61.3 s, grey 28.1 s (whole pictures), reading about 50 s. Same results. So the decoder is what takes the time.
- **Steps take the nearest cheap frame** (`STEPS_NEAR`; `GraySource.setNear`, `nearLayerFor`). In the phone's video a group of 8 frames has layers 0 3 2 3 1 3 2 3, and a frame is decoded from frames of its own layer and below only. A half-second step of the scan (`scanFoundTimer`, also for seven segments) may take the nearest frame of the lowest layers that come at least every `NEAR_GAP_US` (70 ms): layers 0–1 at 60 fps (every 4th frame), 0–2 at 30 fps (every 2nd); so a step lands at most a frame or two off, and the decoder does about half the work. The frame-by-frame searches (the cut, and whether the timer ran up to it) switch it off (`exact`), and the decoder then starts again from a keyframe with every layer if frames were left out (`holes`). The clock goes by the real time of a picture when a step landed on another frame (`shownTime`); an exact step keeps the second asked for, as before (a 4 ms difference once turned a "reset" hint of QiYi 03 into "ran"). Timers found by their final times (`scanHeldTimer`) read pictures closer together and keep the exact frames. Checked: `FinderScanTest.nearbyFramesForTheSteps_giveTheSameCuts` (steps 1 and 2 frames early and late), and every reference video with its steps 2 frames off (1 at 30 fps) in `ReferenceVideoTest` (`CUBECUT_REF_NEAR`, 2026-11-27). The first try found every solve, but two things got worse, and both came from rules that a step a frame or two off exposed:
  - **QiYi 01, steps 2 frames late: one false solve** (`12.898` at 23:40.53, next to the real `13.440`). A QiYi's digits ghost while they change and read as 8s; two steps of one solve both read `12.898` while it ran (12.2 and 12.7), which looked like a stopped time, and the vote's clock (which accepts ±0.75 s) chose it over `13.440`. A stopped time can't show before start + time: the clock now never chooses a time first seen more than `TOO_EARLY_SEC` (0.3 s) too early (`FinderScanTest.blurredDecimals_ghostDigitsReadTwice_areNotChosenByTheClock`). This guards exact steps too.
  - **Flowtimer 01, steps 2 frames early: one cut 2 frames late.** The step after a stop showed flowtimer's own wrong number for a moment (11.146 before 10.937) from 2 frames earlier, and the frame-by-frame search began one frame before the time asked for, not before that picture: the first frame of 10.937 was never read. It now begins and ends at the pictures' real times.
  - **After both fixes** (2026-11-27): with exact steps every reference video gives the same results and reads as before; with its steps 2 frames late and early (1 at 30 fps) every one is as good or better (QiYi 01 55/55 no false; flowtimer 01 16 of 16 on the frame; csTimer 02 25 of 25 on the frame, 24 with exact steps; QiYi 03 7 of 9, 6 with exact steps). So it is on.
- **The seven-segment tracker gets the part around the timer** (`SegmentGrid.lookArea`: the last six digits plus `LOOK_MARGIN` 2.6 digit heights) as a window onto the frame (`GrayPic.ox` …). Its pixel lookup (`between`) clamps to the frame as before and notes a pixel the window doesn't have (`outside`); the tracker then looks at the whole picture again (`wholeAgain` in the report), so a read is always the same as from the whole picture.
- **Which source** is in the report: `Picture source: fast (MediaCodec), turned 90°; steps read layers 0-1 of 0-3 (up to 34 ms from the time)`, or `SLOW … : why` (`GraySource.note`). The owner's run of csTimer 01 on 2026-11-27 took 604 s at 193 ms a picture: the slow source, for a reason not known then. The check that picks the fast source gave up at the first moment that didn't match well enough; it now tries all three moments (50, 30, 70 %).

**Reading while the decoder works** (`PrefetchSource`, 4.0): **built, switched off** (`READ_AHEAD = false`). During a scan of a found timer (`setAhead`), the picture the scan most likely asks for next (half a second on during its steps, the next frame frame by frame) is made on a second thread while the current one is read. Only that thread uses the source, so every picture is made as before; one made ahead is handed out only when it was made for the same microsecond, the same mode (`setNear`) and an area holding the one asked for, and `lastFrameSec` stays that of the picture handed out (`PrefetchSourceTest`: 3000 random requests, and a scan, the same with and without). The report says how many were ready (`read ahead: N ready, M not asked for`). Measured on the owner's phone (2026-11-27): csTimer 01 scan 71.6 → 69.0 s, but QiYi 01 135.8 → 189.3 s. The decoder slowed next to the reading (csTimer 39.6 → 57.1 s of decoding: they share the processor and the memory), and the QiYi tracker asked 1418 times for another area than the one made ahead, after which the decoder went back to a keyframe for the same frame (1322 jumps, 844 before). Also a half-second step can land a frame differently when the decoder has decoded further ahead (its lookahead is then in the other mode), so the results were not exactly those without it (QiYi "7 updated"). A version that makes a bigger area ahead could fix the second; the first limits what it can win.

**When the decoder fails** (4.0, owner's phone 2026-11-28: 45 s into a 21 min video, with no message; the old way then took 1057 s instead of about 100): a new decoder is started in its place, with the same turn and counts, at most twice a video (`DECODER_RESTARTS`); only then does `MediaMetadataRetriever` take over. The report names the error's kind and where the decoder was started again.

**Tried and removed:** scanning in 2–3 parallel pieces gave no gain (105 s vs 107 s), because the hardware decoder is the bottleneck. (That was measured with `MediaMetadataRetriever`, before `CodecSource`.)

## 3. Reading the timer

Until 4.0-0 a timer could also be **set up by hand**: four dots around the display and its time typed in, then an ORB shape finder followed the display and a seven-segment reader read its cells (`TimerReader.kt`, `DisplayReaders.kt`). That way was the backup from 3.3-C ([ADR-0017](adr/0017-finder-first-setup-by-hand-as-backup.md)) and is gone; what CubeCut can't read is added by hand in the editor. Its measurements stay in [§ 8](#8-reference-measurements).

**Solid digits** (csTimer, phone apps; `SolidDigits.kt`, 3.3-C). A reader that needs no display position. *Find solves* uses it first on every video (`analyzeByItself` in `AutoScan.kt`).
1. Black-and-white by comparing each pixel with the average around it (`SEARCH_BLOCKS`, three sizes), for light and dark digits.
2. Joined blobs of digit size are chained into rows: neighbours at most 0.75 digit heights apart, or 1.2 when a point or colon stands between them (fixed-width fonts); a row needs exactly one decimal point, and may have one colon before it (`1:04.42`).
   A **colon** is two dots of about the same size above each other, between 0.25 and 0.8 digit heights apart (`markBetween`). It may stand on the line or halfway up. Minutes have one or two digits, seconds after a colon two, below 60. A time with a colon but no decimals (a clock) isn't read. Hours aren't read.
3. The row's slope is undone, and each blob is scaled to 24 × 28 and compared with example digits. **All digits of a row lean the same way**, so the lean that suits the whole row counts.
4. `pickRow`: the reading most block sizes agree on.

The examples come from 12 open fonts, or only from the video itself once all ten digits were learned ([ADR-0016](adr/0016-find-the-timer-without-ml.md)). Measured on 150 whole frames of held times from the three csTimer videos, without csTimer's look-alike font and without a position: 150 right, about 80 ms per frame on a PC (`ReferenceFramesTest`).

**Screen fonts in seven segments** (2026-11-26). csTimer offers five digit fonts besides its default ("digital 1" to "digital 5"); none of them may ship with the app, so they were only drawn on the PC (`D:\CubeCutRef\work\fonts`, 20 times each). *Digital Numbers* (OFL), added for this, reads "digital 1": 18 of 20 drawn times (8 without it; the miss is `10.48` read as `0.48`), and its video, whose running time is hidden (in the table of timers found by their final times, below). "Digital 2" to "digital 5" read 0 of 20 with any font: their digits are separate strokes, and this reader compares joined blobs. **A digit in pieces** (two bars above each other, each 0.3 to 0.62 digit heights, together at least 0.8: `PIECE_MIN`) in a row, or within one digit height of it, makes that row unreadable. Without that, "digital 4" (a 1 and a 7 in two bars) was found by its final times with every 1 left out (`13.153` as `3.53`), five wrong times and nothing flagged; with it, the video gives *Couldn't find the timer*. Normal fonts don't have such pieces; all other reference videos give the same result as before. "Digital 4" and "digital 5" are read by the **seven-segment reader** instead, by their final times (below); "digital 2" and "digital 3" mostly not.

**Finding the timer** (`TimerFinder.kt`, 3.3-C). Pure logic over "the picture at second t":
1. **Search** places spread over the video, halving the gaps. A run is 4 pictures 0.5 s apart in which a number rises by 0.5 each time. (4.0-S2) Only the first picture of a place is read whole; the other three only around its numbers (`runRoom`: as far as the watch looks, and at least half the largest search block all round, so those numbers are judged against the same surroundings; whole again when that would be over 60 % of the picture). A run starts with a number of the first picture, so the same runs are found: PC, every reference video the same; whole pictures while finding csTimer 01 50 → 33, QiYi 01 161 → 88, digital 1 174 → 76. After 3 runs of the same number it stops; the **biggest** running number is the timer. If a second number at least 0.6 times as tall ran next to it at two places, CubeCut asks (`FinderResult.choices`); the answer comes back as `near`. The whole picture is searched at half size first, then, if nothing runs, at full size at fewer places.
2. **Watch** those runs to their end: where the number freezes, and with how many decimals. This looks in a wider area (`WATCH_ACROSS`), because some timers show the stopped time elsewhere for a moment; the area then covers both places. A number near the area's edge (`EDGE`) isn't read at all, so `16.259` is never half-read as `6.259`.
3. **Learn:** the same runs again at 12 pictures a second. The exact start is the phase that makes the tenths' shapes most alike within each label, then the whole tenth that agrees best with the readings. The clock then names every digit. Shapes that look more like another digit are left out. Used only when all ten digits were seen at least 4 times.

On the PC, the app's own code found and learned csTimer in all three videos (15 to 19 places, 47 to 66 whole pictures, 273 to 344 area reads, 2.2 s without getting pictures), and the learned digits then read 150 of 150 held times (`ReferenceVideoTest`, without csTimer's look-alike font). On the owner's phone (debug build, before the speed-up below) video 01 gave the same result in 48 s: 6 s for pictures, 42 s for searching and reading, 36 ms per area read. Since then pictures are looked at at half size and fonts are compared roughly first, which makes it 3.3 times faster on the PC; the phone isn't measured again yet.

**Timers that show no running time with decimals** (`HeldFinder.kt`, `HeldScan.kt`, 3.3-C): hidden ("solve", "...") or whole seconds. Only when no number was seen running, before seven-segment timers are tried, and again at the end of the search.
1. **Finding by final times.** The numbers the search saw on its way (at least 3 digits, likeness 0.75) are grouped by place and size. The tallest group with 3 or more different times is the timer, if a time that went away never comes back, no time comes sooner after the one before it than it says, and 3 of them stand still (the same 0.15 s before or after). Averages and lists change like that too, but are smaller. Nothing is learned: it reads with the fonts.
2. **Scanning** every 0.5 s. A time with the stopped decimals must read the same in 3 of 6 pictures within 0.3 s, then 3 s are voted on; so 0.75 s on the screen can be enough. Readings one digit off, or without the first digits (a hand), are the same time; `8.000` next to `0.000` is the zero.
3. **Confirming:** the time must have been away for as long as it says (`SOON_NOTE`), or whole seconds between start and stop must agree (60 % of at least 3; else `CLOCK_NOTE`). An inspection that counts down never agrees. This is weaker than a running time with decimals: a misread hundredth, or any too small time of a hidden timer, isn't noticed. A time that neither confirms is kept, to be checked (owner, 2026-11-25).

| PC, the app's own code (2026-11-25) | Found | False | Wrong time | On the frame | Worst cut |
|---|---|---|---|---|---|
| `ref_flowtimer_hidden_01` ("...", inspection; 3:21) | 6 / 6 | 0 | 0 | 6 | 0.000 s |
| `ref_cstimer_seconds_01` (whole seconds; screen recording of a TikTok clip, times on screen for 0.75 to 1.5 s; 1:10) | 5 / 5 | 0 | 0 | 4 | 0.035 s (one frame) |
| `ref_cstimer_old_01` to `03`, running time thrown away (`findsTimersByTheirFinalTimes`) | 75 / 75 | 0 | 0 | 75 | 0.017 s |
| the same, running time cut to whole seconds | 75 / 75 | 0 | 0 | 75 | 0.017 s |
| `ref_cstimer_digital1_01` (csTimer "digital 1", running time hidden, light theme, 2:46; 2026-11-26) | 5 / 5 | 0 | 0 | 5 | 0.017 s |
| `ref_cstimer_digital4_01` (csTimer "digital 4", running time hidden, dark theme, 2:07; seven-segment, see below) | 4 / 4 | 0 | 0 | 3 | 0.033 s |

Nothing is flagged and there are no hints. The first two videos were used to develop it; the csTimer videos weren't (nothing was tuned after they were run), but "solve" isn't in their picture. No such timer is found in the three QiYi videos (192 places each). `ref_cstimer_digital1_01` isn't untouched: Digital Numbers was chosen on its stills (above). Its key was read from the video frame by frame and checked by the owner; the time already on screen at 0:00 is left out. `MissedSolvesTest` leaves it out, like the other hidden ones (nothing runs, so a missing solve mostly gets no hint). `ref_cstimer_digital4_01` ("digital 4") is the same: its key was read frame by frame and checked by the owner (2026-11-26), and it was used to develop the seven-segment final times. The time on screen at 0:00 (`13.262`) is listed, flagged, and left out of the key; the late cut (`13.881`) is 2 frames early, where the new time blends with the old.

**Seven-segment timers** (QiYi; `SegmentRows.kt`, `SegmentGrid.kt`, `SegmentFinder.kt`, 3.3-C). Pure logic, nothing is learned.
1. **Rows.** Black-and-white at four sizes (`BLOCKS`) against a limit that goes with the brightness; gaps between strokes are closed with circles of four sizes (`CLOSINGS`; the smallest, 0.1 of the block, for screen fonts whose thick strokes are close together, such as "digital 4", whose digits join at 0.2); digit-sized blobs are chained and compared with drawn digits for 23 leans: every third lean first, then the ones between around the best (`LEAN_STEP`, 13 tries; 4.0-S2: the same rows worth checking on 144 real pictures, 25 to 40 % less time). Reading these rows was 85 to 95 % of the time of F4 on a busy picture (a patterned mat: about 800 rows a picture, nearly all noise); the comparisons are made in one pass over all 13 shapes and the softening's tables once (bit-for-bit the same rows). All of it along three directions, 0° and ±30° (`ROW_TURNS`): the blobs are turned, not the picture, which costs almost nothing. **Two blobs above each other** are also tried as one digit (`stacked`): two bars (a 1 whose strokes don't touch) or two halves of the same width (an 8), each 0.25 to 0.7 of their height together. Pairing any two blobs made the rows 7 to 14 times slower, nearly all of it noise; with these rules they take 15 to 25 % longer than with single blobs only. Places at either end of a row that aren't a digit are dropped from it (the last digit grown into the text beside it).
2. **Grid.** The right edges of 4 or more digits must be evenly spaced, with one wider gap at the decimal point. From then on every place is compared with the ten digits (13 shapes), so a missing stroke no longer breaks a digit. A place to the right that holds a sure digit, at least 0.6 times as strong as the others, is added as a decimal, up to three (`widenedIn`): a row's last digit can be lost in the first stage.
3. **Clock.** Seconds and tenths must rise with the clock in 6 pictures 0.5 s apart; the last two decimals blur while it runs and aren't used. The first grid that does is the timer, and is made to fit those pictures better.
4. **Final times** (csTimer's "digital" fonts with the running time hidden; 2026-11-26). Every grid the search checks also reads what it shows; a reading of 3 or more digits that fits well is a final time. They are grouped as for solid digits (`heldPlace`, above): 3 or more different times at one place, behaving like a timer, 3 of them standing still 0.15 s before and after. That grid is read every 0.5 s by the scan for timers found by their final times (`scanHeldTimer`).

**The timer of the video before** (`TimerHint`, 4.0, owner 2026-11-27: batches of single-solve videos spent most of their time finding the timer; a video of one solve needs about as many places as a session, because only a few seconds of it run). The queue remembers where the last video's timer was (`AnalysisQueue.lastTimer`), and the next video, if its pictures are the same size, is looked at there first, with the same proof as anywhere:
- **Solid digits:** the usual places (`HINT_PLACES`, 32), but only the area around the old numbers (the watch room, `WATCH_ACROSS` / `WATCH_DOWN`) is read; three runs at three places, then the usual learning. Not found: the usual search follows.
- **Seven segments** (`findSegmentsNear`): at up to `HINT_SEGMENT_PLACES` (16) places the old grid is looked for around there and pushed a little (`located`, `foundAgain`, not `foundFarAway`), and it must rise with the clock in six pictures (`rising`, as in `findSegments`). Not found: the usual search.
- **Measured on the PC** (`ReferenceVideoTest.findsWhereTheTimerOfTheVideoBeforeWas`, clips of one solve cut from csTimer 01 and QiYi 01): the solves are the same with and without the hint in every pair. QiYi clip: 139 whole-picture searches and 6.2 s of work → 0.7 s; csTimer 02 with the hint of 01, and 03 with that of 02: 72 and 64 whole-picture searches → 0; csTimer clip: 49 → 14. A hint that doesn't fit (another kind of timer, or QiYi 03, filmed differently) costs 0.2 to 0.9 s before the usual search (32 places with the far search cost 9 s, so that went).
- A number the user chose, the debug *Scan report* (always from scratch) and the first video of a run of the app don't use it.
- **Learning after a hint** (owner's phone, 2026-11-27: five single solves, each found by the hint, still took 15 to 20 s to find). Found by the hint, the learning doesn't search the whole picture for more runs (`moreRuns`; a video of one solve has none). On the phone that search turned out not to have run for those five: the time was the learning's reads (below).
- **No stretch is learned from twice** (`learnFrom`, `learnedFrom`): the three runs of one solve lie close together, and their 8-second stretches were all read (282 area reads in a one-solve clip, 154 now, the same result); runs further apart, also within one long solve (4x4), read as before.
- **The digits of the video before, if they fit** (`readsAsTheClock`): after a hint, its learned digits must read this video's runs as the clock says (`BORROWED_AGREE`, 75 % of their pictures); then nothing is learned (PC, one-solve clips: 154 and 230 area reads → 75 and 97, 1.9 s → 0.6 s of work, the same solves). It is a reading check, not a font check: the digits learned from flowtimer passed on csTimer's place too, and gave the same solves. If they don't fit, the video learns as usual and they aren't used.
- **Watching and learning read the timer's area only** (`areaFrame`): the learning reads a dozen pictures a second of each run, and each was made as a whole picture (3 to 4 s of grey per video on the phone). The same pixels, cut by the decoder.

**What a video without a timer costs** (2026-11-28, roadmap 4.0-S2): it looks at every place of every step. That was about 500 whole pictures (a found csTimer: 50; a single solve: 16); since the limits were set to about twice what the hardest reference video needed (40 + 16 places of normal digits, 68 + 20 of seven segments), about 180. On a busy picture the seven-segment rows cost the most (F4: 50 of 71 s on the PC for a 30 s competition clip). While looking, the progress bar is the share of every place the search would look at if it found nothing (`solidPlaceBudget` + `segmentPlaceBudget`).

**Order** (`otherKind` of `findTimer`): solid digits first. If nothing runs after 40 places at half size and 16 at full size, a timer is looked for by its final times (above), then seven-segment is tried. (4.0-N, owner 2026-12-02) **The half size gives up after 30 places where nothing ran** (`SOLID_SIGN_PLACES`), and the full size is skipped, unless the numbers seen so far may be a timer that hides its running time (`mayHideItsTime` in HeldFinder: at one place, 2 different times, each seen in 2 pictures or more, not made of 1s only: a patterned mat or a Stackmat's segments read as 1.11 or 11.1). Not when the video before's timer is looked at first (`near`). On the owner's batch of 163 videos (phone search log ee34920) the one timer found by this search ran at place 3, none of the 52 not-found videos ever showed a running number in it, and the full size found nothing anywhere: about 1800 of the 6150 s on those 52 saved (at 15 places it would be about 2650 s). The reference videos' first running number came at place 1 to 9. Why the clue: a timer that hides its running time is only found by the final times read at every place, also at full size; csTimer digital 1 and whole seconds were lost when every video stopped at 15 places (and also with all 40 but no full size). With the clue, csTimer digital 1 shows it by place 15 (6 times), flowtimer hidden too (4), csTimer whole seconds only by place 30 (2): the owner chose 30 to keep it. The camera moving at the end was tried first as the sign of a competition video and dropped: home videos end with the phone picked up too (owner). PC, the app's order (`work/searchlog/s30-all.txt`, `s30-notfound.txt`): the same timers at the same places in all 33 reference videos, finding 125 → 101 s; of the 53 not-found videos, 43 stop at 30 places (or after all the places of a short video), 4 had a running number (the owner's screen timer), 1 the clue (`20260817_050754`), 5 are read at the end. Then the rest as before; if that finds nothing either, the solid search goes on with the rest of its places. So a csTimer video with a QiYi in view stays csTimer. **Last**, when nothing was found and nothing is to be asked, the final times that seven-segment search read are looked at (step 4); so they cost no extra pictures. A QiYi lying still on a desk in a csTimer video shows final times too (csTimer 01 and 03), so this must stay last.

Measured on the PC with the app's own code (`ReferenceVideoTest.findsOnlyTheSevenSegmentTimers`, 2026-11-25): `ref_qiyi_old_01` found after 21 places, `ref_qiyi_old_02` after 34. In the other eight reference videos (csTimer, 4x4, flowtimer), 160 places each, only one thing was ever found: the real QiYi in view of `ref_4x4_02` (22 px digits, since close calls are looked at twice). csTimer is found first in that video, so it isn't used. 0.1 to 0.25 s per place on 12 threads, plus checking. Both QiYi videos were used while developing the method. On the owner's phone (2026-11-25): found after 7 places in 8.6 s and after 11 places in 5.3 s, and the numbers it saw agree with the answer keys within 0.02 s; with the solid search before it 46.9 s and 26.9 s, where giving up took 93.6 s and 116.8 s before. No false find in csTimer 01. The solid finder and scan give the results below, as before. **With two blobs as one digit and the extra closing** (2026-11-26): `ref_qiyi_old_01` found after 3 places, 02 after 34, 03 after 19 (25 before); no false find in the other twelve videos; rows took about 20 % longer, measured against the time for getting pictures in the same run. By final times (step 4) nothing is found in the twelve, except the QiYi lying still on the desk in csTimer 01 and 03 (21 px), where csTimer is found first.

**Places** (`spreadPlaces`): spread over the video, halving the gaps, at least 1.5 s apart (`SEGMENT_GAP`, 4.0-S2): a 30 s clip was looked at every half second (76 of the most costly pictures there are, about 4 s each on the phone); long videos get the same places as before. PC, the owner's 30 s competition clip: F4 50 s and 100 pictures → 9 s and 31; the QiYi videos found at the same places, times and spots, digital 4 4/4. **Stopping early** (4.0-N, owner 2026-12-01; it replaced step D of 4.0-S2): when 10 places showed no **sign of a timer** (`SEGMENT_SIGN_PLACES`), the search stops. A sign is a grid that rose with the clock in 2 pictures (`SIGN_PICTURES`), or a time read with every digit sure (`heldSegmentRow`, the final times kept for `findHeldSegments`). Step D stopped after 20 places without a row worth checking; a busy mat never set it off, because its rows are worth checking but never rise, so a competition video whose timer wasn't read spent 1 to 9 minutes here on the phone. The owner's batch of 163 videos (phone search log, `D:\CubeCutRef\CubeCut-search-log-5cc733c-2026-12-01-0752.txt`, read with `D:\CubeCutRef\tools\searchlog.py`): every seven-segment timer found showed a sign by place 3, mostly a time read (found at places 3, 3, 5, 11 and 25); of the 47 videos it didn't find, 2 ever showed one (at places 9 and 50). Stopping at place 10 saved about 5500 of the 11700 s spent on the 52 videos whose timer wasn't found, and lost none of the 111 found; at place 5 it would have saved 6800 s, with less room. PC (search log): the QiYi videos (found at places 3, 19 and 34) and digital 4 (by its final times) showed a sign by place 3.

**Following and reading it** (`SegmentTracker.kt`). A timer on a mat slides and jumps when it is hit (75 × 96 px in 01).
- **Rough track:** a picture every 10 s, outwards from where it was found. A place counts only where the digits fit at least 0.7, or a grid half a digit too low reads `0.000` as `4.444`. When nothing fits there, it is looked for 6 digit heights up and down and 10 digit widths sideways (`foundFarAway`), and believed from 0.8 on: in `ref_qiyi_old_03` a thumb on the reset button moved the timer by 1.7 heights, out of reach of `foundAgain`, and everything before that (a whole solve) was lost. There the right place fits 0.91, the best wrong one 0.66.
- **One grid for the whole video** is fitted to up to 24 pictures of that track. Where the tens show a sure digit, they count too: a grid fitted to the last four digits only is least exact at the first one, and dropped its `1`.
- **Every read** looks around the nearest known place, then further (10 px of the level picture), then, not too often, 1.5 digit heights around at half size (`foundAgain`). What fits under 0.66, or is cut off by the edge of the picture, isn't read.
- **Close calls** (7 and 1, 6 and 5 fit nearly alike): the place is also tried 2 px to all sides, and the digit that fits best anywhere is it (`CLOSE_CALL`, `NUDGE`).
- **The scan is the one below**, with three changes for displays whose last digits blur while running: running times come from the tenths (`tenths`); a time that seems to stay but goes on rising within 0.3 s of the clock was running; and a reading one digit off doesn't end the search for the first frame (a single `11.123` made the cut of `17.123` 0.27 s late).

| Video | Found | False | Wrong time | On the frame | Within 0.1 s | Worst cut | Reads |
|---|---|---|---|---|---|---|---|
| `ref_qiyi_old_01` | 55 / 55 | 0 | 0 | 53 | 55 | 0.067 s | 4161 |
| `ref_qiyi_old_02` (30 fps; the display turned 33°) | 30 / 30 | 0 | 0 | 21 | 30 | 0.033 s | 1932 |
| `ref_qiyi_old_03` (hidden and hurried stops) | 6 / 9; hints for the other 3 | 0 | 0 | 5 (4 when found at 123.5 s, 2026-11-26) | 6 | 0.067 s (0.084 s) | 721 |
| Phone, 01 (before close calls) | 55 / 55 | 0 | 0 | 52 | 53 | 0.266 s | 4252 |
| Phone, 02 (before close calls) | 30 / 30 | 0 | 0 | 20 | 30 | 0.034 s | 1876 |

On the owner's phone (2026-11-25, debug build 9972642): held frames 320 right, 3 wrong, 7 unreadable of 330, and 179 / 0 / 1 of 180 (by hand 279 / 36 / 15 and 110 / 32 / 38). Finding took 27.1 s and 30.1 s, following 17.5 s and 9.8 s, the scan 151.4 s and 71.7 s (13.5 ms per read). The late cut (`17.123`, flagged by the clock check) and the misreads were reproduced on the PC from the phone's starting place, which gave the rule for close calls; that cut is right on the PC now.

PC, the app's own code (`scansTheSevenSegmentTimers`, 2026-11-25); keys ±1 frame (slow LCD). 03 (2026-11-25, 7:20) was filmed by the owner to test the hints: three times were reset at once (0.2 to 1 s on show), two more solves were covered and have no time in the key (the key's nine times were checked by the owner, 2026-11-25); its worst cut (`14.546`) is 4 frames *before* the key, where a thumb still covers the last digit. Nothing is flagged but the time already on the timer when 02 began. Before the close calls: the same solves from three other starting places each (worst cut 0.067 s), and for 01 at 25 % brightness, turned ±20°, at 0.7 and 1.2 size (worst 0.1 s). At 1.5 size the timer left the picture, so that says nothing. Set up by hand on the phone: 55 and 28 found, 13 and 6 false, 3 and 2 wrong times, 45 and 23 within 0.1 s ([§ 8](#8-reference-measurements)). Compare with the **file**: the list's cuts were made by the old scan, so *Compare with the list* grades that scan against itself.

**Scanning a found timer** (`FinderScan.kt`, 3.3-C). The idea and the constants of [§ 1](#1-finding-solves), with these differences:
- A text with fewer decimals than a stopped time is a *running* time, and is kept.
- **Start to stop:** the running readings give the start, and stop minus start must be the time within 0.2 s. Not confirmed, or never seen running: the solve is kept with `CLOCK_NOTE` and needs a check. It exposes wrong whole numbers and tenths, not hundredths. The clock also chooses between competing readings in the vote.
- **The cut is searched frame by frame** in the last half second, with each frame's own time (`GraySource.lastFrameSec`). Halving the gap is misled by frames in which the phone blended two numbers.
- **A time that shows again without having run** is the same hold (the timer was covered).
- **A hidden stop** (first seen too late for the clock) is worked out from the start, with `HIDDEN_STOP_NOTE`. Not when the timer was seen running up to the first frame: then the timer itself changed the time (flowtimer with a smart cube), the cut stays, and the solve gets `CLOCK_NOTE`.
- **As many decimals running as stopped:** two blended running frames can read alike. A time that goes on rising with the clock in 3 readings (`STILL_RUNNING_READS`) was running.

**Hints where a solve may be missing** (`MissedSolves.kt`, 3.3-C). The scan keeps what it saw (`ScanTrace`); after the solves are known, three things give a hint:
1. **The timer ran, no final time:** at least 4 running readings over 2 s agree on a start, and no found solve lies there. *Go there* is the last running reading. Not when the video ends while the timer runs.
2. **It ran and was reset:** the same, and it shows 0.000 within 1.5 s of the last running reading.
3. **It couldn't be read:** for 15 s or more (up to the start of the next found solve), and that is 1.3 usual solves (stop to stop), or 0.5 when the gap between the solves around it is 1.6 times the usual one; 2 usual solves at the start or end of the video; 60 s when there are fewer than three solves to tell. Not when the same time shows before and after.

A long gap alone gives no hint (owner): it could be a break. On `ref_qiyi_old_03` (filmed afterwards; not used for the limits): the covered stop and the three quick resets are told, no false hint; the solve that was covered from start to reset isn't (21 s unreadable, too short; the owner is fine with that). The limits were chosen on the ten other reference videos (193 solves): no hint in any of them, where nothing is missing. With one final time after the other made unreadable, 191 of 193 were told; with a whole solve made unreadable, 177 of 193 (the first and last solves of a video mostly aren't). 10 s or 1.1 solves gave false hints (`MissedSolvesTest`).

Measured on the PC with the app's own code (`ReferenceVideoTest`, 2026-11-24, without csTimer's look-alike font):

| Video | Found | False | Wrong time | On the frame | Worst cut | Reads |
|---|---|---|---|---|---|---|
| `ref_cstimer_old_01` | 25 / 25 | 0 | 0 | 25 | 0.017 s | 3017 |
| `ref_cstimer_old_02` | 25 / 25 | 0 | 0 | 24 | 0.084 s | 2424 |
| `ref_cstimer_old_03` | 25 / 25 | 0 | 0 | 25 | 0.017 s | 2427 |
| `ref_4x4_01` (1:04.42, 30 fps) | 1 / 1 | 0 | 0 | 1 | 0.000 s | 170 |
| `ref_4x4_02` (1:01.39, 30 fps) | 1 / 1 | 0 | 0 | 1 | 0.000 s | 168 |
| `ref_4x4_03` (1:01.31) | 1 / 1 | 0 | 0 | 1 | 0.017 s | 178 |
| `ref_othertimer_01` (flowtimer.io, 7:56) | 16 / 16 | 0 | 0 | 16 | 0.017 s | 1365 |
| `ref_othertimer_02` (flowtimer.io, 6:02) | 12 / 12 | 0 | 0 | 12 | 0.017 s | 1021 |

The flowtimer videos (2026-11-25) have a fixed-width font with a marked zero, blue on dark blue, three decimals running and stopped, 51 px digits. Measured without Roboto, Roboto Mono and JetBrains Mono, the bundled fonts it resembles; the result with them is the same. **Before** the four rules for it above, they gave 3 / 16 and 2 / 12 (no false solves or wrong times). Those rules were made on these two videos, so there is no untouched flowtimer video. 7 of the 28 solves are flagged: the stopped time differs from the last running one, by 0.62 s in the one case looked at closely. The `7.480` the owner deleted on the screen is found and left out of the key.

The 4x4 videos (2026-11-25) are 75 to 79 s long with **one solve over a minute** each. Before the colon was read, none was found ("never seen to stop"); finding and learning already worked from the one solve. Real footage covers minute 1 only, csTimer's font only; other fonts, a colon halfway up and times to 10 minutes are covered by drawn pictures (`SolidDigitsTest`).

On 03 it also lists the `0.34` test tap, flagged, which the owner left out of the key. Scanning took 4 to 5 s per video without getting pictures.

On the owner's phone (2026-11-24, debug build 3ffa64e), video 01: found by itself, 25 / 25, 0 missed, 0 false, 0 wrong time; held frames 141 right, 0 wrong, 9 unreadable of 150. Finding took 10.4 s, scanning 106.8 s (86.7 s of it getting 3036 pictures, 6.5 ms per read) for 21 minutes of video. The report showed every cut 0.071 to 0.105 s late, because its key was on another clock (next paragraph). Corrected by calculation, not by a second run: 24 of 25 on the frame, worst 0.033 s.

**Camera moves** (`ReferenceVideoTest.smallCameraMoves`, video 01, the picture moved after a third and after two thirds): moves of up to 60 px with up to 3 % zoom and 2° of turning gave 25 / 25, no false solves or wrong times, every cut on the frame. A move of 150 to 460 px also did, but only because the search happened to see both places; nothing follows a camera.

**Two clocks.** Samsung videos start with an edit list: their first frame is shown at 0.05 to 0.07 s of the file's own time. Android (and so CubeCut's cuts and exports) uses that time; `ffmpeg` and `ffprobe` start the same frame at 0. A place measured with ffmpeg needs that offset (the first frame's composition offset minus the edit list's `media_time`) before it goes into a reference file. The `.places.txt` files in `D:\CubeCutRef` are in ffmpeg's time, because `ReferenceVideoTest` uses ffmpeg; the `.groundtruth.json` files are in Android's.

**A timer held up at the end** (`EndDisplay.kt`, 4.0-L, owner 2026-11-29). In a competition video the timer (a Stackmat) is small and behind your hands while you solve; afterwards you pick up the phone and hold it over the display. `analyzeByItself` looks for it **first** (owner, 2026-11-29: on the phone the usual search took 1 to 5 minutes per competition video on a patterned mat, 38 minutes for 12, the battery 33 → 41 °C, and found nothing). It is taken at once when the video is at most the time read + 60 s (`fitsOneSolve`, `ONE_SOLVE_MORE`; the 12 videos were 13 to 31 s longer than their solve); in a longer video the usual search goes first and the display is only used when that finds nothing. It gives one solve with the note `END_NOTE`, or `END_UNSURE_NOTE` when another time was read there too (step 3). (Owner, 2026-11-29) `END_NOTE` doesn't mark it to check (`noteNeedsCheck`): it only gives the clip its extra time before; `END_UNSURE_NOTE` does both (`isReadAtTheEnd`).
1. **Did the camera move at the end?** Small pictures (1/8 size) every 0.6 s over the last 12 s (`MOVED_STEP`, `STILL_*`; it runs on every video, so it must cost little). The still scene is each pixel's middle value from 12 s to 6 s before the end; a picture's distance from it is the middle of its pixels' differences, so hands over part of the picture don't count. Still = at most twice the usual distance, or the usual + 4. Only if at least 2 of the last 5 pictures aren't still does it go on (`MOVED`); a video whose camera stayed put costs these 20 small pictures and nothing more.
2. **Read the display** in the last 3 s, 8 pictures a second, at half size (`END_*`); the last second first (`PROBE_SEC`), and the rest only when something was read there: the display's segments are separate pieces, and at half size more of them join (12 videos: 8 read instead of 7, 2.5 times quicker). The seven-segment reader as for a QiYi (`segmentRows`, `SegmentGrid.through`, `widenedIn`, `heldSegmentRow`): rows at least 4 % of the picture's width and not all 1s (a patterned mat makes hundreds of rows of 1s), 24 at most. A read needs a gap for its decimal point (at least 0.08 of the pitch; about 0.2 on a Stackmat): a grid without one read a drawn `6.821` as `8.21`. Where two reads overlap, the one with taller digits stays: the other read part of its digits (`73.007` from the lower halves of `49.684`). **Lit digits only:** a Stackmat also shows its unlit segments, faintly (0.4 as dark in `1:03.821`), and more at an angle; a digit left of the units counts only if it is at least 0.45 like a digit and its segments are at least 0.75 as dark as those of the units and decimals (`LIT`; contrast divided by what the digit's shape gives, so a thin 1 isn't taken for unlit). Without it a drawn `8.332` with stronger unlit segments was read `88.332`; with the plain contrast instead, `19.107` lost its 1. **Minutes:** a lit digit left of the tens behind a colon (0.06 to 0.72 of the pitch further); the tens may be blank (`1: 3.821` → `1:03.821`).
3. **Vote:** the time at least 2 pictures agree on (`END_AGREE`; one picture alone read a wrong time in 4 of 12 videos). A read that is the end of a longer one counts for it: `3.821` for `1:03.821`, `8.586` for `18.586` (a thin first 1 is often missed). When fewer than 2 agree, the 3 frames on each side of every picture that read something are read too: one display was shown for 0.3 s. (4.0-N) **Sure, or the longest and to check** (`pickEndTime`): the time is sure when it is read in more than twice as many pictures as any other time read there that doesn't go with it (`END_CLEAR`; going with it: its end, or the same seconds with fewer decimals, as 22.80 for 22.802). Else the **longest** of the times that come that close is taken, with `END_UNSURE_NOTE`, which marks it to check (owner, 2026-12-02; from 2026-12-01 nothing was taken): a time too short starts the clip after the solve began, one too long only adds a little before it. Times a timer can't show aren't counted (60 s or more without minutes). And two reads at the same place that don't go together are both counted; before, only the one with taller digits was kept. The owner's not-found videos had read 41.520 for 47.520 that way, unmarked (`20260919_155054`: the taller grid a little high, so the 7 lost its top bar; 10 pictures to 7); now 47.520 is taken, to check. On the PC, `20260920_150552` (58.700) read 00.700 in 2 pictures and 8.700, 58.70 and 60.700 in 1: 58.70 is taken; `20261121_143409` (13.609) read 13.00 in 2 and 3.003 in 1: 13.00 is taken, 0.6 s short, to check. The sure ones keep enough: 6.569 10 to 6.565 4, 18.586 7 to 18.566 2, 49.684 8 to 73.007 2 (with three times, 6.569 was lost). (4.0-N) **A first row of 3 digits** gets a 4th place on either side, one pitch away (`gridsThrough`), kept only as a grid with 3 decimals: held up close, a row often lost one digit ("652" of 6.520, its 0 a clean blob of its own), and a grid needs 4; as 2 decimals such grids read 5.09 for 5.097 in more pictures than 5.097. The owner's 14 keyed not-found videos: 15.416 and 1:03.430 read now, 0 wrong; the 12 competition videos as before (9 right, 0 wrong; 5.097 in 19 pictures instead of 3); all 53 not-found videos and the 21 others give nothing else. Tried and dropped (2026-12-01): rows less like digits (`END_ROW_WORTH` 0.5): a wrong time (13.003 for 13.609), a right one lost, nothing gained. (4.0-N) **A row's first or last piece too wide to be a digit** is left out and the row read again (`segmentRows(dropWideEnds = true)`, the end reader only): held up close, a Stackmat G5's row took in its power button, right beside the last digit; the button's middle is well above the digits', so the row's slope and every digit's place were out (19.749 read "17744?") and the row was judged under 0.72. Reading every row also without its end pieces read more wrong last digits (6.565 for 6.569, 18.566 for 18.586) and took twice as long; leaving out every end piece that isn't a digit took twice as long too (on a patterned mat nearly every row has one). **All the other times together** can make it unsure too: `20261121_143409` (13.609) read 3.609 in 5 pictures, 13.00 and 3.003 in 2, 13.605 and two more in 1; 13.605 is taken, to check (3.609 alone would start the clip 10 s late). **0 is no solve's time** (`isSolveTime`): `20260920_150235` showed 0.000 after a reset. PC (`work/nf/end-final-*.txt`): the owner's 14 keyed not-found videos 8 right (43.045, 19.749 to check, 6.520, 12.355 and 58.700 now, sure but for 19.749; with 47.520 to check, 15.416, 1:03.430) and 13.605 to check; 20.459 read in `20260919_183847`, to check; the competition videos 10 of 12 right, 0 wrong, 18.586 now to check (18.566 in 7 pictures to 15); the 21 others and the other not-found videos nothing. Where a display is read, the end check costs about 40 % more (the 12 competition videos 12.4 → 17.8 s on the PC); where nothing is, the same. (4.0-N, owner 2026-12-02: the G4 is common at competitions up to 2026) **A Stackmat G4** (the one with *SAVE*) shows its digits on an arch that follows its curved window: the left ones tilt left, the right ones right, the middle ones stand higher (`20260920_133720`: the first 1 and the 2 read best at a slant of −0.21, the 1, 4 and 9 at +0.14 to +0.21). A row is read as straight with one slant, so none of the owner's 5 G4 videos was read. Thinner drawn strokes and straightening a tilted view (keystone) didn't help. **When nothing is read in the last second**, its pictures are read again made straight for an arch (`straightened`, `END_ARCHES` 0.001, 0.0015, 0.002: each place moved up by that times its distance from the picture's middle squared, and turned upright as the arch leans; a display away from the middle only gets a little more slope and slant, which the row takes up), and so are the rest of the 3 s. Alone, each bend read 1 to 4 of the 5. Read that way, three bends of each picture give more stray times, so (`pickEndTime(strict)`) a time with minutes counts, and a time can be taken as the longest, only when read in 2 pictures (6:12.530 for 12.530: an unlit digit read as minutes; 17.100 for 12.149; each in 1 picture), and the time taken must be read at 2 bends (bent, a straight display drawn as 19.107 read 1.510 at one bend, in every picture; the G4 videos read theirs at 2 or 3). PC (`work/nf/end-arch-*.txt`): 12.149 (to check; the key says 12.148, its last digit unclear by eye), 11.60 (11.608), 15.806 (to check), 12.530; 17.077 for 13.072 (its 3 read as a 7), to check. Nothing read in any other video. Cost: a video where nothing is read at the end 0.2 → 0.5 s on the PC; a G4 video 3 to 5 s (instead of a full search that found nothing). (4.0-N) **Held up a few seconds before the end:** when nothing is read in the last second, the pictures back to where the camera began to move for good (`StillScene.movingSince`), at most 6 s back (`END_BACK_SEC`), one every 0.25 s (`BACK_STEP`), are read too, also on an arch; when something is read there, the pictures from 1 s before it to the end are read as at the end. The owner's 4 videos of group B (shown 2 to 5 s before the end, the phone then put back down; the camera kept moving from 5.4 to 6.6 s before the end on) were all read: 5.090, 6.882, 1.361, 4.401. Two more were read: 20.626 (`20261121_170308`, thin segments with gaps, shown 3 s before the end) and 48.574 (`20260919_154516`, the camera passing over the timer on the mat; the round's results card says 48.57). PC (`work/nf/end-back2-*.txt`): the 18 keyed not-found videos 15 right, 2 marked to check (13.605, 12.149), 1 not read (18.286, blurred); the competition videos 11 of 12, 0 wrong (17.077 marked); nothing read in any other video. Cost: a video whose time is read in the last second as before; one where nothing is, the moving stretch more (143528 0.5 → 2.4 s, 170308 0.5 → 2.1 s on the PC). Reading the moving stretch also where the last second read the display cost the competition videos 50 % more for nothing. Still unread: 18.286 (blurred, `20261121_143528`), and unlit segments nearly as dark as lit ones (`20260919_183352`).
4. **The cut** (owner, 2026-11-29) is the first picture the time is read in, as a session's cut is the first frame that shows the final time: the clip ends on the display plus the after padding, and starts `END_EXTRA_BEFORE` (4 s: about the time from the end of the solve to showing the display) earlier than its padding says, so a clip without the scramble still holds the solve; with the scramble a one-solve clip starts at 0:00 anyway. Assumed: the display is shown as soon as possible. (Build 1090f67 cut at the guessed end of the solve instead, so its clips didn't show the display.) The video's place becomes *Competition* if it had none (`AutoScanResult.atTheEnd`, `AnalysisQueue.saveScan`).
5. **For the report only, where the solve ended:** with small pictures every 0.2 s, going back from the first picture of the display, just after the last two still pictures in a row. When the solve ends the cube is put down and the hands go to the timer, and most of the picture changes; the reach for the phone comes 0.9 to 1.6 s later.

Measured on the PC (`ReferenceVideoTest.readsTimersShownAtTheEnd`, 2026-11-29): 12 competition videos of the owner (`D:\CubeCutRef\competition`, 23 to 86 s, 2x2 to 4x4, 11 with the same Stackmat model; keys in `keys.txt`, the end of each solve by eye at 0.2 s steps, where the hands went to the timer). **9 of 12 times right, 0 wrong**, among them `1:03.821`; the time was shown 2.9 to 7.0 s after the solve ended (4.0 on average), so 4 s + 2.5 s of padding hold 8 of 9 solves in a clip without the scramble (the ninth, picked up again before showing it, misses 0.5 s); the report's end of the solve −0.99 to +0.44 s from the key (7 of 9 within 0.5 s); 0.5 to 2.3 s per video without getting pictures. **Phone** (build 1090f67, the same 12, then still after the usual search): the same 9 times and 3 not read; the end itself 4 to 34 s per video. Not read: `20.459` (at that angle the unlit segments are nearly as dark as the lit ones, and the display's dark frame joins the digits; it reads when only the inside of the display is given), `20.626` (very sharp, thin segments with gaps) and `13.072` (another Stackmat model, at a slant). Tried and dropped (`work/c2`, `work/c3`): full size (7 of 12), the strokes made thicker, the unlit segments cut out by local contrast, and four of these at once (no gain, six times the time, more stray reads). An earlier rule for the end of the solve, with the still scene taken 8 to 3 s before the display, was 2 to 4 s late in 2 videos (a rest, the cube picked up again). Every other video (`CUBECUT_REF_END_OTHERS=1`: the 21 reference and not-found videos): nothing found; in 15 the camera didn't move at the end, in 6 it did and nothing was read. Drawn displays (`EndDisplayTest.neverAWrongTime`: 9 times, two digit spacings, with and without unlit segments): 10 of 36 read, never a wrong time; drawn ones are harder than real ones.

## 4. Learning a timer (setup by hand, removed in 4.0)

Removed in 4.0-0, with the setup by hand (§ 3). The finder learns a timer by itself, from the video, every time it scans ([§ 3](#3-reading-the-timer)): nothing it learns is stored.

## 5. Clips

`computeClips(cuts, beforePad, afterPad, durationSec)` (`ClipExporter.kt`) walks the cuts in time order. Clips are never stored ([ADR-0006](adr/0006-lossless-export-to-mediastore.md)).

| Part | Rule |
|---|---|
| **End** | `stopSec + afterPad`, clamped to the video end |
| **Solve-only start** | `stopSec − time − beforePad`, clamped to 0. The time comes from `parseTimeSeconds(timeText)`: `12.112` → 12.112 s, `1:02.345` → 62.345 s. (4.0-L) A solve read from a timer held up at the end (note `END_NOTE`) starts `END_EXTRA_BEFORE` (4 s) earlier still, on top of any padding: its stop is a guess ([§ 3](#3-reading-the-timer)) |
| **With-scramble start** | Where the **previous cut** ended (0:00 for the first), but never later than the solve-only start |
| **No time known** | Treated as with-scramble and flagged `noTime` |

- **The boundary rule:** "previous cut" means the previous cut whether included or not. Left-over cuts are skipped like deleted ones. This was the owner's fix for an earlier bug that dragged a left-out solve into the next clip.
- A cut ending less than 1 s after the previous clip gets **no clip**, which is the *too close* check.
- **Lossless export:** a clip must start on a keyframe, so it can begin up to about 1 s early. Audio is re-aligned to the keyframe the picture really starts on (`AUDIO_SLACK_US`), which fixed audio drift in some editors in 2.0.2. Pictures from before that keyframe are left out too (4.0.1): the second seek, to the keyframe's rounded time, could land on the keyframe before, and that whole second of pictures (57 at 60 fps) was written at 0:00, so editors that play them froze or flashed, and the clip read as 63 to 65 fps (emulator, `slow not found.mp4`: 3 of 9 clips). One `SampleBuffer` per `export()` call grows from 4 MB to 64 MB. A keyframe over 64 MB fails.
- **File name:** `fileName(clip, prefix)` gives `<safeTitle(prefix, ≤40 chars)>_Solve_<NN>_<time>s.mp4`. `:` becomes `m`, an unknown time becomes `unknown`, and `Locale.ROOT` is used. `NN` = `cutIndex + 1`, which matches the Gallery's "Solve N".

## 6. Viewer still-to-video handover

This is the black-flash bug that took five rounds to fix. In `ClipViewer`:
- Each pager page has **one** `Thumb` still that is never removed. It stays at full alpha over the player until `onRenderedFirstFrame` for that clip, then fades after 0.15 s.
- The still is the clip's **own first picture** (`stillMsFor` = clip start).
- `activePage` follows the pager only once scrolling has stopped.
- `PlayerView` has a transparent shutter and `setKeepContentOnPlayerReset(true)`.
- `ThumbCache.peek` lets the first composition draw a picture that is already in memory.
- The still's **background is black, also on the playing page**, and it fades with the still. A player that has never played (the viewer just opened from the Gallery) doesn't know the video's size when it draws its first frame. For 1–2 frames (about 17 ms at 120 fps) the `TextureView` fills the whole page, so the picture is stretched into the top and bottom bands. A transparent background let that show as a flash at the top and bottom on about 6 of 8 opens. Swiping is not affected, because the player already knows the size. Fixed in 3.1-C (2026-11-23).

**Method:** if you touch this, record the screen at 120 fps and step through every frame (ffmpeg `-fps_mode passthrough`). A single black frame is invisible when sampled at normal speed. The real cause was found only this way: the still was being re-created on the page that became active.

## 7. Tuning map

| Area | Where |
|---|---|
| Scan speed vs. catching short holds | Top of `FinderScan.kt` (`SCAN_STEP`, `ZERO_STEP`, `HOLD_STEP`, `MIN_AGREE`, `RECENT_N`, `AGREE_WINDOW_SEC`, `LOCK_SEC`, first-frame steps, clock checks); "not steady" 60 % inline in `found` |
| Frame source | `SEEK_PAYS_OFF_US`, `CHECK_SIZE`, `CHECK_MATCH`, `CHECK_DETAIL` (`FrameSource.kt`) |
| Finding and reading the timer | The tops of `TimerFinder.kt`, `SolidDigits.kt`, `HeldFinder.kt`, `HeldScan.kt`, `EndDisplay.kt`, `SegmentRows.kt`, `SegmentGrid.kt`, `SegmentFinder.kt`, `SegmentTracker.kt`; hints in `MissedSolves.kt` |
| Checks and merge | `SLACK_SEC`, `SLACK_UNKNOWN_SEC`, `MIN_SOLVE_CYCLE_SEC` (`RescanMerge.kt`); `SAME_SOLVE_SEC` (`ClipExporter.kt`) |
| Clip maths and export | `computeClips`; `START_BUFFER` / `MAX_BUFFER` / `AUDIO_SLACK_US` (`ClipExporter`) |
| Defaults | `DEFAULT_INCLUDE_SCRAMBLE` (`MainActivity.kt`); buffer defaults 2.5 s in the schema and editor state |
| Find-solves estimate | `estMin` = 0.15 × video length (`MainActivity.kt`); measured 0.09 to 0.11 |
| Editor layout | Video height `0.27f` (`MainActivity.kt`); timeline `64.dp` / film strip `38.dp`, `CROWDED_DP` / `ROOMY_DP` (`Timeline.kt`) |
| Viewer taps | `DOUBLE_TAP_MS`, `SKIP_STREAK_MS`, `SKIP_HINT_MS` (top of `Gallery.kt`) |
| Gallery and thumbnails | `VIEWER_PICTURE_HEIGHT`, `MIN_COLUMNS` / `MAX_COLUMNS` (`Gallery.kt`); `TARGET_HEIGHT`, `DISK_LIMIT` / `DISK_TRIM_TO` / `TRIM_EVERY`, the `Semaphore(2)` (`Thumbnails.kt`) |
| Video identity | Duration tolerances in `openOrCreate` (1000 ms) and `relink` (1500 ms) (`SessionStore.kt`) |

## 8. Reference measurements

These were measured on the owner's Galaxy S25 Ultra with a 1080×1920, 60 fps HEVC session of about 22 solves.

| Frame source | Whole scan | Getting frames | Shape finder | Digits |
|---|---|---|---|---|
| `MediaMetadataRetriever` + last-position shortcut | 107.2 s | 92.0 s (368 reads) | 11.6 s | 1.3 s |
| Two parallel workers (removed) | 105.2 s | 87.4 + 95.6 s | 6.3 + 7.3 s | 0.7 + 0.8 s |
| `MediaCodec` (current) | 26.8 s | 15.0 s (358 reads) | 10.2 s | 1.3 s |

**Known-good clips** (regression references; the videos are not in the repo):
- `My_movie_7.mp4` (212 s, dim, hands often cover the display) should give exactly six solves: `12.412`, `11.435`, `11.263`, `12.151`, `20.343`, `19.316`. With the setup by hand (before 4.0) the 12.412 solve sometimes read `12.112`.
- `20261005_131422_1.mp4` (69 s) should give `11.108` and `14.338`.
- TODO(owner): record the expected first-frame times and the `Done in …s` line for these, as the guide asked.

### Ground-truth harness (3.3-A)

Every scan change is measured on drawn and simulated pictures in the unit tests (`FinderScanTest`, `HeldTimerTest`, `SegmentFinderTest`, `MissedSolvesTest`), on the reference videos on the PC (`ReferenceVideoTest`), and on the phone with the debug scan report.

**Simulated baseline of the scan by hand** (history: `SolveAnalyzerScanTest.noisySessions_baseline` went with that scan in 4.0-0; `FakeDisplay` stays in `src/test`). The setup is 40 sessions × 22 solves, 60 fps, 12 % unreadable frames, and 20 % of frames with one 4/7 read as 1. These are the old Python prototype's settings; the prototype isn't in the repo and claimed 876/880 found, 0 false, every cut within 0.25 s.

| Measured | Found | False | Wrong time | Cut on the frame (≤ 0.02 s) | Within 0.1 s | Worst cut |
|---|---|---|---|---|---|---|
| 3.3-A (2026-11-23) | 880 / 880 | 0 | 2 | 809 | 871 | 0.183 s |

The off-frame cuts by cause (same 880 solves, measured 2026-11-24):

| Noise | On the frame | Early | Late | Worst early / late |
|---|---|---|---|---|
| none | 875 | 5 | 0 | 0.067 s / – |
| 20 % misreads only | 876 | 4 | 0 | 0.033 s / – |
| 12 % unreadable only | 809 | 6 | 65 | 0.067 s / 0.183 s |
| both | 809 | 6 | 65 | 0.067 s / 0.183 s |

So the late cuts come from unreadable frames, and misreads add none. The few early ones also happen without noise: a running frame shortly before the stop can differ from the final time by one 1↔4 or 1↔7, which `similar` accepts. Part of the late error can't be avoided when the first frame itself is unreadable. (An earlier version of this page blamed misreads for all of them. That was never measured and was wrong.)

**Real-footage baseline.** Owner priority: csTimer on a PC, then phone timer apps, then Stackmat, then GAN / QiYi. One row per video, from its report; a timer that isn't found counts as 0 found. The csTimer rows are **not phone runs**: today's app can't search for a timer, and csTimer's font can't be set up by hand, so the result is known without running it. The QiYi rows are phone runs (2026-11-25).

| Video (timer) | Timer found | Reading: right / wrong / unreadable | Expected | Found | Missed | False | Wrong time | On the frame | Readable | Scan time | Build |
|---|---|---|---|---|---|---|---|---|---|---|---|
| `ref_cstimer_old_01.mp4` (csTimer; 21:10, dim room, scramble PDF shown over it) | no | – | 25 | 0 | 25 | 0 | 0 | – | – | – | 89c9a3d, not run |
| `ref_cstimer_old_02.mp4` (csTimer; 19:12, brighter) | no | – | 25 | 0 | 25 | 0 | 0 | – | – | – | 89c9a3d, not run |
| `ref_cstimer_old_03.mp4` (csTimer; 18:45, brighter) | no | – | 25 | 0 | 25 | 0 | 0 | – | – | – | 89c9a3d, not run |
| `ref_qiyi_old_01.mp4` (QiYi; 28:35) | by hand | 279 / 36 / 15 | 55 | 55 | 0 | 13 | 3 | 26 (45 within 0.1 s, worst 1.348 s) | 76 % | 169.2 s | 6bd0cfc |
| `ref_qiyi_old_02.mp4` (QiYi; 17:03, steeper) | by hand | 110 / 32 / 38 | 30 | 28 | 2 | 6 | 2 | 7 (23 within 0.1 s, worst 0.755 s) | 66 % | 108.1 s | 6bd0cfc |
| Both QiYi videos | by itself: no | – | 55 + 30 | 0 | 85 | – | – | – | – | 93.6 s and 116.8 s to say so | 6bd0cfc |

What the QiYi rows show (checked against the keys, 2026-11-25):
- **All 19 false solves come after a real one, 1 to 20 s into its display:** 13 show exactly its time, 6 look like a misread of it. On 02, the two *missed* solves are two of these false ones: found, but 2.4 and 3.4 s late, more than the report's 2 s limit for the same solve. So no solve is lost completely, and 17 of the 19 are truly extra.
- **Wrong times are dropped or confused strokes:** a leading 1 lost (14.025 as 4.025, 12.393 as 2.393), 3 as 8 (13.704 as 8.704) and 7 as 1 (11.517 as 11.511, 15.837 as 15.831). 7 as 1 is the most common misread on 02.
- **Cuts are mostly late** (44 of the 50 off by more than 0.02 s; 6 early, all on 02). The key itself is ±1 frame, because the LCD is slow. Video 02 is 30 fps, so one frame (0.033 s) is already more than the report's 0.02 s: its 7 *on the frame* is too strict, and 22 of 28 are within 0.05 s. *Within 0.1 s* is the fairer number for QiYi.

**After 3.3** (PC, the app's own code, no setup; numbers from [§ 3](#3-reading-the-timer), 2026-11-24 to 2026-11-26). Before 3.3 none of the csTimer videos could be set up, and the QiYi was only read by hand (rows above).

| Video | Found | False | Wrong time | On the frame | Worst cut |
|---|---|---|---|---|---|
| `ref_cstimer_old_01` / `02` / `03` | 75 / 75 | 0 | 0 | 74 | 0.084 s |
| `ref_4x4_01` to `03` (over a minute) | 3 / 3 | 0 | 0 | 3 | 0.017 s |
| `ref_othertimer_01` / `02` (flowtimer.io) | 28 / 28 | 0 | 0 | 28 | 0.017 s |
| `ref_flowtimer_hidden_01` (running time hidden) | 6 / 6 | 0 | 0 | 6 | 0.000 s |
| `ref_cstimer_seconds_01` (whole seconds) | 5 / 5 | 0 | 0 | 4 | 0.035 s |
| `ref_cstimer_digital1_01` / `digital4_01` | 9 / 9 | 0 | 0 | 8 | 0.033 s |
| `ref_qiyi_old_01` / `02` | 85 / 85 | 0 | 0 | 74 | 0.033 s |
| `ref_qiyi_old_03` (hidden and hurried stops) | 6 / 9, hints for the other 3 | 0 | 0 | 4 | 0.084 s |
| **All** | **217 / 220** | **0** | **0** | **201** | 0.084 s |

Phone runs: csTimer 01 25 / 25 (2026-11-24); QiYi 01 and 02 55 / 55 and 30 / 30 (2026-11-25, before close calls); owner's checks of csTimer "solve", "digital 1", "digital 4" and a new flowtimer video (2026-11-26). Most of these videos were used to develop the readers, so these numbers are better than on footage never seen.

**How it works.** An answer key says what a video should give, and the debug *Scan report* (under *Find solves* in the editor) grades the app against it **without changing the list**. Each stage depends on the one before, so the report shows where a video fails:
1. **Timer:** was it found? CubeCut looks by itself (3.3-C), with nothing from the answer key. *NOT FOUND* is a result, and the report still runs.
2. **Reading:** the display is read 6 times in the 1.1 s after every expected stop (`gradeReading`): right, wrong or unreadable. Reset displays are left out.
3. **Scan:** Find solves from scratch: found, missed, false, wrong times, off-frame cuts (`compareScan`).

**Two kinds of answer key:**

| | List of times (`compareTimes`) | Reference file (`compareScan`) |
|---|---|---|
| Comes from | csTimer's CSV export, or a text file with one time per line | The editor's list, every solve checked by hand |
| Work for you | None | Minutes to an hour |
| Grades | Found, missed, false, wrong time | The same, plus reading and the exact cut frame |
| Use it for | Timers with a list of their times (csTimer) | Any timer, when the cut frames matter |

A list of times has no places, so it is lined up in order. A missed solve right next to a false one counts as one wrong time. Nothing CubeCut found goes into it, so it also catches solves the scan always misses.

**Recording reference videos.** Film the timers **as they are really used**. Don't change a font or a display so that CubeCut can read it: what fails is what we need to know.
- 1080p at 60 fps, with the phone on a stand for most videos;
- raw and unedited, 10–15 solves (5–10 min), with normal pauses, scrambles and fumbles;
- for csTimer: start a new session first, so its list holds only the filmed solves;
- **old footage is fine too**, as long as there is a list of times (from csTimer, or read from the video and checked by a second reading);
- what's special about it in the file name, e.g. `ref_cstimer_default_dim_01.mp4`.

**Where the videos live.** On the phone (don't delete them: every change is re-measured there), plus a copy in a PC folder outside the repo, `D:\CubeCutRef`, with the lists of times. **Never committed.**

| Set | Videos | For |
|---|---|---|
| **1 (first)** | csTimer as you use it: **easy** (good light, straight on) and **hard** (dim, steep angle, hands over some stops) | 3.3-C |
| **2** | QiYi as you use it: easy and hard | Seven-segment digits |
| 3 | A phone timer app (note its name), Stackmat, GAN; one video with the camera moved mid-session | 3.3-C |
| 4 | **Edge cases** on any timer: a time already showing at the start, holds over 10 s, many 4s and 7s, a quick reset; glare; moiré / flicker | 3.3-B (dropped) |
| 5 | The display in different places and sizes in the frame; +2 / DNF marks on the display; a solve over a minute; a mixed-puzzle session | 3.3-C, 3.3-E (dropped) |

**A list of times (csTimer):** nothing to do in the app.
1. Export the list: csTimer's session manager → `...` on the session → *Export CSV*. The whole session is exported.
2. Copy the video and the CSV to `D:\CubeCutRef`, with the same name.

**A reference file (any timer):** debug build (run from Android Studio, or `./gradlew installDebug`).
1. Import the video and run *Find solves*. If the timer isn't found, add the solves by hand.
2. Make the list exactly right. Check **every** solve, not only the flagged ones, and the gaps between them:
   - delete false solves; add missed ones (*Add a missed solve* at the first frame of the final time);
   - correct times in *Edit*;
   - put each cut on the **first frame that shows the final time**: in *Edit*, use the 0.5 s / 0.1 s buttons, then finish with **◂ 1 frame / 1 frame ▸**. Leave cuts that are already on the right frame alone.
3. *Scan report (debug)* → pick the timer → *Save file…*. Copy the file to `app/src/test/resources/groundtruth/`; `groundTruthFiles_areValid` checks it on every test run.
4. *Scan report (debug)* → *Compare with the list* → *Copy*. This is the video's "before" row in the table above. Don't change the video's list afterwards.

The report ends with *How it was found*: what the finder did and learned, how long each part took on this phone, and which solves were flagged. A list of times can't grade the cuts; for csTimer videos with known places, a reference file (JSON, in `D:\CubeCutRef`) can.

The answer key stays valid however the timer is found.

**After every scan or reader change:** install the new debug build, open each reference video, run *Scan report (debug)* → *Compare with the list* (or *Compare with a file…* for a list of times, after a reinstall, or on another phone) → *Copy*. A change ships only if no video gets worse. 3.3-Z writes the before and after numbers here.

**File format** (`GroundTruth.kt`; `format` 1). `stopSec` is the cut to the millisecond and `time` is what the timer showed (`""` = not checked). Left-overs are never listed.
```json
{ "format": 1, "video": "My_movie_7.mp4", "timer": "csTimer (PC)", "durationSec": 212.3, "note": "",
  "solves": [ { "stopSec": 41.233, "time": "12.412" } ] }
```
Files made before 4.0 may also hold a `setup` (the timer set up by hand); it is ignored.
`timer` is one of `TIMER_KINDS`. A found solve within 2 s of an expected one is matched to it (closest pairs first, each used once): further than that, it's a miss plus a false solve. The report lists every miss, false solve, wrong time and cut more than one frame off, with its place in the video.
