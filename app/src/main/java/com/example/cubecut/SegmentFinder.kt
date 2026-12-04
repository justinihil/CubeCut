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

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// (3.3-C) Finds a seven-segment timer in a video by itself: rows of digits (SegmentRows.kt), a grid through each (SegmentGrid.kt), and the
// first grid whose seconds and tenths RISE WITH THE CLOCK in several pictures is the timer. Nothing is learned: the ten digits look the
// same on every such display. Pure logic, like TimerFinder.kt.

/**
 * Places looked at before giving up, and again in softened pictures (a strongly noisy video needs that, and it only helps there).
 * (4.0-S2, owner 2026-11-28: about twice what the hardest reference video needed, 34 places; they were 120 and 40. Each place reads the
 * whole picture at four sizes, which on a busy picture was 70 % of the time of a 30 s video without a timer.)
 */
private const val SEGMENT_PLACES = 68
private const val SEGMENT_PLACES_SOFT = 20

/**
 * (4.0-S2) Places at least this far apart (seconds). A seven-segment timer shows its running time for a whole solve, so places every
 * half second of a 30 s clip only read the same moments again, at the price of the most costly picture there is (owner's 30 s competition
 * clip: 76 places, about 4 s each on the phone). Long videos have their places further apart anyway.
 */
private const val SEGMENT_GAP = 1.5

/**
 * (4.0-N, owner 2026-12-01) When this many places showed no sign of a timer, the search stops. A sign is a grid that rose with the clock
 * in [SIGN_PICTURES] pictures, or a time read with every digit sure ([heldSegmentRow]). It replaces step D of 4.0-S2 (stop after 20
 * places without a row worth checking), which a busy mat never set off: its rows are worth checking but never rise.
 * The owner's batch of 163 videos (phone search log, 2026-12-01): every seven-segment timer found showed a sign by place 3, mostly a time
 * read; of the 47 videos it didn't find, 2 ever showed one. Stopping at place 10 saved about 5500 of the 11700 s spent on videos whose
 * timer wasn't found, and lost none. PC: the QiYi videos (found at places 3, 19 and 34) and digital 4 (by its final times) by place 3.
 */
private const val SEGMENT_SIGN_PLACES = 10
private const val SIGN_PICTURES = 2
private const val SOFT = 1.3

/** A run is this many pictures, this far apart, all rising with the clock. */
private const val SEGMENT_PICTURES = 6
private const val SEGMENT_STEP = 0.5

/** How far a tenth may be off the clock. */
private const val SEGMENT_OFF = 0.11

/**
 * (4.0) Places looked at where the seven-segment timer of the video before was. Fewer than for solid digits, and no search far away:
 * each place costs several looks at the whole picture, and when the timer isn't there they are all lost (PC: +9 s, 32 places with
 * the far search, on a video with another timer). A timer that is there shows in the first places where it runs.
 */
private const val HINT_SEGMENT_PLACES = 16

/** First rows worth checking: their likeness, and how many per place. */
private const val ROW_WORTH = 0.72
private const val ROWS_CHECKED = 24

/** Digits have to fit at least this well where a run is read. */
private const val FITS = 0.55f

/** A seven-segment timer: its grid as it was at second [t], what it showed there, and how well its digits fit (1 = perfectly). */
class FoundSegments(val grid: SegmentGrid, val t: Double, val shown: List<Double>, val fit: Double)

/**
 * [found] null = there is none. [held]: the final times read on the way, with their grid, for [findHeldSegments]. The rest is for the debug
 * report: places looked at, rows checked, and seconds spent on rows and on checking.
 */
class SegmentResult(
    val found: FoundSegments?, val places: Int, val checked: Int, val rowsSec: Double, val checkSec: Double, val fitSec: Double,
    val held: List<Pair<Sighting, SegmentGrid>> = emptyList(),
    val firstChecked: Int = -1          // (4.0) the place where a row was first worth checking (-1: none was)
)

/** A final time stands still: this long before or after it was seen, it reads the same (as in HeldFinder.kt). */
private const val HELD_STILL_SEC = 0.15

/** A final time has at least this many digits, all of them sure. */
private const val HELD_SEGMENT_DIGITS = 3

/**
 * The time [grid] shows in [g] if every digit of it is sure, as a number seen there, with the grid where it was read; else null. For a
 * seven-segment timer that shows only its final times (csTimer's "digital" fonts with "solve" while it runs).
 */
fun heldSegmentRow(grid: SegmentGrid, g: GrayPic): Pair<TimeRow, SegmentGrid>? {
    val (here, fit) = grid.located(g, 3)
    if (fit < FITS) return null
    val places = here.read(g)
    val text = segmentText(places, here.decimals)
    val digits = text.count { it.isDigit() }
    if ('?' in text || digits < HELD_SEGMENT_DIGITS) return null
    val box = here.box(digits)
    return Pair(TimeRow(text, places.take(digits).minOf { it.likeness }, here.height, box.left, box.top, box.right, box.bottom, here.dark, 0, emptyList()), here)
}

