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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.awt.AlphaComposite
import java.awt.BasicStroke
import java.awt.Color
import java.awt.RenderingHints
import java.awt.geom.Ellipse2D
import java.awt.geom.Path2D
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/** The puzzle logos' geometry: every puzzle has one, it stays inside its box, and NxN logos have N² stickers. */
class PuzzleIconsTest {
    private fun inBox(v: Float) = v >= 0f && v <= 1f

    @Test
    fun everyPuzzleAndOtherNames_drawInsideTheBox() {
        for (p in LOGO_PUZZLES + EVENTS + listOf("Mirror blocks", "x", "4x4 BLD", "5x5 BLD", "7x7 BLD", "3x3 MBLD", "2x2 OH", "Megaminx BLD")) {
            val shapes = puzzleShapes(p)
            assertTrue(p, shapes.isNotEmpty())
            for (s in shapes) when (s) {
                is LogoShape.Poly -> assertTrue(p, s.points.all { (x, y) -> inBox(x) && inBox(y) })
                is LogoShape.Dot -> assertTrue(p, inBox(s.x - s.r) && inBox(s.x + s.r) && inBox(s.y - s.r) && inBox(s.y + s.r))
                is LogoShape.Ring -> assertTrue(p, inBox(s.x - s.r - s.width / 2) && inBox(s.x + s.r + s.width / 2))
                is LogoShape.Cover -> assertTrue(p, s.points.all { (x, y) -> inBox(x) && inBox(y) })
            }
        }
    }

    @Test
    fun nxn_hasOneStickerPerSquare() {
        for (n in 2..7) assertEquals(n * n, puzzleShapes("${n}x$n").size)
    }

    @Test
    fun oneHanded_holdsTheWholeFaceInAHand() {
        val shapes = puzzleShapes("3x3 OH")
        assertEquals(9, shapes.count { it is LogoShape.Poly })
        assertTrue(shapes.any { it is LogoShape.Cover })
        assertTrue(puzzleShapes("3x3 one-handed").any { it is LogoShape.Cover })
        // "OH" as a word in capitals only: a typed name with "oh" in it keeps the plain logo
        assertFalse(puzzleShapes("Oh relay").any { it is LogoShape.Cover })
        assertFalse(puzzleShapes("3x3").any { it is LogoShape.Cover })
    }

    @Test
    fun blindfolded_coversOneWholeRow() {
        // the blindfold (the first cover) and the gap around it take whole stickers away, never part of one: each sticker is either
        // wholly inside the cleared band or clear of it, and exactly one row (n stickers) is inside
        for (n in 2..7) {
            val shapes = puzzleShapes("${n}x$n BLD")
            val band = shapes.filterIsInstance<LogoShape.Cover>().first().points
            val top = band.minOf { it.second } - LOGO_COVER_GAP
            val bottom = band.maxOf { it.second } + LOGO_COVER_GAP
            var inside = 0
            for (st in shapes.filterIsInstance<LogoShape.Poly>()) {
                val y0 = st.points.minOf { it.second } - LOGO_ROUNDING
                val y1 = st.points.maxOf { it.second } + LOGO_ROUNDING
                if (y0 >= top && y1 <= bottom) inside++
                else assertTrue("${n}x$n: a sticker is cut by the blindfold", y1 < top || y0 > bottom)
            }
            assertEquals("${n}x$n", n, inside)
        }
        assertTrue(puzzleShapes("3x3 MBLD").any { it is LogoShape.Cover })
        assertTrue(puzzleShapes("Multi-BLD").any { it is LogoShape.Cover })
    }

    /**
     * Draws the logos to a picture, to look at a change by eye (not a check): set CUBECUT_LOGO_DIR to a folder and run this test.
     * Light and dark, at 16, 22 and 28 dp (3 px a dp) and big. Covers are drawn the way PuzzleIcon draws them: a gap cleared first.
     */
    @Test
    fun drawsLogosToAPicture() {
        val dir = System.getenv("CUBECUT_LOGO_DIR") ?: return
        val events = listOf("3x3", "3x3 OH", "3x3 BLD", "4x4 BLD", "5x5 BLD", "2x2 OH", "Megaminx", "Clock")
        val sizes = listOf(48, 66, 84, 216)
        val cell = 236
        val img = BufferedImage(cell * sizes.size * 2, cell * events.size, BufferedImage.TYPE_INT_RGB)
        val g = img.createGraphics()
        g.color = Color.WHITE
        g.fillRect(0, 0, img.width / 2, img.height)
        g.color = Color(24, 26, 32)
        g.fillRect(img.width / 2, 0, img.width / 2, img.height)
        for ((row, event) in events.withIndex()) for ((col, px) in sizes.withIndex()) for (dark in listOf(false, true)) {
            val logo = BufferedImage(px, px, BufferedImage.TYPE_INT_ARGB)
            val lg = logo.createGraphics()
            lg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            val ink = if (dark) Color(170, 199, 255) else Color(33, 99, 201)
            val s = px.toFloat()
            fun path(points: List<Pair<Float, Float>>) = Path2D.Float().apply {
                points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * s, y * s) else lineTo(x * s, y * s) }
                closePath()
            }
            val round = BasicStroke(s * LOGO_ROUNDING * 2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
            val shapes = puzzleShapes(event)
            lg.color = ink
            for (sh in shapes) when (sh) {
                is LogoShape.Poly -> { val p = path(sh.points); lg.fill(p); lg.stroke = round; lg.draw(p) }
                is LogoShape.Dot -> lg.fill(Ellipse2D.Float((sh.x - sh.r) * s, (sh.y - sh.r) * s, sh.r * 2 * s, sh.r * 2 * s))
                is LogoShape.Ring -> {
                    lg.stroke = BasicStroke(sh.width * s)
                    lg.draw(Ellipse2D.Float((sh.x - sh.r) * s, (sh.y - sh.r) * s, sh.r * 2 * s, sh.r * 2 * s))
                }
                is LogoShape.Cover -> { }
            }
            val covers = shapes.filterIsInstance<LogoShape.Cover>().map { path(it.points) }
            lg.composite = AlphaComposite.Clear
            lg.stroke = BasicStroke(s * LOGO_COVER_GAP * 2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
            for (p in covers) { lg.fill(p); lg.draw(p) }
            lg.composite = AlphaComposite.SrcOver
            lg.stroke = round
            for (p in covers) { lg.fill(p); lg.draw(p) }
            lg.dispose()
            g.drawImage(logo, (if (dark) sizes.size else 0) * cell + col * cell + 10, row * cell + 10, null)
        }
        g.dispose()
        File(dir).mkdirs()
        ImageIO.write(img, "png", File(dir, "logos.png"))
    }

    @Test
    fun megaminx_hasCentreEdgesAndCorners() {
        assertEquals(11, puzzleShapes("Megaminx").size)
    }
}
