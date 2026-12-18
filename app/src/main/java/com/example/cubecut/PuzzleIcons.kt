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
// (4.1) An OH event shows the face held in a hand, a BLD event the face with a blindfold over it (drawn for CubeCut).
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
    /** (4.1) A filled piece over the face (a hand, a blindfold): drawn last, with a gap of [LOGO_COVER_GAP] cut around it. */
    class Cover(val points: List<Pair<Float, Float>>) : LogoShape()
}

/**
 * (4.1) The gap cut around a [LogoShape.Cover], in the 0..1 box: a little wider than the gaps between stickers, so the hand or the
 * blindfold reads as lying on the face rather than as one more sticker.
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

/** (4.1) An event done blindfolded ("3x3 BLD", a typed "4x4 BLD", "3x3 MBLD", "Multi-BLD"): its logo has a blindfold over the face. */
private val BLINDFOLDED = Regex("\\b(M?BLD|blindfolded)\\b", RegexOption.IGNORE_CASE)

/**
 * The logo of [event]: the face of the puzzle it is on (logoPuzzle: "3x3 OH" gives the 3x3's; Relay and a typed name on no known
 * puzzle get a plain cube). (4.1) A one-handed event holds that face in a hand, a blindfolded one puts a blindfold over it.
 */
fun puzzleShapes(event: String): List<LogoShape> {
    val puzzle = logoPuzzle(event)
    return when {
        BLINDFOLDED.containsMatchIn(event) -> blindfolded(puzzle)
        ONE_HANDED.containsMatchIn(event) -> heldInHand(faceShapes(puzzle))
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

/**
 * (4.1) The face held from below: four fingers over its lower part (the middle one highest), the palm under it and the thumb coming
 * in from the lower left. The face is made smaller and sits up and to the left, so its top rows stay whole.
 */
private fun heldInHand(face: List<LogoShape>): List<LogoShape> {
    val out = ArrayList(placed(face, 0.10f, 0.02f, 0.74f))
    val fw = 0.115f                                                  // a finger's width
    val xs = listOf(0.37f, 0.515f, 0.66f, 0.805f)                    // their left sides, index finger first
    val tips = listOf(0.52f, 0.47f, 0.50f, 0.58f)                    // how high each one reaches
    for (i in xs.indices) out.add(LogoShape.Cover(stadium(xs[i] + fw / 2, tips[i] + fw / 2, xs[i] + fw / 2, 0.86f, fw)))
    out.add(LogoShape.Cover(roundRect(0.33f, 0.74f, 0.98f, 0.99f, 0.10f)))           // the palm
    out.add(LogoShape.Cover(stadium(0.40f, 0.89f, 0.11f, 0.56f, 0.14f)))             // the thumb
    return out
}

/**
 * (4.1) The face with a blindfold across it, its two ends hanging down at the right. On an NxN face the blindfold covers one whole
 * row (the middle one, or the one above the middle), so no row is cut in half; on any other face it lies across the middle.
 */
private fun blindfolded(puzzle: String): List<LogoShape> {
    val x0 = 0.02f
    val y0 = 0.13f
    val size = 0.72f
    val n = Regex("^([2-7])x\\1$").find(puzzle)?.groupValues?.get(1)?.toInt()
    val (top, bottom) = if (n != null) {
        // where row k's stickers are seen to start and end: faceShapes gives the face a margin of FACE_MARGIN and insets each sticker by
        // its gap plus LOGO_ROUNDING, which the drawn outline (LOGO_ROUNDING wide, not made smaller) gives back
        val cell = (1f - 2 * FACE_MARGIN) / n
        val inset = (minOf(GAP, cell * 0.10f) + LOGO_ROUNDING) * size - LOGO_ROUNDING
        fun rowTop(k: Int) = y0 + (FACE_MARGIN + k * cell) * size + inset
        fun rowBottom(k: Int) = y0 + (FACE_MARGIN + (k + 1) * cell) * size - inset
        val row = (n - 1) / 2
        // the gap cut around the blindfold reaches just short of the rows above and below it, and takes the whole row under it
        val clear = LOGO_COVER_GAP + 0.002f
        Pair(if (row > 0) rowBottom(row - 1) + clear else rowTop(row), rowTop(row + 1) - clear)
    } else {
        Pair(y0 + size * 0.38f, y0 + size * 0.62f)
    }
    val out = ArrayList(placed(faceShapes(puzzle), x0, y0, size))
    val mid = (top + bottom) / 2f
    out.add(LogoShape.Cover(listOf(Pair(0f, top), Pair(0.80f, top), Pair(0.80f, bottom), Pair(0f, bottom))))
    out.add(LogoShape.Cover(listOf(Pair(0.80f, mid - 0.09f), Pair(0.88f, mid - 0.10f), Pair(0.99f, mid + 0.40f), Pair(0.91f, mid + 0.42f))))
    out.add(LogoShape.Cover(listOf(Pair(0.81f, mid + 0.02f), Pair(0.87f, mid + 0.05f), Pair(0.87f, mid + 0.45f), Pair(0.80f, mid + 0.44f))))
    return out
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
            // an octahedron seen from a corner: four triangle faces (cut further, it blurs at icon size)
            val top = Pair(0.5f, m)
            val right = Pair(1f - m, 0.5f)
            val bottom = Pair(0.5f, 1f - m)
            val left = Pair(m, 0.5f)
            val c = Pair(0.5f, 0.5f)
            listOf(shrink(listOf(c, top, right)), shrink(listOf(c, right, bottom)), shrink(listOf(c, bottom, left)), shrink(listOf(c, left, top)))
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
    val covers = shapes.filterIsInstance<LogoShape.Cover>()
    // (4.1) a hand or a blindfold cuts a gap out of the face: that needs a layer of its own, or the gap would cut through what's behind
    val layer = if (covers.isEmpty()) Modifier else Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    Canvas(modifier.size(size).then(layer)) {
        val s = this.size.minDimension
        val round = Stroke(width = s * LOGO_ROUNDING * 2, join = StrokeJoin.Round)    // rounds the stickers' corners a little
        fun pathOf(points: List<Pair<Float, Float>>) = Path().apply {
            points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * s, y * s) else lineTo(x * s, y * s) }
            close()
        }
        for (shape in shapes) {
            when (shape) {
                is LogoShape.Poly -> {
                    val path = pathOf(shape.points)
                    drawPath(path, color, style = Fill)
                    drawPath(path, color, style = round)
                }
                is LogoShape.Dot -> drawCircle(color, shape.r * s, Offset(shape.x * s, shape.y * s))
                is LogoShape.Ring -> drawCircle(color, shape.r * s, Offset(shape.x * s, shape.y * s), style = Stroke(width = shape.width * s))
                is LogoShape.Cover -> { }                      // drawn last, below
            }
        }
        if (covers.isNotEmpty()) {
            val paths = covers.map { pathOf(it.points) }
            val gap = Stroke(width = s * LOGO_COVER_GAP * 2, join = StrokeJoin.Round)
            for (path in paths) {
                drawPath(path, Color.Black, style = Fill, blendMode = BlendMode.Clear)
                drawPath(path, Color.Black, style = gap, blendMode = BlendMode.Clear)
            }
            for (path in paths) {
                drawPath(path, color, style = Fill)
                drawPath(path, color, style = round)
            }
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
