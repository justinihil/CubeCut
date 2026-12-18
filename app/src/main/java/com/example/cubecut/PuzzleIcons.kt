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

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

// ---------------------------------------------------------------------------------------
// Small flat puzzle logos, drawn by CubeCut (no image files): one face of each puzzle as separate "stickers" with gaps between
// them, in one colour. Used next to an event tag in the viewer, on the tag window's event buttons, and on Gallery cards.
// (4.1) An OH event shows the face lying on a hand, a BLD event the face with a sleep mask over it, MBLD two faces under one mask,
// FMC the face with a pencil, PLL attack the face with a sword across it (all drawn for CubeCut).
// The shapes are plain geometry in a 0..1 box (puzzleShapes, no Android needed), so a unit test can draw them to a picture.
// ---------------------------------------------------------------------------------------

/** One piece of a logo, in a 0..1 box (y down). */
sealed class LogoShape {
    /** A filled sticker. */
    class Poly(val points: List<Pair<Float, Float>>) : LogoShape()
    /** A filled dot. */
    class Dot(val x: Float, val y: Float, val r: Float) : LogoShape()
    /** An outlined circle ([width] is the line width). */
    class Ring(val x: Float, val y: Float, val r: Float, val width: Float) : LogoShape()
    /**
     * (4.1) A filled piece (a hand, a sleep mask) with a gap of [LOGO_COVER_GAP] cut around it in everything drawn before it. Covers
     * that come one after another are one piece: they don't cut gaps into each other.
     */
    class Cover(val points: List<Pair<Float, Float>>) : LogoShape()
    /** (4.1) A piece cut out of everything drawn before it, with no gap: where the face lies on a palm, a sleep mask's nose. */
    class Hole(val points: List<Pair<Float, Float>>) : LogoShape()
}

/**
 * (4.1) The gap cut around a [LogoShape.Cover], in the 0..1 box: a little wider than the gaps between stickers, so the hand or the
 * mask reads as its own piece rather than as one more sticker.
 */
const val LOGO_COVER_GAP = 0.045f

/** The margin inside the box around a face. */
private const val FACE_MARGIN = 0.06f

/** Half the gap between two stickers, in the 0..1 box. Sized for a logo of about 16 to 28 dp. */
private const val GAP = 0.028f

/** How much the drawn outline rounds each sticker's corners (it also grows the sticker by this much, so it is taken off the gap). */
const val LOGO_ROUNDING = 0.012f

/**
 * A sticker: the convex polygon [points] moved inward by [d] on every side (each edge slides in, the corners follow), so every gap
 * has the same width whatever the sticker's shape. A sharp corner moves further in, which is how real puzzles look at their centre.
 */
private fun shrink(points: List<Pair<Float, Float>>, d: Float = GAP): LogoShape.Poly {
    val n = points.size
    var area = 0f
    for (i in 0 until n) {
        val (x1, y1) = points[i]
        val (x2, y2) = points[(i + 1) % n]
        area += x1 * y2 - x2 * y1
    }
    val sign = if (area > 0) 1f else -1f          // which side is "inside" depends on the order of the points
    val dd = d + LOGO_ROUNDING
    // each edge moved inward: a point on it and its direction
    val moved = (0 until n).map { i ->
        val (x1, y1) = points[i]
        val (x2, y2) = points[(i + 1) % n]
        val dx = x2 - x1
        val dy = y2 - y1
        val len = Math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
        val nx = -dy / len * sign
        val ny = dx / len * sign
        floatArrayOf(x1 + nx * dd, y1 + ny * dd, dx, dy)
    }
    val out = (0 until n).map { i ->
        val a = moved[(i + n - 1) % n]
        val b = moved[i]
        val den = a[2] * b[3] - a[3] * b[2]
        if (abs(den) < 1e-9f) Pair(b[0], b[1]) else {
            val t = ((b[0] - a[0]) * b[3] - (b[1] - a[1]) * b[2]) / den
            Pair(a[0] + a[2] * t, a[1] + a[3] * t)
        }
    }
    return LogoShape.Poly(out)
}

private fun lerp(a: Pair<Float, Float>, b: Pair<Float, Float>, t: Float) = Pair(a.first + (b.first - a.first) * t, a.second + (b.second - a.second) * t)

