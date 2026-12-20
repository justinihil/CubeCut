# Using CubeCut

How to cut a session (version 3.x), what to expect, and what to try when something goes wrong. For what has been tested and what hasn't, see the [README](../README.md#tested-setup).

**Before you film:** tap the ⓘ next to *Import video* (*How to film*) for the three set-ups CubeCut reads well: a timer app on a screen, a timer on the desk, a competition solve. It opens by itself the first time you start CubeCut.

## Cutting a session

1. **Import** one or more videos with *Import video* in the Gallery. Each new video goes to the **Sessions** tab, and CubeCut starts *Find solves* on it by itself, one video after another. If you pick **one** video CubeCut has seen before, it says *Imported before*: **Open saved** opens it in the editor, **Cancel** leaves things as they were. When you pick several, the ones seen before are skipped and counted. Set its event later, with *Set tags…* or the video's ⋮ menu.
2. **The timer** needs nothing: CubeCut finds it by itself, csTimer and other timers with solid digits as well as QiYi-like displays. A timer on the mat may slide or be hit. Keep it in view and readable, also while it runs, for most of the video. **Film with a fixed camera:** a small bump is fine, but if the camera ends up pointing somewhere else, the solves after that can be missed. If two numbers run at the same time, it asks which one is the timer.

   **If it finds no timer,** the editor is the manual mode: add the solves at the playhead (step 4). Open a video there from its card, or *⋮ → Open in editor*. There is no setup by hand any more (until 4.0 there was one, as a backup). Some timers aren't read yet, and a Stackmat or GAN in view while you solve isn't tested; a Stackmat held up to the camera after the solve is read (below).
3. **Find solves** reads the timer along the whole video. This took about 30 s for a 22-solve session on the test phone; it is slower on slower phones or longer videos. It runs in the background: you can leave the editor, use the Gallery, open another video or use other apps meanwhile (a notification shows progress), or press Cancel. While it runs, this video's list can't be changed. Several videos wait their turn.
   - The **slim bar above the tabs** (and the notification) shows what is left: "1 scanning, 3 waiting · 34%" (the share of the batch done: each video counts as about 20 s of looking for its timer plus its length). While a video *looks for the timer*, its percentage shows how much of the search is done, so a video without a timer fills its bar too. Each video's own progress is a thin bar on its card. Tap the slim bar to see every video: *Waiting*, *Reading the timer 40%*, or how it ended. **Choose** answers *Which one is your timer?*; **Add by hand** opens a video whose timer wasn't found; **Open** opens one to review; a cancelled video stays in Sessions and offers **Scan again**. **Cancel all** stops the whole batch (the videos stay). *Clear finished* empties the list.
   - A card that says **Timer not found** opens in the editor: add its solves at the playhead. **Choose the timer** means it asks which number is the timer.
   - **Copy report** (in the list, once a video is done): a text of every video's times, to send when one took much longer than the others.
   - **Save log** (debug builds): every scanned video's search, place by place, saved as a text file where you choose. For measuring when a search is worth going on.
   - **N places to check** (on the card, or *Check N* in the list): a solve may be missing there. The Sessions filter *To check* shows these videos and the ones with solves to check. Tap it to see them: **Go there** opens the editor at that place, **Nothing here** drops it. They never pop up by themselves.
   - To scan a video again, open it and press *Find solves again*.
4. **Review** the list. The arrows step through solves. Tapping the timeline selects the solve there; playing the video doesn't change the selection.
   - **Missed solve:** put the playhead on the first frame that shows its final time, tap **Add a missed solve at the playhead**, and type the time. The list jumps to the new solve, which blinks briefly.
   - **? Maybe a missed solve** (dashed card): the timer ran without a final time, was reset, or couldn't be read for long. **Go there** moves the playhead; find the first frame of the final time and add the solve, and the hint goes. **Nothing here** drops it for good (Undo for 8 s). A solve missed without any of these signs gets no hint.
   - **Wrong time or cut point:** use **Edit**. It shows the frame the cut is on, zoomed onto the timer, and buttons move the cut: ◂ 0.5s / 0.1s / 0.1s ▸ / 0.5s ▸ for big moves, then **◂ 1 frame / 1 frame ▸** to land on the exact first frame of the final time. Tap **Whole frame** to see all of it.
   - **Not a solve:** delete it. The next solve is selected, and the Undo bar says which one (*now on Solve 7*). Undo is available for 8 s. An exported solve asks whether to keep its file.
   - **Flagged *check*:** in the Gallery viewer, **It's fine** or **Not a solve** (red; deletes the solve after a warning). In the editor, *Only show solves to check* narrows the list. **It's fine** clears a flag and moves to the next solve to check. While the filter is on, solves you fix stay in the list, marked **✓ Fixed** or **✓ Checked**, until you switch it off.
