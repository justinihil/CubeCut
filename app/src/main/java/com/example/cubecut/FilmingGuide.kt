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

import android.view.Gravity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// ---------------------------------------------------------------------------------------
// (4.0, owner 2026-12-03) "How to film": the set-ups CubeCut reads reliably, one page each, with a looping drawing of what the
// camera sees. Shown once by itself on the first launch (GalleryUiState.filmingGuideSeen), and again from the i next to Import video
// and from the editor's "Couldn't find the timer" note. Few words on purpose (owner: long text gets skipped); the drawings explain.
// The drawings are Compose shapes on a 300 x 400 canvas, scaled to the box: no video or image files. They play even when the phone's
// animations are off, because the motion is what shows the set-up (it is time from the frame clock, not an Animatable).
// ---------------------------------------------------------------------------------------

/** One page: a title, a short line under it, and two or three things to do. Keep each line to a few words (owner, 2026-12-03). */
private class GuidePage(val title: String, val sub: String, val lines: List<String>)

private val GUIDE_PAGES = listOf(
    GuidePage(
        "Timer app on a screen", "csTimer works best. Other apps: depends on the font.",
        // (3 mm: digits under about 24 pixels tall in the video aren't read (user guide, troubleshooting). 24 of a 1920-pixel picture
        // is about 2 mm on a camera's preview some 150 mm tall; 3 mm leaves room. "In the preview", not "on screen": the timer is on one.)
        listOf("Camera still, on a stand", "Timer in view all session", "Digits sharp, 3 mm+ in the preview")
    ),
    GuidePage(
        // (Owner, 2026-12-03: "should also work". Only QiYis were tested on the desk; the user guide and the editor's
        // "Couldn't find the timer" still say Stackmat and GAN aren't read while you solve.)
        "Timer on the desk", "QiYi works best. Stackmat, GAN: should also work.",
        listOf("Camera still, on a stand", "Display facing the camera", "Hands and glare off it")
    ),
    GuidePage(
        "Competition solve", "One solve per video",
        listOf("After the solve, camera close", "Digits upright, hold 2 seconds")
    )
)

/** The moment (ms into its loop) each drawing shows when it isn't the page in view: the time read, with its chip. */
private val GUIDE_STILLS = floatArrayOf(8000f, 8200f, 10700f)