/** A point on a circle around the middle; angle 0 = up, clockwise, in degrees. */
private fun polar(r: Float, deg: Double): Pair<Float, Float> {
    val a = deg * PI / 180.0
    return Pair(0.5f + r * sin(a).toFloat(), 0.5f - r * cos(a).toFloat())
}

/** A triangle cut into n² small triangles (rows of 1, 3, 5...), each as its own sticker. */
private fun splitTriangle(a: Pair<Float, Float>, b: Pair<Float, Float>, c: Pair<Float, Float>, n: Int, gap: Float = GAP * 0.8f): List<LogoShape> {
    // point (i, j): i steps from a toward b, j steps from a toward c
    fun p(i: Int, j: Int): Pair<Float, Float> {
        val u = i.toFloat() / n
        val v = j.toFloat() / n
        return Pair(a.first + (b.first - a.first) * u + (c.first - a.first) * v, a.second + (b.second - a.second) * u + (c.second - a.second) * v)
    }
    val out = ArrayList<LogoShape>()
    for (i in 0 until n) for (j in 0 until n - i) {
        out.add(shrink(listOf(p(i, j), p(i + 1, j), p(i, j + 1)), gap))
        if (i + j < n - 1) out.add(shrink(listOf(p(i + 1, j), p(i + 1, j + 1), p(i, j + 1)), gap))
    }
    return out
}

/** (4.1) An event done with one hand ("3x3 OH", a typed "2x2 OH" or "3x3 one-handed"): its logo holds the face in a hand. */
private val ONE_HANDED = Regex("\\bOH\\b|(?i:\\bone[- ]handed\\b)")

/** (4.1) An event done blindfolded ("3x3 BLD", "4x4 BLD", a typed "6x6 BLD"): its logo has a sleep mask over the face. */
private val BLINDFOLDED = Regex("\\b(M?BLD|blindfolded)\\b", RegexOption.IGNORE_CASE)

/** (4.1) Several cubes blindfolded ("3x3 MBLD", a typed "Multi-BLD" or "multi blind"): two faces under the mask. */
private val MULTI_BLIND = Regex("\\bMBLD\\b|\\bmulti[- ]?(BLD|blind)", RegexOption.IGNORE_CASE)

/** (4.1) Fewest moves ("3x3 FMC", a typed "fewest moves"), solved on paper: the face with a pencil. */
private val FEWEST_MOVES = Regex("\\b(FMC|fewest moves)\\b", RegexOption.IGNORE_CASE)

/**
 * The logo of [event]: the face of the puzzle it is on (logoPuzzle: "3x3 OH" gives the 3x3's; Relay and a typed name on no known
 * puzzle get a plain cube). (4.1) A one-handed event lays that face on a hand, a blindfolded one puts a sleep mask over it (multi-blind:
 * over two), FMC adds a pencil and PLL attack a sword across it. Multi-blind and FMC are 3x3 events: a typed name on no puzzle gets 3x3s.
 */
fun puzzleShapes(event: String): List<LogoShape> {
    val puzzle = logoPuzzle(event)
    return when {
        MULTI_BLIND.containsMatchIn(event) -> multiBlindfolded(puzzle.ifEmpty { "3x3" })
        BLINDFOLDED.containsMatchIn(event) -> blindfolded(puzzle)
        ONE_HANDED.containsMatchIn(event) -> heldInHand(faceShapes(puzzle))
        FEWEST_MOVES.containsMatchIn(event) -> withPencil(faceShapes(puzzle.ifEmpty { "3x3" }))
        event.equals("PLL attack", ignoreCase = true) -> withSword(faceShapes(puzzle))
        else -> faceShapes(puzzle)
    }
}

/** [shapes] (in the whole 0..1 box) made [size] big, with their top left corner at ([x0], [y0]). */
private fun placed(shapes: List<LogoShape>, x0: Float, y0: Float, size: Float): List<LogoShape> {
    fun pt(p: Pair<Float, Float>) = Pair(x0 + p.first * size, y0 + p.second * size)
    return shapes.map { s ->
        when (s) {
            is LogoShape.Poly -> LogoShape.Poly(s.points.map(::pt))
            is LogoShape.Dot -> LogoShape.Dot(x0 + s.x * size, y0 + s.y * size, s.r * size)
            is LogoShape.Ring -> LogoShape.Ring(x0 + s.x * size, y0 + s.y * size, s.r * size, s.width * size)
            is LogoShape.Cover -> LogoShape.Cover(s.points.map(::pt))
            is LogoShape.Hole -> LogoShape.Hole(s.points.map(::pt))
        }
    }
}

