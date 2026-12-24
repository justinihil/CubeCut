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

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// ---------------------------------------------------------------------------------------
// Since CubeCut 3.0 the phone remembers your sessions (the database itself has its own DB_VERSION below).
//
// What is stored is NOT video. For every raw session video ("footage") the app keeps one small record
// (where the file is, what it is called, how long it is, the buffer settings) and one small record per cut
// (the same things a CutItem already holds). The clips themselves are worked out from the cuts by
// computeClips() whenever they are needed, so 1000 solves are only a few dozen KB.
//
// Plain Android SQLite is used on purpose (no extra libraries, nothing to add to the Gradle files).
// The database has a version number; when a later version of CubeCut needs more columns, it is upgraded in
// Helper.onUpgrade() without losing anything.
// ---------------------------------------------------------------------------------------

/** One raw session video the app knows about. */
class Footage(
    val id: Long,
    val uri: String,              // the permanent link to the video (see keepAccess below)
    val displayName: String,      // the file name, e.g. "20261102_101530.mp4"
    val sizeBytes: Long,
    val durationMs: Long,
    val title: String,            // what the app shows; starts as the file name without ".mp4"
    val dateTakenMs: Long,        // when the session was filmed (0 = unknown)
    val addedMs: Long,            // when it was first imported
    val lastScanMs: Long,         // when Find solves last ran on it (0 = never)
    val beforePad: Float,         // the buffer settings used for this session
    val afterPad: Float,
    val scrambleAll: Boolean,
    val cutCount: Int,            // how many cuts are saved for it
    // the timer's place: where CubeCut found it (timerFrameMs -1, timerTyped ""), or before 4.0 where it was set up by hand
    val timerFrameMs: Long,       // where in the video the timer was set up by hand (-1 = never, or found)
    val timerCorners: String,     // the box around the timer (8 numbers, comma separated), for the Edit window's zoom
    val timerTyped: String,       // the number typed for a setup by hand (no longer read since 4.0-0)
    val trashedMs: Long,          // when CubeCut moved the video to the phone's trash (0 = it is not in the trash)
    val puzzle: String = "",      // the event tag of the whole video (3x3 OH...; "" = not tagged); a clip follows it unless the clip has its own
    val kind: String = KIND_SESSION,   // KIND_SESSION, or KIND_SINGLE for a clip of one solve (3.2-F)
    val trimStartSec: Double? = null,  // a single solve's trim, in seconds of the file (null = not trimmed: the whole file plays)
    val trimEndSec: Double? = null,
    val scanState: String = "",        // (4.0-C) SCAN_QUEUED, SCAN_NO_TIMER, SCAN_ASKS, or "" (never scanned in the background, or done)
    val cube: String = "",             // (4.0-F) the cube model of the whole video ("" = not tagged); a clip follows it unless it has its own
    val place: String = ""             // (4.0-F) where it was filmed (PLACES, "" = not tagged); the video's only
)

/** (4.0-C) [Footage.scanState]: waiting for, or in, a background scan. Queued again when the app starts (AnalysisQueue.resume). */
const val SCAN_QUEUED = "queued"

/** (4.0-C) [Footage.scanState]: the last scan didn't find the timer. The card says *Timer not found*; the solves are added by hand. */
const val SCAN_NO_TIMER = "no_timer"

/** (4.0-C) [Footage.scanState]: the last scan saw two numbers run and asks which one is the timer. */
const val SCAN_ASKS = "asks"

/** [Footage.kind] of a whole practice session, found with Find solves. */
const val KIND_SESSION = "session"

/** [Footage.kind] of a video that holds one solve, imported without Find solves (3.2-F). */
const val KIND_SINGLE = "single"

/** (3.2-F) True for a video of one solve, imported without Find solves. It never opens in the editor and isn't on the Footage tab. */
val Footage.isSingle: Boolean get() = kind == KIND_SINGLE

/** (3.2-F) True for a single solve with a trim: its clip is a part of the file, so it is exported as a copy. Untrimmed, the file is the clip. */
val Footage.isTrimmed: Boolean get() = trimStartSec != null || trimEndSec != null

/** What opening a video gave: its record, and the cuts saved earlier (empty for a video seen for the first time). */
class OpenedSession(val footage: Footage, val cuts: List<CutItem>, val isNew: Boolean)

/** "Nov 2, 2026" in the phone's own style. [ms] <= 0 gives "date unknown". */
fun formatDate(ms: Long): String =
    if (ms <= 0L) "date unknown" else DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(ms))

object SessionStore {

    private const val DB_NAME = "cubecut_sessions.db"
    private const val DB_VERSION = 13