5. **Choose what each clip contains:** with the scramble, or the solve only, plus **padding** before and after: seconds kept before the solve starts (only when the scramble is left out) and after the final time shows (2.5 s each by default; the ⓘ next to *Padding* explains it). Set it for whole videos with **Clip settings** in the Gallery. The switch above the editor's list sets the scramble for every clip, and each card's scramble button changes one clip. One clip can have its own padding: **Edit** → *Padding for this clip* → *Custom* (or *Padding* in the viewer's details). Its card then says *own padding*. For one clip, **Up to the start of the video** under *Before* lets the padding before the solve go past 8 s, as far back as the video goes; **−** / **+** move it half a second. Switch it off and it goes back to 8 s.
   - **Many clips at once:** tick clips (Clips tab) or sessions (Sessions tab), then **Clip settings…**: the scramble (*Keep as it is* / *With scramble* / *Solve only*) and the padding sliders, right there; the padding only changes if you move a slider. A note at the top says only the ticked clips change, not new imports. Clips that had their own setting get these too; exported files only change when you export them again.
   - **Every video at once, and new imports:** the light blue **Clip settings** button (at the right of *Sort* and *Filter*; it hides while you tick, when the bar has its own *Clip settings…*) sets what imported videos start with (a note at the top says so); tick **Also apply to all videos now** to set it on every video you have (it says first how many clips had their own setting, and how many are exported).
6. **Export** from the Gallery. Long-press a clip, drag over others to tick them, then tap **Export**. Files go to `Movies/CubeCut` and are named like `Sunday practice_Solve_03_11.263s.mp4`, or `Sunday practice_3x3 OH_Solve_03_11.263s.mp4` for a tagged clip (a *Normal* type is left out). Clips exported before are pointed out, so you don't make a second copy by accident.
7. **Share** clips with other apps (a video editor, TikTok, YouTube…): tick clips and tap **Share**, or tap **Share** in a clip's details. A clip that isn't exported yet is exported first (CubeCut says so). With several clips, only apps that take several videos show up, and the clips go in the order you solved them; what happens next is up to that app (some editors put them all on the timeline, others keep only the first). An exported clip is shared as it was exported: export it again after changing it.

If the timer can't be read, nothing is blocked. You can always add solves by hand, even before Find solves.

## Videos of one solve

A video of one solve (a competition attempt, for example) is imported like any other. CubeCut finds its solve and cuts it like any solve, so its clip is exported as a copy, and a penalty renames that copy. To save space, delete the original afterwards (*Delete video*: the clip keeps playing from the copy). If its timer isn't found, add the solve by hand in the editor.

**Competition videos.** After the solve, pick up the phone and hold it over the Stackmat's display for a second or two before you stop recording. CubeCut reads the time there and lists the solve. If it read two different times, it takes the longer one and marks the solve to check. The clip ends on the display, and starts 4 s earlier than your padding so it holds the whole solve; if you leave the scramble out, look at it once. Show the timer as soon as you can after the solve. The video's place is set to *Competition* if you hadn't set one. Showed it late? Before you export, check the clip starts before the solve; if not, give it more padding before, with *Up to the start of the video*, or include the scramble. While the scramble is left out, the viewer asks *Did the clip start before your solve?* over the video a moment after the clip starts: *Yes* stops the question for that clip, *No* points you to the padding (changing it stops the question too). The viewer's padding and the Edit window ask it as well. When you export, *Export N clips?* says how many ticked competition clips are still open, and how many ticked clips still need a check (any clip, not only competition ones). **Watch them** shows them one by one: the question, or the *check:* line with *It's fine* and *Not a solve* in the details.

The **Sessions** tab's switch shows **All**, **Sessions** or **Single solves** (every video with one solve). The Clips tab's *Filter* switches single solves on or off together.

**Single solves made before 4.0** (imported as *One solve*) keep working as they are:
- tapping one opens it in the player; its time is typed in the bar at the top;
- **Trim** is optional (**Edit** in the details). Off: the whole file is the clip and nothing needs exporting. On: drag the two handles; the clip is exported as a copy;
- **Delete video** and **Forget this solve** are at the bottom of its details;
- picking its video again says *Already in your Gallery*.

## Things to know

- **Filter the Sessions tab** (*Filter*): **Not scanned** (never scanned and not waiting), **Timer not found**, or **To check** (solves to check, or places where a solve may be missing). Handy after a big import: filter, tick them all, then *Find solves*.
- **Several sessions at once:** on the Sessions tab, hold a card and drag over others to tick them, as on the Clips tab (or hold one, then tap others). The bar at the top then has **All/None** and **Find solves** (scans all of them, one after another); under it the light blue buttons **Set tags…** and **Clip settings…**; and under those, in red outline, **Delete videos** (with the bin) and **Forget**. When a delete can't happen (nothing exported, video already gone), tapping it says why. *All* ticks only what the filter shows. **Delete videos** moves their original videos to the phone's trash (exported clips stay and keep playing; one confirmation for all), **Forget** removes CubeCut's records of them (the files stay). Each warns first. A video being scanned can't be ticked.
- **The last copy of a solve:** when a clip's original video is deleted, its exported clip still shows and plays. Deleting that file warns in red that it is the last copy; it goes to the phone's trash for about 30 days.

- **New clips** (blue *New* badge) are clips CubeCut found that you haven't opened or exported yet: handy after importing a batch. Opening a clip in the viewer or exporting it clears its badge; *⋮ → Mark all as seen* clears them all. *Filter → Only new clips* shows just those.

- **Long videos warm the phone** and use battery during Find solves. Plug it in for a long session.
- **Exports are full-quality copies** made without re-encoding, so a session can take several GB. They may start up to about 1 s early, because a clip must begin on a keyframe.
- **Your original video is never changed.** CubeCut only reads it.
- **Re-running Find solves keeps your edits.** Solves you changed or exported stay as they are, untouched ones update, and new ones are added. A solve you deleted can come back if the scan finds it again.
- **Delete** moves a video or clip to the phone's trash after a warning. You can restore it for about 30 days from *Recently deleted*. CubeCut never deletes anything permanently. Only videos picked from the picker's Videos or Images lists can be trashed from CubeCut.
- **Delete many exported files at once:** hold a clip to start ticking, tick the clips, then tap the red bin next to *Export*. Only their files go to the trash; the solves and notes stay. Clips that only had their file left (*Export only*, *Solve deleted*) leave the Gallery. Export skips those clips.
- **Tags:** a video has an **event** (every WCA event: 3x3, 3x3 OH, 3x3 BLD, 3x3 MBLD, 3x3 FMC, 2x2 to 7x7, 4x4 BLD, 5x5 BLD, Megaminx, Pyraminx, Skewb, Square-1, Clock; also FTO, Relay, PLL attack, or *Other* with your own name, such as *Mirror blocks* or *2-4 relay*), a **cube** (your own list of cube models: type a name once with *New cube*, then pick it) and a **place** (Home, Competition or Other). Its clips follow it; a clip can have its own event and cube, but the place is always the video's (set it on the Sessions tab). Before 4.0 the event was a puzzle and a solve type; those were joined ("3x3" and "OH" became "3x3 OH").
  - Importing **one** video asks its tags while Find solves already runs (*Skip* to do it later). Importing several asks nothing: tick them on the Sessions tab (long-press) and tap **Set tags…**.
  - Set them later with *Set tags…* (tick the sessions), or with *Set tags for this video…* in a video's ⋮ menu.
  - Mixed footage: in the editor, untick the card of each solve that isn't that event. It is then *not tagged*.
  - Tag single clips in the Gallery: *Set tags…* (with the tag icon) while ticking, or the tag button under the clip's title in the viewer's details. With every clip of a video ticked, it tags the video instead.
  - *Filter* shows only one event, cube or place, or only clips that are not tagged. **Penalty** shows clips with a penalty, only +2, only DNF, or none (the penalties you set: CubeCut doesn't read them from the timer). **Faster than [10] s** shows only the sub-10s (leave it empty for any time).
- **Groups:** *Sort → Group by* puts the clips under headings: by **Session**, **Event** or **Time** (sub-9, sub-10… in 1 s steps up to 20 s, then 5 s up to a minute, 10 s up to two minutes, then a minute). Each heading says how many clips and the best time; tap it to fold the group. **Fold all** / **Open all**, under *Clip settings*, does every group at once. The Sessions tab's *Sort* menu has **Group by month** (the same button folds or opens all months). While ticking, each heading has **Select all** (then *Unselect*): it ticks its whole group, also when the group is folded.
- **Shared on:** in the viewer's details, tap the platforms you posted a clip to (TikTok, Instagram, YouTube…). It's separate from the note. For many clips at once, tick them on the Clips tab and tap **Set tags…**: a platform with a dash is on only some of them; tap it once for all, again for none. *Filter* → *Shared on* shows only clips shared on one platform, or those *Not shared yet*.
- **Scramble for many clips:** while ticking, the switch under the header turns the scramble on or off for every ticked clip. *All* ticks every clip shown. With every clip of a video ticked, it works like the editor's *Scramble in all clips*.
- If you delete a raw video, its exported clips stay in the Gallery (*Export only*). Clips that were never exported disappear, but their solves stay saved, and importing the video again brings them back.
- **Watching clips:** tap the picture for the controls. Double-tap the left or right half to skip back or forward; keep tapping to skip further. **Replay** (next to *Skip*) loops every clip until you switch it off.
- **The viewer's details** (swipe up) are in groups, top to bottom: the time, the clip's tags (a button with a tag icon: tap it to change them) and anything that needs a look first
 (*Reconnect video*, *check*); then *Export* / *Editor* / *Delete exported file* and whether it's exported; **Solve** (penalty); **Clip** (scramble, padding); **Note and sharing**; and the video it comes from.
- **Penalty (+2 / DNF):** set it in the editor's *Edit* window or in the viewer's details. Tap *+2* again for each extra +2; *No penalty* clears it. Times show as `13.263 (+2)` or `DNF(11.263)`, and sorting and *best* count the penalty (a DNF sorts last). The solve-only clip still starts from the time on the timer.
- **An exported clip is a copy.** Moving its cut or fixing its time later doesn't change the file; export it again. A **penalty renames** the file to match (`…_13.263s_plus2.mp4`, `…_DNF_11.263s.mp4`). After a reinstall, Android asks first. Changing an exported clip's **extra time** in the viewer asks *Re-export now?*; after the new file is made you can move the old one to the trash (or keep both).
- **Typing times:** in the Edit window, use a colon for a minute or more (`1:02.34`). A plain `102.34` there means 102.34 s.
- **Back up your Gallery:** *⋮ → Backup and restore → Back up now* saves one small file (no videos) where you choose. Keep a copy off the phone. Uninstalling still clears the Gallery; exported files in `Movies/CubeCut` stay.
- **Restore** (new phone or after a reinstall): copy your videos over, then *Restore from a backup*. Videos already in the Gallery stay as they are. Then tap **Reconnect videos** and pick all the videos at once, and **Reconnect exported clips** and pick the files in `Movies/CubeCut`. Importing a video again also reconnects it.
- Find solves goes on in the background. Some phones' battery savers stop it: set CubeCut's battery use to *Unrestricted*.

## Troubleshooting

| Symptom | Try |
|---|---|
| "Couldn't find the timer" | Check that the number is in view and readable **while it runs**, with a decimal point. A timer that hides its running time, or shows whole seconds, is found by its final times: at least three different ones must be in the video. Then add the solves at the playhead. Very small digits (under about 24 pixels tall), strong blur and a screen turned far over don't read. In csTimer, the fonts "digital 2" and "digital 3" mostly aren't read: use the default font or "digital 1", "digital 4" or "digital 5" |
| A solve says *the running time doesn't confirm this time* | The time may be misread, or it was a test tap. Check it, then **Edit** or delete it |
| A solve says *the timer was hidden when it stopped* | The cut is worked out and can be a few frames off. Move it in **Edit** |
| No solves found | The final time has to stay in view for a moment. Add solves at the playhead |
| A real solve is missing | Its time was on screen for under about 1.5 s, or it was hidden by a hand or glare. Add it at the playhead |
| One digit wrong (e.g. `12.112` for `12.412`) | Fix it with **Edit** |
| The wrong timer is used (csTimer and a QiYi in view) | csTimer always goes first. Cover it, or keep it out of the picture |
| A solve-only clip contains the whole scramble | The solve has no time yet. Add the time |
| Find solves is very slow | The fast decoder may have been rejected. Logcat tag `CubeCut` shows a `Frame source:` line with the reason. Long videos are simply slow |
| No notification during Find solves | Allow notifications: Settings → Apps → CubeCut. Find solves works without them |
| Buttons are greyed out | Find solves or an export is running. Wait, or press Cancel |
| Exported clips aren't in the phone's gallery | Look in *Files → Movies → CubeCut* |
| An exported clip freezes on its first picture, or flashes another moment, in an editor such as TikTok Studio; its details say 63–65 fps | It was exported before 4.0.1. Export it again |

## Reporting a problem

CubeCut is shared as-is (see [README](../README.md#support)). Questions, ideas and bug reports go to the CubeCut Discord: *⋮ → Join the Discord*, or tap the line at the bottom of the screen. If you do report something, include:
- the CubeCut version, from the About window (tap the line at the bottom of the screen);
- the exact error text, or the `FATAL EXCEPTION` block from Logcat;
- a screenshot of the editor after *Find solves*;
- for a wrong time, the expected vs actual time and its timestamp in the video;
- if possible, a 60–90 s excerpt cut without re-encoding: `ffmpeg -ss 00:12:00 -i session.mp4 -t 90 -c copy excerpt.mp4`.
