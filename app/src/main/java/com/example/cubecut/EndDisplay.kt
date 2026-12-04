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

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

// (4.0-L) A timer shown at the END of the video (owner, 2026-11-29: competition videos). The timer, a Stackmat, can't be read while you
// solve: it is small and behind your hands. After the solve you pick up the phone and hold it over the display. So:
//  - the time is read in the last seconds, close up, with the seven-segment reader (SegmentRows, SegmentGrid), several pictures agreeing;
//  - the cut is the first picture the time is read in, as a session's cut is the first frame that shows the final time (owner): the clip
//    ends on the display, with the padding after it, and starts END_EXTRA_BEFORE earlier than its padding says, to hold the solve;
//  - for the report only: where the solve ended, where the picture first stopped looking like the still scene of the solve (your hands go
//    to the timer, the cube is put down, then the phone is picked up).
// (owner, 2026-11-29) It goes first, before the usual search, and is taken when the video is about one solve long (fitsOneSolve): the usual
// search took 1 to 5 minutes on a phone on a patterned mat and found nothing. Otherwise it is kept for when the usual search finds nothing.
// One solve per video.

/** The display is looked for in the last this many seconds of the video, one picture every [END_STEP]. Some show it for only 0.3 s. */
private const val END_LOOK_SEC = 3.0
private const val END_STEP = 0.125

/**
 * Pictures are read this many times smaller. The display is held up close (digits 100 to 190 px), and its segments are separate pieces
 * with gaps between them: at half size more of them join, more pictures are read, and it is 2.5 times quicker (12 competition videos:
 * 8 read instead of 7).
 */
private const val END_SHRINK = 2

/** A row of digits lower than this share of the picture's width isn't a display held up close. */
private const val END_MIN_DIGIT = 0.04

/**
 * A read's decimal point must leave at least this gap, in shares of the digits' pitch (about 0.2 on a Stackmat). A drawn 6.821 was read
 * as 8.21 by a grid without one.
 */
private const val END_POINT_GAP = 0.08

/** As SegmentFinder's ROW_WORTH: rows less like digits than this aren't read. And at most this many rows a picture. */
private const val END_ROW_WORTH = 0.72
private const val END_ROWS_CHECKED = 24

/** The time must be read in at least this many pictures. One picture alone read a wrong time in 4 of 12 videos. */
private const val END_AGREE = 2

/**
 * (4.0-N) The time is sure when it is read in more than this many times as many pictures as any other time read there that doesn't go
 * with it. Right ones in the competition videos: 6.569 10 to 6.565 4 (lost with 3), 18.586 7 to 18.566 2. When it isn't sure (owner,
 * 2026-12-02: take one and mark it to check), the longest of those times is taken: a time too short starts the clip after the solve
 * began, one too long only adds a little before it. The owner's not-found videos: 41.520 10 to 47.520 7 (155054, right: 47.520), 00.700 2
 * to 8.700, 58.70 and 60.700 1 (150552, right: 58.700; 60.700 can't be shown), 13.00 2 to 3.003 1 (143409, right: 13.609).
 */
private const val END_CLEAR = 2

/**
 * (4.0-N) A Stackmat G4 (the one with *SAVE*) shows its digits on an arch that follows its curved window: the left ones tilt left, the
 * right ones right, the middle ones stand higher. A row is read as straight, with one slant, so none of the owner's 5 G4 videos was read.
 * When nothing is read in the last second, the pictures are read again made straight for an arch of each of these bends (how far a
 * place is below the middle: this times its distance from the middle, squared, in half-size pixels). Alone, each read 1 to 4 of the 5;
 * 3 bends cost 3 reads a picture, only in videos where nothing was read straight.
 */
private val END_ARCHES = doubleArrayOf(0.001, 0.0015, 0.002)

/**
 * When fewer agree, this many frames on each side of a picture that read something are read too, this far apart: a display that was held
 * up for 0.3 s at the very end falls between the pictures above.
 */
private const val CLOSER_FRAMES = 3
private const val CLOSER_STEP = 1.0 / 30

/** Minutes: the colon between them and the seconds is this much wider than a digit's place, in shares of the digits' pitch. */
private const val COLON_MIN = 0.06
private const val COLON_MAX = 0.72

