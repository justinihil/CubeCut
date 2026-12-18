/*
 * CubeCut - cuts a speedcubing session video into one clip per solve.
 * Copyright (C) 2026 DadCuber
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, version 3 of the License,
 * with the additional terms in NOTICE.md (GPL section 7): the author credit must stay in the app's
 * About window, and changed versions must be marked as changed.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without
 * even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General
 * Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program (the
 * LICENSE file). If not, see <https://www.gnu.org/licenses/>.
 */
package com.example.cubecut

// ---------------------------------------------------------------------------------------
// (3.2-B) Tags: what was solved. (4.0, owner 2026-11-30) The event (3x3, 3x3 OH, Relay...) is one tag: it was a puzzle and a solve
// type, which kept 3x3 and 3x3 OH in one group and gave a relay only one puzzle. The event is stored in the `puzzle` columns; the
// `category` columns are no longer used (eventOf converted them, schema version 13). Pure logic, no Android imports.
// A video has a tag ("" = not tagged). A clip follows its video's tag unless the clip has its own:
//   ""      = follows the video
//   NO_TAG  = not tagged, even if the video is (the editor's "not this event" untick)
//   a name  = its own tag (set in the Gallery)
// A name from "Other" is stored as typed (cleaned by cleanTag), so any event fits without a schema change.
// ---------------------------------------------------------------------------------------

/**
 * (4.0) The events offered as buttons, in this order (owner, 2026-11-30). Anything else is "Other" with a typed name. (4.1, owner
 * 2026-12-18) Every WCA event is a button: 3x3 MBLD, 3x3 FMC, 4x4 BLD and 5x5 BLD joined, each next to its puzzle. A name typed
 * before exactly so ("4x4 BLD") is that button now; one typed in other capitals ("4x4 bld") stays as it was saved.
 */
val EVENTS = listOf(
    "3x3", "3x3 OH", "3x3 BLD", "3x3 MBLD", "3x3 FMC", "2x2", "4x4", "4x4 BLD", "5x5", "5x5 BLD", "6x6", "7x7",
    "Megaminx", "Pyraminx", "Skewb", "Square-1", "Clock", "FTO", "Relay", "PLL attack"
)

/** The puzzles that have a logo (PuzzleIcons.kt). An event shows the logo of the puzzle it starts with (logoPuzzle). */
val LOGO_PUZZLES = listOf("3x3", "2x2", "4x4", "5x5", "6x6", "7x7", "Megaminx", "Pyraminx", "Skewb", "Square-1", "Clock", "FTO")

/** Events of a 3x3 that don't start with "3x3" (logoPuzzle). */
private val THREE_BY_THREE_EVENTS = listOf("PLL attack")

/**
 * The puzzle whose logo [event] shows: the one it starts with ("3x3 OH" and a typed "4x4 BLD" give the 4x4, as a whole word, any
 * capitals), "3x3" for PLL attack, else "" (a plain cube: Relay, a typed name). "" for "" (not tagged).
 */
fun logoPuzzle(event: String): String {
    if (event.isEmpty()) return ""
    if (THREE_BY_THREE_EVENTS.any { it.equals(event, ignoreCase = true) }) return "3x3"
    return LOGO_PUZZLES.firstOrNull { p -> event.equals(p, ignoreCase = true) || event.startsWith("$p ", ignoreCase = true) } ?: ""
}

/** The solve type before 4.0 that adds nothing to the event: a normal 3x3 solve is just "3x3". */
private const val OLD_NORMAL_TYPE = "Normal"

/**
 * (4.0) The event of a puzzle and a solve type as stored before 4.0 (schema version 13 and old backups): "3x3" + "OH" gives "3x3 OH",
 * "3x3" + "Normal" gives "3x3", "" + "OH" gives "OH", "" + "Normal" gives "" (it said nothing). A result that is one of [EVENTS] in
 * other capitals becomes that entry. It isn't cut to the length of a typed name: nothing that was there is lost. [NO_TAG] stays as it is
 * when both are it; with only one, the other one counts.
 */
fun eventOf(puzzle: String, type: String): String {
    if (puzzle == NO_TAG && type == NO_TAG) return NO_TAG
    val p = if (puzzle == NO_TAG) "" else puzzle.trim()
    val t = if (type == NO_TAG || type.trim().equals(OLD_NORMAL_TYPE, ignoreCase = true)) "" else type.trim()
    val joined = listOf(p, t).filter { it.isNotEmpty() }.joinToString(" ").replace(Regex("\\s+"), " ")
    return EVENTS.firstOrNull { it.equals(joined, ignoreCase = true) } ?: joined
}

/**
 * (4.0) A clip's own event as stored, from the puzzle and solve type stored before 4.0: the clip's own ([ownPuzzle], [ownType]: ""
 * follows the video, NO_TAG not tagged) and its video's ([videoPuzzle], [videoType]). What the clip showed stays what it shows.
 */
fun clipEventOf(ownPuzzle: String, ownType: String, videoPuzzle: String, videoType: String): String {
    val video = eventOf(videoPuzzle, videoType)
    val shown = eventOf(resolveTag(ownPuzzle, videoPuzzle), resolveTag(ownType, videoType))
    return normalizeClipTag(if (shown.isEmpty()) NO_TAG else shown, video)
}

