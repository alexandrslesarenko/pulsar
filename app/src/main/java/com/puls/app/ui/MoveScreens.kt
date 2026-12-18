package com.puls.app.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.puls.app.R
import com.puls.app.data.HealthSync
import com.puls.app.data.HrDb
import com.puls.app.data.Move
import com.puls.app.data.MoveClient
import com.puls.app.data.MoveError
import com.puls.app.data.MoveException
import com.puls.app.data.MoveHeader
import com.puls.app.data.MoveLink
import com.puls.app.data.MovePart
import com.puls.app.data.MoveResult
import com.puls.app.data.MoveServer
import com.puls.app.data.MoveServer.Stage
import com.puls.app.data.MoveStore
import com.puls.app.service.HrService
import com.puls.app.service.Prefs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

/** Full-screen steps of moving to another phone, shown instead of the tabs. */
sealed interface MoveScreen {
    /** The old phone: the QR code. */
    data object Send : MoveScreen
    /** The new phone; url - the link from the other phone's QR code. */
    data class Receive(val url: String) : MoveScreen
}

@Composable
fun MoveHost(a: MainActivity, m: MoveScreen) {
    BackHandler { a.closeMove() }
    when (m) {
        MoveScreen.Send -> MoveSendScreen(a)
        is MoveScreen.Receive -> MoveReceiveScreen(a, m)
    }
}

@Composable
private fun Header(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
    }
}

/** QR code as a bitmap, one pixel per module: the Image scales it without smoothing. */
private fun qrBitmap(text: String): Bitmap {
    val m = QRCodeWriter().encode(
        text, BarcodeFormat.QR_CODE, 0, 0,
        mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M, EncodeHintType.MARGIN to 2),
    )
    val px = IntArray(m.width * m.height) { i -> if (m.get(i % m.width, i / m.width)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt() }
    return Bitmap.createBitmap(px, m.width, m.height, Bitmap.Config.ARGB_8888)
}

/** The old phone: the QR code and how far the new one has got. */
@Composable
private fun MoveSendScreen(a: MainActivity) {
    val server = remember { MoveServer(a.applicationContext) }
    val view = LocalView.current
    DisposableEffect(Unit) {
        server.start()
        // The camera of the other phone needs time; the screen must not go dark meanwhile.
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
            server.stop()
        }
    }
    val st by server.state.collectAsState()
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Header(stringResource(R.string.move_send_title)) { a.closeMove() }
        val link = st.link
        if (link != null && st.stage < Stage.DONE) {
            val qr = remember(link.url) { qrBitmap(link.url).asImageBitmap() }
            // White behind the code in the dark theme too: cameras read dark on light.
            Box(Modifier.fillMaxWidth().aspectRatio(1f).background(Color.White).padding(8.dp)) {
                Image(qr, null, Modifier.fillMaxWidth().aspectRatio(1f), filterQuality = FilterQuality.None)
            }
        }
        val status = when (st.stage) {
            Stage.STARTING -> stringResource(R.string.move_preparing)
            Stage.NO_NETWORK -> stringResource(R.string.move_no_network)
            Stage.WAITING -> stringResource(R.string.move_waiting)
            Stage.PAGE -> stringResource(R.string.move_page_opened)
            Stage.APK -> stringResource(R.string.move_apk_sending)
            Stage.DATA -> stringResource(R.string.move_data_sent)
            Stage.DONE -> stringResource(R.string.move_sent_done)
            Stage.EXPIRED -> stringResource(R.string.move_expired)
            Stage.FAILED -> stringResource(R.string.move_failed, st.error ?: "")
        }
        val bad = st.stage == Stage.NO_NETWORK || st.stage == Stage.FAILED || st.stage == Stage.EXPIRED
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (st.stage == Stage.STARTING) CircularProgressIndicator(Modifier.padding(end = 12.dp))
            Text(status, style = MaterialTheme.typography.titleMedium, color = if (bad) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
        }
        if (st.stage < Stage.DONE) {
            Text(stringResource(R.string.move_send_text), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.move_send_github, Move.RELEASES), style = MaterialTheme.typography.bodySmall, color = muted)
        }
        if (st.stage >= Stage.DATA) {
            // The new phone cannot find a sensor this one still holds.
            var released by remember { mutableStateOf(Prefs(a).released) }
            if (!released) {
                Text(stringResource(R.string.move_release_hint), style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = {
                    HrService.release(a)
                    released = true
                }) { Text(stringResource(R.string.move_release)) }
            }
        }
        if (st.stage >= Stage.DONE) OutlinedButton(onClick = { a.closeMove() }) { Text(stringResource(R.string.move_done)) }
    }
}

