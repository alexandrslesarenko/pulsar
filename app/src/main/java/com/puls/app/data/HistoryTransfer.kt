package com.puls.app.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.puls.app.service.Prefs
import com.puls.app.service.Profile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.io.Writer
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

data class ImportResult(
    val added: Int,
    val existing: Int,
    val skipped: Int,
    val lastTs: Long,
    val marks: Int = 0,
    val motion: Int = 0,
)

/**
 * Moving the whole history between phones: CSV "epoch_ms,bpm" in gzip, then the mode log and
 * motion, each after a "#profile_log" / "#motion" line with its own header. Without the mode log
 * every moved minute counts as rest, and Calorie gets no walks from ActivityProvider.
 * Version 1.2 and older read only the heart rate section and skip the rest as invalid lines
 * (a motion row has durMs in the bpm column, always above 300).
 * Import accepts both gzip and plain CSV, including a per-period export
 * (it has an extra time column - skipped by the header).
 */
object HistoryTransfer {
    private const val CHUNK = 5_000
    private const val MIN_TS = 946_684_800_000L // 2000-01-01
    private const val DAY_MS = 86_400_000L
    const val SECTION_MARKS = "profile_log"
    const val SECTION_MOTION = "motion"

    suspend fun export(context: Context, uri: Uri): Int = withContext(Dispatchers.IO) {
        val out = context.contentResolver.openOutputStream(uri) ?: error("cannot open $uri")
        GZIPOutputStream(out).bufferedWriter().use { write(context, it) }
    }

    /** The whole history as text: also the body of a move to a new phone. Returns the heart rate rows. */
    suspend fun write(context: Context, w: Writer): Int = withContext(Dispatchers.IO) {
        val dao = HrDb.get(context).dao()
        var total = 0
        w.write("epoch_ms,bpm\n")
        var after = Long.MIN_VALUE
        while (true) {
            val rows = dao.range(after, Long.MAX_VALUE, CHUNK)
            if (rows.isEmpty()) break
            for (r in rows) w.write("${r.ts},${r.bpm}\n")
            total += rows.size
            after = rows.last().ts
        }
        w.write("#$SECTION_MARKS\nepoch_ms,profile,lo,hi,alarm\n")
        for (m in dao.allMarks()) w.write("${m.ts},${m.profile},${m.lo},${m.hi},${if (m.alarm) 1 else 0}\n")
        w.write("#$SECTION_MOTION\nepoch_ms,dur_ms,steps,gps_mps\n")
        after = Long.MIN_VALUE
        while (true) {
            val rows = dao.motionRange(after, CHUNK)
            if (rows.isEmpty()) break
            for (r in rows) w.write("${r.ts},${r.durMs},${r.steps},${r.gpsMps ?: ""}\n")
            after = rows.last().ts
        }
        w.flush()
        total
    }

    /**
     * Mode log records to take from another phone. A record is in effect until the next one, so
     * an imported record after the first local one would relabel this phone's own minutes:
     * only the time before this phone's log started is taken.
     */
    fun marksToImport(marks: List<ProfileMark>, firstLocalTs: Long?): List<ProfileMark> =
        if (firstLocalTs == null) marks else marks.filter { it.ts < firstLocalTs }

