# ADR-0021: A link out to the CubeCut Discord; the app stays offline

- **Status:** Accepted
- **Date:** 2026-12-03

## Context
The owner made a Discord server where people can get help, suggest ideas and report bugs, and wanted the app to lead there. [ADR-0001](0001-offline-classic-cv-no-ml.md) keeps CubeCut offline: no INTERNET permission and no networking. The owner's worry was that the small credit line at the bottom isn't obviously something to tap.

## Decision
CubeCut hands the invite link (`DISCORD_URL`, an invite that never expires) to whatever app opens it, with an `ACTION_VIEW` intent (`openLink`): the Discord app or a browser. It doesn't go online itself. The link is reachable from three places:
- the About window's **Join the Discord ›** button;
- the Gallery's **⋮ → Join the Discord**;
- the credit line, which now reads *CubeCut by DadCuber · Join the Discord ›* and still opens the About window.

The line keeps its own colours (owner: no recolouring). The arrow shows it can be tapped. A thin outline around it was tried and removed (owner, same day: didn't like it); the ⋮ entry covers anyone who doesn't notice the line.

## Consequences
- No permission changes: `startActivity` with a web link needs neither INTERNET nor a `<queries>` entry. The merged manifest stays as [android.md](../android.md#permissions) lists it.
- A phone with no browser and no Discord can't open it. CubeCut then shows the address to type in.
- A new invite (the server moved, the link was revoked) needs an app update. Older versions keep the old link.
- The credit the licence requires ([NOTICE.md](../../NOTICE.md)) is unchanged: "Created by DadCuber" in the About window, with "CubeCut by DadCuber" still the start of the line.

## Alternatives considered
- **A feedback form inside the app:** it would need networking (ADR-0001).
- **An e-mail link:** it would show the owner's address to everyone.
- **Only in the About window:** hard to find. The owner chose the arrow, an outline and the ⋮ entry, out of four options (an underline was the fourth); the outline was then removed.
