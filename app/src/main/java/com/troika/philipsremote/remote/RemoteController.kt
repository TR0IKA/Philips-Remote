package com.troika.philipsremote.remote

import android.content.Context
import com.troika.philipsremote.R
import com.troika.philipsremote.bluetooth.BtHid
import com.troika.philipsremote.data.ControlMode
import com.troika.philipsremote.data.Settings
import com.troika.philipsremote.data.UiSettings
import com.troika.philipsremote.ir.IrSender
import com.troika.philipsremote.wifi.TvDiscovery
import com.troika.philipsremote.wifi.TvRemoteClient
import com.troika.philipsremote.wifi.TvRemoteClient.Conn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Единая точка отправки команд: приложение и виджеты используют один и тот же контроллер. */
class RemoteController(private val ctx: Context, val settings: Settings) {
    val ir = IrSender(ctx)
    val wifi = TvRemoteClient()
    val bt = BtHid(ctx)
    val discovery = TvDiscovery(ctx)

    data class Status(val ok: Boolean, val text: String)
    private val _status = MutableStateFlow(Status(true, ""))
    val status: StateFlow<Status> = _status

    private fun fail(id: Int): String {
        val t = ctx.getString(id)
        _status.value = Status(false, t)
        return t
    }
    private fun ok(text: String) { _status.value = Status(true, text) }

    private suspend fun wifiReady(st: UiSettings): String? {
        val tv = st.tvs.getOrNull(st.activeTv) ?: return fail(R.string.err_no_tv)
        var r = wifi.ensure(tv.host)
        if (r == Conn.UNREACHABLE) {
            // телевизор мог сменить сеть/IP — ищем по имени через mDNS
            val found = discovery.findByName(tv.name, 4000)
            if (found != null && found.host != tv.host) {
                settings.edit { s ->
                    s.copy(tvs = s.tvs.map { if (it.name == tv.name) it.copy(host = found.host) else it })
                }
                r = wifi.ensure(found.host)
            }
        }
        return when (r) {
            Conn.OK -> { ok(ctx.getString(R.string.connected, tv.name)); null }
            Conn.UNPAIRED -> fail(R.string.err_unpaired)
            Conn.UNREACHABLE -> fail(R.string.err_unreachable)
        }
    }

    /** @return текст ошибки или null при успехе */
    suspend fun press(k: RKey): String? {
        val st = settings.snapshot()
        return when (st.mode) {
            ControlMode.IR -> ir.send(k, st)?.let { fail(it) }.also { if (it == null) ok("IR") }
            ControlMode.WIFI -> wifiReady(st) ?: if (wifi.key(k.ac)) null else fail(R.string.err_unreachable)
            ControlMode.BT -> bt.send(k)?.let { fail(it) }.also { if (it == null) ok("Bluetooth") }
        }
    }

    suspend fun text(t: String): String? {
        val st = settings.snapshot()
        return when (st.mode) {
            ControlMode.IR -> fail(R.string.err_text_ir)
            ControlMode.BT -> bt.text(t)?.let { fail(it) }
            ControlMode.WIFI -> {
                wifiReady(st) ?: run {
                    val c = t.singleOrNull()
                    val code: Int? = if (c == null) null else when {
                        c in 'a'..'z' -> 29 + (c - 'a')
                        c in '0'..'9' -> 7 + (c - '0')
                        c == ' ' -> 62
                        else -> null
                    }
                    val sent = if (code != null) wifi.key(code) else wifi.text(t)
                    if (sent) null else fail(R.string.err_unreachable)
                }
            }
        }
    }

    suspend fun launch(link: String): String? {
        val st = settings.snapshot()
        if (st.mode != ControlMode.WIFI) return fail(R.string.err_launch_wifi)
        return wifiReady(st) ?: if (wifi.launch(link)) null else fail(R.string.err_unreachable)
    }
}
