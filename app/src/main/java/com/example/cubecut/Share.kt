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

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp

// ---------------------------------------------------------------------------------------
// (4.1) Sharing clips (ADR-0022): CubeCut hands the clips' files to Android's share window, like Samsung Gallery's Share. It never
// goes online itself. A clip needs a file first: an exported copy, or the video itself for an untrimmed single solve. The Gallery
// and the viewer export the others first (after saying so), then call shareClipFiles with every file.
// ---------------------------------------------------------------------------------------

/**
 * The file [c] can be shared as right now, or null when it needs an export first (or can't be shared at all): its exported copy, or,
 * for an untrimmed single solve whose video is here ([openable]), the video itself, which is the whole clip. [exported] overrides the
 * clip's own record (the viewer's export of a moment ago).
 */
fun shareFileOf(c: GalleryClip, openable: Map<Long, Boolean>, exported: ExportedClip? = c.exported): Uri? = when {
    exported != null && exported.trashedMs == 0L -> Uri.parse(exported.uri)
    c.footage.isSingle && !c.footage.isTrimmed && !c.exportOnly && openable[c.footage.id] == true -> Uri.parse(c.footage.uri)
    else -> null
}

/**
 * [clips] in the order they were solved: by the day their video was filmed (the Sessions tab's date), then by where the solve is in
 * the video. An editor that takes several clips puts them on its timeline in the order it gets them.
 */
fun inSolveOrder(clips: List<GalleryClip>): List<GalleryClip> =
    clips.sortedWith(compareBy<GalleryClip>({ dateOf(it.footage) }, { it.footage.id }, { it.cut.stopSec }))

/**
 * Opens Android's share window with [uris] (in that order). One file goes as ACTION_SEND, several as ACTION_SEND_MULTIPLE: the window
 * then lists only the apps that take several videos at once, and each app decides what it does with them (a video editor may put
 * them all on its timeline, another app may keep only the first). Returns "" when the window opened, else what to tell the user.
 */
fun shareClipFiles(context: Context, uris: List<Uri>): String {
    if (uris.isEmpty()) return "Nothing to share."
    val send = if (uris.size == 1) Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris[0])
        else Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
    send.type = "video/mp4"
    // the receiving app may read every one of them: the grant covers the links in the clip data, which the share window passes on
    send.clipData = ClipData.newRawUri(null, uris[0]).apply { for (u in uris.drop(1)) addItem(ClipData.Item(u)) }
    send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    return try {
        context.startActivity(Intent.createChooser(send, if (uris.size == 1) "Share clip" else "Share ${uris.size} clips"))
        ""
    } catch (e: Exception) {
        "Couldn't open the share window: ${e.message ?: e.javaClass.simpleName}"
    }
}

/** Three dots joined by two lines: "share", drawn by CubeCut like the other action icons. */
@Composable
fun ShareIcon(color: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val r = w * 0.12f
        val top = Offset(w * 0.74f, h * 0.20f)
        val mid = Offset(w * 0.26f, h * 0.50f)
        val bottom = Offset(w * 0.74f, h * 0.80f)
        drawLine(color, mid, top, strokeWidth = w * 0.08f, cap = StrokeCap.Round)
        drawLine(color, mid, bottom, strokeWidth = w * 0.08f, cap = StrokeCap.Round)
        drawCircle(color, r, top)
        drawCircle(color, r, mid)
        drawCircle(color, r, bottom)
    }
}