private sealed interface Receive {
    data object Loading : Receive
    class Choose(val link: MoveLink, val gz: ByteArray, val h: MoveHeader, val hereHr: Int) : Receive
    data object Applying : Receive
    class Done(val r: MoveResult) : Receive
    class Failed(val text: String) : Receive
}

/** The new phone: get everything, let the user pick what to take, take it. */
@Composable
private fun MoveReceiveScreen(a: MainActivity, m: MoveScreen.Receive) {
    var state by remember(m.url) { mutableStateOf<Receive>(Receive.Loading) }
    val scope = rememberCoroutineScope()

    fun failure(e: Exception): String = when (e) {
        is MoveException -> a.getString(
            when (e.error) {
                MoveError.BAD_KEY -> R.string.move_err_key
                MoveError.TOO_NEW -> R.string.move_err_too_new
                MoveError.NOT_OURS -> R.string.move_err_not_ours
            }
        )
        is java.io.IOException -> a.getString(R.string.move_err_network, e.message ?: e.javaClass.simpleName)
        else -> a.getString(R.string.history_failed, e.message ?: e.javaClass.simpleName)
    }

    LaunchedEffect(m.url) {
        val link = Move.parseLink(m.url)
        if (link == null) {
            state = Receive.Failed(a.getString(R.string.move_err_not_ours))
            return@LaunchedEffect
        }
        state = try {
            withContext(Dispatchers.IO) {
                val gz = Move.open(MoveClient.fetch(a, link), link.key)
                val h = Move.body(gz).use { Move.readHeader(it) }
                Receive.Choose(link, gz, h, HrDb.get(a).dao().hrSpan().n)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Receive.Failed(failure(e))
        }
    }

    // Leaving while the data is being written would cut the writing off halfway.
    BackHandler(enabled = state == Receive.Applying) {}
    // Months of history take minutes to write: the screen must not go dark meanwhile.
    val view = LocalView.current
    val busy = state == Receive.Loading || state == Receive.Applying
    DisposableEffect(busy) {
        view.keepScreenOn = busy
        onDispose { view.keepScreenOn = false }
    }
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Header(stringResource(R.string.move_receive_title)) { if (state != Receive.Applying) a.closeMove() }
        when (val s = state) {
            Receive.Loading, Receive.Applying -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.padding(end = 12.dp))
                Text(stringResource(if (s == Receive.Loading) R.string.move_loading else R.string.move_applying))
            }
            is Receive.Failed -> {
                Text(s.text, color = MaterialTheme.colorScheme.error)
                OutlinedButton(onClick = { a.closeMove() }) { Text(stringResource(R.string.back)) }
            }
            is Receive.Choose -> Choose(s) { parts, replace, toHealth ->
                state = Receive.Applying
                scope.launch {
                    state = try {
                        val r = MoveStore.apply(a, s.gz, s.h, parts, replace, toHealth)
                        MoveClient.done(a, s.link)
                        Receive.Done(r)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Receive.Failed(failure(e))
                    }
                }
            }
            is Receive.Done -> {
                val r = s.r
                r.history?.let { h -> Text(stringResource(R.string.history_imported, h.added, h.existing, h.skipped)) }
                if (MovePart.SETTINGS in r.parts) Text(stringResource(R.string.move_done_settings))
                if (MovePart.SENSOR in r.parts) Text(stringResource(R.string.move_done_sensor))
                // Permissions belong to the phone: the settings came, the access did not. Ask at
                // once, while the user is still here for the move.
                LaunchedEffect(s) { a.askPermissionsAfterMove() }
                val prefs = remember { Prefs(a) }
                if (MovePart.SETTINGS in r.parts && (prefs.stepsEnabled || prefs.gpsInTraining || prefs.hcEnabled)) {
                    Text(stringResource(R.string.move_done_perms), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FilledTonalButton(onClick = { a.finishMove(r.language) }) { Text(stringResource(R.string.move_done)) }
            }
        }
    }
}

