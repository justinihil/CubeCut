# ADR-0022: Share clips through Android's share window, exporting first

- **Status:** Accepted
- **Date:** 2026-12-18

## Context
The owner wanted a way to share clips (4.1), also several at once into a video editor's timeline, as Samsung Gallery does with Studio on the owner's S25 Ultra. [ADR-0001](0001-offline-classic-cv-no-ml.md) keeps CubeCut offline. A clip in CubeCut is a range of the original video until it is exported: there is no file of its own to hand over.

## Decision
**Share** opens Android's share window (`Intent.createChooser`) with the clips' files, as Samsung Gallery's *Share* does (`shareClipFiles`, `Share.kt`). One file goes as `ACTION_SEND`, several as `ACTION_SEND_MULTIPLE`, type `video/mp4`, with a read grant on every link (`ClipData` + `FLAG_GRANT_READ_URI_PERMISSION`).
- **The file of a clip** is its exported copy in `Movies/CubeCut` (a MediaStore link CubeCut made), or the video itself for an untrimmed single solve, which is the whole clip (`shareFileOf`).
- **A clip without a file is exported first**, after saying so (owner): the viewer asks *Export it first?*; the Clips tab's *Share N clips?* says how many need it, with the same checks as *Export N clips?*. When every ticked clip has a file, the share window opens at once (owner: straight to the apps).
- **Several clips go in the order they were solved** (`inSolveOrder`: the video's date, then the solve's place), whatever the Gallery's sort, so an editor's timeline gets them in that order.
- **An exported file is shared as it is**, even if the clip was changed since; the viewer already offers *Re-export now?* when its padding changes.

## Consequences
- No new permission, no `FileProvider`: CubeCut owns the MediaStore links it made, and holds a persisted grant on the videos it opened. The merged manifest stays as [android.md](../android.md#permissions) lists it.
- **What happens next is up to the app chosen.** With several clips the window lists only the apps that accept several videos; each one decides whether it puts them all on its timeline, keeps the first, or something else. CubeCut can't open a particular editor's timeline: Samsung Studio has no public way in, so whether it takes clips from CubeCut depends on it being in the share window at all (owner's phone test).
- Sharing can leave new files in `Movies/CubeCut`, like any export, and they are recorded as exports (the *Exported* tag, *Delete exported files*).
- Exports restored from a backup have no link (`uri = ''`) and don't count as exported, so Share exports those clips again.

## Alternatives considered
- **Share the original video with the clip's times:** no app takes a time range with a shared video.
- **A temporary file per share (cache + `FileProvider`):** a second copy of each clip, deleted at some point CubeCut can't see; the export is the copy the user already knows.
- **Open Samsung Studio directly:** no documented intent; it would break with any update, and only on Samsung phones.
- **Tick *Shared on* by itself from the app picked:** offered to the owner as optional, not built. On 2026-12-20 the owner chose setting *Shared on* by hand for ticked clips (*Set tags…*) instead: picking TikTok in the share window doesn't mean the clip was posted, and editors aren't platforms.