/** A stadium from ([ax], [ay]) to ([bx], [by]), [width] wide: a finger, a thumb. */
private fun stadium(ax: Float, ay: Float, bx: Float, by: Float, width: Float, steps: Int = 8): List<Pair<Float, Float>> {
    val len = Math.hypot((bx - ax).toDouble(), (by - ay).toDouble()).toFloat()
    val ux = (bx - ax) / len
    val uy = (by - ay) / len
    val r = width / 2f
    val out = ArrayList<Pair<Float, Float>>()
    for (end in 0..1) {
        val (cx, cy, sign) = if (end == 0) Triple(bx, by, 1f) else Triple(ax, ay, -1f)
        for (k in 0..steps) {
            val a = PI * k / steps
            val c = cos(a).toFloat()
            val sn = sin(a).toFloat()
            // half a circle around this end, from one side of the stadium to the other
            out.add(Pair(cx + sign * (-uy * c + ux * sn) * r, cy + sign * (ux * c + uy * sn) * r))
        }
    }
    return out
}

/** A rectangle with round corners of radius [r]. */
private fun roundRect(x0: Float, y0: Float, x1: Float, y1: Float, r: Float, steps: Int = 5): List<Pair<Float, Float>> {
    val out = ArrayList<Pair<Float, Float>>()
    for ((cx, cy, start) in listOf(Triple(x1 - r, y0 + r, -90.0), Triple(x1 - r, y1 - r, 0.0), Triple(x0 + r, y1 - r, 90.0), Triple(x0 + r, y0 + r, 180.0))) {
        for (k in 0..steps) {
            val a = (start + 90.0 * k / steps) * PI / 180.0
            out.add(Pair(cx + r * cos(a).toFloat(), cy + r * sin(a).toFloat()))
        }
    }
    return out
}

/** How far [shapes] reach, as drawn (a sticker's outline rounds it [LOGO_ROUNDING] bigger): left, top, right, bottom. */
private fun extent(shapes: List<LogoShape>): FloatArray {
    val e = floatArrayOf(1f, 1f, 0f, 0f)
    fun take(x0: Float, y0: Float, x1: Float, y1: Float) {
        e[0] = minOf(e[0], x0); e[1] = minOf(e[1], y0); e[2] = maxOf(e[2], x1); e[3] = maxOf(e[3], y1)
    }
    fun take(points: List<Pair<Float, Float>>, grow: Float) =
        take(points.minOf { it.first } - grow, points.minOf { it.second } - grow, points.maxOf { it.first } + grow, points.maxOf { it.second } + grow)
    for (s in shapes) when (s) {
        is LogoShape.Poly -> take(s.points, LOGO_ROUNDING)
        is LogoShape.Dot -> take(s.x - s.r, s.y - s.r, s.x + s.r, s.y + s.r)
        is LogoShape.Ring -> (s.r + s.width / 2).let { r -> take(s.x - r, s.y - r, s.x + r, s.y + r) }
        is LogoShape.Cover -> take(s.points, 0f)
        is LogoShape.Hole -> take(s.points, 0f)
    }
    return e
}

/**
 * (4.1, owner 2026-12-18: drawing "R6", simple and round, no fingers drawn) A hand seen from the side, palm up, with the face lying on
 * it: the forearm comes in from the lower left, the fingers held together reach right in one rounded piece, and the thumb rises beside
 * the face, joined to the hand. The face is made smaller, and the thumb is cut back where it would touch it.
 */
