# Glossary

Domain words, what they mean in CubeCut, and their names in the code.

## Domain terms → code

| Term (as the UI says it) | Meaning | In code |
|---|---|---|
| **Session / video** (*footage* in the code) | One imported raw recording, plus everything saved about it. The Gallery's **Sessions** tab lists them (called *Footage* until 4.0-A, 2026-11-26; the code keeps the old name, roadmap 4.0-A, kept in git at tag `v4.0.0`) | `Footage`, table `footage`, `footageId`, `GalleryUiState.tab` 1; "session" in older names (`OpenedSession`, `SessionStore`) |
| **Solve** | One timed attempt found in the footage | A `CutItem` that is not a left-over |
| **Cut / stop / first frame** | The first frame on which the stopped timer shows the final time. Everything is measured from it | `CutItem.stopSec`, `cuts.stop_sec`, `FoundSolve.stopSec` |
| **Time** | The solve time as displayed, e.g. `11.263` or `1:02.34` | `timeText`; seconds via `parseTimeSeconds` |
| **Clip** | The piece of video exported for one solve. Always computed, never stored | `Clip`, `computeClips` |
| **Solve only / with scramble** | The two clip modes. *Solve only* starts at the time on the timer plus the before buffer, counted back from the cut. *With scramble* starts where the previous cut's clip ended | `includeScramble` (per cut), `scrambleAll` (per video: the editor's all-clips switch, or the Gallery's selection switch with a whole video ticked), `Clip.withScramble` |
| **Padding** (before / after; "Extra time" in 3.2–4.0 builds, "buffer" in code and older docs) | Extra seconds before the solve (solve-only clips) and after the cut (all clips). Explained behind the ⓘ next to every *Padding* heading (`PADDING_HELP`, `PaddingHeading`). Default 2.5 s. From 3.2 a clip can have its own (*Custom*) instead of *Same as video*. (4.0-M) One clip's *Before* can go past 8 s with *Up to the start of the video* (on while it is over 8 s) | Per video: `Footage.beforePad` / `afterPad`, `footage.before_pad` / `after_pad`. Per clip: `CutItem.beforePad` / `afterPad`, `cuts.before_pad` / `after_pad` (null = follows the video), `PadEditor`, `roomBefore` (`ClipSettings.kt`) |