@Composable
private fun Choose(s: Receive.Choose, go: (Set<MovePart>, Boolean, Boolean) -> Unit) {
    val h = s.h
    val sensor = (h.prefs["device_name"] as? String) ?: (h.prefs["device_address"] as? String)
    val available = remember(h) {
        MovePart.entries.filter { part ->
            when (part) {
                MovePart.HISTORY -> h.hr > 0 || h.marks > 0 || h.motion > 0
                MovePart.SETTINGS -> true
                MovePart.SENSOR -> h.prefs.containsKey("device_address")
            }
        }
    }
    var chosen by remember(h) { mutableStateOf(available.toSet()) }
    val hereData = s.hereHr > 0
    // Adding never loses anything here: the safe choice when this phone already has a history.
    var replace by remember(h) { mutableStateOf(!hereData) }
    var toHealth by remember(h) { mutableStateOf(true) }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val dates = remember { DateFormat.getDateInstance(DateFormat.SHORT) }

    Text(stringResource(R.string.move_from, s.link.host, h.version), color = muted)
    Text(stringResource(R.string.move_choose), style = MaterialTheme.typography.titleMedium)
    available.forEach { part ->
        val label = when (part) {
            MovePart.HISTORY -> if (h.hr > 0 && h.hrFirst != null && h.hrLast != null) {
                stringResource(R.string.move_part_history, h.hr, dates.format(Date(h.hrFirst)), dates.format(Date(h.hrLast)))
            } else stringResource(R.string.move_part_history_nohr)
            MovePart.SETTINGS -> stringResource(R.string.move_part_settings)
            MovePart.SENSOR -> stringResource(R.string.move_part_sensor, sensor ?: "")
        }
        val on = part in chosen
        Row(
            Modifier.fillMaxWidth().clickable { chosen = if (on) chosen - part else chosen + part },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = on, onCheckedChange = { chosen = if (it) chosen + part else chosen - part })
            Text(label, Modifier.weight(1f))
        }
    }
    if (hereData && MovePart.HISTORY in chosen) {
        Text(stringResource(R.string.move_here, s.hereHr), color = muted)
        FitRow { style ->
            FilterChip(selected = !replace, onClick = { replace = false }, label = { Text(stringResource(R.string.move_mode_add), maxLines = 1, style = style) })
            FilterChip(selected = replace, onClick = { replace = true }, label = { Text(stringResource(R.string.move_mode_replace), maxLines = 1, style = style) })
        }
        Text(
            stringResource(if (replace) R.string.move_replace_note else R.string.move_add_note),
            style = MaterialTheme.typography.bodySmall, color = if (replace) MaterialTheme.colorScheme.error else muted,
        )
    }
    if (h.hr > 0 && MovePart.HISTORY in chosen) HealthCheck(toHealth) { toHealth = it }
    FilledTonalButton(enabled = chosen.isNotEmpty(), onClick = { go(chosen, replace, toHealth) }) { Text(stringResource(R.string.move_go)) }
}

/** "Send to Health Connect" for imported history; hidden where there is no Health Connect. */
@Composable
fun HealthCheck(checked: Boolean, onChange: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    if (!remember { HealthSync.isAvailable(ctx) }) return
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(stringResource(R.string.import_to_hc), Modifier.weight(1f))
    }
}