private fun heldInHand(face: List<LogoShape>): List<LogoShape> {
    val top = 0.655f                                             // the palm's flat top, where the face lies
    val tip = 0.86f                                              // where the fingertips' round end starts
    val thick = 0.20f                                            // the hand's thickness (0.23 looked heavy, owner 2026-12-18)
    val hand = ArrayList<Pair<Float, Float>>()
    hand.add(0f to 0.86f)                                        // the forearm's upper edge, from the box's left side
    hand.add(0.17f to 0.725f)
    for (k in 0..6) {                                            // up round the heel of the hand
        val a = (225.0 + 45.0 * k / 6) * PI / 180.0
        hand.add(0.255f + 0.06f * cos(a).toFloat() to top + 0.06f + 0.06f * sin(a).toFloat())
    }
    for (k in 0..12) {                                           // along the top, then round the fingertips
        val a = -PI / 2 + PI * k / 12
        hand.add(tip + thick / 2 * cos(a).toFloat() to top + thick / 2 * (1 + sin(a).toFloat()))
    }
    hand.add(0.30f to top + thick + 0.005f)                      // the underside
    hand.add(0.16f to 0.92f)                                     // the forearm's lower edge, out through the bottom of the box
    hand.add(0.048f to 1f)
    hand.add(0f to 1f)
    val out = ArrayList<LogoShape>()
    out.add(LogoShape.Cover(hand))
    out.add(LogoShape.Cover(stadium(0.245f, 0.675f, 0.335f, 0.54f, 0.115f)))   // the thumb: right after the hand, so one piece with it
    val onPalm = placed(face, 0.39f, 0.12f, 0.50f)
    val (l, t, r, b) = extent(onPalm)
    val g = LOGO_COVER_GAP
    out.add(LogoShape.Hole(roundRect(l - g, t - g, r + g, b + g, g)))
    out.addAll(onPalm)
    return out
}

/**
 * (4.1, owner 2026-12-18: "a sword over the cube", the one across) The face made smaller, with a sword from the lower left to the upper
 * right across it: the blade narrowing to a point, the guard, the grip and a round pommel, one piece with a gap around it.
 */
private fun withSword(face: List<LogoShape>): List<LogoShape> {
    val out = ArrayList(placed(face, 0.14f, 0.14f, 0.72f))
    val bx = 0.24f                                               // where the blade meets the guard
    val by = 0.76f
    val tx = 0.95f                                               // the point
    val ty = 0.05f
    val len = Math.hypot((tx - bx).toDouble(), (ty - by).toDouble()).toFloat()
    val ux = (tx - bx) / len                                     // along the blade, towards the point
    val uy = (ty - by) / len
    val px = -uy * 0.0425f                                       // across the blade, half its width
    val py = ux * 0.0425f
    val mx = bx + (tx - bx) * 0.8f                               // the blade narrows to its point over the last fifth
    val my = by + (ty - by) * 0.8f
    out.add(LogoShape.Cover(listOf(bx + px to by + py, mx + px to my + py, tx to ty, mx - px to my - py, bx - px to by - py)))
    val guard = 0.135f                                           // half the guard's length
    out.add(LogoShape.Cover(stadium(bx - uy * guard, by + ux * guard, bx + uy * guard, by - ux * guard, 0.075f)))
    val gx = bx - ux * 0.13f                                     // the grip's end
    val gy = by - uy * 0.13f
    out.add(LogoShape.Cover(stadium(bx, by, gx, gy, 0.07f)))
    val cx = gx - ux * 0.03f                                     // the pommel
    val cy = gy - uy * 0.03f
    out.add(LogoShape.Cover((0 until 24).map { k -> (2 * PI * k / 24).let { a -> cx + 0.05f * cos(a).toFloat() to cy + 0.05f * sin(a).toFloat() } }))
    return out
}

/**
 * (4.1, owner 2026-12-18: drawing "F3", FMC unlike the plain 3x3) The face up in the top left corner, with a pencil writing across its
 * lower right corner: the sharpened point, the body and a round eraser, one piece with a gap around it and thin cuts between them.
 */