/**
 * A digit left of the units (tens, minutes) must be at least this dark, per lit segment, compared with the units and decimals: a
 * Stackmat also shows its unlit segments, faintly (0.4 as dark in 1:03.821), and at an angle more (a drawn "8.332" with them at 0.4 was
 * read "88.332"). And at least this like a digit: a lone "1" is thin and fits its shape only about 0.5 (1:03.821).
 */
private const val LIT = 0.75f
private const val MINUTE_LIKE = 0.45f

// the end of the solve
/** The still scene is looked at from this long before the end of the video, one small picture every [STILL_STEP], [STILL_SHRINK] times smaller. */
private const val STILL_BACK = 12.0
private const val STILL_STEP = 0.2
private const val STILL_SHRINK = 8

/** The still scene: each pixel's middle value over the small pictures from [STILL_BACK] to this long before the end. */
private const val STILL_UNTIL = 6.0

/**
 * A picture is still when its pixels differ from the still scene by no more than twice the usual difference, or the usual plus this
 * much (0..255). Most pixels change once the cube is put down and the hands go to the timer; the hands of the solve alone don't.
 */
private const val STILL_MORE = 4.0

/** The camera moved at the end when this many of the last [MOVED_OF] small pictures aren't still. Else the display isn't looked for. */
private const val MOVED = 2
private const val MOVED_OF = 5

/**
 * Whether the camera moved is looked at with small pictures this far apart (20 pictures); the closer ones above only for a display that
 * was read, for the report. It runs on every video now, so it must cost little.
 */
private const val MOVED_STEP = 0.6

/** The display is read in the last this many seconds first; only when something is read there, in all of [END_LOOK_SEC]. */
private const val PROBE_SEC = 1.0

/**
 * (4.0-N) ...and, one picture every [BACK_STEP], this far back from the end, where the camera had moved ([StillScene]): a display can be
 * held up a few seconds before the end, the phone then put back down (the owner's not-found videos: 4, shown 2 to 5 s before the end;
 * read in the last 6 s, all 4 were read; the camera kept moving from 5.4 to 6.6 s before the end on). Only back to where the camera
 * began to move for good ([StillScene.movingSince]), so a home video whose phone is picked up at the very end costs little more. When
 * something is read back there, the pictures around it are read as at the end.
 */
private const val END_BACK_SEC = 6.0
private const val BACK_STEP = 0.25

/**
 * (owner, 2026-11-29) A display read first is taken when the video is at most the time read and this much more: about one solve long
 * (12 competition videos: 13 to 31 s more). A session of many solves is longer, and its usual search goes first.
 */
private const val ONE_SOLVE_MORE = 60.0

/**
 * Note on the solve: when it started is a guess. It is stored with the cut, and computeClips knows such a solve by it: never change it.
 * (Owner, 2026-11-29) It doesn't flag the solve to check (noteNeedsCheck), and the editor doesn't show it.
 * (Debug build 1090f67 wrote "time read at the end - check where the solve ends"; its cuts were at the guessed end of the solve.)
 */
const val END_NOTE = "time read when shown at the end - check the clip holds the whole solve"

/**
 * (4.0-N, owner 2026-12-02) The note on a time read at the end when another time was read there too ([END_CLEAR]): the longest was
 * taken. It flags the solve to check, and gets [END_EXTRA_BEFORE] like [END_NOTE]. Stored with the cut: never change it.
 */
const val END_UNSURE_NOTE = "another time was read at the end too; the longest was taken - check it"

/** Was this solve's time read from a timer held up at the end ([END_NOTE] or [END_UNSURE_NOTE])? Its clip starts earlier. */
fun isReadAtTheEnd(note: String): Boolean = note == END_NOTE || note == END_UNSURE_NOTE

/**
 * (owner, 2026-11-29) A clip of such a solve starts this much earlier than its padding says: its cut is where the time was shown, about
 * this long after the solve ended (12 competition videos: 2.9 to 7.0 s, 4.0 on average; assumed: you show it as soon as you can). With
 * the scramble a one-solve clip starts at 0:00 anyway.
 */