/** The guide window: the pages side by side (swipe or Next), at the bottom of the screen. [onDismiss] closes it. */
@Composable
fun FilmingGuide(onDismiss: () -> Unit) {
    // the drawing's height from the app's window (measured out here: inside, the window is the dialog's own)
    val windowH = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val figH = min(360.dp, windowH * 0.42f)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { window?.setGravity(Gravity.BOTTOM) }
        val pager = rememberPagerState { GUIDE_PAGES.size }
        val scope = rememberCoroutineScope()
        val measurer = rememberTextMeasurer(cacheSize = 32)
        // every page keeps room for a two-line subtitle and three lines, so the window doesn't change height while swiping
        val density = LocalDensity.current
        val subRoom = with(density) { (MaterialTheme.typography.bodySmall.lineHeight * 2).toDp() }
        val linesRoom = with(density) { (MaterialTheme.typography.bodyLarge.lineHeight * 3).toDp() } + 12.dp
        // the time into the drawing in view; it starts again at 0 when another page comes into view
        var clock by remember { mutableLongStateOf(0L) }
        LaunchedEffect(pager.currentPage) {
            clock = 0L
            val start = withFrameMillis { it }
            while (true) withFrameMillis { clock = it - start }
        }
        val last = pager.currentPage == GUIDE_PAGES.size - 1
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 6.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("How to film", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss, modifier = Modifier.semantics { contentDescription = "Close" }) {
                        Text("✕", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth()) { i ->
                    val page = GUIDE_PAGES[i]
                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                        Canvas(
                            Modifier
                                .align(Alignment.CenterHorizontally)
                                .height(figH)
                                .aspectRatio(3f / 4f)
                                .clip(RoundedCornerShape(18.dp))
                                .semantics { contentDescription = page.title }
                        ) {
                            val t = if (i == pager.currentPage) max(0L, clock).toFloat() else GUIDE_STILLS[i]
                            val k = size.width / V_W
                            withTransform({ scale(k, k, Offset.Zero) }) {
                                when (i) {
                                    0 -> drawScreenTimer(t, measurer)
                                    1 -> drawDeskTimer(t, measurer)
                                    else -> drawCompetition(t, measurer)
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(page.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            page.sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.heightIn(min = subRoom)
                        )
                        Spacer(Modifier.height(4.dp))
                        Column(Modifier.heightIn(min = linesRoom), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (line in page.lines) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    GuideTick()
                                    Spacer(Modifier.width(10.dp))
                                    Text(line, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }
                HorizontalDivider()
                Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 14.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        for (i in GUIDE_PAGES.indices) {
                            val on = i == pager.currentPage
                            Box(
                                Modifier
                                    .size(width = if (on) 22.dp else 10.dp, height = 10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                                    .clickable { scope.launch { pager.animateScrollToPage(i) } }
                                    .semantics { contentDescription = "Page ${i + 1}" }
                            )
                        }
                    }
                    if (!last) TextButton(onClick = { scope.launch { pager.animateScrollToPage(GUIDE_PAGES.size - 1) } }) { Text("Skip") }
                    Button(onClick = { if (last) onDismiss() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }) {
                        Text(if (last) "Got it" else "Next")
                    }
                }
                // (owner, 2026-12-03) the same on every page: a good set-up helps, it doesn't promise
                Text(
                    "CubeCut can still miss or misread a solve.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 2.dp, bottom = 12.dp)
                )
            }
        }
    }
}

/**
 * (4.0, owner 2026-12-03: the competition caveats show where they apply, not in the guide) Over the padding of a solve read from a
 * timer held up at the end ([isReadAtTheEnd]) whose clip leaves the scramble out: its cut is where the time was shown, so a timer
 * shown late makes the clip start after the solve did. With the scramble the clip starts at 0:00. Asked as a question, without a
 * reason (owner: signing the score sheet, celebrating, anything). The viewer also asks it over the video (`ClipViewer`, asksStart).
 */
const val START_QUESTION = "Did the clip start before your solve?"

/**
 * (4.0, owner 2026-12-03) Is it still open whether this clip starts before its solve? A time read from a timer held up at the end
 * ([isReadAtTheEnd]), the scramble left out (with it the clip starts at 0:00), not answered *Yes* to [START_QUESTION] ([CutItem.reviewed])
 * and no padding of its own ([CutItem.beforePad]: giving it some is the fix). The viewer asks over the video (`ClipViewer`, asksStart);
 * *Export N clips?* counts such clips and offers *Watch them*.
 */
fun mayStartLate(cut: CutItem): Boolean = isReadAtTheEnd(cut.note) && !cut.includeScramble && !cut.reviewed && cut.beforePad == null

@Composable
fun ShownLateNote(modifier: Modifier = Modifier) {
    InfoNote(title = START_QUESTION, text = "If not, add padding before.", modifier = modifier)
}

/** The green tick in front of each line. */
@Composable
private fun GuideTick() {
    val green = AppColors.keep
    Canvas(Modifier.size(20.dp)) {
        drawCircle(green)
        val u = size.width / 20f
        val p = Path().apply { moveTo(5.5f * u, 10.3f * u); lineTo(8.5f * u, 13.3f * u); lineTo(14.5f * u, 6.9f * u) }
        drawPath(p, Color.White, style = Stroke(width = 2.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

// ===== the drawings: shapes on a V_W x V_H canvas, every one a function of the time t (ms) into its loop =====

private const val V_W = 300f
private const val V_H = 400f

private val STICKERS = listOf(
    Color(0xFFFFFFFF), Color(0xFFFFD500), Color(0xFF009B48), Color(0xFF0046AD), Color(0xFFB71234), Color(0xFFFF5800)
)
private val SKIN = Color(0xFFE2AD84)
private val SKIN_DARK = Color(0xFFC98D63)
private val LCD_ON = Color(0xFF1C2620)
private val LCD_OFF = Color(0xFFAAB6A5)        // unlit segments show faintly, as on a real LCD
private val CUBECUT_BLUE = Color(0xFF02A3F6)
private val SHIRT = Color(0xFF3F6FB5)

private fun ease(x: Float): Float = if (x < 0f) 0f else if (x > 1f) 1f else x * x * (3 - 2 * x)

/** 0 before [a] ms, 1 after [b], eased in between. */
private fun ramp(t: Float, a: Float, b: Float): Float = ease((t - a) / (b - a))

private fun hex(c: Long) = Color(c)

private fun poly(vararg p: Float): Path = Path().apply {
    moveTo(p[0], p[1]); var i = 2
    while (i < p.size) { lineTo(p[i], p[i + 1]); i += 2 }
    close()
}

private fun DrawScope.box(x: Float, y: Float, w: Float, h: Float, c: Color, r: Float = 0f, alpha: Float = 1f) =
    drawRoundRect(c, Offset(x, y), Size(w, h), CornerRadius(min(r, min(w, h) / 2)), alpha = alpha)

private fun DrawScope.oval(cx: Float, cy: Float, rx: Float, ry: Float, c: Color, alpha: Float = 1f) =
    drawOval(c, Offset(cx - rx, cy - ry), Size(2 * rx, 2 * ry), alpha = alpha)

/** Text with its baseline at [baseline] (as in the drawings' plan), starting at [x], or centred on it. */
private fun DrawScope.words(
    m: TextMeasurer, s: String, x: Float, baseline: Float, px: Float, c: Color,
    centre: Boolean = false, mono: Boolean = false, weight: FontWeight = FontWeight.Medium, alpha: Float = 1f
) {
    // measured at the screen's density but without the phone's text size: the words are part of the picture, which is scaled as a whole
    val style = TextStyle(
        fontSize = (px / density).sp, fontWeight = weight,
        fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default
    )
    val layout: TextLayoutResult = m.measure(s, style, density = Density(density, 1f))
    val left = if (centre) x - layout.size.width / 2f else x
    drawText(layout, c, Offset(left, baseline - layout.firstBaseline), alpha = alpha)
}

private val DIGIT_BARS = mapOf(
    '0' to "abcdef", '1' to "bc", '2' to "abged", '3' to "abgcd", '4' to "fgbc",
    '5' to "afgcd", '6' to "afgedc", '7' to "abc", '8' to "abcdefg", '9' to "abcdfg"
)

/** A seven-segment digit, top left at [x], [y]: its seven bars, leaning 6 degrees like an LCD's. */
private class SegDigit(x: Float, y: Float, w: Float, h: Float, th: Float) {
    val bars: Map<Char, Path>

    init {
        fun lean(vararg p: Float): Path {
            val q = FloatArray(p.size)
            var i = 0
            while (i < p.size) { q[i] = x + p[i] - 0.105f * p[i + 1]; q[i + 1] = y + p[i + 1]; i += 2 }
            return poly(*q)
        }
        fun across(y0: Float) = lean(th / 2, y0, w - th / 2, y0, w - th, y0 + th / 2, w - th / 2, y0 + th, th / 2, y0 + th, 0f, y0 + th / 2)
        fun down(x0: Float, y0: Float, len: Float) =
            lean(x0, y0 + th / 2, x0 + th / 2, y0, x0 + th, y0 + th / 2, x0 + th, y0 + len - th / 2, x0 + th / 2, y0 + len, x0, y0 + len - th / 2)
        val m = h / 2
        bars = mapOf(
            'a' to across(-th / 2), 'g' to across(m - th / 2), 'd' to across(h - th / 2),
            'f' to down(-th / 2, 0f, m), 'b' to down(w - th / 2, 0f, m), 'e' to down(-th / 2, m, m), 'c' to down(w - th / 2, m, m)
        )
    }

    fun DrawScope.paint(ch: Char) {
        val lit = DIGIT_BARS[ch] ?: ""
        for ((name, p) in bars) drawPath(p, if (name in lit) LCD_ON else LCD_OFF)
    }
}

/**
 * A timer with an LCD display ([nd] digits, a colon after the first when [colon], a point after digit [dotAfter]), as a QiYi or a
 * Stackmat looks from the front: body, two pads, display. [rect] is where the display is (left, top, width, height).
 */
private class LcdTimer(
    private val x: Float, private val y: Float, private val w: Float, private val h: Float,
    nd: Int, colon: Boolean, dotAfter: Int, private val shadow: Boolean = true
) {
    val rect = Rect(x + w * .3f, y + h * .16f, x + w * .7f, y + h * .76f)
    private val digits = ArrayList<SegDigit>()
    private val dots = ArrayList<Offset>()
    private val dotR: Float

    init {
        val cw = rect.width / (nd + (if (colon) .5f else 0f) + .9f)
        val dh = rect.height * .62f
        val th = cw * .17f
        val top = rect.top + rect.height * .19f
        var cx = rect.left + cw * .45f
        for (i in 0 until nd) {
            digits.add(SegDigit(cx, top, cw * .6f, dh, th))
            cx += cw
            if (colon && i == 0) {
                dots.add(Offset(cx + cw * .05f - dh * .03f, top + dh * .3f)); dots.add(Offset(cx + cw * .05f - dh * .075f, top + dh * .72f))
                cx += cw * .5f
            }
            if (i == dotAfter) dots.add(Offset(cx - cw * .2f - dh * .105f, top + dh - th * .4f))
        }
        dotR = th * .65f
    }

    /** Draws the timer showing [shown], its digits only ("0833" for 0:08.33). */
    fun DrawScope.paint(shown: String) {
        if (shadow) oval(x + w / 2, y + h + 6, w * .52f, 9f, Color.Black, .35f)
        box(x, y, w, h, hex(0xFFDFE3E7), h * .42f)
        box(x, y + h * .55f, w, h * .45f, hex(0xFFC3C9CF), h * .3f)
        box(x + 3, y + 2, w - 6, h * .5f, hex(0xFFEEF1F3), h * .38f)
        oval(x + w * .15f, y + h * .45f, w * .11f, h * .3f, hex(0xFFAEB6BE))
        oval(x + w * .85f, y + h * .45f, w * .11f, h * .3f, hex(0xFFAEB6BE))
        box(rect.left - 2, rect.top - 2, rect.width + 4, rect.height + 4, hex(0xFF2A2F33), 5f)
        box(rect.left, rect.top, rect.width, rect.height, hex(0xFFB9C4B4), 3f)
        for ((i, d) in digits.withIndex()) with(d) { paint(shown.getOrElse(i) { '8' }) }
        for (o in dots) drawCircle(LCD_ON, dotR, o)
    }
}

/** A cube held at [x], [y] (the front face's top left), [sz] wide: front, top and right faces. Scrambled while [solving]. */
private fun DrawScope.cube(x: Float, y: Float, sz: Float, t: Float, solving: Boolean) {
    val c = sz / 3
    drawPath(poly(x, y, x + sz, y, x + sz + sz * .28f, y - sz * .4f, x + sz * .28f, y - sz * .4f), hex(0xFF111111))
    drawPath(poly(x + sz, y, x + sz + sz * .28f, y - sz * .4f, x + sz + sz * .28f, y + sz * .6f, x + sz, y + sz), hex(0xFF111111))
    box(x, y, sz, sz, hex(0xFF111111), 4f)
    // a new random scramble every 260 ms while solving (the same one each time round the loop)
    var s = (floor(t / 260f).toLong() + 7) * 9301
    fun next(face: Int): Color {
        s = (s * 16807) % 2147483647
        return if (solving) STICKERS[(s % 6).toInt()] else STICKERS[intArrayOf(2, 0, 4)[face]]
    }
    fun top(u: Float, v: Float) = Offset(x + u - .28f * v, y + .4f * v)
    fun right(u: Float, v: Float) = Offset(x + sz + .28f * u, y + v - .4f * u)
    for (face in 0..2) for (i in 0..2) for (j in 0..2) {
        val col = next(face)
        when (face) {
            0 -> box(x + j * c + 2, y + i * c + 2, c - 4, c - 4, col, 2.5f)
            else -> {
                val u0 = j * c + 2; val u1 = u0 + c - 4
                val v0 = if (face == 1) -(i + 1) * c + 2 else i * c + 2; val v1 = v0 + c - 4
                val f = if (face == 1) ::top else ::right
                val a = f(u0, v0); val b = f(u1, v0); val d = f(u1, v1); val e = f(u0, v1)
                drawPath(poly(a.x, a.y, b.x, b.y, d.x, d.y, e.x, e.y), col)
            }
        }
    }
}

/** A hand seen from the front, holding a cube's side; [flip] for the right hand. */
private fun DrawScope.hand(x: Float, y: Float, flip: Boolean, zoom: Float = 1f, alpha: Float = 1f) {
    withTransform({ translate(x, y); scale(if (flip) -zoom else zoom, zoom, Offset.Zero) }) {
        box(-30f, -30f, 40f, 62f, SKIN, 18f, alpha)
        box(2f, -26f, 22f, 12f, SKIN, 6f, alpha); box(4f, -12f, 22f, 12f, SKIN, 6f, alpha); box(2f, 2f, 20f, 12f, SKIN, 6f, alpha)
        box(-22f, -40f, 14f, 24f, SKIN_DARK, 7f, alpha)
    }
}

/** The recording badge, top left: "REC 0:14" with a blinking dot, or "Stopped". */
private fun DrawScope.recBadge(m: TextMeasurer, t: Float, stopped: Boolean = false) {
    box(12f, 12f, 84f, 24f, Color.Black, 12f, .55f)
    drawCircle(hex(0xFFE53935), 5f, Offset(26f, 24f), alpha = if (stopped) .4f else if (floor(t / 500f).toInt() % 2 == 1) .35f else 1f)
    val text = if (stopped) "Stopped" else "REC 0:%02d".format(Locale.ROOT, floor(t / 1000f).toInt() + 12)
    words(m, text, 38f, 28.5f, 12f, Color.White)
}

/** The blue frame around the timer once its time is read; it settles in as [k] goes to 1. */
private fun DrawScope.readFrame(k: Float, r: Rect) {
    if (k <= 0f) return
    val g = (1 - k) * 10
    drawRoundRect(
        CUBECUT_BLUE, Offset(r.left - g, r.top - g), Size(r.width + 2 * g, r.height + 2 * g), CornerRadius(8f),
        alpha = k, style = Stroke(3.5f)
    )
}

/** The chip that pops up when the time is read: a green tick and [text], centred at [y]. */
private fun DrawScope.readChip(m: TextMeasurer, k: Float, y: Float, text: String) {
    if (k <= 0f) return
    withTransform({ translate(150f, y + (1 - k) * 16) }) {
        box(-82f, -18f, 164f, 36f, Color.White, 18f, k)
        drawCircle(hex(0xFF2E7D32), 10f, Offset(-62f, 0f), alpha = k)
        val p = Path().apply { moveTo(-67f, .5f); lineTo(-63.5f, 4f); lineTo(-57f, -3f) }
        drawPath(p, Color.White, alpha = k, style = Stroke(2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        words(m, text, -46f, 5f, 15f, hex(0xFF1F1F1F), alpha = k)
    }
}

private fun secs(v: Float, decimals: Int) = "%.${decimals}f".format(Locale.ROOT, v)

// ----- page 1: a timer app on a laptop, then a tablet, then a phone (one each time round) -----

private const val S1_LOOP = 9000f
private const val S1_START = 700f
private const val S1_TIME = 9.47f
private const val S1_PACE = 560f            // ms of drawing per second on the timer: the solve plays a little fast

private fun DrawScope.drawScreenTimer(t0: Float, m: TextMeasurer) {
    val t = t0 % S1_LOOP
    val device = floor(t0 / S1_LOOP).toInt() % 3
    val end = S1_START + S1_TIME * S1_PACE
    val run = if (t < S1_START) 0f else if (t < end) (t - S1_START) / S1_PACE else S1_TIME
    box(0f, 0f, V_W, V_H, hex(0xFFE7E2DA)); box(0f, 236f, V_W, 164f, hex(0xFFB98A5E)); box(0f, 236f, V_W, 5f, hex(0xFFD4A77A))
    val digitsY: Float; val digitsPx: Float; val avgY: Float; val screen: Rect
    when (device) {
        0 -> {
            box(44f, 52f, 212f, 140f, hex(0xFF2B2F36), 9f); box(53f, 61f, 194f, 118f, hex(0xFFF7F7F5), 3f)
            drawPath(poly(34f, 192f, 266f, 192f, 284f, 214f, 16f, 214f), hex(0xFFA7ADB4)); box(16f, 214f, 268f, 6f, hex(0xFF8A9097), 3f)
            oval(150f, 226f, 136f, 7f, Color.Black, .12f)
            digitsY = 135f; digitsPx = 50f; avgY = 166f; screen = Rect(66f, 92f, 234f, 146f)
        }
        1 -> {
            drawPath(poly(128f, 180f, 172f, 180f, 188f, 240f, 112f, 240f), hex(0xFF8A9097)); oval(150f, 241f, 46f, 5f, Color.Black, .15f)
            box(66f, 70f, 168f, 116f, hex(0xFF22262B), 12f); box(75f, 79f, 150f, 98f, hex(0xFFF7F7F5), 4f)
            digitsY = 142f; digitsPx = 44f; avgY = 166f; screen = Rect(82f, 108f, 218f, 154f)
        }
        else -> {
            box(132f, 226f, 36f, 14f, hex(0xFF8A9097), 3f); oval(150f, 241f, 30f, 4f, Color.Black, .15f)
            box(92f, 166f, 116f, 62f, hex(0xFF1D1F22), 10f); box(99f, 172f, 102f, 50f, hex(0xFFF7F7F5), 4f)
            digitsY = 208f; digitsPx = 30f; avgY = 0f; screen = Rect(104f, 184f, 196f, 216f)
        }
    }
    words(m, secs(run, 2), 150f, digitsY, digitsPx, hex(0xFF151515), centre = true, mono = true)
    if (avgY > 0f) words(m, "ao5: 10.21  ao12: 10.84", 150f, avgY, 10f, hex(0xFF7A7F86), centre = true, weight = FontWeight.Normal)
    oval(150f, 372f, 70f, 10f, Color.Black, .18f)
    val down = ramp(t, end, end + 500)
    val lift = if (t < end) sin(t / 140) * 3 else down * 18
    withTransform({ translate(0f, lift) }) {
        cube(112f, 282f, 76f, t, t >= S1_START && t < end)
        hand(100 - down * 30, 320 + (if (t < end) sin(t / 110) * 4 else down * 60), flip = false)
        hand(200 + down * 30, 320 + (if (t < end) cos(t / 120) * 4 else down * 60), flip = true)
    }
    val fade = 1 - ramp(t, S1_LOOP - 400, S1_LOOP)
    readFrame(ramp(t, end + 300, end + 700) * fade, screen)
    recBadge(m, t)
    readChip(m, ramp(t, end + 700, end + 1100) * fade, 350f, "Solve 1 · " + secs(S1_TIME, 2))
}

// ----- page 2: an LCD timer on the desk, facing the camera -----

private const val S2_LOOP = 9000f
private const val S2_START = 700f
private const val S2_TIME = 8.215f
private const val S2_PACE = 560f
private val S2_TIMER = LcdTimer(40f, 298f, 220f, 62f, nd = 4, colon = false, dotAfter = 0)

private fun DrawScope.drawDeskTimer(t0: Float, m: TextMeasurer) {
    val t = t0 % S2_LOOP
    val end = S2_START + S2_TIME * S2_PACE
    val run = if (t < S2_START) 0f else if (t < end) (t - S2_START) / S2_PACE else S2_TIME
    box(0f, 0f, V_W, V_H, hex(0xFFD9DDE2)); box(0f, 150f, V_W, 250f, hex(0xFF33404F)); box(0f, 150f, V_W, 4f, hex(0xFF4A5A6C))
    with(S2_TIMER) { paint(secs(run, 3).replace(".", "")) }
    val down = ramp(t, end - 350, end)
    val solving = t < end
    withTransform({ translate(-down * 70, (if (solving) sin(t / 150) * 3 else 0f) + down * 22) }) {
        oval(150f, 262f, 56f, 8f, Color.Black, .22f)
        cube(114f, 176f, 72f, t, t >= S2_START && solving)
    }
    // the hands come down onto the pads and leave the display clear
    hand(96 - down * 38 + (if (solving) sin(t / 110) * 3 else 0f), 214 + down * 110, flip = false)
    hand(204 + down * 38, 214 + down * 110 + (if (solving) cos(t / 120) * 3 else 0f), flip = true)
    val fade = 1 - ramp(t, S2_LOOP - 400, S2_LOOP)
    val r = S2_TIMER.rect
    readFrame(ramp(t, end + 300, end + 700) * fade, Rect(r.left - 6, r.top - 6, r.right + 6, r.bottom + 6))
    recBadge(m, t)
    readChip(m, ramp(t, end + 700, end + 1100) * fade, 64f, "Solve 7 · " + secs(S2_TIME, 3))
}

// ----- page 3: a competition solve filmed from across the table; then the camera is brought close and turned the right way up -----

private const val S3_LOOP = 12000f
private const val S3_START = 500f
private const val S3_TIME = 8.33f
private const val S3_PACE = 430f
private const val S3_ZOOM = 6.6f              // how much closer the camera ends up: the display then fills most of the width
private val S3_TIMER = LcdTimer(108f, 236f, 84f, 26f, nd = 5, colon = true, dotAfter = 2, shadow = false)

private fun DrawScope.drawCompetition(t0: Float, m: TextMeasurer) {
    val t = t0 % S3_LOOP
    val end = S3_START + S3_TIME * S3_PACE
    val moveFrom = end + 900                  // the competitor lets go of the timer, the camera starts to move
    val moveTo = moveFrom + 2200              // ...and is close over the display, the right way up
    val held = moveTo + 2000                  // held there long enough: the time is read
    val run = if (t < S3_START) 0f else if (t < end) (t - S3_START) / S3_PACE else S3_TIME
    val disp = S3_TIMER.rect
    val cx = disp.center.x; val cy = disp.center.y
    val k = ramp(t, moveFrom, moveTo) * (1 - ramp(t, S3_LOOP - 500, S3_LOOP))
    val zoom = 1 + (S3_ZOOM - 1) * k
    val wobble = sin(t / 90) * (1 - ramp(t, moveTo - 200, moveTo + 500)) * k * 3
    val down = ramp(t, end - 300, end)
    val solving = t < end
    val gone = 1 - ramp(t, moveFrom - 500, moveFrom)
    box(0f, 0f, V_W, V_H, hex(0xFF111111))
    withTransform({
        translate(150f, 190 * k + cy * (1 - k)); rotate(180 * k + wobble, Offset.Zero); scale(zoom, zoom, Offset.Zero); translate(-cx, -cy)
    }) {
        // the hall and the competitor across the table
        box(-600f, -600f, 1500f, 822f, hex(0xFFCFC9BF)); box(24f, 30f, 252f, 34f, hex(0xFFB9B2A6), 4f); box(-600f, 146f, 1500f, 6f, hex(0xFFBDB6AA))
        box(88f, 118f, 124f, 120f, SHIRT, 44f); box(140f, 102f, 20f, 22f, hex(0xFFD39D74))
        drawCircle(SKIN, 27f, Offset(150f, 84f))
        val hair = Path().apply {
            moveTo(123f, 82f); arcTo(Rect(123f, 55f, 177f, 109f), 180f, 180f, false)
            cubicTo(171f, 72f, 161f, 67f, 150f, 67f); cubicTo(139f, 67f, 129f, 72f, 123f, 84f); close()
        }
        drawPath(hair, hex(0xFF3B2A20))
        box(-600f, 222f, 1500f, 800f, hex(0xFF8A6A4C)); box(-600f, 222f, 1500f, 5f, hex(0xFFA5825F))
        box(36f, 230f, 228f, 110f, hex(0xFF1D2024), 10f)
        // the timer near the competitor: far, small, lying at an angle, its display facing them (upside down from here)
        oval(150f, 262f, 46f, 5f, Color.Black, .4f)
        val squash = .5f + .5f * k
        withTransform({ translate(cx, cy); rotate(180f, Offset.Zero); scale(1f, squash, Offset.Zero); translate(-cx, -cy) }) {
            with(S3_TIMER) { paint(("0" + secs(run, 2).padStart(5, '0')).replace(".", "")) }
        }
        val wig = if (solving) 1f else 0f
        val lx = 106 + down * 10 + wig * sin(t / 110) * 2; val ly = 192 + down * 58
        val rx = 194 - down * 10; val ry = 192 + down * 58 + wig * cos(t / 120) * 2
        if (gone > 0f) {
            drawLine(SHIRT, Offset(100f, 150f), Offset(lx - 5, ly - 4), 16f, StrokeCap.Round, alpha = gone)
            drawLine(SHIRT, Offset(200f, 150f), Offset(rx + 5, ry - 4), 16f, StrokeCap.Round, alpha = gone)
        }
        withTransform({ translate(-down * 80, down * 70 + wig * sin(t / 150) * 2) }) { cube(128f, 168f, 44f, t, t >= S3_START && solving) }
        if (gone > 0f) { hand(lx, ly, false, .62f, gone); hand(rx, ry, true, .62f, gone) }
    }
    // what is happening, in a few words
    val (say, sayW, sayK) =
        if (t < moveFrom - 300) Triple("Far or angled: fine", 150f, ramp(t, S3_START + 300, S3_START + 700) * (1 - ramp(t, end + 500, moveFrom - 300)))
        else Triple("Close, digits upright", 156f, ramp(t, moveFrom, moveFrom + 300) * (1 - ramp(t, moveTo - 100, moveTo + 200)))
    if (sayK > 0f) {
        box(150 - sayW / 2, 340f, sayW, 30f, Color.Black, 15f, .6f * sayK)
        words(m, say, 150f, 360f, 12.5f, Color.White, centre = true, alpha = sayK)
    }
    val barK = ramp(t, moveTo, moveTo + 300) * (1 - ramp(t, held + 900, held + 1200))
    if (barK > 0f) {
        words(m, "Hold 2 seconds", 150f, 290f, 13f, Color.White, centre = true, alpha = barK)
        box(60f, 300f, 180f, 8f, Color.White, 4f, .3f * barK)
        box(60f, 300f, 180 * ramp(t, moveTo + 200, held), 8f, CUBECUT_BLUE, 4f, barK)
    }
    val fade = 1 - ramp(t, S3_LOOP - 500, S3_LOOP)
    val w = disp.width * S3_ZOOM; val h = disp.height * S3_ZOOM
    readFrame(ramp(t, moveTo + 500, moveTo + 900) * fade, Rect(150 - w / 2 - 8, 190 - h / 2 - 8, 150 + w / 2 + 8, 190 + h / 2 + 8))
    recBadge(m, t, stopped = t > held + 700 && t < S3_LOOP - 500)
    readChip(m, ramp(t, held, held + 400) * fade, 352f, "Time read · " + secs(S3_TIME, 2))
}