private fun withPencil(face: List<LogoShape>): List<LogoShape> {
    val out = ArrayList(placed(face, 0.02f, 0.02f, 0.74f))
    val tx = 0.50f                                               // the point
    val ty = 0.97f
    val ex = 0.96f                                               // the eraser's end
    val ey = 0.28f
    val len = Math.hypot((ex - tx).toDouble(), (ey - ty).toDouble()).toFloat()
    val ux = (ex - tx) / len                                     // along the pencil, towards the eraser
    val uy = (ey - ty) / len
    val half = 0.065f                                            // half the pencil's width
    val px = -uy * half                                          // across the pencil
    val py = ux * half
    fun at(d: Float) = Pair(tx + ux * d, ty + uy * d)
    val point = 0.17f                                            // the sharpened point's length
    val eraser = len - 0.09f                                     // where the eraser starts
    val (ax, ay) = at(point)
    val (bx, by) = at(eraser)
    out.add(LogoShape.Cover(listOf(ax + px to ay + py, bx + px to by + py, bx - px to by - py, ax - px to ay - py)))
    out.add(LogoShape.Cover(listOf(tx to ty, ax + px to ay + py, ax - px to ay - py)))
    out.add(LogoShape.Cover(stadium(bx, by, ex - ux * half, ey - uy * half, 2 * half)))
    for (d in listOf(point, eraser)) {                           // the cuts, a little wider than the pencil (the gap round it is empty)
        val (x0, y0) = at(d - 0.014f)
        val (x1, y1) = at(d + 0.014f)
        val qx = px * 1.3f
        val qy = py * 1.3f
        out.add(LogoShape.Hole(listOf(x0 + qx to y0 + qy, x1 + qx to y1 + qy, x1 - qx to y1 - qy, x0 - qx to y0 - qy)))
    }
    return out
}

/**
 * (4.1, owner 2026-12-18: like a sleep mask, in one piece, a sharp V for the nose, no eyes) The face with a sleep mask across its middle
 * and a thin strap out to both sides. On an NxN face the rows whose middle is under the mask are left out (the middle one on a 3x3, the
 * middle two on a 4x4, three on a 5x5); the gap around the mask bites a little into the rows above and below. On any other face the
 * mask lies across the middle.
 */
private fun blindfolded(puzzle: String): List<LogoShape> {
    val x0 = 0.14f
    val y0 = 0.14f
    val size = 0.72f
    val n = Regex("^([2-7])x\\1$").find(puzzle)?.groupValues?.get(1)?.toInt()
    val mask = when {
        n == null || n <= 3 -> SleepMask(0.74f, 0.30f)
        n == 4 -> SleepMask(0.76f, 0.34f)
        else -> SleepMask(0.76f, 0.36f)                          // taller, to cover three rows of a 5x5
    }
    val face = placed(faceShapes(puzzle), x0, y0, size)
    val out = ArrayList<LogoShape>()
    if (n != null) {
        val cell = (1f - 2 * FACE_MARGIN) / n
        val half = (mask.bottom - mask.top) / 2f
        // faceShapes gives an NxN face row by row; the rows are placed evenly around the middle of the box, as is the mask
        face.forEachIndexed { i, shape ->
            val middle = y0 + (FACE_MARGIN + (i / n + 0.5f) * cell) * size
            if (abs(middle - 0.5f) >= half) out.add(shape)
        }
    } else {
        out.addAll(face)
    }
    out.addAll(mask.shapes())
    return out
}

/**
 * (4.1, owner 2026-12-18: drawing "J", MBLD unlike 3x3 BLD: two cubes, the mask across the middle of both, the same mask, not
 * stretched) Two faces, one behind and up to the right of the other, with 3x3 BLD's sleep mask across the middle of the box. It hides
 * the back face's lowest row and the front face's top one: an NxN face loses the rows whose middle is under it.
 */
private fun multiBlindfolded(puzzle: String): List<LogoShape> {
    val mask = SleepMask(0.74f, 0.30f)
    val n = Regex("^([2-7])x\\1$").find(puzzle)?.groupValues?.get(1)?.toInt()
    val size = 0.58f
    fun face(x0: Float, y0: Float): List<LogoShape> {
        val shapes = placed(faceShapes(puzzle), x0, y0, size)
        if (n == null) return shapes
        val cell = (1f - 2 * FACE_MARGIN) / n
        // faceShapes gives an NxN face row by row
        return shapes.filterIndexed { i, _ ->
            val middle = y0 + (FACE_MARGIN + (i / n + 0.5f) * cell) * size
            middle <= mask.top || middle >= mask.bottom
        }
    }
    val out = ArrayList(face(0.38f, 0f))
    val front = face(0.04f, 0.42f)
    // the front face cuts a gap in the back one where they overlap (on an NxN face the mask covers that already); kept in the box,
    // which a 4x4's thinner gaps would leave at the bottom
    val (l, t, r, b) = extent(front)
    val g = LOGO_COVER_GAP
    out.add(LogoShape.Hole(roundRect(maxOf(0f, l - g), maxOf(0f, t - g), minOf(1f, r + g), minOf(1f, b + g), g)))
    out.addAll(front)
    out.addAll(mask.shapes())
    return out
}

