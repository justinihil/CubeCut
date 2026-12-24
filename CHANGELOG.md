# Changelog

All notable user-visible changes to CubeCut. The format follows [Keep a Changelog 1.1.0](https://keepachangelog.com/en/1.1.0/), and versions follow [Semantic Versioning](https://semver.org/).

While you work, add lines under **Unreleased**. On release, rename it to the version and date ([release steps](docs/android.md#release-process)).

Notes on history:
- 1.0.0, 1.1.0 and 2.0.0 were reconstructed after the fact and their dates were not recorded.
- Tag `v1.0` actually holds the 1.1.0 code (it already contains `DisplayReaders.kt`). There is no `v2.0.0` tag.
- `versionCode` was 2 for 2.0–2.0.2 and is 3 at both `v3.0.0` and `v3.0.1` (`versionName "3.0.0"` at both). It isn't known whether the shared 3.0.1 APK had code 3 or 4 (from a bump that was never committed). 3.1.0 uses 5, which is higher than either.
- 3.0.0 was built in phases (saved sessions, Gallery, re-scan merge, editor/Gallery split, new look, review fixes, test-pass fixes). Its entry describes the end result, not each phase. The phase-by-phase notes are in the git history of this file.

## [Unreleased]

## [4.1.0] - 2026-12-25

### Added
- **Every WCA event** is in the event list: **3x3 MBLD**, **3x3 FMC**, **4x4 BLD** and **5x5 BLD** joined, each next to its puzzle. A name you typed before exactly the same way becomes that button.
- **New logos:** 3x3 OH shows the cube lying on a hand, the BLD events the cube with a sleep mask over its middle, 3x3 MBLD two cubes under one mask, 3x3 FMC a cube with a pencil, PLL attack a cube with a sword across it, and FTO now looks like the puzzle (four faces of nine triangles). An event you type gets them too, such as *2x2 OH*, *6x6 BLD* or *Multi-BLD*.
- **Share** clips with other apps, such as a video editor, TikTok or YouTube: tick clips on the Clips tab and tap **Share**, or tap **Share** in a clip's details. A clip that isn't exported yet is exported first (CubeCut says so). Several clips go in the order you solved them; what happens next is up to the app you pick (some editors put them all on the timeline).
- **Shared on for many clips at once:** tick clips on the Clips tab, tap **Set tags…**, then tap the platforms. A platform only some of them have shows a dash: a tap sets it on all of them, another takes it off all of them.

### Fixed
- Exported clips no longer start with up to a second of pictures stacked at 0:00. Some editors (TikTok Studio) froze on the first picture or flashed the moment before the clip, and the clip's details said 63–65 fps instead of 60. Clips exported before keep the problem: export them again.
- The Sessions tab says *No videos match the filter* when the filter hides them all, not *No videos yet*.
- *Filter → Timer not found* no longer lists a video once you added a solve by hand, and the session list says *not scanned* after a cancelled scan.
- *Back up now*, *Restore* and *Reconnect* show how they ended in their own window.
- The progress list's **Check** button counts only the places left to check, and its percentage no longer goes back.
- The editor's top line no longer says *press Find solves* during a scan, or an old number of cuts after you add or delete one.
- Counts of one read right ("1 solve", not "1 solves"), and the hint while ticking clips is no longer cut off.

## [4.0.0] - 2026-12-04

The saved data is upgraded to database v13 on first start.

### Added
- **How to film:** the set-ups CubeCut reads well (a timer app on a screen, a timer on the desk, a competition solve), each with a short animation. It opens by itself the first time you start CubeCut; after that, tap the ⓘ next to *Import video*, or *How to film* under *Couldn't find the timer* in the editor.
- A competition solve whose clip leaves the scramble out asks **Did the clip start before your solve?** over the video when you view it, until you answer (*Yes*, or *No* to go to the padding). The padding in the viewer and the editor's Edit window asks it too. *Export N clips?* says how many ticked competition clips may start late, and how many ticked clips still need a check, with **Watch them** to look at each one first.
- A small line under the editor's solves, in its *Solve cards* ⓘ and in *How to film*: CubeCut can miss a solve or misread a time.
- **Join the Discord** for help, ideas and bug reports: in the ⋮ menu and the About window. The line at the bottom says so too. CubeCut only hands the link to Discord or your browser; it still never goes online.
- The About window shows the version, to mention in a bug report.
- **Competition videos:** when the timer is only shown at the end (you pick up the phone and hold it over the Stackmat after the solve), *Find solves* reads the time there first and lists the solve; its clip ends on the display and starts 4 s earlier than your padding, and the video's place becomes *Competition* if you hadn't set one.
- **Import several videos at once.** Each new video goes to the Sessions tab and *Find solves* starts on it by itself, one after another. Videos imported before are skipped and counted (with one video, *Imported before* asks as before).
- **Progress panel** above the tabs: one slim line for what is left ("1 scanning, 3 waiting · 34%", also in the notification), each video's own bar on its card; *Cancel all*, and *Scan again* for a cancelled video; tap it for every video and how it ended, with *Choose* (which number is the timer), *Add by hand* (timer not found), *Open* and *Cancel*. Results stay until *Clear finished*.
- Session cards say **Waiting to scan**, **Finding solves 40%**, **Timer not found** or **Choose the timer**. Waiting scans start again after the app was closed.
- The Sessions tab has a switch: **All · Sessions · Single solves** (every video with one solve, also the old single solves).
- **Filter the Sessions tab:** *Not scanned*, *Timer not found*, *To check* (solves to check and places where a solve may be missing, both).
- **Select several sessions:** hold a card on the Sessions tab and drag over others (or tap them), then **Find solves**; the bar has *Find solves* filled at the top, *Set tags…* and *Clip settings…* as light blue buttons, then *Delete videos* and *Forget* in red outline; the Clips tab's bar matches (*Export* alone at the top, a full-width *Delete exported files*); a delete that can't happen says why, then **Delete videos** or **Forget**, each with one warning for all of them.
- **Last copy of a solve:** deleting an exported clip whose original video is gone now warns in red that it is the last copy (also when several are deleted at once).
- **Cube and place tags.** A video (and a clip, for the cube) can be tagged with the cube model you used (your own list: type a name once, then pick it) and where it was filmed: *Home*, *Competition* or *Other*. Importing one video asks its tags while Find solves runs (*Skip* is fine); with several, tick them on the Sessions tab and tap *Set tags…*.
- **Filters** for cube, place, penalty (*With penalty*, *+2*, *DNF*, *No penalty*) and time (**Faster than [10] s**). *Clear all* now clears every filter.
- **Groups with headings:** *Sort → Group by* Session, Event or Time (sub-10, sub-11…) on the Clips tab, *Group by month* on the Sessions tab. Tap a heading to fold its group; *Fold all* / *Open all* under *Clip settings* does every group at once. While ticking, each heading has **Select all** for its group.
- **Padding before the solve past 8 s:** the switch *Up to the start of the video* under *Before*, in the viewer and the editor's Edit window. The slider then goes as far back as the video allows, with − / + for half a second. For a timer shown late after the solve, as at a competition.
- **Possible missed solves** after a scan in the background: the card says "N places to check" and the progress list *Check N*. Tap to see them; *Go there* opens the editor at that place, *Nothing here* drops it. Nothing pops up by itself.
- *⋮ → Open in editor* on the Sessions tab. A video whose timer wasn't found opens in the editor with the steps to add its solves by hand; its card stops saying *Timer not found* once it has solves.
- The viewer's *It's fine* looks as in the editor (an amber outlined button, then a green *✓ Checked*).
- **Clip settings for many clips at once:** tick clips or sessions, then *Clip settings…*: the scramble and the extra time for all of them, the sliders right there (clips with their own setting get them too). With nothing ticked, the light blue **Clip settings** button at the right of *Sort* / *Filter* sets what imported videos start with, and can apply it to every video (it hides while ticking). A note at the top of each window says which of the two it is. Exported files change only when exported again; the window says how many.
- **Not a solve** in the viewer, next to *It's fine* on a clip flagged *check*: a red outlined button that deletes the solve after a warning (its tags, penalty and note go; an exported file stays, shown as *Solve deleted*). Tapping the viewer's delete button when there is nothing to delete points to the editor for a find that isn't a real solve.
- An **ⓘ next to Padding** says what the before and after sliders do.
- **New badge** on clips you haven't opened or exported yet, with *Filter → Only new clips* and *⋮ → Mark all as seen*. Clips saved before the update count as seen.

### Removed
- **Import no longer asks "A session or One solve?"**: every video is scanned, and a video of one solve is cut like any solve (exported as a copy, which a penalty can rename). Single solves made before keep working as they are.
- The editor's own *Import video*: videos are imported in the Gallery.
- **The setup by hand** (four dots and a typed number) is gone, with *Read timer here* and the *Backup* part of the Setup box. CubeCut finds the timer by itself; when it can't, add the solves by hand in the editor. Solves found with a setup by hand stay as they are.
- *Which one is your timer?* offers **Neither of them** instead of *set up by hand*.
- **The editor's Setup box.** Padding and tags are set in the Gallery (*Clip settings*, *Set tags…*); the editor starts with *Find solves*.
- **Times already on the timer when the video begins** are no longer kept (they were listed in the editor as *Not a clip*). Saved ones go at the upgrade.

### Changed
- **Padding sliders always show** in the viewer and the Edit window: grey with "same as the video" while a clip follows its video; moving one gives the clip its own. A clip whose time was read at the end says its 4 s extra next to *Before*.
- **Find solves gets its pictures faster:** it only prepares the part of each picture around the timer (also for QiYi-like timers), skips frames no other frame needs, and its half-second steps may take a frame or two away when that needs less decoding (the cut itself is still found frame by frame).
- A QiYi-like display whose digits ghost while they change can no longer make a running time look like a stopped one that the clock then picks.
- **One Event tag instead of Puzzle and Solve type:** 3x3, 3x3 OH, 3x3 BLD, 2x2 to 7x7, Megaminx, Pyraminx, Skewb, Square-1, Clock, FTO, Relay, PLL attack, or your own. So 3x3 and 3x3 OH are separate groups, and a relay isn't tied to one puzzle. Your tags are kept: "3x3" with "OH" becomes "3x3 OH" (also from a backup). The filter, *Group by* and the import question use the event. A clip's tag window says the place is set on the Sessions tab.
- **The viewer shows a clip's tags under its title**, as a button with a tag icon ("3x3 OH · GAN 12 · Competition", or *Add tags*); tap it to change them. *Set tags…* and *Clip settings…* have a tag and a gear icon.

- **Videos filmed one after another are found faster:** Find solves first looks for the timer where it was in the video before (it still has to see it run), and then uses the digits learned in the video before if they read this video's times right (else it learns them as usual, without reading the same stretch twice). That saves most of the time for short single-solve videos, above all with a QiYi-like timer.
- **Save log** (debug builds) in the progress panel: every scanned video's search, place by place (what it saw and how long it had taken), saved as a text file where you choose. Nothing in the search changes.
- **Copy report** in the progress panel (tap the bar above the tabs): for every video, how long it waited, got ready, found the timer (and the seven-segment part of it), scanned, closed the video and saved, anything in none of those, how warm the phone was, and where the time went; its first line names the build. To paste into a message.
- While a video looks for its timer, its bar moves through the whole search, also when there is no timer to find (it stayed at a few percent).
- **A video without a timer gives up much sooner:** Find solves looks at about a third as many places (still twice what the hardest test video needed), and stops looking for a QiYi-like display when nothing in the picture could be one.
- **A video whose timer can't be read gives up about twice as soon:** the QiYi-like search stops after 10 places when nothing there ran with the clock or read as a time. In a batch of 163 videos that saved about half the time spent on *Timer not found* videos, and every timer found before was still found.
- **A video whose timer can't be read gives up sooner again:** the search for normal digits stops after 30 places where nothing counted up, and skips the slower search at full size. It goes on when the same few finished times keep showing at one place (a timer that hides the time while you solve). On a batch of 163 videos that saves about 35 s on each such video, and every timer found before is still found.
- **More times held up at the end are read:** a Stackmat display with thin, slanted digits right beside its power button was missed. Of 14 such videos of yours, 8 are read now instead of 4. A time read in many slightly different ways is marked to check, and a display reset to 0.000 gives no time.
- **The older Stackmat (G4, with a *SAVE* button) held up at the end is read too:** its digits sit on an arch along its curved window. Of your 5 such videos, 4 are read right and 1 is read wrong but marked to check. A video where nothing is held up at the end takes a moment longer to check.
- **A timer held up a few seconds before the end is read too,** when the phone is then put back down: all 4 such videos of yours are read now.
- **Looking for a QiYi-like timer is several times faster**, above all on busy pictures (a patterned mat) and in short videos.
- **Finding any timer reads less of the picture:** after the first picture of a place, only the part around its numbers.
- **Find solves goes on with the screen off:** the phone no longer falls asleep in the middle of a batch.
- If the phone's video decoder fails during a scan, it is started again instead of finishing the video the slow way (one video took 20 minutes instead of 3).
- If the fast way of getting pictures doesn't check out at the first of its three test moments, the other two are tried before Find solves falls back to the slow way.
- **Find solves runs in the background.** You can leave the editor, use the Gallery or open another video while it runs; videos wait their turn. Only the video being scanned is locked (its list, *Forget*, *Delete video* and *Reconnect*). The notification names the video, and one says when all are done.
- Closing CubeCut from the recent apps no longer stops Find solves.
- **"Extra time" is now called "Padding"** everywhere.
- The viewer's *Delete file* is now **Delete exported file**.
- The Gallery's *Footage* tab is now called **Sessions**.
- **Smaller app:** the image library OpenCV is no longer needed (the debug APK went from 66 to 40 MB). Find solves reads the same pictures as before.

### Fixed
- **A timer held up close at the end is read more often:** a row that showed only 3 of its digits is read too (2 more of 14 such videos).
- **A time held up at the end could be read wrong** (a 47.520 read as 41.520, and not marked to check). When the pictures disagree on the time, the longest one is taken and the solve is marked to check.
- **Importing many videos at once** says so at once and counts them under the tabs ("Importing 160 videos: 37 of 160…"). Before, nothing showed for many seconds.
- **Back from the editor in grid view**, the Sessions tab scrolls to the video and lights it up again (it stayed at the top; the list view worked). The same for the Clips tab's grid, back from a clip.
- In list view, changing the order or a filter scrolls the list back to the top again, as the grid does.
- **While the editor's video is scanned, its solves can't be changed:** *Edit*, *It's fine*, *Mark all as checked* and *Undo* are greyed out, like the bin. Before, a change made then was lost when the scan ended.
- **Export a clip in the viewer, then give it a +2 or delete its file:** the viewer now shows the new file name, and a deleted file no longer shows as exported. Before, this went wrong when both happened in the same visit.

## [3.3.0] - 2026-11-26

Find solves without a timer setup. CubeCut finds the timer in the video by itself, reads csTimer, flowtimer.io and QiYi-like displays, and points out where a solve may be missing. The saved data is upgraded to database v8 on first start; solves, tags, penalties, exports and backups from 3.2 carry over. Backup and restore from 3.2 now also passed a phone test: a backup, a restore after a reinstall, and reconnecting videos and exported clips.

### Added
- **No timer setup any more for csTimer and other solid digits.** *Find solves* finds the timer by itself, learns how its digits look and reads it, also over a minute (`1:04.42`): no corners, no typed number. When two numbers run at the same time it asks which one is the timer. A setup by hand is now only a backup, for when CubeCut finds no timer.
- **QiYi and similar seven-segment displays are found and read by themselves too**, also when the timer slides on the mat, is hit or is pushed away. Videos set up by hand before are read the new way at the next *Find solves*; solves you changed stay. With csTimer and a QiYi in view, csTimer is used.
- **Timers that hide their running time ("solve", "...") or show whole seconds** are found too, by their final times. Times on the screen for less than a second can be enough. A time that nothing confirms is kept and marked *check*.
- **csTimer's "digital 1", "digital 4" and "digital 5" fonts** are read too, also with the running time hidden. "Digital 2" and "digital 3" mostly aren't: *Find solves* says it couldn't find the timer, rather than giving wrong times.
- **Hints where a solve may be missing**, between the solves in the editor: the timer ran without a final time, was reset, or couldn't be read for long. *Go there* moves the playhead, *Nothing here* drops the hint for good. They are saved with the video and are in the backup file.
- **Solves the running timer doesn't confirm** are kept and marked *check*, for example a test tap, or a time misread by a digit. So are solves whose stop was hidden: their cut is worked out from the running time.
- **1-frame buttons** in the editor's *Edit* window (◂ 1 frame / 1 frame ▸), so a cut can sit exactly on the first frame of the final time. One step is one frame of that video (30 or 60 fps).
- **Puzzle logos:** a small flat drawing for each puzzle (a grid for 2x2 to 7x7, a pentagon for Megaminx, and so on; a plain cube for *Other*). They show in the viewer's details, on the puzzle buttons of the *Which puzzle is this?* window, in a corner of tagged clip and video pictures in the Gallery, and on the *Puzzle:* line while ticking clips.

### Fixed
- **Back** on the timer setup screen cancels the setup instead of leaving the editor.

### Changed
- The Setup box says *CubeCut finds the timer by itself*. The setup by hand (four dots and a typed number) is in a small *Backup* part under it, and is only used when no timer is found; *Remove the backup* drops it. The *Edit* window zooms onto a found timer too.
- The *Find solves* window says more clearly that you can use other apps meanwhile, but closing CubeCut from the recent apps stops it.
- The estimated time before *Find solves* is lower.
- The About window names the open fonts behind the new digit reader.
- The viewer's details (swipe up) are sorted into groups: the time and anything that needs a look first, then *Export* / *Editor* / *Delete file* with the export status under them, then **Solve** (puzzle, penalty), **Clip** (scramble, extra time), **Note and sharing**, and the video it comes from. *Reconnect video* moved from the bottom to the top. The clip's start and end times in the video are no longer listed.
- A clip tagged the same puzzle as its video is no longer shown differently: the tag window has no separate *As the video* button (the video's puzzle is simply chosen), the viewer drops *From the video*, and the editor's solve card stays ticked instead of saying *own tag*.
- **Buffers are now called "Extra time"** everywhere, with one line saying what it is: seconds kept before the solve starts and after the timer stops. *Follow video* is now *Same as video*. Nothing about how clips are cut changed.

## [3.2.0] - 2026-11-23

Organise your clips. How solves are found, how digits are read and the default clip times did **not** change. The saved data is upgraded to database v7 on first start; solves, notes and exports from 3.1 carry over, and *Shared on* starts from the platform names already in each note.

### Added
- **Puzzle tags.** A video gets a puzzle (3x3 to 7x7, Megaminx, Pyraminx, Skewb, Square-1, Clock, FTO, or *Other* with your own name) and a type (Normal, OH, BLD, Relay, PLL attack, or *Other*). Its clips follow it.
- A new video asks **Which puzzle is this?** at import (*Decide later* skips it). Change it in the editor's Setup box or in a video's ⋮ menu.
- Mixed footage: each solve card in the editor has a tick for the video's puzzle. Untick a solve that is a different puzzle; it is then not tagged.
- Tag clips in the Gallery: **Set puzzle…** while ticking clips, and **Change** next to *Puzzle* in the viewer's details.
- **Filter** by puzzle and by type, including *Not tagged*. Clip and video cards show the tag.
- Exported files of a tagged clip carry the tag after the title: `Sunday practice_3x3 OH_Solve_03_11.263s.mp4`.
- **Penalties (+2 / DNF)** in the editor's *Edit* window and in the viewer's details. Tap *+2* again for another +2. Times show as `13.263 (+2)`, `15.263 (+2×2)` or `DNF(11.263)`. The solve-only clip still starts from the time on the timer.
- Sorting by solve time and a video's *best* count the penalty; a DNF sorts last and is never *best*.
- **Buffers for one clip:** *Follow video* or *Custom* (own before / after sliders), in the editor's *Edit* window and in the viewer's details. Its card says *own buffers*.
- Changing an exported clip's buffers in the viewer asks **Re-export now?** After the new file is saved, the old one can go to the phone's trash (after a warning) or stay.
- A penalty on an exported clip **renames its file** (`…_Solve_03_13.263s_plus2.mp4`, `…_Solve_03_DNF_11.263s.mp4`). The clip stays linked to it. After a reinstall Android asks first.
- **Shared on:** the viewer's platform buttons now mark where a clip was shared, separately from the note. *Filter* → *Shared on: TikTok* (or any platform) or *Not shared yet*.
- **Single solves:** *Import video* asks **A session** or **One solve**. A single solve skips Find solves and opens in the player at once: type the time from the stopped timer in the bar over the video. Penalty, puzzle and trim (**Edit**) are in the details. Untrimmed, the file itself is the clip; trimmed, it exports as a copy.
- Single solves are in the Clips tab (marked *One solve*), not under Footage. Their viewer details have **Edit** (time and trim), **Delete video** and **Forget this solve**. *Filter* switches all single solves on or off together.
- **Backup and restore** (*⋮ → Backup and restore*): save one small file with your solves, tags, penalties, buffers, notes, *Shared on* and exports (no videos) wherever you choose. Restore adds what this phone doesn't have yet and never replaces anything. *Not tried on a phone yet* ([known issues](docs/known-issues.md#not-verified)).
- **Reconnect videos** and **Reconnect exported clips** after a restore or a reinstall: pick many files at once; each is matched by name, size and length (exported clips by file name).

### Changed
- The **Filter** window shows each filter as one row of buttons, so they all fit on the screen. The list of videos opens from its *Videos* line.
- The platform buttons no longer add words to your note. Notes you wrote before keep their text; where they named a platform, the clip already counts as shared there.
- The saved data is upgraded to database v7. Existing solves, notes, exports and clips stay exactly as they were.

## [3.1.0] - 2026-11-23

Polish and quick wins. How solves are found, how digits are read and how clips are calculated did **not** change. The saved data is unchanged (database v6), so everything from 3.0 carries over.

### Added
- **Add a missed solve at the playhead** shows as soon as a video is loaded, so solves can be added by hand before Find solves or without a timer setup. The two switches still wait until there are solves.
- A solve added by hand is selected, the list scrolls to its card, and the card blinks a few times. If *Only solves to check* would hide it, the filter turns off.
- **Replay** in the clip viewer (next to *Skip*): clips loop while it is on. The choice is remembered.
- **Double-tap to skip** in the clip viewer: the left half skips back, the right half forward, by the *Skip* length. Further quick taps keep skipping, and a hint shows the total (−5 s, −10 s…). A single tap now shows or hides the controls about 0.3 s later.
- **Delete exported files from the Gallery selection:** a red bin next to *Export* moves the files of the ticked clips to the phone's trash, after a warning and one Android confirmation. Solves and notes stay; restore from *Recently deleted*.
- The **Edit window** zooms its picture onto the timer when a timer setup is saved. **Whole frame** shows the full picture.
- Importing a video CubeCut has seen before asks first: **Imported before** shows its saved solves and last scan, with *Open saved* / *Cancel*.

### Changed
- **Only solves to check** keeps its list while it is on. A solve that no longer needs a check stays, marked **✓ Fixed** or **✓ Checked**, instead of vanishing. Switch the filter off and on to tidy the list.
- **It's fine** keeps the card in place and jumps to the next solve that still needs a check.
- After a delete, the Undo bar says which solve is now selected: *Deleted the 12.34 s solve · now on Solve 7 (9.87 s)*.
- *Export only* and *Solve deleted* clips can now be ticked in the Gallery (for the bin). *Export* skips them and says so.
- The Gallery's scramble switch, with every clip of a video ticked, now works like the editor's *Scramble in all clips*: a later *Find solves* still updates those solves and new ones follow the setting.
- Documentation baseline: `CLAUDE.md`, `ARCHITECTURE.md`, `CONTRIBUTING.md`, `app/README.md`, and `docs/` (algorithms, data model, Android/release, glossary, user guide, known issues, roadmap, ADRs 0001–0014).

### Fixed
- Opening a clip from the Gallery no longer sometimes flashes the top and bottom of the screen for a moment.
- *Find solves* no longer says *again* (and the result no longer says *Re-scan*) when only solves added by hand exist and it has never run on the video.

### Removed
- `CUBECUT_PROJECT_GUIDE.md`. Its content was moved into the files above; personal notes and edition history were dropped.

## [3.0.1] - 2026-11-11

How solves are found, how digits are read and how clips are calculated did **not** change.

### Changed
- Playing the video no longer changes the selected solve in the editor, and the list no longer scrolls by itself. The arrows step from the selected solve.
- Tapping the timeline selects the solve there and scrolls the list to its card, playing or paused. A drag selects where the finger is let go. Tapping a spot with no solve keeps the selection.
- The timeline has a new look:
  - markers size themselves to the room available;
  - solves that need a check get **amber** markers;
  - clip bars are rounded, on a faint lane;
  - the selected clip is outlined in white;
  - the playhead is red with a triangle head;
  - the panel is rounded and stays dark in both themes.

## [3.0.0] - 2026-11-10

Saved sessions and the Gallery. How solves are found, how digits are read and how clips are calculated did **not** change. **Requires Android 11 or newer.**

### Added
- **Saved sessions** (SQLite, `SessionStore.kt`). Every imported video, its cuts, buffers, scramble choice, export records and **timer setup** are remembered. Changes save about 0.4 s after they happen. Re-importing a known video brings everything back. Videos are recognised by link, then by name, size and length, then by size and length.
- **Gallery as the start screen**:
  - **Clips** tab: grid or list, solve time on each picture, pinch for 2–6 columns.
  - Sort by up to three keys (date, fastest, slowest, session, order in video, needs check, exported or not).
  - Filter by video and export state, with chips.
  - **Footage** tab: raw videos with date, length, solve count, best time and checks. Tap to open in the editor; ⋮ for options.
  - Refreshes on every return to the app.
- **Full-screen clip viewer**:
  - autoplays; swipe left and right between clips; CubeCut's own icon controls with adjustable skip seconds;
  - a swipe-up sheet with the scramble switch, *Export* / *Editor* / *Delete file*, a note with social-media buttons, and the video it came from.
- **Choosing and exporting in the Gallery**:
  - hold and drag to tick clips;
  - preview while choosing;
  - set the scramble for all ticked clips;
  - batch export.

  Clips exported before are pointed out, and *Export only the N new* is offered. File names start with the video's title, e.g. `Sunday practice_Solve_03_11.263s.mp4`.
- **Exported tracking:** *Exported*, *Export only* (raw video gone) and *Solve deleted* (solve deleted, file kept) tags.
- **Re-scans keep your edits.** Find solves on a saved video merges with it: edited and exported solves stay, untouched ones update, new ones are added, and solves not found again are flagged.
- **Timing checks** on both solves of a pair: *too close* (no clip), *overlap*, and *too fast* (under 6 s apart). *Only show solves to check*, *It's fine* and *Mark all N as checked* go with them.
- **Delete with Undo** in the editor. Deleting an **exported** solve asks whether to keep or trash its file.
- **Add a missed solve at the playhead** asks for the time, and refuses spots inside or overlapping another solve.
- **Edit window** shows the frame the cut is on and moves the cut in 0.1 s and 0.5 s steps. An exported solve shows *Already exported*.
- **Move to trash / Restore / Recently deleted** for videos and exported clips, each behind a visual warning. *Reconnect video*, *Rename*, *Forget this session*.
- **Dark mode** (System / Light / Dark) and a logo-blue and grey theme (`Theme.kt`).
- Shared note style (`Notes.kt`), with "i" buttons for longer explanations.
- A "you were just here" highlight when returning to the Gallery.
- The **author credit and About window** in the Gallery too.

### Changed
- The editor only identifies solves. Choosing, the per-clip scramble and export moved to the Gallery. Each solve card has a scramble button, **Edit**, **View** and a red delete button. Solves switched off in earlier versions become normal solves; only *left over* cuts stay out.
- *Include the scramble in all clips* sits above the solve list and sets every clip.
- Editor layout:
  - Pinned: video, timeline, a review bar with arrow buttons, the Undo bar, the add-solve button and the two switches (after Find solves has run).
  - Scrolling: the Setup box, Find solves and the list.
- *+ Cut at playhead* was renamed **Add a missed solve at the playhead** and no longer reads the video.
- Import uses the system file picker (`OpenDocument`) with persistent access, instead of the photo picker.
- Video and audio behave like other players: CubeCut takes audio focus, unplugging headphones pauses playback, and leaving the app pauses playback.
- Find solves' background notification is labelled *media processing* on Android 15+ and stops cleanly when Android's daily limit runs out.
- **Portrait only.** Dark-mode, font-size and split-screen changes no longer restart the editor or a running scan.
- **No backups:** CubeCut's data is excluded from Google backup and phone-to-phone transfer.
- **Android 11+ (`minSdk 30`, was 24).**
- Shorter wording throughout the app.

### Fixed
- Saving a new timer setup or importing while *Read timer here* was still reading could free memory in use (a rare crash).
- Exported file names use ASCII digits whatever the phone's language.
- The recorded file name now matches the one Android actually gave (" (1)" suffixes).
- An export Android couldn't finish is reported as failed and removed.
- No white flash before the first screen in dark mode.
- Video audio kept playing after leaving the app.

### Removed
- The editor's export switch, per-row *Include scramble* box and Export button.
- The automatic reading behind *+ Cut at playhead* (`SolveAnalyzer.locate`, `analyzeOne`, `ManualCut`).
- Android 7–10 code paths, including the app-only export folder.
- `res/xml/backup_rules.xml`.

## [2.0.2] - 2026-11-03

### Changed
- OpenCV is limited to `arm64-v8a`, which makes the APK much smaller. 32-bit phones are no longer supported.
- Licensed under **GPL-3.0** with additional terms that keep the author credit (`LICENSE`, `NOTICE.md`). The app shows "CubeCut by DadCuber" with an About window. These were added on 2026-11-06 without a version bump.

### Fixed
- Exported clips no longer go out of sync in some video editors. Audio now starts at the keyframe the picture really starts on.

## [2.0.1] - 2026-11-03

How solves are found, how digits are read and how clips are calculated did **not** change.

### Changed
- Find solves shows one progress card, which has the Cancel button. The Setup box folds as soon as a scan starts.
- Clips are recomputed only when cuts or buffers change, not on every playhead tick.

### Fixed
- Importing a video during a scan no longer fills the new video with the old one's solves. Import is disabled during scans and exports.
- *Set up timer* and *Read timer here* are disabled during a scan, because they share non-thread-safe OpenCV objects.
- The scan stops when its screen is torn down, not only on Cancel.
- Clips with very large keyframes export. The sample buffer grows from 4 MB to 64 MB.
- Native OpenCV memory is released explicitly (`ShapeFinder.release`, `TimerEngine.release`, `prep`).

### Removed
- Unused code: `TimerStore.save` / `load`, the unreadable-stretch tracking, `CutItem.manual`, and unused `FoundSolve` fields.

## [2.0.0] - date not recorded

"First-frame cuts": the app no longer analyses sound.

### Added
- Cuts come from reading the timer along the whole video. The first frame showing a held, non-zero time is the cut. A vote biased toward 4 and 7 over 1 decides the digits.
- Solve-only clips, counted back from the time, plus before and after buffers (default 2.5 s). With-scramble clips start where the previous cut ended, whether or not that cut is exported.
- A per-row scramble tick and an all-clips switch.
- Cancel for Find solves, and a reminder to check that every solve was captured.
- A fast scan: one running `MediaCodec` decoder with an automatic fallback. The test session went from about 107 s to 27 s.

### Changed
- Timer setup comes first and asks for a frame showing a real final time, not 0.000.
- The screen was reorganised so the solve list gets the most room.

### Removed
- Sound analysis and the sensitivity slider.
- The "check these parts of the video" list.
- The second *Set up timer* button.

## [1.1.0] - date not recorded

### Added
- csTimer and other seven-segment screens, alongside Stackmat-style LCD timers.
- The `DisplayReader` seam for other fonts later (`GlyphReader` placeholder).
- Fixed-camera mode for plain screens.
- A snug read box.
- Variable-length numbers (up to 8 digits; type `102.34` for 1:02.34 in setup).
- Setup saves with a warning instead of failing.
- A new zoomable setup screen with a magnifier.

### Changed
- Digits are found by column height, so icons, the decimal point and colons are ignored.
- The timer setup is no longer saved between app starts. This was reverted in 3.0.0, which saves it per video.

## [1.0.0] - date not recorded

### Added
- The first full phone app. Cuts were found by **sound** and confirmed by reading the timer: ORB shape finding plus seven-segment reading.
- A review screen.
- Lossless export to `Movies/CubeCut`, with the time in each file name.
- A background notification during Find solves.
- Pinch-zoom video.
- Runs offline with no internet permission.

[Unreleased]: https://github.com/justinihil/CubeCut/compare/v4.1.0...HEAD
[4.1.0]: https://github.com/justinihil/CubeCut/compare/v4.0.0...v4.1.0
[4.0.0]: https://github.com/justinihil/CubeCut/compare/v3.3.0...v4.0.0
[3.3.0]: https://github.com/justinihil/CubeCut/compare/v3.2.0...v3.3.0
[3.2.0]: https://github.com/justinihil/CubeCut/compare/v3.1.0...v3.2.0
[3.1.0]: https://github.com/justinihil/CubeCut/compare/v3.0.1...v3.1.0
[3.0.1]: https://github.com/justinihil/CubeCut/compare/v3.0.0...v3.0.1
[3.0.0]: https://github.com/justinihil/CubeCut/compare/v2.0.2...v3.0.0
[2.0.2]: https://github.com/justinihil/CubeCut/compare/v2.0.1...v2.0.2
[2.0.1]: https://github.com/justinihil/CubeCut/compare/v1.0...v2.0.1
[1.1.0]: https://github.com/justinihil/CubeCut/tree/v1.0