    private class Helper(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {
        override fun onConfigure(db: SQLiteDatabase) {
            db.setForeignKeyConstraintsEnabled(true)   // deleting a footage record deletes its cuts too
        }

        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE footage (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "uri TEXT NOT NULL, " +
                        "display_name TEXT NOT NULL, " +
                        "size_bytes INTEGER NOT NULL, " +
                        "duration_ms INTEGER NOT NULL, " +
                        "title TEXT NOT NULL, " +
                        "date_taken_ms INTEGER NOT NULL DEFAULT 0, " +
                        "added_ms INTEGER NOT NULL, " +
                        "last_scan_ms INTEGER NOT NULL DEFAULT 0, " +
                        "before_pad REAL NOT NULL DEFAULT 2.5, " +
                        "after_pad REAL NOT NULL DEFAULT 2.5, " +
                        "scramble_all INTEGER NOT NULL DEFAULT 1, " +
                        "timer_frame_ms INTEGER NOT NULL DEFAULT -1, " +
                        "timer_corners TEXT NOT NULL DEFAULT '', " +
                        "timer_typed TEXT NOT NULL DEFAULT '', " +
                        "trashed_ms INTEGER NOT NULL DEFAULT 0, " +
                        "puzzle TEXT NOT NULL DEFAULT '', " +                 // the event (4.0)
                        "category TEXT NOT NULL DEFAULT '', " +               // not used since 4.0 (version 13)
                        "kind TEXT NOT NULL DEFAULT 'session', " +
                        "trim_start_sec REAL, " +
                        "trim_end_sec REAL, " +
                        "scan_state TEXT NOT NULL DEFAULT '', " +
                        "cube TEXT NOT NULL DEFAULT '', " +
                        "place TEXT NOT NULL DEFAULT '')"
            )
            db.execSQL(
                "CREATE TABLE cuts (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "footage_id INTEGER NOT NULL REFERENCES footage(id) ON DELETE CASCADE, " +
                        "stop_sec REAL NOT NULL, " +
                        "time_text TEXT NOT NULL, " +
                        "included INTEGER NOT NULL, " +
                        "note TEXT NOT NULL, " +
                        "include_scramble INTEGER NOT NULL, " +
                        "user_note TEXT NOT NULL DEFAULT '', " +
                        "user_edited INTEGER NOT NULL DEFAULT 0, " +
                        "reviewed INTEGER NOT NULL DEFAULT 0, " +
                        "puzzle TEXT NOT NULL DEFAULT '', " +                 // the event (4.0)
                        "category TEXT NOT NULL DEFAULT '', " +               // not used since 4.0 (version 13)
                        "plus2_count INTEGER NOT NULL DEFAULT 0, " +
                        "dnf INTEGER NOT NULL DEFAULT 0, " +
                        "before_pad REAL, " +
                        "after_pad REAL, " +
                        "shared_on TEXT NOT NULL DEFAULT '', " +
                        "seen_ms INTEGER NOT NULL DEFAULT 0, " +
                        "cube TEXT NOT NULL DEFAULT '')"
            )
            db.execSQL("CREATE INDEX cuts_by_footage ON cuts(footage_id)")
            createExportsTable(db)
            createHintsTable(db)
        }

        private fun createExportsTable(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE exports (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "footage_id INTEGER NOT NULL REFERENCES footage(id) ON DELETE CASCADE, " +
                        "stop_sec REAL NOT NULL, " +
                        "time_text TEXT NOT NULL, " +
                        "uri TEXT NOT NULL, " +
                        "file_name TEXT NOT NULL, " +
                        "offset_sec REAL NOT NULL, " +
                        "exported_ms INTEGER NOT NULL, " +
                        "trashed_ms INTEGER NOT NULL DEFAULT 0)"
            )
            db.execSQL("CREATE INDEX exports_by_footage ON exports(footage_id)")
        }

        private fun createHintsTable(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE hints (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "footage_id INTEGER NOT NULL REFERENCES footage(id) ON DELETE CASCADE, " +
                        "from_sec REAL NOT NULL, " +
                        "to_sec REAL NOT NULL, " +
                        "seek_sec REAL NOT NULL, " +
                        "reason TEXT NOT NULL, " +
                        "dismissed INTEGER NOT NULL DEFAULT 0)"
            )
            db.execSQL("CREATE INDEX hints_by_footage ON hints(footage_id)")
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            if (oldVersion < 2) {
                // version 2: your own note per cut, and a record of every exported clip
                db.execSQL("ALTER TABLE cuts ADD COLUMN user_note TEXT NOT NULL DEFAULT ''")
                createExportsTable(db)
            }
            if (oldVersion < 3) {
                // version 3: where the timer was set up on this video (so it doesn't have to be set up again)
                db.execSQL("ALTER TABLE footage ADD COLUMN timer_frame_ms INTEGER NOT NULL DEFAULT -1")
                db.execSQL("ALTER TABLE footage ADD COLUMN timer_corners TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE footage ADD COLUMN timer_typed TEXT NOT NULL DEFAULT ''")
            }
            if (oldVersion < 4) {
                // version 4: when a video or an exported clip was moved to the phone's trash from CubeCut (0 = not in the trash)
                db.execSQL("ALTER TABLE footage ADD COLUMN trashed_ms INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE exports ADD COLUMN trashed_ms INTEGER NOT NULL DEFAULT 0")
            }
            if (oldVersion < 5) {
                // version 5: has the user changed this cut? (a re-scan with Find solves leaves changed cuts alone)
                db.execSQL("ALTER TABLE cuts ADD COLUMN user_edited INTEGER NOT NULL DEFAULT 0")
                // older cuts have no such record: count the ones that clearly show a change as changed, so a re-scan never undoes it
                // ('added by you' is ADDED_BY_YOU_NOTE as it was then; an old upgrade step is never edited)
                db.execSQL(
                    "UPDATE cuts SET user_edited = 1 WHERE user_note <> '' OR note = 'added by you' OR (included = 0 AND note = '') " +
                            "OR include_scramble <> (SELECT f.scramble_all FROM footage f WHERE f.id = cuts.footage_id)"
                )
            }
            if (oldVersion < 6) {
                // version 6: you can mark a cut's "check" as looked at
                db.execSQL("ALTER TABLE cuts ADD COLUMN reviewed INTEGER NOT NULL DEFAULT 0")
            }
            if (oldVersion < 7) {
                // version 7 (CubeCut 3.2): puzzle and category tags, the kind of video and a single solve's trim, and per clip:
                // its own tags, penalty, buffers and where it was shared. Empty / NULL = follows the video, so no clip changes.
                db.execSQL("ALTER TABLE footage ADD COLUMN puzzle TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE footage ADD COLUMN category TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE footage ADD COLUMN kind TEXT NOT NULL DEFAULT 'session'")
                db.execSQL("ALTER TABLE footage ADD COLUMN trim_start_sec REAL")
                db.execSQL("ALTER TABLE footage ADD COLUMN trim_end_sec REAL")
                db.execSQL("ALTER TABLE cuts ADD COLUMN puzzle TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE cuts ADD COLUMN category TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE cuts ADD COLUMN plus2_count INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cuts ADD COLUMN dnf INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cuts ADD COLUMN before_pad REAL")
                db.execSQL("ALTER TABLE cuts ADD COLUMN after_pad REAL")
                db.execSQL("ALTER TABLE cuts ADD COLUMN shared_on TEXT NOT NULL DEFAULT ''")
                // one-off: Shared on starts as the platforms the note names (the note text is left as it is). These cuts all have
                // a note, so they are already marked user_edited (version 5 step, updateCutNote).
                db.rawQuery("SELECT id, user_note FROM cuts WHERE user_note <> ''", null).use { c ->
                    while (c.moveToNext()) {
                        val shared = sharedOnFromNoteV7(c.getString(1))
                        if (shared.isEmpty()) continue
                        val v = ContentValues()
                        v.put("shared_on", encodeSharedOn(shared))
                        db.update("cuts", v, "id = ?", arrayOf(c.getLong(0).toString()))
                    }
                }
            }
            if (oldVersion < 8) {
                // version 8 (CubeCut 3.3): where a solve may be missing, found by Find solves (MissedSolves.kt)
                createHintsTable(db)
            }
            if (oldVersion < 9) {
                // version 9 (CubeCut 4.0-C): how the video's last background scan ended, or that it waits for one (AnalysisQueue.kt)
                db.execSQL("ALTER TABLE footage ADD COLUMN scan_state TEXT NOT NULL DEFAULT ''")
            }
            if (oldVersion < 10) {
                // version 10 (CubeCut 4.0-D): when a clip was first opened or exported, for the "New" badge. Every clip saved before
                // counts as seen, so the upgrade doesn't mark the whole Gallery as new.
                db.execSQL("ALTER TABLE cuts ADD COLUMN seen_ms INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE cuts SET seen_ms = ${System.currentTimeMillis()}")
            }
            if (oldVersion < 11) {
                // version 11 (CubeCut 4.0-F): the cube model (video and clip, like the puzzle) and where it was filmed (video only)
                db.execSQL("ALTER TABLE footage ADD COLUMN cube TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE footage ADD COLUMN place TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE cuts ADD COLUMN cube TEXT NOT NULL DEFAULT ''")
            }
            if (oldVersion < 12) {
                // version 12 (CubeCut 4.0): a time already on the timer when the video began is no solve, so it is not kept any more
                // (owner, 2026-11-27). Before, the scan saved it switched off and the editor listed it as "Not a clip".
                db.execSQL("DELETE FROM cuts WHERE included = 0 AND note LIKE '$LEFTOVER_NOTE_START%'")
            }
            if (oldVersion < 13) {
                // version 13 (CubeCut 4.0): the puzzle and the solve type are one tag, the event (owner, 2026-11-30): "3x3" + "OH"
                // becomes "3x3 OH" in the `puzzle` column, and `category` is emptied and no longer used. A clip shows what it showed
                // (clipEventOf). A tag isn't something a scan sets, so `user_edited` is left as it is.
                val videos = HashMap<Long, Pair<String, String>>()
                db.rawQuery("SELECT id, puzzle, category FROM footage", null).use { c ->
                    while (c.moveToNext()) videos[c.getLong(0)] = Pair(c.getString(1), c.getString(2))
                }
                db.rawQuery("SELECT id, footage_id, puzzle, category FROM cuts WHERE puzzle <> '' OR category <> ''", null).use { c ->
                    while (c.moveToNext()) {
                        val (vp, vk) = videos[c.getLong(1)] ?: Pair("", "")
                        val v = ContentValues()
                        v.put("puzzle", clipEventOf(c.getString(2), c.getString(3), vp, vk))
                        v.put("category", "")
                        db.update("cuts", v, "id = ?", arrayOf(c.getLong(0).toString()))
                    }
                }
                for ((id, tags) in videos) {
                    if (tags.second.isEmpty()) continue
                    val v = ContentValues()
                    v.put("puzzle", eventOf(tags.first, tags.second))
                    v.put("category", "")
                    db.update("footage", v, "id = ?", arrayOf(id.toString()))
                }
            }
        }
    }

    @Volatile private var helper: Helper? = null

    private fun db(context: Context): SQLiteDatabase {
        val h = helper ?: synchronized(this) {
            helper ?: Helper(context.applicationContext).also { helper = it }
        }
        return h.writableDatabase
    }

    // ---------------------------------------------------------------- the video file itself