/** (4.1) How far up the mask its nose V reaches, against the mask's height in the middle: higher, it splits the mask in two. */
private const val MASK_NOSE_DEPTH = 0.36f

/** (4.1) Half the nose V's width where it meets the mask's lower edge, in the 0..1 box. */
private const val MASK_NOSE_HALF_WIDTH = 0.085f

/**
 * (4.1) A sleep mask [w] wide and about [h] tall, in the middle of the box: round ends where the strap meets it, a gentle arch along the
 * top and one deeper curve along the bottom (two, and it reads as a bra), and a sharp V cut up into the bottom for the nose.
 */
private class SleepMask(w: Float, h: Float) {
    /** Where the strap meets the ends: a little above the middle, as the bottom curve is deeper than the top one. */
    val strapY = 0.5f - h * 0.08f
    val outline: List<Pair<Float, Float>>
    val top: Float
    val bottom: Float
    val nose: List<Pair<Float, Float>>

    init {
        val x0 = 0.5f - w / 2f
        val r = h * 0.23f                                         // the round ends' radius
        val run = w - 2 * r
        val pts = ArrayList<Pair<Float, Float>>()
        fun curve(i: Int) = sin(PI * i / 40).toFloat()
        for (i in 0..40) pts.add(x0 + r + run * i / 40f to strapY - r - 0.18f * h * curve(i))           // the top, left to right
        for (k in 1..11) (-PI / 2 + PI * k / 12).let { a -> pts.add(x0 + w - r + r * cos(a).toFloat() to strapY + r * sin(a).toFloat()) }
        for (i in 0..40) pts.add(x0 + w - r - run * i / 40f to strapY + r + 0.38f * h * curve(i))       // the bottom, right to left
        for (k in 1..11) (PI / 2 + PI * k / 12).let { a -> pts.add(x0 + r + r * cos(a).toFloat() to strapY + r * sin(a).toFloat()) }
        outline = pts
        top = pts.minOf { it.second }
        bottom = pts.maxOf { it.second }
        // the V: its point up in the mask, its sides reaching on into the gap below it (which is empty), so no edge of the mask is left
        val tip = bottom - MASK_NOSE_DEPTH * (bottom - top)
        val slope = MASK_NOSE_HALF_WIDTH / (bottom + 0.01f - tip)
        val end = bottom + LOGO_COVER_GAP * 0.6f
        nose = listOf(0.5f to tip, 0.5f + slope * (end - tip) to end, 0.5f - slope * (end - tip) to end)
    }

    /** The strap right across the box and the mask over it (one piece), then the nose cut out of the mask. */
    fun shapes(): List<LogoShape> {
        val strap = 0.022f                                        // half the strap's width
        return listOf(
            LogoShape.Cover(listOf(0f to strapY - strap, 1f to strapY - strap, 1f to strapY + strap, 0f to strapY + strap)),
            LogoShape.Cover(outline),
            LogoShape.Hole(nose)
        )
    }
}