const val END_EXTRA_BEFORE = 4.0

/**
 * The time a timer shows at the end of a video ([text], e.g. "8.332" or "1:03.821"), read in [agreeing] of [pictures] pictures, first at
 * [shownSec] (the cut). For the report: [solveEndSec], where the solve seems to have ended; null when no still picture was found.
 * (4.0-N) [others]: other times read there too often to be sure of [text] (it is the longest); empty when it is sure.
 */
class EndDisplay(
    val text: String, val shownSec: Double, val agreeing: Int, val pictures: Int, val solveEndSec: Double?,
    val others: List<String> = emptyList()
)

/** Is a video of [durationSec] seconds about one solve long, for the time [end] shows? Then that display goes before the usual search. */
fun fitsOneSolve(end: EndDisplay, durationSec: Double): Boolean {
    val seconds = parseTimeSeconds(end.text) ?: return false
    return durationSec <= seconds + ONE_SOLVE_MORE
}

/**
 * A timer held up to the camera at the end of the video, or null. [pic] gives the pictures. Throws [ScanCancelled] when [isCancelled]
 * says so. Costs 20 small pictures when the camera didn't move at the end, 8 pictures read more when it did, and when something is read
 * in the last second, 16 more and 60 small ones for the report. [notes] gets what was read, for the report. (4.0-N) [onMoved] is told
 * whether the camera moved at the end (not told for a video too short to say), for the search log.
 */
fun findEndDisplay(
    pic: PicAt, durationSec: Double, isCancelled: () -> Boolean = { false }, notes: MutableList<String> = ArrayList(),
    onMoved: (Boolean) -> Unit = {}
): EndDisplay? {
    fun at(t: Double): GrayPic? {
        if (isCancelled()) throw ScanCancelled()
        return pic.at(t)
    }
    val quick = StillScene.of(durationSec, MOVED_STEP) { t -> at(t)?.shrunk(STILL_SHRINK) } ?: return null
    val moved = quick.movedAtTheEnd()
    onMoved(moved)
    if (!moved) { notes.add("the camera didn't move at the end"); return null }

    val votes = LinkedHashMap<String, Int>()
    val firstSeen = HashMap<String, Double>()
    val readAt = ArrayList<Double>()
    var pictures = 0
    var onAnArch = false
    val bendsOf = HashMap<String, MutableSet<Double>>()     // (on an arch) which bends read each time
    val from = max(0.0, durationSec - END_LOOK_SEC)
    fun read(t: Double) {
        val g = at(t)?.shrunk(END_SHRINK) ?: return
        pictures++
        val reads = if (!onAnArch) endReads(g) else END_ARCHES.flatMap { bend ->
            endReads(straightened(g, bend)).onEach { bendsOf.getOrPut(it) { HashSet() }.add(bend) }
        }.distinct()
        if (reads.isNotEmpty()) readAt.add(t)
        for (r in reads) {
            votes[r] = (votes[r] ?: 0) + 1
            if (t < (firstSeen[r] ?: Double.MAX_VALUE)) firstSeen[r] = t
        }
    }
    val times = generateSequence(from) { it + END_STEP }.takeWhile { it < durationSec - 1e-6 }.toList()
    // the last second first: a camera that moved at the end mostly shows nothing there; (4.0-N) and back to where it began to move
    val movedFrom = quick.movingSince()
    val back = generateSequence(durationSec - PROBE_SEC - BACK_STEP) { it - BACK_STEP }
        .takeWhile { it >= maxOf(movedFrom - MOVED_STEP / 2, durationSec - END_BACK_SEC, 0.0) }.toList()
    val last = times.filter { it >= durationSec - PROBE_SEC }
    for (u in last) read(u)
    val lookedBack = votes.isEmpty()
    if (lookedBack) for (u in back) read(u)
    val probe = last + back
    if (votes.isEmpty()) {
        // (4.0-N) a Stackmat G4: its digits on an arch
        onAnArch = true
        pictures = 0
        for (u in probe) read(u)
        if (votes.isEmpty()) { notes.add("nothing read in the last second"); return null }
        notes.add("read as on an arch")
    }
    // (4.0-N) the rest of the last seconds, and around a display shown before them
    val earliest = readAt.minOrNull() ?: durationSec
    val rest = if (earliest >= from) times else generateSequence(max(0.0, earliest - 1.0)) { it + END_STEP }.takeWhile { it < durationSec - 1e-6 }.toList()
    if (earliest < from) notes.add("shown %.1f s before the end".format(Locale.ROOT, durationSec - earliest))
    for (u in rest.filter { it < durationSec - PROBE_SEC && !(lookedBack && back.any { b -> abs(b - it) < 1e-6 }) }) read(u)
    // a display seen for a moment only (0.3 s): the frames next to the pictures that read something are read too
    if ((votedTime(votes)?.second ?: 0) < END_AGREE) {
        for (seen in readAt.toList()) for (k in 1..CLOSER_FRAMES) for (side in listOf(-1, 1)) {
            val u = seen + side * k * CLOSER_STEP
            if (u >= min(from, earliest - 1.0) && u < durationSec - 1e-6) read(u)
        }
    }
    notes.add("read at the end: " + votes.entries.joinToString(", ") { "${it.key} x${it.value}" }.ifEmpty { "nothing" })
    val pick = pickEndTime(votes, strict = onAnArch) ?: return null
    // (on an arch, the time must be read at 2 bends: bent, a straight display drawn as 19.107 read 1.510 at one bend, in every picture;
    // the owner's 5 G4 videos read theirs at 2 or 3)
    if (onAnArch && bendsOf.filterKeys { supports(it, pick.text) }.values.flatten().toSet().size < 2) {
        notes.add("${pick.text} read at one bend only: not taken")
        return null
    }
    if (pick.others.isNotEmpty()) notes.add("not clear: ${pick.others.joinToString(", ")} read too; took the longest, ${pick.text}")
    val shown = firstSeen.filterKeys { supports(it, pick.text) }.values.min()
    // (for the report: where the solve seems to have ended)
    val still = StillScene.of(durationSec, STILL_STEP) { u -> at(u)?.shrunk(STILL_SHRINK) }
    return EndDisplay(pick.text, shown, pick.agreeing, pictures, still?.endBefore(shown), pick.others)
}