    /** File name and size of the video behind [uri] (name "" / size -1 if the provider doesn't say). */
    private fun nameAndSize(context: Context, uri: Uri): Pair<String, Long> {
        var name = ""
        var size = -1L
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val n = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val s = c.getColumnIndex(OpenableColumns.SIZE)
                    if (n >= 0 && !c.isNull(n)) name = c.getString(n) ?: ""
                    if (s >= 0 && !c.isNull(s)) size = c.getLong(s)
                }
            }
        } catch (e: Exception) {
        }
        return Pair(name, size)
    }

    /** When the video was filmed: the date inside the file, else the file's "last modified", else 0 (unknown). */
    private fun dateTaken(context: Context, uri: Uri): Long {
        try {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(context, uri)
                val raw = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE)
                if (raw != null && raw.length >= 15) {
                    val f = SimpleDateFormat("yyyyMMdd'T'HHmmss", Locale.US)
                    f.timeZone = TimeZone.getTimeZone("UTC")
                    val d = f.parse(raw.substring(0, 15))
                    if (d != null && d.time > 0L) return d.time
                }
            } finally {
                r.release()
            }
        } catch (e: Exception) {
        }
        try {
            context.contentResolver.query(uri, arrayOf(DocumentsContract.Document.COLUMN_LAST_MODIFIED), null, null, null)?.use { c ->
                if (c.moveToFirst() && !c.isNull(0)) {
                    val t = c.getLong(0)
                    if (t > 0L) return t
                }
            }
        } catch (e: Exception) {
        }
        return 0L
    }

    /** True if the video can still be opened (it may have been deleted or moved). */
    fun canOpen(context: Context, uri: Uri): Boolean = try {
        context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
    } catch (e: Exception) {
        false
    }

    /** Asks Android to remember our permission to read this video (so the link still works after a restart). */
    fun keepAccess(context: Context, uri: Uri) {
        try {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (e: Exception) {
            // some providers don't allow it; the video still works for this run
        }
    }

    private fun releaseAccess(context: Context, uri: String) {
        try {
            context.contentResolver.releasePersistableUriPermission(Uri.parse(uri), Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (e: Exception) {
        }
    }

    // ---------------------------------------------------------------- opening a video

    /**
     * Called when a video is imported. Recognises a video the app has seen before (same file name, size and length;
     * a different link to the same file is fine and just replaces the stored link) and returns its saved cuts and settings.
     * A video seen for the first time gets a new record that starts with the current buffer settings.
     */
    fun openOrCreate(
        context: Context, uri: Uri, durationMs: Long,
        beforePad: Float, afterPad: Float, scrambleAll: Boolean
    ): OpenedSession {
        val (name, size) = nameAndSize(context, uri)
        val d = db(context)
        val id = findKnownId(d, uri, name, size, durationMs)
        if (id >= 0) {
            val values = ContentValues()
            values.put("uri", uri.toString())
            if (name.isNotEmpty()) values.put("display_name", name)
            if (size > 0) values.put("size_bytes", size)
            d.update("footage", values, "id = ?", arrayOf(id.toString()))
            return OpenedSession(getFootage(context, id)!!, loadCuts(context, id), false)
        }
        val shownName = if (name.isNotEmpty()) name else "Session video"
        val values = ContentValues()
        values.put("uri", uri.toString())
        values.put("display_name", shownName)
        values.put("size_bytes", size)
        values.put("duration_ms", durationMs)
        values.put("title", shownName.substringBeforeLast('.', shownName))
        values.put("date_taken_ms", dateTaken(context, uri))
        values.put("added_ms", System.currentTimeMillis())
        values.put("before_pad", beforePad.toDouble())
        values.put("after_pad", afterPad.toDouble())
        values.put("scramble_all", if (scrambleAll) 1 else 0)
        val newId = d.insertOrThrow("footage", null, values)
        return OpenedSession(getFootage(context, newId)!!, emptyList(), true)
    }

    private fun singleCutValues(footageId: Long, stop: Double, timeText: String, plus2Count: Int, dnf: Boolean): ContentValues {
        val c = ContentValues()
        c.put("footage_id", footageId)
        c.put("stop_sec", stop)
        c.put("time_text", timeText)
        c.put("included", 1)
        c.put("note", "")
        c.put("include_scramble", 1)
        c.put("user_edited", 1)
        c.put("plus2_count", plus2Count.coerceAtLeast(0))
        c.put("dnf", if (dnf) 1 else 0)
        return c
    }

    /**
     * (3.2-F) Changes a single solve's time and trim. Its stop follows the new end, and so does its export record (the link is the
     * stop, invariant 6), in the same transaction. The penalty, tags, note and *Shared on* stay. Returns the new stop.
     */
    fun updateSingle(context: Context, f: Footage, timeText: String, trimStart: Double?, trimEnd: Double?): Double {
        val d = db(context)
        val id = f.id.toString()
        d.beginTransaction()
        try {
            val v = ContentValues()
            putPad(v, "trim_start_sec", trimStart)
            putPad(v, "trim_end_sec", trimEnd)
            d.update("footage", v, "id = ?", arrayOf(id))
            val newStop = singleRange(getFootage(context, f.id)!!).second
            val oldStop = loadCuts(context, f.id).firstOrNull()?.stopSec
            if (oldStop == null) {
                d.insertOrThrow("cuts", null, singleCutValues(f.id, newStop, timeText, 0, false))
            } else {
                val c = ContentValues()
                c.put("stop_sec", newStop)
                c.put("time_text", timeText)
                c.put("user_edited", 1)
                d.update("cuts", c, "footage_id = ?", arrayOf(id))
                if (Math.abs(oldStop - newStop) >= 0.0005) {
                    val e = ContentValues()
                    e.put("stop_sec", newStop)
                    d.update("exports", e, "footage_id = ? AND ABS(stop_sec - ?) < $SAME_SOLVE_SEC", arrayOf(id, oldStop.toString()))
                }
            }
            d.setTransactionSuccessful()
            return newStop
        } finally {
            d.endTransaction()
        }
    }

    /**
     * The saved record [openOrCreate] would reopen for this video, or null for a video seen for the first time. Changes nothing,
     * so the import can ask "Imported before" first and a Cancel leaves no trace.
     */
    fun findKnown(context: Context, uri: Uri, durationMs: Long): Footage? {
        val (name, size) = nameAndSize(context, uri)
        val id = findKnownId(db(context), uri, name, size, durationMs)
        return if (id >= 0) getFootage(context, id) else null
    }

    /** The identity rules of [openOrCreate] (ADR-0005): the record's id, or -1. */
    private fun findKnownId(d: SQLiteDatabase, uri: Uri, name: String, size: Long, durationMs: Long): Long {
        var id = -1L
        // 1. the very same link (this also survives renaming the file: the link doesn't change). The length must still fit.
        d.query("footage", arrayOf("id", "duration_ms"), "uri = ?", arrayOf(uri.toString()), null, null, "added_ms DESC", "1").use { c ->
            if (c.moveToFirst() && Math.abs(c.getLong(1) - durationMs) <= 1000L) id = c.getLong(0)
        }
        // 2. the same file name, size and length (the video was moved or restored and got a new link)
        if (id < 0 && name.isNotEmpty()) {
            d.query(
                "footage", arrayOf("id"), "display_name = ? AND size_bytes = ? AND duration_ms = ?",
                arrayOf(name, size.toString(), durationMs.toString()), null, null, "added_ms DESC", "1"
            ).use { c -> if (c.moveToFirst()) id = c.getLong(0) }
        }
        // 3. the same exact size and length under another name (the video was renamed AND got a new link)
        if (id < 0 && size > 0) {
            d.query(
                "footage", arrayOf("id"), "size_bytes = ? AND duration_ms = ?",
                arrayOf(size.toString(), durationMs.toString()), null, null, "added_ms DESC", "1"
            ).use { c -> if (c.moveToFirst()) id = c.getLong(0) }
        }
        return id
    }

    // ---------------------------------------------------------------- reading

    private const val FOOTAGE_SELECT =
        "SELECT f.id, f.uri, f.display_name, f.size_bytes, f.duration_ms, f.title, f.date_taken_ms, f.added_ms, f.last_scan_ms, " +
                "f.before_pad, f.after_pad, f.scramble_all, " +
                "(SELECT COUNT(*) FROM cuts c WHERE c.footage_id = f.id), " +
                "f.timer_frame_ms, f.timer_corners, f.timer_typed, f.trashed_ms, " +
                "f.puzzle, f.kind, f.trim_start_sec, f.trim_end_sec, f.scan_state, f.cube, f.place " +
                "FROM footage f"

    private fun android.database.Cursor.doubleOrNull(i: Int): Double? = if (isNull(i)) null else getDouble(i)

    private fun readFootage(c: android.database.Cursor) = Footage(
        id = c.getLong(0), uri = c.getString(1), displayName = c.getString(2), sizeBytes = c.getLong(3),
        durationMs = c.getLong(4), title = c.getString(5), dateTakenMs = c.getLong(6), addedMs = c.getLong(7),
        lastScanMs = c.getLong(8), beforePad = c.getFloat(9), afterPad = c.getFloat(10), scrambleAll = c.getInt(11) == 1,
        cutCount = c.getInt(12),
        timerFrameMs = c.getLong(13), timerCorners = c.getString(14), timerTyped = c.getString(15), trashedMs = c.getLong(16),
        puzzle = c.getString(17), kind = c.getString(18),
        trimStartSec = c.doubleOrNull(19), trimEndSec = c.doubleOrNull(20), scanState = c.getString(21),
        cube = c.getString(22), place = c.getString(23)
    )

    fun getFootage(context: Context, id: Long): Footage? =
        db(context).rawQuery("$FOOTAGE_SELECT WHERE f.id = ?", arrayOf(id.toString())).use { c ->
            if (c.moveToFirst()) readFootage(c) else null
        }

    /** Every known session, newest first (by the date it was filmed, else by when it was imported). */
    fun listFootage(context: Context): List<Footage> =
        db(context).rawQuery(
            "$FOOTAGE_SELECT ORDER BY CASE WHEN f.date_taken_ms > 0 THEN f.date_taken_ms ELSE f.added_ms END DESC", null
        ).use { c ->
            val out = ArrayList<Footage>()
            while (c.moveToNext()) out.add(readFootage(c))
            out
        }

    fun loadCuts(context: Context, footageId: Long): List<CutItem> =
        db(context).query(
            "cuts", arrayOf(
                "stop_sec", "time_text", "included", "note", "include_scramble", "user_note", "user_edited", "reviewed",
                "puzzle", "plus2_count", "dnf", "before_pad", "after_pad", "shared_on", "seen_ms", "cube"
            ),
            "footage_id = ?", arrayOf(footageId.toString()), null, null, "stop_sec ASC, id ASC"
        ).use { c ->
            val out = ArrayList<CutItem>()
            while (c.moveToNext()) {
                val cut = CutItem(
                    c.getDouble(0), c.getString(1), c.getInt(2) == 1, c.getString(3), c.getInt(4) == 1, c.getString(5), c.getInt(6) == 1, c.getInt(7) == 1,
                    puzzle = c.getString(8), plus2Count = c.getInt(9), dnf = c.getInt(10) == 1,
                    beforePad = c.doubleOrNull(11), afterPad = c.doubleOrNull(12), sharedOn = decodeSharedOn(c.getString(13)),
                    seenMs = c.getLong(14), cube = c.getString(15)
                )
                // every cut is a solve (see normalizeIncluded in RescanMerge.kt); (4.0) a "left over" one is never kept
                if (!isLeftover(cut)) out.add(normalizeIncluded(cut))
            }
            out
        }

    // ---------------------------------------------------------------- writing

    /**
     * Saves the editor's cuts and settings for one video, in one go (all or nothing).
     * [moves]: cuts you moved with the -0.5 / +0.5 buttons since the last save, as (where it was saved -> where it is now). An export
     * is linked to its solve by where the cut is, so its record moves along, in the same step as the cuts (both are saved or neither).
     * A record is not moved when the new spot is within SAME_SOLVE_SEC (0.05 s) of another cut or of another solve's export: two solves would then
     * share one export. It then stays where it was, as before moves were followed.
     */
    fun saveSession(
        context: Context, footageId: Long, cuts: List<CutItem>, beforePad: Float, afterPad: Float, scrambleAll: Boolean,
        moves: Map<Double, Double> = emptyMap()
    ) {
        val d = db(context)
        d.beginTransaction()
        try {
            val settings = ContentValues()
            settings.put("before_pad", beforePad.toDouble())
            settings.put("after_pad", afterPad.toDouble())
            settings.put("scramble_all", if (scrambleAll) 1 else 0)
            d.update("footage", settings, "id = ?", arrayOf(footageId.toString()))
            d.delete("cuts", "footage_id = ?", arrayOf(footageId.toString()))
            for (cut in withoutLeftovers(cuts)) {
                val v = ContentValues()
                v.put("footage_id", footageId)
                v.put("stop_sec", cut.stopSec)
                v.put("time_text", cut.timeText)
                v.put("included", if (cut.included) 1 else 0)
                v.put("note", cut.note)
                v.put("include_scramble", if (cut.includeScramble) 1 else 0)
                v.put("user_note", cut.userNote)
                v.put("user_edited", if (cut.edited) 1 else 0)
                v.put("reviewed", if (cut.reviewed) 1 else 0)
                v.put("puzzle", cut.puzzle)
                v.put("plus2_count", cut.plus2Count)
                v.put("dnf", if (cut.dnf) 1 else 0)
                putPad(v, "before_pad", cut.beforePad)
                putPad(v, "after_pad", cut.afterPad)
                v.put("shared_on", encodeSharedOn(cut.sharedOn))
                v.put("seen_ms", cut.seenMs)
                v.put("cube", cut.cube)
                d.insert("cuts", null, v)
            }
            val id = footageId.toString()
            for ((from, to) in moves) {
                if (Math.abs(from - to) < 0.0005) continue                                  // moved back to where it was
                if (cuts.count { Math.abs(it.stopSec - to) < SAME_SOLVE_SEC } > 1) continue          // another cut is right there
                val taken = d.rawQuery(
                    "SELECT COUNT(*) FROM exports WHERE footage_id = ? AND ABS(stop_sec - ?) < $SAME_SOLVE_SEC AND ABS(stop_sec - ?) >= $SAME_SOLVE_SEC",
                    arrayOf(id, to.toString(), from.toString())
                ).use { c -> c.moveToFirst() && c.getInt(0) > 0 }
                if (taken) continue                                                          // another solve's export is there
                val v = ContentValues()
                v.put("stop_sec", to)
                d.update("exports", v, "footage_id = ? AND ABS(stop_sec - ?) < $SAME_SOLVE_SEC", arrayOf(id, from.toString()))
            }
            d.setTransactionSuccessful()
        } finally {
            d.endTransaction()
        }
    }

    /**
     * Everything the Gallery shows. The rules:
     *  - the video can still be opened: every cut of the session is shown, each tagged exported or not, plus every exported file whose
     *    solve was deleted in the editor (tagged "Solve deleted", so CubeCut never loses sight of a file it made);
     *  - the video is gone: only the clips that were exported (and whose exported file still exists) are shown.
     */
    fun loadGallery(context: Context): GalleryData {
        val footage = listFootage(context)
        val clips = ArrayList<GalleryClip>()
        val openable = HashMap<Long, Boolean>()
        val hintsTo = HashMap<Long, List<MissedHint>>()
        for (f in footage) {
            // a video CubeCut moved to the trash still answers when asked to open, so the trash flag decides, not the answer
            val sourceOk = f.trashedMs == 0L && canOpen(context, Uri.parse(f.uri))
            openable[f.id] = sourceOk
            val cuts = loadCuts(context, f.id)
            if (sourceOk) hintsTo[f.id] = hintsToShow(loadHints(context, f.id), cuts).filter { !it.dismissed }
            val exports = loadExports(context, f.id).filter { it.trashedMs == 0L && canOpen(context, Uri.parse(it.uri)) }
            if (sourceOk) {
                val checks = checkCuts(cuts, clipsFor(f, cuts))
                for ((i, c) in cuts.withIndex()) {
                    val e = exports.filter { Math.abs(it.stopSec - c.stopSec) < SAME_SOLVE_SEC }.maxByOrNull { it.exportedMs }
                    clips.add(GalleryClip(f, i, cuts.size, c, e, false, checks.warnings[i] ?: "", i in checks.noClip))
                }
                // exported files whose solve is gone (deleted in the editor): shown from the file, newest export per spot
                val orphans = exports.filter { e -> cuts.none { Math.abs(it.stopSec - e.stopSec) < SAME_SOLVE_SEC } }
                    .groupBy { Math.round(it.stopSec * 20.0) }.map { entry -> entry.value.maxByOrNull { it.exportedMs }!! }
                for (e in orphans) {
                    clips.add(GalleryClip(f, -1, cuts.size, CutItem(e.stopSec, e.timeText, true, "", true), e, true, solveDeleted = true))
                }
            } else {
                val latestPerStop = exports.sortedBy { it.stopSec }.groupBy { Math.round(it.stopSec * 20.0) }.map { entry -> entry.value.maxByOrNull { it.exportedMs }!! }
                for (e in latestPerStop) {
                    var idx = -1
                    var bestGap = 0.5
                    for ((i, c) in cuts.withIndex()) {
                        val gap = Math.abs(c.stopSec - e.stopSec)
                        if (gap < bestGap) { bestGap = gap; idx = i }
                    }
                    val base = if (idx >= 0) cuts[idx] else CutItem(e.stopSec, e.timeText, true, "", true)
                    clips.add(GalleryClip(f, idx, cuts.size, base, e, true))
                }
                // (3.2-F) a single solve has no Footage card, so with no file left it still shows (with no picture): its viewer
                // offers Reconnect video and Forget
                if (f.isSingle && latestPerStop.isEmpty() && cuts.isNotEmpty()) {
                    clips.add(GalleryClip(f, 0, cuts.size, cuts[0], null, false))
                }
            }
        }
        return GalleryData(footage, clips, openable, hintsTo)
    }

    // ---------------------------------------------------------------- exported clips

    fun loadExports(context: Context, footageId: Long): List<ExportedClip> =
        db(context).query(
            "exports", arrayOf("id", "stop_sec", "time_text", "uri", "file_name", "offset_sec", "exported_ms", "trashed_ms"),
            "footage_id = ?", arrayOf(footageId.toString()), null, null, "stop_sec ASC, id ASC"
        ).use { c ->
            val out = ArrayList<ExportedClip>()
            while (c.moveToNext()) {
                out.add(ExportedClip(c.getLong(0), footageId, c.getDouble(1), c.getString(2), c.getString(3), c.getString(4), c.getDouble(5), c.getLong(6), c.getLong(7)))
            }
            out
        }

    /**
     * Remembers the clips an export has just written. A clip exported again replaces the earlier record for the same solve, except
     * a record whose file is in the phone's trash: that one is kept, so the file stays in Recently deleted and can still be restored.
     * Returns [items] with the ids they were saved under. A screen that keeps a record (the viewer) needs that id: a penalty rename
     * and a delete find the record by it.
     */
    fun recordExports(context: Context, footageId: Long, items: List<ExportedClip>): List<ExportedClip> {
        val d = db(context)
        val saved = ArrayList<ExportedClip>()
        d.beginTransaction()
        try {
            for (e in items) {
                d.delete(
                    "exports", "footage_id = ? AND ABS(stop_sec - ?) < $SAME_SOLVE_SEC AND trashed_ms = 0",
                    arrayOf(footageId.toString(), e.stopSec.toString())
                )
                val v = ContentValues()
                v.put("footage_id", footageId)
                v.put("stop_sec", e.stopSec)
                v.put("time_text", e.timeText)
                v.put("uri", e.uri)
                v.put("file_name", e.fileName)
                v.put("offset_sec", e.offsetSec)
                v.put("exported_ms", e.exportedMs)
                val id = d.insert("exports", null, v)
                saved.add(if (id > 0) ExportedClip(id, footageId, e.stopSec, e.timeText, e.uri, e.fileName, e.offsetSec, e.exportedMs) else e)
                markSeen(d, footageId, e.stopSec, SAME_SOLVE_SEC)              // (4.0-D) an exported clip isn't new any more
            }
            d.setTransactionSuccessful()
        } finally {
            d.endTransaction()
        }
        return saved
    }

    /** (3.2-C) Remembers the new name of an exported file after CubeCut renamed it (a penalty changed). The link stays `stop_sec`. */
    fun setExportFileName(context: Context, exportId: Long, fileName: String) {
        val v = ContentValues()
        v.put("file_name", fileName)
        db(context).update("exports", v, "id = ?", arrayOf(exportId.toString()))
    }

    /**
     * The exported file of one solve that the Gallery would show: the newest one at [stopSec] that is not in the trash and still
     * opens, or null. Used by the editor's Edit window to rename it after a penalty change.
     */
    fun liveExportAt(context: Context, footageId: Long, stopSec: Double): ExportedClip? =
        loadExports(context, footageId)
            .filter { Math.abs(it.stopSec - stopSec) < SAME_SOLVE_SEC && it.trashedMs == 0L && canOpen(context, Uri.parse(it.uri)) }
            .maxByOrNull { it.exportedMs }

    /** Saves your note for one cut (found by its stop time). Since 3.2-E *Shared on* has its own chips, so the note is just text. */
    fun updateCutNote(context: Context, footageId: Long, stopSec: Double, userNote: String) {
        val v = ContentValues()
        v.put("user_note", userNote)
        updateCut(context, footageId, stopSec, v)
    }

    /**
     * Writes [v] into one cut (found by its stop time) and marks it changed by you, so a re-scan leaves it alone (invariant 4).
     * Every single-field write from the Gallery goes through here.
     */
    private fun updateCut(context: Context, footageId: Long, stopSec: Double, v: ContentValues) {
        v.put("user_edited", 1)
        db(context).update("cuts", v, "footage_id = ? AND ABS(stop_sec - ?) < 0.0005", arrayOf(footageId.toString(), stopSec.toString()))
    }

    /** A per-clip buffer: a number of seconds, or NULL when the clip follows the video's buffer. */
    private fun putPad(v: ContentValues, column: String, pad: Double?) {
        if (pad == null) v.putNull(column) else v.put(column, pad)
    }

    /** Sets one clip's own event tag ("" = follows its video's tag, NO_TAG = not tagged even if the video is). */
    fun updateCutTags(context: Context, footageId: Long, stopSec: Double, puzzle: String) {
        val v = ContentValues()
        v.put("puzzle", puzzle)
        updateCut(context, footageId, stopSec, v)
    }

    /** (3.2-F) Sets the time the timer showed for one cut (a single solve's time typed in the viewer). */
    fun updateCutTime(context: Context, footageId: Long, stopSec: Double, timeText: String) {
        val v = ContentValues()
        v.put("time_text", timeText)
        updateCut(context, footageId, stopSec, v)
    }

    /** Sets one clip's penalty: how many +2s, and DNF. The time the timer showed is not changed. */
    fun updateCutPenalty(context: Context, footageId: Long, stopSec: Double, plus2Count: Int, dnf: Boolean) {
        val v = ContentValues()
        v.put("plus2_count", plus2Count.coerceAtLeast(0))
        v.put("dnf", if (dnf) 1 else 0)
        updateCut(context, footageId, stopSec, v)
    }

    /** Sets one clip's own before and after buffers in seconds (null = follows the video's slider). */
    fun updateCutPads(context: Context, footageId: Long, stopSec: Double, beforePad: Double?, afterPad: Double?) {
        val v = ContentValues()
        putPad(v, "before_pad", beforePad)
        putPad(v, "after_pad", afterPad)
        updateCut(context, footageId, stopSec, v)
    }

    /** Sets where one clip was shared (names from SOCIAL_PLATFORMS). The note is not touched. */
    fun updateCutSharedOn(context: Context, footageId: Long, stopSec: Double, sharedOn: List<String>) {
        val v = ContentValues()
        v.put("shared_on", encodeSharedOn(sharedOn))
        updateCut(context, footageId, stopSec, v)
    }

    /** (4.0-F) The video's cube model and place. A video setting, like its puzzle, so no clip is marked `edited`. Null = unchanged. */
    fun updateFootageCubePlace(context: Context, footageId: Long, cube: String?, place: String?) {
        val v = ContentValues()
        if (cube != null) v.put("cube", cube)
        if (place != null) v.put("place", place)
        if (v.size() > 0) db(context).update("footage", v, "id = ?", arrayOf(footageId.toString()))
    }

    /** (4.0-F) One clip's own cube model ("" = follows its video's, NO_TAG = none), marked `edited` like its puzzle. */
    fun updateCutCube(context: Context, footageId: Long, stopSec: Double, cube: String) {
        val v = ContentValues()
        v.put("cube", cube)
        updateCut(context, footageId, stopSec, v)
    }

    /**
     * Tags a whole video with an event ("" = not tagged). Its clips follow the tag unless they have their own. It is a video setting,
     * like the scramble switch, so it leaves `user_edited` alone.
     */
    fun updateFootageTags(context: Context, footageId: Long, puzzle: String) {
        val v = ContentValues()
        v.put("puzzle", puzzle)
        db(context).update("footage", v, "id = ?", arrayOf(footageId.toString()))
    }

    /**
     * Points a saved session at a video again (after the file was deleted and restored, moved or renamed: Android then gives it a new
     * link). The length must match. Returns a message to show.
     */
    fun relink(context: Context, footage: Footage, uri: Uri): String {
        val dur = try {
            readDurationMs(context, uri)
        } catch (e: Exception) {
            return "Couldn't open that video: ${e.message ?: e.javaClass.simpleName}"
        }
        if (Math.abs(dur - footage.durationMs) > 1500L) {
            return "That video is ${formatTime(dur)} long, but \"${footage.title}\" is ${formatTime(footage.durationMs)}. Pick the original video."
        }
        val (name, size) = nameAndSize(context, uri)
        val v = ContentValues()
        v.put("uri", uri.toString())
        if (name.isNotEmpty()) v.put("display_name", name)
        if (size > 0) v.put("size_bytes", size)
        db(context).update("footage", v, "id = ?", arrayOf(footage.id.toString()))
        return "Reconnected \"${footage.title}\". Its clips are back."
    }

    // ---------------------------------------------------------------- (3.2-G) backup, restore and reconnecting in bulk

    /** Every exported-file record of every video (Backup writes the live ones). */
    fun loadAllExports(context: Context): List<ExportedClip> =
        listFootage(context).flatMap { loadExports(context, it.id) }

    /**
     * (3.2-G) Adds one video from a backup, unless this phone already has it ([matchVideo] against every saved video: the phone
     * wins, nothing here is changed). It comes back with no link to its file (`uri` = ''): Reconnect videos, or importing the video
     * again, gives it one. Its exports come back without a link too (Reconnect exported clips). All or nothing. Returns false when
     * the video was already here.
     */
    fun restoreVideo(context: Context, f: Footage, cuts: List<CutItem>, exports: List<ExportedClip>, hints: List<MissedHint> = emptyList()): Boolean {
        val d = db(context)
        d.beginTransaction()
        try {
            if (matchVideo(f.displayName, f.sizeBytes, f.durationMs, listFootage(context)) != null) return false
            val v = ContentValues()
            v.put("uri", "")
            v.put("display_name", f.displayName)
            v.put("size_bytes", f.sizeBytes)
            v.put("duration_ms", f.durationMs)
            v.put("title", f.title)
            v.put("date_taken_ms", f.dateTakenMs)
            v.put("added_ms", f.addedMs)
            v.put("last_scan_ms", f.lastScanMs)
            v.put("before_pad", f.beforePad.toDouble())
            v.put("after_pad", f.afterPad.toDouble())
            v.put("scramble_all", if (f.scrambleAll) 1 else 0)
            v.put("timer_frame_ms", f.timerFrameMs)
            v.put("timer_corners", f.timerCorners)
            v.put("timer_typed", f.timerTyped)
            v.put("puzzle", f.puzzle)
            v.put("cube", f.cube)
            v.put("place", f.place)
            v.put("kind", f.kind)
            putPad(v, "trim_start_sec", f.trimStartSec)
            putPad(v, "trim_end_sec", f.trimEndSec)
            val id = d.insertOrThrow("footage", null, v)
            saveSession(context, id, cuts, f.beforePad, f.afterPad, f.scrambleAll)
            saveHints(context, id, hints)
            recordExports(context, id, exports.map {
                ExportedClip(0L, id, it.stopSec, it.timeText, "", it.fileName, it.offsetSec, it.exportedMs)
            })
            d.setTransactionSuccessful()
            return true
        } finally {
            d.endTransaction()
        }
    }

    /**
     * (3.2-G) Reconnects many videos at once: each picked file is matched by name, size and length ([matchVideo]) to a saved video
     * whose file can't be opened. A picked file that matches nothing gets its permission back (the phone keeps at most 512).
     * Returns (reconnected, not matched).
     */
    fun reconnectVideos(context: Context, uris: List<Uri>): Pair<Int, Int> {
        val waiting = listFootage(context).filter { it.trashedMs == 0L && !canOpen(context, Uri.parse(it.uri)) }.toMutableList()
        var done = 0
        for (uri in uris) {
            val (name, size) = nameAndSize(context, uri)
            val dur = try { readDurationMs(context, uri) } catch (e: Exception) { -1L }
            val f = if (dur > 0) matchVideo(name, size, dur, waiting) else null
            if (f == null) {
                releaseAccess(context, uri.toString())
                continue
            }
            val v = ContentValues()
            v.put("uri", uri.toString())
            if (name.isNotEmpty()) v.put("display_name", name)
            db(context).update("footage", v, "id = ?", arrayOf(f.id.toString()))
            waiting.remove(f)
            done++
        }
        return Pair(done, uris.size - done)
    }

    /**
     * (3.2-G) Reconnects exported clips after a restore or a reinstall: each picked file is matched by its exact file name to an
     * export record whose file can't be opened. Returns (reconnected, not matched).
     */
    fun reconnectExports(context: Context, uris: List<Uri>): Pair<Int, Int> {
        val waiting = loadAllExports(context).filter { it.trashedMs == 0L && !canOpen(context, Uri.parse(it.uri)) }.toMutableList()
        var done = 0
        for (uri in uris) {
            val name = nameAndSize(context, uri).first
            val e = matchExport(name, waiting)
            if (e == null) {
                releaseAccess(context, uri.toString())
                continue
            }
            val v = ContentValues()
            v.put("uri", uri.toString())
            db(context).update("exports", v, "id = ?", arrayOf(e.id.toString()))
            waiting.remove(e)
            done++
        }
        return Pair(done, uris.size - done)
    }

    /** Gives a session a new title (an empty title is ignored). */
    fun renameFootage(context: Context, footageId: Long, title: String) {
        val t = title.trim()
        if (t.isEmpty()) return
        val v = ContentValues()
        v.put("title", t)
        db(context).update("footage", v, "id = ?", arrayOf(footageId.toString()))
    }

    /** Remembers where the timer was set up on this video: the picture (its time in the video), the four corners and the typed number. */
    /**
     * (3.3-C) Remembers where CubeCut found the timer by itself: the box around its numbers, in frame pixels, as 8 corner numbers. The
     * columns once also held a timer set up by hand (with a typed number and a picture time). (4.0-0) That setup is gone, so a found
     * timer now replaces one, and the typed number is cleared.
     */
    fun saveFoundTimer(context: Context, footageId: Long, box: Area) {
        val c = doubleArrayOf(
            box.left.toDouble(), box.top.toDouble(), box.right.toDouble(), box.top.toDouble(),
            box.right.toDouble(), box.bottom.toDouble(), box.left.toDouble(), box.bottom.toDouble()
        )
        val v = ContentValues()
        v.put("timer_frame_ms", -1L)
        v.put("timer_corners", c.joinToString(","))
        v.put("timer_typed", "")
        db(context).update("footage", v, "id = ?", arrayOf(footageId.toString()))
    }

    /** Where the timer is in this video (8 numbers), found or (before 4.0) set up by hand, or null. For pictures only, not for reading it. */
    fun timerPlaceOf(f: Footage): DoubleArray? = cornersIn(f)

    private fun cornersIn(f: Footage): DoubleArray? {
        val parts = f.timerCorners.split(',').mapNotNull { it.trim().toDoubleOrNull() }
        return if (parts.size == 8) parts.toDoubleArray() else null
    }

    /** Marks one cut's "check" as looked at (found by its stop time). The editor sees the change. */
    fun markCutReviewed(context: Context, footageId: Long, stopSec: Double) {
        val v = ContentValues()
        v.put("reviewed", 1)
        v.put("user_edited", 1)
        db(context).update("cuts", v, "footage_id = ? AND ABS(stop_sec - ?) < 0.0005", arrayOf(footageId.toString(), stopSec.toString()))
    }

    /**
     * (4.0) Deletes one cut (found by its stop time): the viewer's *Not a solve*, the same as the editor's red bin. Its export record
     * stays, so an exported file is still shown, as "Solve deleted" (loadGallery). A re-scan may find it again, like after the editor.
     */
    fun deleteCut(context: Context, footageId: Long, stopSec: Double) {
        db(context).delete("cuts", "footage_id = ? AND ABS(stop_sec - ?) < 0.0005", arrayOf(footageId.toString(), stopSec.toString()))
    }

    /** Switches the scramble of one cut on or off (found by its stop time). The editor sees the change. */
    fun updateCutScramble(context: Context, footageId: Long, stopSec: Double, includeScramble: Boolean) {
        val v = ContentValues()
        v.put("include_scramble", if (includeScramble) 1 else 0)
        v.put("user_edited", 1)
        db(context).update("cuts", v, "footage_id = ? AND ABS(stop_sec - ?) < 0.0005", arrayOf(footageId.toString(), stopSec.toString()))
    }

    /**
     * Switches the scramble on or off for a whole video, the same as the editor's *Scramble in all clips* switch: the video setting
     * (`scramble_all`, which new solves from a re-scan follow) and every cut. It is a video setting, so it leaves `user_edited` alone
     * and a re-scan still updates the solves you haven't touched (ADR-0013).
     * The Gallery uses it when every clip of a video is ticked (3.1-E).
     */
    fun setVideoScramble(context: Context, footageId: Long, includeScramble: Boolean) {
        val d = db(context)
        val flag = if (includeScramble) 1 else 0
        d.beginTransaction()
        try {
            d.update("footage", ContentValues().apply { put("scramble_all", flag) }, "id = ?", arrayOf(footageId.toString()))
            d.update("cuts", ContentValues().apply { put("include_scramble", flag) }, "footage_id = ?", arrayOf(footageId.toString()))
            d.setTransactionSuccessful()
        } finally {
            d.endTransaction()
        }
    }

    /**
     * (4.0) Sets a whole video's clip settings at once (the Gallery's *Clip settings…*, owner 2026-11-26): the scramble of every clip
     * ([scramble]) and the extra time of the video ([before] / [after], both or neither). Every clip then follows the video again: its
     * own scramble and own extra time are overwritten (the owner chose that "all at once" means all). A video setting, like the
     * editor's sliders and its all-clips switch, so no clip is marked `edited` and a re-scan may still update them. Null = unchanged.
     */
    fun applyVideoClipSettings(context: Context, footageId: Long, scramble: Boolean?, before: Double?, after: Double?) {
        val d = db(context)
        d.beginTransaction()
        try {
            val f = ContentValues()
            val c = ContentValues()
            if (scramble != null) {
                f.put("scramble_all", if (scramble) 1 else 0)
                c.put("include_scramble", if (scramble) 1 else 0)
            }
            if (before != null && after != null) {
                f.put("before_pad", before)
                f.put("after_pad", after)
                c.putNull("before_pad")
                c.putNull("after_pad")
            }
            if (f.size() > 0) d.update("footage", f, "id = ?", arrayOf(footageId.toString()))
            if (c.size() > 0) d.update("cuts", c, "footage_id = ?", arrayOf(footageId.toString()))
            d.setTransactionSuccessful()
        } finally {
            d.endTransaction()
        }
    }

    // ---------------------------------------------------------------- the phone's trash

    /**
     * The link to a video in Android's media library, which is what the system's "move to trash" request needs. Videos picked from the
     * file picker's Videos or Images lists (and the clips CubeCut exported) have one; videos picked from a folder view do not (null).
     */
    fun mediaStoreUriOf(uriString: String): Uri? {
        return try {
            val uri = Uri.parse(uriString)
            when (uri.authority) {
                "media" -> uri
                "com.android.providers.media.documents" -> {
                    val parts = DocumentsContract.getDocumentId(uri).split(":")
                    if (parts.size == 2 && parts[0] == "video") ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, parts[1].toLong()) else null
                }
                else -> null
            }
        } catch (e: Exception) {
            null
        }
    }

    /** Remembers that a session's video was moved to the trash ([trashedMs] > 0) or restored (0). */
    fun setFootageTrashed(context: Context, footageId: Long, trashedMs: Long) {
        val v = ContentValues()
        v.put("trashed_ms", trashedMs)
        db(context).update("footage", v, "id = ?", arrayOf(footageId.toString()))
    }

    /** Remembers that an exported clip was moved to the trash ([trashedMs] > 0) or restored (0). */
    fun setExportTrashed(context: Context, exportId: Long, trashedMs: Long) {
        val v = ContentValues()
        v.put("trashed_ms", trashedMs)
        db(context).update("exports", v, "id = ?", arrayOf(exportId.toString()))
    }

    /**
     * (3.2-D) Like setExportTrashed, for a file whose record a re-export may already have replaced (recordExports keeps one live
     * record per solve). A record that is gone is written back with [trashedMs], so the old file still shows in Recently deleted and
     * can be restored.
     */
    fun setExportTrashed(context: Context, e: ExportedClip, trashedMs: Long) {
        val d = db(context)
        val v = ContentValues()
        v.put("trashed_ms", trashedMs)
        if (d.update("exports", v, "id = ?", arrayOf(e.id.toString())) > 0 || trashedMs == 0L) return
        v.put("footage_id", e.footageId)
        v.put("stop_sec", e.stopSec)
        v.put("time_text", e.timeText)
        v.put("uri", e.uri)
        v.put("file_name", e.fileName)
        v.put("offset_sec", e.offsetSec)
        v.put("exported_ms", e.exportedMs)
        d.insert("exports", null, v)
    }

    /** Everything CubeCut moved to the trash: raw videos and exported clips. */
    fun loadTrash(context: Context): TrashData {
        val d = db(context)
        val videos = listFootage(context).filter { it.trashedMs > 0 }.sortedByDescending { it.trashedMs }
        val clips = ArrayList<TrashedExport>()
        d.rawQuery(
            "SELECT e.id, e.footage_id, e.stop_sec, e.time_text, e.uri, e.file_name, e.offset_sec, e.exported_ms, e.trashed_ms, f.title " +
                    "FROM exports e JOIN footage f ON f.id = e.footage_id WHERE e.trashed_ms > 0 ORDER BY e.trashed_ms DESC", null
        ).use { c ->
            while (c.moveToNext()) {
                clips.add(
                    TrashedExport(
                        ExportedClip(c.getLong(0), c.getLong(1), c.getDouble(2), c.getString(3), c.getString(4), c.getString(5), c.getDouble(6), c.getLong(7), c.getLong(8)),
                        c.getString(9)
                    )
                )
            }
        }
        return TrashData(videos, clips)
    }

    /** (3.3-C) Where a solve may be missing in this video, also the hints the user dismissed. A reason this version doesn't know is left out. */
    fun loadHints(context: Context, footageId: Long): List<MissedHint> =
        db(context).query(
            "hints", arrayOf("from_sec", "to_sec", "seek_sec", "reason", "dismissed"), "footage_id = ?", arrayOf(footageId.toString()), null, null, "from_sec"
        ).use { c ->
            val out = ArrayList<MissedHint>()
            while (c.moveToNext()) {
                val reason = HintReason.entries.firstOrNull { it.key == c.getString(3) } ?: continue
                out.add(MissedHint(c.getDouble(0), c.getDouble(1), c.getDouble(2), reason, c.getInt(4) == 1))
            }
            out
        }

    /** (3.3-C) Replaces the hints of this video. */
    fun saveHints(context: Context, footageId: Long, hints: List<MissedHint>) {
        val d = db(context)
        d.beginTransaction()
        try {
            d.delete("hints", "footage_id = ?", arrayOf(footageId.toString()))
            for (h in hints) {
                val v = ContentValues()
                v.put("footage_id", footageId)
                v.put("from_sec", h.fromSec)
                v.put("to_sec", h.toSec)
                v.put("seek_sec", h.seekSec)
                v.put("reason", h.reason.key)
                v.put("dismissed", if (h.dismissed) 1 else 0)
                d.insertOrThrow("hints", null, v)
            }
            d.setTransactionSuccessful()
        } finally {
            d.endTransaction()
        }
    }

    /** (3.3-C) The user says there is nothing at this hint, or takes that back. */
    fun setHintDismissed(context: Context, footageId: Long, hint: MissedHint, dismissed: Boolean) {
        val v = ContentValues()
        v.put("dismissed", if (dismissed) 1 else 0)
        db(context).update("hints", v, "footage_id = ? AND ABS(seek_sec - ?) < 0.0005", arrayOf(footageId.toString(), hint.seekSec.toString()))
    }

    /** Remembers that Find solves has just run on this session. */
    /**
     * (4.0-D) The clip of this cut was opened in the viewer: it isn't new any more. Found by its stop time like the other single-field
     * writes, but WITHOUT `user_edited`: looking at a clip doesn't change it, so a re-scan may still update it (and keeps seen_ms,
     * `withUserFieldsOf`). Only a cut not seen yet is changed.
     */
    fun markCutSeen(context: Context, footageId: Long, stopSec: Double) = markSeen(db(context), footageId, stopSec, 0.0005)

    /** (4.0-D) *Mark all as seen*: no clip is new any more. */
    fun markAllSeen(context: Context) {
        val v = ContentValues()
        v.put("seen_ms", System.currentTimeMillis())
        db(context).update("cuts", v, "seen_ms = 0", null)
    }

    private fun markSeen(d: SQLiteDatabase, footageId: Long, stopSec: Double, within: Double) {
        val v = ContentValues()
        v.put("seen_ms", System.currentTimeMillis())
        d.update("cuts", v, "footage_id = ? AND ABS(stop_sec - ?) < $within AND seen_ms = 0", arrayOf(footageId.toString(), stopSec.toString()))
    }

    /** (4.0-C) Writes how the video's background scan stands ([Footage.scanState]). */
    fun setScanState(context: Context, footageId: Long, state: String) {
        val v = ContentValues()
        v.put("scan_state", state)
        db(context).update("footage", v, "id = ?", arrayOf(footageId.toString()))
    }

    fun markScanned(context: Context, footageId: Long) {
        val v = ContentValues()
        v.put("last_scan_ms", System.currentTimeMillis())
        db(context).update("footage", v, "id = ?", arrayOf(footageId.toString()))
    }

    /** Forgets a session and its cuts. The video file itself is never touched. */
    fun delete(context: Context, footage: Footage) {
        val d = db(context)
        d.beginTransaction()
        try {
            val id = arrayOf(footage.id.toString())
            d.delete("exports", "footage_id = ?", id)
            d.delete("cuts", "footage_id = ?", id)
            d.delete("footage", "id = ?", id)
            d.setTransactionSuccessful()
        } finally {
            d.endTransaction()
        }
        releaseAccess(context, footage.uri)
    }
}

// ---------------------------------------------------------------------------------------
// What the Gallery works with
// ---------------------------------------------------------------------------------------

/** One clip that was exported to a file (Movies/CubeCut): which solve it was, where the file is, and where in it the final time first shows. */
class ExportedClip(
    val id: Long, val footageId: Long, val stopSec: Double, val timeText: String,
    val uri: String, val fileName: String, val offsetSec: Double, val exportedMs: Long,
    val trashedMs: Long = 0L          // when it was moved to the phone's trash from CubeCut (0 = not in the trash)
)

/**
 * One clip as the Gallery shows it, with the session it comes from. [index] is the cut's position in its session (0-based, the same
 * numbering as "Solve n of N" in the editor; -1 = the cut was removed or moved since the export). [exported] is the file it was exported
 * to, if any. [exportOnly] = the session's video is gone and only this exported file is left. [warning] = a timing problem found by
 * checkCuts ("" = none); [noClip] = the solve is too close to the one before it, so no clip can be made of it.
 * [solveDeleted] = an exported file whose solve was deleted in the editor while the video is still here (it plays from the file).
 * A cut has no number of its own in the database (the cuts of a session are saved as one list), so a picture is identified by its
 * session and the moment the clip stops: [key].
 */
class GalleryClip(
    val footage: Footage, val index: Int, val total: Int, val cut: CutItem, val exported: ExportedClip?, val exportOnly: Boolean,
    val warning: String = "", val noClip: Boolean = false, val solveDeleted: Boolean = false
) {
    val key: String get() = cutKey(footage.id, cut.stopSec)
    val listKey: String get() = if (exportOnly && exported != null) "x${exported.id}" else "${footage.id}:$index"
    /** (3.2-C) The result in seconds with its penalty: +2s added, null for a DNF or an unknown time (sorts last, never "best"). */
    val seconds: Double? get() = penalisedSeconds(cut.timeText, cut.plus2Count, cut.dnf)
    /** (3.2-C) The time as cards show it, with its penalty: "11.263", "13.263 (+2)", "DNF(11.263)" ("" = unknown, no penalty). */
    val shownTime: String get() = shownTime(cut.timeText, cut.plus2Count, cut.dnf)
    private val noteNeedsCheck: Boolean get() = cut.noteNeedsCheck()
    val needsCheck: Boolean get() = noteNeedsCheck || warning.isNotEmpty()
    /** Everything to check about this clip, in one line ("" = nothing). */
    val checkText: String get() = listOf(if (noteNeedsCheck) cut.note else "", warning).filter { it.isNotEmpty() }.joinToString("; ")
    /** (3.2-F) A single solve has no number: "Sunday · 11.263s". */
    val title: String get() = clipTitle(footage.title, if (footage.isSingle) 0 else index + 1, cut.timeText, cut.plus2Count, cut.dnf)
    /** "Solve 3 of 20", "One solve" (3.2-F), or "Solve" when its place is unknown. */
    val placeText: String get() = when {
        footage.isSingle -> "One solve"
        index >= 0 -> "Solve ${index + 1} of $total"
        else -> "Solve"
    }
    val sharedList: List<String> get() = cut.sharedOn     // (3.2-E) where it was shared, set with the viewer's chips
    /**
     * The event this clip counts as: its own tag, else its video's ("" = not tagged; NO_TAG on the clip also gives ""). "3x3 OH",
     * "Megaminx": what the cards show and what goes into an exported file's name.
     */
    val puzzle: String get() = resolveTag(cut.puzzle, footage.puzzle)
    val tagText: String get() = puzzle

    /** (4.0-F) The cube model this clip counts as: its own, else its video's ("" = not tagged). Not in file names. */
    val cube: String get() = resolveTag(cut.cube, footage.cube)
    /** (4.0-F) Where it was filmed: always its video's. */
    val place: String get() = footage.place
}

/**
 * A cut's name for its pictures: its session and the moment it stops, e.g. "12_83417". The Gallery's grid picture of a clip is
 * "c_" + this; the editor's delete window uses the same picture.
 */
fun cutKey(footageId: Long, stopSec: Double): String = "${footageId}_${Math.round(stopSec * 1000.0)}"

/**
 * "Sunday practice \u00B7 Solve 03 \u00B7 11.263s" ([number] 0 or less = the solve's place in the session is unknown).
 * (3.2-C) With a penalty: "... \u00B7 13.263s (+2)", "... \u00B7 DNF(11.263s)" (see titleTime).
 */
fun clipTitle(footageTitle: String, number: Int, timeText: String, plus2Count: Int = 0, dnf: Boolean = false): String {
    val time = titleTime(timeText, plus2Count, dnf)
    return if (number > 0) "$footageTitle \u00B7 Solve ${"%02d".format(number)} \u00B7 $time" else "$footageTitle \u00B7 $time"
}

class GalleryData(
    val footage: List<Footage>, val clips: List<GalleryClip>, val openable: Map<Long, Boolean>,
    val hints: Map<Long, List<MissedHint>> = emptyMap()     // (4.0-G) each video's hints still to show (hintsToShow), for the cards
) {
    fun clipsOf(footageId: Long): List<GalleryClip> = clips.filter { it.footage.id == footageId }
}

// ---------------------------------------------------------------------------------------
// Shared on (3.2-E): the platforms a clip was posted to, stored in cuts.shared_on and set with the viewer's chips. Until 3.2-E the
// buttons wrote the platform's name into the note; the version 7 upgrade copied those names once (the note text was left as it is).
// ---------------------------------------------------------------------------------------

val SOCIAL_PLATFORMS = listOf("TikTok", "Instagram", "YouTube", "Facebook", "X", "Reddit")

private fun platformRegex(p: String): Regex =
    Regex("(?<![A-Za-z0-9])" + Regex.escape(p) + "(?![A-Za-z0-9])", if (p == "X") emptySet() else setOf(RegexOption.IGNORE_CASE))

fun noteMentions(note: String, platform: String): Boolean = platformRegex(platform).containsMatchIn(note)

/** The platforms a note mentions, in the order of [SOCIAL_PLATFORMS] (how notes said it before 3.2-E). */
fun platformsIn(note: String): List<String> = SOCIAL_PLATFORMS.filter { noteMentions(note, it) }

/** How `cuts.shared_on` stores a list of platforms: "TikTok,YouTube" ("" = not shared). */
fun encodeSharedOn(platforms: List<String>): String = platforms.map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString(",")

/** The reverse of [encodeSharedOn]. */
fun decodeSharedOn(stored: String): List<String> = stored.split(',').map { it.trim() }.filter { it.isNotEmpty() }

/**
 * The platforms the version 7 upgrade copies from a note into *Shared on*. The list is frozen as it was then, so the upgrade step
 * never changes when [SOCIAL_PLATFORMS] does later (invariant 9).
 */
internal fun sharedOnFromNoteV7(note: String): List<String> =
    listOf("TikTok", "Instagram", "YouTube", "Facebook", "X", "Reddit").filter { noteMentions(note, it) }

/** [shared] with [platform] added, or taken out if it is there, in the order of [SOCIAL_PLATFORMS] (unknown names kept at the end). */
fun toggleShared(shared: List<String>, platform: String): List<String> {
    val set = if (platform in shared) shared - platform else shared + platform
    return SOCIAL_PLATFORMS.filter { it in set } + set.filter { it !in SOCIAL_PLATFORMS }.distinct()
}

/**
 * (4.1) [shared] after the tag window of several ticked clips: the platforms [changes] sets to true are added, those set to false taken
 * out, every other one stays as this clip had it (a mixed platform left alone stays mixed). Ordered like [toggleShared].
 */
fun applySharedChoice(shared: List<String>, changes: Map<String, Boolean>): List<String> {
    val set = shared.filter { changes[it] != false } + changes.filterValues { it }.keys
    return SOCIAL_PLATFORMS.filter { it in set } + set.filter { it !in SOCIAL_PLATFORMS }.distinct()
}

/** (4.1) Whether every one of [lists] has [platform] (true), none has it (false) or only some do (null: mixed). */
fun sharedOnAll(lists: List<List<String>>, platform: String): Boolean? {
    val n = lists.count { platform in it }
    return if (n == 0) false else if (n == lists.size) true else null
}

/** True if a clip shared on [shared] passes the *Shared on* filter [filter] (null = any, "" = not shared yet, else that platform). */
fun sharedMatches(shared: List<String>, filter: String?): Boolean = when (filter) {
    null -> true
    "" -> shared.isEmpty()
    else -> filter in shared
}

/** (3.2-G) Two lengths of the same file read on different phones may differ a little; more than this is another video. */
private const val SAME_LENGTH_MS = 1000L

/**
 * (3.2-G) The video among [candidates] that a file with this [name], [size] and [durationMs] is: the same name and size (moved to
 * another phone), else the same size under another name (renamed). The length must agree within SAME_LENGTH_MS either way. Null =
 * none. These are the identity rules of ADR-0005 (steps 2 and 3), for files whose old link is gone.
 */
fun matchVideo(name: String, size: Long, durationMs: Long, candidates: List<Footage>): Footage? {
    fun lengthFits(f: Footage) = Math.abs(f.durationMs - durationMs) <= SAME_LENGTH_MS
    if (name.isNotEmpty()) candidates.firstOrNull { it.displayName == name && it.sizeBytes == size && lengthFits(it) }?.let { return it }
    if (size > 0) candidates.firstOrNull { it.sizeBytes == size && lengthFits(it) }?.let { return it }
    return null
}

/** (3.2-G) The export record among [candidates] whose file is called [name] (exactly, as Android named it), or null. */
fun matchExport(name: String, candidates: List<ExportedClip>): ExportedClip? =
    if (name.isEmpty()) null else candidates.firstOrNull { it.fileName == name }

/** An exported clip in the trash, with the title of the session it came from. */
class TrashedExport(val clip: ExportedClip, val footageTitle: String)

/** What CubeCut moved to the phone's trash and can restore. */
class TrashData(val videos: List<Footage>, val clips: List<TrashedExport>)