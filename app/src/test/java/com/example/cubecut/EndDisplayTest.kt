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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * (4.0-L) A timer held up to the camera at the end of a drawn video: a still scene while you solve, most of it changing when the solve
 * ends, the phone picked up, then a Stackmat-like display close up (separate segments, its unlit segments faintly shown). The real
 * competition videos are in [ReferenceVideoTest.readsTimersShownAtTheEnd].
 */
class EndDisplayTest {

    private val w = 540
    private val h = 960
    private val fps = 30.0
    private val pictures = HashMap<String, GrayPic>()

    /** The segments of a digit 0..1 across and down, as boxes (left, top, right, bottom), with gaps between them as on a Stackmat. */
    private val boxes = mapOf(
        'a' to doubleArrayOf(0.14, 0.0, 0.86, 0.11), 'g' to doubleArrayOf(0.14, 0.445, 0.86, 0.555), 'd' to doubleArrayOf(0.14, 0.89, 0.86, 1.0),
        'f' to doubleArrayOf(0.0, 0.06, 0.16, 0.47), 'b' to doubleArrayOf(0.84, 0.06, 1.0, 0.47),
        'e' to doubleArrayOf(0.0, 0.53, 0.16, 0.94), 'c' to doubleArrayOf(0.84, 0.53, 1.0, 0.94)
    )

    /**
     * The display close up showing [shown] ("8.332", or "1: 3.821" with a blank tens): six places right-aligned, a colon after the first,
     * unlit segments [ghost] darker than the background (0 = not shown; lit ones are 150 darker), digits [pitchShare] of their height apart
     * and leaning by [lean], as on a Stackmat.
     */
    private fun display(shown: String, ghost: Int = 8, pitchShare: Double = 0.68, lean: Double = 0.1): GrayPic {
        val bg = 190
        val v = IntArray(w * h) { bg }
        val dh = 92.0
        val dw = 0.55 * dh
        val pitch = pitchShare * dh
        val top = h / 2 - dh / 2
        // (leaning: the top of a digit [lean] of its height to the right of its foot, as on a Stackmat)
        fun fill(l: Double, t: Double, r: Double, b: Double, value: Int) {
            for (y in t.roundToInt() until b.roundToInt()) {
                val shift = lean * (top + dh - y)
                for (x in (l + shift).roundToInt() until (r + shift).roundToInt()) v[y * w + x] = minOf(v[y * w + x], value)
            }
        }
        val minutes = shown.substringBefore(':', "").trim()
        val seconds = shown.substringAfter(':').trim().padStart(6, ' ')        // "  8.332", " 3.821"
        val places = (if (minutes.isEmpty()) " " else minutes) + seconds.replace(".", "")
        // six places from the right: 3 decimals, units, tens, minutes; a decimal gap and a colon
        var right = w - 60.0
        for ((i, c) in places.reversed().withIndex()) {
            if (i == 3) right -= 0.16 * dh
            if (i == 5) right -= 0.3 * dh
            val left = right - dw
            val lit = if (c.isDigit()) SEGMENT_DIGITS.first { it.first == c - '0' }.second else ""
            for ((s, box) in boxes) {
                val value = if (s in lit) 40 else if (ghost > 0) bg - ghost else continue
                fill(left + box[0] * dw, top + box[1] * dh, left + box[2] * dw, top + box[3] * dh, value)
            }
            if (i == 3) fill(right + 0.03 * dh, top + 0.9 * dh, right + 0.13 * dh, top + dh, 40)          // the decimal point
            if (i == 5) {
                val value = if (minutes.isEmpty()) bg - ghost else 40
                fill(right + 0.1 * dh, top + 0.25 * dh, right + 0.2 * dh, top + 0.35 * dh, value)
                fill(right + 0.1 * dh, top + 0.65 * dh, right + 0.2 * dh, top + 0.75 * dh, value)
            }
            right -= pitch
        }
        return GrayPic(w, h, ByteArray(w * h) { v[it].toByte() })
    }

    /** A patterned scene (a mat), [lighter] by some amount in most of it, with a bright square (the cube in your hands) at [cx], [cy]. */
    private fun scene(cx: Int, cy: Int, lighter: Int, noise: Random): GrayPic {
        val d = ByteArray(w * h)
        for (y in 0 until h) for (x in 0 until w) {
            var value = 70 + ((x / 24 + y / 24) % 3) * 30 + (if (y > h * 0.3) lighter else 0) + noise.nextInt(-3, 4)
            if (x in cx - 70 until cx + 70 && y in cy - 70 until cy + 70) value = 230
            d[y * w + x] = value.coerceIn(0, 255).toByte()
        }
        return GrayPic(w, h, d)
    }