/** The flat face of [puzzle] (a name from LOGO_PUZZLES, or "" for a plain cube), filling the 0..1 box. */
private fun faceShapes(puzzle: String): List<LogoShape> {
    val m = FACE_MARGIN
    val nxn = Regex("^([2-7])x\\1$").find(puzzle)?.groupValues?.get(1)?.toInt()
    if (nxn != null) {
        val cell = (1f - 2 * m) / nxn
        val out = ArrayList<LogoShape>()
        for (r in 0 until nxn) for (c in 0 until nxn) {
            val x = m + c * cell
            val y = m + r * cell
            out.add(shrink(listOf(Pair(x, y), Pair(x + cell, y), Pair(x + cell, y + cell), Pair(x, y + cell)), minOf(GAP, cell * 0.10f)))
        }
        return out
    }
    return when (puzzle) {
        "Megaminx" -> {
            // a pentagon face: the cuts run parallel to each outer edge, which leaves a centre, five edges and five corners
            val o = (0 until 5).map { polar(0.48f, it * 72.0 + 0.0).let { p -> Pair(p.first, p.second + 0.03f) } }
            val k = 0.50f                                              // the centre's size against the whole face
            val c = Pair(0.5f, 0.53f)
            val ko = o.map { lerp(c, it, k) }                          // the centre's corners (line i runs through ko[i] and ko[i+1])
            fun line(i: Int) = Pair(ko[(i + 5) % 5], ko[(i + 6) % 5])
            fun edge(i: Int) = Pair(o[(i + 5) % 5], o[(i + 6) % 5])
            fun meet(l1: Pair<Pair<Float, Float>, Pair<Float, Float>>, l2: Pair<Pair<Float, Float>, Pair<Float, Float>>): Pair<Float, Float> {
                val (p1, p2) = l1
                val (p3, p4) = l2
                val d = (p1.first - p2.first) * (p3.second - p4.second) - (p1.second - p2.second) * (p3.first - p4.first)
                val a = p1.first * p2.second - p1.second * p2.first
                val b = p3.first * p4.second - p3.second * p4.first
                return Pair(
                    (a * (p3.first - p4.first) - (p1.first - p2.first) * b) / d,
                    (a * (p3.second - p4.second) - (p1.second - p2.second) * b) / d
                )
            }
            val out = ArrayList<LogoShape>()
            out.add(shrink(ko))
            for (i in 0 until 5) {
                val j = (i + 1) % 5
                // the corner at o[j], between edge i and edge j
                out.add(shrink(listOf(o[j], meet(line(i + 1), edge(i)), ko[j], meet(line(i), edge(i + 1)))))
                // the edge piece along edge i
                out.add(shrink(listOf(meet(line(i - 1), edge(i)), meet(line(i + 1), edge(i)), ko[j], ko[i])))
            }
            out
        }
        "Pyraminx" -> splitTriangle(Pair(0.5f, 0.08f), Pair(0.04f, 0.88f), Pair(0.96f, 0.88f), 3)
        "Skewb" -> {
            // a square face: a diamond in the middle, a triangle in each corner
            val a = m
            val b = 1f - m
            val mid = listOf(Pair(0.5f, a), Pair(b, 0.5f), Pair(0.5f, b), Pair(a, 0.5f))
            listOf(
                shrink(mid),
                shrink(listOf(Pair(a, a), Pair(0.5f, a), Pair(a, 0.5f))),
                shrink(listOf(Pair(b, a), Pair(b, 0.5f), Pair(0.5f, a))),
                shrink(listOf(Pair(b, b), Pair(0.5f, b), Pair(b, 0.5f))),
                shrink(listOf(Pair(a, b), Pair(a, 0.5f), Pair(0.5f, b)))
            )
        }
        "Square-1" -> {
            // the top layer from above: four kite corners (60°) and four wedge edges (30°) around the centre
            val h = 0.5f - m
            fun edgeAt(deg: Double): Pair<Float, Float> {
                val a = deg * PI / 180.0
                val dx = sin(a).toFloat()
                val dy = -cos(a).toFloat()
                val k = h / max(abs(dx), abs(dy))
                return Pair(0.5f + dx * k, 0.5f + dy * k)
            }
            val c = Pair(0.5f, 0.5f)
            val out = ArrayList<LogoShape>()
            for (q in 0 until 4) {
                val base = q * 90.0
                out.add(shrink(listOf(c, edgeAt(base + 15.0), edgeAt(base + 45.0), edgeAt(base + 75.0))))   // corner
                out.add(shrink(listOf(c, edgeAt(base + 75.0), edgeAt(base + 105.0))))                       // edge
            }
            out
        }
        "Clock" -> {
            // a round face with nine dials (the middle one a little bigger)
            val out = ArrayList<LogoShape>()
            out.add(LogoShape.Ring(0.5f, 0.5f, 0.44f, 0.07f))
            for (r in -1..1) for (c in -1..1) out.add(LogoShape.Dot(0.5f + c * 0.22f, 0.5f + r * 0.22f, if (r == 0 && c == 0) 0.085f else 0.065f))
            out
        }
        "FTO" -> {
            // (4.1, owner 2026-12-18: "look at the WCA version") the octahedron seen from one corner, the way the WCA site draws it: a
            // square cut by a wide X into four faces of nine triangles. The X is wider than the gaps in a face, so the faces show when small
            val e = 0.04f                                              // the square's margin
            val half = 0.0375f                                         // half the X's width (and the gap round the outside)
            val d = 0.016f                                             // half the gap between triangles in a face: nine fill a small space
            val c = Pair(0.5f, 0.5f)
            val corners = listOf(Pair(e, e), Pair(1f - e, e), Pair(1f - e, 1f - e), Pair(e, 1f - e))
            (0 until 4).flatMap { i ->
                // the face moved in by what the triangles' own gap leaves of the X (shrink adds LOGO_ROUNDING itself), then cut in nine
                val f = shrink(listOf(c, corners[i], corners[(i + 1) % 4]), half - d - LOGO_ROUNDING).points
                splitTriangle(f[0], f[1], f[2], 3, d)
            }
        }
        else -> {
            // a plain cube: top, left and right faces of a cube seen from a corner
            val c = Pair(0.5f, 0.5f)
            val pts = (0 until 6).map { polar(0.47f, it * 60.0) }       // 0 top, 1 upper right, 2 lower right, 3 bottom, 4 lower left, 5 upper left
            listOf(
                shrink(listOf(pts[0], pts[1], c, pts[5])),
                shrink(listOf(pts[1], pts[2], pts[3], c)),
                shrink(listOf(pts[5], c, pts[3], pts[4]))
            )
        }
    }
}

