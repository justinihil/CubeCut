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

import android.app.Activity
import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.MediaStore
import android.view.LayoutInflater
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items as listItems
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.TimeZone
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------------------
// Version 3: the Gallery. It is the first screen of the app. It shows what the phone remembers (see SessionStore.kt):
//   Clips tab   - every solve found so far, from every session, as a grid of pictures or as a list
//   Footage tab - the raw session videos, as a grid or a list
// Rules for what the Clips tab shows:
//   - a session whose video can still be opened: ALL its found solves, each tagged Exported or not
//   - a session whose video is gone: only the clips that were exported (they play from the exported file)
// Tapping a clip opens the full-screen viewer (it plays just that clip; swipe up for its details, note and social media buttons).
// Tapping a footage card opens the video in the editor; its round three-dot button opens the video's options.
// Pinch with two fingers on a grid to change the number of columns (2 to 6), like the phone's own gallery.
// Long-press a clip to start choosing clips to export (a video's "Export clips..." option opens this too): tap clips to tick them, tap
// the arrows in a clip's corner to watch it full screen (it can be ticked and its scramble switched there too), then Export.
// ---------------------------------------------------------------------------------------

/** How tall a picture cell is compared to its width (3 wide : 4 tall). Change this one number to reshape the whole grid. */
private const val THUMB_ASPECT = 0.75f

/** The height in pixels of the still pictures shown in the full-screen viewer while swiping (bigger than the grid's). */
private const val VIEWER_PICTURE_HEIGHT = 900

/** (4.0-E) The warnings for several videos name at most this many, then "and N more". */
private const val VIDEO_LIST_MAX = 5

/** (4.0-C) The extra time before and after a solve that a newly imported video starts with, until Settings changes it (`newBefore`). */
private const val NEW_VIDEO_PAD = 2.5f

private const val MIN_COLUMNS = 2
private const val MAX_COLUMNS = 6

/**
 * Viewer: a second tap on the same half of the picture within this many ms is a double-tap (skip). Longer makes a double-tap easier, but a
 * single tap must wait this long before it shows or hides the controls, so the controls feel slower.
 */
private const val DOUBLE_TAP_MS = 300L

/**
 * Viewer: after a double-tap, each further tap on the same half within this many ms skips again. Longer keeps a slow rhythm going, but a
 * tap meant to show the controls right after a skip is taken as one more skip.
 */
private const val SKIP_STREAK_MS = 700L

/** Viewer: how long the "−5 s" hint stays after the last double-tap skip. */
private const val SKIP_HINT_MS = 700L

/**
 * Viewer: (4.0) "Did the clip start before your solve?" comes this long after the clip's first picture, so its start has been seen. Sooner
 * covers the start while it plays; later and a short look at the clip misses the question.
 */
private const val START_ASK_DELAY_MS = 2500L

/** Viewer: while choosing clips to export, the start question sits this far lower, under the corner's tick (42 dp) and scramble (about 32 dp). */
private val START_ASK_BELOW_TICK = 90.dp

// tag colours on top of pictures: fixed on purpose (a picture looks the same in light and dark mode); everything on a plain
// background takes its colours from Theme.kt instead
private val AMBER = Color(0xFFFFB74D)
private val GREY = Color(0xFF757575)
private val GREEN = Color(0xFF2E7D32)
private val RED = Color(0xFFC62828)
private val NEW_BLUE = Color(0xFF1565C0)        // (4.0-D) the "New" badge: over a picture, so a fixed colour

/**
 * (4.0-D) Is [c] shown as new? Not opened in the viewer or exported yet ([CutItem.isNew]), and not seen since the data loaded. An
 * exported file whose solve is gone, or a clip with no solve, is never new.
 */
fun isNewClip(c: GalleryClip, ui: GalleryUiState?): Boolean =
    c.cut.isNew && c.index >= 0 && !c.solveDeleted && c.exported == null && (ui == null || c.listKey !in ui.seenKeys)

/**
 * A video or an exported clip that is about to be moved to the phone's trash (or brought back from it). [batch] holds the exported
 * clips ticked in the Gallery's selection (3.1-E): they all go in one trash request, so Android asks only once.
 */
class PendingTrash(
    val footage: Footage?, val export: ExportedClip?, val trashing: Boolean, val batch: List<ExportedClip> = emptyList(),
    val videos: List<Footage> = emptyList()     // (4.0-E) the videos ticked on the Sessions tab, in one request too
) {
    val uriString: String get() = footage?.uri ?: export?.uri ?: ""
    val name: String get() = footage?.title ?: export?.fileName ?: if (videos.isNotEmpty()) "${videos.size} videos"
        else if (batch.size == 1) batch[0].fileName else "${batch.size} files"
}

/**
 * (4.0) What a *Clip settings* window changes: [wholeVideos] get it as their video setting (every clip follows it again); [clips] are
 * ticked clips of videos only partly ticked, changed one by one.
 */
class ClipSettingsAsk(val title: String, val wholeVideos: List<Footage>, val clips: List<GalleryClip>)

/** What the Gallery should point out after loading: a video on the Footage tab, or a clip on the Clips tab. */
private class FlashTarget(val footageId: Long?, val clip: GalleryClip?)

/** What the editor is asked to open: [uri] (null = an empty editor) and optionally the solve to jump to ([seekSec] = its stop time). */
class EditorRequest(val uri: Uri?, val seekSec: Double? = null, val atHint: Boolean = false)   // (4.0-G) atHint: seekSec is a hint's place

// ---------------------------------------------------------------------------------------
// sorting (clips can be sorted by up to three things at once: the first decides, the next one breaks ties)
// ---------------------------------------------------------------------------------------

/** One thing clips can be sorted by. "Date" means the calendar day of the session, so that sessions of the same day tie. */
enum class ClipKey(val label: String, val short: String) {
    DAY_NEWEST("Date (newest day first)", "newest day"),
    DAY_OLDEST("Date (oldest day first)", "oldest day"),
    TIME_FASTEST("Solve time (fastest first)", "fastest"),
    TIME_SLOWEST("Solve time (slowest first)", "slowest"),
    NAME("Session name A-Z", "session name"),
    ORDER("Order in the video", "video order"),
    CHECK("Needs check first", "needs check"),
    EXPORTED_FIRST("Exported first", "exported first"),
    NOT_EXPORTED_FIRST("Not exported first", "not exported first");

    companion object {
        fun parse(csv: String?): List<ClipKey> {
            val keys = (csv ?: "").split(',').mapNotNull { n -> ClipKey.entries.firstOrNull { it.name == n } }.take(3)
            return if (keys.isEmpty()) listOf(DAY_NEWEST) else keys
        }
    }
}

/** (4.0) The Sessions tab's filter (owner, 2026-11-26): how each video's scan stands. */
enum class ScanFilter(val label: String) {
    ANY("Any"),
    NOT_SCANNED("Not scanned"),          // never scanned, not waiting or being scanned, and not "Timer not found"
    NO_TIMER("Timer not found"),
    TO_CHECK("To check");                // (owner, 2026-11-27) solves to check and places where one may be missing: both need a look

    companion object {
        fun from(name: String?): ScanFilter = ScanFilter.entries.firstOrNull { it.name == name } ?: ANY
    }
}

/** (4.0-C) Which videos the Sessions tab lists (owner, 2026-11-26): a switch at its top. */
enum class FootageKind(val label: String) {
    ALL("All"),
    SESSIONS("Sessions"),
    SINGLES("Single solves");

    companion object {
        fun from(name: String?): FootageKind = FootageKind.entries.firstOrNull { it.name == name } ?: ALL
    }
}

/**
 * (4.0) Does video [f] pass the Sessions tab's scan filter? [job]: its job in the scan queue, if any; [hints]: its places to check;
 * [checks]: its solves to check (the card's "N to check" badge).
 */
fun scanFilterMatches(filter: ScanFilter, f: Footage, job: ScanJob?, hints: Int, checks: Int = 0): Boolean {
    val state = job?.state
    val noTimer = state == ScanState.NO_TIMER || (state == null && f.scanState == SCAN_NO_TIMER)
    return when (filter) {
        ScanFilter.ANY -> true
        ScanFilter.NOT_SCANNED -> !f.isSingle && f.lastScanMs == 0L && state?.isActive != true && !noTimer
        ScanFilter.NO_TIMER -> noTimer && f.cutCount == 0      // (4.1) like the badge: solves added by hand settle it
        ScanFilter.TO_CHECK -> hints > 0 || checks > 0
    }
}

/**
 * (4.0-C) A video of one solve: an old single solve (3.2-F), or any video with exactly one solve. Since 4.0 every video is scanned the
 * same way, so "single" is what the video holds, not how it was imported. The Sessions tab's switch and the Clips filter use it.
 */
fun isOneSolve(f: Footage, stats: FootageStats?): Boolean = f.isSingle || (stats?.solves ?: 0) == 1

enum class FootageSort(val label: String) {
    NEWEST("Newest first"),
    OLDEST("Oldest first"),
    NAME("Name A-Z"),
    MOST("Most solves"),
    BEST("Best time"),
    LONGEST("Longest video");

    companion object {
        fun from(name: String?): FootageSort = FootageSort.entries.firstOrNull { it.name == name } ?: NEWEST
    }
}

enum class ExportFilter(val label: String) {
    ALL("All clips"),
    EXPORTED("Exported only"),
    NOT_EXPORTED("Not exported only");

    companion object {
        fun from(name: String?): ExportFilter = ExportFilter.entries.firstOrNull { it.name == name } ?: ALL
    }
}

/** When a session was filmed (or, if the video doesn't say, when it was imported). */
fun dateOf(f: Footage): Long = if (f.dateTakenMs > 0) f.dateTakenMs else f.addedMs

/** The calendar day of a session, counted in days (local time), so all sessions of one day share the same number. */
private fun dayOf(f: Footage): Long {
    val ms = dateOf(f)
    return (ms + TimeZone.getDefault().getOffset(ms)) / 86_400_000L
}

private fun comparatorFor(key: ClipKey): Comparator<GalleryClip> = when (key) {
    ClipKey.DAY_NEWEST -> compareBy<GalleryClip> { -dayOf(it.footage) }
    ClipKey.DAY_OLDEST -> compareBy<GalleryClip> { dayOf(it.footage) }
    ClipKey.TIME_FASTEST -> compareBy<GalleryClip> { it.seconds ?: Double.MAX_VALUE }
    ClipKey.TIME_SLOWEST -> compareBy<GalleryClip>({ if (it.seconds == null) 1 else 0 }, { -(it.seconds ?: 0.0) })
    ClipKey.NAME -> compareBy<GalleryClip> { it.footage.title.lowercase() }
    ClipKey.ORDER -> compareBy<GalleryClip> { it.index }
    ClipKey.CHECK -> compareBy<GalleryClip> { if (it.needsCheck) 0 else 1 }
    ClipKey.EXPORTED_FIRST -> compareBy<GalleryClip> { if (it.exported != null) 0 else 1 }
    ClipKey.NOT_EXPORTED_FIRST -> compareBy<GalleryClip> { if (it.exported == null) 0 else 1 }
}

fun sortClips(list: List<GalleryClip>, keys: List<ClipKey>): List<GalleryClip> {
    // whatever is still tied after your choices: keep each session together, newest first, and its solves in video order
    var order: Comparator<GalleryClip> = compareBy<GalleryClip>({ -dateOf(it.footage) }, { it.footage.id }, { it.index })
    for (k in keys.reversed()) {
        order = comparatorFor(k).then(order)
    }
    return list.sortedWith(order)
}

/** What a session card shows besides its title: the best time, how many solves are on, how many need a look. */
class FootageStats(val bestText: String, val best: Double?, val solves: Int, val check: Int)

fun statsOf(clips: List<GalleryClip>): FootageStats {
    val on = clips.filter { it.cut.included && !it.solveDeleted }        // (a file whose solve was deleted is not a solve any more)
    val best = on.filter { it.seconds != null }.minByOrNull { it.seconds ?: Double.MAX_VALUE }
    return FootageStats(best?.shownTime ?: "", best?.seconds, on.size, clips.count { it.needsCheck })
}

fun sortFootage(list: List<Footage>, sort: FootageSort, stats: Map<Long, FootageStats>): List<Footage> = when (sort) {
    FootageSort.NEWEST -> list.sortedWith(compareBy<Footage>({ -dateOf(it) }, { it.id }))
    FootageSort.OLDEST -> list.sortedWith(compareBy<Footage>({ dateOf(it) }, { it.id }))
    FootageSort.NAME -> list.sortedWith(compareBy<Footage>({ it.title.lowercase() }, { it.id }))
    FootageSort.MOST -> list.sortedWith(compareBy<Footage>({ -(stats[it.id]?.solves ?: 0) }, { it.id }))
    FootageSort.BEST -> list.sortedWith(compareBy<Footage>({ stats[it.id]?.best ?: Double.MAX_VALUE }, { it.id }))
    FootageSort.LONGEST -> list.sortedWith(compareBy<Footage>({ -it.durationMs }, { it.id }))
}

// ---------------------------------------------------------------------------------------
// what the Gallery remembers about how you look at it
// ---------------------------------------------------------------------------------------

class GalleryUiState(private val prefs: SharedPreferences) {
    var tab by mutableStateOf(0)                                  // 0 = Clips, 1 = Sessions (Footage in the code)
    var refresh by mutableStateOf(0)                              // add 1 to load the data again
    var detail by mutableStateOf<GalleryClip?>(null)              // the clip the viewer was opened on (null = viewer closed)
    var detailList by mutableStateOf<List<GalleryClip>>(emptyList())   // the clips the viewer can swipe through, in the order shown
    var detailAsksStart by mutableStateOf(false)                  // (4.0) the viewer was opened by Watch them (see ClipViewer)
    var skipSeconds by mutableStateOf(prefs.getInt("skip_seconds", 5).coerceIn(1, 60))
    var autoReplay by mutableStateOf(prefs.getBoolean("auto_replay", false))   // clips in the viewer start again when they end
    var swipeHintSeen by mutableStateOf(prefs.getBoolean("swipe_hint_seen", false))
    // (4.0) "How to film" (FilmingGuide.kt) opens by itself once: on the first launch, and on the first launch after updating
    var filmingGuideSeen by mutableStateOf(prefs.getBoolean("filming_guide_seen", false))
    var openClip by mutableStateOf<Pair<Long, Double>?>(null)     // (session id, stop time) of a clip to open as soon as the data has loaded
    var selecting by mutableStateOf(false)                        // choosing clips to export (long-press a clip, or a video's Export clips...)
    var selected by mutableStateOf<Set<String>>(emptySet())       // the chosen clips (their listKey)
    var selectingVideos by mutableStateOf(false)                  // (4.0-E) ticking videos on the Sessions tab (long-press a card)
    var selectedVideos by mutableStateOf<Set<Long>>(emptySet())   // ...and the ticked ones (footage ids)
    // "you were just here": once the data has loaded, the Gallery scrolls to this video or clip and lights it up briefly
    var flashFootage by mutableStateOf<Long?>(null)               // the video the editor was just closed on (Footage tab)
    var flashClip by mutableStateOf<GalleryClip?>(null)           // the clip the viewer was just closed on (Clips tab)
    var clipsGrid by mutableStateOf(prefs.getBoolean("clips_grid", true))
    var footageGrid by mutableStateOf(prefs.getBoolean("footage_grid", true))
    var clipsColumns by mutableStateOf(prefs.getInt("clips_columns", 3).coerceIn(MIN_COLUMNS, MAX_COLUMNS))
    var footageColumns by mutableStateOf(prefs.getInt("footage_columns", 2).coerceIn(MIN_COLUMNS, MAX_COLUMNS))
    var clipKeys by mutableStateOf(ClipKey.parse(prefs.getString("clip_keys", null)))
    var footageSort by mutableStateOf(FootageSort.from(prefs.getString("footage_sort", null)))
    var footageKind by mutableStateOf(FootageKind.from(prefs.getString("footage_kind", null)))   // (4.0-C) the Sessions tab's switch
    var scanFilter by mutableStateOf(ScanFilter.from(prefs.getString("scan_filter", null)))       // (4.0) the Sessions tab's filter
    var exportFilter by mutableStateOf(ExportFilter.from(prefs.getString("export_filter", null)))
    var checkOnly by mutableStateOf(prefs.getBoolean("check_only", false))   // show only clips that need a check
    var newOnly by mutableStateOf(prefs.getBoolean("new_only", false))       // (4.0-D) show only new clips
    var seenKeys by mutableStateOf(emptySet<String>())            // (4.0-D) clips seen since the data loaded (the badge goes at once)
    // (3.2-B) show only clips with this event tag: null = any, "" = only clips that are not tagged. (4.0) The solve type's filter
    // ("category_filter") went with it: the event holds the type
    var puzzleFilter by mutableStateOf(prefs.getString("puzzle_filter", null))
    // (3.2-E) show only clips shared on this platform: null = any, "" = only clips not shared yet
    var sharedFilter by mutableStateOf(prefs.getString("shared_filter", null))
    var cubeFilter by mutableStateOf(prefs.getString("cube_filter", null))                 // (4.0-F) null = any cube, "" = not tagged
    var placeFilter by mutableStateOf(prefs.getString("place_filter", null))               // (4.0-F) null = any place, "" = not tagged
    var penaltyFilter by mutableStateOf(PenaltyFilter.from(prefs.getString("penalty_filter", null)))   // (4.0-F)
    // (4.0) only clips faster than this many seconds (null = any time; a clip with no time is left out while it is set)
    var fasterThan by mutableStateOf(prefs.getString("faster_than", null)?.toDoubleOrNull())
    var clipGroup by mutableStateOf(ClipGroup.from(prefs.getString("clip_group", null)))     // (4.0) the Clips tab's Group by
    var footageByMonth by mutableStateOf(prefs.getBoolean("footage_by_month", false))       // (4.0) the Sessions tab grouped by month
    var folded by mutableStateOf(prefs.getStringSet("folded", null)?.toSet() ?: emptySet())  // (4.0) the folded groups' keys (ListGroup.key)
    var themeMode by mutableStateOf(ThemeMode.from(prefs.getString("theme", null)))  // light, dark or as the phone (the whole app)
    // (4.0) what a newly imported video's clips start with: Settings -> Clip settings
    var newScramble by mutableStateOf(prefs.getBoolean("new_scramble", DEFAULT_INCLUDE_SCRAMBLE))
    var newBefore by mutableStateOf(prefs.getFloat("new_before", NEW_VIDEO_PAD))
    var newAfter by mutableStateOf(prefs.getFloat("new_after", NEW_VIDEO_PAD))
    // sessions switched off in the Clips tab (everything else is shown, so a new session shows up by itself)
    var hidden by mutableStateOf(
        (prefs.getString("hidden", "") ?: "").split(',').mapNotNull { it.toLongOrNull() }.toSet()
    )

    /** Opens the viewer on [clip]; swiping left and right moves through [list]. [asksStart]: from *Watch them* (see ClipViewer). */
    fun openViewer(list: List<GalleryClip>, clip: GalleryClip, asksStart: Boolean = false) {
        detailList = list
        detailAsksStart = asksStart
        detail = clip
    }

    val filterActive: Boolean get() =
        hidden.isNotEmpty() || exportFilter != ExportFilter.ALL || checkOnly || newOnly || puzzleFilter != null ||
                sharedFilter != null || cubeFilter != null || placeFilter != null || penaltyFilter != PenaltyFilter.ANY || fasterThan != null

    /** Every Clips filter off (the filter line's *Clear all*). */
    fun clearClipFilters() {
        hidden = emptySet()
        exportFilter = ExportFilter.ALL
        checkOnly = false
        newOnly = false
        puzzleFilter = null
        sharedFilter = null
        cubeFilter = null
        placeFilter = null
        penaltyFilter = PenaltyFilter.ANY
        fasterThan = null
        save()
    }

    /** Remember the view, sort and filter choices for the next time the app opens. */
    fun save() {
        prefs.edit()
            .putBoolean("clips_grid", clipsGrid)
            .putBoolean("footage_grid", footageGrid)
            .putInt("clips_columns", clipsColumns)
            .putInt("footage_columns", footageColumns)
            .putString("clip_keys", clipKeys.joinToString(",") { it.name })
            .putString("footage_sort", footageSort.name)
            .putString("footage_kind", footageKind.name)
            .putString("scan_filter", scanFilter.name)
            .putString("export_filter", exportFilter.name)
            .putBoolean("check_only", checkOnly)
            .putBoolean("new_only", newOnly)
            .putString("puzzle_filter", puzzleFilter)          // (null removes the key: any tag)
            .remove("category_filter")                         // (before 4.0: the solve type's filter)
            .putString("shared_filter", sharedFilter)
            .putString("cube_filter", cubeFilter)
            .putBoolean("new_scramble", newScramble)
            .putFloat("new_before", newBefore)
            .putFloat("new_after", newAfter)
            .putString("place_filter", placeFilter)
            .putString("penalty_filter", penaltyFilter.name)
            .putString("faster_than", fasterThan?.toString())
            .putString("clip_group", clipGroup.name)
            .putBoolean("footage_by_month", footageByMonth)
            .putStringSet("folded", HashSet(folded))
            .putString("theme", themeMode.name)
            .putString("hidden", hidden.joinToString(","))
            .putInt("skip_seconds", skipSeconds)
            .putBoolean("auto_replay", autoReplay)
            .putBoolean("swipe_hint_seen", swipeHintSeen)
            .putBoolean("filming_guide_seen", filmingGuideSeen)
            .apply()
    }
}

/**
 * The activity a composable runs in (the screen is wrapped in other contexts on some phones). The one place this is worked out: the
 * Gallery, the editor and the theme all use it.
 */
fun Context.findActivity(): ComponentActivity? {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is ComponentActivity) return c
        c = c.baseContext
    }
    return null
}

/**
 * Pinch with two fingers to change the number of grid columns: fingers apart = bigger pictures (fewer columns), fingers together =
 * smaller pictures (more columns). It only reacts to two fingers; one finger still scrolls and taps as usual.
 * [onStep] is called with -1 (fewer columns) or +1 (more columns) each time the fingers have moved far enough. [onScale] follows the
 * fingers (1 = no change) so the grid can grow or shrink under them, and [onEnd] is called when they lift.
 */
private fun Modifier.pinchColumns(onStep: (Int) -> Unit, onScale: (Float) -> Unit, onEnd: () -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var lastDistance = 0f
        var accumulated = 1f
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val pressed = event.changes.filter { it.pressed }
            if (pressed.size >= 2) {
                val distance = (pressed[0].position - pressed[1].position).getDistance()
                if (lastDistance > 0f && distance > 0f) {
                    accumulated *= distance / lastDistance
                    if (accumulated > 1.3f) {
                        onStep(-1)
                        accumulated = 1f
                    } else if (accumulated < 0.77f) {
                        onStep(1)
                        accumulated = 1f
                    }
                    onScale(accumulated.coerceIn(0.8f, 1.25f))
                }
                lastDistance = distance
                event.changes.forEach { it.consume() }
            } else {
                lastDistance = 0f
                accumulated = 1f
            }
        } while (event.changes.any { it.pressed })
        onEnd()
    }
}

/** What a hold-and-drag selection is doing right now. Kept outside the screen state, because it changes with every finger move. */
private class DragSelect {
    var longPressed = false              // a long-press is in progress: the tap that Android sends when the finger lifts is ignored
    var anchor = -1                      // the clip (index in the shown list) the long-press landed on; -1 = not dragging
    var last = -1                        // the clip the finger is over now
    var ticking = true                   // true = the drag ticks clips; false = it unticks them (it started on a ticked clip)
    var base: Set<String> = emptySet()   // the ticked clips from before the drag
    var baseIds: Set<Long> = emptySet()  // (4.0) the same for videos on the Sessions tab
    var finger = Offset.Zero             // where the finger is, in the list's own coordinates
}

/**
 * Hold a clip, then drag over others to tick (or untick) all of them at once, like the phone's own gallery. Put on the list or grid
 * itself, not on the clips, so the drag can go on from one clip to the next. [indexAt] says which clip is under a point (null = none);
 * [onStart] gets the clip the long-press landed on and returns false if it can't be ticked (then the drag does nothing); [onOver]
 * gets the clip the finger has moved onto; [onSpeed] gets how fast to scroll (pixels per step; 0 = stop) while the finger is near
 * the top or bottom edge; [onEnd] is called when the finger lifts. [key] restarts the gesture when the list changes.
 */
private fun Modifier.dragToSelect(
    key: Any?,
    drag: DragSelect,
    indexAt: (Offset) -> Int?,
    viewportHeight: () -> Int,
    onStart: (Int) -> Boolean,
    onOver: (Int) -> Unit,
    onSpeed: (Float) -> Unit,
    onEnd: () -> Unit
): Modifier = pointerInput(key) {
    val edge = 72.dp.toPx()
    fun finish() {
        drag.anchor = -1
        drag.longPressed = false
        onSpeed(0f)
        onEnd()
    }
    detectDragGesturesAfterLongPress(
        onDragStart = { pos ->
            drag.longPressed = true
            drag.finger = pos
            val i = indexAt(pos)
            if (i == null || !onStart(i)) drag.anchor = -1
        },
        onDrag = { change, _ ->
            if (drag.anchor >= 0) {
                change.consume()
                drag.finger = change.position
                val y = change.position.y
                val h = viewportHeight().toFloat()
                onSpeed(
                    when {
                        y > h - edge -> ((y - (h - edge)) / edge * 24f).coerceAtMost(24f)
                        y < edge -> -((edge - y) / edge * 24f).coerceAtMost(24f)
                        else -> 0f
                    }
                )
                val i = indexAt(change.position)
                if (i != null && i != drag.last) onOver(i)
            }
        },
        onDragEnd = { finish() },
        onDragCancel = { finish() }
    )
}

/** True when [row] is an item that [match]es, or the heading of a group holding one. */
private fun <T> groupHas(row: GroupRow<T>, match: (T) -> Boolean): Boolean = when (row) {
    is GroupRow.Heading -> row.group.items.any(match)
    is GroupRow.Item -> match(row.item)
}

/** (4.0) Opens the folded group that holds an item that [match]es: the Gallery is about to point at it (after the viewer or the editor). */
private fun <T> unfoldGroupOf(rows: List<GroupRow<T>>, ui: GalleryUiState, match: (T) -> Boolean) {
    val h = rows.firstOrNull { it is GroupRow.Heading && it.folded && it.group.items.any(match) } as? GroupRow.Heading ?: return
    ui.folded = ui.folded - h.group.key
    ui.save()
}

/**
 * The row of the first item that [match]es in the rows [rows] gives, or null. Waits up to about half a second for it, because a group
 * that was just opened shows its items only at the next frame.
 */
private suspend fun <T> awaitRow(rows: () -> List<GroupRow<T>>, match: (T) -> Boolean): Int? {
    var tries = 0
    while (true) {
        val i = rows().indexOfFirst { it is GroupRow.Item && match(it.item) }
        if (i >= 0) return i
        if (tries++ >= 30) return null
        delay(16)
    }
}

/**
 * Makes sure item [index] of a grid is fully on screen. If it has to scroll, the item ends up roughly in the middle. Waits (up to about a
 * second) for the grid to be laid out first, because it may only just have appeared.
 */
private suspend fun revealGridItem(state: LazyGridState, index: Int) {
    var tries = 0
    while (state.layoutInfo.totalItemsCount <= index && tries < 60) {
        delay(16)
        tries++
    }
    if (state.layoutInfo.totalItemsCount <= index) return
    val before = state.layoutInfo
    val seen = before.visibleItemsInfo.firstOrNull { it.index == index }
    if (seen != null && seen.offset.y >= before.viewportStartOffset && seen.offset.y + seen.size.height <= before.viewportEndOffset) return
    state.scrollToItem(index)
    tries = 0
    while (state.layoutInfo.visibleItemsInfo.none { it.index == index } && tries < 10) {
        delay(16)
        tries++
    }
    val info = state.layoutInfo
    val item = info.visibleItemsInfo.firstOrNull { it.index == index } ?: return
    // scrollToItem puts the item's row at the top: move it down to the middle (the grid stops by itself at its start)
    val shift = (info.viewportEndOffset - info.viewportStartOffset - item.size.height) / 2f - (item.offset.y - info.viewportStartOffset)
    if (shift > 1f) state.scrollBy(-shift)
}

/** The same as [revealGridItem], for a list. */
private suspend fun revealListItem(state: LazyListState, index: Int) {
    var tries = 0
    while (state.layoutInfo.totalItemsCount <= index && tries < 60) {
        delay(16)
        tries++
    }
    if (state.layoutInfo.totalItemsCount <= index) return
    val before = state.layoutInfo
    val seen = before.visibleItemsInfo.firstOrNull { it.index == index }
    if (seen != null && seen.offset >= before.viewportStartOffset && seen.offset + seen.size <= before.viewportEndOffset) return
    state.scrollToItem(index)
    tries = 0
    while (state.layoutInfo.visibleItemsInfo.none { it.index == index } && tries < 10) {
        delay(16)
        tries++
    }
    val info = state.layoutInfo
    val item = info.visibleItemsInfo.firstOrNull { it.index == index } ?: return
    val shift = (info.viewportEndOffset - info.viewportStartOffset - item.size) / 2f - (item.offset - info.viewportStartOffset)
    if (shift > 1f) state.scrollBy(-shift)
}

// ---------------------------------------------------------------------------------------
// small pieces
// ---------------------------------------------------------------------------------------

/**
 * (4.0) A group's heading on the Clips or Sessions tab: an arrow, its [title], then [detail]. Tapping it folds or opens the group
 * ([onClick]); a folded group shows only this line. [select]: while ticking, the group's *Select all* (GroupSelect), at the right.
 */
@Composable
private fun GroupHeading(
    title: String, detail: String, folded: Boolean, modifier: Modifier = Modifier, select: GroupSelect? = null, onClick: () -> Unit
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(if (folded) "\u25B6" else "\u25BC", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(8.dp))
        Text(
            title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
        )
        Text(
            " \u00B7 $detail", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        if (select != null) {
            Spacer(Modifier.weight(1f))
            TextButton(
                onClick = select.onClick, enabled = select.enabled,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.height(28.dp)
            ) { Text(if (select.allOn) "Unselect" else "Select all", style = MaterialTheme.typography.labelMedium, maxLines = 1) }
        }
    }
}

/**
 * (4.0, owner 2026-11-30) A group heading's *Select all* while ticking: it ticks every item of the group that can be ticked, also in a
 * folded group (its heading says how many). [allOn]: they all are, and it says *Unselect*. [enabled] false when none can be ticked.
 */
private class GroupSelect(val allOn: Boolean, val enabled: Boolean, val onClick: () -> Unit)

