# CubeCut architecture

How the app is put together, the rules that keep it working, where to find things, and recipes for common changes.
Detail lives one level down:
- [app/README.md](app/README.md): file by file.
- [docs/algorithms.md](docs/algorithms.md): scan, digit reading, clip maths.
- [docs/data-model.md](docs/data-model.md): database and identity rules.
- [docs/android.md](docs/android.md): platform, permissions, release.
- [docs/adr/](docs/adr/): why things are the way they are.

## Shape of the app

There is one Gradle module, `:app`, and one flat package, `com.example.cubecut`. The app has no ViewModel, no Navigation Compose, no DI framework and no networking ([ADR-0003](docs/adr/0003-single-module-plain-compose-state.md)). State lives in composables and in a few Kotlin `object` singletons.

```mermaid
flowchart TB
  subgraph UI["UI (Compose)"]
    MA["MainActivity.kt<br/>AppRoot · EditorScreen"]
    GA["Gallery.kt<br/>GalleryScreen · ClipViewer · GalleryUiState"]
    TL["Timeline.kt"]
    NT["Notes.kt · Theme.kt · FilmingGuide.kt"]
  end
  subgraph Domain["Pure logic (no Android UI)"]
    TF["SolidDigits.kt · TimerFinder.kt · FinderScan.kt · HeldFinder.kt · HeldScan.kt · EndDisplay.kt<br/>find, learn, scan"]
    SF["SegmentRows.kt · SegmentGrid.kt · SegmentFinder.kt · SegmentTracker.kt<br/>seven-segment timers"]
    MS["MissedSolves.kt<br/>where a solve may be missing"]
    RM["RescanMerge.kt<br/>merge · checks"]
    CE1["ClipExporter.kt<br/>CutItem · computeClips"]
  end
  subgraph Vision["Frames"]
    AU["AutoScan.kt<br/>analyzeByItself: video to the pure parts"]
    FS["FrameSource.kt<br/>CodecSource · RetrieverSource · AutoSource"]
  end
  subgraph Platform["Storage & platform"]
    SS["SessionStore.kt<br/>SQLite"]
    CE2["ClipExporter object<br/>MediaMuxer → MediaStore"]
    TH["Thumbnails.kt · MediaTools.kt"]
    AQ["AnalysisQueue.kt<br/>Find solves for the whole app"]
    AS["AnalysisService.kt<br/>foreground notification"]
  end
  MA --> AQ & RM & CE1 & SS & TL & TH
  GA --> AQ & SS & CE1 & CE2 & RM & TH
  AQ --> AU & AS & SS & RM
  AU --> FS & TF & SF & MS
  CE2 --> CE1
```

```mermaid
flowchart LR
  app[":app"] --> compose["Compose BOM + Material3<br/>(gradle/libs.versions.toml)"]
  app --> media3["androidx.media3 exoplayer + ui 1.10.1"]
  app --> androidx["core-ktx · lifecycle-runtime · activity-compose"]
```
The versions are defined in [app/build.gradle.kts](app/build.gradle.kts) and [gradle/libs.versions.toml](gradle/libs.versions.toml).

## Navigation

There is no nav graph. `AppRoot` (`MainActivity.kt`) holds `editor: EditorRequest?`. When it is null the app shows `GalleryScreen`; otherwise it shows `EditorScreen`. Everything else is an `if (state != null)` overlay inside those screens, or an `AlertDialog`. Back is handled by `BackHandler`s.

