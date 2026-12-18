package com.puls.app.data

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.InputStreamReader
import java.net.URI
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.util.Base64
import java.util.zip.GZIPInputStream
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Parts of the data the receiving phone chooses to take. */
enum class MovePart { HISTORY, SETTINGS, SENSOR }

enum class MoveError {
    /** Not a move of this app, or broken on the way. */
    NOT_OURS,
    /** The data does not open with the key from the QR code. */
    BAD_KEY,
    /** Sent by a newer app version with a format this one does not know. */
    TOO_NEW,
}

class MoveException(val error: MoveError, message: String? = null, cause: Throwable? = null) : Exception(message, cause)

/**
 * Where the sending phone waits and the key of this one move. The QR code holds it as
 * http://<ip>:<port>/<token>#<key>: the system camera opens it as a web page served by the
 * sending phone, and the browser never sends the part after '#', so the key stays off the network.
 */
class MoveLink(val host: String, val port: Int, val token: String, val key: ByteArray) {
    val base: String get() = "http://$host:$port/$token"
    val url: String get() = base + "#" + Base64.getUrlEncoder().withoutPadding().encodeToString(key)
}

/**
 * The first line of a move: settings and the size of the history that follows it. The history
 * itself goes after this line in the export format (HistoryTransfer), not inside the JSON:
 * months of heart rate are millions of rows.
 */
class MoveHeader(
    val version: String,
    val created: Long,
    /** The "puls" SharedPreferences as they are, without this phone's own state (Move.partOf). */
    val prefs: Map<String, Any>,
    /** LocaleManager language tags; empty - the system language. */
    val language: String,
    val hr: Int,
    val hrFirst: Long?,
    val hrLast: Long?,
    val marks: Int,
    val motion: Int,
)

/** What to change in SharedPreferences: keys to drop, then values to put. */
data class PrefsPlan(val remove: Set<String>, val put: Map<String, Any>)

object Move {
    const val APP = "pulsar"
    const val FORMAT = 1
    /** Compressed size; a year of heart rate takes some tens of megabytes. More is not ours. */
    const val MAX_BYTES = 256 * 1024 * 1024
    const val KEY_BYTES = 32
    private const val IV_BYTES = 12
    private val AAD = "pulsar-move".toByteArray()
    private val TOKEN = Regex("[0-9a-f]{16}")
    const val RELEASES = "https://github.com/alexandrslesarenko/pulsar/releases/latest"

    private val random = SecureRandom()

    fun newLink(host: String, port: Int): MoveLink {
        val token = ByteArray(8).also(random::nextBytes).joinToString("") { "%02x".format(it) }
        return MoveLink(host, port, token, ByteArray(KEY_BYTES).also(random::nextBytes))
    }

    /** The link from a QR code; null - not ours or not on a local network. */
    fun parseLink(text: String): MoveLink? {
        val uri = runCatching { URI(text.trim()) }.getOrNull() ?: return null
        if (uri.scheme != "http") return null
        val host = uri.host?.takeIf(::isPrivateIpv4) ?: return null
        val port = uri.port.takeIf { it in 1..65535 } ?: return null
        val token = uri.rawPath?.trim('/')?.takeIf { TOKEN.matches(it) } ?: return null
        val key = uri.rawFragment?.let { runCatching { Base64.getUrlDecoder().decode(it) }.getOrNull() } ?: return null
        if (key.size != KEY_BYTES) return null
        return MoveLink(host, port, token, key)
    }

    /**
     * Only home network addresses: a link from a web page could otherwise make the app fetch
     * from anywhere. Phone hotspots hand out 192.168.x.x, 10.x.x.x or 172.16-31.x.x.
     */
    fun isPrivateIpv4(host: String): Boolean {
        val p = host.split('.')
        if (p.size != 4) return false
        val n = p.map { s -> s.toIntOrNull()?.takeIf { it in 0..255 && s == it.toString() } ?: return false }
        return n[0] == 10 || (n[0] == 172 && n[1] in 16..31) || (n[0] == 192 && n[1] == 168)
    }