/** (4.0) The heading of a group of clips: "3x3 · 42 clips · best 8.91". */
@Composable
private fun ClipGroupHeading(row: GroupRow.Heading<GalleryClip>, modifier: Modifier = Modifier, select: GroupSelect? = null, onClick: () -> Unit) {
    val items = row.group.items
    val best = items.filter { it.seconds != null }.minByOrNull { it.seconds ?: Double.MAX_VALUE }
    val detail = clipsText(items.size, "clip") + if (best != null) " \u00B7 best ${best.shownTime}" else ""
    GroupHeading(row.group.title, detail, row.folded, modifier, select, onClick)
}

/** (4.0) The heading of a month on the Sessions tab: "November 2026 · 14 sessions". */
@Composable
private fun VideoGroupHeading(row: GroupRow.Heading<Footage>, modifier: Modifier = Modifier, select: GroupSelect? = null, onClick: () -> Unit) {
    val n = row.group.items.size
    GroupHeading(row.group.title, if (n == 1) "1 session" else "$n sessions", row.folded, modifier, select, onClick)
}

@Composable
private fun Badge(text: String, background: Color, textColor: Color = Color.White, modifier: Modifier = Modifier) {
    Text(
        text,
        color = textColor,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        modifier = modifier
            .background(background, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

/**
 * Can this clip be exported? Only solves whose original video is here and that have a clip of their own. (3.2-F) An untrimmed single
 * solve is the whole file already, so it needs no export.
 */
private fun exportable(c: GalleryClip, openable: Map<Long, Boolean>): Boolean =
    !c.exportOnly && c.index >= 0 && !c.noClip && openable[c.footage.id] == true && (!c.footage.isSingle || c.footage.isTrimmed)

/**
 * Can this clip be ticked? Every clip that can be exported, and (3.1-E) every clip with an exported file, so the bin can delete it.
 * That includes *Export only* and *Solve deleted* clips: Export skips them.
 */
private fun selectable(c: GalleryClip, openable: Map<Long, Boolean>): Boolean =
    exportable(c, openable) || c.exported != null

private fun notSelectableReason(c: GalleryClip, openable: Map<Long, Boolean>): String = when {
    c.noClip -> "This solve is too close to the one before. Fix it in the editor first."
    openable[c.footage.id] != true -> "This clip's original video is missing, so it can't be exported again."
    c.footage.isSingle && !c.footage.isTrimmed -> "This clip is the whole video file, so it needs no export."
    else -> "This clip can't be ticked."
}

/** The round selection mark: an empty ring, or a filled circle with a tick. */
@Composable
private fun SelectMark(selected: Boolean, size: Dp) {
    val fill = MaterialTheme.colorScheme.primary
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val r = w / 2f
        val c = Offset(w / 2f, h / 2f)
        if (selected) {
            drawCircle(fill, r, c)
            val tick = Path().apply {
                moveTo(w * 0.28f, h * 0.52f)
                lineTo(w * 0.44f, h * 0.68f)
                lineTo(w * 0.74f, h * 0.36f)
            }
            drawPath(tick, Color.White, style = Stroke(width = w * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        } else {
            drawCircle(Color(0x55000000), r, c)
            drawCircle(Color.White, r - w * 0.06f, c, style = Stroke(width = w * 0.09f))
        }
    }
}

/** Two diagonal arrows pointing outwards: "watch this full screen". */
@Composable
private fun ExpandIcon(size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.11f
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(Color.White, Offset(w * x1, h * y1), Offset(w * x2, h * y2), strokeWidth = sw, cap = StrokeCap.Round)
        line(0.56f, 0.44f, 0.80f, 0.20f)       // up and right
        line(0.56f, 0.20f, 0.80f, 0.20f)
        line(0.80f, 0.20f, 0.80f, 0.44f)
        line(0.44f, 0.56f, 0.20f, 0.80f)       // down and left
        line(0.20f, 0.56f, 0.20f, 0.80f)
        line(0.20f, 0.80f, 0.44f, 0.80f)
    }
}

@Composable
private fun PreviewButton(size: Dp, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x99000000))
            .clickable(onClick = onClick)
            .padding(size / 5)
    ) {
        ExpandIcon(size)
    }
}

/** What exporting the chosen solves of one session did. [files]: (4.1) each new file's link, by the stop of its solve (for Share). */
private class BatchResult(val made: Int, val skipped: Int, val problems: List<String>, val files: Map<Double, String> = emptyMap())

/**
 * Exports the chosen solves of one session ([indices] = their positions in the session) with the same maths as every other export, using
 * the cuts as they are saved right now (so scramble choices made while selecting count), and remembers the new files. Runs on a
 * background thread; [onClip] is told how many of this session's clips are done.
 */
private fun exportFromSession(context: Context, f: Footage, indices: Set<Int>, onClip: (Int) -> Unit): BatchResult {
    val cuts = SessionStore.loadCuts(context, f.id)
    val clips = clipsFor(f, cuts).filter { it.cutIndex in indices }
    // (3.2-B) each file is named with its clip's tag: its own, else the video's
    val tagOf = { c: Clip -> cuts.getOrNull(c.cutIndex)?.let { resolveTag(it.puzzle, f.puzzle) } ?: "" }
    val result = ClipExporter.export(context, Uri.parse(f.uri), clips, f.title, tagOf) { i, _ -> onClip(i) }
    val now = System.currentTimeMillis()
    val records = result.files.mapNotNull { ef ->
        val cut = cuts.getOrNull(ef.clip.cutIndex)
        if (cut == null) null else ExportedClip(0L, f.id, cut.stopSec, cut.timeText, ef.uri, ef.fileName, max(0.0, cut.stopSec - ef.startSec), now)
    }
    if (records.isNotEmpty()) SessionStore.recordExports(context, f.id, records)
    return BatchResult(result.done, indices.size - clips.size, result.failed, records.associate { it.stopSec to it.uri })
}

/** (3.2-C) The time on a card, with its penalty ("13.263 (+2)", "DNF(11.263)"); "?" when unknown. */
private fun timeBadgeText(clip: GalleryClip): String = clip.shownTime.ifEmpty { "?" }

/** Where the picture of a clip comes from: the exported file when the video is gone, else the video (null = nothing to take it from). */
private fun clipPictureUri(clip: GalleryClip, openable: Map<Long, Boolean>): Uri? = when {
    clip.exportOnly -> clip.exported?.let { Uri.parse(it.uri) }
    openable[clip.footage.id] == true -> Uri.parse(clip.footage.uri)
    else -> null
}

private fun clipPictureKey(clip: GalleryClip): String =
    if (clip.exportOnly && clip.exported != null) "x_${clip.exported.id}" else "c_${clip.key}"

private fun clipPictureMs(clip: GalleryClip): Long = when {
    clip.exportOnly && clip.exported != null -> Math.round(clip.exported.offsetSec * 1000.0)
    // (3.2-F) a single solve stops at the very end of its clip, where there may be no picture: a moment before it
    clip.footage.isSingle -> Math.round(max(singleRange(clip.footage).first, clip.cut.stopSec - 0.5) * 1000.0)
    else -> Math.round(clip.cut.stopSec * 1000.0)
}

/** "You were just here": a blue glow and border over a picture cell. [level] goes from 0 (nothing) to 1 (full). */
@Composable
private fun FlashOverlay(level: Float) {
    if (level <= 0f) return
    val blue = MaterialTheme.colorScheme.primary
    Box(
        Modifier
            .fillMaxSize()
            .background(blue.copy(alpha = 0.22f * level))
            .border(3.dp, blue.copy(alpha = level), RoundedCornerShape(10.dp))
    )
}

/** The same "you were just here" light for a list row: a blue tint and border behind the row. */
private fun Modifier.flashRow(level: Float, blue: Color): Modifier =
    if (level <= 0f) this
    else this
        .background(blue.copy(alpha = 0.18f * level), RoundedCornerShape(8.dp))
        .border(2.dp, blue.copy(alpha = level), RoundedCornerShape(8.dp))

/**
 * One solve as a picture, with its time at the lower right (just above "Solve N of M", clear of the tags at the upper left).
 * [columns] tells how crowded the grid is, so small cells show less text.
 * While clips are being chosen ([selecting]) the cell shows its selection mark and a button to watch it full screen ([onPreview]).
 * A long-press is not handled here but by the list around it (dragToSelect), so a drag can go on over the next clips.
 */
