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
import java.awt.Font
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
        for (p in LOGO_PUZZLES + EVENTS + TYPED) {
            val shapes = puzzleShapes(p)
            assertTrue(p, shapes.isNotEmpty())
            for (s in shapes) when (s) {
                is LogoShape.Poly -> assertTrue(p, s.points.all { (x, y) -> inBox(x) && inBox(y) })
                is LogoShape.Dot -> assertTrue(p, inBox(s.x - s.r) && inBox(s.x + s.r) && inBox(s.y - s.r) && inBox(s.y + s.r))
                is LogoShape.Ring -> assertTrue(p, inBox(s.x - s.r - s.width / 2) && inBox(s.x + s.r + s.width / 2))
                is LogoShape.Cover -> assertTrue(p, s.points.all { (x, y) -> inBox(x) && inBox(y) })
                is LogoShape.Hole -> assertTrue(p, s.points.all { (x, y) -> inBox(x) && inBox(y) })
            }
        }
    }

    @Test
    fun nxn_hasOneStickerPerSquare() {
        for (n in 2..7) assertEquals(n * n, puzzleShapes("${n}x$n").size)
    }

    @Test
    fun oneHanded_laysTheWholeFaceOnAHand() {
        // the hand first, then a hole for the face, then the face on top
        val shapes = puzzleShapes("3x3 OH")
        assertEquals(9, shapes.count { it is LogoShape.Poly })
        val hole = shapes.indexOfFirst { it is LogoShape.Hole }
        assertTrue(shapes.subList(0, hole).all { it is LogoShape.Cover })
        assertTrue(shapes.subList(hole + 1, shapes.size).all { it is LogoShape.Poly })
        assertTrue(puzzleShapes("3x3 one-handed").any { it is LogoShape.Cover })
        // "OH" as a word in capitals only: a typed name with "oh" in it keeps the plain logo
        assertFalse(puzzleShapes("Oh relay").any { it is LogoShape.Cover })
        assertFalse(puzzleShapes("3x3").any { it is LogoShape.Cover })
    }

    @Test
    fun blindfolded_coversTheMiddleRowsWithAMaskAndANose() {
        // the rows under the mask are left out: the middle one on a 3x3, two on a 4x4, three on a 5x5 (none on a 2x2: too small)
        val rowsLeft = mapOf(2 to 2, 3 to 2, 4 to 2, 5 to 2, 6 to 2, 7 to 2)
        for ((n, left) in rowsLeft) {
            val shapes = puzzleShapes("${n}x$n BLD")
            assertEquals("${n}x$n", n * left, shapes.count { it is LogoShape.Poly })
            // the strap, the mask, then the nose cut up into the mask's lower edge, in the middle
            val mask = (shapes[shapes.size - 2] as LogoShape.Cover).points
            val nose = (shapes.last() as LogoShape.Hole).points
            val tip = nose.minBy { it.second }
            assertEquals("${n}x$n", 0.5f, tip.first, 1e-4f)
            assertTrue("${n}x$n", tip.second > mask.minOf { it.second } && tip.second < mask.maxOf { it.second })
            assertTrue("${n}x$n", nose.maxOf { it.second } > mask.maxOf { it.second })
        }
        assertFalse(puzzleShapes("3x3").any { it is LogoShape.Hole })
    }

    @Test
    fun multiBlind_putsOneMaskAcrossTwoFaces() {
        // two 3x3 faces, each without the row under the mask, then the strap, the mask and the nose, as on 3x3 BLD
        for (event in listOf("3x3 MBLD", "Multi-BLD", "3x3 multi blind")) {
            val shapes = puzzleShapes(event)
            assertEquals(event, 12, shapes.count { it is LogoShape.Poly })
            assertTrue(event, shapes[shapes.size - 2] is LogoShape.Cover)
            assertTrue(event, shapes.last() is LogoShape.Hole)
        }
        // the same mask as 3x3 BLD's
        val mask = { e: String -> (puzzleShapes(e).let { it[it.size - 2] } as LogoShape.Cover).points }
        assertEquals(mask("3x3 BLD"), mask("3x3 MBLD"))
    }

    @Test
    fun fewestMoves_writesWithAPencil() {
        // the face, then the pencil (point, body, eraser: one piece), then the two cuts between its parts
        val shapes = puzzleShapes("3x3 FMC")
        assertEquals(9, shapes.count { it is LogoShape.Poly })
        assertTrue(shapes.subList(0, 9).all { it is LogoShape.Poly })
        assertTrue(shapes.subList(9, 12).all { it is LogoShape.Cover })
        assertTrue(shapes.subList(12, shapes.size).all { it is LogoShape.Hole })
        assertEquals(14, shapes.size)
        assertFalse(puzzleShapes("3x3").any { it is LogoShape.Cover })
    }

    /**
     * Draws the logos to pictures, to look at a change by eye (not a check): set CUBECUT_LOGO_DIR to a folder and run this test.
     * logos.png has every event in the list, logos-typed.png some typed names; each light and dark, big and at 16 and 22 dp (3 px a dp).
     * Drawn the way PuzzleIcon draws them.
     */
    @Test
    fun drawsLogosToAPicture() {
        val dir = System.getenv("CUBECUT_LOGO_DIR") ?: return
        File(dir).mkdirs()
        ImageIO.write(sheet(EVENTS), "png", File(dir, "logos.png"))
        ImageIO.write(sheet(TYPED), "png", File(dir, "logos-typed.png"))
    }

    /** A sheet of [events], four to a row: each one's name, then its logo on light and on dark, big, at 16 dp and at 22 dp. */
    private fun sheet(events: List<String>): BufferedImage {
        val cols = 4
        val panelW = 220
        val panelH = 150
        val tileW = panelW * 2 + 30
        val tileH = panelH + 44
        val img = BufferedImage(tileW * cols, tileH * ((events.size + cols - 1) / cols), BufferedImage.TYPE_INT_RGB)
        val g = img.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        g.color = Color.WHITE
        g.fillRect(0, 0, img.width, img.height)
        g.font = Font(Font.SANS_SERIF, Font.BOLD, 22)
        for ((i, event) in events.withIndex()) {
            val x = (i % cols) * tileW + 10
            val y = (i / cols) * tileH
            g.color = Color(40, 40, 40)
            g.drawString(event, x + 4, y + 28)
            for (dark in listOf(false, true)) {
                val px = x + if (dark) panelW else 0
                g.color = if (dark) Color(24, 26, 32) else Color(238, 240, 246)
                g.fillRect(px, y + 38, panelW, panelH)
                val ink = if (dark) Color(170, 199, 255) else Color(33, 99, 201)
                g.drawImage(logo(event, 120, ink), px + 12, y + 38 + 15, null)
                g.drawImage(logo(event, 48, ink), px + 145, y + 38 + 12, null)
                g.drawImage(logo(event, 66, ink), px + 145, y + 38 + 70, null)
            }
        }
        g.dispose()
        return img
    }

    /** One logo [px] square in [ink] on a clear picture, drawn in the order and the way PuzzleIcon draws it. */
    private fun logo(event: String, px: Int, ink: Color): BufferedImage {
        val logo = BufferedImage(px, px, BufferedImage.TYPE_INT_ARGB)
        val lg = logo.createGraphics()
        lg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        val s = px.toFloat()
        fun path(points: List<Pair<Float, Float>>) = Path2D.Float().apply {
            points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * s, y * s) else lineTo(x * s, y * s) }
            closePath()
        }
        val round = BasicStroke(s * LOGO_ROUNDING * 2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        val gap = BasicStroke(s * LOGO_COVER_GAP * 2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        val shapes = puzzleShapes(event)
        lg.color = ink
        var i = 0
        while (i < shapes.size) {
            when (val sh = shapes[i]) {
                is LogoShape.Poly -> { val p = path(sh.points); lg.fill(p); lg.stroke = round; lg.draw(p) }
                is LogoShape.Dot -> lg.fill(Ellipse2D.Float((sh.x - sh.r) * s, (sh.y - sh.r) * s, sh.r * 2 * s, sh.r * 2 * s))
                is LogoShape.Ring -> {
                    lg.stroke = BasicStroke(sh.width * s)
                    lg.draw(Ellipse2D.Float((sh.x - sh.r) * s, (sh.y - sh.r) * s, sh.r * 2 * s, sh.r * 2 * s))
                }
                is LogoShape.Hole -> { lg.composite = AlphaComposite.Clear; lg.fill(path(sh.points)); lg.composite = AlphaComposite.SrcOver }
                is LogoShape.Cover -> {
                    var end = i
                    while (end < shapes.size && shapes[end] is LogoShape.Cover) end++
                    val covers = shapes.subList(i, end).map { path((it as LogoShape.Cover).points) }
                    lg.composite = AlphaComposite.Clear
                    lg.stroke = gap
                    for (p in covers) { lg.fill(p); lg.draw(p) }
                    lg.composite = AlphaComposite.SrcOver
                    for (p in covers) lg.fill(p)
                    i = end - 1
                }
            }
            i++
        }
        lg.dispose()
        return logo
    }

    @Test
    fun megaminx_hasCentreEdgesAndCorners() {
        assertEquals(11, puzzleShapes("Megaminx").size)
    }

    @Test
    fun fto_hasFourFacesOfNine() {
        assertEquals(36, puzzleShapes("FTO").count { it is LogoShape.Poly })
    }

    @Test
    fun pllAttack_putsASwordAcrossTheWholeFace() {
        // the 3x3 face first, then the sword's pieces, which cut their gap in it
        val shapes = puzzleShapes("PLL attack")
        assertEquals(9, shapes.count { it is LogoShape.Poly })
        val sword = shapes.indexOfFirst { it is LogoShape.Cover }
        assertEquals(9, sword)
        assertTrue(shapes.subList(sword, shapes.size).all { it is LogoShape.Cover })
        assertTrue(puzzleShapes("pll attack").any { it is LogoShape.Cover })
    }

    private companion object {
        /** Names a user might type that draw a logo of their own (an OH or BLD event on another puzzle, a name on no puzzle). */
        val TYPED = listOf("2x2 OH", "4x4 OH", "Megaminx OH", "Clock OH", "3x3 one-handed", "2x2 BLD", "6x6 BLD", "7x7 BLD",
            "Megaminx BLD", "Clock BLD", "Multi-BLD", "4x4 MBLD", "Fewest moves", "Mirror blocks")
    }
}