    /** host is in the IPv4 subnet net/prefix (a network's own address and its prefix length). */
    fun inSubnet(host: String, net: String, prefix: Int): Boolean {
        fun bits(a: String): Long? {
            val p = a.split('.')
            if (p.size != 4) return null
            return p.fold(0L) { acc, s -> (acc shl 8) or (s.toLongOrNull()?.takeIf { it in 0..255 } ?: return null) }
        }
        val h = bits(host) ?: return false
        val n = bits(net) ?: return false
        if (prefix !in 0..32) return false
        val mask = if (prefix == 0) 0L else (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
        return (h and mask) == (n and mask)
    }

    /** AES-GCM with the key from the QR code: IV followed by ciphertext and tag. The input is gzip already. */
    fun seal(gz: ByteArray, key: ByteArray): ByteArray {
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        c.updateAAD(AAD)
        return iv + c.doFinal(gz)
    }

    /** The gzip the sender sealed; read it with body(). */
    fun open(sealed: ByteArray, key: ByteArray): ByteArray {
        if (sealed.size <= IV_BYTES + 16) throw MoveException(MoveError.NOT_OURS, "short")
        return try {
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, sealed, 0, IV_BYTES))
            c.updateAAD(AAD)
            c.doFinal(sealed, IV_BYTES, sealed.size - IV_BYTES)
        } catch (e: GeneralSecurityException) {
            throw MoveException(MoveError.BAD_KEY, e.message, e)
        }
    }

    /**
     * The opened move as text: the header line, then the history. Unpacked as it is read, so
     * the history never sits in memory as a whole.
     */
    fun body(gz: ByteArray): BufferedReader =
        BufferedReader(InputStreamReader(GZIPInputStream(ByteArrayInputStream(gz)), Charsets.UTF_8))

    /** Reads the header line; the reader is left at the start of the history. */
    fun readHeader(reader: BufferedReader): MoveHeader {
        val line = try {
            reader.readLine()
        } catch (e: java.io.IOException) {
            throw MoveException(MoveError.NOT_OURS, e.message, e)
        } ?: throw MoveException(MoveError.NOT_OURS, "empty")
        return parseHeader(line)
    }

    /** One line: JSONObject escapes line breaks inside strings. */
    fun toJson(h: MoveHeader): String = JSONObject()
        .put("app", APP)
        .put("move", FORMAT)
        .put("version", h.version)
        .put("created", h.created)
        .put("prefs", encodePrefs(h.prefs))
        .put("language", h.language)
        .put("hr", h.hr)
        .put("hr_first", h.hrFirst ?: JSONObject.NULL)
        .put("hr_last", h.hrLast ?: JSONObject.NULL)
        .put("marks", h.marks)
        .put("motion", h.motion)
        .toString()

    fun parseHeader(json: String): MoveHeader {
        val root = try {
            JSONObject(json)
        } catch (e: JSONException) {
            throw MoveException(MoveError.NOT_OURS, e.message, e)
        }
        if (root.optString("app") != APP) throw MoveException(MoveError.NOT_OURS, "app")
        val format = root.optInt("move", 0)
        if (format < 1) throw MoveException(MoveError.NOT_OURS, "format")
        if (format > FORMAT) throw MoveException(MoveError.TOO_NEW, "format $format")
        fun ts(name: String): Long? = if (root.isNull(name)) null else root.optLong(name).takeIf { it > 0 }
        return MoveHeader(
            version = root.optString("version"),
            created = root.optLong("created"),
            prefs = decodePrefs(root.optJSONObject("prefs") ?: JSONObject()),
            language = root.optString("language"),
            hr = root.optInt("hr"),
            hrFirst = ts("hr_first"),
            hrLast = ts("hr_last"),
            marks = root.optInt("marks"),
            motion = root.optInt("motion"),
        )
    }

    /** Each value with its type: SharedPreferences tell an Int from a Long, JSON does not. */
    fun encodePrefs(prefs: Map<String, Any?>): JSONObject {
        val o = JSONObject()
        prefs.forEach { (k, v) ->
            val (t, value) = when (v) {
                is String -> "s" to v
                is Int -> "i" to v
                is Long -> "l" to v
                is Float -> "f" to v.toDouble()
                is Boolean -> "b" to v
                is Set<*> -> "ss" to JSONArray(v.filterIsInstance<String>())
                else -> return@forEach
            }
            o.put(k, JSONObject().put("t", t).put("v", value))
        }
        return o
    }

    /** A value of an unknown type or a broken one is skipped, not the whole move. */
    fun decodePrefs(o: JSONObject): Map<String, Any> {
        val out = LinkedHashMap<String, Any>()
        o.keys().forEach { k ->
            val e = o.optJSONObject(k) ?: return@forEach
            val v: Any = runCatching {
                when (e.optString("t")) {
                    "s" -> e.getString("v")
                    "i" -> e.getInt("v")
                    "l" -> e.getLong("v")
                    "f" -> e.getDouble("v").toFloat()
                    "b" -> e.getBoolean("v")
                    "ss" -> e.getJSONArray("v").let { a -> (0 until a.length()).map { a.getString(it) }.toSet() }
                    else -> null
                }
            }.getOrNull() ?: return@forEach
            out[k] = v
        }
        return out
    }

    /**
     * State of this phone, never moved: whether it collects, whether it gave the sensor away,
     * and how far its history went to its own Health Connect (the import moves that mark).
     */
    private val LOCAL_KEYS = setOf("collecting", "released", "hc_synced_until")
    private val SENSOR_KEYS = setOf("device_address", "device_name")

    /** Which part a setting belongs to; null - it stays on its phone. */
    fun partOf(key: String): MovePart? = when (key) {
        in LOCAL_KEYS -> null
        in SENSOR_KEYS -> MovePart.SENSOR
        // Modes, alarms, voice, night, theme, about me and whatever a newer version adds.
        else -> MovePart.SETTINGS
    }

    /**
     * A chosen part takes the sender's settings as they are: its keys here go away first, so a
     * value the sender never set does not stay behind (a custom range next to a default one).
     */
    fun prefsPlan(have: Set<String>, incoming: Map<String, Any>, parts: Set<MovePart>): PrefsPlan {
        val remove = have.filter { partOf(it) in parts }.toSet()
        val put = incoming.filterKeys { partOf(it) in parts }
        return PrefsPlan(remove - put.keys, put)
    }

    private fun html(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    /**
     * The page the system camera opens on the new phone. The button opens the app with the full
     * link (key included) or, without the app, downloads the APK from this phone; GitHub is the
     * way out when the download does not go.
     */
    fun page(title: String, text: String, open: String, apk: String, github: String, packageName: String): String = """
        <!DOCTYPE html>
        <html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
        <title>${html(title)}</title>
        <style>
        body{font-family:sans-serif;margin:24px;line-height:1.45;color:#1d1d20;background:#fafafa}
        @media (prefers-color-scheme:dark){body{color:#eee;background:#1d1d20}a.l{color:#9cc3ff}}
        a.b{display:block;text-align:center;padding:14px;margin:18px 0;border-radius:24px;background:#d93b4a;color:#fff;text-decoration:none;font-size:18px}
        a.s{background:transparent;border:1px solid #888;color:inherit}
        </style></head><body>
        <h2>${html(title)}</h2>
        <p>${html(text)}</p>
        <a class="b" id="open" href="#">${html(open)}</a>
        <a class="b s" id="apk" href="pulsar.apk">${html(apk)}</a>
        <p><a class="l" id="gh" href="$RELEASES">${html(github)}</a></p>
        <script>
        var here = location.href;
        var base = location.origin + location.pathname.replace(/\/+${'$'}/, '');
        var apk = base + '/pulsar.apk';
        document.getElementById('apk').href = apk;
        document.getElementById('open').href = 'intent://move?u=' + encodeURIComponent(here) +
            '#Intent;scheme=pulsar;package=$packageName;S.browser_fallback_url=' + encodeURIComponent(apk) + ';end';
        // An app installed from here starts without the link: it finds it in the clipboard.
        // Plain http is not a secure context, so no navigator.clipboard; the old copy command
        // still works inside a tap.
        function copy() {
            var t = document.createElement('textarea');
            t.value = here;
            t.style.position = 'fixed';
            t.style.opacity = '0';
            document.body.appendChild(t);
            t.select();
            try { document.execCommand('copy'); } catch (e) {}
            document.body.removeChild(t);
        }
        ['open', 'apk', 'gh'].forEach(function (id) { document.getElementById(id).addEventListener('click', copy); });
        </script>
        </body></html>
    """.trimIndent()
}