    /**
     * A competition video of [duration] s: the solve ends at [stop] (the cube put down, most of the picture changes), the phone is picked
     * up at [stop] + 1.5 s, and [shown] is held up from [displayFrom] to the end. [shown] null: the camera never moves.
     */
    private fun video(
        shown: String?, stop: Double = 22.0, displayFrom: Double = 27.5, duration: Double = 30.0, held: GrayPic? = shown?.let { display(it) }
    ): (Double) -> GrayPic? = { t ->
        val frame = (t * fps).toLong()
        if (t >= duration) null else if (t >= displayFrom && held != null) held else pictures.getOrPut("$shown $stop $displayFrom $frame") {
            val noise = Random(frame)
            when {
                shown == null || t < stop -> scene(w / 2 + (40 * Math.sin(t * 3)).toInt(), h / 2 + (40 * Math.cos(t * 2)).toInt(), 0, noise)
                t < stop + 1.5 -> scene(w / 4, h - 150, 20, noise)
                else -> GrayPic(w, h, ByteArray(w * h) { (60 + noise.nextInt(0, 40)).toByte() })      // picked up: a blur
            }
        }
    }

    @Test
    fun readsTheTimeAndWhereTheSolveEnded() {
        val v = video("8.332")
        val end = findEndDisplay({ t -> v(t) }, 30.0)
        assertNotNull(end)
        end!!
        assertEquals("8.332", end.text)
        assertTrue("first read at ${end.shownSec}", end.shownSec in 27.4..27.7)
        assertEquals(22.0, end.solveEndSec!!, 0.25)
    }

    @Test
    fun readsMinutesBehindABlankTensDigit() {
        val v = video("1: 3.821", held = display("1: 3.821", pitchShare = 0.78, lean = 0.0))
        val notes = ArrayList<String>()
        val end = findEndDisplay({ t -> v(t) }, 30.0, notes = notes)
        assertEquals(notes.joinToString("; "), "1:03.821", end?.text)
    }

    @Test
    fun theUnlitSegmentsAreNoDigits() {
        // (a ghost 8 stands in the tens and the minutes; before the lit check, 30 darker was read "88.332")
        for (ghost in listOf(30, 45, 60)) {
            val v = video("8.332", held = display("8.332", ghost, 0.78, 0.0))
            val text = findEndDisplay({ t -> v(t) }, 30.0)?.text
            assertTrue("ghost $ghost: $text", text == null || text == "8.332")
        }
    }

    @Test
    fun neverAWrongTime() {
        // (displays this reader can't read give nothing; before the decimal point's gap was checked, 6.821 was read as 8.21)
        var right = 0
        for ((pitch, lean) in listOf(0.78 to 0.0, 0.68 to 0.1)) for (ghost in listOf(0, 15))
            for (shown in listOf("6.821", "1:13.821", "1: 3.821", "8.332", "20.459", "54.825", "19.107", "5.097", "49.684")) {
                val v = video(shown, held = display(shown, ghost, pitch, lean))
                val notes = ArrayList<String>()
                val text = findEndDisplay({ t -> v(t) }, 30.0, notes = notes)?.text ?: continue
                assertEquals("pitch $pitch, lean $lean, ghost $ghost: ${notes.joinToString("; ")}", parseTimeSeconds(shown.replace(": ", ":0")), parseTimeSeconds(text))
                right++
            }
        // (10 of 36 when it was made, 2026-11-29: drawn displays are harder than the real ones, 9 of 12)
        assertTrue("$right of 36 read", right >= 10)
    }

    @Test
    fun aCameraThatNeverMovesIsLeftAlone() {
        val v = video(null)
        val notes = ArrayList<String>()
        var asked = 0
        assertNull(findEndDisplay({ t -> asked++; v(t) }, 30.0, notes = notes))
        assertEquals(listOf("the camera didn't move at the end"), notes)
        assertTrue("$asked pictures", asked <= 20)
    }

    @Test
    fun aDisplayHeldUpForAMomentIsReadInTheFramesNextToIt() {
        // (shown for the last 0.15 s: one of the usual pictures reads it, the frames next to it agree)
        val v = video("5.097", displayFrom = 29.85)
        assertEquals("5.097", findEndDisplay({ t -> v(t) }, 30.0)?.text)
        // (shown for 0.03 s, after the last of the usual pictures: nothing)
        val w = video("5.097", displayFrom = 29.97)
        assertNull(findEndDisplay({ t -> w(t) }, 30.0))
    }

