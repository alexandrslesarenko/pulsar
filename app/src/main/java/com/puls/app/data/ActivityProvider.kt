package com.puls.app.data

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri

/**
 * Walks and workouts for the Calorie app: per-minute average heart rate in the "walk"
 * and "training" modes. Access only for apps signed with the same key
 * (permission com.puls.app.permission.READ_ACTIVITY, protectionLevel signature).
 * Read-only. Calorie computes the energy expenditure itself: it has the weight, sex and age.
 *
 * content://com.puls.app.activity/minutes?from=<ms>&to=<ms>
 */
class ActivityProvider : ContentProvider() {
    /**
     * Calorie asks for 120 days (PulsarSource.HISTORY_DAYS) for its diary and charts; two weeks
     * here left older days without walks. Cheap: hr is read only inside walk and workout intervals.
     */
    private val maxSpanMs = 130 * 24 * 3_600_000L

    override fun onCreate() = true

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? {
        if (uri.pathSegments != listOf(ActivityShare.PATH_MINUTES)) return null
        val to = uri.getQueryParameter(ActivityShare.PARAM_TO)?.toLongOrNull() ?: System.currentTimeMillis()
        val from = (uri.getQueryParameter(ActivityShare.PARAM_FROM)?.toLongOrNull() ?: 0L).coerceAtLeast(to - maxSpanMs)
        val cursor = MatrixCursor(ActivityShare.COLUMNS)
        if (from >= to) return cursor
        // The query comes on a binder thread, not the main one: Room can be called synchronously.
        val dao = HrDb.get(context!!).dao()
        // First the intervals from the mode log (there are few), and only inside them - heart rate per minute.
        for (iv in ActivityShare.intervals(dao.marksNow(from, to), from, to)) {
            for (m in dao.minutesNow(iv.from, iv.to)) cursor.addRow(arrayOf<Any>(m.minute, iv.mode, m.bpm, m.samples))
        }
        return cursor
    }

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = throw UnsupportedOperationException("read only")
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = throw UnsupportedOperationException("read only")
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("read only")
}
