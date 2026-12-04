# ADR-0020: One event tag instead of a puzzle and a solve type

- **Status:** Accepted
- **Date:** 2026-11-30

## Context
Since 3.2 a video and a clip had two tags for what was solved: a puzzle (3x3, Megaminx…) and a solve type (Normal, OH, BLD, Relay, PLL attack). After using 4.0's groups, the owner found that *Group by Puzzle* put 3x3 and 3x3 OH in one group, and that a relay, which uses several puzzles, could only have one. Cubers name what they did as one thing, the event ("3x3 OH", "2x2", "Relay"); the owner asked for that, with "event" as the word.

## Decision
One tag, **Event**: 3x3, 3x3 OH, 3x3 BLD, 2x2, 4x4, 5x5, 6x6, 7x7, Megaminx, Pyraminx, Skewb, Square-1, Clock, FTO, Relay, PLL attack, or *Other* with a typed name (`TagKind.EVENT`, `EVENTS`).
- It is stored in the existing `puzzle` columns, and the code keeps the name `puzzle` for it. The `category` columns stay, always `''`.
- Schema v13 turns the two old tags into the event (`eventOf`, `clipEventOf`: "3x3" + "OH" → "3x3 OH", *Normal* left out), and so does restoring an older backup. A clip shows what it showed. Owner: convert, not drop; anyone updating from 3.3 has tags.
- The logo is the puzzle's that the event starts with (`logoPuzzle`); Relay and other names get the plain cube.

## Consequences
- 3x3 and 3x3 OH are separate groups, filters and file names. "All 3x3, any type" is no longer one filter: pick each event.
- No column is renamed or dropped, so the upgrade is two `UPDATE` loops. But the code says `puzzle` for an event: the glossary and data-model say so.
- A typed event isn't tied to a puzzle, so "2-4 relay" or "4x4 BLD" need no list change. A typed name that starts with a puzzle's name gets that puzzle's logo.
- Converted names can be longer than a typed one (24 characters): nothing is cut.

## Alternatives considered
- **Keep both tags and group by the pair** (3x3 + OH as one group): no data change, but it keeps two fields for one idea and doesn't help a relay. Offered; the owner chose the merge.
- **Rename the columns** (`event`): SQLite can (API 30+), but every query, the backup format and old backups would change, for a name only the code sees.
- **Drop the old tags:** simpler, but users updating from 3.3 would lose them.