/**
 * A seven-segment timer that shows no running time, found by its final times among those [findSegments] read on its way ([held]), as
 * [findHeldTimer] does for solid digits: its grid, or null. [pic] is asked for a few pictures more. [notes] gets a line for the report.
 */
fun findHeldSegments(held: List<Pair<Sighting, SegmentGrid>>, pic: PicAt, notes: MutableList<String> = ArrayList()): SegmentGrid? {
    val gridOf = java.util.IdentityHashMap<TimeRow, SegmentGrid>()
    for ((s, g) in held) gridOf[s.row] = g
    val (_, still) = heldPlace(held.map { it.first }, { s ->
        listOf(-HELD_STILL_SEC, HELD_STILL_SEC).any { d -> pic.at(s.t + d)?.let { heldSegmentRow(gridOf.getValue(s.row), it) }?.first?.text == s.row.text }
    }, notes) ?: return null
    return gridOf.getValue(still[0].row)
}

/** (4.0) How many places [findSegments] looks at in a video of [durationSec] seconds when it finds nothing. For the progress bar. */
fun segmentPlaceBudget(durationSec: Double): Int = spreadPlaces(durationSec, SEGMENT_PLACES).size.let { it + min(SEGMENT_PLACES_SOFT, it) }

/** (4.0) The same for [findSegmentsNear] (where the last video's timer was). */
fun segmentHintBudget(durationSec: Double): Int = spreadPlaces(durationSec, HINT_SEGMENT_PLACES).size

/**
 * Seconds spread over the video, halving the gaps. (4.0-S2) A place closer than [SEGMENT_GAP] to one taken before is left out, so a
 * short video isn't looked at every half second; a long one gets the same places as before.
 */
private fun spreadPlaces(duration: Double, most: Int): List<Double> {
    val out = ArrayList<Double>()
    var q = 2
    while (out.size < most && duration / q >= SEGMENT_GAP / 4) {
        for (i in 0 until q) {
            val t = (duration * (2 * i + 1) / (2 * q) * 2).roundToInt() / 2.0
            if (out.none { abs(it - t) < SEGMENT_GAP }) out.add(t)
        }
        q *= 2
    }
    return out.take(most)
}

/**
 * The pictures of a run that begins with [first] at second [t], if all of them can be read with [grid] and rise with the clock; and the
 * times they show. [frame] gives the others; [kept] keeps them for the next grid tried at this place.
 */
private fun rising(
    grid: SegmentGrid, t: Double, first: GrayPic, kept: MutableMap<Int, GrayPic>, frame: (Double) -> GrayPic?, depth: IntArray? = null
): Pair<List<GrayPic>, List<Double>>? {
    val shown = ArrayList<Double>()
    for (k in 0 until SEGMENT_PICTURES) {
        // (4.0-N) for the log: how many pictures rose with the clock before one didn't
        if (depth != null) depth[0] = max(depth[0], k)
        val g = if (k == 0) first else kept[k] ?: frame(t + k * SEGMENT_STEP)?.also { kept[k] = it } ?: return null
        val (here, fits) = grid.located(g, 3)
        if (fits < FITS) return null
        shown.add(tenthsOf(here.read(g, grid.decimals + 1), grid.decimals) ?: return null)
        // (seconds without their tens: a faint first digit may be missed)
        if (abs((shown[k] - shown[0] - k * SEGMENT_STEP + 5).mod(10.0) - 5) > SEGMENT_OFF) return null
    }
    if (depth != null) depth[0] = SEGMENT_PICTURES
    return Pair(listOf(first) + (1 until SEGMENT_PICTURES).map { kept.getValue(it) }, shown)
}

/**
 * (4.0) The seven-segment timer where the one of the video before was ([hint]): at up to [HINT_SEGMENT_PLACES] places, its grid is looked
 * for around there (also pushed a little), and must rise with the clock in six pictures as in [findSegments]. Null if it isn't there.
 */