/** The time taken from the pictures' reads: [text], read in [agreeing] pictures; [others]: the times read too often to be sure of it. */
internal class EndPick(val text: String, val agreeing: Int, val others: List<String>)

/**
 * The time to take from [votes] (each time read, in how many pictures), or null. The time most pictures agree on ([votedTime]) must be
 * read in [END_AGREE] pictures. It is sure when no other time comes close ([END_CLEAR]), on its own or (4.0-N) all of them together;
 * else (4.0-N, owner 2026-12-02) the longest of them is taken and they are named. Times a timer can't show (60 seconds or more without
 * minutes: 60.700 for 58.700) aren't counted, nor 0 ([isSolveTime]). (4.0-N) When [strict] (read on an arch, [END_ARCHES]: three
 * bends of each picture read three times as many stray times), a time with minutes counts, and a time can be taken as the longest, only
 * when read in [END_AGREE] pictures (the owner's G4 videos: 6:12.530 for 12.530, an unlit digit read as minutes, and 17.100 for 12.149,
 * each in 1 picture).
 */
internal fun pickEndTime(votes: Map<String, Int>, strict: Boolean = false): EndPick? {
    val shown = votes.filter { (time, n) -> isSolveTime(time) && (!strict || ':' !in time || n >= END_AGREE) }
    fun support(x: String) = shown.entries.sumOf { (y, n) -> if (supports(y, x)) n else 0 }
    val (voted, agreeing) = votedTime(shown) ?: return null
    if (agreeing < END_AGREE) return null
    val apart = shown.keys.filter { !goesWith(it, voted) }
    var rivals = apart.filter { support(it) * END_CLEAR >= agreeing }
    // (4.0-N) other times, none read often enough on its own, can come that close together (143409, right 13.609: 3.609 5, 13.00 and
    // 3.003 2 each, 13.605 and two more 1 each)
    if (rivals.isEmpty() && apart.sumOf { shown.getValue(it) } * END_CLEAR >= agreeing) rivals = apart
    if (rivals.isEmpty()) return EndPick(voted, agreeing, emptyList())
    val longest = (rivals + voted).filter { !strict || support(it) >= END_AGREE }
        .maxWith(compareBy<String> { parseTimeSeconds(it) ?: 0.0 }.thenBy { support(it) }.thenBy { it.length })
    return EndPick(longest, support(longest), (rivals + voted).filter { !goesWith(it, longest) })
}