/** The logo of the event [puzzle] in [color], [size] square. Nothing is drawn for "" (not tagged). */
@Composable
fun PuzzleIcon(puzzle: String, color: Color, size: Dp, modifier: Modifier = Modifier) {
    if (puzzle.isEmpty()) return
    val shapes = puzzleShapes(puzzle)
    // (4.1) a hand or a mask cuts a gap out of what is behind it: that needs a layer of its own, or the gap would cut through the screen
    val layered = shapes.any { it is LogoShape.Cover || it is LogoShape.Hole }
    val layer = if (layered) Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen } else Modifier
    Canvas(modifier.size(size).then(layer)) {
        val s = this.size.minDimension
        val round = Stroke(width = s * LOGO_ROUNDING * 2, join = StrokeJoin.Round)    // rounds the stickers' corners a little
        val gap = Stroke(width = s * LOGO_COVER_GAP * 2, join = StrokeJoin.Round)
        fun pathOf(points: List<Pair<Float, Float>>) = Path().apply {
            points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * s, y * s) else lineTo(x * s, y * s) }
            close()
        }
        var i = 0
        while (i < shapes.size) {
            when (val shape = shapes[i]) {
                is LogoShape.Poly -> {
                    val path = pathOf(shape.points)
                    drawPath(path, color, style = Fill)
                    drawPath(path, color, style = round)
                }
                is LogoShape.Dot -> drawCircle(color, shape.r * s, Offset(shape.x * s, shape.y * s))
                is LogoShape.Ring -> drawCircle(color, shape.r * s, Offset(shape.x * s, shape.y * s), style = Stroke(width = shape.width * s))
                is LogoShape.Hole -> drawPath(pathOf(shape.points), Color.Black, style = Fill, blendMode = BlendMode.Clear)
                is LogoShape.Cover -> {
                    // covers one after another are one piece (a hand's fingers and palm): all their gaps are cut first, then all are drawn.
                    // Not rounded: the gap seen is LOGO_COVER_GAP, as designed
                    var end = i
                    while (end < shapes.size && shapes[end] is LogoShape.Cover) end++
                    val paths = shapes.subList(i, end).map { pathOf((it as LogoShape.Cover).points) }
                    for (path in paths) {
                        drawPath(path, Color.Black, style = Fill, blendMode = BlendMode.Clear)
                        drawPath(path, Color.Black, style = gap, blendMode = BlendMode.Clear)
                    }
                    for (path in paths) drawPath(path, color, style = Fill)
                    i = end - 1
                }
            }
            i++
        }
    }
}

/** The logo in white on a dark round patch, for the corner of a picture (Gallery cards). Nothing for "" (not tagged). */
@Composable
fun PuzzleBadge(puzzle: String, size: Dp, modifier: Modifier = Modifier) {
    if (puzzle.isEmpty()) return
    Box(modifier.size(size).background(Color(0xAA000000), CircleShape), contentAlignment = Alignment.Center) {
        PuzzleIcon(puzzle, Color.White, size * 0.62f)
    }
}