    @Test
    fun goesFirstOnlyInAVideoAboutOneSolveLong() {
        val end = EndDisplay("1:03.821", 85.3, 5, 30, 80.4)
        assertTrue(fitsOneSolve(end, 86.2))
        assertTrue(fitsOneSolve(end, 63.821 + 60.0))
        assertTrue(!fitsOneSolve(end, 63.821 + 60.5))
        assertTrue(!fitsOneSolve(EndDisplay("8.332", 20.0 * 60, 7, 24, null), 21.0 * 60))
    }

    @Test
    fun theVoteCountsShorterReadsOfTheSameTime() {
        assertEquals(Pair("1:03.821", 3), votedTime(mapOf("3.821" to 2, "1:03.821" to 1)))
        assertEquals(Pair("18.586", 7), votedTime(mapOf("8.586" to 4, "18.586" to 3, "18.566" to 2)))
        assertEquals("49.684", votedTime(mapOf("13.007" to 1, "49.684" to 8, "73.007" to 1))?.first)
        assertEquals(1, votedTime(mapOf("20.45" to 1, "20.455" to 1))?.second)
        assertNull(votedTime(emptyMap()))
    }

    /**
     * (4.0-N, owner 2026-12-02) A time other times come close to is taken anyway, the longest of them, and named as not sure. The reads
     * are the owner's not-found videos and the competition videos.
     */
    @Test
    fun anUnsureTimeIsTheLongestAndNamesTheOthers() {
        // 155054 (right: 47.520): most pictures read 41.520
        val a = pickEndTime(mapOf("41.520" to 10, "47.520" to 7, "41.526" to 1))!!
        assertEquals("47.520", a.text)
        assertEquals(7, a.agreeing)
        assertEquals(listOf("41.520"), a.others)
        // 150552 (right: 58.700): 60.700 can't be shown, so 58.70
        val b = pickEndTime(mapOf("60.700" to 1, "8.700" to 1, "00.700" to 2, "58.70" to 1))!!
        assertEquals("58.70", b.text)
        assertTrue(b.others.containsAll(listOf("8.700", "00.700")) && "60.700" !in b.others)
        // 143409 (right: 13.609)
        assertEquals("13.00", pickEndTime(mapOf("13.00" to 2, "3.003" to 1))?.text)
        // sure ones: nothing named
        assertEquals(emptyList<String>(), pickEndTime(mapOf("6.569" to 10, "6.565" to 4))?.others)
        assertEquals("18.586", pickEndTime(mapOf("8.586" to 4, "18.586" to 3, "18.566" to 2))?.text)
        assertEquals(emptyList<String>(), pickEndTime(mapOf("3.821" to 2, "1:03.821" to 1))?.others)
        // one picture is still not enough
        assertNull(pickEndTime(mapOf("5.097" to 1, "6.120" to 1)))
        // (4.0-N) a display reset before it was held up (150235): 0 is no solve
        assertNull(pickEndTime(mapOf("0.000" to 13, "7.000" to 1)))
        // (4.0-N) several other times, each read too seldom on its own, together make it unsure (143409, right 13.609)
        val c = pickEndTime(mapOf("13.00" to 2, "3.609" to 5, "13.605" to 1, "3.003" to 2, "7.003" to 1, "1.003" to 1))!!
        assertEquals("13.605", c.text)
        assertTrue(c.others.isNotEmpty())
    }

    /**
     * (4.0-N) Read on an arch (a Stackmat G4), three bends of each picture read more stray times: there a time with minutes, or the
     * longest, must be read in 2 pictures. The reads are the owner's G4 videos.
     */
    @Test
    fun onAnArchAStrayReadIsNotTaken() {
        // 134340 (right: 12.530): an unlit digit read as minutes, once
        val minutes = mapOf("6:12.530" to 1, "12.530" to 7, "2.530" to 3, "12.53" to 2)
        assertEquals("12.530", pickEndTime(minutes, strict = true)?.text)
        // 133720 (12.149, or 12.148: its last digit is unclear): 17.100 read once is not the longest taken; still to check
        val stray = mapOf("12.199" to 1, "12.149" to 2, "12.144" to 1, "17.100" to 1)
        assertEquals("17.100", pickEndTime(stray)?.text)
        val a = pickEndTime(stray, strict = true)!!
        assertEquals("12.149", a.text)
        assertTrue(a.others.isNotEmpty())
    }
}