| **Clip settings (all at once)** | (4.0) The scramble and padding of many clips in one go: ticked clips, ticked sessions, or every video from the *Clip settings* button, which also sets what new videos start with. Whole videos take it as their video setting and every clip follows it again | `ClipSettingsDialog`, `ClipSettingsChoice`, `ClipDefaultsDialog` (`ClipSettings.kt`); `ClipSettingsAsk`, `applyClipSettings`, `GalleryUiState.newScramble` / `newBefore` / `newAfter`; `SessionStore.applyVideoClipSettings` |
| **Event tag** | (4.0-M) What was solved: 3x3, 3x3 OH, 3x3 BLD, (4.1) every other WCA event (3x3 MBLD, 3x3 FMC, 4x4 BLD, 5x5 BLD), 2x2…, FTO, Relay, PLL attack, or *Other* with a typed name. (4.1) Its logo is its puzzle's, lying on a hand for OH, under a sleep mask for BLD (also typed ones, such as *6x6 BLD*), two under one mask for MBLD, with a pencil for FMC and a sword across it for PLL attack. Set on a video; a clip follows it unless the clip has its own. *Not this event* (editor) = the clip is not tagged. Before 4.0 it was a **puzzle** and a **solve type** (*Type* before that; *category* in the code), joined at the v13 upgrade ("3x3" + "OH" → "3x3 OH"). Its logo is the puzzle's it starts with. **In the code it is still called *puzzle*** | `TagKind.EVENT`, `EVENTS`, `LOGO_PUZZLES` / `logoPuzzle`, `eventOf` / `clipEventOf` (the conversion), `NO_TAG`, `resolveTag` (`Tags.kt`); `TagDialog` (`TagPicker.kt`); `Footage.puzzle`, `CutItem.puzzle` (`''` = follows the video), `GalleryClip.puzzle` / `tagText`, `updateFootageTags`, `updateCutTags`; the `puzzle` columns (`category` unused since v13) |
| **Group / time band** | (4.0) Clips under headings by session, event or time band (*Sub-10* = below 10 s; bands widen with the time); sessions by month. A folded group shows only its heading; *Fold all* / *Open all* does every group of the tab. While ticking, a heading's *Select all* ticks its group | `ClipGroup`, `ListGroup`, `GroupRow`, `timeBandUpper`, `groupByEvent` (`Grouping.kt`); `GalleryUiState.clipGroup` / `footageByMonth` / `folded`; `FoldAllButton`, `clipGroupSelect` / `videoGroupSelect` → `GroupSelect` (`GalleryScreen`) |
| **Cube / place tag** | (4.0-F) The cube model used (your own names, typed once with *New cube*, then picked from the names already used) and where the video was filmed (*Home*, *Competition*, *Other*). The cube works like the event (a clip may have its own); the place is the video's only. All three kinds are listed in `TagKind` | `TagKind`, `PLACES` (`Tags.kt`); `Footage.cube` / `place`, `CutItem.cube`, `GalleryClip.cube` / `place`, `updateFootageCubePlace`, `updateCutCube`; filters `GalleryUiState.cubeFilter` / `placeFilter` |
| **Timer held up at the end** | (4.0-L) A competition video: the timer is only shown after the solve, close up. Its time is read there, and the cut is where it is first shown | `findEndDisplay`, `EndDisplay`, `END_NOTE`, `END_UNSURE_NOTE` (another time read too: marked to check), `END_EXTRA_BEFORE` (`EndDisplay.kt`); `ScanTiming.endSec`; `AutoScanResult.atTheEnd` → place `COMPETITION` (`Tags.kt`) |
| **Penalty filter** | (4.0-F) Any / With penalty / +2 / DNF / No penalty, over the penalties set by hand | `PenaltyFilter` (`Penalty.kt`), `GalleryUiState.penaltyFilter` |
| **Penalty (+2 / DNF)** | +2 can be added several times; DNF shows the time in brackets. The time on the timer is kept as it was filmed. Shown as `13.263 (+2)`, `15.263 (+2×2)`, `DNF(11.263)`; in file names `13.263s_plus2`, `15.263s_plus2x2`, `DNF_11.263s` | `CutItem.plus2Count`, `CutItem.dnf`, `cuts.plus2_count` / `dnf`, `updateCutPenalty`; `Penalty.kt` (`shownTime`, `titleTime`, `fileTimePart`, `penalisedSeconds`, `renamedExportName`); `PenaltyPicker`, `rememberExportRenamer` (`ClipSettings.kt`) |
| **Share** | (4.1) Hands clip files to Android's share window (other apps: editors, TikTok…). A clip without a file is exported first. Not the same as *Shared on*, which only records where a clip was posted | `shareClipFiles`, `shareFileOf`, `inSolveOrder`, `shareTicked`, `askShare`, `confirmShareExport` |
| **Shared on** | The platforms a clip was posted to, separate from the note. Set with the viewer's chips, or (4.1) for ticked clips in *Set tags…*; *Filter* → *Shared on: X* / *Not shared yet* | `CutItem.sharedOn`, `GalleryClip.sharedList`, `cuts.shared_on`, `encodeSharedOn` / `decodeSharedOn`, `toggleShared`, `applySharedChoice`, `sharedOnAll`, `TagChoice.shared`, `sharedMatches`, `updateCutSharedOn`, `GalleryUiState.sharedFilter`, `SocialChip` |
| **Session / single solve** | A video of several solves, or of one (*Single solves* on the Sessions tab, `isOneSolve`). Since 4.0-C both are imported and scanned the same way. Before 4.0 a single solve could also be imported as it is (*One solve*, 3.2-F): its time is typed, it may be trimmed, it stops where its clip ends; those still work | `isOneSolve`, `FootageKind` (`Gallery.kt`); `Footage.kind`: `KIND_SESSION` / `KIND_SINGLE`, `Footage.isSingle` / `isTrimmed`; trim in `Footage.trimStartSec` / `trimEndSec`; `singleRange`, `clipsFor`; `SessionStore.updateSingle`; `SingleSolveDialog`, `KnownSingleDialog` (`SingleSolve.kt`); `GalleryClip.placeText` ("One solve") |
| **Scan queue / progress panel** | (4.0-B, 4.0-C) Find solves in the background, one video after another; the Gallery's slim bar above the tabs shows the batch as a whole (`AnalysisQueue.batch`, `batchProgress`, weighted by video length) and lists every video and how its scan ended; *Cancel all*, *Scan again*. The Sessions tab filters by scan state: `ScanFilter` (*Not scanned*, *Timer not found*, *Places to check*), `scanFilterMatches` | `AnalysisQueue`, `ScanJob`, `ScanState`, `ScanOutcome`, `Footage.scanState` (`SCAN_QUEUED`, `SCAN_NO_TIMER`, `SCAN_ASKS`); `ScanProgressPanel` (`ScanProgress.kt`), `scanBadgeText` |
| **Boundary (previous cut)** | Where a with-scramble clip starts: the end of the previous cut's clip, whether or not that cut is exported | Inside `computeClips` |
| **Left over** | A time already on the display when the video began, from an earlier solve. The scan reports it; since 4.0 it is never saved or listed (before, it was kept switched off as *Not a clip*) | `isLeftover()`, `withoutLeftovers()`, `LEFTOVER_NOTE_START` (`FinderScan.kt`) |
| **Not a solve** | (4.0) The viewer's red button next to *It's fine*, on a clip flagged *check*: deletes the solve after a warning | `NotASolveButton` (`ClipSettings.kt`), `confirmNotSolve` in `ClipViewer`, `SessionStore.deleteCut` |
| **Check / needs a check** | A solve flagged for the user to look at: a scan note or a timing warning | `CutItem.noteNeedsCheck()`, `checkCuts` / `CutChecks.warnings`, `GalleryClip.needsCheck`, `AppColors.check` (amber) |
| **Too close / overlap / too fast** | The three timing checks | `checkCuts`, `MIN_SOLVE_CYCLE_SEC`, `SLACK_SEC` |
| **It's fine / Mark all as checked** | Clears a check | `CutItem.reviewed`, `cuts.reviewed`, `markCutReviewed` |
| **Edited** | The user changed this cut, so a re-scan must leave it alone | `CutItem.edited`, `cuts.user_edited` |
| **Added by you** | A solve added with *Add a missed solve at the playhead* | `ADDED_BY_YOU_NOTE`, `startManualCut` |
| **Not found again** | An untouched cut that the latest Find solves didn't see | `NOT_FOUND_AGAIN_NOTE` (`mergeRescan`) |
| **Find solves / scan** | Reading the timer along the whole video to find the cuts | `runFindSolves`, `AnalysisQueue` (4.0-B, `ScanJob`), `analyzeByItself`, `scanFoundTimer` / `scanHeldTimer` / `scanSegments`, `analyzing` (the per-video lock in the editor) |
| **Re-scan** | Find solves on a video that already has cuts. The results are merged | `mergeRescan`, `RescanResult` |
| **Ground truth / reference video** | (3.3-A) A video whose correct solves are known: a JSON file fixed by hand, or only the times in order (csTimer's export) | `GroundTruth`, `ExpectedSolve`, `parseTimesList`, `src/test/resources/groundtruth/` |
| **Scan report** | (3.3-A, debug builds) Grades finding the timer, reading and Find solves against the ground truth without changing the list. Runs even when there is no timer | `ScanReportHost`, `runScanReport`, `runScanReportStages`, `gradeReading`, `compareScan`, `compareTimes`, `scanReportText`, `timesReportText` |
| **Exported** | A file exists in `Movies/CubeCut`, is not trashed, and opens | Table `exports`, `ExportedClip`, `recordExports` |
| **New** | (4.0-D) A clip found by a scan that was never opened in the viewer or exported. *Mark all as seen* clears every badge | `cuts.seen_ms`, `CutItem.seenMs` / `isNew`, `isNewClip`, `GalleryUiState.newOnly` / `seenKeys`, `markCutSeen`, `markAllSeen` |
| **Export only** | A clip whose raw video is gone, shown from its exported file | `GalleryClip.exportOnly` |
| **Solve deleted** | An exported file whose cut was deleted in the editor | `GalleryClip.solveDeleted`, `index = -1` |
| **Recently deleted / trash** | Items CubeCut moved to Android's trash | `trashed_ms`, `loadTrash`, `createTrashRequest` |
| **Forget (session)** | Delete CubeCut's records of a video. The file is untouched | `SessionStore.delete`, `releaseAccess` |
| **Reconnect video** | Attach a new file link to a saved session | `SessionStore.relink` |
| **Backup / restore / reconnect in bulk** | A JSON file of the saved data (no videos) the user saves; restore adds what the phone lacks; *Reconnect videos* / *Reconnect exported clips* match many picked files at once | `Backup.write` / `restore`, `BackupDialog` (`Backup.kt`), `SessionStore.restoreVideo` / `reconnectVideos` / `reconnectExports`, `matchVideo`, `matchExport`, `BACKUP_FORMAT` |
| **Gallery: Clips / Sessions tabs** | The two tabs of the start screen (*Sessions* was *Footage* before 4.0) | `GalleryScreen`, `GalleryUiState.tab` (0 = Clips, 1 = Sessions) |
| **Viewer** | The full-screen clip player with the swipe-up sheet | `ClipViewer`, `ui.detail` |
| **Replay** | The viewer's auto-replay switch: clips loop while it is on | `GalleryUiState.autoReplay`, `REPEAT_MODE_ONE` |
| **Editor** | The per-video screen for finding and fixing solves | `EditorScreen`, `EditorRequest` |
| **Where you were** | The brief blue highlight after returning to the Gallery | `flashClip`, `flashFootage`, `FlashTarget` |

## Technical terms

| Term | Meaning |
|---|---|
| **Hold** | The stretch during which a stopped timer keeps showing its final time |
| **Look-alike** | Two readings of the same length that differ in one digit by 1↔4 or 1↔7, the reader's known errors (`confusable`) |
| **Reader** | Turns a straightened black-and-white picture of the display into digits. `DisplayReader`; `SegmentReader` (seven-segment). Solid digits are read without one: `SolidDigits.kt` |
| **Held timer** | A timer found by its final times, because it shows no running time with decimals. `FoundTimer.held` |
| **Finder** | Finds the timer by itself: a number that rises with the clock, then freezes. `TimerFinder.kt` |
| **Grid** | Where the digits of a seven-segment number stand: slope, lean, distances. `SegmentGrid` |
| **Hint** | A stretch of the video where a solve may be missing, and why. Never a clip. After a scan in the background (4.0-G) a card says "N places to check": tapping it (or *Check N* in the progress list) opens them; it never pops up by itself | `MissedHint`, `MissedHintCard`, `MissedHintsDialog`, `GalleryData.hints`, `EditorRequest.atHint` |
| **Set up by hand** | Until 4.0: a timer marked with four dots and a typed number, the backup when the finder found none. Removed in 4.0-0; what CubeCut can't read is added by hand in the editor | (gone: `TimerReader.kt`, `TimerSetupScreen.kt`, `SolveAnalyzer.kt`) |
| **Confirmed by the clock** | Start to stop, from the running readings, equals the time on the display. `FinderScan.checkClock`, `CLOCK_NOTE` |
| **Quick read** | Reading at the display's previous position without running the shape finder (`lastQuad`) |
| **Frame source** | Where the scan gets frames: `GraySource`; `CodecSource` (fast) with the `RetrieverSource` fallback, both behind `AutoSource` |
| **Y plane** | The brightness part of a decoded frame, which is all the reader needs |
| **ORB / RANSAC / homography** | Feature points, robust fitting and perspective transform. Together they locate the timer (`ShapeFinder`) |
| **Keyframe** | A frame that decodes on its own. Lossless clips must start on one |
| **MediaStore** | Android's media database. Exports are inserted there; trash requests go through it |
| **Foreground service** | A service with a visible notification that keeps the app alive (`AnalysisService`) |
