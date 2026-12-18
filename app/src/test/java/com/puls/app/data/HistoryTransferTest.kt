package com.puls.app.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.BufferedReader
import java.io.StringReader

class HistoryTransferTest {
    private val now = 1_790_000_000_000L

    private fun run(csv: String): Pair<List<HrSample>, Int> = runBlocking {
        val ok = ArrayList<HrSample>()
        var bad = 0
        HistoryTransfer.parse(BufferedReader(StringReader(csv)), now, onRow = { if (it == null) bad++ else ok += it })
        ok to bad
    }

    @Test
    fun compactFormat() {
        val (ok, bad) = run("epoch_ms,bpm\n1789000000000,72\n1789000001000,73\n")
        assertEquals(listOf(HrSample(1789000000000, 72), HrSample(1789000001000, 73)), ok)
        assertEquals(0, bad)
    }

    @Test
    fun periodExportWithTimeColumn() {
        val (ok, _) = run("time,epoch_ms,bpm\n2026-09-22T15:51:04+05:00,1789000000000,88\n")
        assertEquals(listOf(HrSample(1789000000000, 88)), ok)
    }

    @Test
    fun badRowsAreSkipped() {
        val csv = "epoch_ms,bpm\n" +
            "1789000000000,0\n" + // heart rate 0
            "1789000000000,400\n" + // heart rate out of range
            "123,70\n" + // date before 2000
            "${now + 100_000_000},70\n" + // date in the future
            "abc,70\n" + // not a number
            "1789000000000\n" + // missing column
            "\n" + // empty line - not counted
            "1789000002000,90\n"
        val (ok, bad) = run(csv)
        assertEquals(listOf(HrSample(1789000002000, 90)), ok)
        assertEquals(6, bad)
    }

    @Test
    fun bomAndSpaces() {
        val (ok, _) = run("\uFEFFbpm, epoch_ms\n 75 , 1789000000000 \n")
        assertEquals(listOf(HrSample(1789000000000, 75)), ok)
    }

    @Test(expected = IllegalArgumentException::class)
    fun wrongHeader() {
        run("a,b\n1,2\n")
    }
    private class All {
        val hr = ArrayList<HrSample>()
        val marks = ArrayList<ProfileMark>()
        val motion = ArrayList<MotionSample>()
        var bad = 0
    }

    private fun runAll(csv: String): All = runBlocking {
        val a = All()
        HistoryTransfer.parse(
            BufferedReader(StringReader(csv)), now,
            onRow = { if (it == null) a.bad++ else a.hr += it },
            onMark = { if (it == null) a.bad++ else a.marks += it },
            onMotion = { if (it == null) a.bad++ else a.motion += it },
        )
        a
    }

    @Test
    fun sectionsAfterHeartRate() {
        val csv = "epoch_ms,bpm\n1789000000000,72\n" +
            "#profile_log\nepoch_ms,profile,lo,hi,alarm\n" +
            "1788990000000,walk,90,120,1\n1789000500000,rest,50,100,0\n" +
            "#motion\nepoch_ms,dur_ms,steps,gps_mps\n" +
            "1789000000000,60000,110,1.25\n1789000060000,60000,0,\n"
        val a = runAll(csv)
        assertEquals(listOf(HrSample(1789000000000, 72)), a.hr)
        assertEquals(
            listOf(ProfileMark(1788990000000, "walk", 90, 120, true), ProfileMark(1789000500000, "rest", 50, 100, false)),
            a.marks,
        )
        assertEquals(
            listOf(MotionSample(1789000000000, 60000, 110, 1.25f), MotionSample(1789000060000, 60000, 0, null)),
            a.motion,
        )
        assertEquals(0, a.bad)
    }

    @Test
    fun badSectionRowsAndUnknownSection() {
        val csv = "epoch_ms,bpm\n" +
            "#profile_log\nepoch_ms,profile,lo,hi,alarm\n" +
            "1789000000000,run,90,120,1\n" + // unknown mode
            "1789000000000,walk,90,120,yes\n" + // alarm not 0/1
            "#motion\nepoch_ms,dur_ms,steps,gps_mps\n" +
            "1789000000000,0,10,\n" + // zero duration
            "1789000000000,60000,10,fast\n" + // speed not a number
            "#future\na,b\n1,2\n" // a section of a newer version - ignored
        val a = runAll(csv)
        assertEquals(0, a.marks.size + a.motion.size + a.hr.size)
        assertEquals(4, a.bad)
    }

    @Test
    fun oldFileStillReadsWithoutSectionCallbacks() {
        // The lambda-only call, as for a 1.2 file: sections are simply absent.
        val (ok, bad) = run("epoch_ms,bpm\n1789000000000,72\n")
        assertEquals(1, ok.size)
        assertEquals(0, bad)
    }

    @Test
    fun marksOnlyBeforeLocalLog() {
        val m = listOf(
            ProfileMark(100, "walk", 90, 120, true),
            ProfileMark(200, "rest", 50, 100, true),
            ProfileMark(300, "walk", 90, 120, true),
        )
        assertEquals(m, HistoryTransfer.marksToImport(m, null))
        assertEquals(m.take(2), HistoryTransfer.marksToImport(m, 300))
        assertEquals(emptyList<ProfileMark>(), HistoryTransfer.marksToImport(m, 50))
    }

    @Test
    fun healthMarkSendsOrSkipsTheImport() {
        // Sent: the mark goes back before the first imported row (the sync takes ts > mark).
        assertEquals(99L, HistoryTransfer.healthMark(500, 100, 300, send = true))
        // Imported rows all after the mark: they go anyway, the mark stays.
        assertEquals(50L, HistoryTransfer.healthMark(50, 100, 300, send = true))
        // Not sent: the mark goes past them.
        assertEquals(300L, HistoryTransfer.healthMark(50, 100, 300, send = false))
        assertEquals(500L, HistoryTransfer.healthMark(500, 100, 300, send = false))
        // No heart rate rows: nothing changes.
        assertEquals(500L, HistoryTransfer.healthMark(500, Long.MAX_VALUE, 0, send = true))
    }
}