/**
 * Can [time] be a solve's, shown on a timer? Its seconds (after any minutes) are below 60, and (4.0-N) it is more than 0: one not-found
 * video showed the display after it was reset (20260920_150235, 0.000 in 13 pictures).
 */
private fun isSolveTime(time: String): Boolean =
    (time.substringAfter(':').substringBefore('.').toIntOrNull() ?: 0) < 60 && (parseTimeSeconds(time) ?: 0.0) > 0.0

// ---------------------------------------------------------------------------------------
// reading the display
// ---------------------------------------------------------------------------------------

/** The digits of a time without its colon: "1:03.821" -> "103.821". */
private fun digitsOf(s: String) = s.replace(":", "")

/** [read] counts for [time]: it is the same, or its end ("3.821" of "1:03.821", "8.586" of "18.586": a first digit wasn't read). */
private fun supports(read: String, time: String): Boolean =
    read == time || (digitsOf(time).length > digitsOf(read).length && digitsOf(time).endsWith(digitsOf(read)))

/**
 * (4.0-N) [a] and [b] can be the same time read: one is the other's end ([supports]), or the same seconds with fewer decimals ("22.80" of
 * "22.802": a grid that missed the last digit).
 */
private fun goesWith(a: String, b: String): Boolean {
    if (supports(a, b) || supports(b, a)) return true
    val (wa, da) = Pair(digitsOf(a.substringBefore('.')), a.substringAfter('.', ""))
    val (wb, db) = Pair(digitsOf(b.substringBefore('.')), b.substringAfter('.', ""))
    return wa == wb && (da.startsWith(db) || db.startsWith(da))
}

/** The time most pictures agree on, counting shorter reads of its end; on a tie the longer time. With how many pictures. */
internal fun votedTime(votes: Map<String, Int>): Pair<String, Int>? =
    votes.keys.map { x -> Pair(x, votes.entries.sumOf { (y, n) -> if (supports(y, x)) n else 0 }) }
        .maxWithOrNull(compareBy<Pair<String, Int>> { it.second }.thenBy { it.first.length })

private class EndRead(val text: String, val height: Double, val box: Area)

/**
 * The grids through a first [row]: the one [SegmentGrid.through] makes (4 digits or more), or (4.0-N) for a row of 3 digits, the grids
 * with a 4th place on either side, one pitch away (the narrower of its two gaps; the other may hold the point). Held up close, a display's
 * row often lost one digit (the owner's not-found videos: "652" of 6.520, its 0 a clean blob of its own), and a grid needs 4. Whether a
 * digit is there is for the grid's reading to say ([heldSegmentRow]: every digit sure), and the vote for the pictures. Only grids with 3
 * decimals: a Stackmat shows 3 (both of the owner's models), and as 2 such grids read "5.09" for 5.097 in more pictures than 5.097 itself.
 */
private fun gridsThrough(row: SegmentRow): List<SegmentGrid> {
    SegmentGrid.through(row)?.let { return listOf(it) }
    val r = row.rights
    if (r.size != 3) return emptyList()
    val pitch = minOf(r[1] - r[0], r[2] - r[1])
    if (pitch <= 0.0) return emptyList()
    return listOf(r[0] - pitch, r[2] + pitch).mapNotNull { extra ->
        val rights = (r.toList() + extra).sorted().toDoubleArray()
        SegmentGrid.through(SegmentRow(row.text, row.score, row.turn, row.slope, row.lean, row.height, row.digitWidth, row.top, row.bottom, rights, row.dark))
            ?.takeIf { it.decimals == 3 }
    }
}

/**
 * (4.0-N) [g] made straight for a row on an arch of [bend] ([END_ARCHES]): each place moved up by [bend] times its distance from the
 * middle, squared, and turned to stand upright as the arch's digits lean. Around the picture's middle: a display elsewhere is only
 * moved or tilted a little more, which a row's slope and slant take up.
 */
