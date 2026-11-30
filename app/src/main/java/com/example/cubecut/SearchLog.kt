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

// (4.0-N) The search log (owner, 2026-11-30): a third of a big batch was "timer not found", and those took most of its time. To choose
// when a search is no longer worth going on, we need, for every place the searches look at: how much work was done so far and what
// was seen there; and for a timer that was found, where. It only records: nothing here changes what the search does.
// One line per event, tab-separated "key=value" fields, so a script can read it (D:\CubeCutRef\tools\searchlog.py). The same
// format comes from the phone (debug builds: Save log, SearchLogFile) and from ReferenceVideoTest.logsTheSearchLikeTheApp.
//
// Lines (every one has work= seconds since the scan began and pics= pictures asked for so far):
//   end     the timer held up at the end, looked for first (EndDisplay.kt)
//   place   one place of one search: stage= hint (solid, where the last video's timer was), half / full (solid, the whole picture at
//           half or full size), seghint (seven segments where the last video's were), seg (seven segments), segsoft (the same in
//           softened pictures); n= the place's number in that search, t= its second in the video, and what was seen there
//   event   something else that took time (the timer by its final times, learning its digits)
//   found   the timer: which stage and place found it
// SearchLogFile adds a "video" line before and a "result" line after each video.

/**
 * Records one Find solves' searches. [pictures] gives the pictures asked for so far; [clock] the time in nanoseconds (the PC test leaves
 * out the time ffmpeg takes to make the pictures).
 */
class SearchLog(private val pictures: () -> Int = { 0 }, private val clock: () -> Long = System::nanoTime) {
    private val start = clock()
    private val out = StringBuilder()

    /** Seconds since this log began. */
    fun work(): Double = (clock() - start) / 1e9

    /** One line: [kind], then the work so far, then [fields]. */
    fun line(kind: String, vararg fields: Pair<String, Any?>) {
        out.append(kind).append("\twork=").append(logValue(work())).append("\tpics=").append(pictures())
        for ((k, v) in fields) out.append('\t').append(k).append('=').append(logValue(v))
        out.append('\n')
    }

    val text: String get() = out.toString()
}

/**
 * A value as the log writes it: decimals with a point whatever the phone's language (a comma would break the script), and no tab or
 * line break inside.
 */
fun logValue(v: Any?): String = when (v) {
    null -> ""
    is Double -> String.format(Locale.ROOT, "%.2f", v)
    is Float -> String.format(Locale.ROOT, "%.2f", v)
    else -> v.toString().replace('\t', ' ').replace('\n', ' ')
}

/** A line of [kind] with [fields], without the work and pictures: the "video" and "result" lines around a video's log. */
fun logLine(kind: String, fields: List<Pair<String, Any?>>): String =
    kind + fields.joinToString("") { "\t${it.first}=${logValue(it.second)}" } + "\n"

/** The biggest rows of solid digits, for the log: "text@left,top,height" for up to [most] of them. */
fun logRows(rows: List<TimeRow>, most: Int = 3): String =
    rows.sortedByDescending { it.height }.take(most).joinToString(";") { "${it.text}@${it.left},${it.top},${it.height.toInt()}" }

/** The best seven-segment rows, for the log: "text@right,top,height,score" (in the turned picture the row was found in). */
fun logSegmentRows(rows: List<SegmentRow>, most: Int = 3): String =
    rows.take(most).joinToString(";") { r ->
        "${r.text}@${(r.rights.lastOrNull() ?: 0.0).toInt()},${r.top.toInt()},${r.height.toInt()},${logValue(r.score)}"
    }
