package com.troika.philipsremote.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import com.troika.philipsremote.R
import com.troika.philipsremote.remote.RKey
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Bluetooth HID Device: телефон представляется телевизору клавиатурой + Consumer Control.
 * Это обычное HID-устройство, а НЕ эмуляция фирменного Bluetooth-пульта Philips.
 */
@SuppressLint("MissingPermission")
class BtHid(private val ctx: Context) {
    private val adapter: BluetoothAdapter? = ctx.getSystemService(BluetoothManager::class.java)?.adapter
    private var hid: BluetoothHidDevice? = null
    @Volatile private var host: BluetoothDevice? = null
    private val _info = MutableStateFlow("")
    val info: StateFlow<String> = _info

    private val descriptor = byteArrayOf(
        // Keyboard, report id 1
        0x05, 0x01, 0x09, 0x06, 0xA1.toByte(), 0x01, 0x85.toByte(), 0x01,
        0x05, 0x07, 0x19, 0xE0.toByte(), 0x29, 0xE7.toByte(), 0x15, 0x00, 0x25, 0x01,
        0x75, 0x01, 0x95.toByte(), 0x08, 0x81.toByte(), 0x02,
        0x95.toByte(), 0x01, 0x75, 0x08, 0x81.toByte(), 0x01,
        0x95.toByte(), 0x06, 0x75, 0x08, 0x15, 0x00, 0x25, 0x65,
        0x05, 0x07, 0x19, 0x00, 0x29, 0x65, 0x81.toByte(), 0x00,
        0xC0.toByte(),
        // Consumer Control, report id 2
        0x05, 0x0C, 0x09, 0x01, 0xA1.toByte(), 0x01, 0x85.toByte(), 0x02,
        0x15, 0x00, 0x26, 0xFF.toByte(), 0x03, 0x19, 0x00, 0x2A, 0xFF.toByte(), 0x03,
        0x75, 0x10, 0x95.toByte(), 0x01, 0x81.toByte(), 0x00,
        0xC0.toByte(),
    )

    private val keyboard = mapOf(
        RKey.UP to 0x52, RKey.DOWN to 0x51, RKey.LEFT to 0x50, RKey.RIGHT to 0x4F,
        RKey.OK to 0x28, RKey.ENTER to 0x28, RKey.BACK to 0x29, RKey.DEL to 0x2A,
        RKey.N1 to 0x1E, RKey.N2 to 0x1F, RKey.N3 to 0x20, RKey.N4 to 0x21, RKey.N5 to 0x22,
        RKey.N6 to 0x23, RKey.N7 to 0x24, RKey.N8 to 0x25, RKey.N9 to 0x26, RKey.N0 to 0x27,
    )
    private val consumer = mapOf(
        RKey.HOME to 0x0223, RKey.MENU to 0x0040, RKey.VOL_UP to 0xE9, RKey.VOL_DOWN to 0xEA,
        RKey.MUTE to 0xE2, RKey.PLAY to 0xB0, RKey.PAUSE to 0xB1, RKey.PLAY_PAUSE to 0xCD,
        RKey.STOP to 0xB7, RKey.NEXT to 0xB5, RKey.PREV to 0xB6, RKey.FF to 0xB3, RKey.REW to 0xB4,
        RKey.POWER to 0x30, RKey.CH_UP to 0x9C, RKey.CH_DOWN to 0x9D, RKey.GUIDE to 0x8D,
    )

    private val callback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            _info.value = if (registered) "HID: ready" else "HID: not registered"
        }
        override fun onConnectionStateChanged(device: BluetoothDevice?, state: Int) {
            if (state == BluetoothProfile.STATE_CONNECTED) {
                host = device
                _info.value = "HID: " + (device?.name ?: device?.address ?: "")
            } else if (state == BluetoothProfile.STATE_DISCONNECTED && device == host) {
                host = null
                _info.value = "HID: disconnected"
            }
        }
    }

    fun start(): Int? {
        val a = adapter ?: return R.string.err_bt_unsupported
        if (!a.isEnabled) return R.string.err_bt_off
        if (hid != null) return null
        return try {
            a.getProfileProxy(ctx, object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                    if (profile == BluetoothProfile.HID_DEVICE) {
                        hid = proxy as BluetoothHidDevice
                        val sdp = BluetoothHidDeviceAppSdpSettings(
                            "Philips Remote", "Phone remote", "TR0IKA",
                            BluetoothHidDevice.SUBCLASS1_COMBO, descriptor,
                        )
                        hid?.registerApp(sdp, null, null, ctx.mainExecutor, callback)
                    }
                }
                override fun onServiceDisconnected(profile: Int) { hid = null }
            }, BluetoothProfile.HID_DEVICE)
            null
        } catch (e: SecurityException) { R.string.err_bt_perm }
    }

    fun bondedDevices(): List<Pair<String, String>> = try {
        adapter?.bondedDevices?.map { (it.name ?: it.address) to it.address } ?: emptyList()
    } catch (e: SecurityException) { emptyList() }

    fun connect(address: String): Boolean = try {
        val d = adapter?.getRemoteDevice(address)
        d != null && hid?.connect(d) == true
    } catch (e: SecurityException) { false }

    private fun target(): BluetoothDevice? = host ?: try { hid?.connectedDevices?.firstOrNull() } catch (e: SecurityException) { null }

    private suspend fun report(id: Int, press: ByteArray, release: ByteArray): Int? {
        val h = hid ?: return R.string.err_bt_nohost
        val d = target() ?: return R.string.err_bt_nohost
        return try {
            h.sendReport(d, id, press)
            delay(20)
            h.sendReport(d, id, release)
            null
        } catch (e: SecurityException) { R.string.err_bt_perm }
    }

    suspend fun send(k: RKey): Int? {
        keyboard[k]?.let { return report(1, byteArrayOf(0, 0, it.toByte(), 0, 0, 0, 0, 0), ByteArray(8)) }
        consumer[k]?.let {
            return report(2, byteArrayOf((it and 0xFF).toByte(), (it shr 8).toByte()), ByteArray(2))
        }
        return R.string.err_not_supported
    }

    /** Только латиница, цифры и пробел (ограничение HID-клавиатуры без раскладок). */
    suspend fun text(t: String): Int? {
        for (c in t) {
            val (mod, usage) = when (c) {
                in 'a'..'z' -> 0 to (0x04 + (c - 'a'))
                in 'A'..'Z' -> 0x02 to (0x04 + (c - 'A'))
                in '1'..'9' -> 0 to (0x1E + (c - '1'))
                '0' -> 0 to 0x27
                ' ' -> 0 to 0x2C
                else -> return R.string.err_text_bt
            }
            report(1, byteArrayOf(mod.toByte(), 0, usage.toByte(), 0, 0, 0, 0, 0), ByteArray(8))?.let { return it }
        }
        return null
    }
}
