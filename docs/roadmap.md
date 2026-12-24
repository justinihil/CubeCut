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
Start v4.1: create dev-v4.1.0 from dev, then Phase 4.1-A.
```
**To start a phase** (change the phase id and the branch):
```
Phase 4.1-A from docs/roadmap.md, branch dev-v4.1.0.
Read CLAUDE.md, then that phase section, then only the files it names.
Ask me the phase's open questions first. Then build it, update the owning docs + CHANGELOG in the same commit,
run assembleDebug + testDebugUnitTest, commit, and give me numbered phone test steps.
```
**During the phase:**
- `Phone test: step 4 failed — <what I saw>` (attach a screen recording for anything visual).
- `All steps pass — close the phase`: Claude marks the phase ✅ here and commits.

**To end a version** (its `-Z` phase):
```
Release prep for v4.1 (phase 4.1-Z).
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
| **4.1** | `dev-v4.1.0` | The owner's list of 2026-12-18: a 3x3 OH logo, sharing clips | v13 (no change planned yet) |

Released versions are no longer listed here. The finished v4.0 plan, with every phase's notes and measurements, is in git: `git show v4.0.0:docs/roadmap.md`. Docs that name a phase (4.0-L, 4.0-N…) refer to it. The export fix meant for 4.0.1 is merged into `dev` (PR #21) and ships with the next release.

---

## v4.1

The owner's list of 2026-12-18. Phases and open questions are agreed before building.
- ✅ **#1 New logos: 3x3 OH, BLD, MBLD, FMC, PLL attack, FTO** (owner, 2026-12-18: BLD too, and 4x4 BLD etc.; then a sword for PLL attack, an FTO that looks like one, and MBLD and FMC unlike 3x3 BLD and 3x3). *3x3 OH* showed the 3x3 cube (`logoPuzzle`); the owner wanted a hand holding a cube, in the spirit of the WCA event icon (drawn for CubeCut, not copied). **Built 2026-12-18**, picked from rounds of drafts: OH a hand from the side, palm up, the face lying on it and the thumb joined to the hand (fingers drawn one by one looked ugly; a thicker hand looked like a slab); BLD a sleep mask in one piece over the middle rows with a sharp V for the nose (two cups read as a bra; no eyes); MBLD two cubes, one behind the other, with 3x3 BLD's mask across the middle of both (side by side, the mask hid them; stretched, it lost its shape); FMC a pencil writing across the face's corner; PLL attack a sword across the face; FTO a square cut by a wide X into four faces of nine, like the WCA site's icon (four plain triangles didn't read as an FTO). Typed events get the hand and the mask (*2x2 OH*, *6x6 BLD*). Passed on the owner's phone, 2026-12-25.
- ✅ **#2 Share clips.** A clip not yet exported is exported first (the user is told); an exported clip goes straight to Android's share window. **Built 2026-12-18** ([ADR-0022](adr/0022-share-clips-through-android.md)): *Share* on the Clips tab's selection bar (outlined, next to *Export*) and in the viewer's action row; several clips in solve order. Passed on the owner's phone, 2026-12-25 (what Samsung Studio and CapCut each do with several clips wasn't noted). *Shared on* ticked by the app picked: offered, not built (the owner chose #3 instead).
- ✅ **#3 Shared on for ticked clips** (owner, 2026-12-20: Share sends several clips, but *Shared on* was only in the viewer, one clip at a time). **Built 2026-12-20:** the Clips tab's *Set tags…* window has the platforms too; one only some clips have shows a dash and cycles all → none → as it was. Passed on the owner's phone, 2026-12-25.
- ✅ **Every WCA event in the event list** (owner, 2026-12-18): 3x3 MBLD, 3x3 FMC, 4x4 BLD, 5x5 BLD joined, each next to its puzzle; FTO, Relay and PLL attack stay. FMC has no timer to find (a written solution); it is there to tag.
- ✅ **Left from 4.0:** the Sessions empty-filter message and the small wording slips (built 2026-12-25).

---

## Parked: clips in every scenario (owner, 2026-11-28)
Tabled for after 4.0. CubeCut works very well on the owner's videos; a rough try on other people's videos was not promising. No single signal is foolproof, so the idea is several, cross-checked: a solve two signals agree on is trusted, one only one signal sees is flagged.
- **The timer's own record:** a csTimer session export (times and when each ended; CubeCut already reads its CSV for test keys), later Bluetooth smart timers. Exact; the scan then only has to find where each known time is.
- **Reading the display:** what CubeCut does now.
- **The solve itself, no timer needed:** sound (turning clicks, the Stackmat slap), motion (a burst of hand movement), the cube (mixed colours before, one colour per face after). Start and end within a fraction of a second, not the official time.
- Estimated cost (not measured): sound about 0.5 to 1 s per minute of video, motion 10 to 20 % on top of today's scan, colours a few frames per solve. Suggested order: times import, then a sound prototype on the competition clip.
- **Planned (owner, 2026-11-28): the first test round after the speed work (4.0-S2) is other people's videos**, to see why they fail (timer kind, font, angle, covered). That decides whether better readers are enough or the signals above are needed.

- **Faster Find solves, left from 4.0-S** (owner agreed, 2026-11-27: testing first). Each one changes which pictures are read, so each is checked against all reference videos: the cut search starting where the running clock says the stop is (about 10 frames instead of 30 per solve); 4 s instead of 2 s steps while a found time is held (reset, scramble and solve take at least 6 s); longer steps while the timer runs with the same start (weakens the clock check and the hints, so last); with a hint, walking the video forward instead of jumping between places (2 to 3 s per short video); a second try at reading ahead with a bigger area made ahead.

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
- Faster Find solves by fewer block sizes when reading, reusing a reading when the picture looks the same, halving the gap for the cut (blended frames) or smaller pictures (4.0-S).
- Videos whose timer is never held up (a Stackmat small on the mat), short clips of a screen timer that only show it running, and edited videos of several solves (owner, 2026-12-01: out; only timers held up at the end are worked on).
- A cropped ORB search near the last position (declined).