private fun straightened(g: GrayPic, bend: Double): GrayPic {
    val out = ByteArray(g.w * g.h)
    val x0 = g.w / 2.0
    val y0 = g.h / 2.0
    for (y in 0 until g.h) for (x in 0 until g.w) {
        val dx = x - x0
        val fx = (x - 2 * bend * dx * (y - y0)).roundToInt().coerceIn(0, g.w - 1)
        val fy = (y + bend * dx * dx).roundToInt().coerceIn(0, g.h - 1)
        out[y * g.w + x] = g.d[fy * g.w + fx]
    }
    return GrayPic(g.w, g.h, out)
}

/**
 * The times one picture shows. Where two reads overlap and go together, only the one with taller digits is kept: the other read part of
 * its digits. (4.0-N) Two that overlap and don't go together are both kept, for [END_CLEAR]: 155054 read 47.520 and 41.520 at the same
 * place, the taller grid a little too high (the 7 lost its top bar), and only that wrong one was kept, in 10 pictures.
 */
private fun endReads(g: GrayPic): List<String> {
    val all = ArrayList<EndRead>()
    // (a patterned mat makes hundreds of rows of 1s; a display held up close is big)
    val rows = segmentRows(g, dropWideEnds = true).filter { it.score >= END_ROW_WORTH && it.height >= END_MIN_DIGIT * g.w && !it.text.all { c -> c == '1' } }
    for (row in rows.take(END_ROWS_CHECKED)) for (through in gridsThrough(row)) {
        val grid = through.widenedIn(g)
        val (r, here) = heldSegmentRow(grid, g) ?: continue
        if (here.gap < END_POINT_GAP * here.pitch) continue
        all.add(EndRead(withMinutes(onlyLit(r.text, here, g), here, g), here.height, Area(r.left, r.top, r.right, r.bottom)))
    }
    val kept = ArrayList<EndRead>()
    for (a in all.sortedByDescending { it.height }) {
        if (kept.none { k -> k.text == a.text || (goesWith(k.text, a.text) && a.box.left < k.box.right && k.box.left < a.box.right && a.box.top < k.box.bottom && k.box.top < a.box.bottom) }) kept.add(a)
    }
    return kept.map { it.text }
}

/**
 * How much contrast each digit has when its segments are one unit dark: a 1 has few dark pixels, so less contrast than an 8 that is as
 * dark. (The place is the digit with 4 pixels around it, SegmentGrid's ROOM.)
 */
private val SPREAD: FloatArray by lazy {
    val out = FloatArray(10)
    for ((d, s) in SEGMENT_DIGITS) {
        val p = drawnDigit(s).sum() / ((SEG_W + 8) * (SEG_H + 8))
        out[d] = max(out[d], sqrt(p * (1 - p)))
    }
    out
}

/** How dark the lit segments of [place] are, the same for every digit. */
private fun darkness(place: PlaceRead): Float = place.contrast / SPREAD[place.digit]

/** How dark the units and decimals of [places] are, typically. */
private fun typicalDarkness(places: List<PlaceRead>, decimals: Int): Float =
    places.take(decimals + 1).map { darkness(it) }.sorted().let { it[it.size / 2] }

/** Is [place] a lit digit, as dark as the units and decimals ([typical])? */
private fun isLit(place: PlaceRead, typical: Float): Boolean = place.likeness >= MINUTE_LIKE && darkness(place) >= LIT * typical

/** [text] without the digits left of the units that aren't lit (the faint unlit segments of a Stackmat, read as an 8), and all before them. */
private fun onlyLit(text: String, grid: SegmentGrid, g: GrayPic): String {
    val whole = text.substringBefore('.')
    if (whole.length <= 1) return text
    val dec = grid.decimals
    val places = grid.read(g, dec + whole.length)
    val typical = typicalDarkness(places, dec)
    var keep = 1
    while (keep < whole.length && isLit(places[dec + keep], typical)) keep++
    return whole.takeLast(keep) + "." + text.substringAfter('.')
}