@Composable
private fun ClipCell(
    clip: GalleryClip, openable: Map<Long, Boolean>, columns: Int, selecting: Boolean, selected: Boolean, modifier: Modifier = Modifier,
    highlight: Float = 0f, isNew: Boolean = false, onPreview: () -> Unit, onClick: () -> Unit
) {
    val canPick = selectable(clip, openable)
    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(THUMB_ASPECT)
            .clip(RoundedCornerShape(10.dp))
            .then(if (selecting && selected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp)) else Modifier)
            .clickable(onClick = onClick)
    ) {
        Thumb(clipPictureKey(clip), clipPictureUri(clip, openable), clipPictureMs(clip), Modifier.fillMaxSize())
        if (!clip.cut.included || (selecting && !canPick)) Box(Modifier.fillMaxSize().background(Color(0x88000000)))
        if (columns <= 4) {
            Column(Modifier.align(Alignment.TopStart).padding(6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                if (selecting && canPick) SelectMark(selected, 24.dp)
                // the clip itself still works (it plays from its exported file), so this tag is not red
                if (clip.solveDeleted) {
                    Badge("Exported", GREEN)
                    Badge("Solve deleted", GREY)
                } else if (clip.exportOnly) Badge("Export only", GREEN)
                else if (clip.exported != null) Badge("Exported", GREEN)
                if (clip.needsCheck) Badge("Check", AMBER, Color.Black)
                if (isNew) Badge("New", NEW_BLUE)
                if (!clip.cut.included) Badge("Left over", GREY)
                // (3.2-F) only a single solve shows without its video and without a file
                if (!clip.exportOnly && clip.exported == null && openable[clip.footage.id] != true) {
                    Badge(if (clip.footage.trashedMs > 0) "In trash" else "Video missing", RED)
                }
            }
        } else if (selecting && canPick) {
            Box(Modifier.align(Alignment.TopStart).padding(3.dp)) { SelectMark(selected, 16.dp) }
        } else if (clip.exported != null) {
            // very small cells: just a green corner mark for "exported"
            Box(Modifier.align(Alignment.TopStart).padding(3.dp).size(10.dp).background(GREEN, RoundedCornerShape(5.dp)))
        }
        // the event's logo in the top-right corner (not on the smallest cells)
        if (columns <= 4) PuzzleBadge(clip.puzzle, if (columns >= 4) 20.dp else 24.dp, Modifier.align(Alignment.TopEnd).padding(6.dp))
        if (columns <= 4) {
            Column(Modifier.align(Alignment.BottomStart).fillMaxWidth()) {
                // the solve time, at the right just above the "Solve N of M" band
                Badge(
                    timeBadgeText(clip), Color(0xCC000000),
                    modifier = Modifier.align(Alignment.End).padding(end = 6.dp, bottom = if (selecting) 8.dp else 4.dp)
                )
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(Color(0x99000000))
                        .padding(start = 6.dp, top = 3.dp, bottom = 3.dp, end = if (selecting) 34.dp else 6.dp)
                ) {
                    Text(
                        clip.placeText,
                        style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1
                    )
                    if (columns <= 3) {
                        Text(
                            clip.footage.title, style = MaterialTheme.typography.labelSmall, color = Color(0xFFDDDDDD),
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        // (3.2-B) the event tag, then where it was shared, on one line
                        val extra = listOf(clip.tagText, clip.sharedList.joinToString(", ")).filter { it.isNotEmpty() }
                        if (extra.isNotEmpty()) {
                            Text(
                                extra.joinToString(" \u00B7 "), style = MaterialTheme.typography.labelSmall, color = Color(0xFF90CAF9),
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        } else {
            // very small cells have no band: the time sits in the lower right corner (above the preview button while choosing)
            Badge(
                timeBadgeText(clip), Color(0xCC000000),
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 3.dp, bottom = if (selecting) 24.dp else 3.dp)
            )
        }
        if (selecting) {
            PreviewButton(if (columns >= 5) 14.dp else 18.dp, Modifier.align(Alignment.BottomEnd).padding(4.dp), onPreview)
        }
        FlashOverlay(highlight)
    }
}

/**
 * One solve as a list row: small picture, title, a line about where it comes from, and its time. While choosing: mark and preview.
 * A long-press is handled by the list around it (dragToSelect), like in the grid.
 */
@Composable
private fun ClipRow(
    clip: GalleryClip, openable: Map<Long, Boolean>, selecting: Boolean, selected: Boolean,
    highlight: Float = 0f, isNew: Boolean = false, onPreview: () -> Unit, onClick: () -> Unit
) {
    val canPick = selectable(clip, openable)
    Row(
        Modifier
            .fillMaxWidth()
            .flashRow(highlight, MaterialTheme.colorScheme.primary)
            .clickable(onClick = onClick)
            .alpha(if (selecting && !canPick) 0.45f else 1f)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selecting) {
            Box(Modifier.width(34.dp), contentAlignment = Alignment.Center) { if (canPick) SelectMark(selected, 24.dp) }
        }
        Box {
            Thumb(
                clipPictureKey(clip), clipPictureUri(clip, openable), clipPictureMs(clip),
                Modifier.width(60.dp).aspectRatio(THUMB_ASPECT).clip(RoundedCornerShape(8.dp))
            )
            PuzzleBadge(clip.puzzle, 18.dp, Modifier.align(Alignment.TopEnd).padding(3.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(clip.title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                (if (isNew) "New  |  " else "") + formatDate(dateOf(clip.footage)) +
                        (if (clip.index >= 0) "  |  " + clip.placeText else "") +
                        (if (clip.tagText.isNotEmpty()) "  |  " + clip.tagText else "") +
                        (if (clip.solveDeleted) "  |  exported, solve deleted" else if (clip.exportOnly) "  |  export only (raw video gone)" else if (clip.exported != null) "  |  exported" else "  |  not exported") +
                        (if (!clip.cut.included) "  |  left over" else "") +
                        (if (clip.needsCheck) "  |  check" else "") +
                        (if (clip.sharedList.isNotEmpty()) "  |  " + clip.sharedList.joinToString(", ") else ""),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            timeBadgeText(clip),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (clip.needsCheck) AppColors.check else MaterialTheme.colorScheme.onSurface
        )
        if (selecting) {
            Spacer(Modifier.width(8.dp))
            PreviewButton(20.dp, onClick = onPreview)
        }
    }
}

private fun footageThumbKey(f: Footage): String = "f_${f.id}"

/**
 * (4.0-C) What a video's card says about its scan in the background, and whether that needs the user (amber), or null: "Waiting to
 * scan", "Finding solves 40%", "Timer not found", "Choose the timer". The queue's job wins over the saved mark, which may be older.
 */
@Composable
private fun scanBadgeText(f: Footage): Pair<String, Boolean>? {
    val job = AnalysisQueue.jobOf(f.id)
    val state = job?.state
    return when {
        state == ScanState.WAITING -> Pair("Waiting to scan", false)
        state == ScanState.SCANNING -> Pair("Finding solves ${(job.done * 100).toInt()}%", false)
        // (4.0-H) once solves were added by hand, "not found" is no longer news
        (state == ScanState.NO_TIMER || (state == null && f.scanState == SCAN_NO_TIMER)) && f.cutCount == 0 -> Pair("Timer not found", true)
        state == ScanState.ASKS || (state == null && f.scanState == SCAN_ASKS) -> Pair("Choose the timer", true)
        else -> null
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FootageCell(
    f: Footage, stats: FootageStats?, openable: Boolean, hidden: Boolean, columns: Int, modifier: Modifier = Modifier,
    highlight: Float = 0f, selecting: Boolean = false, selected: Boolean = false, onLongClick: (() -> Unit)? = null,
    hintCount: Int = 0, onHints: () -> Unit = { }, onMenu: () -> Unit, onClick: () -> Unit
) {
    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(THUMB_ASPECT)
            .clip(RoundedCornerShape(10.dp))
            .then(if (selecting && selected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp)) else Modifier)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Thumb(footageThumbKey(f), if (openable) Uri.parse(f.uri) else null, f.durationMs / 10, Modifier.fillMaxSize())
        if (hidden) Box(Modifier.fillMaxSize().background(Color(0x66000000)))
        Column(
            Modifier.align(Alignment.TopEnd).padding(if (columns >= 5) 3.dp else 6.dp),
            horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Badge(if (openable) clipsText(stats?.solves ?: 0, "solve") else "${stats?.solves ?: 0} exported", Color(0xCC000000))
            // the video's event logo, under the count (not on the smallest cells)
            if (columns <= 4) PuzzleBadge(f.puzzle, if (columns >= 4) 20.dp else 24.dp)
        }
        if (columns <= 4) {
            Column(Modifier.align(Alignment.TopStart).padding(6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                if (selecting) SelectMark(selected, 24.dp)
                if (f.trashedMs > 0) Badge("In trash", RED) else if (!openable) Badge("Video deleted", RED)
                if ((stats?.check ?: 0) > 0) Badge("${stats?.check} to check", AMBER, Color.Black)
                val scan = scanBadgeText(f)
                if (scan != null) Badge(scan.first, if (scan.second) AMBER else GREY, if (scan.second) Color.Black else Color.White)
                else if (f.lastScanMs == 0L && f.cutCount == 0) Badge("Not scanned", GREY)
                // (4.0-G) where a solve may be missing: tap it to see them
                if (hintCount > 0) Badge(placesToCheckText(hintCount), AMBER, Color.Black, Modifier.clickable(onClick = onHints))
                if (hidden) Badge("Not shown in Clips", GREY)
            }
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Color(0x99000000))
                    .padding(start = 6.dp, top = 3.dp, bottom = 3.dp, end = 38.dp)
            ) {
                Text(f.title, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (columns <= 3) {
                    Text(
                        formatDate(dateOf(f)) + "  |  " + formatTime(f.durationMs) +
                                f.puzzle.let { if (it.isEmpty()) "" else "  |  $it" },
                        style = MaterialTheme.typography.labelSmall, color = Color(0xFFDDDDDD), maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        // (4.0) this video's own scan, as a thin bar along the top of its picture (the Gallery's bar shows the whole batch)
        val job = AnalysisQueue.jobOf(f.id)
        if (job?.state == ScanState.SCANNING) {
            LinearProgressIndicator(progress = { job.done }, modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().height(4.dp))
        }
        FlashOverlay(highlight)
        MoreButton(if (columns >= 5) 22.dp else 30.dp, Modifier.align(Alignment.BottomEnd).padding(4.dp), onMenu)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FootageRow(
    f: Footage, stats: FootageStats?, openable: Boolean, hidden: Boolean, highlight: Float = 0f,
    selecting: Boolean = false, selected: Boolean = false, onLongClick: (() -> Unit)? = null,
    hintCount: Int = 0, onHints: () -> Unit = { }, onMenu: () -> Unit, onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .flashRow(highlight, MaterialTheme.colorScheme.primary)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selecting) {
            Box(Modifier.width(34.dp), contentAlignment = Alignment.Center) { SelectMark(selected, 24.dp) }
        }
        Box {
            Thumb(
                footageThumbKey(f), if (openable) Uri.parse(f.uri) else null, f.durationMs / 10,
                Modifier.width(60.dp).aspectRatio(THUMB_ASPECT).clip(RoundedCornerShape(8.dp))
            )
            PuzzleBadge(f.puzzle, 18.dp, Modifier.align(Alignment.TopEnd).padding(3.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(f.title, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                formatDate(dateOf(f)) + "  |  " + formatTime(f.durationMs) + "  |  " + (if (openable) clipsText(stats?.solves ?: 0, "solve") else "${stats?.solves ?: 0} exported") +
                        f.puzzle.let { if (it.isEmpty()) "" else "  |  $it" } +
                        (if (stats?.best != null) "  |  best ${stats.bestText}" else "") +
                        (if ((stats?.check ?: 0) > 0) "  |  ${stats?.check} to check" else "") +
                        (if (f.trashedMs > 0) "  |  in trash" else if (!openable) "  |  video deleted" else "") +
                        (scanBadgeText(f)?.let { "  |  " + it.first.lowercase() } ?: if (f.lastScanMs == 0L && f.cutCount == 0) "  |  not scanned" else "") +
                        (if (hidden) "  |  not shown in Clips" else ""),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2
            )
            // (4.0) this video's own scan
            val job = AnalysisQueue.jobOf(f.id)
            if (job?.state == ScanState.SCANNING) {
                LinearProgressIndicator(progress = { job.done }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(3.dp))
            }
        }
        if (hintCount > 0) TextButton(onClick = onHints) { Text(placesToCheckText(hintCount), color = AppColors.check, style = MaterialTheme.typography.labelMedium) }
        Spacer(Modifier.width(6.dp))
        MoreButton(30.dp, onClick = onMenu)
    }
}

/**
 * (4.0) A red outlined button with the bin: the first step of a delete (its warning comes next). When it can't delete ([active] false)
 * it is grey but still answers a tap, so [onClick] can say why, like the viewer's *Delete file*.
 */
@Composable
private fun DeleteOutlinedButton(label: String, active: Boolean, modifier: Modifier = Modifier, bin: Boolean = true, onClick: () -> Unit) {
    val color = if (active) AppColors.danger else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    OutlinedButton(
        onClick = onClick, modifier = modifier,
        border = androidx.compose.foundation.BorderStroke(1.dp, color),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color)
    ) {
        if (bin) {
            TrashIcon(color, 18.dp)
            Spacer(Modifier.width(6.dp))
        }
        Text(label, maxLines = 1)
    }
}

/** The round "more options" button with three dots, shown over a footage picture. */
@Composable
private fun MoreButton(size: Dp, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(50))
            .background(Color(0x99000000))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(size * 0.6f)) {
            val r = this.size.width * 0.09f
            for (k in 0..2) drawCircle(Color.White, r, Offset(this.size.width / 2f, this.size.height * (0.2f + 0.3f * k)))
        }
    }
}

/** A button that opens a menu of sort choices (used for the Footage tab). */
@Composable
private fun <T> SortMenu(
    current: String, options: List<Pair<T, String>>, padding: PaddingValues = ButtonDefaults.ContentPadding,
    toggle: String? = null, toggleOn: Boolean = false, onToggle: () -> Unit = {}, onPick: (T) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }, contentPadding = padding) { Text("Sort  \u25BE") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for ((value, label) in options) {
                DropdownMenuItem(text = { Text(if (label == current) "\u2713 $label" else label) }, onClick = { open = false; onPick(value) })
            }
            // (4.0) a switch below the choices: the Sessions tab's "Group by month"
            if (toggle != null) {
                HorizontalDivider()
                DropdownMenuItem(text = { Text(if (toggleOn) "\u2713 $toggle" else toggle) }, onClick = { open = false; onToggle() })
            }
        }
    }
}

/** (4.0) The sort window's first line: "Group by" with None, Session, Event or Time. */
@Composable
private fun GroupPicker(current: ClipGroup, onPick: (ClipGroup) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Group by", Modifier.width(72.dp), style = MaterialTheme.typography.bodyMedium)
        Box {
            OutlinedButton(onClick = { open = true }) { Text(current.label + "  \u25BE", maxLines = 1) }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                for (g in ClipGroup.entries) DropdownMenuItem(text = { Text(g.label) }, onClick = { open = false; onPick(g) })
            }
        }
    }
}

/** One line of the sort window: "Sort by" / "Then by" with a menu of things to sort by. */
@Composable
private fun LevelPicker(title: String, current: ClipKey?, allowNone: Boolean, enabled: Boolean, onPick: (ClipKey?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.width(72.dp), style = MaterialTheme.typography.bodyMedium)
        Box {
            OutlinedButton(onClick = { open = true }, enabled = enabled) {
                Text((current?.label ?: "(none)") + "  \u25BE", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                if (allowNone) DropdownMenuItem(text = { Text("(none)") }, onClick = { open = false; onPick(null) })
                for (k in ClipKey.entries) {
                    DropdownMenuItem(text = { Text(k.label) }, onClick = { open = false; onPick(k) })
                }
            }
        }
    }
}

/**
 * (4.0) The Filter window's time line: "Faster than [10] s". Empty = any time. [current] is the saved number; a typed one that isn't a
 * number above 0 is ignored (the filter stays as it was).
 */
@Composable
private fun FasterThanField(current: Double?, onChange: (Double?) -> Unit) {
    var text by remember { mutableStateOf(current?.let { formatSeconds(it) } ?: "") }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Faster than", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.width(8.dp))
        OutlinedTextField(
            value = text,
            onValueChange = { t ->
                text = t.filter { it.isDigit() || it == '.' || it == ',' }.take(6)
                val v = text.replace(',', '.').toDoubleOrNull()
                if (text.isEmpty()) onChange(null) else if (v != null && v > 0) onChange(v)
            },
            singleLine = true,
            placeholder = { Text("any") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.width(96.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text("s", style = MaterialTheme.typography.bodyMedium)
    }
}

/** "10" for 10.0, "9.5" for 9.5: the time filter's number as typed. */
private fun formatSeconds(v: Double): String = if (v == Math.floor(v)) v.toLong().toString() else v.toString()

/** How tall a filter chip's touch area is: smaller than Material's 48 dp so every filter fits on one screen (the chip is 32 dp). */
private val FILTER_CHIP_TOUCH = 40.dp

/** One part of the Filter window: its name, then its choices as one wrapping row of chips (the chosen one is blue). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> FilterChips(label: String, options: List<Pair<T, String>>, current: T, onPick: (T) -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge)
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides FILTER_CHIP_TOUCH) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for ((value, text) in options) ChoiceChip(text, current == value) { onPick(value) }
            }
        }
    }
}

/**
 * (3.2-B) One tag part of the Filter window (Event, Cube, Place): Any, each tag some clip has ([values], the clips' resolved tags, ordered
 * by [known]), and Not tagged when some clip has none. [current]: null = any, "" = not tagged. A chosen tag no clip has any more
 * still shows, so it can be switched off.
 */
@Composable
private fun TagFilterSection(label: String, values: List<String>, known: List<String>, current: String?, onPick: (String?) -> Unit) {
    val options: List<String?> = buildList {
        add(null)
        addAll(orderTags(values + listOfNotNull(current), known))
        if (values.any { it.isEmpty() } || current == "") add("")
    }
    FilterChips(label, options.map { it to (when (it) { null -> "Any"; "" -> "Not tagged"; else -> it }) }, current, onPick)
}

/** One active filter on the Clips tab, shown as a small rounded chip with a cross. Tapping it removes that filter. */
@Composable
private fun ActiveFilterChip(label: String, onClear: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(onClick = onClear)
            .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 220.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text("\u2715", color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.labelLarge)
    }
}

/** The About window (author credit and licence notice; the licence needs this to stay in the app, see NOTICE.md). */
@Composable
fun AboutDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var noApp by remember { mutableStateOf(false) }      // (4.0) no app on the phone opens the Discord link
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            // the logo, about the height of the title text, then the app's name
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.Image(
                    painter = painterResource(R.drawable.cubecut_logo),
                    contentDescription = "CubeCut logo",
                    modifier = Modifier.size(32.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("CubeCut")
                    // (4.0, owner 2026-12-03) the version and the commit it was built from, to say in a bug report (the Discord)
                    Text(
                        "Version ${BuildConfig.VERSION_NAME} · ${BuildConfig.COMMIT}" + if (BuildConfig.DEBUG) " · test build" else "",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(Modifier.height(8.dp))      // a little room between the title and the credit
                // sizes from biggest to smallest: the credit and where to find the author, the description, the licence terms
                Text("Created by $AUTHOR_NAME", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(AUTHOR_FIND_ME, style = MaterialTheme.typography.titleMedium)
                // (4.0, owner 2026-12-03) help, ideas and bug reports: the CubeCut Discord (ADR-0021)
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = { noApp = !openLink(context, DISCORD_URL) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Join the Discord ›")
                }
                Text(
                    if (noApp) "No app here opens it. Type ${DISCORD_URL.removePrefix("https://")} into a browser."
                    else "Help, ideas and bug reports.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "Cuts a session video into one clip per solve by reading the timer. " +
                            "Everything runs on this phone. Nothing is uploaded.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(12.dp))
                BulletLines(
                    listOf(
                        "Free software under the GNU General Public License, version 3, with no warranty.",
                        "If you share CubeCut or a changed version, you must also share the source code under the same licence.",
                        "Keep this credit in the app, and say clearly when a version is changed.",
                        "See LICENSE and NOTICE.md in the source code.",
                        "Digit examples made from open fonts (SIL Open Font License), listed in NOTICE.md."
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("OK") }
        }
    )
}

/**
 * The author credit: one small line, tap it to open the About window. (4.0, owner 2026-12-03) It also says *Join the Discord ›* (the
 * About window has the button); the arrow says it can be tapped, in its own colours (owner: no outline around it either).
 */
@Composable
fun AuthorCreditLine(onClick: () -> Unit) {
    // (owner, 2026-12-03) the same size and room as the line before it had the Discord in it
    Text(
        "CubeCut by $AUTHOR_NAME  ·  Join the Discord ›",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(top = 4.dp, bottom = 2.dp)
    )
}

/**
 * The viewer's player view, made once per playing page. Media3 marks two of its settings as API that may still change
 * (`@UnstableApi`): they are opted into here only (lint's UnsafeOptInUsageError otherwise), and a Media3 update may need a look here.
 */
@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
private fun viewerPlayerView(ctx: Context, player: Player): PlayerView {
    val pv = LayoutInflater.from(ctx).inflate(R.layout.video_player_view, null) as PlayerView
    pv.useController = false          // the controls are drawn by CubeCut (PlayerOverlay), not by the player
    pv.setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)    // no black cover while the player starts
    pv.setKeepContentOnPlayerReset(true)
    pv.player = player
    return pv
}

/**
 * (4.0) Opens [url] in the app that handles it (Discord, a browser): CubeCut hands it over and goes online for nothing itself, so it
 * needs no INTERNET permission (ADR-0021). False when no app on the phone can open it.
 */
fun openLink(context: Context, url: String): Boolean = try {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    true
} catch (e: ActivityNotFoundException) {
    false
}

// ---------------------------------------------------------------------------------------
// the Gallery screen
// ---------------------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GalleryScreen(ui: GalleryUiState, onOpenEditor: (EditorRequest) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var data by remember { mutableStateOf<GalleryData?>(null) }
    var loadError by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }                        // a short notice under the tabs (for example when something failed)
    var showAbout by remember { mutableStateOf(false) }
    var showSort by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showGuide by remember { mutableStateOf(false) }          // (4.0) "How to film", from the i next to Import video
    var showMore by remember { mutableStateOf(false) }
    var showTrash by remember { mutableStateOf(false) }                  // the "Recently deleted" window
    var showBackup by remember { mutableStateOf(false) }                 // (3.2-G) the "Backup and restore" window
    var trashData by remember { mutableStateOf<TrashData?>(null) }
    var pendingTrash by remember { mutableStateOf<PendingTrash?>(null) } // waiting for the system's confirmation
    var confirmTrashFootage by remember { mutableStateOf<Footage?>(null) }   // our own warning before moving a video to the trash
    var showFilter by remember { mutableStateOf(false) }
    var showVideoFilter by remember { mutableStateOf(false) }           // the Filter window's video list, in a window of its own
    var footageMenu by remember { mutableStateOf<Footage?>(null) }      // the session whose options window is open
    var renaming by remember { mutableStateOf<Footage?>(null) }
    var forgetting by remember { mutableStateOf<Footage?>(null) }
    var relinkFor by remember { mutableStateOf<Footage?>(null) }        // the session whose video is being picked again
    var askExport by remember { mutableStateOf(false) }                 // the "Export N clips?" window
    var askShare by remember { mutableStateOf(false) }                  // (4.1) "Share N clips?": some ticked clips need an export first
    var askDelete by remember { mutableStateOf(false) }                 // (3.1-E) the "Delete N exported files?" window
    var askDeleteVideos by remember { mutableStateOf<List<Footage>?>(null) }   // (4.0-E) "Delete N videos?" for the ticked sessions
    var forgettingMany by remember { mutableStateOf<List<Footage>?>(null) }    // (4.0-E) "Forget N sessions?" for the ticked sessions
    var tagSelection by remember { mutableStateOf(false) }              // (3.2-B) the "Set tags" window for the chosen clips
    var tagVideos by remember { mutableStateOf<List<Footage>?>(null) }  // (3.2-B, 4.0-F) the videos whose "Tags" window is open
    var tagVideosAtImport by remember { mutableStateOf(false) }         // (4.0-F) ...opened by the import of one video: Skip, not Cancel
    var batchDone by remember { mutableStateOf(-1) }                    // clips exported so far in a batch export (-1 = not exporting)
    var batchTotal by remember { mutableStateOf(0) }
    // ---- "you were just here": the video or clip you came back from lights up for a moment ----
    var flashTarget by remember { mutableStateOf<FlashTarget?>(null) }  // waiting to be shown (set once the data has loaded)
    var flashRun by remember { mutableStateOf(0) }                      // goes up for every new light-up
    var flashKey by remember { mutableStateOf("") }                     // which cell is lit: "c_<clip listKey>" or "f_<video id>"
    var flashLevel by remember { mutableStateOf(0f) }                   // how strongly (0 = not at all, 1 = fully)
    // ---- hold and drag to tick several clips (see dragToSelect) ----
    val drag = remember { DragSelect() }
    val videoDrag = remember { DragSelect() }                           // (4.0) the same on the Sessions tab
    var videoDragging by remember { mutableStateOf(false) }
    var videoAutoScroll by remember { mutableStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }                  // a drag is ticking clips: the list doesn't scroll by finger
    var autoScroll by remember { mutableStateOf(0f) }                   // the list scrolls by itself while the finger is near an edge
    val haptics = LocalHapticFeedback.current

    // keep the screen awake while a batch export runs
    val view = LocalView.current
    SideEffect { view.keepScreenOn = batchDone >= 0 }
    DisposableEffect(view) { onDispose { view.keepScreenOn = false } }

    // ---- choosing clips to export ----
    fun exitSelection() {
        ui.selecting = false
        ui.selected = emptySet()
    }
    // (4.0-E) ticking videos on the Sessions tab. A video in the scan queue can't be ticked: nothing may delete or forget it meanwhile.
    fun exitVideoSelection() {
        ui.selectingVideos = false
        ui.selectedVideos = emptySet()
    }
    fun toggleVideo(f: Footage) {
        if (AnalysisQueue.isBusy(f.id)) {
            message = "\"${f.title}\" is being scanned. Wait, or cancel it in the progress list."
            return
        }
        ui.selectedVideos = if (f.id in ui.selectedVideos) ui.selectedVideos - f.id else ui.selectedVideos + f.id
        if (ui.selectedVideos.isEmpty()) ui.selectingVideos = false
    }
    fun startVideoSelection(f: Footage) {
        if (ui.selecting) return
        ui.selectingVideos = true
        ui.selectedVideos = emptySet()
        toggleVideo(f)
    }
    fun toggleSelect(clip: GalleryClip, openable: Map<Long, Boolean>) {
        if (!selectable(clip, openable)) {
            message = notSelectableReason(clip, openable)
            return
        }
        ui.selected = if (clip.listKey in ui.selected) ui.selected - clip.listKey else ui.selected + clip.listKey
    }
    /** Shows only one session's clips and ticks the ones that aren't exported yet (the Export clips... option of a video on the Footage tab). */
    fun selectSession(id: Long, loaded: GalleryData) {
        ui.tab = 0
        ui.hidden = loaded.footage.map { it.id }.filter { it != id }.toSet()
        ui.exportFilter = ExportFilter.ALL
        ui.puzzleFilter = null              // (3.2-B) every clip of the video shows, so nothing ticked is hidden
        ui.sharedFilter = null
        ui.save()
        ui.selected = loaded.clips.filter { it.footage.id == id && it.exported == null && exportable(it, loaded.openable) }.map { it.listKey }.toSet()
        ui.selecting = true
        message = if (ui.selected.isEmpty()) "All clips of this video are already exported. Tap clips to pick them again."
        else "${ui.selected.size} new clips selected. Tap a clip to add or remove it. The corner arrows play it. Then Export."
    }
    /**
     * Exports [items], one video after another. [then] (4.1, Share) gets each exported clip's new file by its listKey, once all are
     * done; a clip whose export failed is missing from it.
     */
    fun runBatchExport(items: List<GalleryClip>, then: ((Map<String, Uri>) -> Unit)? = null) {
        if (batchDone >= 0 || items.isEmpty()) return
        batchDone = 0
        batchTotal = items.size
        scope.launch {
            var made = 0
            var skipped = 0
            val problems = ArrayList<String>()
            val newFiles = HashMap<String, Uri>()
            for (group in items.groupBy { it.footage.id }.values) {
                val f = group[0].footage
                val before = batchDone
                try {
                    val r = withContext(Dispatchers.IO) {
                        exportFromSession(context, f, group.map { it.index }.toSet()) { i -> batchDone = before + i }
                    }
                    made += r.made
                    skipped += r.skipped
                    problems.addAll(r.problems)
                    for (c in group) {
                        r.files.entries.firstOrNull { Math.abs(it.key - c.cut.stopSec) < SAME_SOLVE_SEC }?.let { newFiles[c.listKey] = Uri.parse(it.value) }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    problems.add("${f.title}: ${e.message ?: e.javaClass.simpleName}")
                }
                batchDone = before + group.size
            }
            message = "Exported $made of ${clipsText(items.size, "clip")} to Movies/CubeCut." +
                    (if (skipped > 0) " $skipped had no clip (too close to the solve before)." else "") +
                    (if (problems.isNotEmpty()) " Problems: " + problems.take(3).joinToString("; ") + (if (problems.size > 3) " ..." else "") else "")
            batchDone = -1
            then?.invoke(newFiles)
            exitSelection()
            ui.refresh++
        }
    }
    /**
     * (4.1) Share for the ticked clips. When every one has a file, the share window opens at once (owner: straight to the apps);
     * when some must be exported first, *Share N clips?* says so. Clips with no file that can't be exported are left out.
     */
    fun shareTicked(loaded: GalleryData) {
        val ticked = inSolveOrder(loaded.clips.filter { it.listKey in ui.selected })
        if (ticked.any { shareFileOf(it, loaded.openable) == null && exportable(it, loaded.openable) }) {
            askShare = true
            return
        }
        val files = ticked.mapNotNull { shareFileOf(it, loaded.openable) }
        val left = ticked.size - files.size
        val problem = shareClipFiles(context, files)
        message = problem.ifEmpty {
            if (left > 0) "${clipsText(left, "ticked clip")} had no file to share and ${if (left == 1) "was" else "were"} left out." else ""
        }
        if (problem.isEmpty()) exitSelection()
    }
    /**
     * Switches the scramble on or off for all the chosen clips at once (saved at once; the editor sees it too). (3.1-E) A video whose
     * exportable clips are all ticked gets the video setting, like the editor's all-clips switch, so its solves are not marked
     * `edited` and a re-scan still updates them. A video only partly ticked is changed clip by clip, and those clips are `edited`.
     */
    fun setScrambleForSelected(on: Boolean, chosen: List<GalleryClip>, loaded: GalleryData) {
        val wholeVideos = chosen.groupBy { it.footage.id }.filter { (id, group) ->
            val keys = group.map { it.listKey }.toSet()
            loaded.clips.filter { it.footage.id == id && exportable(it, loaded.openable) }.all { it.listKey in keys }
        }.keys
        scope.launch {
            withContext(Dispatchers.IO) {
                for (id in wholeVideos) {
                    try { SessionStore.setVideoScramble(context, id, on) } catch (e: Exception) { }
                }
                for (c in chosen) {
                    if (c.footage.id in wholeVideos || c.cut.includeScramble == on || c.index < 0) continue
                    try { SessionStore.updateCutScramble(context, c.footage.id, c.cut.stopSec, on) } catch (e: Exception) { }
                }
            }
            ui.refresh++                    // reload, so every clip shows its new setting
        }
    }
    /**
     * (4.0) Applies a *Clip settings* choice. Whole videos take it as their video setting (no `edited`, every clip follows again);
     * clips of partly ticked videos are changed one by one (`edited`), their extra time as their own when it differs from the video's.
     * Exported files don't change: the window said so.
     */
    fun applyClipSettings(ask: ClipSettingsAsk, choice: ClipSettingsChoice) {
        scope.launch {
            withContext(Dispatchers.IO) {
                for (f in ask.wholeVideos) {
                    try { SessionStore.applyVideoClipSettings(context, f.id, choice.scramble, choice.before, choice.after) } catch (e: Exception) { }
                }
                for (c in ask.clips) {
                    try {
                        if (choice.scramble != null && c.cut.includeScramble != choice.scramble) {
                            SessionStore.updateCutScramble(context, c.footage.id, c.cut.stopSec, choice.scramble)
                        }
                        if (choice.before != null && choice.after != null) {
                            val same = Math.abs(choice.before - c.footage.beforePad) < 0.01 && Math.abs(choice.after - c.footage.afterPad) < 0.01
                            SessionStore.updateCutPads(context, c.footage.id, c.cut.stopSec, if (same) null else choice.before, if (same) null else choice.after)
                        }
                    } catch (e: Exception) { }
                }
            }
            val n = ask.clips.size + ask.wholeVideos.sumOf { f -> data?.clipsOf(f.id)?.count { it.index >= 0 } ?: 0 }
            message = "Clip settings changed for ${clipsText(n, "clip")}."
            if (ui.selecting) exitSelection()
            if (ui.selectingVideos) exitVideoSelection()
            ui.refresh++
        }
    }

    /** (4.0) The ticked clips as a *Clip settings* request: videos with every clip ticked count as whole videos. */
    fun clipSettingsOfTicked(loaded: GalleryData): ClipSettingsAsk {
        val chosen = loaded.clips.filter { it.listKey in ui.selected && it.index >= 0 && !it.footage.isSingle }
        val whole = chosen.groupBy { it.footage.id }.filter { (id, group) ->
            val keys = group.map { it.listKey }.toSet()
            loaded.clips.filter { it.footage.id == id && it.index >= 0 }.all { it.listKey in keys }
        }.keys
        return ClipSettingsAsk(
            "Clip settings for ${clipsText(chosen.size, "clip")}",
            chosen.map { it.footage }.distinctBy { it.id }.filter { it.id in whole },
            chosen.filter { it.footage.id !in whole }
        )
    }

    /**
     * (3.2-B) Tags the chosen clips ([chosen]: only clips that still have a cut). Like the scramble switch: a video whose clips are all
     * ticked takes the tag as a video setting, so its clips follow it again and are not marked `edited` (only those that had their
     * own tag are rewritten). A video only partly ticked is tagged clip by clip, and those clips are `edited`, so a re-scan keeps them.
     * (4.1) *Shared on* has no video setting: each clip whose platforms the window changed is written and `edited`, as in the viewer.
     */
    fun setTagsForSelected(choice: TagChoice, chosen: List<GalleryClip>, loaded: GalleryData) {
        val wholeVideos = chosen.groupBy { it.footage.id }.filter { (id, group) ->
            val keys = group.map { it.listKey }.toSet()
            loaded.clips.filter { it.footage.id == id && it.index >= 0 }.all { it.listKey in keys }
        }.keys
        scope.launch {
            withContext(Dispatchers.IO) {
                for (f in chosen.map { it.footage }.distinctBy { it.id }.filter { it.id in wholeVideos }) {
                    try {
                        SessionStore.updateFootageTags(context, f.id, videoTagFor(f.puzzle, choice.puzzle))
                        if (choice.cube != null) SessionStore.updateFootageCubePlace(context, f.id, videoTagFor(f.cube, choice.cube), null)
                    } catch (e: Exception) { }
                }
                for (c in chosen) {
                    val whole = c.footage.id in wholeVideos
                    val p = if (whole) resetOwnTag(c.cut.puzzle, choice.puzzle) else normalizeClipTag(applyTagChoice(c.cut.puzzle, choice.puzzle), c.footage.puzzle)
                    // (4.0-F) the cube, the same way
                    val q = if (whole) resetOwnTag(c.cut.cube, choice.cube) else normalizeClipTag(applyTagChoice(c.cut.cube, choice.cube), c.footage.cube)
                    if (q != c.cut.cube) try { SessionStore.updateCutCube(context, c.footage.id, c.cut.stopSec, q) } catch (e: Exception) { }
                    val s = applySharedChoice(c.sharedList, choice.shared)
                    if (s != c.sharedList) try { SessionStore.updateCutSharedOn(context, c.footage.id, c.cut.stopSec, s) } catch (e: Exception) { }
                    if (p == c.cut.puzzle) continue
                    try { SessionStore.updateCutTags(context, c.footage.id, c.cut.stopSec, p) } catch (e: Exception) { }
                }
            }
            ui.refresh++                    // reload, so every clip shows its new tag
        }
    }
    BackHandler(enabled = ui.selecting) { exitSelection() }
    BackHandler(enabled = ui.selectingVideos) { exitVideoSelection() }
    LaunchedEffect(ui.tab) { if (ui.tab != 1 && ui.selectingVideos) exitVideoSelection() }     // (a swipe to the Clips tab ends it)

    /**
     * Tapping a video on the Sessions tab opens it in the editor; a video that can't be opened shows its options instead (Reconnect).
     * (4.0-C) An old single solve never opens in the editor: it opens in the viewer, in the Clips tab.
     */
    fun openFootage(f: Footage, canOpen: Boolean) {
        val one = if (f.isSingle) data?.clipsOf(f.id)?.firstOrNull() else null
        if (one != null) {
            ui.tab = 0
            ui.openClip = f.id to one.cut.stopSec
            ui.refresh++
        } else if (canOpen) onOpenEditor(EditorRequest(Uri.parse(f.uri), null)) else footageMenu = f
    }

    // Android can't tell CubeCut when a video is deleted or restored while the app is open, so everything is checked again each time you
    // come back to the app (and the Refresh button does it on demand)
    val activity = remember(context) { context.findActivity() }
    DisposableEffect(activity) {
        var firstEvent = true
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (firstEvent) firstEvent = false else ui.refresh++
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }

    // (4.0-B) a scan in the background saved new solves: show them (the first value is the one the Gallery opened with)
    val scansEnded = AnalysisQueue.finished
    var scansSeen by remember { mutableStateOf(scansEnded) }
    LaunchedEffect(scansEnded) {
        if (scansEnded != scansSeen) {
            scansSeen = scansEnded
            ui.refresh++
        }
    }

    // the two tabs are pages you can swipe between (tapping a tab moves the pager, swiping the pager moves the tab)
    val tabPager = rememberPagerState(initialPage = ui.tab) { 2 }
    LaunchedEffect(ui.tab) { if (tabPager.currentPage != ui.tab) tabPager.animateScrollToPage(ui.tab) }
    LaunchedEffect(tabPager.currentPage) { if (ui.tab != tabPager.currentPage) ui.tab = tabPager.currentPage }

    // pinching: the grid grows or shrinks under the fingers, then springs back as the columns change
    var pinchScale by remember { mutableStateOf(1f) }
    var pinchEnd by remember { mutableStateOf(0) }
    LaunchedEffect(pinchEnd) {
        if (pinchEnd > 0) animate(pinchScale, 1f, animationSpec = tween(180)) { v, _ -> pinchScale = v }
    }

    // scroll positions of the four lists (they jump back to the top whenever the order or the filter changes)
    val clipsGridState = rememberLazyGridState()
    val clipsListState = rememberLazyListState()
    val footageGridState = rememberLazyGridState()
    val footageListState = rememberLazyListState()
    // (4.0-N, owner 2026-12-01) Not when the Gallery first appears: its lists start at the top anyway, and a scroll waits for its grid or
    // list to be drawn once, so that first jump to the top came after the scroll to the video you came back from (the grid stayed at the
    // top). The list was spared only because the grid's scroll, asked first, never ended while the list was shown; so each on its own.
    val clipsOrderSeen = remember { booleanArrayOf(false) }
    LaunchedEffect(ui.clipKeys, ui.hidden, ui.exportFilter, ui.checkOnly, ui.newOnly, ui.puzzleFilter, ui.sharedFilter, ui.cubeFilter, ui.placeFilter, ui.penaltyFilter, ui.fasterThan, ui.clipGroup) {
        if (!clipsOrderSeen[0]) { clipsOrderSeen[0] = true; return@LaunchedEffect }
        launch { clipsGridState.scrollToItem(0) }
        launch { clipsListState.scrollToItem(0) }
    }
    val footageOrderSeen = remember { booleanArrayOf(false) }
    LaunchedEffect(ui.footageSort, ui.footageByMonth) {
        if (!footageOrderSeen[0]) { footageOrderSeen[0] = true; return@LaunchedEffect }
        launch { footageGridState.scrollToItem(0) }
        launch { footageListState.scrollToItem(0) }
    }

    // load (or reload) everything the phone remembers
    LaunchedEffect(ui.refresh) {
        try {
            val loaded = withContext(Dispatchers.IO) { SessionStore.loadGallery(context) }
            data = loaded
            loadError = ""
            // coming back from the editor with a solve to show: open its detail screen
            val request = ui.openClip
            if (request != null) {
                ui.openClip = null
                val found = loaded.clips.firstOrNull { it.footage.id == request.first && Math.abs(it.cut.stopSec - request.second) < SAME_SOLVE_SEC }
                if (found != null) {
                    ui.tab = 0
                    ui.openViewer(loaded.clips.filter { it.footage.id == found.footage.id }.sortedBy { it.index }, found)
                }
            }
            // coming back from the editor or from the clip viewer: point out where you were
            val backFromVideo = ui.flashFootage
            val backFromClip = ui.flashClip
            ui.flashFootage = null
            ui.flashClip = null
            if (backFromVideo != null && loaded.footage.any { it.id == backFromVideo }) {
                flashTarget = FlashTarget(backFromVideo, null)
                flashRun++
            } else if (backFromClip != null) {
                flashTarget = FlashTarget(null, backFromClip)
                flashRun++
            }
            // forget filter choices about sessions that no longer exist
            val known = loaded.footage.map { it.id }.toSet()
            if (ui.hidden.any { it !in known }) {
                ui.hidden = ui.hidden.filter { it in known }.toSet()
                ui.save()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            loadError = "Couldn't load the saved sessions: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    // (4.0-C) Import video: pick one or several videos. Each new one is saved and put in the scan queue (AnalysisQueue): the Gallery
    // stays open and Find solves runs in the background. With one video, one seen before asks first, as before 4.0 (ReimportDialog,
    // or KnownSingleDialog for an old single solve); with several, the ones seen before are skipped and counted.
    // Reconnect video: its own picker; the chosen video is attached to the session that lost its video, and you stay in the Gallery.
    var reimportAsk by remember { mutableStateOf<Pair<Uri, Footage>?>(null) }
    var knownSingle by remember { mutableStateOf<Pair<Uri, Footage>?>(null) }    // (3.2-F) a single solve picked again
    var asking by remember { mutableStateOf<ScanJob?>(null) }                   // (4.0-C) the progress panel's "Choose": which number?
    var hintsFor by remember { mutableStateOf<Long?>(null) }                    // (4.0-G) the video whose "places to check" window is open
    var clipSettingsFor by remember { mutableStateOf<ClipSettingsAsk?>(null) }   // (4.0) the "Clip settings" window for many clips
    var showScanFilter by remember { mutableStateOf(false) }                    // (4.0) the Sessions tab's Filter window
    var showClipDefaults by remember { mutableStateOf(false) }                  // (4.0) the Clip settings button: new videos, or all
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    /** (4.0-C) Saves the new videos [uris] and queues their scans. [skipped]: picked videos that were imported before. */
    fun importNew(uris: List<Uri>, skipped: Int) {
        // Android 13+ asks once whether CubeCut may show its progress notification
        if (uris.isNotEmpty() && Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        scope.launch {
            var failed = 0
            val made = ArrayList<Footage>()
            for ((i, uri) in uris.withIndex()) {
                // (4.0-N, owner 2026-12-01) many videos take a while: count them under the tabs as they go
                if (uris.size > 1) message = "Importing ${uris.size} videos: ${i + 1} of ${uris.size}…"
                val f = withContext(Dispatchers.IO) {
                    try {
                        val dur = readDurationMs(context, uri)
                        if (dur <= 0) null
                        else SessionStore.openOrCreate(context, uri, dur, ui.newBefore, ui.newAfter, ui.newScramble).footage
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        null
                    }
                }
                if (f == null) failed++ else made.add(f)
            }
            for (f in made) AnalysisQueue.enqueue(context, f)
            message = listOfNotNull(
                when (made.size) {
                    0 -> null
                    1 -> "Imported \"${made[0].title}\". CubeCut finds its solves in the background."
                    else -> "Imported ${made.size} videos. CubeCut finds their solves in the background."
                },
                if (skipped == 1) "1 was imported before." else if (skipped > 1) "$skipped were imported before." else null,
                if (failed == 1) "1 couldn't be read." else if (failed > 1) "$failed couldn't be read." else null
            ).joinToString(" ").ifEmpty { "Nothing new to import." }
            if (made.isNotEmpty()) {
                ui.tab = 1
                ui.flashFootage = made[0].id
            }
            // (4.0-F) one new video: its tags are asked now, while Find solves already runs; several videos ask nothing
            if (uris.size == 1 && made.size == 1 && skipped == 0) {
                tagVideosAtImport = true
                tagVideos = made
            }
            ui.refresh++
        }
    }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        // (4.0-N, owner 2026-12-01) with 160 videos nothing showed for many seconds while each was checked: say so at once, and count
        val picked = uris.distinct()
        if (picked.size > 1) message = "Importing ${picked.size} videos…"
        scope.launch {
            withContext(Dispatchers.IO) { for (u in picked) SessionStore.keepAccess(context, u) }
            val known = picked.mapIndexed { i, u ->
                if (picked.size > 1) message = "Importing ${picked.size} videos: checking ${i + 1} of ${picked.size}…"
                u to findImportedBefore(context, u)
            }
            if (known.size == 1) {
                val (uri, k) = known[0]
                when {
                    k != null && k.isSingle -> knownSingle = uri to k
                    k != null -> reimportAsk = uri to k
                    else -> importNew(listOf(uri), 0)
                }
            } else {
                importNew(known.filter { it.second == null }.map { it.first }, known.count { it.second != null })
            }
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val target = relinkFor
        relinkFor = null
        if (uri != null && target != null) {
            SessionStore.keepAccess(context, uri)
            scope.launch {
                message = withContext(Dispatchers.IO) {
                    try { SessionStore.relink(context, target, uri) } catch (e: Exception) { "Couldn't reconnect: ${e.message ?: e.javaClass.simpleName}" }
                }
                ui.refresh++
            }
        }
    }
    // (4.0-C) the progress panel's "Choose": the same question as in the editor; the answer scans the video again near that number
    val askingJob = asking
    val question = askingJob?.outcome?.question
    if (askingJob != null && question != null && askingJob.state == ScanState.ASKS) {
        TimerQuestionDialog(
            question = question,
            onChoose = { c -> asking = null; AnalysisQueue.again(context, askingJob, c.box) },
            onNeither = { asking = null; AnalysisQueue.settleWithoutTimer(context, askingJob.footageId); ui.refresh++ },
            onDismiss = { asking = null }
        )
    }
    val reimport = reimportAsk
    if (reimport != null) {
        ReimportDialog(
            footage = reimport.second,
            uri = reimport.first,
            onOpen = {
                reimportAsk = null
                onOpenEditor(EditorRequest(reimport.first, null))
            },
            onCancel = { reimportAsk = null }
        )
    }
    /** (3.2-F) Opens the viewer on one solve once the data has loaded again. */
    fun showSolve(footageId: Long, stopSec: Double) {
        ui.tab = 0
        ui.openClip = footageId to stopSec
        ui.refresh++
    }
    val againSingle = knownSingle
    if (againSingle != null) {
        KnownSingleDialog(
            footage = againSingle.second,
            onShow = {
                knownSingle = null
                scope.launch {
                    val stop = withContext(Dispatchers.IO) {
                        try {
                            SessionStore.relink(context, againSingle.second, againSingle.first)   // the newly picked link replaces the old one
                            SessionStore.loadCuts(context, againSingle.second.id).firstOrNull()?.stopSec
                        } catch (e: Exception) {
                            null
                        }
                    }
                    if (stop != null) showSolve(againSingle.second.id, stop) else ui.refresh++
                }
            },
            onCancel = { knownSingle = null }
        )
    }

    // ---- the phone's trash: Android asks the user to confirm, then tells us the answer ----
    val trashLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val p = pendingTrash
        pendingTrash = null
        if (p != null) {
            if (result.resultCode == Activity.RESULT_OK) {
                scope.launch {
                    val stamp = if (p.trashing) System.currentTimeMillis() else 0L
                    withContext(Dispatchers.IO) {
                        try {
                            if (p.footage != null) SessionStore.setFootageTrashed(context, p.footage.id, stamp)
                            else if (p.export != null) SessionStore.setExportTrashed(context, p.export, stamp)
                            for (e in p.batch) SessionStore.setExportTrashed(context, e.id, stamp)
                            for (f in p.videos) SessionStore.setFootageTrashed(context, f.id, stamp)
                        } catch (e: Exception) {
                        }
                    }
                    message = when {
                        p.videos.size > 1 -> "Deleted ${p.videos.size} videos. You can bring them back from Recently deleted."
                        p.batch.size > 1 -> "Deleted ${p.batch.size} files. You can bring them back from Recently deleted."
                        p.trashing -> "Deleted \"${p.name}\". You can bring it back from Recently deleted."
                        else -> "Restored \"${p.name}\"."
                    }
                    if (p.batch.isNotEmpty()) exitSelection()
                    if (p.videos.isNotEmpty()) exitVideoSelection()
                    ui.refresh++
                }
            } else {
                message = "Nothing was changed."
            }
        }
    }
    fun startTrash(p: PendingTrash) {
        val media = SessionStore.mediaStoreUriOf(p.uriString)
        if (media == null) {
            message = "Can't delete \"${p.name}\" from here. It was picked from a folder view, and Android only allows this for videos " +
                    "picked from the Videos list. Delete it in your Files app instead."
            return
        }
        try {
            val request = MediaStore.createTrashRequest(context.contentResolver, listOf(media), p.trashing)
            pendingTrash = p
            trashLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
        } catch (e: Exception) {
            pendingTrash = null
            message = "Couldn't ask Android: ${e.message ?: e.javaClass.simpleName}"
        }
    }
    /** (3.1-E) Moves the exported files of the ticked clips to the trash, in one request (Android asks once for all of them). */
    fun startBatchTrash(files: List<ExportedClip>) {
        val found = files.mapNotNull { e -> SessionStore.mediaStoreUriOf(e.uri)?.let { e to it } }
        if (found.isEmpty()) {
            message = "Can't delete these files from here. Delete them in your Files app instead."
            return
        }
        try {
            val request = MediaStore.createTrashRequest(context.contentResolver, found.map { it.second }, true)
            pendingTrash = PendingTrash(null, null, true, found.map { it.first })
            trashLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
        } catch (e: Exception) {
            pendingTrash = null
            message = "Couldn't ask Android: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    /**
     * (4.0-E) Moves the original videos of the ticked sessions to the trash, in one request (Android asks once). A video picked from a
     * folder view can't be trashed from here: it is left out and named.
     */
    fun startVideoTrash(videos: List<Footage>) {
        val found = videos.mapNotNull { f -> SessionStore.mediaStoreUriOf(f.uri)?.let { f to it } }
        val left = videos.filter { f -> found.none { it.first.id == f.id } }
        if (found.isEmpty()) {
            message = "Can't delete these videos from here. They were picked from a folder view: delete them in your Files app instead."
            return
        }
        try {
            val request = MediaStore.createTrashRequest(context.contentResolver, found.map { it.second }, true)
            pendingTrash = PendingTrash(null, null, true, videos = found.map { it.first })
            if (left.isNotEmpty()) message = "Left out, picked from a folder view: " + left.joinToString(", ") { it.title } + "."
            trashLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
        } catch (e: Exception) {
            pendingTrash = null
            message = "Couldn't ask Android: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    // the Recently deleted list is read again whenever it is open and something changed
    LaunchedEffect(showTrash, ui.refresh) {
        if (showTrash) {
            trashData = withContext(Dispatchers.IO) {
                try { SessionStore.loadTrash(context) } catch (e: Exception) { null }
            }
        }
    }

    val d = data
    // (4.0-F) the cube models already used, for the tag windows: your own list, typed once, then picked
    val knownCubes: List<String> = remember(d) { if (d == null) emptyList() else orderTags(d.footage.map { it.cube } + d.clips.map { it.cube }, emptyList()) }
    val statsById: Map<Long, FootageStats> = remember(d) {
        if (d == null) emptyMap() else d.footage.associate { it.id to statsOf(d.clipsOf(it.id)) }
    }
    // (4.0-C) the Sessions tab's videos: every video, also single solves; the switch picks sessions or single solves, (4.0) the filter
    // how their scan stands. Worked out again when a scan ends (AnalysisQueue.finished)
    val scansDone = AnalysisQueue.finished
    val shownVideos: List<Footage> = remember(d, ui.footageSort, ui.footageKind, ui.scanFilter, scansDone) {
        if (d == null) emptyList() else {
            val picked = when (ui.footageKind) {
                FootageKind.ALL -> d.footage
                FootageKind.SESSIONS -> d.footage.filter { !isOneSolve(it, statsById[it.id]) }
                FootageKind.SINGLES -> d.footage.filter { isOneSolve(it, statsById[it.id]) }
            }.filter { f -> scanFilterMatches(ui.scanFilter, f, AnalysisQueue.jobOf(f.id), d.hints[f.id]?.size ?: 0, statsById[f.id]?.check ?: 0) }
            sortFootage(picked, ui.footageSort, statsById)
        }
    }

    // the Clips tab's clips, filtered and sorted
    val shownClips: List<GalleryClip> = remember(d, ui.hidden, ui.exportFilter, ui.checkOnly, ui.newOnly, ui.seenKeys, ui.clipKeys, ui.puzzleFilter, ui.sharedFilter, ui.cubeFilter, ui.placeFilter, ui.penaltyFilter, ui.fasterThan) {
        if (d == null) emptyList()
        else sortClips(
            d.clips.filter { c ->
                c.footage.id !in ui.hidden && (!ui.checkOnly || c.needsCheck) && (!ui.newOnly || isNewClip(c, ui)) &&
                        tagMatches(c.puzzle, ui.puzzleFilter) &&
                        tagMatches(c.cube, ui.cubeFilter) && tagMatches(c.place, ui.placeFilter) &&
                        ui.penaltyFilter.matches(c.cut.plus2Count, c.cut.dnf) &&
                        ui.fasterThan.let { max -> max == null || (c.seconds ?: Double.MAX_VALUE) < max } &&
                        sharedMatches(c.sharedList, ui.sharedFilter) && when (ui.exportFilter) {
                    ExportFilter.ALL -> true
                    ExportFilter.EXPORTED -> c.exported != null
                    ExportFilter.NOT_EXPORTED -> c.exported == null
                }
            },
            ui.clipKeys
        )
    }

    // (4.0) the groups of the Clips tab and the Sessions tab, and the rows they show (a heading, then its items unless folded). The
    // visible lists are what is on screen: hold-and-drag ticks along them, All ticks them, the viewer swipes through them
    val clipRows: List<GroupRow<GalleryClip>> = remember(shownClips, ui.clipGroup, ui.folded) {
        val groups = when (ui.clipGroup) {
            ClipGroup.NONE -> listOf(ListGroup("", "", shownClips))
            ClipGroup.SESSION -> groupsInOrder(shownClips, { ClipGroup.SESSION.prefix + it.footage.id }, { it.footage.title })
            ClipGroup.EVENT -> groupByEvent(shownClips) { it.puzzle }
            ClipGroup.TIME -> groupByTime(shownClips, ui.clipKeys.firstOrNull() == ClipKey.TIME_SLOWEST) { it.seconds }
        }
        rowsOf(groups, ui.folded, ui.clipGroup != ClipGroup.NONE) { it.listKey }
    }
    val visibleClips: List<GalleryClip> = remember(clipRows) { visibleItems(clipRows) }
    val videoRows: List<GroupRow<Footage>> = remember(shownVideos, ui.footageByMonth, ui.folded) {
        val groups = if (ui.footageByMonth) groupsInOrder(shownVideos, { monthKey(dateOf(it)) }, { monthTitle(monthKey(dateOf(it))) })
        else listOf(ListGroup("", "", shownVideos))
        rowsOf(groups, ui.folded, ui.footageByMonth) { "f" + it.id }
    }
    val visibleVideos: List<Footage> = remember(videoRows) { visibleItems(videoRows) }
    fun toggleFold(key: String) {
        ui.folded = if (key in ui.folded) ui.folded - key else ui.folded + key
        ui.save()
    }
    // (owner, 2026-11-29) Fold all / Open all, under Clip settings while the tab on screen is grouped: folds every heading when one is
    // open, else opens them all. Only this tab's groups change (the other tab's keys are kept).
    @Composable
    fun FoldAllButton(rows: List<GroupRow<*>>) {
        val keys = rows.mapNotNull { (it as? GroupRow.Heading<*>)?.group?.key }
        if (keys.isEmpty()) return
        val anyOpen = keys.any { it !in ui.folded }
        TextButton(
            onClick = { ui.folded = if (anyOpen) ui.folded + keys else ui.folded - keys.toSet(); ui.save() },
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            modifier = Modifier.height(28.dp)
        ) { Text(if (anyOpen) "Fold all" else "Open all", style = MaterialTheme.typography.labelMedium, maxLines = 1) }
    }

    // (4.0, owner 2026-11-30) each heading's Select all while ticking: the group's clips (or videos) that the bar's All would tick
    fun clipGroupSelect(items: List<GalleryClip>, loaded: GalleryData): GroupSelect? {
        if (!ui.selecting) return null
        val keys = items.filter { selectable(it, loaded.openable) }.map { it.listKey }.toSet()
        val allOn = keys.isNotEmpty() && ui.selected.containsAll(keys)
        return GroupSelect(allOn, keys.isNotEmpty()) { ui.selected = if (allOn) ui.selected - keys else ui.selected + keys }
    }
    fun videoGroupSelect(items: List<Footage>): GroupSelect? {
        if (!ui.selectingVideos) return null
        val ids = items.filter { !AnalysisQueue.isBusy(it.id) }.map { it.id }.toSet()
        val allOn = ids.isNotEmpty() && ui.selectedVideos.containsAll(ids)
        return GroupSelect(allOn, ids.isNotEmpty()) {
            ui.selectedVideos = if (allOn) ui.selectedVideos - ids else ui.selectedVideos + ids
            if (ui.selectedVideos.isEmpty()) ui.selectingVideos = false        // as the bar's None
        }
    }

    // the light-up itself: scroll the video or clip into view (only if it isn't already fully on screen), then a blue glow and border

    // that comes up quickly, stays a moment and fades out (about 1.7 s in all)
    val latestData by rememberUpdatedState(d)
    val latestClipRows by rememberUpdatedState(clipRows)
    val latestVideoRows by rememberUpdatedState(videoRows)
    LaunchedEffect(flashRun) {
        val target = flashTarget ?: return@LaunchedEffect
        flashTarget = null
        val run = flashRun
        if (latestData == null) return@LaunchedEffect          // (the data is loaded first)
        val key: String
        val footageId = target.footageId
        val back = target.clip
        if (footageId != null) {
            // (4.0) its row (headings count as rows); a folded month opens, so the video can be pointed at
            unfoldGroupOf(latestVideoRows, ui) { it.id == footageId }
            val i = awaitRow({ latestVideoRows }) { it.id == footageId } ?: return@LaunchedEffect   // (filtered out: nothing to point at)
            if (ui.footageGrid) revealGridItem(footageGridState, i) else revealListItem(footageListState, i)
            key = "f_$footageId"
        } else if (back != null) {
            // the same clip, found by its key, or else by its video and its place in the video (in case the key changed, e.g. after an export)
            val same: (GalleryClip) -> Boolean = { it.listKey == back.listKey }
            val near: (GalleryClip) -> Boolean = { it.footage.id == back.footage.id && Math.abs(it.cut.stopSec - back.cut.stopSec) < SAME_SOLVE_SEC }
            val match = if (latestClipRows.any { r -> groupHas(r, same) }) same else near
            unfoldGroupOf(latestClipRows, ui, match)
            val i = awaitRow({ latestClipRows }, match) ?: return@LaunchedEffect          // filtered out of the Clips tab: nothing to point at
            val clip = (latestClipRows.getOrNull(i) as? GroupRow.Item)?.item ?: return@LaunchedEffect
            if (ui.clipsGrid) revealGridItem(clipsGridState, i) else revealListItem(clipsListState, i)
            key = "c_" + clip.listKey
        } else {
            return@LaunchedEffect
        }
        flashKey = key
        try {
            animate(0f, 1f, animationSpec = tween(150)) { v, _ -> flashLevel = v }
            delay(650)
            animate(1f, 0f, animationSpec = tween(900)) { v, _ -> flashLevel = v }
        } finally {
            // a newer light-up may already have started: only clear this one
            if (flashRun == run) {
                flashLevel = 0f
                flashKey = ""
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 8.dp)
        ) {
            // ===== header (while choosing clips: how many are chosen, All / None, the bin, Export) =====
            if (ui.selecting && d != null) {
                val pickable = visibleClips.filter { selectable(it, d.openable) }.map { it.listKey }.toSet()
                val allOn = pickable.isNotEmpty() && ui.selected.containsAll(pickable)
                val ticked = d.clips.filter { it.listKey in ui.selected }
                val canExport = ticked.any { exportable(it, d.openable) }
                val hasFiles = ticked.any { it.exported != null }
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { exitSelection() }) { Text("\u2715", style = MaterialTheme.typography.titleLarge) }
                    Column(Modifier.weight(1f)) {
                        Text("${ui.selected.size} selected", style = MaterialTheme.typography.titleLarge)
                        // how many of the ticked clips were exported before (they would be exported again, or the bin deletes their
                        // files), and how many only have a file left (Export skips them); else how to tick
                        val tickedBefore = ticked.count { it.exported != null }
                        val fileOnly = ticked.count { !exportable(it, d.openable) }
                        if (tickedBefore > 0) {
                            Text(
                                "$tickedBefore already exported" + (if (fileOnly > 0) " \u00b7 $fileOnly file only" else ""),
                                style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = AppColors.check,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Text("Tap, or hold and drag", style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    TextButton(onClick = { ui.selected = if (allOn) ui.selected - pickable else ui.selected + pickable }) {
                        Text(if (allOn) "None" else "All")
                    }
                    // (4.1) Share, outlined, next to the main action (Export, filled); the bin is apart, at the bottom (owner, 2026-11-26)
                    val canShare = ticked.any { shareFileOf(it, d.openable) != null || exportable(it, d.openable) }
                    OutlinedButton(
                        onClick = { shareTicked(d) }, enabled = canShare && batchDone < 0,
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        ShareIcon(LocalContentColor.current, 18.dp)
                        Spacer(Modifier.width(4.dp))
                        Text("Share")
                    }
                    Spacer(Modifier.width(6.dp))
                    Button(onClick = { askExport = true }, enabled = canExport && batchDone < 0, contentPadding = PaddingValues(horizontal = 16.dp)) {
                        Text("Export")
                    }
                }
                // one switch for the scramble of every chosen clip (each one can still differ: change it in the player)
                val chosenNow = ticked.filter { exportable(it, d.openable) }
                if (chosenNow.isNotEmpty()) {
                    val onCount = chosenNow.count { it.cut.includeScramble }
                    Row(Modifier.fillMaxWidth().padding(start = 12.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Include the scramble in the ${chosenNow.size} selected clips" +
                                    (if (onCount == 0 || onCount == chosenNow.size) "" else " (mixed: $onCount on)"),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(checked = onCount == chosenNow.size, onCheckedChange = { on -> setScrambleForSelected(on, chosenNow, d) })
                    }
                }
                // (3.2-B) the event tag of the chosen clips (a clip whose solve was deleted has no cut to tag)
                val taggable = ticked.filter { it.index >= 0 }
                if (taggable.isNotEmpty()) {
                    val labels = taggable.map { it.tagText }.distinct()
                    // the events' logos: one when they agree, each one (up to four) when they're mixed
                    val logos = orderTags(taggable.map { it.puzzle }, EVENTS).take(4)
                    Row(Modifier.fillMaxWidth().padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        for (p in logos) {
                            PuzzleIcon(p, MaterialTheme.colorScheme.primary, if (logos.size == 1) 22.dp else 18.dp)
                            Spacer(Modifier.width(if (logos.size == 1) 8.dp else 4.dp))
                        }
                        if (logos.size > 1) Spacer(Modifier.width(4.dp))
                        Text(
                            "Event: " + (if (labels.size == 1) labels[0].ifEmpty { "not tagged" } else "mixed"),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    // (4.0) the settings as buttons, side by side, as on the Sessions tab. Light blue (tonal): they change things,
                    // the filled main action does the work, red outlines remove (owner, 2026-11-27)
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingButton("Set tags…", { c -> TagIcon(c, 18.dp) }, batchDone < 0, Modifier.weight(1f)) { tagSelection = true }
                        SettingButton("Clip settings…", { c -> GearIcon(c, 18.dp) }, batchDone < 0, Modifier.weight(1f)) {
                            clipSettingsFor = clipSettingsOfTicked(d)
                        }
                    }
                }
                // (3.1-E) deletes the exported files of the ticked clips (it warns first). (4.0) A full-width row of its own; like the
                // viewer's Delete file, a tap when there is nothing to delete says why (owner, 2026-11-26)
                DeleteOutlinedButton("Delete exported files", hasFiles && batchDone < 0, Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp)) {
                    if (hasFiles && batchDone < 0) askDelete = true
                    else message = if (batchDone >= 0) "Wait for the export to finish."
                    else "Not exported yet, so there's no file to delete.\nWrong solve? Open it and tap Editor to fix or delete it."
                }
            } else if (ui.selectingVideos && d != null) {
                // (4.0-E) ticking videos (owner, 2026-11-26/27). Row 1: close, how many, All / None, the main action (Find solves, filled).
                // Row 2: Set tags and Clip settings, light blue (tonal), side by side. Row 3, apart: what removes things, both in red
                // outline (Delete videos with the bin, Forget). Each of those two warns first, with a solid red button.
                val tickedVideos = d.footage.filter { it.id in ui.selectedVideos }
                val pickable = visibleVideos.filter { !AnalysisQueue.isBusy(it.id) }.map { it.id }.toSet()
                val allOn = pickable.isNotEmpty() && ui.selectedVideos.containsAll(pickable)
                val canTrash = tickedVideos.any { it.trashedMs == 0L && d.openable[it.id] == true } && batchDone < 0
                val canForget = tickedVideos.isNotEmpty() && batchDone < 0
                val scannable = tickedVideos.filter { !it.isSingle && d.openable[it.id] == true }
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { exitVideoSelection() }) { Text("✕", style = MaterialTheme.typography.titleLarge) }
                    Column(Modifier.weight(1f)) {
                        Text("${tickedVideos.size} selected", style = MaterialTheme.typography.titleLarge)
                        Text("Tap or hold and drag to tick", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    TextButton(onClick = {
                        ui.selectedVideos = if (allOn) ui.selectedVideos - pickable else ui.selectedVideos + pickable
                        if (ui.selectedVideos.isEmpty()) ui.selectingVideos = false
                    }) { Text(if (allOn) "None" else "All") }
                    // (4.0) Find solves for every ticked video, one after another (a re-scan keeps what was changed, ADR-0013)
                    Button(
                        onClick = {
                            val vids = scannable.filter { !AnalysisQueue.isBusy(it.id) }
                            for (f in vids) AnalysisQueue.enqueue(context, f)
                            message = if (vids.isEmpty()) "None of these can be scanned now." else "Finding solves in ${clipsText(vids.size, "video")}, one after another."
                            exitVideoSelection()
                        },
                        enabled = scannable.isNotEmpty()
                    ) { Text("Find solves") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingButton("Set tags…", { c -> TagIcon(c, 18.dp) }, tickedVideos.isNotEmpty(), Modifier.weight(1f)) {
                        tagVideos = tickedVideos; tagVideosAtImport = false
                    }
                    // (4.0) the scramble and extra time of every clip of the ticked videos
                    SettingButton("Clip settings…", { c -> GearIcon(c, 18.dp) }, tickedVideos.any { !it.isSingle }, Modifier.weight(1f)) {
                        val vids = tickedVideos.filter { !it.isSingle }
                        clipSettingsFor = ClipSettingsAsk("Clip settings for ${clipsText(vids.size, "video")}", vids, emptyList())
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // (4.0) like the viewer's Delete file: when it can't, a tap says why instead of nothing happening
                    DeleteOutlinedButton("Delete videos", canTrash, Modifier.weight(1f)) {
                        if (canTrash) askDeleteVideos = tickedVideos
                        else message = if (batchDone >= 0) "Wait for the export to finish."
                        else "These videos are already deleted or missing, so there's nothing to move to the trash."
                    }
                    DeleteOutlinedButton("Forget", canForget, Modifier.weight(1f), bin = false) {
                        if (canForget) forgettingMany = tickedVideos
                        else message = "Wait for the export to finish."
                    }
                }
            } else Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.Image(
                    painter = painterResource(R.drawable.cubecut_logo),
                    contentDescription = "CubeCut logo",
                    modifier = Modifier.size(40.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("CubeCut", style = MaterialTheme.typography.titleLarge)
                    Text(
                        if (d == null) "Loading..." else "${clipsText(d.clips.size, "clip")} from ${clipsText(d.footage.size, "video")}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Box {
                    TextButton(onClick = { showMore = true }) { Text("\u22EE") }
                    DropdownMenu(expanded = showMore, onDismissRequest = { showMore = false }) {
                        DropdownMenuItem(text = { Text("Refresh") }, onClick = { showMore = false; ui.refresh++ })
                        // (4.0-D) every New badge goes
                        DropdownMenuItem(
                            text = { Text("Mark all as seen") }, enabled = d?.clips?.any { isNewClip(it, ui) } == true,
                            onClick = {
                                showMore = false
                                ui.seenKeys = ui.seenKeys + (d?.clips?.map { it.listKey } ?: emptyList())
                                scope.launch {
                                    withContext(Dispatchers.IO) { try { SessionStore.markAllSeen(context) } catch (e: Exception) { } }
                                    ui.refresh++
                                }
                            }
                        )
                        DropdownMenuItem(text = { Text("Recently deleted") }, onClick = { showMore = false; showTrash = true })
                        DropdownMenuItem(
                            text = { Text("Backup and restore") }, enabled = batchDone < 0,
                            onClick = { showMore = false; showBackup = true }
                        )
                        DropdownMenuItem(text = { Text("Settings") }, onClick = { showMore = false; showSettings = true })
                        // (4.0, owner 2026-12-03) help, ideas and bug reports (ADR-0021)
                        DropdownMenuItem(
                            text = { Text("Join the Discord") },
                            onClick = {
                                showMore = false
                                if (!openLink(context, DISCORD_URL)) {
                                    message = "No app here opens it. Type ${DISCORD_URL.removePrefix("https://")} into a browser."
                                }
                            }
                        )
                    }
                }
                // (4.0) "How to film": the set-ups CubeCut reads well
                IconButton(onClick = { showGuide = true }, modifier = Modifier.size(40.dp).semantics { contentDescription = "How to film" }) {
                    NoteSymbol(NoteKind.INFO)
                }
                Button(onClick = { relinkFor = null; importPicker.launch(arrayOf("video/*")) }) { Text("Import video") }
            }

            // ===== (4.0-C) Find solves in the background: one slim line, tap it for every video =====
            ScanProgressPanel(
                onOpen = { job -> d?.footage?.firstOrNull { it.id == job.footageId }?.let { openFootage(it, d.openable[it.id] == true) } },
                onChoose = { job -> asking = job },
                onHints = { job -> hintsFor = job.footageId },
                onAgain = { job -> AnalysisQueue.again(context, job, null) },
                // (4.1) the places still to check, not what the scan first found; until the Gallery has loaded, what the scan found
                placesOf = { job -> if (d == null) job.outcome?.maybeMissed ?: 0 else d.hints[job.footageId]?.size ?: 0 },
                modifier = Modifier.padding(bottom = 4.dp)
            )

            // ===== the two tabs =====
            TabRow(selectedTabIndex = ui.tab) {
                Tab(selected = ui.tab == 0, onClick = { if (!ui.selectingVideos) ui.tab = 0 }, text = { Text("Clips") })
                Tab(selected = ui.tab == 1, onClick = { if (!ui.selecting) ui.tab = 1 }, text = { Text("Sessions") })
            }

            // ===== view switch, sort and filter; (4.0) Clip settings at the right, light blue with a gear (owner, 2026-11-26/27).
            // While ticking it hides: the selection bar has its own Clip settings for the ticked items, and two buttons with one name
            // that do different things confuse. Sort and Filter stay (filter, then All, then Find solves) =====
            // narrower padding than a standard button, so the four fit on one line on a usual phone
            val compact = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                FlowRow(
                    Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val grid = if (ui.tab == 0) ui.clipsGrid else ui.footageGrid
                    OutlinedButton(contentPadding = compact, onClick = {
                        if (ui.tab == 0) ui.clipsGrid = !ui.clipsGrid else ui.footageGrid = !ui.footageGrid
                        ui.save()
                    }) { Text(if (grid) "List view" else "Grid view") }
                    if (ui.tab == 0) {
                        OutlinedButton(onClick = { showSort = true }, contentPadding = compact) { Text("Sort") }
                        OutlinedButton(onClick = { showFilter = true }, contentPadding = compact) { Text(if (ui.filterActive) "Filter \u2022" else "Filter") }
                    } else {
                        SortMenu(
                            ui.footageSort.label, FootageSort.entries.map { it to it.label }, compact,
                            toggle = "Group by month", toggleOn = ui.footageByMonth, onToggle = { ui.footageByMonth = !ui.footageByMonth; ui.save() }
                        ) { ui.footageSort = it; ui.save() }
                        OutlinedButton(onClick = { showScanFilter = true }, contentPadding = compact) { Text(if (ui.scanFilter != ScanFilter.ANY) "Filter \u2022" else "Filter") }
                    }
                }
                if (!ui.selecting && !ui.selectingVideos) {
                    FilledTonalButton(
                        onClick = { showClipDefaults = true },
                        contentPadding = PaddingValues(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp)
                    ) {
                        GearIcon(MaterialTheme.colorScheme.onSecondaryContainer, 18.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("Clip settings", maxLines = 1)
                    }
                }
            }
            if (ui.tab == 1) {
                // (4.0-C) sessions and single solves in one list, or one of them
                Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (k in FootageKind.entries) ChoiceChip(k.label, ui.footageKind == k) { ui.footageKind = k; ui.save() }
                    }
                    FoldAllButton(videoRows)
                }
                // (4.0) the scan filter, as a chip that removes it
                if (ui.scanFilter != ScanFilter.ANY) {
                    Row(Modifier.padding(bottom = 4.dp)) { ActiveFilterChip("Scan: " + ui.scanFilter.label) { ui.scanFilter = ScanFilter.ANY; ui.save() } }
                }
            }
            if (ui.tab == 0) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Sorted by " + ui.clipKeys.joinToString(", then ") { it.short } +
                                (if (ui.clipsGrid) "  |  pinch the grid to resize" else ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(bottom = 4.dp)
                    )
                    FoldAllButton(clipRows)
                }
                // ===== what the Clips tab is filtered by: one chip per filter, tap a chip to remove that filter =====
                if (d != null && ui.filterActive) {
                    val known = d.footage.map { it.id }
                    val shownVideos = known.filter { it !in ui.hidden }
                    val videoLabel = when {
                        ui.hidden.isEmpty() -> null
                        shownVideos.isEmpty() -> "No videos"
                        shownVideos.size == 1 -> "Video: " + (d.footage.firstOrNull { it.id == shownVideos[0] }?.title ?: "1 video")
                        else -> "${shownVideos.size} of ${known.size} videos"
                    }
                    val exportLabel = when (ui.exportFilter) {
                        ExportFilter.ALL -> null
                        ExportFilter.EXPORTED -> "Exported only"
                        ExportFilter.NOT_EXPORTED -> "Not exported only"
                    }
                    val puzzleLabel = ui.puzzleFilter?.let { "Event: " + it.ifEmpty { "not tagged" } }
                    val sharedLabel = ui.sharedFilter?.let { if (it.isEmpty()) "Not shared yet" else "Shared on: $it" }
                    // (4.0) every filter counts, so Clear all shows with two of any kind
                    val active = listOfNotNull(
                        videoLabel, exportLabel, if (ui.checkOnly) "Needs a check" else null, if (ui.newOnly) "New only" else null, puzzleLabel,
                        sharedLabel, ui.cubeFilter, ui.placeFilter, if (ui.penaltyFilter != PenaltyFilter.ANY) "Penalty" else null, ui.fasterThan
                    ).size
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (videoLabel != null) ActiveFilterChip(videoLabel) { ui.hidden = emptySet(); ui.save() }
                        if (exportLabel != null) ActiveFilterChip(exportLabel) { ui.exportFilter = ExportFilter.ALL; ui.save() }
                        if (ui.checkOnly) ActiveFilterChip("Needs a check") { ui.checkOnly = false; ui.save() }
                        if (ui.newOnly) ActiveFilterChip("New only") { ui.newOnly = false; ui.save() }
                        if (puzzleLabel != null) ActiveFilterChip(puzzleLabel) { ui.puzzleFilter = null; ui.save() }
                        if (sharedLabel != null) ActiveFilterChip(sharedLabel) { ui.sharedFilter = null; ui.save() }
                        ui.cubeFilter?.let { ActiveFilterChip("Cube: " + it.ifEmpty { "not tagged" }) { ui.cubeFilter = null; ui.save() } }
                        ui.placeFilter?.let { ActiveFilterChip("Place: " + it.ifEmpty { "not tagged" }) { ui.placeFilter = null; ui.save() } }
                        if (ui.penaltyFilter != PenaltyFilter.ANY) ActiveFilterChip("Penalty: " + ui.penaltyFilter.label) { ui.penaltyFilter = PenaltyFilter.ANY; ui.save() }
                        ui.fasterThan?.let { ActiveFilterChip("Faster than ${formatSeconds(it)} s") { ui.fasterThan = null; ui.save() } }
                        if (active >= 2) {
                            Text(
                                "Clear all",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { ui.clearClipFilters() }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
            if (message.isNotEmpty()) {
                InfoNote(
                    message,
                    modifier = Modifier.padding(bottom = 6.dp),
                    kind = kindOfMessage(message),
                    action = "OK",
                    onAction = { message = "" }
                )
            }

            // ===== the content: two pages (Clips, Footage) you can swipe between =====
            HorizontalPager(state = tabPager, userScrollEnabled = !ui.selecting, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
                Box(
                    Modifier
                        .fillMaxSize()
                        .pinchColumns(
                            { step ->
                                if (page == 0 && ui.clipsGrid) {
                                    ui.clipsColumns = (ui.clipsColumns + step).coerceIn(MIN_COLUMNS, MAX_COLUMNS)
                                    ui.save()
                                } else if (page == 1 && ui.footageGrid) {
                                    ui.footageColumns = (ui.footageColumns + step).coerceIn(MIN_COLUMNS, MAX_COLUMNS)
                                    ui.save()
                                }
                            },
                            { scale -> pinchScale = scale },
                            { pinchEnd++ }
                        )
                        .graphicsLayer { scaleX = pinchScale; scaleY = pinchScale }
                ) {
                    if (loadError.isNotEmpty()) {
                        Text(loadError, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                    } else if (d == null) {
                        Text("Loading...", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                    } else if (d.footage.isEmpty()) {
                        InfoNote(
                            title = "Nothing here yet",
                            text = "Tap Import video, then press Find solves. Every session you scan is kept here.",
                            modifier = Modifier.padding(12.dp)
                        )
                    } else if (page == 0) {
                        val shown = shownClips
                        val rows = clipRows
                        val vis = visibleClips                  // (4.0) what is on screen: folded groups left out
                        // tap: watch it (or, while choosing, tick it); the corner arrows: watch it while choosing.
                        // Long-press (and drag) is handled by the grid or list itself: see dragToSelect.
                        // (the tap Android sends when the finger lifts after a long-press is ignored)
                        val onTap: (GalleryClip) -> Unit = { clip ->
                            if (!drag.longPressed) {
                                if (ui.selecting) toggleSelect(clip, d.openable) else ui.openViewer(vis, clip)
                            }
                        }
                        val onPreview: (GalleryClip) -> Unit = { clip -> if (!drag.longPressed) ui.openViewer(vis, clip) }
                        // which clip is under a point of the grid or list (null = none, e.g. the gap between two pictures)
                        fun rowAt(pos: Offset): Int? = if (ui.clipsGrid) {
                            clipsGridState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
                                pos.x >= info.offset.x && pos.x < info.offset.x + info.size.width &&
                                        pos.y >= info.offset.y && pos.y < info.offset.y + info.size.height
                            }?.index
                        } else {
                            clipsListState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
                                pos.y >= info.offset && pos.y < info.offset + info.size
                            }?.index
                        }
                        fun indexAt(pos: Offset): Int? = rowAt(pos)?.let { (rows.getOrNull(it) as? GroupRow.Item)?.visibleIndex }
                        fun viewportHeight(): Int =
                            if (ui.clipsGrid) clipsGridState.layoutInfo.viewportSize.height else clipsListState.layoutInfo.viewportSize.height
                        // the finger is over clip [to]: every clip from the first one to [to] is ticked (or unticked); going back undoes it
                        fun dragOver(to: Int) {
                            val a = drag.anchor
                            if (a < 0) return
                            drag.last = to
                            val range = (minOf(a, to)..maxOf(a, to)).mapNotNull { vis.getOrNull(it) }
                                .filter { selectable(it, d.openable) }
                                .map { it.listKey }.toSet()
                            ui.selected = if (drag.ticking) drag.base + range else drag.base - range
                        }
                        // a long-press on clip [i]: start choosing (or carry on), and tick it, or untick it if it was ticked
                        fun dragStart(i: Int): Boolean {
                            val clip = vis.getOrNull(i) ?: return false
                            if (!selectable(clip, d.openable)) {
                                message = notSelectableReason(clip, d.openable)
                                return false
                            }
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (!ui.selecting) {
                                ui.selected = emptySet()
                                ui.selecting = true
                            }
                            drag.base = ui.selected
                            drag.ticking = clip.listKey !in ui.selected
                            drag.anchor = i
                            dragging = true
                            dragOver(i)
                            return true
                        }
                        val dragModifier = Modifier.dragToSelect(
                            key = vis, drag = drag,
                            indexAt = { indexAt(it) }, viewportHeight = { viewportHeight() },
                            onStart = { dragStart(it) }, onOver = { dragOver(it) },
                            onSpeed = { autoScroll = it }, onEnd = { dragging = false }
                        )
                        // while the finger rests near the top or bottom edge, the list keeps scrolling and the ticked range follows it
                        LaunchedEffect(autoScroll) {
                            if (autoScroll != 0f) {
                                while (true) {
                                    if (ui.clipsGrid) clipsGridState.scrollBy(autoScroll) else clipsListState.scrollBy(autoScroll)
                                    val i = indexAt(drag.finger)
                                    if (i != null && i != drag.last) dragOver(i)
                                    delay(16)
                                }
                            }
                        }
                        if (shown.isEmpty()) {
                            Text(
                                if (ui.filterActive) "No clips match the filter. Remove a filter above, or tap Filter."
                                else "No clips yet. Tap Import video: CubeCut finds the solves by itself.",
                                style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp)
                            )
                        } else if (ui.clipsGrid) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(ui.clipsColumns),
                                state = clipsGridState,
                                contentPadding = PaddingValues(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(if (ui.clipsColumns >= 5) 4.dp else 8.dp),
                                verticalArrangement = Arrangement.spacedBy(if (ui.clipsColumns >= 5) 4.dp else 8.dp),
                                userScrollEnabled = !dragging,
                                modifier = Modifier.fillMaxSize().then(dragModifier)
                            ) {
                                gridItems(rows, key = { it.rowKey }, span = { GridItemSpan(if (it is GroupRow.Heading) maxLineSpan else 1) }) cell@{ row ->
                                    if (row is GroupRow.Heading) {
                                        ClipGroupHeading(row, Modifier.animateItem(), clipGroupSelect(row.group.items, d)) { toggleFold(row.group.key) }
                                        return@cell
                                    }
                                    val clip = (row as GroupRow.Item).item
                                    ClipCell(
                                        clip, d.openable, ui.clipsColumns, ui.selecting, clip.listKey in ui.selected, Modifier.animateItem(),
                                        highlight = if (flashKey == "c_" + clip.listKey) flashLevel else 0f,
                                        isNew = isNewClip(clip, ui),
                                        onPreview = { onPreview(clip) }
                                    ) { onTap(clip) }
                                }
                            }
                        } else {
                            LazyColumn(
                                Modifier.fillMaxSize().then(dragModifier),
                                state = clipsListState,
                                contentPadding = PaddingValues(bottom = 8.dp),
                                userScrollEnabled = !dragging
                            ) {
                                listItems(rows, key = { it.rowKey }) cell@{ row ->
                                    if (row is GroupRow.Heading) {
                                        ClipGroupHeading(row, Modifier.animateItem(), clipGroupSelect(row.group.items, d)) { toggleFold(row.group.key) }
                                        return@cell
                                    }
                                    val clip = (row as GroupRow.Item).item
                                    ClipRow(
                                        clip, d.openable, ui.selecting, clip.listKey in ui.selected,
                                        highlight = if (flashKey == "c_" + clip.listKey) flashLevel else 0f,
                                        isNew = isNewClip(clip, ui),
                                        onPreview = { onPreview(clip) }
                                    ) { onTap(clip) }
                                }
                            }
                        }
                    } else {
                        val shown = shownVideos
                        val rows = videoRows
                        val vis = visibleVideos                 // (4.0) what is on screen: folded months left out
                        // (4.0) hold a card, then drag over others to tick them all, as on the Clips tab (owner, 2026-11-26)
                        fun videoRowAt(pos: Offset): Int? = if (ui.footageGrid) {
                            footageGridState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
                                pos.x >= info.offset.x && pos.x < info.offset.x + info.size.width &&
                                        pos.y >= info.offset.y && pos.y < info.offset.y + info.size.height
                            }?.index
                        } else {
                            footageListState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
                                pos.y >= info.offset && pos.y < info.offset + info.size
                            }?.index
                        }
                        fun videoIndexAt(pos: Offset): Int? = videoRowAt(pos)?.let { (rows.getOrNull(it) as? GroupRow.Item)?.visibleIndex }
                        fun videoViewport(): Int =
                            if (ui.footageGrid) footageGridState.layoutInfo.viewportSize.height else footageListState.layoutInfo.viewportSize.height
                        fun videoDragOver(to: Int) {
                            val a = videoDrag.anchor
                            if (a < 0) return
                            videoDrag.last = to
                            val range = (minOf(a, to)..maxOf(a, to)).mapNotNull { vis.getOrNull(it) }
                                .filter { !AnalysisQueue.isBusy(it.id) }.map { it.id }.toSet()
                            ui.selectedVideos = if (videoDrag.ticking) videoDrag.baseIds + range else videoDrag.baseIds - range
                            ui.selectingVideos = ui.selectedVideos.isNotEmpty()
                        }
                        fun videoDragStart(i: Int): Boolean {
                            val f = vis.getOrNull(i) ?: return false
                            if (ui.selecting) return false
                            if (AnalysisQueue.isBusy(f.id)) {
                                message = "\"${f.title}\" is being scanned. Wait, or cancel it in the progress list."
                                return false
                            }
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (!ui.selectingVideos) {
                                ui.selectedVideos = emptySet()
                                ui.selectingVideos = true
                            }
                            videoDrag.baseIds = ui.selectedVideos
                            videoDrag.ticking = f.id !in ui.selectedVideos
                            videoDrag.anchor = i
                            videoDragging = true
                            videoDragOver(i)
                            return true
                        }
                        val videoDragModifier = Modifier.dragToSelect(
                            key = vis, drag = videoDrag,
                            indexAt = { videoIndexAt(it) }, viewportHeight = { videoViewport() },
                            onStart = { videoDragStart(it) }, onOver = { videoDragOver(it) },
                            onSpeed = { videoAutoScroll = it }, onEnd = { videoDragging = false }
                        )
                        LaunchedEffect(videoAutoScroll) {
                            if (videoAutoScroll != 0f) {
                                while (true) {
                                    if (ui.footageGrid) footageGridState.scrollBy(videoAutoScroll) else footageListState.scrollBy(videoAutoScroll)
                                    val i = videoIndexAt(videoDrag.finger)
                                    if (i != null && i != videoDrag.last) videoDragOver(i)
                                    delay(16)
                                }
                            }
                        }
                        // (the tap Android sends when the finger lifts after a long-press is ignored)
                        val onVideoTap: (Footage) -> Unit = { f ->
                            if (!videoDrag.longPressed) {
                                if (ui.selectingVideos) toggleVideo(f) else openFootage(f, d.openable[f.id] == true)
                            }
                        }
                        if (shown.isEmpty()) {
                            // (4.1) videos are there but the filter or the switch hides them all: say that, not "No videos yet"
                            val filtered = ui.scanFilter != ScanFilter.ANY && d.footage.isNotEmpty()
                            InfoNote(
                                title = if (filtered) "No videos match the filter"
                                else if (ui.footageKind == FootageKind.SINGLES) "No single solves yet"
                                else if (d.footage.isNotEmpty()) "No sessions yet" else "No videos yet",
                                text = if (filtered) "Tap \"Scan: ${ui.scanFilter.label}\" above to remove it."
                                else if (ui.footageKind == FootageKind.SINGLES) "A video with one solve shows here."
                                else if (d.footage.isNotEmpty()) "Your videos are all single solves. Tap All to see them."
                                else "Tap Import video. CubeCut finds the solves by itself.",
                                modifier = Modifier.padding(12.dp)
                            )
                        } else if (ui.footageGrid) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(ui.footageColumns),
                                state = footageGridState,
                                contentPadding = PaddingValues(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(if (ui.footageColumns >= 5) 4.dp else 8.dp),
                                verticalArrangement = Arrangement.spacedBy(if (ui.footageColumns >= 5) 4.dp else 8.dp),
                                userScrollEnabled = !videoDragging,
                                modifier = Modifier.fillMaxSize().then(videoDragModifier)
                            ) {
                                gridItems(rows, key = { it.rowKey }, span = { GridItemSpan(if (it is GroupRow.Heading) maxLineSpan else 1) }) cell@{ row ->
                                    if (row is GroupRow.Heading) {
                                        VideoGroupHeading(row, Modifier.animateItem(), videoGroupSelect(row.group.items)) { toggleFold(row.group.key) }
                                        return@cell
                                    }
                                    val f = (row as GroupRow.Item).item
                                    FootageCell(
                                        f, statsById[f.id], d.openable[f.id] == true, f.id in ui.hidden, ui.footageColumns, Modifier.animateItem(),
                                        highlight = if (flashKey == "f_${f.id}") flashLevel else 0f,
                                        selecting = ui.selectingVideos, selected = f.id in ui.selectedVideos,
                                        hintCount = d.hints[f.id]?.size ?: 0, onHints = { hintsFor = f.id },
                                        onMenu = { footageMenu = f }
                                    ) { onVideoTap(f) }
                                }
                            }
                        } else {
                            LazyColumn(
                                Modifier.fillMaxSize().then(videoDragModifier), state = footageListState,
                                contentPadding = PaddingValues(bottom = 8.dp), userScrollEnabled = !videoDragging
                            ) {
                                listItems(rows, key = { it.rowKey }) cell@{ row ->
                                    if (row is GroupRow.Heading) {
                                        VideoGroupHeading(row, Modifier.animateItem(), videoGroupSelect(row.group.items)) { toggleFold(row.group.key) }
                                        return@cell
                                    }
                                    val f = (row as GroupRow.Item).item
                                    FootageRow(
                                        f, statsById[f.id], d.openable[f.id] == true, f.id in ui.hidden,
                                        highlight = if (flashKey == "f_${f.id}") flashLevel else 0f,
                                        selecting = ui.selectingVideos, selected = f.id in ui.selectedVideos,
                                        hintCount = d.hints[f.id]?.size ?: 0, onHints = { hintsFor = f.id },
                                        onMenu = { footageMenu = f }
                                    ) { onVideoTap(f) }
                                }
                            }
                        }
                    }
                }
            }

            AuthorCreditLine { showAbout = true }
        }

        // ===== the clip viewer, on top of the gallery =====
        val detail = ui.detail
        if (detail != null && d != null) {
            ClipViewer(
                list = ui.detailList,
                startKey = detail.listKey,
                allClips = d.clips,
                openable = d.openable,
                stats = statsById,
                skipSeconds = ui.skipSeconds,
                onSkipChange = { ui.skipSeconds = it; ui.save() },
                autoReplay = ui.autoReplay,
                onAutoReplayChange = { ui.autoReplay = it; ui.save() },
                showHint = !ui.swipeHintSeen,
                onHintSeen = {
                    if (!ui.swipeHintSeen) {
                        ui.swipeHintSeen = true
                        ui.save()
                    }
                },
                onBack = { last ->
                    ui.detail = null
                    ui.flashClip = last     // point out the clip you were last on (it may not be the one you opened)
                    ui.refresh++            // pick up what was changed in the viewer (notes, switches, exports)
                },
                onOpenEditor = { c ->
                    ui.detail = null
                    onOpenEditor(EditorRequest(Uri.parse(c.footage.uri), c.cut.stopSec))
                },
                onReconnect = { f ->
                    relinkFor = f
                    picker.launch(arrayOf("video/*"))
                },
                onShowSession = { f ->
                    ui.detail = null
                    ui.refresh++
                    ui.hidden = d.footage.map { it.id }.filter { it != f.id }.toSet()
                    ui.save()
                    ui.tab = 0
                },
                onTrashExport = { e ->
                    ui.detail = null
                    startTrash(PendingTrash(null, e, true))
                },
                onTrashOldExport = { e -> startTrash(PendingTrash(null, e, true)) },
                selection = if (ui.selecting) ui.selected else null,
                onToggleSelect = { c -> toggleSelect(c, d.openable) },
                onSingleSaved = { f, stop -> ui.detail = null; showSolve(f.id, stop) },
                onDeleteVideo = { f -> ui.detail = null; ui.refresh++; confirmTrashFootage = f },
                onForget = { f -> ui.detail = null; ui.refresh++; forgetting = f },
                onSeen = { c ->
                    if (isNewClip(c, ui)) {
                        ui.seenKeys = ui.seenKeys + c.listKey
                        scope.launch(Dispatchers.IO) { try { SessionStore.markCutSeen(context, c.footage.id, c.cut.stopSec) } catch (e: Exception) { } }
                    }
                },
                batchRunning = batchDone >= 0,
                asksWhileChoosing = ui.detailAsksStart,
                onSolveDeleted = { c ->
                    ui.detail = null
                    // (4.0) the solves after it move up a number, so their ticks ("video:number") move with them; before, a tick
                    // landed on the solve after the one ticked (reachable from Watch them, which opens clips that need a check)
                    val prefix = "${c.footage.id}:"
                    ui.selected = ui.selected.mapNotNull { k ->
                        val i = if (k.startsWith(prefix)) k.removePrefix(prefix).toIntOrNull() else null
                        when {
                            k == c.listKey -> null
                            i != null && i > c.index -> prefix + (i - 1)
                            else -> k
                        }
                    }.toSet()
                    ui.refresh++
                    message = "Deleted: " + c.title
                }
            )
        }

        // ===== "Export N clips?" =====
        if (askExport && d != null) {
            val chosen = shownClips.filter { it.listKey in ui.selected && exportable(it, d.openable) } +
                    d.clips.filter { it.listKey in ui.selected && exportable(it, d.openable) && it !in shownClips }
            val skippedN = d.clips.count { it.listKey in ui.selected && !exportable(it, d.openable) }   // (3.1-E) ticked, but only a file is left
            val again = chosen.count { it.exported != null }
            val fresh = chosen.filter { it.exported == null }
            // (4.0, owner 2026-12-03) competition clips that may start after their solve: one warning here, and Watch them opens them one
            // by one with the start question (the clips the viewer would ask about: not those that need a check for another reason)
            val late = chosen.filter { !it.footage.isSingle && it.index >= 0 && !it.needsCheck && mayStartLate(it.cut) }
            // (4.0, owner 2026-12-04) ticked clips that still need a check (their time or their clip may be wrong): one more line, and
            // Watch them opens these too; in the viewer each shows its check line with It's fine / Not a solve. A misread competition
            // time (13.609 read 3.609) is both: flagged, and its clip starts late without the scramble.
            val flagged = chosen.filter { it.needsCheck }
            val lateKeys = late.map { it.listKey }.toSet()
            val toWatch = chosen.filter { it.needsCheck || it.listKey in lateKeys }
            // Nothing exported before: a plain "Export N clips?". Some exported before: the title says so, a note says what exporting
            // again does, and the choices are stacked buttons, the new clips only first.
            AlertDialog(
                onDismissRequest = { askExport = false },
                title = {
                    Text(
                        when {
                            again == 0 -> "Export ${chosen.size} ${if (chosen.size == 1) "clip" else "clips"}?"
                            fresh.isEmpty() -> "${if (again == 1) "This clip was" else "All $again were"} exported before"
                            else -> "$again of ${chosen.size} were exported before"
                        }
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (late.isNotEmpty()) {
                            InfoNote(
                                kind = NoteKind.CHECK,
                                text = "${clipsText(late.size, "competition clip")} may start after the solve. " +
                                        if (late.size == 1) "Best to watch it before exporting." else "Best to watch each one before exporting."
                            )
                        }
                        if (flagged.isNotEmpty()) {
                            InfoNote(
                                kind = NoteKind.CHECK,
                                text = if (flagged.size == 1) "1 clip still needs a check. Its time or its clip may be wrong."
                                    else "${flagged.size} clips still need a check. Their times or clips may be wrong."
                            )
                        }
                        if (again > 0) {
                            InfoNote(
                                kind = NoteKind.CHECK,
                                text = "Exporting again makes a second copy. The first files stay."
                            )
                        }
                        if (skippedN > 0) {
                            InfoNote(
                                "${clipsText(skippedN, "ticked clip")} ${if (skippedN == 1) "has" else "have"} only a file left. " +
                                        "Export skips ${if (skippedN == 1) "it" else "them"}."
                            )
                        }
                        Text("Saved in Movies/CubeCut.", style = MaterialTheme.typography.bodyMedium)
                    }
                },
                confirmButton = {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.End) {
                        if (again == 0) {
                            Button(onClick = { askExport = false; runBatchExport(chosen) }, enabled = chosen.isNotEmpty()) { Text("Export") }
                        } else {
                            if (fresh.isNotEmpty()) {
                                Button(onClick = { askExport = false; runBatchExport(fresh) }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Export only the ${fresh.size} new")
                                }
                            }
                            OutlinedButton(onClick = { askExport = false; runBatchExport(chosen) }, modifier = Modifier.fillMaxWidth()) {
                                Text(if (fresh.isEmpty()) "Export again" else "Export all ${chosen.size}, $again again")
                            }
                        }
                        Row {
                            if (toWatch.isNotEmpty()) {
                                TextButton(onClick = { askExport = false; ui.openViewer(toWatch, toWatch.first(), asksStart = true) }) {
                                    Text(if (toWatch.size == 1) "Watch it" else "Watch them")
                                }
                            }
                            TextButton(onClick = { askExport = false }) { Text("Cancel") }
                        }
                    }
                }
            )
        }

        // ===== (4.1) "Share N clips?": some ticked clips have no file yet. They are exported first, then the share window opens =====
        if (askShare && d != null) {
            val ticked = inSolveOrder(d.clips.filter { it.listKey in ui.selected })
            val toExport = ticked.filter { shareFileOf(it, d.openable) == null && exportable(it, d.openable) }
            val sharedN = ticked.count { shareFileOf(it, d.openable) != null } + toExport.size
            val leftN = ticked.size - sharedN
            // the same two warnings as Export N clips?, for the clips about to be exported
            val late = toExport.filter { !it.footage.isSingle && it.index >= 0 && !it.needsCheck && mayStartLate(it.cut) }
            val flagged = toExport.filter { it.needsCheck }
            val toWatch = toExport.filter { it.needsCheck || it in late }
            AlertDialog(
                onDismissRequest = { askShare = false },
                title = { Text("Share ${clipsText(sharedN, "clip")}?") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        InfoNote(
                            (if (toExport.size == sharedN) "Not exported yet." else "${toExport.size} of them ${if (toExport.size == 1) "isn't" else "aren't"} exported yet.") +
                                    " CubeCut exports ${if (toExport.size == 1) "it" else "them"} first, then opens the share window."
                        )
                        if (late.isNotEmpty()) {
                            InfoNote(
                                kind = NoteKind.CHECK,
                                text = "${clipsText(late.size, "competition clip")} may start after the solve. " +
                                        if (late.size == 1) "Best to watch it first." else "Best to watch each one first."
                            )
                        }
                        if (flagged.isNotEmpty()) {
                            InfoNote(
                                kind = NoteKind.CHECK,
                                text = if (flagged.size == 1) "1 clip still needs a check. Its time or its clip may be wrong."
                                    else "${flagged.size} clips still need a check. Their times or clips may be wrong."
                            )
                        }
                        if (leftN > 0) {
                            InfoNote("${clipsText(leftN, "ticked clip")} ${if (leftN == 1) "has" else "have"} no file and can't be exported. Share leaves ${if (leftN == 1) "it" else "them"} out.")
                        }
                        Text("Saved in Movies/CubeCut.", style = MaterialTheme.typography.bodyMedium)
                    }
                },
                confirmButton = {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.End) {
                        Button(onClick = {
                            askShare = false
                            runBatchExport(toExport) { newFiles ->
                                // every ticked clip in the order it was solved: the files it had, and the ones just made
                                val files = ticked.mapNotNull { shareFileOf(it, d.openable) ?: newFiles[it.listKey] }
                                val problem = shareClipFiles(context, files)
                                if (problem.isNotEmpty()) message = problem
                            }
                        }) {
                            ShareIcon(LocalContentColor.current, 18.dp)
                            Spacer(Modifier.width(6.dp))
                            Text("Export and share")
                        }
                        Row {
                            if (toWatch.isNotEmpty()) {
                                TextButton(onClick = { askShare = false; ui.openViewer(toWatch, toWatch.first(), asksStart = true) }) {
                                    Text(if (toWatch.size == 1) "Watch it" else "Watch them")
                                }
                            }
                            TextButton(onClick = { askShare = false }) { Text("Cancel") }
                        }
                    }
                }
            )
        }

        // ===== (3.1-E) "Delete N exported files?": the bin in the selection header. Trash only (ADR-0008), one request for all =====
        if (askDelete && d != null) {
            val ticked = d.clips.filter { it.listKey in ui.selected }
            val withFile = ticked.filter { it.exported != null }
            val files = withFile.mapNotNull { it.exported }
            val leavingN = withFile.count { it.exportOnly || it.solveDeleted }   // nothing but the file is left: the clip disappears
            val lastCopyN = withFile.count { it.exportOnly }                     // (4.0-E) ...and its original video is gone
            val noFileN = ticked.size - withFile.size
            AlertDialog(
                onDismissRequest = { askDelete = false },
                title = { Text(if (files.size == 1) "Delete 1 exported file?" else "Delete ${files.size} exported files?") },
                text = {
                    Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                        if (lastCopyN > 0) {
                            InfoNote(
                                kind = NoteKind.PROBLEM,
                                title = if (lastCopyN == 1) "1 is the last copy of its solve" else "$lastCopyN are the last copy of their solve",
                                text = if (lastCopyN == 1) "Its original video is deleted. Restore within about 30 days, then it's gone for good."
                                else "Their original videos are deleted. Restore within about 30 days, then they're gone for good.",
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }
                        EffectLine(Effect.GOES, "${clipsText(files.size, "file")} in Movies/CubeCut ${if (files.size == 1) "goes" else "go"} to the phone's trash")
                        if (leavingN > 0) EffectLine(Effect.GOES, "${clipsText(leavingN, "clip")} ${if (leavingN == 1) "leaves" else "leave"} the Gallery (only the file was left)")
                        if (leavingN < files.size) EffectLine(Effect.STAYS, "Solves, cuts and notes stay in CubeCut")
                        EffectLine(Effect.UNDO, "Restore from Recently deleted within about 30 days")
                        Spacer(Modifier.height(8.dp))
                        if (noFileN > 0) {
                            Text(
                                "${clipsText(noFileN, "ticked clip")} ${if (noFileN == 1) "has" else "have"} no file. Nothing happens to ${if (noFileN == 1) "it" else "them"}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            "Android asks you to confirm next.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        DangerButton(if (files.size == 1) "Delete 1 file" else "Delete ${files.size} files") {
                            askDelete = false
                            startBatchTrash(files)
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { askDelete = false }) { Text("Cancel") } }
            )
        }

        // ===== batch export progress (blocks the screen until it is done) =====
        if (batchDone >= 0) {
            AlertDialog(
                onDismissRequest = { },
                properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
                title = { Text("Exporting clips") },
                text = {
                    Column {
                        Text("Clip ${min(batchDone + 1, batchTotal)} of $batchTotal", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { if (batchTotal > 0) batchDone.toFloat() / batchTotal else 0f },
                            modifier = Modifier.fillMaxWidth().height(10.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("Keep CubeCut open until it is done.", style = MaterialTheme.typography.bodySmall)
                    }
                },
                confirmButton = { }
            )
        }

        // ===== (4.0) how to film: by itself on the first launch, then from the i =====
        if (showGuide || !ui.filmingGuideSeen) {
            FilmingGuide(onDismiss = {
                showGuide = false
                if (!ui.filmingGuideSeen) { ui.filmingGuideSeen = true; ui.save() }
            })
        }

        // ===== settings =====
        if (showSettings) {
            AlertDialog(
                onDismissRequest = { showSettings = false },
                title = { Text("Settings") },
                text = {
                    Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                        Text("Appearance", style = MaterialTheme.typography.labelLarge)
                        for (m in ThemeMode.entries) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { ui.themeMode = m; ui.save() },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = ui.themeMode == m, onClick = { ui.themeMode = m; ui.save() })
                                Text(m.label, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        TextButton(onClick = { ui.swipeHintSeen = false; ui.save(); showSettings = false }) {
                            Text("Show the \"swipe up for more\" hint again")
                        }
                    }
                },
                confirmButton = { Button(onClick = { showSettings = false }) { Text("Done") } }
            )
        }

        // ===== sort window (up to three levels) =====
        if (showSort) {
            val k1 = ui.clipKeys.getOrNull(0) ?: ClipKey.DAY_NEWEST
            val k2 = ui.clipKeys.getOrNull(1)
            val k3 = ui.clipKeys.getOrNull(2)
            AlertDialog(
                onDismissRequest = { showSort = false },
                title = { Text("Sort clips") },
                text = {
                    Column {
                        Text(
                            "Clips follow the first choice. Ties follow the next one. " +
                                    "Example: Date, then Solve time = each day's solves, fastest first. Grouped: within each group.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        // (4.0) groups with a heading each; the sort below orders the clips within each group
                        GroupPicker(ui.clipGroup) { ui.clipGroup = it; ui.save() }
                        LevelPicker("Sort by", k1, false, true) { pick ->
                            ui.clipKeys = listOfNotNull(pick, k2, k3); ui.save()
                        }
                        LevelPicker("Then by", k2, true, true) { pick ->
                            ui.clipKeys = if (pick == null) listOf(k1) else listOfNotNull(k1, pick, k3); ui.save()
                        }
                        LevelPicker("Then by", k3, true, k2 != null) { pick ->
                            ui.clipKeys = listOfNotNull(k1, k2, pick); ui.save()
                        }
                    }
                },
                confirmButton = { Button(onClick = { showSort = false }) { Text("Done") } }
            )
        }

        // ===== filter window: every filter as a row of chips, so all of them are on screen at once; the videos have their own window =====
        if (showFilter && d != null) {
            AlertDialog(
                onDismissRequest = { showFilter = false },
                title = { Text("Filter clips") },
                text = {
                    Column(
                        Modifier
                            .heightIn(max = 560.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChips(
                            "Show",
                            listOf(ExportFilter.ALL to "All", ExportFilter.EXPORTED to "Exported", ExportFilter.NOT_EXPORTED to "Not exported"),
                            ui.exportFilter
                        ) { ui.exportFilter = it; ui.save() }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { ui.checkOnly = !ui.checkOnly; ui.save() },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides FILTER_CHIP_TOUCH) {
                                Checkbox(checked = ui.checkOnly, onCheckedChange = { ui.checkOnly = it; ui.save() })
                            }
                            Text("Only clips that need a check", style = MaterialTheme.typography.bodyMedium)
                        }
                        // (4.0-D) clips not opened or exported yet
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { ui.newOnly = !ui.newOnly; ui.save() },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides FILTER_CHIP_TOUCH) {
                                Checkbox(checked = ui.newOnly, onCheckedChange = { ui.newOnly = it; ui.save() })
                            }
                            Text("Only new clips", style = MaterialTheme.typography.bodyMedium)
                        }
                        // (3.2-B) the event: only the tags some clip has, plus Not tagged
                        TagFilterSection("Event", d.clips.map { it.puzzle }, EVENTS, ui.puzzleFilter) { ui.puzzleFilter = it; ui.save() }
                        // (4.0-F) the cube model (your own names), where it was filmed, and the penalty set by hand
                        TagFilterSection("Cube", d.clips.map { it.cube }, emptyList(), ui.cubeFilter) { ui.cubeFilter = it; ui.save() }
                        TagFilterSection("Place", d.clips.map { it.place }, PLACES, ui.placeFilter) { ui.placeFilter = it; ui.save() }
                        FilterChips("Penalty", PenaltyFilter.entries.map { it to it.label }, ui.penaltyFilter) { ui.penaltyFilter = it; ui.save() }
                        // (4.0) e.g. 10 = every sub-10 (owner, 2026-11-27)
                        FasterThanField(ui.fasterThan) { ui.fasterThan = it; ui.save() }
                        // (3.2-E) where the clips were shared: every platform, then Not shared yet
                        FilterChips(
                            "Shared on",
                            (listOf<String?>(null) + SOCIAL_PLATFORMS + listOf("")).map { it to (when (it) { null -> "Any"; "" -> "Not shared yet"; else -> it }) },
                            ui.sharedFilter
                        ) { ui.sharedFilter = it; ui.save() }
                        // the videos: one line here, the list in its own window
                        val shownN = d.footage.count { it.id !in ui.hidden }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showVideoFilter = true }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Videos", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                            Text(
                                if (ui.hidden.isEmpty()) "All (${d.footage.size})" else "$shownN of ${d.footage.size}",
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary
                            )
                            Text("  ›", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                confirmButton = { Button(onClick = { showFilter = false }) { Text("Done") } }
            )
        }

        // ===== which videos the Clips tab shows (opened from the Filter window's Videos line) =====
        if (showVideoFilter && d != null) {
            AlertDialog(
                onDismissRequest = { showVideoFilter = false },
                title = { Text("Show clips from these videos") },
                text = {
                    Column(
                        Modifier
                            .heightIn(max = 460.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Row {
                            TextButton(onClick = { ui.hidden = emptySet(); ui.save() }) { Text("All") }
                            TextButton(onClick = { ui.hidden = d.footage.map { it.id }.toSet(); ui.save() }) { Text("None") }
                        }
                        // (3.2-F) single solves are switched on and off together, so the list stays short. (4.0-C) Any video of one solve.
                        val singles = d.footage.filter { isOneSolve(it, statsById[it.id]) }.map { it.id }
                        if (singles.isNotEmpty()) {
                            val on = singles.any { it !in ui.hidden }
                            Row(
                                Modifier.fillMaxWidth().clickable { ui.hidden = if (on) ui.hidden + singles else ui.hidden - singles.toSet(); ui.save() },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = on, onCheckedChange = { ui.hidden = if (on) ui.hidden + singles else ui.hidden - singles.toSet(); ui.save() })
                                Text("Single solves (${singles.size})", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        for (f in sortFootage(d.footage.filter { !isOneSolve(it, statsById[it.id]) }, FootageSort.NEWEST, statsById)) {
                            val on = f.id !in ui.hidden
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        ui.hidden = if (on) ui.hidden + f.id else ui.hidden - f.id
                                        ui.save()
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = on, onCheckedChange = {
                                    ui.hidden = if (on) ui.hidden + f.id else ui.hidden - f.id
                                    ui.save()
                                })
                                Column {
                                    Text(f.title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        formatDate(dateOf(f)) + "  |  ${statsById[f.id]?.solves ?: 0} " +
                                                (if (d.openable[f.id] == true) "solves" else "exported"),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = { Button(onClick = { showVideoFilter = false }) { Text("Done") } }
            )
        }

        // ===== options for one session =====
        val menuFootage = footageMenu
        if (menuFootage != null && d != null) {
            val canOpenIt = d.openable[menuFootage.id] == true
            val st = statsById[menuFootage.id]
            AlertDialog(
                onDismissRequest = { footageMenu = null },
                title = { Text(menuFootage.title) },
                text = {
                    Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                        Text(
                            formatDate(dateOf(menuFootage)) + "  |  " + formatTime(menuFootage.durationMs) + "\n" +
                                    (if (canOpenIt) "${clipsText(st?.solves ?: 0, "solve")}, ${clipsText(menuFootage.cutCount, "cut")} saved" else clipsText(st?.solves ?: 0, "exported clip")) +
                                    (if (st?.best != null) ", best ${st.bestText}" else "") + "\n" +
                                    (if (menuFootage.lastScanMs > 0) "Last scanned ${formatDate(menuFootage.lastScanMs)}" else "Not scanned yet") +
                                    "\nEvent: " + menuFootage.puzzle.ifEmpty { "not tagged" } +
                                    "\nFile: ${menuFootage.displayName}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (!canOpenIt) {
                            Spacer(Modifier.height(8.dp))
                            InfoNote(
                                kind = NoteKind.CHECK,
                                title = "Can't open the video",
                                text = "Only exported clips are shown. Your saved cuts are safe. Tap Reconnect video below and pick the original to bring every clip back."
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        // the Clips tab then shows only this video's clips; the "Video: ..." chip there undoes it
                        // (4.0-H) the editor is the manual mode: add what CubeCut couldn't read, or clip by hand
                        if (canOpenIt && !menuFootage.isSingle) {
                            TextButton(onClick = { footageMenu = null; onOpenEditor(EditorRequest(Uri.parse(menuFootage.uri), null)) }) { Text("Open in editor") }
                        }
                        TextButton(onClick = {
                            ui.hidden = d.footage.map { it.id }.filter { it != menuFootage.id }.toSet()
                            ui.save()
                            ui.tab = 0
                            footageMenu = null
                        }) { Text("See its clips") }
                        // (4.0-B) while its scan waits or runs, nothing may change the video under it
                        val scanning = AnalysisQueue.isBusy(menuFootage.id)
                        if (!canOpenIt && !scanning) {
                            TextButton(onClick = {
                                relinkFor = menuFootage
                                footageMenu = null
                                picker.launch(arrayOf("video/*"))
                            }) { Text("Reconnect video") }
                        }
                        TextButton(enabled = canOpenIt, onClick = {
                            footageMenu = null
                            selectSession(menuFootage.id, d)
                        }) { Text("Export clips...") }
                        if (menuFootage.trashedMs > 0) {
                            TextButton(onClick = { footageMenu = null; startTrash(PendingTrash(menuFootage, null, false)) }) { Text("Restore video") }
                        }
                        TextButton(onClick = { renaming = menuFootage; footageMenu = null }) { Text("Rename") }
                        TextButton(onClick = { tagVideos = listOf(menuFootage); tagVideosAtImport = false; footageMenu = null }) { Text("Set tags for this video\u2026") }

                        // the two that remove things: apart, at the bottom, in red (each one warns first)
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(10.dp))
                        if (scanning) {
                            InfoNote("Finding solves in this video. Cancel it to delete or forget the video.")
                            TextButton(onClick = { AnalysisQueue.cancel(menuFootage.id) }) { Text("Cancel Find solves") }
                        } else {
                            if (menuFootage.trashedMs == 0L && canOpenIt) {
                                DangerButton("Delete video") { footageMenu = null; confirmTrashFootage = menuFootage }
                                Spacer(Modifier.height(8.dp))
                            }
                            DangerButton("Forget this session") { forgetting = menuFootage; footageMenu = null }
                        }
                    }
                },
                confirmButton = { Button(onClick = { footageMenu = null }) { Text("Close") } }
            )
        }

        // ===== (3.2-B) the tags of the chosen clips =====
        if (tagSelection && d != null) {
            val chosen = d.clips.filter { it.listKey in ui.selected && it.index >= 0 }
            val one = chosen.map { it.footage }.distinctBy { it.id }.singleOrNull()
            TagDialog(
                title = "Tags for ${clipsText(chosen.size, "clip")}",
                // a clip tagged the same as its video counts as following it, so it doesn't make the selection look mixed
                puzzle = chosen.map { normalizeClipTag(it.cut.puzzle, it.footage.puzzle) }.distinct().singleOrNull(),
                cube = chosen.map { normalizeClipTag(it.cut.cube, it.footage.cube) }.distinct().singleOrNull(),
                forClip = true,
                followPuzzle = one?.puzzle,
                followCube = one?.cube,
                kinds = TagKind.forClips,
                knownCubes = knownCubes,
                intro = CLIP_PLACE_NOTE,
                shared = chosen.map { it.sharedList },      // (4.1) Shared on for all the ticked clips at once
                onDismiss = { tagSelection = false },
                onDone = { choice -> tagSelection = false; setTagsForSelected(choice, chosen, d) }
            )
        }

        // ===== (3.2-B, 4.0-F) the tags of whole videos: the Sessions menu, the ticked sessions, or the import of one video =====
        val taggingVideos = tagVideos
        if (taggingVideos != null && taggingVideos.isNotEmpty() && d != null) {
            fun <T> common(get: (Footage) -> T): T? = taggingVideos.map(get).distinct().singleOrNull()
            TagDialog(
                title = when {
                    tagVideosAtImport -> "Tags for the new video"
                    taggingVideos.size == 1 -> "Tags for this video"
                    else -> "Tags for ${taggingVideos.size} videos"
                },
                puzzle = common { it.puzzle },
                cube = common { it.cube },
                place = common { it.place },
                forClip = false,
                kinds = if (tagVideosAtImport) TagKind.entries.filter { it.askOnImport } else TagKind.entries,
                knownCubes = knownCubes,
                intro = if (tagVideosAtImport) "Find solves already runs. Tag it now, or skip and tag it later."
                else "Their clips follow them. Tag odd clips in the Clips tab.",
                dismissLabel = if (tagVideosAtImport) "Skip" else "Cancel",
                onDismiss = { tagVideos = null },
                onDone = { choice ->
                    tagVideos = null
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            for (f in taggingVideos) {
                                try {
                                    SessionStore.updateFootageTags(context, f.id, choice.puzzle ?: f.puzzle)
                                    SessionStore.updateFootageCubePlace(context, f.id, choice.cube, choice.place)
                                } catch (e: Exception) { }
                            }
                        }
                        if (ui.selectingVideos) exitVideoSelection()
                        ui.refresh++
                    }
                }
            )
        }

        // ===== warning before the original video is deleted (moved to the phone's trash: it can be restored) =====
        val trashingFootage = confirmTrashFootage
        if (trashingFootage != null) {
            val its = d?.clipsOf(trashingFootage.id).orEmpty()
            val exportedN = its.count { it.exported != null }
            val notExportedN = its.count { it.cut.included && it.exported == null && !it.exportOnly }
            AlertDialog(
                onDismissRequest = { confirmTrashFootage = null },
                title = { Text("Delete the original video?") },
                text = {
                    Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                        FootageHeader(trashingFootage, d?.openable?.get(trashingFootage.id) == true)
                        Spacer(Modifier.height(12.dp))
                        if (exportedN > 0) EffectLine(Effect.STAYS, "${clipsText(exportedN, "exported clip")} ${if (exportedN == 1) "stays and keeps" else "stay and keep"} playing")
                        if (notExportedN > 0) EffectLine(Effect.GOES, "${clipsText(notExportedN, "clip")} not exported ${if (notExportedN == 1) "leaves" else "leave"} the Gallery")
                        EffectLine(Effect.UNDO, "Restore it within about 30 days. After that it's gone for good.")
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "It goes to the phone's trash. Android asks you to confirm next.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { confirmTrashFootage = null; startTrash(PendingTrash(trashingFootage, null, true)) },
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.danger, contentColor = Color.White)
                    ) { Text("Delete") }
                },
                dismissButton = { TextButton(onClick = { confirmTrashFootage = null }) { Text("Cancel") } }
            )
        }

        // ===== Recently deleted: what CubeCut moved to the trash, with a way back =====
        if (showTrash) {
            val td = trashData
            AlertDialog(
                onDismissRequest = { showTrash = false },
                title = { Text("Recently deleted") },
                text = {
                    Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                        InfoNote(
                            "Android keeps trashed items about 30 days, then deletes them for good. " +
                                    "Restored one in another app? Tap Already restored to clear it here."
                        )
                        if (td == null) {
                            Text("Loading...", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                        } else if (td.videos.isEmpty() && td.clips.isEmpty()) {
                            Text("Nothing here.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                        } else {
                            if (td.videos.isNotEmpty()) {
                                Text("Original videos", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 10.dp))
                                for (v in td.videos) {
                                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(v.title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                "Deleted ${formatDate(v.trashedMs)}  |  ${formatTime(v.durationMs)}",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Button(onClick = { startTrash(PendingTrash(v, null, false)) }) { Text("Restore") }
                                            TextButton(onClick = {
                                                scope.launch {
                                                    withContext(Dispatchers.IO) { try { SessionStore.setFootageTrashed(context, v.id, 0L) } catch (e: Exception) { } }
                                                    ui.refresh++
                                                }
                                            }) { Text("Already restored", style = MaterialTheme.typography.labelSmall) }
                                        }
                                    }
                                }
                            }
                            if (td.clips.isNotEmpty()) {
                                Text("Exported clips", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 10.dp))
                                for (t in td.clips) {
                                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(t.clip.fileName, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                "${t.footageTitle}  |  deleted ${formatDate(t.clip.trashedMs)}",
                                                style = MaterialTheme.typography.labelSmall, maxLines = 2
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Button(onClick = { startTrash(PendingTrash(null, t.clip, false)) }) { Text("Restore") }
                                            TextButton(onClick = {
                                                scope.launch {
                                                    withContext(Dispatchers.IO) { try { SessionStore.setExportTrashed(context, t.clip.id, 0L) } catch (e: Exception) { } }
                                                    ui.refresh++
                                                }
                                            }) { Text("Already restored", style = MaterialTheme.typography.labelSmall) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = { Button(onClick = { showTrash = false }) { Text("Close") } }
            )
        }

        val renameTarget = renaming
        if (renameTarget != null) {
            var text by remember(renameTarget.id) { mutableStateOf(renameTarget.title) }
            AlertDialog(
                onDismissRequest = { renaming = null },
                title = { Text("Rename session") },
                text = {
                    OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true, label = { Text("Title") })
                },
                confirmButton = {
                    Button(onClick = {
                        val newTitle = text
                        renaming = null
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                try { SessionStore.renameFootage(context, renameTarget.id, newTitle) } catch (e: Exception) { }
                            }
                            ui.refresh++
                        }
                    }) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { renaming = null }) { Text("Cancel") } }
            )
        }

        // ===== (4.0) the Sessions tab's filter: how each video's scan stands =====
        if (showScanFilter) {
            AlertDialog(
                onDismissRequest = { showScanFilter = false },
                title = { Text("Filter videos") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChips("Scan", ScanFilter.entries.map { it to it.label }, ui.scanFilter) { ui.scanFilter = it; ui.save() }
                        Text("Not scanned: never scanned, and not waiting for a scan.", style = MaterialTheme.typography.bodySmall)
                    }
                },
                confirmButton = { Button(onClick = { showScanFilter = false }) { Text("Done") } }
            )
        }

        // ===== (4.0) Clip settings with nothing ticked: what new videos start with, and maybe every video now =====
        if (showClipDefaults && d != null) {
            val vids = d.footage.filter { !it.isSingle }
            val all = vids.flatMap { f -> d.clipsOf(f.id).filter { it.index >= 0 } }
            ClipDefaultsDialog(
                scramble = ui.newScramble, before = ui.newBefore, after = ui.newAfter, videos = vids.size,
                ownN = all.count { it.cut.beforePad != null || it.cut.afterPad != null || it.cut.includeScramble != it.footage.scrambleAll },
                exportedN = all.count { it.exported != null },
                onDismiss = { showClipDefaults = false },
                onSave = { sc, b, a, applyAll ->
                    showClipDefaults = false
                    ui.newScramble = sc
                    ui.newBefore = b
                    ui.newAfter = a
                    ui.save()
                    if (applyAll) applyClipSettings(ClipSettingsAsk("All videos", vids, emptyList()), ClipSettingsChoice(sc, b.toDouble(), a.toDouble()))
                    else message = "Saved. Videos you import from now on start like this."
                }
            )
        }

        // ===== (4.0) the scramble and extra time of many clips at once =====
        val settingsAsk = clipSettingsFor
        if (settingsAsk != null && d != null) {
            val affected = settingsAsk.clips + settingsAsk.wholeVideos.flatMap { f -> d.clipsOf(f.id).filter { it.index >= 0 } }
            val ownN = affected.count { it.cut.beforePad != null || it.cut.afterPad != null || it.cut.includeScramble != it.footage.scrambleAll }
            val exportedN = affected.count { it.exported != null }
            val videos = (settingsAsk.wholeVideos + settingsAsk.clips.map { it.footage }).distinctBy { it.id }
            ClipSettingsDialog(
                title = settingsAsk.title,
                scramble = affected.map { it.cut.includeScramble }.distinct().singleOrNull(),
                before = videos.map { it.beforePad }.distinct().singleOrNull()?.toDouble(),
                after = videos.map { it.afterPad }.distinct().singleOrNull()?.toDouble(),
                effects = listOfNotNull(
                    "${clipsText(affected.size, "clip")} in ${clipsText(videos.size, "video")} change.",
                    if (ownN > 0) "${clipsText(ownN, "clip")} had ${if (ownN == 1) "its" else "their"} own setting: ${if (ownN == 1) "it gets" else "they get"} these too." else null,
                    if (exportedN > 0) "${clipsText(exportedN, "clip")} ${if (exportedN == 1) "is" else "are"} exported: export ${if (exportedN == 1) "it" else "them"} again to update the ${if (exportedN == 1) "file" else "files"}." else null
                ),
                confirmLabel = "Apply",
                onDismiss = { clipSettingsFor = null },
                onDone = { choice -> clipSettingsFor = null; applyClipSettings(settingsAsk, choice) }
            )
        }

        // ===== (4.0-G) the places in one video where a solve may be missing =====
        val hintsVideo = hintsFor?.let { id -> d?.footage?.firstOrNull { it.id == id } }
        if (hintsVideo != null && d != null) {
            MissedHintsDialog(
                title = placesToCheckText(d.hints[hintsVideo.id]?.size ?: 0).replaceFirstChar { it.uppercase() } + ": " + hintsVideo.title,
                hints = d.hints[hintsVideo.id] ?: emptyList(),
                onGoThere = { h ->
                    hintsFor = null
                    if (AnalysisQueue.isBusy(hintsVideo.id) || d.openable[hintsVideo.id] != true) message = "That video can't be opened right now."
                    else onOpenEditor(EditorRequest(Uri.parse(hintsVideo.uri), h.seekSec, atHint = true))
                },
                onNothing = { h ->
                    scope.launch {
                        withContext(Dispatchers.IO) { try { SessionStore.setHintDismissed(context, hintsVideo.id, h, true) } catch (e: Exception) { } }
                        ui.refresh++
                    }
                },
                onClose = { hintsFor = null }
            )
        }

        // ===== (4.0-E) "Delete N videos?": the ticked sessions' original videos, in one trash request (ADR-0008) =====
        val trashingVideos = askDeleteVideos
        if (trashingVideos != null && d != null) {
            val can = trashingVideos.filter { it.trashedMs == 0L && d.openable[it.id] == true }
            val cannot = trashingVideos.size - can.size
            val its = can.flatMap { d.clipsOf(it.id) }
            val exportedN = its.count { it.exported != null }
            val notExportedN = its.count { it.cut.included && it.exported == null && !it.exportOnly }
            AlertDialog(
                onDismissRequest = { askDeleteVideos = null },
                title = { Text(if (can.size == 1) "Delete 1 original video?" else "Delete ${can.size} original videos?") },
                text = {
                    Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                        BulletLines(can.take(VIDEO_LIST_MAX).map { it.title } + (if (can.size > VIDEO_LIST_MAX) listOf("and ${can.size - VIDEO_LIST_MAX} more") else emptyList()))
                        Spacer(Modifier.height(12.dp))
                        EffectLine(Effect.GOES, "${clipsText(can.size, "video")} ${if (can.size == 1) "goes" else "go"} to the phone's trash")
                        if (exportedN > 0) EffectLine(Effect.STAYS, "${clipsText(exportedN, "exported clip")} ${if (exportedN == 1) "stays and keeps" else "stay and keep"} playing")
                        if (notExportedN > 0) EffectLine(Effect.GOES, "${clipsText(notExportedN, "clip")} not exported ${if (notExportedN == 1) "leaves" else "leave"} the Gallery")
                        EffectLine(Effect.UNDO, if (can.size == 1) "Restore it within about 30 days. After that it's gone for good."
                        else "Restore them within about 30 days. After that they're gone for good.")
                        Spacer(Modifier.height(8.dp))
                        if (cannot > 0) {
                            Text(
                                "${clipsText(cannot, "ticked video")} ${if (cannot == 1) "is" else "are"} already deleted or missing. Nothing happens to ${if (cannot == 1) "it" else "them"}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text("Android asks you to confirm next.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))
                        DangerButton(if (can.size == 1) "Delete 1 video" else "Delete ${can.size} videos") {
                            askDeleteVideos = null
                            startVideoTrash(can)
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { askDeleteVideos = null }) { Text("Cancel") } }
            )
        }

        // ===== (4.0-E) "Forget N sessions?": CubeCut's records of the ticked videos; the files are untouched =====
        val forgetMany = forgettingMany
        if (forgetMany != null && d != null) {
            val cutsN = forgetMany.sumOf { it.cutCount }
            val exportedN = forgetMany.sumOf { f -> d.clipsOf(f.id).count { it.exported != null } }
            AlertDialog(
                onDismissRequest = { forgettingMany = null },
                title = { Text(if (forgetMany.size == 1) "Forget 1 session?" else "Forget ${forgetMany.size} sessions?") },
                text = {
                    Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                        BulletLines(forgetMany.take(VIDEO_LIST_MAX).map { it.title } + (if (forgetMany.size > VIDEO_LIST_MAX) listOf("and ${forgetMany.size - VIDEO_LIST_MAX} more") else emptyList()))
                        Spacer(Modifier.height(12.dp))
                        if (cutsN > 0) EffectLine(Effect.GOES, "${clipsText(cutsN, "saved solve")}, with your fixes and notes")
                        if (exportedN > 0) EffectLine(Effect.GOES, "${clipsText(exportedN, "exported clip")} ${if (exportedN == 1) "leaves" else "leave"} the Clips list")
                        EffectLine(Effect.STAYS, "The videos stay on your phone")
                        if (exportedN > 0) EffectLine(Effect.STAYS, "The exported files stay in Movies/CubeCut")
                        Spacer(Modifier.height(10.dp))
                        InfoNote(kind = NoteKind.PROBLEM, title = "Can't be undone", text = "Importing a video again starts from zero.")
                        Spacer(Modifier.height(12.dp))
                        DangerButton(if (forgetMany.size == 1) "Forget 1 session" else "Forget ${forgetMany.size} sessions") {
                            forgettingMany = null
                            scope.launch {
                                var failed = 0
                                withContext(Dispatchers.IO) {
                                    for (f in forgetMany) {
                                        try {
                                            // (the exported files' ids are read first: deleting the session removes their records)
                                            val exportIds = SessionStore.loadExports(context, f.id).map { it.id }
                                            SessionStore.delete(context, f)
                                            ThumbCache.forgetFootage(context, f.id, exportIds)
                                            withContext(Dispatchers.Main) { AnalysisQueue.forget(f.id) }
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            failed++
                                        }
                                    }
                                }
                                message = "Forgot ${clipsText(forgetMany.size - failed, "session")}." + (if (failed > 0) " $failed couldn't be forgotten." else "")
                                exitVideoSelection()
                                ui.refresh++
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { forgettingMany = null }) { Text("Cancel") } }
            )
        }

        val forgetTarget = forgetting
        if (forgetTarget != null) {
            val its = d?.clipsOf(forgetTarget.id).orEmpty()
            val exportedN = its.count { it.exported != null }
            AlertDialog(
                onDismissRequest = { forgetting = null },
                title = { Text(if (forgetTarget.isSingle) "Forget this solve?" else "Forget this session?") },
                text = {
                    Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                        FootageHeader(forgetTarget, d?.openable?.get(forgetTarget.id) == true)
                        Spacer(Modifier.height(12.dp))
                        if (forgetTarget.cutCount > 0) EffectLine(Effect.GOES, "${clipsText(forgetTarget.cutCount, "saved solve")}, with your fixes and notes")
                        else EffectLine(Effect.GOES, "The session (it has no solves yet)")
                        if (exportedN > 0) EffectLine(Effect.GOES, "${clipsText(exportedN, "exported clip")} ${if (exportedN == 1) "leaves" else "leave"} the Clips list")
                        EffectLine(Effect.STAYS, "The video stays on your phone")
                        if (exportedN > 0) EffectLine(Effect.STAYS, "The exported files stay in Movies/CubeCut")
                        Spacer(Modifier.height(10.dp))
                        InfoNote(kind = NoteKind.PROBLEM, title = "Can't be undone", text = "Importing the video again starts from zero.")
                    }
                },
                confirmButton = {
                    Button(colors = ButtonDefaults.buttonColors(containerColor = AppColors.danger, contentColor = Color.White), onClick = {
                        forgetting = null
                        scope.launch {
                            val problem = withContext(Dispatchers.IO) {
                                try {
                                    // (the exported files' ids are read first: deleting the session removes their records)
                                    val exportIds = SessionStore.loadExports(context, forgetTarget.id).map { it.id }
                                    SessionStore.delete(context, forgetTarget)
                                    ThumbCache.forgetFootage(context, forgetTarget.id, exportIds)
                                    withContext(Dispatchers.Main) { AnalysisQueue.forget(forgetTarget.id) }
                                    ""
                                } catch (e: Exception) {
                                    "Couldn't forget \"${forgetTarget.title}\": ${e.message ?: e.javaClass.simpleName}"
                                }
                            }
                            message = if (problem.isEmpty()) "Forgot \"${forgetTarget.title}\"." else problem
                            ui.refresh++
                        }
                    }) { Text("Forget") }
                },
                dismissButton = { TextButton(onClick = { forgetting = null }) { Text("Cancel") } }
            )
        }

        // ===== (3.2-G) backup file, restore, reconnect in bulk =====
        if (showBackup) {
            BackupDialog(onMessage = { message = it }, onChanged = { ui.refresh++ }, onDismiss = { showBackup = false })
        }

        if (showAbout) AboutDialog { showAbout = false }
    }
}

// ---------------------------------------------------------------------------------------
// the clip viewer: the clip fills the screen and plays at once; swipe left or right for the other clips, swipe up for the details
// ---------------------------------------------------------------------------------------

/** The part of the video a clip exports, worked out with the export's own maths (computeClips) from the given cuts. */
private fun clipWindow(clip: GalleryClip, cuts: List<CutItem>): Pair<Double, Double> {
    val f = clip.footage
    val durSec = f.durationMs / 1000.0
    if (f.isSingle) return singleRange(f)              // (3.2-F) the trim, or the whole file
    val computed = computeClips(cuts, f.beforePad.toDouble(), f.afterPad.toDouble(), durSec).firstOrNull { it.cutIndex == clip.index }
    if (computed != null) return Pair(computed.startSec, computed.endSec)
    // a solve with no clip (too close to the one before, or left over from before the video): show the stretch leading up to it instead
    return Pair(max(0.0, clip.cut.stopSec - 20.0), min(durSec, clip.cut.stopSec + f.afterPad))
}

/** (3.2-E) A round button for one social media platform; lit when the clip is marked as shared there. */
@Composable
private fun SocialChip(label: String, on: Boolean, onClick: () -> Unit) {
    Text(
        label,
        color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

/**
 * Reacts to a mostly vertical swipe (and only to that: taps and sideways swipes still reach whatever is underneath).
 * [shouldStart] is asked once, when a swipe turns out to be vertical, with true = it moves down; answering false lets the swipe go on to
 * whatever is underneath (for example the sheet's own scrolling). [onDrag] gets the finger's vertical movement in pixels (negative = up),
 * [onEnd] is called when the finger lifts after a swipe that was taken.
 */
private fun Modifier.verticalSheetDrag(shouldStart: (Boolean) -> Boolean, onDrag: (Float) -> Unit, onEnd: () -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var totalX = 0f
        var totalY = 0f
        var dragging = false
        var rejected = false
        val slop = viewConfiguration.touchSlop * 0.6f           // starts a little sooner than a normal scroll
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id }
            if (change == null || !change.pressed) break
            val delta = change.positionChange()
            totalX += delta.x
            totalY += delta.y
            if (!dragging && !rejected && Math.abs(totalY) > slop && Math.abs(totalY) > Math.abs(totalX) * 1.2f) {
                if (shouldStart(totalY > 0f)) dragging = true else rejected = true
            }
            if (dragging) {
                onDrag(delta.y)
                change.consume()
            }
        } while (event.changes.any { it.pressed })
        if (dragging) onEnd()
    }
}

/** The first-time hint: an arrow that keeps floating upwards over the picture, to show that a swipe up works anywhere. */
@Composable
private fun SwipeUpHint(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition()
    val travel by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500))
    )
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "\u25B2",
            color = Color.White,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.offset(y = (50f - 110f * travel).dp).alpha(1f - travel * 0.85f)
        )
        Spacer(Modifier.height(70.dp))
        Text(
            "Swipe up anywhere for more",
            color = Color.White,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.background(Color(0x99000000), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

/** A full-width red button, for the actions that remove something (they always warn first). Also used by the editor. */
@Composable
fun DangerButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = AppColors.danger, contentColor = Color.White),
        modifier = Modifier.fillMaxWidth()
    ) { Text(label) }
}

/** The video a warning is about: its picture, title and length, so it is clear at a glance which one it is. */
@Composable
private fun FootageHeader(f: Footage, openable: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Thumb(
            footageThumbKey(f), if (openable) Uri.parse(f.uri) else null, f.durationMs / 10,
            Modifier
                .width(96.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(6.dp))
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(f.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                formatTime(f.durationMs) + "  |  " + f.displayName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** What a warning line says will happen: something stays (green tick), goes (red cross) or can be brought back (circle arrow). */
enum class Effect { STAYS, GOES, UNDO }

/** One line of a warning: a coloured round badge, then a short sentence. Also used by the editor. */
@Composable
fun EffectLine(effect: Effect, text: String) {
    val color = when (effect) {
        Effect.STAYS -> AppColors.keep
        Effect.GOES -> AppColors.danger
        Effect.UNDO -> MaterialTheme.colorScheme.primary
    }
    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(22.dp)
                .background(color, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                when (effect) {
                    Effect.STAYS -> "\u2713"
                    Effect.GOES -> "\u2715"
                    Effect.UNDO -> "\u21BA"
                },
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

/** "1 exported clip", "5 exported clips" */
fun clipsText(n: Int, thing: String): String = if (n == 1) "1 $thing" else "$n ${thing}s"

/**
 * One button of the action row in a clip's details: an icon above a short label. Greyed out when [enabled] is false, so the row always
 * has the same four buttons in the same places; tapping a greyed-out button calls [onDisabledClick] (which says why it can't be used).
 */
@Composable
private fun SheetAction(
    label: String, background: Color, content: Color, enabled: Boolean, modifier: Modifier = Modifier,
    onDisabledClick: () -> Unit = {}, icon: @Composable (Color) -> Unit, onClick: () -> Unit
) {
    val fg = if (enabled) content else content.copy(alpha = 0.38f)
    Column(
        modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(10.dp))
            .background(if (enabled) background else background.copy(alpha = 0.5f))
            .clickable { if (enabled) onClick() else onDisabledClick() }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        icon(fg)
        Spacer(Modifier.height(4.dp))
        // (4.0) more than one line: "Delete exported file" (owner, 2026-11-27) doesn't fit a third of the row on one; (4.1) a quarter
        // of it, since Share joined, can take three
        Text(label, color = fg, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 3, textAlign = TextAlign.Center)
    }
}

/**
 * The start of one group in a clip's details (Solve, Clip, Note and sharing, From this video): a thin line, then the group's name.
 * The groups follow what you do with a clip, so each kind of control is always found in the same place.
 */
@Composable
private fun SheetHeading(text: String) {
    HorizontalDivider(Modifier.padding(top = 14.dp, bottom = 10.dp))
    Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp))
}

/** An arrow going down into a tray: "export", drawn by CubeCut. */
@Composable
private fun ExportIcon(color: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.09f
        drawLine(color, Offset(w * 0.5f, h * 0.12f), Offset(w * 0.5f, h * 0.60f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.30f, h * 0.40f), Offset(w * 0.5f, h * 0.60f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.70f, h * 0.40f), Offset(w * 0.5f, h * 0.60f), strokeWidth = sw, cap = StrokeCap.Round)
        val tray = Path().apply {
            moveTo(w * 0.15f, h * 0.62f)
            lineTo(w * 0.15f, h * 0.86f)
            lineTo(w * 0.85f, h * 0.86f)
            lineTo(w * 0.85f, h * 0.62f)
        }
        drawPath(tray, color, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** A pencil: "edit", drawn by CubeCut. */
@Composable
private fun EditIcon(color: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.09f
        val body = Path().apply {
            moveTo(w * 0.68f, h * 0.14f)
            lineTo(w * 0.86f, h * 0.32f)
            lineTo(w * 0.36f, h * 0.82f)
            lineTo(w * 0.14f, h * 0.86f)
            lineTo(w * 0.18f, h * 0.64f)
            close()
        }
        drawPath(body, color, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(color, Offset(w * 0.58f, h * 0.24f), Offset(w * 0.76f, h * 0.42f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

/** A small trash can, drawn by CubeCut. */
@Composable
fun TrashIcon(color: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.085f
        drawLine(color, Offset(w * 0.16f, h * 0.28f), Offset(w * 0.84f, h * 0.28f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.38f, h * 0.16f), Offset(w * 0.62f, h * 0.16f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.38f, h * 0.16f), Offset(w * 0.38f, h * 0.28f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.62f, h * 0.16f), Offset(w * 0.62f, h * 0.28f), strokeWidth = sw, cap = StrokeCap.Round)
        val body = Path().apply {
            moveTo(w * 0.24f, h * 0.36f)
            lineTo(w * 0.31f, h * 0.88f)
            lineTo(w * 0.69f, h * 0.88f)
            lineTo(w * 0.76f, h * 0.36f)
        }
        drawPath(body, color, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(color, Offset(w * 0.42f, h * 0.48f), Offset(w * 0.44f, h * 0.76f), strokeWidth = sw * 0.8f, cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.58f, h * 0.48f), Offset(w * 0.56f, h * 0.76f), strokeWidth = sw * 0.8f, cap = StrokeCap.Round)
    }
}

/**
 * (4.0) A light blue (tonal) button of the selection bars with its icon before the text: *Set tags…* with [TagIcon], *Clip settings…*
 * with [GearIcon] (owner, 2026-11-30). [icon] gets the button's text colour, so it greys out with it.
 */
@Composable
private fun SettingButton(text: String, icon: @Composable (Color) -> Unit, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick, enabled = enabled, modifier = modifier,
        contentPadding = PaddingValues(start = 10.dp, end = 12.dp, top = 8.dp, bottom = 8.dp)
    ) {
        icon(LocalContentColor.current)
        Spacer(Modifier.width(6.dp))
        Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * (4.0) A price tag pointing left, with its hole: "tags" (owner, 2026-11-30: *Set tags…* and the viewer's tag line). Drawn like
 * [TrashIcon].
 */
@Composable
fun TagIcon(color: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.09f
        val tag = Path().apply {
            moveTo(w * 0.08f, h * 0.50f)
            lineTo(w * 0.36f, h * 0.20f)
            lineTo(w * 0.90f, h * 0.20f)
            lineTo(w * 0.90f, h * 0.80f)
            lineTo(w * 0.36f, h * 0.80f)
            close()
        }
        drawPath(tag, color, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(color, radius = w * 0.075f, center = Offset(w * 0.38f, h * 0.50f))
    }
}

/** (4.0) A gear for the *Clip settings* button, drawn like [TrashIcon] (no icon library): a ring with eight teeth. */

@Composable
private fun GearIcon(color: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val c = Offset(w / 2f, this.size.height / 2f)
        drawCircle(color, radius = w * 0.25f, center = c, style = Stroke(width = w * 0.12f))
        for (i in 0 until 8) {
            val a = i * Math.PI / 4.0
            val dx = kotlin.math.cos(a).toFloat()
            val dy = kotlin.math.sin(a).toFloat()
            drawLine(color, Offset(c.x + dx * w * 0.29f, c.y + dy * w * 0.29f), Offset(c.x + dx * w * 0.45f, c.y + dy * w * 0.45f), strokeWidth = w * 0.13f)
        }
    }
}

private enum class IconKind { PLAY, PAUSE, BACK, FORWARD }

/** The player's icons, drawn by CubeCut (no icon library needed): play, pause, and the round skip arrows with their seconds inside. */
@Composable
private fun PlayerIcon(kind: IconKind, seconds: Int, size: Dp) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            when (kind) {
                IconKind.PLAY -> {
                    val p = Path().apply {
                        moveTo(w * 0.30f, h * 0.18f)
                        lineTo(w * 0.82f, h * 0.50f)
                        lineTo(w * 0.30f, h * 0.82f)
                        close()
                    }
                    drawPath(p, Color.White)
                }
                IconKind.PAUSE -> {
                    drawRoundRect(Color.White, Offset(w * 0.24f, h * 0.18f), Size(w * 0.18f, h * 0.64f), CornerRadius(w * 0.04f))
                    drawRoundRect(Color.White, Offset(w * 0.58f, h * 0.18f), Size(w * 0.18f, h * 0.64f), CornerRadius(w * 0.04f))
                }
                IconKind.BACK, IconKind.FORWARD -> {
                    // a nearly closed circle with an arrow head; "forward" is the same picture mirrored
                    val flip = if (kind == IconKind.FORWARD) -1f else 1f
                    scale(scaleX = flip, scaleY = 1f, pivot = Offset(w / 2f, h / 2f)) {
                        val r = w * 0.36f
                        val cx = w / 2f
                        val cy = h / 2f
                        drawArc(
                            Color.White, startAngle = -60f, sweepAngle = -300f, useCenter = false,
                            topLeft = Offset(cx - r, cy - r), size = Size(2 * r, 2 * r),
                            style = Stroke(width = w * 0.075f, cap = StrokeCap.Round)
                        )
                        // the arrow head sits where the arc ends (at 3 o'clock) and points up, along the circle
                        val endX = cx + r
                        val endY = cy
                        val head = Path().apply {
                            moveTo(endX, endY - w * 0.17f)
                            lineTo(endX - w * 0.13f, endY + w * 0.02f)
                            lineTo(endX + w * 0.13f, endY + w * 0.02f)
                            close()
                        }
                        drawPath(head, Color.White)
                    }
                }
            }
        }
        if (kind == IconKind.BACK || kind == IconKind.FORWARD) {
            Text("$seconds", color = Color.White, fontSize = (size.value * 0.30f).sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun OverlayIconButton(kind: IconKind, seconds: Int, big: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x99000000))
            .clickable(onClick = onClick)
            .padding(if (big) 16.dp else 10.dp)
    ) {
        PlayerIcon(kind, seconds, if (big) 44.dp else 34.dp)
    }
}

/**
 * When the viewer's player was last used by hand: an overlay control, the seek bar, or a double-tap skip on the picture. A skip or seek
 * briefly stops and restarts playback, and [PlayerOverlay] must not take that restart for "the clip started playing" and hide its controls.
 * [count] goes up at every use, so the overlay's 4 second hide timer starts again.
 */
private class PlayerUse {
    var lastMs = 0L
    var count by mutableStateOf(0)
    fun mark() {
        lastMs = System.currentTimeMillis()
        count++
    }
}

/** What the viewer remembers between taps on the picture, to tell a single tap from a double-tap and from taps that keep skipping. */
private class PictureTaps {
    var pending: Job? = null        // a single tap waiting to see whether a second one follows (it toggles the controls when it runs)
    var pendingSide = 0
    var streakSide = 0              // after a double-tap: the half where further quick taps skip again (0 = none)
    var streakUntil = 0L            // SystemClock.uptimeMillis
}

/** Moves [player] by [seconds] (negative = back), staying inside the clip. Used by the skip buttons and by double-tap. */
private fun skipBy(player: ExoPlayer, seconds: Int) {
    val target = player.currentPosition + seconds * 1000L
    val end = player.duration
    player.seekTo(if (end > 0) target.coerceIn(0L, end) else max(0L, target))
}

/**
 * The player controls drawn over the picture: skip back, play or pause, skip forward (by the number of seconds chosen with the small
 * button above the seek bar), a seek bar, and the *Replay* switch. They hide the moment the clip starts playing, a tap on the picture brings
 * them back, and they hide again 4 seconds after the last tap or skip. They only come back by themselves when the clip ends, which never
 * happens while [autoReplay] is on (the clip starts again instead).
 */
@Composable
private fun PlayerOverlay(
    player: ExoPlayer, visible: Boolean, onVisibleChange: (Boolean) -> Unit, use: PlayerUse,
    skipSeconds: Int, onSkipChange: (Int) -> Unit, autoReplay: Boolean, onAutoReplayChange: (Boolean) -> Unit
) {
    var playing by remember { mutableStateOf(player.isPlaying) }
    var positionMs by remember { mutableStateOf(0L) }
    var durationMs by remember { mutableStateOf(0L) }
    var skipMenu by remember { mutableStateOf(false) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
                // a clip that starts playing hides the controls at once; but playback also stops and starts again by itself right after a
                // skip or a seek, and that must not hide them while you are using them
                if (isPlaying && System.currentTimeMillis() - use.lastMs > 1500L) onVisibleChange(false)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) onVisibleChange(true)
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    LaunchedEffect(player) {
        while (true) {
            positionMs = max(0L, player.currentPosition)
            durationMs = max(0L, player.duration)
            delay(100)
        }
    }
    LaunchedEffect(visible, playing, use.count, skipMenu) {
        if (visible && playing && !skipMenu) {
            delay(4000)                                   // after the last tap or skip; not right away
            onVisibleChange(false)
        }
    }

    if (visible) {
        Box(Modifier.fillMaxSize()) {
            Row(
                Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                OverlayIconButton(IconKind.BACK, skipSeconds, false) {
                    skipBy(player, -skipSeconds)
                    use.mark()
                }
                OverlayIconButton(if (playing) IconKind.PAUSE else IconKind.PLAY, 0, true) {
                    if (player.isPlaying) {
                        player.pause()
                    } else {
                        if (player.playbackState == Player.STATE_ENDED) player.seekTo(0L)
                        player.play()
                    }
                    use.mark()
                }
                OverlayIconButton(IconKind.FORWARD, skipSeconds, false) {
                    skipBy(player, skipSeconds)
                    use.mark()
                }
            }
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 44.dp)
            ) {
                val top = max(1f, durationMs.toFloat())
                Slider(
                    value = positionMs.toFloat().coerceIn(0f, top),
                    onValueChange = {
                        player.seekTo(it.toLong())
                        positionMs = it.toLong()
                        use.mark()
                    },
                    valueRange = 0f..top
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        formatTime(positionMs) + " / " + formatTime(durationMs),
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.background(Color(0x66000000), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    Spacer(Modifier.weight(1f))
                    // loop the clip, for this clip and every clip after it (remembered)
                    Text(
                        if (autoReplay) "\u21BB Replay: on" else "\u21BB Replay: off",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (autoReplay) Color(0xCC2E7D32) else Color(0x99000000))
                            .clickable { onAutoReplayChange(!autoReplay); use.mark() }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    // how far the skip buttons jump: tap to choose
                    Box {
                        Text(
                            "Skip ${skipSeconds}s \u25BE",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier
                                .background(Color(0x99000000), RoundedCornerShape(12.dp))
                                .clickable { skipMenu = true; use.mark() }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                        DropdownMenu(expanded = skipMenu, onDismissRequest = { skipMenu = false }) {
                            for (s in listOf(1, 2, 3, 5, 10, 15, 30)) {
                                DropdownMenuItem(
                                    text = { Text(if (s == skipSeconds) "\u2713 $s seconds" else "$s seconds") },
                                    onClick = { skipMenu = false; use.mark(); onSkipChange(s) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ClipViewer(
    list: List<GalleryClip>,
    startKey: String,
    allClips: List<GalleryClip>,
    openable: Map<Long, Boolean>,
    stats: Map<Long, FootageStats>,
    skipSeconds: Int,
    onSkipChange: (Int) -> Unit,
    autoReplay: Boolean,
    onAutoReplayChange: (Boolean) -> Unit,
    showHint: Boolean,
    onHintSeen: () -> Unit,
    onBack: (GalleryClip) -> Unit,             // told which clip was showing when the viewer closed
    onOpenEditor: (GalleryClip) -> Unit,
    onReconnect: (Footage) -> Unit,
    onShowSession: (Footage) -> Unit,
    onTrashExport: (ExportedClip) -> Unit,
    onTrashOldExport: (ExportedClip) -> Unit = onTrashExport,   // (3.2-D) the old file after a re-export: the viewer stays on the clip
    selection: Set<String>? = null,                 // not null while clips are being chosen for an export: the chosen ones
    onToggleSelect: (GalleryClip) -> Unit = { },
    onSingleSaved: (Footage, Double) -> Unit = { _, _ -> },   // (3.2-F) a single solve's time or trim was changed: (video, new stop)
    onDeleteVideo: (Footage) -> Unit = { },                    // (3.2-F) a single solve's Delete video (it has no Footage card)
    onForget: (Footage) -> Unit = { },                         // (3.2-F) a single solve's Forget
    onSeen: (GalleryClip) -> Unit = { },                       // (4.0-D) a clip was shown: its New badge goes
    batchRunning: Boolean = false,                             // (4.0) a batch export runs: no solve may be deleted meanwhile
    onSolveDeleted: (GalleryClip) -> Unit = { },               // (4.0) Not a solve: the solve is gone, the viewer closes
    asksWhileChoosing: Boolean = false                         // (4.0) opened by *Watch them*: the start question is asked while choosing too
) {
    if (list.isEmpty()) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val screenHeightDp = LocalConfiguration.current.screenHeightDp

    val startIndex = remember { max(0, list.indexOfFirst { it.listKey == startKey }) }
    val pagerState = rememberPagerState(initialPage = startIndex) { list.size }
    // The clip that plays (and whose details show) only changes once a swipe has come to rest. While a finger is still moving the pages
    // around, the playing clip stays where it is, so wobbling around the halfway point doesn't restart the player again and again.
    var activePage by remember { mutableStateOf(startIndex) }
    LaunchedEffect(pagerState.currentPage, pagerState.isScrollInProgress) {
        if (!pagerState.isScrollInProgress) activePage = pagerState.currentPage
    }
    val current = list[activePage.coerceIn(0, list.size - 1)]
    val footage = current.footage

    val player = remember {
        ExoPlayer.Builder(context)
            // CubeCut asks for the sound like any video app: music elsewhere pauses while a video plays, a call or another app
            // playing sound pauses this one, and pulling out headphones pauses it instead of switching to the speaker
            .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(), true)
            .setHandleAudioBecomingNoisy(true)
            .build()
    }
    DisposableEffect(Unit) { onDispose { player.release() } }
    // Replay on: the clip (only this clip's part of the video) starts again by itself when it ends, and so does every clip after it
    LaunchedEffect(autoReplay) {
        player.repeatMode = if (autoReplay) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }
    val use = remember { PlayerUse() }

    // leaving the app (home, another app, screen off) stops the sound: pause as soon as CubeCut is no longer in front
    DisposableEffect(player) {
        val lifecycle = context.findActivity()?.lifecycle
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) player.pause()
        }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }

    // changes made here are saved at once and also kept here, because the clip objects themselves never change
    val scrambleOv = remember { mutableStateMapOf<String, Boolean>() }
    val exportedNow = remember { mutableStateMapOf<String, ExportedClip>() }
    val noteDrafts = remember { mutableStateMapOf<String, String>() }
    val noteSaved = remember { mutableStateMapOf<String, String>() }
    val checkedNow = remember { mutableStateMapOf<String, Boolean>() }      // clips marked as checked here (saved at once)
    val tagOv = remember { mutableStateMapOf<String, String>() }                 // (3.2-B) clips tagged here: their own event
    val cubeOv = remember { mutableStateMapOf<String, String>() }                // (4.0-F) ...and their own cube
    val penaltyOv = remember { mutableStateMapOf<String, Pair<Int, Boolean>>() } // (3.2-C) clips given a penalty here: (+2 count, DNF)
    val padOv = remember { mutableStateMapOf<String, Pair<Double?, Double?>>() }  // (3.2-D) clips given their own buffers here (null = follow)
    val sharedOv = remember { mutableStateMapOf<String, List<String>>() }        // (3.2-E) clips whose Shared on was changed here
    val timeOv = remember { mutableStateMapOf<String, String>() }                // (3.2-F) single solves whose time was typed here
    val keyboard = LocalSoftwareKeyboardController.current
    var reexportAsk by remember { mutableStateOf("") }           // (3.2-D) the clip whose buffers changed after its export: "Re-export now?"
    var replaceOld by remember { mutableStateOf<ExportedClip?>(null) }   // (3.2-D) after that re-export: move the old file to the trash?
    var singleEdit by remember { mutableStateOf(false) }         // (3.2-F) the Edit window of a single solve (time and trim)
    var tagWindow by remember { mutableStateOf(false) }          // (3.2-B) the "Tags for this clip" window
    var noteVersion by remember { mutableStateOf(0) }
    var overrideVersion by remember { mutableStateOf(0) }
    var controlsVisible by remember { mutableStateOf(false) }
    var exportMessage by remember { mutableStateOf("") }
    var actionHint by remember { mutableStateOf("") }             // why a greyed-out button can't be used (shown for a few seconds)
    var exporting by remember { mutableStateOf(false) }
    var confirmReexport by remember { mutableStateOf(false) }
    var confirmShareExport by remember { mutableStateOf(false) }    // (4.1) Share on a clip with no file: "Export it first?"
    var confirmTrash by remember { mutableStateOf(false) }
    var confirmNotSolve by remember { mutableStateOf(false) }   // (4.0) the warning before Not a solve deletes the solve
    var loadingKey by remember { mutableStateOf("") }            // the clip that was last handed to the player
    var renderedKey by remember { mutableStateOf("") }           // the clip whose first picture the player has drawn
    val startNo = remember { mutableStateMapOf<String, Boolean>() }   // (4.0) clips answered No to START_QUESTION here (see asksStart)
    var startAskDue by remember { mutableStateOf(false) }       // ...and whether the clip on screen has played long enough to ask it
    val padsAt = remember { BringIntoViewRequester() }          // ...the padding in the sheet, for the No answer's Show padding

    fun withScramble(c: GalleryClip): Boolean = scrambleOv[c.listKey] ?: c.cut.includeScramble
    /** (3.2-B) The clip's own event tag, with a change made here. */
    fun ownTags(c: GalleryClip): String = tagOv[c.listKey] ?: c.cut.puzzle
    /** (3.2-B) The clip's event as shown and as put into an exported file's name ("" = not tagged). */
    fun tagTextOf(c: GalleryClip): String = resolveTag(ownTags(c), c.footage.puzzle)
    fun exportedFor(c: GalleryClip): ExportedClip? = exportedNow[c.listKey] ?: c.exported
    /** (3.2-F) The time the timer showed, with one typed here. */
    fun timeOf(c: GalleryClip): String = timeOv[c.listKey] ?: c.cut.timeText
    /** (3.2-E) Where the clip was shared, with a change made here. */
    fun sharedOf(c: GalleryClip): List<String> = sharedOv[c.listKey] ?: c.cut.sharedOn
    /** (3.2-D) The clip's own buffers (before, after; null = follows the video), with a change made here. */
    fun padsOf(c: GalleryClip): Pair<Double?, Double?> = padOv[c.listKey] ?: (c.cut.beforePad to c.cut.afterPad)
    /** (3.2-C) The clip's penalty (+2 count, DNF), with a change made here. */
    fun penaltyOf(c: GalleryClip): Pair<Int, Boolean> = penaltyOv[c.listKey] ?: (c.cut.plus2Count to c.cut.dnf)
    /**
     * All cuts of one session as they are right now (the editor's list, with the scramble choices made here). The cut of [clip] itself is
     * counted as switched on even if it is off in the editor: asking for this clip here is an explicit request for it.
     */
    fun cutsFor(clip: GalleryClip): List<CutItem> =
        allClips.filter { it.footage.id == clip.footage.id && !it.exportOnly && it.index >= 0 }
            .sortedBy { it.index }
            .map { c ->
                val (before, after) = padsOf(c)
                c.cut.copy(
                    included = c.cut.included || c.index == clip.index, includeScramble = withScramble(c), beforePad = before, afterPad = after,
                    timeText = timeOf(c)
                )
            }

    /** The moment of the video a clip starts at (what the player shows first), so the still and the first frame are the same picture. */
    fun stillMsFor(c: GalleryClip): Long =
        if (c.exportOnly || c.index < 0) 0L else Math.round(clipWindow(c, cutsFor(c)).first * 1000.0)
    fun stillKeyFor(c: GalleryClip): String {
        val e = c.exported
        return if (c.exportOnly && e != null) "xv_${e.id}" else "v_${c.key}_${stillMsFor(c)}"
    }

    // The clip's still picture covers the player until the player has drawn its own first picture, then fades away. While the player has
    // not drawn it, the still is fully visible from the very first frame of the new page (no animation involved, so there is no gap).
    var stillFade by remember { mutableStateOf(1f) }
    val stillAlpha = if (renderedKey == current.listKey) stillFade else 1f
    LaunchedEffect(renderedKey, current.listKey) {
        if (renderedKey == current.listKey) {
            delay(150)                       // let the player's first picture really reach the screen before the still starts to fade
            animate(stillFade, 0f, animationSpec = tween(220)) { v, _ -> stillFade = v }
        } else {
            stillFade = 1f
        }
    }
    // make the still pictures of the neighbouring clips ready before they are swiped to
    LaunchedEffect(activePage) {
        for (offset in listOf(-1, 1)) {
            val neighbour = list.getOrNull(activePage + offset) ?: continue
            ThumbCache.get(
                context, stillKeyFor(neighbour), clipPictureUri(neighbour, openable), stillMsFor(neighbour), VIEWER_PICTURE_HEIGHT
            )
        }
    }
    val sourceOk = openable[footage.id] == true
    val playsExport = current.exportOnly && current.exported != null          // the video is gone: play the exported file instead
    val editable = sourceOk && !current.exportOnly && current.index >= 0
    val playable = playsExport || editable
    /**
     * (4.0, owner 2026-12-03) Ask START_QUESTION over the video? For a solve read from a timer held up at the end, whose cut is where the
     * time was shown (a timer shown late makes the clip start late), only while its clip leaves the scramble out and until it is answered:
     * *Yes* marks it as checked (saved, like *It's fine*: a re-scan then leaves it alone), and giving the clip its own padding ends it too.
     * *No* says how to fix it. Not for a solve that needs a check for another reason, since *Yes* would wave that away as well (the
     * sheet's ShownLateNote still asks). While clips are being chosen for an export, only when the viewer was opened by *Watch them* of
     * *Export N clips?* (owner: one warning there, not a card on every clip while ticking); then below the corner's tick and scramble
     * ([START_ASK_BELOW_TICK]). Which clips: [mayStartLate], with the changes made here.
     */
    val asksStart = editable && !footage.isSingle && !current.needsCheck && (selection == null || asksWhileChoosing) &&
        mayStartLate(
            current.cut.copy(
                includeScramble = withScramble(current), beforePad = padsOf(current).first,
                reviewed = current.cut.reviewed || checkedNow[current.listKey] == true
            )
        )
    LaunchedEffect(current.listKey, renderedKey == current.listKey) {
        startAskDue = false
        if (renderedKey == current.listKey) {
            delay(START_ASK_DELAY_MS)
            startAskDue = true
        }
    }

    val window: Pair<Double, Double>? = remember(current.listKey, overrideVersion, allClips, sourceOk) {
        if (editable) clipWindow(current, cutsFor(current)) else null
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                renderedKey = loadingKey
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    // load the clip into the player and start it as soon as it is chosen
    LaunchedEffect(current.listKey, window, playsExport) {
        loadingKey = current.listKey
        renderedKey = ""
        val exportedFile = current.exported
        if (playsExport && exportedFile != null) {
            player.setMediaItem(MediaItem.fromUri(Uri.parse(exportedFile.uri)))
            player.prepare()
            player.playWhenReady = true
        } else if (window != null) {
            val range = MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs((window.first * 1000.0).toLong())
                .setEndPositionMs((window.second * 1000.0).toLong())
                .build()
            player.setMediaItem(MediaItem.Builder().setUri(Uri.parse(footage.uri)).setClippingConfiguration(range).build())
            player.prepare()
            player.playWhenReady = true
        } else {
            player.clearMediaItems()
        }
    }
    // ---- taps on the picture: one tap shows or hides the controls, a double-tap on the left or right half skips back or forward ----
    val taps = remember { PictureTaps() }
    var skipHint by remember { mutableStateOf<Pair<Int, Int>?>(null) }      // (side: -1 back / 1 forward, seconds skipped in a row)
    var skipHintTick by remember { mutableStateOf(0) }
    LaunchedEffect(skipHintTick) {
        if (skipHintTick > 0) {
            delay(SKIP_HINT_MS)
            skipHint = null
        }
    }
    fun skipFromTap(side: Int, now: Long, more: Boolean) {
        skipBy(player, side * skipSeconds)
        use.mark()
        val before = skipHint
        skipHint = side to (if (more && before != null && before.first == side) before.second + skipSeconds else skipSeconds)
        skipHintTick++
        taps.streakSide = side
        taps.streakUntil = now + SKIP_STREAK_MS
    }
    /**
     * A finished tap on one half of the picture ([side] -1 = left, 1 = right). A single tap only toggles the controls once [DOUBLE_TAP_MS]
     * has passed without a second tap on the same half. Taps right after a double-tap on the same half keep skipping (and the hint counts up).
     */
    fun onPictureTap(side: Int) {
        if (!playable) {
            controlsVisible = !controlsVisible
            return
        }
        val now = SystemClock.uptimeMillis()
        if (taps.streakSide == side && now < taps.streakUntil) {
            skipFromTap(side, now, true)
            return
        }
        taps.streakSide = 0
        val waiting = taps.pending
        taps.pending = null
        if (waiting != null && waiting.isActive && taps.pendingSide == side) {
            waiting.cancel()
            skipFromTap(side, now, false)
            return
        }
        waiting?.cancel()
        taps.pendingSide = side
        taps.pending = scope.launch {
            delay(DOUBLE_TAP_MS)
            controlsVisible = !controlsVisible
        }
    }
    val pictureTap by rememberUpdatedState { side: Int -> onPictureTap(side) }

    LaunchedEffect(current.listKey) {
        onSeen(current)
        exportMessage = ""
        actionHint = ""
        confirmReexport = false
        reexportAsk = ""
        confirmTrash = false
        confirmNotSolve = false
        tagWindow = false
        taps.pending?.cancel()           // a tap on the clip before must not toggle the controls of this one
        taps.pending = null
        taps.streakSide = 0
        skipHint = null
        controlsVisible = false          // a new clip starts without the controls on top of it
    }

    // ---- notes: kept as drafts, saved a moment after typing, when swiping to another clip, and when leaving ----
    val byKey = remember(list) { list.associateBy { it.listKey } }
    suspend fun flushNotes() {
        val pending = noteDrafts.entries
            .filter { e -> e.value != (noteSaved[e.key] ?: byKey[e.key]?.cut?.userNote ?: "") }
            .map { e -> e.key to e.value }
        for ((key, text) in pending) {
            val c = byKey[key] ?: continue
            if (c.index < 0) continue
            withContext(Dispatchers.IO) {
                try { SessionStore.updateCutNote(context, c.footage.id, c.cut.stopSec, text) } catch (e: Exception) { }
            }
            noteSaved[key] = text
        }
    }
    LaunchedEffect(noteVersion) {
        delay(500)
        flushNotes()
    }
    LaunchedEffect(activePage) { flushNotes() }
    fun leave() {
        val last = current                      // the clip on screen now (the Gallery points it out)
        scope.launch {
            flushNotes()
            onBack(last)
        }
    }

    // ---- the sheet that slides up from the bottom ----
    val sheetHeightDp = (screenHeightDp * 0.66f).dp
    val peekDp = 30.dp
    val travelPx = with(density) { (sheetHeightDp - peekDp).toPx() }
    var sheetP by remember { mutableStateOf(0f) }          // 0 = only the handle shows, 1 = fully open
    var settleTo by remember { mutableStateOf(0f) }
    var settleCount by remember { mutableStateOf(0) }
    var draggedUp by remember { mutableStateOf(true) }     // which way the finger was last moving
    val sheetScroll = rememberScrollState()
    LaunchedEffect(settleCount) {
        if (settleCount > 0) animate(sheetP, settleTo, animationSpec = tween(220)) { v, _ -> sheetP = v }
    }
    // the sheet follows the finger a little faster than the finger moves, and a short swipe is enough to open or close it
    fun dragSheet(dy: Float) {
        if (Math.abs(dy) > 0.5f) draggedUp = dy < 0f
        sheetP = (sheetP - dy * 1.6f / travelPx).coerceIn(0f, 1f)
    }
    fun releaseSheet() {
        settleTo = if (draggedUp) (if (sheetP > 0.08f) 1f else 0f) else (if (sheetP < 0.92f) 0f else 1f)
        settleCount++
    }
    fun setSheet(open: Boolean) { settleTo = if (open) 1f else 0f; settleCount++ }
    // a swipe on the picture: up opens the sheet, down closes it
    val startOnPicture: (Boolean) -> Boolean = { down -> if (down) sheetP > 0.02f else sheetP < 0.999f }
    // a swipe on the sheet itself: down closes it (only when its contents are scrolled to the top), up opens it further
    val startOnSheet: (Boolean) -> Boolean = { down -> if (down) sheetScroll.value == 0 && sheetP > 0.02f else sheetP < 0.999f }
    LaunchedEffect(sheetP > 0.3f) {
        if (sheetP > 0.3f) onHintSeen()
    }
    BackHandler { if (sheetP > 0.5f) setSheet(false) else leave() }

    fun setScramble(c: GalleryClip, scramble: Boolean) {
        scrambleOv[c.listKey] = scramble
        overrideVersion++
        scope.launch {
            withContext(Dispatchers.IO) {
                try { SessionStore.updateCutScramble(context, c.footage.id, c.cut.stopSec, scramble) } catch (e: Exception) { }
            }
        }
    }

    /** (3.2-B) Sets one clip's own tags (saved at once, and marked `edited` like every change to one clip). */
    fun setTags(c: GalleryClip, choice: TagChoice) {
        val ownCube = cubeOv[c.listKey] ?: c.cut.cube
        val q = normalizeClipTag(applyTagChoice(ownCube, choice.cube), c.footage.cube)
        if (q != ownCube) {
            cubeOv[c.listKey] = q
            scope.launch { withContext(Dispatchers.IO) { try { SessionStore.updateCutCube(context, c.footage.id, c.cut.stopSec, q) } catch (e: Exception) { } } }
        }
        val ownP = ownTags(c)
        val p = normalizeClipTag(applyTagChoice(ownP, choice.puzzle), c.footage.puzzle)
        if (p == ownP) return
        tagOv[c.listKey] = p
        scope.launch {
            withContext(Dispatchers.IO) {
                try { SessionStore.updateCutTags(context, c.footage.id, c.cut.stopSec, p) } catch (e: Exception) { }
            }
        }
    }

    // (3.2-C) a penalty renames the clip's exported file (Android may ask first); the message says how it went
    val renamer = rememberExportRenamer { exportMessage = it }

    /**
     * (3.2-C) Sets one clip's penalty (saved at once, marked `edited`). Its exported file, if any, is renamed to match; the export keeps
     * its link (`stop_sec`).
     */
    fun setPenalty(c: GalleryClip, plus2Count: Int, dnf: Boolean) {
        if (penaltyOf(c) == (plus2Count to dnf)) return
        penaltyOv[c.listKey] = plus2Count to dnf
        scope.launch {
            withContext(Dispatchers.IO) {
                try { SessionStore.updateCutPenalty(context, c.footage.id, c.cut.stopSec, plus2Count, dnf) } catch (e: Exception) { }
            }
        }
        val e = exportedFor(c) ?: return
        if (e.trashedMs != 0L) return
        val newName = penaltyRename(e, timeOf(c), plus2Count, dnf) ?: return
        renamer.rename(e, newName) { name ->
            exportedNow[c.listKey] = ExportedClip(e.id, e.footageId, e.stopSec, e.timeText, e.uri, name, e.offsetSec, e.exportedMs, e.trashedMs)
        }
    }

    /** (3.2-F) Saves the time typed for a single solve (marked `edited`). */
    fun setTime(c: GalleryClip, timeText: String) {
        timeOv[c.listKey] = timeText
        overrideVersion++
        keyboard?.hide()
        scope.launch {
            withContext(Dispatchers.IO) {
                try { SessionStore.updateCutTime(context, c.footage.id, c.cut.stopSec, timeText) } catch (e: Exception) { }
            }
        }
    }

    /** (3.2-E) Marks one clip as shared on [platform], or not any more (saved at once, marked `edited`). The note is not touched. */
    fun toggleSharedOn(c: GalleryClip, platform: String) {
        val now = toggleShared(sharedOf(c), platform)
        sharedOv[c.listKey] = now
        scope.launch {
            withContext(Dispatchers.IO) {
                try { SessionStore.updateCutSharedOn(context, c.footage.id, c.cut.stopSec, now) } catch (e: Exception) { }
            }
        }
    }

    /**
     * (3.2-D) Sets one clip's own buffers (saved at once, marked `edited`). Its clip changes at once; an exported clip asks
     * "Re-export now?", because the file still has the old buffers.
     */
    fun setPads(c: GalleryClip, before: Double?, after: Double?) {
        if (padsOf(c) == (before to after)) return
        padOv[c.listKey] = before to after
        overrideVersion++
        scope.launch {
            withContext(Dispatchers.IO) {
                try { SessionStore.updateCutPads(context, c.footage.id, c.cut.stopSec, before, after) } catch (e: Exception) { }
            }
        }
        val e = exportedFor(c)
        if (e != null && e.trashedMs == 0L) reexportAsk = c.listKey
    }

    // ---- export this one clip (the same maths and rules as the batch export) ----
    // [replacing]: (3.2-D) the file this export replaces; once the new one is saved, the old one is offered to the trash.
    // [then]: (4.1, Share) gets the new file's record, if the export made one (not when you left the viewer meanwhile)
    fun doExport(replacing: ExportedClip? = null, then: ((ExportedClip) -> Unit)? = null) {
        if (exporting) return
        val c = current
        val f = c.footage
        val cuts = cutsFor(c)
        val clip = clipsFor(f, cuts).firstOrNull { it.cutIndex == c.index }
        if (clip == null) {
            exportMessage = "This solve is too close to the one before to make a clip."
            return
        }
        val (p2, dnf) = penaltyOf(c)
        val cut = cuts.getOrNull(c.index)?.copy(plus2Count = p2, dnf = dnf) ?: return
        val named = Clip(clip.number, clip.startSec, clip.endSec, clip.timeText, clip.cutIndex, clip.withScramble, clip.solveStartSec, clip.noTime, p2, dnf)
        exporting = true
        exportMessage = "Exporting..."
        scope.launch {
            // Writing the file and recording it are ONE background step: if you leave the player while it exports, this screen's work is
            // cancelled, but the background step still finishes, so the new file is always recorded (and shows as Exported).
            val done: Pair<ExportResult, ExportedClip?>? = withContext(Dispatchers.IO) {
                try {
                    val tag = tagTextOf(c)
                    val result = ClipExporter.export(context, Uri.parse(f.uri), listOf(named), f.title, { tag }) { _, _ -> }
                    val now = System.currentTimeMillis()
                    val records = result.files.map { ef ->
                        ExportedClip(0L, f.id, cut.stopSec, cut.timeText, ef.uri, ef.fileName, max(0.0, cut.stopSec - ef.startSec), now)
                    }
                    // keep the record with its saved id: a +2 or a delete in this same visit finds the record by it (with id 0 the
                    // file was renamed or trashed, but its record still had the old name or said it was there)
                    val saved = if (records.isEmpty()) records
                        else try { SessionStore.recordExports(context, f.id, records) } catch (e: Exception) { records }
                    Pair(result, saved.firstOrNull())
                } catch (e: Exception) {
                    null
                }
            }
            if (done == null) {
                exportMessage = "The export failed."
            } else {
                exportMessage = done.first.message
                val record = done.second
                if (record != null) {
                    exportedNow[c.listKey] = record
                    if (replacing != null && replacing.uri != record.uri) replaceOld = replacing
                    then?.invoke(record)
                }
            }
            exporting = false
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        // ===== the picture area: swipe sideways for other clips, up for the details, tap for the controls =====
        Box(
            Modifier
                .fillMaxSize()
                .verticalSheetDrag(startOnPicture, { dy -> dragSheet(dy) }, { releaseSheet() })
        ) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                val c = list[page]
                Box(
                    Modifier
                        .fillMaxSize()
                        // no onDoubleTap here: onPictureTap tells single, double and further taps apart itself, so taps in a row count
                        .pointerInput(Unit) { detectTapGestures(onTap = { o -> pictureTap(if (o.x < size.width / 2f) -1 else 1) }) },
                    contentAlignment = Alignment.Center
                ) {
                    val playing = page == activePage && playable
                    if (playing) {
                        AndroidView(
                            factory = { ctx -> viewerPlayerView(ctx, player) },
                            modifier = Modifier.fillMaxSize(),
                            // a swipe to another clip removes this view: unhook it from the player, or the player keeps it alive
                            // (and keeps telling it about every event) until the viewer closes
                            onRelease = { it.player = null }
                        )
                    }
                    // the clip's still picture. It is the SAME picture before and after the page becomes the playing one (it is never
                    // removed and made again), so it never has to load again and there is no empty (black) frame when the swipe ends.
                    // Over the player it stays until the player has drawn its first picture, then fades out.
                    // (it is kept even when fully faded, see-through, so it is not made again when the page stops playing)
                    // Its background is black, also over the player: a player that has never played yet doesn't know the video's shape
                    // when it draws its first picture, so for a frame or two that picture is stretched over the whole page. The black
                    // around the still hides the stretched top and bottom until the player has the right shape (it fades with the still).
                    Thumb(
                        stillKeyFor(c), clipPictureUri(c, openable), stillMsFor(c),
                        Modifier.fillMaxSize().alpha(if (playing) stillAlpha else 1f),
                        ContentScale.Fit, VIEWER_PICTURE_HEIGHT, Color.Black,
                        placeholderKey = clipPictureKey(c)
                    )
                    if (page == activePage && !playable) {
                        Text(
                            "The video can't be opened right now.",
                            color = Color.White, style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.background(Color(0xAA000000)).padding(8.dp)
                        )
                    }
                }
            }

            if (playable) {
                PlayerOverlay(
                    player, controlsVisible, { controlsVisible = it }, use, skipSeconds, onSkipChange, autoReplay, onAutoReplayChange
                )
            }

            // "−5 s" / "+5 s" in the middle of the half that was double-tapped (raised above the buttons while they show)
            val hint = skipHint
            if (hint != null) {
                Row(Modifier.fillMaxSize()) {
                    for (side in listOf(-1, 1)) {
                        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                            if (hint.first == side) {
                                Text(
                                    (if (side < 0) "−" else "+") + "${hint.second} s",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .offset(y = if (controlsVisible) (-90).dp else 0.dp)
                                        .background(Color(0x99000000), RoundedCornerShape(20.dp))
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (controlsVisible) {
                Row(
                    Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .background(Color(0x66000000))
                        .systemBarsPadding()
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { leave() }) { Text("\u2039 Back", color = Color.White) }
                    Column(Modifier.weight(1f)) {
                        Text(current.title, color = Color.White, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${activePage + 1} / ${list.size}",
                            color = Color(0xFFCCCCCC), style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        // ===== while choosing clips to export: tick this one, and choose its scramble, without leaving the player =====
        if (selection != null && sheetP < 0.5f) {
            Column(
                Modifier
                    .align(Alignment.TopEnd)
                    .systemBarsPadding()
                    .padding(top = if (controlsVisible) 56.dp else 8.dp, end = 10.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (editable && !current.noClip) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onToggleSelect(current) }
                            .padding(4.dp)
                    ) {
                        SelectMark(current.listKey in selection, 34.dp)
                    }
                    val on = withScramble(current)
                    Text(
                        if (on) "Scramble: on" else "Scramble: off",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (on) Color(0xCC2E7D32) else Color(0xCC000000))
                            .clickable { setScramble(current, !on) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                } else {
                    Text(
                        if (current.noClip) "No clip: too close to the solve before" else "Can't be exported",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.background(Color(0xCC000000), RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // ===== (3.2-F) a single solve with no time yet: asked here, over the video, so it can be read off the stopped timer =====
        if (footage.isSingle && current.index >= 0 && timeOf(current).isBlank() && sheetP < 0.5f) {
            var draft by remember(current.listKey) { mutableStateOf("") }
            val ok = parseTimeSeconds(draft) != null
            val faint = Color(0x99FFFFFF)
            Column(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .systemBarsPadding()
                    .padding(top = if (controlsVisible) 56.dp else 8.dp, start = 10.dp, end = 10.dp)
                    .background(Color(0xDD000000), RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Text("Type the time the timer showed", color = Color.White, style = MaterialTheme.typography.labelLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ':' } },
                        singleLine = true,
                        placeholder = { Text("e.g. 12.412 or 1:02.34") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { if (ok) setTime(current, draft.trim()) }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White, unfocusedTextColor = Color.White, cursorColor = Color.White,
                            focusedBorderColor = Color.White, unfocusedBorderColor = faint,
                            focusedPlaceholderColor = faint, unfocusedPlaceholderColor = faint
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { setTime(current, draft.trim()) }, enabled = ok) { Text("Save") }
                }
                Text(
                    "Pause on the stopped timer. Penalty, event and trim are in the details (swipe up).",
                    color = Color(0xFFCCCCCC), style = MaterialTheme.typography.labelSmall
                )
            }
        }

        // ===== (4.0) a clip whose start is a guess from when the time was shown: did it start before the solve? (see asksStart) =====
        AnimatedVisibility(
            visible = asksStart && startAskDue && sheetP < 0.5f,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .systemBarsPadding()
                    .padding(
                        top = (if (controlsVisible) 56.dp else 8.dp) + (if (selection != null) START_ASK_BELOW_TICK else 0.dp),
                        start = 10.dp, end = 10.dp
                    )
                    .background(Color(0xDD000000), RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                if (startNo[current.listKey] != true) {
                    Text(START_QUESTION, color = Color.White, style = MaterialTheme.typography.titleSmall)
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            val c = current
                            checkedNow[c.listKey] = true
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    try {
                                        SessionStore.markCutReviewed(context, c.footage.id, c.cut.stopSec)
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) { }
                                }
                            }
                        }) { Text("Yes") }
                        OutlinedButton(
                            onClick = { startNo[current.listKey] = true },
                            border = BorderStroke(1.dp, Color(0x99FFFFFF))
                        ) { Text("No", color = Color.White) }
                    }
                } else {
                    Text("Add padding before until the start is in.", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    Button(
                        onClick = {
                            setSheet(true)
                            scope.launch { padsAt.bringIntoView() }
                        },
                        modifier = Modifier.padding(top = 8.dp)
                    ) { Text("Show padding") }
                }
            }
        }

        if (showHint && sheetP < 0.05f && !controlsVisible) {
            SwipeUpHint(Modifier.align(Alignment.Center).padding(top = 120.dp))
        }

        // ===== the sheet: switches, note, export, where the clip comes from =====
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(sheetHeightDp)
                .offset { IntOffset(0, ((1f - sheetP) * travelPx).roundToInt()) },
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(Modifier.fillMaxSize().verticalSheetDrag(startOnSheet, { dy -> dragSheet(dy) }, { releaseSheet() })) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(peekDp)
                        .pointerInput(Unit) { detectTapGestures(onTap = { setSheet(sheetP < 0.5f) }) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .width(44.dp)
                            .height(5.dp)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f), RoundedCornerShape(3.dp))
                    )
                }
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(sheetScroll)
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 28.dp)
                ) {
                    // The sheet follows what you do with a clip, top to bottom:
                    //   1. what it is (time, solve, where in the video), and anything that needs you first (missing video, check);
                    //   2. what to do with it (Export / Editor / Delete file) and whether it is exported;
                    //   (4.0) its tags as a button under the title;
                    //   3. the solve's result (penalty);  4. what the clip file contains (range, scramble, buffers);
                    //   5. your own records (note, Shared on);  6. the video it comes from (and a single solve's Delete / Forget).
                    val exportedFile = exportedFor(current)
                    val (plus2Now, dnfNow) = penaltyOf(current)
                    val single = footage.isSingle               // (3.2-F) a single solve: edited here, not in the editor
                    val wholeFile = single && !footage.isTrimmed // untrimmed, the file itself is the clip

                    // ===== 1. what this clip is =====
                    Row(verticalAlignment = Alignment.Bottom) {
                        // (3.2-C) with its penalty: "13.263 (+2)", "DNF(11.263)"
                        val shown = shownTime(timeOf(current), plus2Now, dnfNow)
                        Text(
                            when {
                                shown.isEmpty() -> "time unknown"
                                hasPenalty(plus2Now, dnfNow) -> shown
                                else -> "$shown s"
                            },
                            style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            (if (current.index >= 0) current.placeText + "  |  " else "") +
                                    "at ${formatTime(Math.round(current.cut.stopSec * 1000.0))} in the video",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text(current.title, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    // (4.0, owner 2026-11-30: the tags were hard to find, down under Solve) the clip's tags right under its title, as a
                    // button with the tag icon: "3x3 OH · GAN 12 · Competition", or "Add tags". A tap opens the tag window.
                    if (current.index >= 0) {
                        val shownTag = tagTextOf(current)
                        val shownCube = resolveTag(cubeOv[current.listKey] ?: current.cut.cube, current.footage.cube)
                        val parts = listOf(shownTag, shownCube, current.footage.place).filter { it.isNotEmpty() }
                        val ink = MaterialTheme.colorScheme.onSecondaryContainer
                        Row(
                            Modifier
                                .padding(top = 6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .clickable { tagWindow = true }
                                .padding(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TagIcon(ink, 18.dp)
                            Spacer(Modifier.width(6.dp))
                            if (shownTag.isNotEmpty()) {
                                PuzzleIcon(shownTag, ink, 16.dp)
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                if (parts.isEmpty()) "Add tags" else parts.joinToString(" \u00B7 "),
                                color = ink, style = MaterialTheme.typography.labelLarge,
                                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
                            )
                            Text("  \u203A", color = ink, style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    // ===== what needs you first: the missing video blocks most buttons, the check asks for a look before exporting =====
                    if (!sourceOk) {
                        InfoNote(
                            "The original video is missing. Your saved cuts are safe: pick the video to bring every clip back.",
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        OutlinedButton(
                            onClick = { scope.launch { flushNotes(); onReconnect(footage) } },
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                        ) { Text("Reconnect video") }
                    }
                    if (current.needsCheck && checkedNow[current.listKey] == true) {
                        CheckedMark(modifier = Modifier.padding(top = 6.dp))
                    } else if (current.needsCheck) {
                        Text(
                            highlightCheck("check: " + current.checkText),
                            style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp)
                        )
                        // (4.0) a find that needs a check is either fine or no solve at all (owner, 2026-11-27): both answers
                        // on one line. A single solve has Forget at the bottom instead.
                        val canFine = editable && !current.cut.reviewed
                        val canDrop = editable && !single
                        if (canFine || canDrop) {
                            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                // the same button as on the editor's cards
                                if (canFine) ItsFineButton(onClick = {
                                    val c = current
                                    checkedNow[c.listKey] = true
                                    scope.launch {
                                        withContext(Dispatchers.IO) {
                                            try { SessionStore.markCutReviewed(context, c.footage.id, c.cut.stopSec) } catch (e: Exception) { }
                                        }
                                    }
                                })
                                if (canDrop) NotASolveButton(onClick = {
                                    // the scan's list and the exports must not change under a scan or a batch export
                                    if (AnalysisQueue.isBusy(current.footage.id)) actionHint = "This video is being scanned. Try again when it's done."
                                    else if (batchRunning || exporting) actionHint = "Clips are being exported. Try again when it's done."
                                    else confirmNotSolve = true
                                })
                            }
                        }
                    } else if (current.cut.note.isNotEmpty()) {
                        Text(current.cut.note, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                    }

                    // ===== 2. what you can do with this clip: export it, (4.1) share it, open it in the editor, delete its exported file =====
                    // (all four always show, greyed out when they can't be used, so the row never changes shape)
                    val canDeleteFile = exportedFile != null && exportedFile.trashedMs == 0L
                    // what a tap on a greyed-out button says (short, and says what to do instead); (4.0) a find that is no solve
                    // at all is deleted in the editor (or with Not a solve when it needs a check), not here (owner, 2026-11-27)
                    val noVideoHint = if (current.solveDeleted) "This solve was deleted in the editor. Only its exported file is left."
                    else if (!sourceOk) "The original video is missing. Tap Reconnect video above to use it again."
                    else "This clip no longer matches a solve. Open the video in the editor from the Sessions tab."
                    val noFileHint = if (exportedFile == null && single) "Not exported, so there's no copy to delete. To remove the solve, use Forget below."
                    else if (exportedFile == null) "Not exported yet, so there's no file to delete.\nNot a real solve? Tap Editor and delete it there."
                    else "This file is already in the phone's trash. Restore it from Recently deleted."
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SheetAction(
                            if (exporting) "Exporting..." else if (exportedFile != null) "Export again" else "Export",
                            MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary,
                            enabled = editable && !exporting && !wholeFile, modifier = Modifier.weight(1f),
                            onDisabledClick = {
                                if (wholeFile) actionHint = "This clip is the whole video file, so it needs no export. Trim it (Edit) to make a copy."
                                else if (!exporting) actionHint = noVideoHint
                            },
                            icon = { c -> ExportIcon(c, 22.dp) }
                        ) { if (exportedFile != null) confirmReexport = true else doExport() }
                        // (4.1) Share: the file it has goes straight to the share window; without one, it asks to export it first
                        val shareNow = shareFileOf(current, openable, exportedFile)
                        SheetAction(
                            "Share",
                            MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.onSurface,
                            enabled = shareNow != null || (editable && !exporting), modifier = Modifier.weight(1f),
                            onDisabledClick = { if (!exporting) actionHint = "No file to share yet, and it can't be exported. $noVideoHint" },
                            icon = { c -> ShareIcon(c, 22.dp) }
                        ) {
                            if (shareNow != null) shareClipFiles(context, listOf(shareNow)).let { if (it.isNotEmpty()) actionHint = it }
                            else confirmShareExport = true
                        }
                        SheetAction(
                            if (single) "Edit" else "Editor",
                            MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.onSurface,
                            enabled = editable, modifier = Modifier.weight(1f),
                            onDisabledClick = { actionHint = noVideoHint },
                            icon = { c -> EditIcon(c, 22.dp) }
                        ) { if (single) singleEdit = true else scope.launch { flushNotes(); onOpenEditor(current) } }
                        SheetAction(
                            "Delete exported file",
                            MaterialTheme.colorScheme.surfaceContainerHighest, AppColors.danger,
                            enabled = canDeleteFile, modifier = Modifier.weight(1f),
                            onDisabledClick = { actionHint = noFileHint },
                            icon = { c -> TrashIcon(c, 22.dp) }
                        ) { confirmTrash = true }
                    }
                    if (actionHint.isNotEmpty()) {
                        InfoNote(actionHint, modifier = Modifier.padding(top = 8.dp))
                        LaunchedEffect(actionHint) {
                            delay(5000)                     // the hint goes away by itself
                            actionHint = ""
                        }
                    }
                    if (exportMessage.isNotEmpty()) {
                        Text(exportMessage, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                    }
                    // the export's state sits right under the Export button it belongs to
                    Text(
                        if (exportedFile != null) "Exported as ${exportedFile.fileName} on ${formatDate(exportedFile.exportedMs)}"
                        else if (wholeFile) "The whole video file is the clip, so it needs no export."
                        else "Not exported yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (exportedFile != null) AppColors.keep else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    if (playsExport) {
                        Text("The original video is gone, so this is the exported file.", style = MaterialTheme.typography.bodySmall)
                    }

                    // ===== 3. the solve: (3.2-C) the penalty. (4.0) Its tags moved up, under the title =====
                    if (current.index >= 0) {
                        SheetHeading("Solve")
                        Text("Penalty", style = MaterialTheme.typography.labelLarge)

                        PenaltyPicker(plus2Now, dnfNow) { n, dnf -> setPenalty(current, n, dnf) }
                        if (exportedFile != null && exportedFile.trashedMs == 0L) {
                            Text("A penalty renames the exported file to match.", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    // ===== 4. what the clip file contains (changes here show up in the editor too) =====
                    if (editable) {
                        SheetHeading("Clip")
                        if (!single) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Include the scramble", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = withScramble(current), onCheckedChange = { setScramble(current, it) })
                            }
                            // (3.2-D) this clip's own padding ("buffers" in the code; a single solve has its trim instead)
                            // (4.0) brought into view by the start question's Show padding
                            Column(Modifier.bringIntoViewRequester(padsAt)) {
                                PaddingHeading(modifier = Modifier.padding(top = 4.dp))
                                val (ownBefore, ownAfter) = padsOf(current)
                                val extra = if (isReadAtTheEnd(current.cut.note)) END_EXTRA_BEFORE else 0.0
                                if (extra > 0.0 && !withScramble(current)) ShownLateNote(Modifier.padding(vertical = 4.dp))
                                PadEditor(
                                    footage.beforePad.toDouble(), footage.afterPad.toDouble(), ownBefore, ownAfter,
                                    extraBefore = extra,
                                    roomBefore = roomBefore(current.cut.stopSec, timeOf(current), extra)       // (4.0) "Up to the start of the video"
                                ) { b, a -> setPads(current, b, a) }
                            }
                        } else if (wholeFile) {
                            Text("The whole video file is the clip. Tap Edit above to trim it.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            Text("Trimmed. Tap Edit above to change it.", style = MaterialTheme.typography.bodySmall)
                        }
                        if (exportedFile != null) {
                            Text(
                                "Your exported file stays as it is. Exporting again makes a new file.",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }

                    // ===== 5. your own records: note, and (3.2-E) where it was shared =====
                    val canNote = current.index >= 0
                    val note = noteDrafts[current.listKey] ?: current.cut.userNote
                    SheetHeading("Note and sharing")
                    if (canNote) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Note", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                            TextButton(onClick = { noteDrafts[current.listKey] = ""; noteVersion++ }, enabled = note.isNotEmpty()) { Text("Clear") }
                        }
                        OutlinedTextField(
                            value = note,
                            onValueChange = { noteDrafts[current.listKey] = it; noteVersion++ },
                            placeholder = { Text("Write a note") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("Shared on", style = MaterialTheme.typography.labelLarge)
                        val shared = sharedOf(current)
                        Row(
                            Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (p in SOCIAL_PLATFORMS) {
                                SocialChip(p, p in shared) { toggleSharedOn(current, p) }
                            }
                        }
                    } else {
                        Text(
                            "This clip no longer matches a solve, so it can't take a note.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    // ===== 6. where it comes from =====
                    SheetHeading(if (single) "This video" else "From this video")
                    Card(
                        Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !single, onClick = { scope.launch { flushNotes(); onShowSession(footage) } })
                    ) {
                        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Thumb(
                                footageThumbKey(footage), if (sourceOk) Uri.parse(footage.uri) else null, footage.durationMs / 10,
                                Modifier.width(54.dp).aspectRatio(THUMB_ASPECT).clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(footage.title, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(
                                    formatDate(dateOf(footage)) + "  |  " + formatTime(footage.durationMs) +
                                            (if (single) "  |  one solve" else "  |  ${stats[footage.id]?.solves ?: 0} " + (if (sourceOk) "solves" else "exported")),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "File: ${footage.displayName}" + (if (!sourceOk) " (deleted or moved)" else ""),
                                    style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                                if (!single) Text("Tap to see only this video's clips", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    // (3.2-F) a single solve has no Footage card, so its Delete video and Forget are here, last (each one warns first)
                    if (single) {
                        Spacer(Modifier.height(10.dp))
                        if (sourceOk && footage.trashedMs == 0L) {
                            DangerButton("Delete video") { scope.launch { flushNotes(); onDeleteVideo(footage) } }
                            Spacer(Modifier.height(8.dp))
                        }
                        DangerButton("Forget this solve") { scope.launch { flushNotes(); onForget(footage) } }
                    }
                }
            }
        }

        if (tagWindow && current.index >= 0) {
            val ownP = ownTags(current)
            TagDialog(
                title = "Tags for this clip",
                puzzle = ownP,
                cube = cubeOv[current.listKey] ?: current.cut.cube,
                forClip = true,
                followPuzzle = current.footage.puzzle,

                followCube = current.footage.cube,
                kinds = TagKind.forClips,
                knownCubes = orderTags(allClips.map { it.cube } + allClips.map { it.footage.cube }, emptyList()),
                intro = CLIP_PLACE_NOTE,
                onDismiss = { tagWindow = false },
                onDone = { choice -> tagWindow = false; setTags(current, choice) }
            )
        }

        val trashTarget = exportedFor(current)
        if (confirmTrash && trashTarget != null) {
            // (4.0-E) the original video is gone: this file is all that is left of the solve, and the clip leaves the Gallery with it
            val lastCopy = !sourceOk && current.index >= 0
            AlertDialog(
                onDismissRequest = { confirmTrash = false },
                title = { Text("Delete this exported file?") },
                text = {
                    Column {
                        if (lastCopy) {
                            InfoNote(
                                kind = NoteKind.PROBLEM,
                                title = "This is the last copy of this solve",
                                text = if (footage.trashedMs > 0) "Its original video is in the trash. Restore the video to keep the solve."
                                else "Its original video is deleted.",
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }
                        BulletLines(
                            listOf(
                                "${trashTarget.fileName} (in Movies/CubeCut) goes to the phone's trash and leaves your gallery apps. Android asks you to confirm next.",
                                "Restore it from Recently deleted within about 30 days. After that it's gone for good.",
                                if (lastCopy || current.solveDeleted) "The clip leaves the Gallery." else "The solve, its cut and your note stay in CubeCut."
                            )
                        )
                        // (4.0) the file isn't the problem when the find is no solve at all (owner, 2026-11-27)
                        if (!lastCopy && !current.solveDeleted && editable && !footage.isSingle) {
                            InfoNote(
                                "Not a real solve? Cancel, tap Editor and delete it there.",
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        }
                    }
                },
                confirmButton = { Button(onClick = { confirmTrash = false; onTrashExport(trashTarget) }) { Text("Delete") } },
                dismissButton = { TextButton(onClick = { confirmTrash = false }) { Text("Cancel") } }
            )
        }

        // ===== (4.0) Not a solve: the solve leaves CubeCut, after this warning (owner, 2026-11-27) =====
        if (confirmNotSolve && editable && !footage.isSingle) {
            val doomed = current
            val file = exportedFor(doomed)
            AlertDialog(
                onDismissRequest = { confirmNotSolve = false },
                title = { Text("Delete this solve?") },
                text = {
                    Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                        Text(doomed.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("at ${formatTime(Math.round(doomed.cut.stopSec * 1000.0))} in the video", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(10.dp))
                        EffectLine(Effect.GOES, "The solve leaves CubeCut, with its tags, penalty and note")
                        EffectLine(Effect.STAYS, "The video stays as it is")
                        if (file != null && file.trashedMs == 0L) {
                            EffectLine(Effect.STAYS, "Its exported file stays. The Gallery shows it as \"Solve deleted\"")
                        }
                        EffectLine(Effect.UNDO, "No Undo. To get it back, use Add a missed solve in the editor")
                        Spacer(Modifier.height(8.dp))
                        InfoNote(
                            kind = NoteKind.CHECK,
                            text = "Find solves again may find it again.",
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Text(
                            "The solves after it move up a number.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        DangerButton("Delete solve") {
                            confirmNotSolve = false
                            scope.launch {
                                flushNotes()
                                val done = withContext(Dispatchers.IO) {
                                    try { SessionStore.deleteCut(context, doomed.footage.id, doomed.cut.stopSec); true } catch (e: Exception) { false }
                                }
                                if (done) onSolveDeleted(doomed) else actionHint = "Couldn't delete the solve."
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { confirmNotSolve = false }) { Text("Cancel") } }
            )
        }

        // ===== (3.2-F) a single solve's time and trim (its penalty, tag, note and Shared on are in the sheet) =====
        if (singleEdit && footage.isSingle && current.index >= 0) {
            val f = footage
            SingleSolveDialog(
                title = "Edit this solve",
                uri = Uri.parse(f.uri),
                durationMs = f.durationMs,
                startTime = timeOf(current),
                startTrim = f.trimStartSec to f.trimEndSec,
                askPenalty = false,
                askPuzzle = false,
                exported = exportedFor(current) != null,
                onCancel = { singleEdit = false },
                onSave = { input ->
                    singleEdit = false
                    scope.launch {
                        flushNotes()
                        val stop = withContext(Dispatchers.IO) {
                            try { SessionStore.updateSingle(context, f, input.timeText, input.trimStart, input.trimEnd) } catch (e: Exception) { null }
                        }
                        if (stop != null) onSingleSaved(f, stop) else exportMessage = "Couldn't save the change."
                    }
                }
            )
        }

        // ===== (3.2-D) padding changed on an exported clip: make the file again? =====
        val reexportFile = exportedFor(current)
        if (reexportAsk == current.listKey && reexportFile != null && editable) {
            AlertDialog(
                onDismissRequest = { reexportAsk = "" },
                title = { Text("Re-export now?") },
                text = {
                    BulletLines(
                        listOf(
                            "The exported file still has the old padding.",
                            "Re-export makes a new file. Then you choose what happens to the old one."
                        )
                    )
                },
                confirmButton = { Button(onClick = { reexportAsk = ""; doExport(replacing = reexportFile) }) { Text("Re-export") } },
                dismissButton = { TextButton(onClick = { reexportAsk = "" }) { Text("Later") } }
            )
        }

        // ===== (3.2-D) after that re-export: the old file goes to the trash (ADR-0008), after this warning =====
        val oldFile = replaceOld
        if (oldFile != null) {
            AlertDialog(
                onDismissRequest = { replaceOld = null },
                title = { Text("Move the old file to the trash?") },
                text = {
                    Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                        Text(oldFile.fileName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(10.dp))
                        EffectLine(Effect.STAYS, "The new file with the new padding stays")
                        EffectLine(Effect.GOES, "The old file goes to the phone's trash")
                        EffectLine(Effect.UNDO, "Restore it from Recently deleted within about 30 days")
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Android asks you to confirm next.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        DangerButton("Move old file to trash") { replaceOld = null; onTrashOldExport(oldFile) }
                    }
                },
                confirmButton = { TextButton(onClick = { replaceOld = null }) { Text("Keep both") } }
            )
        }

        if (confirmReexport) {
            AlertDialog(
                onDismissRequest = { confirmReexport = false },
                title = { Text("Export again?") },
                text = {
                    Text(
                        "This solve was already exported. Exporting again makes a second file in Movies/CubeCut. The first one stays.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = { Button(onClick = { confirmReexport = false; doExport() }) { Text("Export again") } },
                dismissButton = { TextButton(onClick = { confirmReexport = false }) { Text("Cancel") } }
            )
        }
        // (4.1) Share on a clip that has no file yet
        if (confirmShareExport) {
            AlertDialog(
                onDismissRequest = { confirmShareExport = false },
                title = { Text("Export it first?") },
                text = {
                    Text(
                        "Not exported yet. CubeCut saves it in Movies/CubeCut, then opens the share window.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        confirmShareExport = false
                        doExport { record -> shareClipFiles(context, listOf(Uri.parse(record.uri))).let { if (it.isNotEmpty()) actionHint = it } }
                    }) { Text("Export and share") }
                },
                dismissButton = { TextButton(onClick = { confirmShareExport = false }) { Text("Cancel") } }
            )
        }
    }
}