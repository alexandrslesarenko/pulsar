package com.puls.app.data

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import com.puls.app.BuildConfig
import com.puls.app.ble.ConnState
import com.puls.app.service.HrService
import com.puls.app.service.LiveHr
import com.puls.app.service.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream

/** What a move changed here, for the closing message. */
data class MoveResult(val history: ImportResult?, val parts: Set<MovePart>, val language: String?)

/** Packing everything of this phone for another one and taking it in on the other. */
object MoveStore {
    /**
     * The header line and the whole history, in gzip; sealed by the server with the key of the
     * QR code. The history is gzipped as it is read from the database, never held as text.
     */
    suspend fun pack(ctx: Context): ByteArray = withContext(Dispatchers.IO) {
        val dao = HrDb.get(ctx).dao()
        val span = dao.hrSpan()
        val header = MoveHeader(
            version = BuildConfig.VERSION_NAME,
            created = System.currentTimeMillis(),
            prefs = Prefs(ctx).all().mapNotNull { (k, v) -> v?.takeIf { Move.partOf(k) != null }?.let { k to it } }.toMap(),
            language = language(ctx),
            hr = span.n,
            hrFirst = span.firstTs,
            hrLast = span.lastTs,
            marks = dao.markCount(),
            motion = dao.motionCount(),
        )
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).bufferedWriter(Charsets.UTF_8).use { w ->
            w.write(Move.toJson(header))
            w.write("\n")
            HistoryTransfer.write(ctx, w)
        }
        out.toByteArray()
    }

    /**
     * Takes the chosen parts. replace - the history here gives way to the sender's; otherwise
     * only what is not here yet is added (as the file import). toHealth - the history is sent to
     * Health Connect here. Settings of a chosen part always
     * become the sender's. The language is returned, not set: setting it recreates the
     * activity, which the caller does when the result has been shown.
     */
    suspend fun apply(ctx: Context, gz: ByteArray, h: MoveHeader, parts: Set<MovePart>, replace: Boolean, toHealth: Boolean): MoveResult =
        withContext(Dispatchers.IO) {
            val prefs = Prefs(ctx)
            val sensorWas = prefs.deviceAddress
            // Settings first: the history import ends by logging the mode in effect here, and
            // that has to be the moved one.
            prefs.apply(Move.prefsPlan(prefs.all().keys, h.prefs, parts))
            val history = if (MovePart.HISTORY in parts) {
                Move.body(gz).use { r ->
                    Move.readHeader(r)
                    HistoryTransfer.read(ctx, r, replace, toHealth)
                }
            } else {
                runCatching { ProfileLog.record(ctx) }
                null
            }
            if (LiveHr.state.value.conn != ConnState.IDLE) {
                // Another sensor: the running service holds the old one. Stopped, it is started
                // again by the screen when the new sensor is near.
                if (prefs.deviceAddress != sensorWas) HrService.stop(ctx) else HrService.refresh(ctx)
            }
            MoveResult(history, parts, h.language.takeIf { MovePart.SETTINGS in parts })
        }

    /** The app language as LocaleManager stores it; empty - the system one (always so before Android 13). */
    fun language(ctx: Context): String =
        if (Build.VERSION.SDK_INT < 33) "" else ctx.getSystemService(LocaleManager::class.java).applicationLocales.toLanguageTags()

    /** true - the language changed, and the system recreates the activity by itself. */
    fun setLanguage(ctx: Context, tags: String): Boolean {
        if (Build.VERSION.SDK_INT < 33 || language(ctx) == tags) return false
        ctx.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(tags)
        return true
    }
}