/** (4.0-F) Where a video was filmed (owner, 2026-11-26). Fixed choices; "Other" is one of them, not a typed name. */
val PLACES = listOf("Home", "Competition", "Other")

/** (4.0-L) The place a video gets when its timer was held up to the camera at the end (AnalysisQueue). */
const val COMPETITION = "Competition"

/**
 * (4.0-F) Every kind of tag, in the order the tag window shows them. Each says:
 * - [label]: its name in the app;
 * - [clipMayDiffer]: a clip can have its own (else only the video has one; the clip follows it);
 * - [askOnImport]: asked when one video is imported (several videos ask nothing, owner 2026-11-26);
 * - [typedNames]: names can be typed (Other / New); else only the fixed [fixed] choices.
 * The choices are [fixed], and for typed kinds also the names already used ([TagKind.CUBE]: your own list of cube models, typed once,
 * then picked). A new kind is one entry here, plus its columns in SessionStore (footage, and cuts if [clipMayDiffer]), Backup, the
 * Gallery filter and [withUserFieldsOf].
 */
enum class TagKind(val label: String, val fixed: List<String>, val clipMayDiffer: Boolean, val askOnImport: Boolean, val typedNames: Boolean) {
    EVENT("Event", EVENTS, true, true, true),                  // (4.0) was Puzzle and Solve type (owner, 2026-11-30)
    CUBE("Cube", emptyList(), true, true, true),
    PLACE("Place", PLACES, false, true, false);

    companion object {
        /** The kinds a clip's own tag window shows. */
        val forClips: List<TagKind> get() = entries.filter { it.clipMayDiffer }
    }
}

/**
 * A clip's own tag that means "not tagged, even though the video is". Never shown, never typed (cleanTag turns a typed "-" into "").
 * Stored in `cuts.puzzle` (the event) and `cuts.cube` only.
 */
const val NO_TAG = "-"

/**
 * (4.0) The line at the top of a clip's tag window: the place is the video's only, so it isn't there (the owner looked for it, 2026-11-27).
 */
const val CLIP_PLACE_NOTE = "Place is set per session: Sessions tab → Set tags."

/** An "Other" name is cut to this many characters: long enough for "Mirror blocks 3x3", short enough for a file name. */
private const val MAX_TAG_LENGTH = 24

/** The tag a clip counts as: its own ([own]) or else its video's ([video]); NO_TAG gives "" (not tagged). */
fun resolveTag(own: String, video: String): String = when (own) {
    "" -> video
    NO_TAG -> ""
    else -> own
}

/**
 * A typed "Other" name made ready to store: one space between words, at most MAX_TAG_LENGTH characters. A name that is one of
 * [known] in other capitals becomes that entry ("oh" -> "OH"), so the filter doesn't split one tag in two. "-" (NO_TAG) gives "".
 */
fun cleanTag(text: String, known: List<String>): String {
    val t = text.replace(Regex("\\s+"), " ").trim().take(MAX_TAG_LENGTH).trim()
    if (t == NO_TAG) return ""
    return known.firstOrNull { it.equals(t, ignoreCase = true) } ?: t
}

/** The tags in use, in a fixed order: the [known] buttons first in their order, then typed names A-Z. "" (not tagged) is left out. */
fun orderTags(values: Collection<String>, known: List<String>): List<String> {
    val distinct = values.filter { it.isNotEmpty() }.toSet()
    return known.filter { it in distinct } + distinct.filter { it !in known }.sortedBy { it.lowercase() }
}

/** True if a clip whose resolved tag is [value] passes a tag filter set to [filter] (null = any tag, "" = only clips not tagged). */
fun tagMatches(value: String, filter: String?): Boolean = filter == null || value == filter

/**
 * The clip's own tag after a tag window's choice (3.2-B): [choice] null = leave it as it is ([own]); otherwise the choice as stored
 * ("" = follow the video, NO_TAG = not tagged, or a name).
 */
fun applyTagChoice(own: String, choice: String?): String = choice ?: own

/**
 * A clip's own tag as stored: one that comes out the same as its video's tag ([video]) is stored as "" (follows the video), so a 3x3
 * clip in a 3x3 video is never told apart from the video's other clips, and follows the video if the video's tag changes later.
 * Also turns NO_TAG into "" in a video that isn't tagged.
 */
fun normalizeClipTag(own: String, video: String): String = if (resolveTag(own, video) == video) "" else own

/** True if a clip with its own event [ownEvent] shows the same as its video's event [videoEvent]. */
fun followsVideoTag(ownEvent: String, videoEvent: String): Boolean = normalizeClipTag(ownEvent, videoEvent) == ""

/**
 * The video's tag when a tag window's choice covers all of its clips: "" (follow) and null keep [video] as it is, NO_TAG makes it
 * not tagged, a name becomes the video's tag. Its clips then follow it (see resetOwnTag).
 */
fun videoTagFor(video: String, choice: String?): String = when (choice) {
    null, "" -> video
    NO_TAG -> ""
    else -> choice
}

/** A clip's own tag when its whole video took the choice (videoTagFor): it follows the video again, unless the choice left it as it was. */
fun resetOwnTag(own: String, choice: String?): String = if (choice == null) own else ""