/**
 * [text] with the minutes in front, if a lit digit stands left of the seconds behind a colon; else [text]. The tens of seconds may be
 * blank (a Stackmat shows "1: 3.821").
 */
private fun withMinutes(text: String, grid: SegmentGrid, g: GrayPic): String {
    val whole = text.substringBefore('.')
    if (whole.length > 2) return text
    val dec = grid.decimals
    val places = grid.read(g, dec + 2)
    val typical = typicalDarkness(places, dec)
    val tens = places[dec + 1]
    val tensLit = isLit(tens, typical)
    if (tensLit && (tens.likeness < 0.55f || tens.digit > 5)) return text
    var best: PlaceRead? = null
    var k = COLON_MIN
    while (k <= COLON_MAX + 1e-9) {
        val m = grid.copy(right = grid.right - grid.pitch * k).read(g, dec + 3)[dec + 2]
        if (m.digit != 0 && isLit(m, typical) && (best == null || m.likeness > best.likeness)) best = m
        k += COLON_MIN
    }
    val minutes = best ?: return text
    val seconds = if (whole.length == 1) "${if (tensLit) tens.digit else 0}$whole" else whole
    return "${minutes.digit}:$seconds.${text.substringAfter('.')}"
}

// ---------------------------------------------------------------------------------------
// the end of the solve
// ---------------------------------------------------------------------------------------

/**
 * Small pictures of the last [STILL_BACK] seconds ([times]), and how far each one is from the still scene of the solve ([away]: the
 * middle of its pixels' differences, so hands in part of the picture don't count). [limit]: up to this, a picture is still.
 */
internal class StillScene(val times: DoubleArray, val away: DoubleArray, val limit: Double) {
    /** Did the camera move (or a hand cover it) at the very end? */
    fun movedAtTheEnd(): Boolean = away.takeLast(MOVED_OF).count { it > limit } >= MOVED

    /** (4.0-N) Since when the camera kept moving (or a hand kept covering it) to the end: its first picture of that; the end if not. */
    fun movingSince(): Double {
        var i = away.size
        while (i > 0 && away[i - 1] > limit) i--
        return times.getOrNull(i) ?: Double.MAX_VALUE
    }

    /**
     * Where the solve ended, going back from the display at [shownSec]: just after the last two still pictures in a row. Null when there
     * are none.
     */
    fun endBefore(shownSec: Double): Double? {
        var i = times.indexOfLast { it < shownSec }
        while (i >= 1) {
            if (away[i] <= limit && away[i - 1] <= limit) return times.getOrNull(i + 1)
            i--
        }
        return null
    }

    companion object {
        /**
         * From [small] (a small picture at a second, or null) every [step] seconds over the end of a video of [durationSec] seconds; null if
         * too few pictures.
         */
        fun of(durationSec: Double, step: Double, small: (Double) -> GrayPic?): StillScene? {
            val times = ArrayList<Double>()
            val pics = ArrayList<GrayPic>()
            var t = max(0.0, durationSec - STILL_BACK)
            while (t < durationSec - 1e-6) {
                small(t)?.let { p -> if (pics.isEmpty() || (p.w == pics[0].w && p.h == pics[0].h)) { times.add(t); pics.add(p) } }
                t += step
            }
            val calm = times.indices.filter { times[it] <= durationSec - STILL_UNTIL }
            if (calm.size < 5 || pics.size < calm.size + MOVED_OF) return null
            val n = pics[0].w * pics[0].h
            val scene = IntArray(n)
            val values = IntArray(calm.size)
            for (k in 0 until n) {
                for ((j, i) in calm.withIndex()) values[j] = pics[i].d[k].toInt() and 255
                values.sort()
                scene[k] = values[values.size / 2]
            }
            val diffs = IntArray(n)
            val away = DoubleArray(pics.size) { i ->
                val d = pics[i].d
                for (k in 0 until n) diffs[k] = abs((d[k].toInt() and 255) - scene[k])
                diffs.sort()
                diffs[n / 2].toDouble()
            }
            val usual = calm.map { away[it] }.sorted().let { it[it.size / 4] }
            return StillScene(times.toDoubleArray(), away, max(2 * usual, usual + STILL_MORE))
        }
    }
}