fun findSegmentsNear(
    pic: PicAt, durationSec: Double, hint: TimerHint.Segments, onProgress: (Int) -> Unit = {}, isCancelled: () -> Boolean = { false },
    log: SearchLog? = null
): FoundSegments? {
    fun frame(t: Double): GrayPic? {
        if (isCancelled()) throw ScanCancelled()
        return if (t > durationSec) null else pic.at(t)
    }
    val places = spreadPlaces(durationSec, HINT_SEGMENT_PLACES)
    for ((i, t) in places.withIndex()) {
        onProgress(min(99, 100 * (i + 1) / places.size))
        if (t + (SEGMENT_PICTURES - 1) * SEGMENT_STEP > durationSec) continue
        val first = frame(t) ?: continue
        if (first.w != hint.frameW || first.h != hint.frameH) return null
        var (grid, fits) = hint.grid.located(first, 10)
        if (fits < FITS) hint.grid.foundAgain(first).let { (g, f) -> if (f > fits) { grid = g; fits = f } }
        val depth = IntArray(1)
        fun logPlace() = log?.line("place", "stage" to "seghint", "n" to i + 1, "t" to t, "fits" to fits, "depth" to depth[0])
        if (fits < FITS) { logPlace(); continue }
        val kept = HashMap<Int, GrayPic>()
        val rose = rising(grid, t, first, kept, ::frame, depth)
        logPlace()
        val (pics, shown) = rose ?: continue
        val (better, fit) = grid.located(first, 4).first.refined(pics)
        log?.line("found", "stage" to "seghint", "n" to i + 1)
        return FoundSegments(better, t, shown, fit)
    }
    return null
}

/** Looks for a seven-segment timer. [onProgress] gets 0..100. Throws [ScanCancelled] when [isCancelled] says so. */
fun findSegments(
    pic: PicAt, durationSec: Double, onProgress: (Int) -> Unit = {}, isCancelled: () -> Boolean = { false }, log: SearchLog? = null
): SegmentResult {
    var places = 0
    var checked = 0
    var firstChecked = -1
    var rowsNanos = 0L
    var checkNanos = 0L
    fun frame(t: Double): GrayPic? {
        if (isCancelled()) throw ScanCancelled()
        return if (t > durationSec) null else pic.at(t)
    }

    val held = ArrayList<Pair<Sighting, SegmentGrid>>()
    val sharp = spreadPlaces(durationSec, SEGMENT_PLACES)
    val all = sharp.map { Pair(it, false) } + sharp.take(SEGMENT_PLACES_SOFT).map { Pair(it, true) }
    var sign = false
    for ((t, soft) in all) {
        if (!sign && places >= SEGMENT_SIGN_PLACES) {
            log?.line("event", "stage" to "segstop", "n" to places, "why" to if (firstChecked < 0) "no row worth checking" else "no sign of a timer")
            break
        }
        places++
        onProgress(min(99, 100 * places / all.size))
        if (t + (SEGMENT_PICTURES - 1) * SEGMENT_STEP > durationSec) continue
        val first = frame(t) ?: continue
        val rowsStart = System.nanoTime()
        val found = segmentRows(if (soft) softPic(first) else first)
        val rows = found.filter { it.score >= ROW_WORTH }
        val checkStart = System.nanoTime()
        rowsNanos += checkStart - rowsStart
        val kept = HashMap<Int, GrayPic>()
        var tried = 0
        val depth = IntArray(1)
        val heldBefore = held.size
        // (4.0-N) the place in the log: rows found, worth checking, the best one's likeness, grids checked, how far one rose with the clock
        fun logPlace() = log?.line(
            "place", "stage" to if (soft) "segsoft" else "seg", "n" to places, "t" to t, "rows" to found.size, "worth" to rows.size,
            "best" to (found.firstOrNull()?.score ?: 0.0), "tried" to tried, "depth" to depth[0], "held" to held.size - heldBefore,
            "rowsec" to (checkStart - rowsStart) / 1e9, "top" to logSegmentRows(rows)
        )
        for (row in rows) {
            if (tried >= ROWS_CHECKED) break
            val grid = SegmentGrid.through(row)?.widenedIn(first) ?: continue
            tried++
            checked++
            if (firstChecked < 0) firstChecked = places
            heldSegmentRow(grid, first)?.let { (row, here) -> held.add(Pair(Sighting(t, row), here)) }
            val (pics, shown) = rising(grid, t, first, kept, ::frame, depth) ?: continue
            val fitStart = System.nanoTime()
            checkNanos += fitStart - checkStart
            logPlace()
            log?.line("found", "stage" to if (soft) "segsoft" else "seg", "n" to places)
            val (better, fit) = grid.located(first, 4).first.refined(pics)
            return SegmentResult(FoundSegments(better, t, shown, fit), places, checked, rowsNanos / 1e9, checkNanos / 1e9, (System.nanoTime() - fitStart) / 1e9, firstChecked = firstChecked)
        }
        checkNanos += System.nanoTime() - checkStart
        if (depth[0] >= SIGN_PICTURES || held.size > heldBefore) sign = true
        logPlace()
    }
    return SegmentResult(null, places, checked, rowsNanos / 1e9, checkNanos / 1e9, 0.0, held, firstChecked)
}

private fun softPic(p: GrayPic): GrayPic {
    val a = softened(FloatArray(p.d.size) { (p.d[it].toInt() and 255).toFloat() }, p.w, p.h, SOFT)
    return GrayPic(p.w, p.h, ByteArray(a.size) { a[it].roundToInt().toByte() })
}
