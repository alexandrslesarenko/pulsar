package com.puls.app.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream

class MoveTest {
    private fun header() = MoveHeader(
        version = "1.4",
        created = 1_790_000_000_000,
        prefs = mapOf(
            "rest_low" to 55, "walk_vibrate" to true, "theme" to "dark", "device_address" to "AA:BB:CC:DD:EE:FF",
            "device_name" to "COROS HRM", "hc_enabled" to true, "tags" to setOf("a", "b"), "f" to 1.5f, "l" to 7000L,
        ),
        language = "ru",
        hr = 3,
        hrFirst = 1_789_000_000_000,
        hrLast = 1_789_000_002_000,
        marks = 1,
        motion = 1,
    )

    private fun gzip(text: String): ByteArray =
        ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(text.toByteArray()) } }.toByteArray()

    @Test
    fun linkRoundTrip() {
        val l = Move.newLink("192.168.1.23", 41234)
        val back = Move.parseLink(l.url)
        assertNotNull(back)
        assertEquals("192.168.1.23", back!!.host)
        assertEquals(41234, back.port)
        assertEquals(l.token, back.token)
        assertTrue(l.key.contentEquals(back.key))
        // The key is only after '#': browsers do not send it.
        assertFalse(l.base.contains(l.url.substringAfter('#')))
    }

    @Test
    fun foreignLinksRejected() {
        val l = Move.newLink("192.168.1.23", 41234)
        val key = l.url.substringAfter('#')
        assertNull(Move.parseLink("https://192.168.1.23:41234/${l.token}#$key"))
        assertNull(Move.parseLink("http://8.8.8.8:41234/${l.token}#$key"))
        assertNull(Move.parseLink("http://example.com:41234/${l.token}#$key"))
        assertNull(Move.parseLink("http://192.168.1.23/${l.token}#$key"))
        assertNull(Move.parseLink("http://192.168.1.23:41234/${l.token}"))
        assertNull(Move.parseLink("http://192.168.1.23:41234/xyz#$key"))
        assertNull(Move.parseLink("http://192.168.1.23:41234/${l.token}#AAAA"))
        assertNull(Move.parseLink("not a link"))
    }

    @Test
    fun privateAddresses() {
        listOf("10.0.0.1", "172.16.0.1", "172.31.255.254", "192.168.43.1").forEach { assertTrue(it, Move.isPrivateIpv4(it)) }
        listOf("172.32.0.1", "100.64.0.1", "8.8.8.8", "192.168.1", "192.168.01.1", "192.168.1.256", "localhost").forEach {
            assertFalse(it, Move.isPrivateIpv4(it))
        }
    }

    @Test
    fun subnets() {
        assertTrue(Move.inSubnet("192.168.43.1", "192.168.43.77", 24))
        assertFalse(Move.inSubnet("192.168.44.1", "192.168.43.77", 24))
        assertTrue(Move.inSubnet("10.1.2.3", "10.200.0.1", 8))
        assertFalse(Move.inSubnet("10.0.2.16", "10.0.2.15", 32))
        assertFalse(Move.inSubnet("bad", "10.0.2.15", 24))
    }

    @Test
    fun sealOpen() {
        val key = Move.newLink("10.0.0.1", 1).key
        val gz = gzip("привет ".repeat(1000))
        assertTrue(Move.open(Move.seal(gz, key), key).contentEquals(gz))
    }

    @Test
    fun wrongKeyOrDamage() {
        val key = Move.newLink("10.0.0.1", 1).key
        val sealed = Move.seal(gzip("data"), key)
        fun expectBadKey(b: ByteArray, k: ByteArray) {
            try {
                Move.open(b, k)
                fail()
            } catch (e: MoveException) {
                assertEquals(MoveError.BAD_KEY, e.error)
            }
        }
        expectBadKey(sealed, Move.newLink("10.0.0.1", 1).key)
        expectBadKey(sealed.copyOf().also { it[it.size - 3] = (it[it.size - 3] + 1).toByte() }, key)
        try {
            Move.open(byteArrayOf(1, 2, 3), key)
            fail()
        } catch (e: MoveException) {
            assertEquals(MoveError.NOT_OURS, e.error)
        }
    }

    /** The whole way: header line and history in gzip, sealed, opened, read back as the import reads it. */
    @Test
    fun headerThenHistory() = runBlocking {
        val csv = "epoch_ms,bpm\n1789000000000,72\n1789000001000,73\n1789000002000,74\n" +
            "#profile_log\nepoch_ms,profile,lo,hi,alarm\n1789000000000,walk,100,125,1\n" +
            "#motion\nepoch_ms,dur_ms,steps,gps_mps\n1789000000000,30000,50,\n"
        val key = Move.newLink("10.0.0.1", 1).key
        val sealed = Move.seal(gzip(Move.toJson(header()) + "\n" + csv), key)
        val reader = Move.body(Move.open(sealed, key))
        val h = Move.readHeader(reader)
        assertEquals("1.4", h.version)
        assertEquals("ru", h.language)
        assertEquals(3, h.hr)
        assertEquals(1_789_000_000_000, h.hrFirst)
        assertEquals(1_789_000_002_000, h.hrLast)
        // Types survive: SharedPreferences throw on getInt of a Long.
        assertEquals(55, h.prefs["rest_low"])
        assertEquals(7000L, h.prefs["l"])
        assertEquals(1.5f, h.prefs["f"])
        assertEquals(true, h.prefs["walk_vibrate"])
        assertEquals(setOf("a", "b"), h.prefs["tags"])
        val hr = ArrayList<HrSample>()
        val marks = ArrayList<ProfileMark>()
        val motion = ArrayList<MotionSample>()
        HistoryTransfer.parse(
            reader, 1_800_000_000_000,
            onRow = { hr += it!! }, onMark = { marks += it!! }, onMotion = { motion += it!! },
        )
        assertEquals(listOf(72, 73, 74), hr.map { it.bpm })
        assertEquals(listOf(ProfileMark(1_789_000_000_000, "walk", 100, 125, true)), marks)
        assertEquals(listOf(MotionSample(1_789_000_000_000, 30_000, 50, null)), motion)
    }

    @Test
    fun emptyHistoryHeader() {
        val h = Move.parseHeader(Move.toJson(MoveHeader("1.4", 1, emptyMap(), "", 0, null, null, 0, 0)))
        assertEquals(0, h.hr)
        assertNull(h.hrFirst)
        assertNull(h.hrLast)
    }

    @Test
    fun notOursOrTooNew() {
        fun error(json: String): MoveError? = try {
            Move.parseHeader(json)
            null
        } catch (e: MoveException) {
            e.error
        }
        assertEquals(MoveError.NOT_OURS, error("not json"))
        assertEquals(MoveError.NOT_OURS, error("""{"app":"calorie","move":1}"""))
        assertEquals(MoveError.NOT_OURS, error("""{"app":"pulsar"}"""))
        assertEquals(MoveError.TOO_NEW, error("""{"app":"pulsar","move":99}"""))
        assertNull(error(Move.toJson(header())))
    }

    @Test
    fun badPrefValuesSkipped() {
        val o = Move.encodePrefs(mapOf("a" to 1, "b" to "x"))
        o.put("c", org.json.JSONObject().put("t", "zz").put("v", 1))
        o.put("d", org.json.JSONObject().put("t", "i").put("v", "nope"))
        assertEquals(mapOf("a" to 1, "b" to "x"), Move.decodePrefs(o))
    }

    @Test
    fun partsOfSettings() {
        assertNull(Move.partOf("collecting"))
        assertNull(Move.partOf("released"))
        assertNull(Move.partOf("hc_synced_until"))
        assertEquals(MovePart.SENSOR, Move.partOf("device_address"))
        assertEquals(MovePart.SENSOR, Move.partOf("device_name"))
        assertEquals(MovePart.SETTINGS, Move.partOf("rest_low"))
        assertEquals(MovePart.SETTINGS, Move.partOf("hc_enabled"))
        assertEquals(MovePart.SETTINGS, Move.partOf("something_new"))
    }

    @Test
    fun prefsPlanTakesChosenPartsWhole() {
        val have = setOf("walk_low", "walk_high", "theme", "collecting", "hc_synced_until", "device_address")
        val incoming = mapOf<String, Any>("theme" to "dark", "walk_auto" to true, "device_address" to "AA", "device_name" to "X")
        val plan = Move.prefsPlan(have, incoming, setOf(MovePart.SETTINGS))
        // A custom walk range here goes: the sender uses the age-based one.
        assertEquals(setOf("walk_low", "walk_high"), plan.remove)
        assertEquals(mapOf<String, Any>("theme" to "dark", "walk_auto" to true), plan.put)

        val sensor = Move.prefsPlan(have, incoming, setOf(MovePart.SENSOR))
        assertEquals(emptySet<String>(), sensor.remove)
        assertEquals(mapOf<String, Any>("device_address" to "AA", "device_name" to "X"), sensor.put)

        // This phone's own state is never touched.
        val all = Move.prefsPlan(have, incoming + ("collecting" to true), MovePart.entries.toSet())
        assertFalse("collecting" in all.remove || "collecting" in all.put)
        assertFalse("hc_synced_until" in all.remove)
    }

    @Test
    fun pageCarriesLinkHandling() {
        val html = Move.page("T <x>", "text", "Open", "APK", "GitHub", "com.puls.app")
        assertTrue(html.contains("T &lt;x&gt;"))
        assertTrue(html.contains("scheme=pulsar;package=com.puls.app"))
        assertTrue(html.contains("intent://move?u="))
        assertTrue(html.contains(Move.RELEASES))
        assertTrue(html.contains("/+$/"))
        // Every way off the page leaves the link in the clipboard for a freshly installed app.
        assertTrue(html.contains("execCommand('copy')"))
        listOf("open", "apk", "gh").forEach { assertTrue(it, html.contains("id=\"$it\"")) }
    }
}