```mermaid
stateDiagram-v2
  [*] --> ClipsTab
  ClipsTab --> SessionsTab: swipe / tab
  SessionsTab --> ClipsTab: swipe / tab
  ClipsTab --> Selecting: long-press / drag
  Selecting --> ClipsTab: ✕ / Back
  Selecting --> ExportDialog: Export
  SessionsTab --> SessionOptions: ⋮
  SessionsTab --> SelectingVideos: long-press
  SelectingVideos --> SessionsTab: ✕ / Back
  ClipsTab --> ClipViewer: tap clip (ui.detail)
  Selecting --> ClipViewer: corner arrows
  ClipViewer --> ClipsTab: Back (flashClip)
  ClipViewer --> Editor: Editor button (seekSec)
  SessionsTab --> Editor: tap video (openFootage)
  ClipsTab --> SessionsTab: Import video (OpenMultipleDocuments; scans queued)
  SessionsTab --> Editor: progress panel Open / Add by hand
  Editor --> SessionsTab: Gallery button / Back (flashFootage)
  Editor --> ClipViewer: View on a card (ui.openClip)
```
The Gallery and Editor both open `AboutDialog` from the credit line (`AuthorCreditLine`, which also says *Join the Discord ›*). The Gallery's ⋮ menu opens Settings, Sort, Filter and Recently deleted, and *Join the Discord* (`openLink(DISCORD_URL)`, [ADR-0021](docs/adr/0021-link-out-to-the-discord.md)). Each dialog is a boolean or nullable "target" flag in the screen that owns it.

## Data flow

### Find solves
(4.0-B) Find solves runs in **`AnalysisQueue`**, for the whole app ([ADR-0018](docs/adr/0018-app-wide-analysis-queue.md)). The editor's `runFindSolves` saves the list, then `AnalysisQueue.enqueue`; the queue scans one video after another and saves the result itself; the editor (if open on that video) and the Gallery reload when it ends. A scan calls `analyzeByItself` (`AutoScan.kt`) on one frame source: `findTimer` → `scanFoundTimer`, or for a seven-segment timer `findSegments` → `SegmentTracker.follow` → `scanSegments`, or for a timer found by its final times `scanHeldTimer`. It can end with a question (`TimerQuestionDialog`) or *Couldn't find the timer* (`NeedsUser`); the solves are then added by hand. (Until 4.0-0 a timer set up by hand was the backup: [ADR-0017](docs/adr/0017-finder-first-setup-by-hand-as-backup.md).)
```mermaid
sequenceDiagram
  participant E as EditorScreen.runFindSolves
  participant Q as AnalysisQueue
  participant A as analyzeByItself (AutoScan)
  participant F as AutoSource (FrameSource)
  participant P as finders and scans (pure)
  participant M as mergeRescan / checkCuts
  participant DB as SessionStore
  E->>DB: saveSession (the list as it is), staleCuts = true
  E->>Q: enqueue(footage) (analyzing = isBusy(footageId))
  Q->>Q: AnalysisService.start, one video at a time
  Q->>A: Dispatchers.Default, isCancelled = job.cancelAsked
  loop each picture asked for
    P->>F: gray(t)
    F-->>P: GrayPic (Y plane) or fallback retriever frame
  end
  P-->>A: ScanResult(FoundSolve list, readableFraction, trace)
  A-->>Q: AutoScanResult (scan, timer place, or the choices to ask)
  Q->>DB: saveFoundTimer, loadCuts and loadExports again
  Q->>M: mergeRescan(saved, found, exportedStops)
  Q->>DB: saveSession, markScanned, saveHints
  Q->>Q: job DONE / NO_TIMER / ASKS, finished++, AnalysisService.stop/notifyDone
  Q-->>E: the job's state changes: loadCuts, loadHints, staleCuts = false
```

### Export (Gallery only)
```mermaid
flowchart LR
  sel["Gallery selection<br/>or viewer 'Export'"] --> efs["exportFromSession<br/>(reload cuts from DB)"]
  efs --> cc["computeClips(cuts, beforePad, afterPad, dur)"]
  cc --> ex["ClipExporter.export<br/>lossless remux"]
  ex --> ms["MediaStore Movies/CubeCut<br/>IS_PENDING → 0, read back DISPLAY_NAME"]
  ex --> rec["SessionStore.recordExports<br/>(same IO block)"]
```
Clips are never stored. Editor, Gallery and export all call `computeClips` on the saved cuts, so they always agree.

## Invariants (break these and something breaks)