    suspend fun import(context: Context, uri: Uri, toHealth: Boolean): ImportResult = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri) ?: error("cannot open $uri")
        openText(input).use { read(context, it, toHealth = toHealth) }
    }

    /**
     * Adds the history from text in the export format. replace - this phone's history is
     * deleted first, all in one transaction, so a failure leaves it as it was.
     */
    suspend fun read(context: Context, reader: BufferedReader, replace: Boolean = false, toHealth: Boolean): ImportResult =
        withContext(Dispatchers.IO) {
            val db = HrDb.get(context)
            if (replace) db.withTransaction { readInto(context, db, reader, true, toHealth) }
            else readInto(context, db, reader, false, toHealth)
        }

    /**
     * The Health Connect mark after an import of [first]..[last]. Sending moves the mark back
     * before the imported rows, and the sync sends them (re-sending a minute only overwrites
     * it: the record id is the minute). Not sending moves it past them, as they are not ours.
     */
    fun healthMark(mark: Long, first: Long, last: Long, send: Boolean): Long = when {
        last <= 0 -> mark
        send -> minOf(mark, first - 1)
        else -> maxOf(mark, last)
    }

    private suspend fun readInto(
        context: Context, db: HrDb, reader: BufferedReader, replace: Boolean, toHealth: Boolean,
    ): ImportResult {
        if (replace) {
            db.dao().clearHr()
            db.dao().clearMarks()
            db.dao().clearMotion()
        } else if (db.dao().anyHrTs() == null) {
            // A fresh install logs its mode at the first start; without heart rate that record
            // colors nothing, but it would cut off the other phone's log from that moment.
            db.dao().clearMarks()
        }
        var added = 0
        var existing = 0
        var skipped = 0
        var lastTs = 0L
        var firstTs = Long.MAX_VALUE
        var motionAdded = 0
        val batch = ArrayList<HrSample>(CHUNK)
        val motion = ArrayList<MotionSample>(CHUNK)
        val marks = ArrayList<ProfileMark>()
        suspend fun flush() {
            if (batch.isEmpty()) return
            val ids = db.withTransaction { db.dao().insertNew(batch) }
            val new = ids.count { it != -1L }
            added += new
            existing += batch.size - new
            batch.clear()
        }
        suspend fun flushMotion() {
            if (motion.isEmpty()) return
            motionAdded += db.withTransaction { db.dao().insertNewMotion(motion) }.count { it != -1L }
            motion.clear()
        }
        // Read before inserting anything: the file's own records must not move the boundary.
        val firstLocal = db.dao().firstMarkTs()
        parse(
            reader, System.currentTimeMillis() + DAY_MS,
            onRow = { sample ->
                if (sample == null) {
                    skipped++
                } else {
                    batch += sample
                    if (sample.ts > lastTs) lastTs = sample.ts
                    if (sample.ts < firstTs) firstTs = sample.ts
                }
                if (batch.size >= CHUNK) flush()
            },
            onMark = { if (it == null) skipped++ else marks += it },
            onMotion = {
                if (it == null) skipped++ else motion += it
                if (motion.size >= CHUNK) flushMotion()
            },
        )
        flush()
        flushMotion()
        val take = marksToImport(marks, firstLocal)
        val marksAdded = if (take.isEmpty()) 0 else db.dao().insertNewMarks(take).count { it != -1L }
        val prefs = Prefs(context)
        prefs.hcSyncedUntil = healthMark(prefs.hcSyncedUntil, firstTs, lastTs, toHealth)
        // The mode in effect here goes on from now, not the last one of the imported log
        // (and a fresh install gets back the record cleared above).
        runCatching { ProfileLog.record(context) }
        return ImportResult(added, existing, skipped, lastTs, marksAdded, motionAdded)
    }

    /** gzip is detected by the 1f 8b signature, not by the file name: the name can get lost in transfer. */
    fun openText(input: InputStream): BufferedReader {
        val buffered = BufferedInputStream(input)
        buffered.mark(2)
        val gz = buffered.read() == 0x1f && buffered.read() == 0x8b
        buffered.reset()
        val stream = if (gz) GZIPInputStream(buffered) else buffered
        return BufferedReader(InputStreamReader(stream, Charsets.UTF_8))
    }

    private fun header(line: String): List<String> =
        line.trim().removePrefix("\uFEFF").split(',').map { it.trim() }

    /**
     * Parses a CSV with a header that has the epoch_ms and bpm columns (in any order).
     * Calls onRow for each heart rate row: the sample, or null if the row is invalid;
     * onMark and onMotion - the same for the "#profile_log" and "#motion" sections.
     * Rows of an unknown section are ignored: a newer version may add one.
     */
    suspend fun parse(
        reader: BufferedReader,
        maxTs: Long,
        onRow: suspend (HrSample?) -> Unit,
        onMark: suspend (ProfileMark?) -> Unit = {},
        onMotion: suspend (MotionSample?) -> Unit = {},
    ) {
        val hr = header(reader.readLine() ?: return)
        val tsCol = hr.indexOf("epoch_ms")
        val bpmCol = hr.indexOf("bpm")
        require(tsCol >= 0 && bpmCol >= 0) { "CSV header must contain epoch_ms and bpm" }
        var section = ""
        var cols: List<String> = hr
        var needHeader = false
        fun col(row: List<String>, name: String): String? = cols.indexOf(name).takeIf { it >= 0 }?.let { row.getOrNull(it)?.trim() }
        fun goodTs(ts: Long?) = ts != null && ts in MIN_TS..maxTs
        while (true) {
            val line = reader.readLine() ?: break
            if (line.isBlank()) continue
            if (line.startsWith("#")) {
                section = line.substring(1).trim()
                needHeader = true
                continue
            }
            if (needHeader) {
                cols = header(line)
                needHeader = false
                continue
            }
            val row = line.split(',')
            when (section) {
                "" -> {
                    val ts = row.getOrNull(tsCol)?.trim()?.toLongOrNull()
                    val bpm = row.getOrNull(bpmCol)?.trim()?.toIntOrNull()
                    val ok = goodTs(ts) && bpm != null && bpm in 1..300
                    onRow(if (ok) HrSample(ts!!, bpm!!) else null)
                }
                SECTION_MARKS -> {
                    val ts = col(row, "epoch_ms")?.toLongOrNull()
                    val profile = col(row, "profile")?.takeIf { Profile.byKey(it) != null }
                    val lo = col(row, "lo")?.toIntOrNull()
                    val hi = col(row, "hi")?.toIntOrNull()
                    val alarm = when (col(row, "alarm")) { "1" -> true; "0" -> false; else -> null }
                    val ok = goodTs(ts) && profile != null && lo != null && hi != null && alarm != null
                    onMark(if (ok) ProfileMark(ts!!, profile!!, lo!!, hi!!, alarm!!) else null)
                }
                SECTION_MOTION -> {
                    val ts = col(row, "epoch_ms")?.toLongOrNull()
                    val dur = col(row, "dur_ms")?.toLongOrNull()
                    val steps = col(row, "steps")?.toIntOrNull()
                    val gpsText = col(row, "gps_mps")
                    val gps = gpsText?.toFloatOrNull()
                    val ok = goodTs(ts) && dur != null && dur > 0 && steps != null && steps >= 0 &&
                        (gpsText.isNullOrEmpty() || gps != null)
                    onMotion(if (ok) MotionSample(ts!!, dur!!, steps!!, gps) else null)
                }
            }
        }
    }
}