1. **Nothing touches a video or its `cuts` while it is being scanned.** Since 4.0-B the lock is **per video**: `AnalysisQueue.isBusy(footageId)`. In the editor `analyzing` is that lock (or the debug scan report): any new editor action that changes the list must be disabled while it is true, and a list shown while its video is scanned is stale (`staleCuts`) and must never be saved. In the Gallery, Forget, Delete video and Reconnect are off for a busy video, and the equivalent guard for exports is a running batch export (`batchDone >= 0`). `CodecSource` and the scans' memos are not thread-safe: each scan opens its own.
2. *(Gone in 4.0-0: the timer engine and its native memory went with the setup by hand. The number is kept so the others don't move.)*
3. **`footageId` is set to null first and set last when the editor switches videos.** This stops the debounced autosave from writing one video's cuts into another video's record.
4. **Any user change to a cut sets `edited = true`** (or `user_edited` in SQL). Otherwise a re-scan overwrites it. The all-clips scramble switch is a video setting, so it does **not** count. See [ADR-0013](docs/adr/0013-rescan-merge-keeps-user-edits.md).
5. **Re-scan matching uses the solve span only, never the scramble.** See `sameSolve` in `RescanMerge.kt`.
6. **Exports link to cuts by `stop_sec` (within `SAME_SOLVE_SEC` = 0.05 s), not by id.** `cuts.id` is regenerated on every `saveSession`, so a moved cut must move its export record. `pendingMoves` and `saveSession` handle this. See [data-model.md](docs/data-model.md#how-exports-link-to-cuts).
7. **"Exported" means the file is not trashed and still opens.** Use the Gallery's rule; never just check that an export row exists.
8. **Nothing is ever deleted for good.** User media goes through `MediaStore.createTrashRequest` after a visual warning. See [ADR-0008](docs/adr/0008-never-delete-permanently.md).
9. **Every schema change bumps `DB_VERSION` and adds a new `if (oldVersion < N)` step in `onUpgrade`.** Never edit an old step. There is no downgrade path.
10. **Colours come only from `MaterialTheme.colorScheme` or `AppColors` (`Theme.kt`).** Fixed colours are allowed only over pictures, in the black viewer and in the deliberately dark timeline panel. Never import `com.example.cubecut.ui.theme`, which is dead template code (see [known-issues](docs/known-issues.md)).
11. **A `DisplayReader` returns `null` when unsure.** The vote relies on unreadable frames rather than wrong guesses.
12. **Keep the `RetrieverSource` fallback.** It is the only protection on untested phones and decoders. See [ADR-0007](docs/adr/0007-mediacodec-frame-source-with-fallback.md).
13. **Check words.** When you change the wording of a scan or check note, update `CHECK_KEYWORDS` (`MainActivity.kt`) so the amber highlight still finds it.
14. **Playhead-driven values are read while drawing, not during composition** (pass `() -> Long`). A coroutine that outlives recompositions calls the newest local functions through `rememberUpdatedState`. Work started with `withContext(IO)` records its own result inside the same block.
15. **Never add the INTERNET permission, and never remove the author credit or the licence headers.** See [ADR-0001](docs/adr/0001-offline-classic-cv-no-ml.md) and [NOTICE.md](NOTICE.md).

## Where to look for X

| I want to change… | Look at |
|---|---|
| How solves are detected, voting, first-frame search | `scanFoundTimer` (`FinderScan.kt`, steps at its top), `scanHeldTimer` (`HeldScan.kt`), `SegmentTracker.scanSegments`. Background in [algorithms](docs/algorithms.md#1-finding-solves) |
| How digits are read; supported fonts | `SolidDigits.kt` (fonts in `assets/digit_shapes.bin`), `SegmentGrid.kt` |
| Hints where a solve may be missing | `MissedSolves.kt` (pure), `MissedHintCard.kt` (the card); `SessionStore.saveHints` / `setHintDismissed`; `hints` / `hintCard` in `EditorScreen` |
| Finding, following and scanning a seven-segment timer | `SegmentFinder.kt`, `SegmentTracker.kt`, `SegmentGrid.kt`, `SegmentRows.kt`; the scan itself is `FinderScan.kt` |
| A timer that hides its running time or shows whole seconds | `HeldFinder.kt`, `HeldScan.kt`; `FoundTimer.readHeld` |
| A timer held up to the camera at the end (competition videos) | `EndDisplay.kt` (`findEndDisplay`, `fitsOneSolve`), called first in `analyzeByItself` (`AutoScan.kt`); its line in *Copy report*: `ScanTiming.endSec` (`ScanProgress.kt`) |
| When a search is worth going on: what each search saw at each place (debug builds) | `SearchLog.kt`, passed into `findTimer` / `findSegments` / `findSegmentsNear` from `analyzeByItself`; kept and saved by `SearchLogFile` (*Save log*, `ScanProgress.kt`); PC: `ReferenceVideoTest.logsTheSearchLikeTheApp`; read with `D:\CubeCutRef\tools\searchlog.py` |
| Finding the timer; the question which one | `TimerFinder.kt`, `FinderScan.kt`; `AutoScan.kt` (glue and dialog); `SessionStore.saveFoundTimer` / `timerPlaceOf` |
| Where frames come from, decoder speed | `FrameSource.kt` (`openFrameSource`, `calibrate`) |
| Clip start/end, scramble, buffers | `computeClips` and `parseTimeSeconds` in `ClipExporter.kt`; one clip's own buffers: `PadEditor` (`ClipSettings.kt`; (4.0-M) past 8 s with `roomBefore`) in the Edit window and the viewer sheet
 (`ClipViewer.setPads`, then *Re-export now?* and the old file's trash warning) |
| Export file names and where files are written | `ClipExporter.fileName` / `safeTitle` / `openOutput`; the tag comes from `tagOf` in `exportFromSession` and `ClipViewer.doExport`; the penalty part from `fileTimePart` (`Penalty.kt`) |
| Sharing clips (4.1) | `Share.kt` (`shareClipFiles`, `shareFileOf`, `inSolveOrder`); in `Gallery.kt`: `shareTicked` and *Share N clips?* (`askShare`), the viewer's *Share* (`confirmShareExport`, `doExport(then)`). [ADR-0022](docs/adr/0022-share-clips-through-android.md) |
| Penalty (+2 / DNF), renaming an exported file | `Penalty.kt`; `PenaltyPicker` / `rememberExportRenamer` (`ClipSettings.kt`); the Edit window (`renameExportOf` in `EditorScreen`) and the viewer sheet (`ClipViewer.setPenalty`) |
| Re-scan merge, timing checks ("too close", "overlap", "too fast") | `mergeRescan`, `checkCuts` in `RescanMerge.kt` |
| Measuring a scan change (simulated and real footage) | `FinderScanTest`, `HeldTimerTest`, `SegmentFinderTest`, `MissedSolvesTest`, `ReferenceVideoTest` (`src/test`); ground-truth files in `src/test/resources/groundtruth/`; `GroundTruth.kt`; the debug *Scan report* (`ScanReport.kt`, `EditorScreen.runScanReport`). See [algorithms § 8](docs/algorithms.md#ground-truth-harness-33-a) |
| Adding a missed solve | `startManualCut` (`MainActivity.kt`); `solveAtPlayhead` / `solveOverlappedBy` (`RescanMerge.kt`) |
| Importing videos, re-import of a known video | (4.0-C) An `OpenMultipleDocuments` launcher (`importPicker` in `GalleryScreen`) → `keepAccess` → `findImportedBefore` (`Reimport.kt`; one video: `ReimportDialog` / `KnownSingleDialog`; several: known ones skipped) → `importNew` → `SessionStore.openOrCreate` → `AnalysisQueue.enqueue`. Reconnect has its own `OpenDocument` launcher (`picker`, `relinkFor`). The editor has no import since 4.0-C |
| Single solves | Since 4.0-C any video with one solve: `isOneSolve`, `FootageKind` (the Sessions tab's switch). The old ones (3.2-F): `SingleSolve.kt`; `clipsFor` / `singleRange` (`ClipExporter.kt`); `updateSingle`, the missing-single case in `loadGallery`; in `Gallery.kt`: `exportable` (untrimmed = no export), the Sessions tab and Filter list leave them out, the viewer's time bar (`ClipViewer.setTime`) and *Edit* (`singleEdit`), *Delete video* / *Forget this solve* |
| Check filter, stepping through checks, *It's fine* | `stepCut`, `checkCut`, the *Only show solves to check* filter (frozen list: `frozen`, `inList`, `freezeList`) and `needsCheck` in `EditorScreen`; `checkCuts` (`RescanMerge.kt`); `CutItem.noteNeedsCheck()` |
| Database tables, migrations, video identity | `SessionStore.kt` (`Helper.onCreate` / `onUpgrade`, `openOrCreate`); [data-model](docs/data-model.md) |
| What the Gallery shows, tags, "Solve deleted" | `SessionStore.loadGallery`, `GalleryClip` |
| Event, cube and place tags | `Tags.kt` (`TagKind`: the list of kinds; lists, `resolveTag`; (4.0-M) the event in the `puzzle` fields, `eventOf` / `clipEventOf` for data from before 4.0, `logoPuzzle`), (4.0-F) the video tags window `tagVideos` in `GalleryScreen` (Sessions ⋮, ticked sessions, the import of one video), `knownCubes`, the filters `cubeFilter` / `placeFilter` / `penaltyFilter`;  `TagDialog` (`TagPicker.kt`), logos `PuzzleIcon` / `PuzzleBadge` (`PuzzleIcons.kt`; a new puzzle in `LOGO_PUZZLES` needs a case in `puzzleShapes` or it gets the plain cube); editor: the card untick and the import question in `EditorScreen`; Gallery: `TagFilterSection`, `setTagsForSelected` (whole video → `updateFootageTags`, like the scramble switch), the Sessions ⋮ menu and the viewer sheet (its tag button under the title, `ClipViewer.setTags`) |
| Adding a new tag kind | One entry in `TagKind` (`Tags.kt`); its columns (`SessionStore`: schema step, `FOOTAGE_SELECT`, `readFootage`, and `loadCuts` / `saveSession` if a clip may differ); `Backup.kt`; `withUserFieldsOf`; a section in `TagDialog` (`sections`, `follow`) and in the Filter window |
| Gallery sort / filter / persisted UI settings | `ClipKey`, `FootageSort`, `ExportFilter`, `sortClips`, `GalleryUiState` (`Gallery.kt`; tag and *Shared on* filters: `puzzleFilter` (the event), `sharedFilter`; (4.0) `fasterThan`, `clearClipFilters`) |
| Gallery groups with headings (4.0) | `Grouping.kt`; `clipRows` / `videoRows` in `GalleryScreen`, `ui.clipGroup` / `ui.footageByMonth` / `ui.folded`, `ClipGroupHeading` / `VideoGroupHeading`; (4.0-M) a heading's *Select all* while ticking: `clipGroupSelect` / `videoGroupSelect` → `GroupSelect` |
| *Shared on* | The viewer sheet's chips (`ClipViewer.toggleSharedOn`, `SocialChip`); (4.1) for ticked clips, the *Set tags…* window (`TagDialog(shared = …)`, `TagChoice.shared`, `setTagsForSelected`, `applySharedChoice`, `sharedOnAll`); `toggleShared`, `sharedMatches`, `SOCIAL_PLATFORMS` (`SessionStore.kt`); the Filter dialog |
| Multi-select, batch export and batch delete | `dragToSelect`, `selectable` / `exportable`, `runBatchExport`, `exportFromSession`, `setScrambleForSelected` (whole video → `SessionStore.setVideoScramble`), `startBatchTrash` and the `askDelete` dialog (`Gallery.kt`) |
| Full-screen viewer, its player, its flicker | `ClipViewer`, `PlayerOverlay` (`Gallery.kt`); read [algorithms §6](docs/algorithms.md#6-viewer-still-to-video-handover) first |
| Editor layout, solve cards, Edit window, delete/Undo | `EditorScreen` (`MainActivity.kt`): `deleteCut`, `requestDelete`, `pendingMoves`, `stepCut`, `pickSolveAt` |
| Timeline drawing, markers, taps | `Timeline.kt` (`onSeek`, `onPick`, `ClipBar`, `CROWDED_DP` / `ROOMY_DP`) |
| Thumbnails and the Edit window's frame picture | `ThumbCache` (`Thumbnails.kt`): `get`, `peek`, `frame`, `timerFrame` (zoomed onto the timer) |
| Notes, info buttons, message colours | `Notes.kt` (`InfoNote`, `InfoButton`, `kindOfMessage`) |
| *How to film* and its drawings; the competition question | `FilmingGuide.kt` (`FilmingGuide`, `ShownLateNote`, `START_QUESTION`; which clips: `mayStartLate`; over the video: `ClipViewer.asksStart`, and *Watch them* in the *Export N clips?* window, in `Gallery.kt`); opened by `GalleryUiState.filmingGuideSeen` (first launch) and `showGuide` in `GalleryScreen` (the ⓘ) and `EditorScreen` (*Couldn't find the timer*) |
| Colours, dark mode | `Theme.kt` (`CubeCutTheme`, `AppColors`, `ThemeMode`) |
| Background notification during Find solves | `AnalysisService.kt`, started and stopped by `AnalysisQueue` |
| Ticking several videos (Sessions tab) | `GalleryUiState.selectingVideos` / `selectedVideos`, `toggleVideo`, `startVideoSelection`; `askDeleteVideos` → `startVideoTrash` (one `createTrashRequest`, `PendingTrash.videos`); `forgettingMany`. A busy video can't be ticked |
| Scramble and padding for many clips at once | `ClipSettingsDialog` (`ClipSettings.kt`); in `GalleryScreen`: `clipSettingsFor` (`ClipSettingsAsk`), `applyClipSettings`, the *Clip settings* button and `ClipDefaultsDialog` (`newScramble` / `newBefore` / `newAfter`, used by `importNew`); `SessionStore.applyVideoClipSettings` |
| The New badge | `cuts.seen_ms`, `CutItem.isNew`, `isNewClip`; marked by the viewer (`ClipViewer(onSeen)` → `markCutSeen`), `recordExports` and *Mark all as seen*; the filter is `GalleryUiState.newOnly` ([data-model](docs/data-model.md#new-clips-v10)) |
| Progress panel, card marks, waiting scans after a restart | `ScanProgress.kt`; `scanBadgeText` (`Gallery.kt`); `footage.scan_state` and `AnalysisQueue.resume` (called by `AppRoot`) |
| Find solves in the background, the queue, the per-video lock | `AnalysisQueue.kt` ([ADR-0018](docs/adr/0018-app-wide-analysis-queue.md)); in the editor `runFindSolves` and the effect on `scanJob`; in the Gallery the reload on `AnalysisQueue.finished` |
| Trash, restore, Recently deleted | `createTrashRequest` launchers in `Gallery.kt` and `MainActivity.kt`; `SessionStore.setFootageTrashed` / `setExportTrashed` / `loadTrash` / `mediaStoreUriOf`; many exported files at once: `startBatchTrash` and `PendingTrash.batch` (one request) |
| Destructive-action warnings | `DangerButton`, `EffectLine`, `FootageHeader` (`Gallery.kt`) |
| Permissions, SDK, backup, signing | [docs/android.md](docs/android.md) |
| Backup file, restore, reconnect many videos / exports | `Backup.kt` (`Backup.write` / `restore`, `BackupDialog`); `SessionStore.restoreVideo` / `reconnectVideos` / `reconnectExports`, `matchVideo` / `matchExport`; format in [data-model](docs/data-model.md#backup-file-32-g) |
| Tuning numbers | [algorithms § Tuning map](docs/algorithms.md#7-tuning-map) |

## Recipes

### New full-screen view or screen
There is no router. Pick the composable that owns the context, either `GalleryScreen` or `EditorScreen`, and add a nullable state (`var x by remember { mutableStateOf<T?>(null) }`). Draw the view as an `if (x != null)` overlay at the end of the screen's root `Box`, and give it a `BackHandler` that clears the state. Copy `ClipViewer` (`ui.detail`).
- A view that must survive leaving the Gallery belongs in `GalleryUiState`, not `remember`.
- Without its own `BackHandler`, Back falls through to the screen underneath. `ClipViewer` has one.
- If the view starts work on the video, gate it on `analyzing` (invariant 1).

### New dialog
Use a boolean or a nullable "target" (`var confirmX by remember { mutableStateOf<Item?>(null) }`) and a Material3 `AlertDialog`. Write the text with `InfoNote`, `BulletLines` and `LeadAndBullets` (`Notes.kt`).
- **Destructive actions:** the picture or header first, then `EffectLine` rows (✓ stays, ✕ goes, ↺ can be restored), and a red `DangerButton` at the bottom. Copy the *Delete video* dialog in `GalleryScreen`.
- **Progress dialogs** that must not be dismissed use `DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)`.

### New persisted app setting (not per video)
1. Add a `mutableStateOf` field to `GalleryUiState` (`Gallery.kt`), read from `prefs` in its initializer.
2. Write it in `save()`.
3. Call `ui.save()` at every place the value changes. Nothing saves it automatically.
4. If it shows in Settings, add it to the Settings dialog in `GalleryScreen`.

### New per-video or per-clip field (for example a tag or a penalty)
1. **Schema:** add a column in `Helper.onCreate`, bump `DB_VERSION` and add an `if (oldVersion < N) ALTER TABLE … ADD COLUMN …` step (invariant 9).
2. **Model:** add the field to `Footage` (`SessionStore.kt`) or `CutItem` (`ClipExporter.kt`) with a default value. Read it in `readFootage` (and `FOOTAGE_SELECT`) / `loadCuts`. Add a unit test next to the ones in `app/src/test`.
3. **Writes:** `saveSession` deletes and reinserts every cut, so add the column to that insert. A single-field update from the Gallery needs its own `update…` function shaped like `updateCutScramble`, which also sets `user_edited = 1`.
4. **Re-scan:** a field only the user sets goes into `withUserFieldsOf` (`RescanMerge.kt`), so a re-scan carries it over. A user-set value must also mark the cut `edited` (invariant 4); Gallery writes do that through `updateCut`.
5. **Gallery:** expose it on `GalleryClip`, then wire sort and filter (`ClipKey`, `ExportFilter`, the Filter dialog, `GalleryUiState` persistence).
6. **Backup:** write it in `Backup.write` and read it with a default in `Backup.restore` (3.2-G).
7. Update [data-model.md](docs/data-model.md) and the CHANGELOG in the same commit.

### New display reader (another font)
Implement `DisplayReader` (`id`, `available`, `learn`, `read`, optionally `learnUnverified`) in `DisplayReaders.kt` and add it to `DisplayReaders.all`, cheapest first. The winning reader's `id` is stored in `DigitLayout.readerId`. `readerData` is free for the new reader's own data. Return `null` when unsure. Steps 1–3 of the pipeline (find, straighten, binarise) are shared. See [ADR-0014](docs/adr/0014-display-reader-seam.md).

### New tuning constant
Put it next to its siblings as a `private const val` at the top of the file that uses it, with a comment saying what it trades off. Add it to the [tuning map](docs/algorithms.md#7-tuning-map). Only values that several files share go public (like `SAME_SOLVE_SEC`).

### New long-running job
1. Run it in the owning screen's coroutine scope on `Dispatchers.Default` (CPU) or `IO`.
2. Set a busy flag that disables conflicting buttons (invariant 1).
3. Set `view.keepScreenOn`.
4. Let it be cancelled: poll an `isCancelled` and rethrow `CancellationException`.
5. If it must survive leaving the app, start `AnalysisService` (or a sibling service) for its notification.

The work never runs inside the service ([ADR-0011](docs/adr/0011-foreground-service-for-notification-only.md)). It dies if the composable leaves.

### New import or file-picker path
Use `OpenDocument` and `SessionStore.keepAccess` so the URI survives restarts ([ADR-0005](docs/adr/0005-video-identity-heuristics.md)). Do not switch to the photo picker; that decision is settled.
