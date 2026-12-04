package com.troika.philipsremote.ir

import android.content.Context
import android.hardware.ConsumerIrManager
import com.troika.philipsremote.R
import com.troika.philipsremote.data.UiSettings
import com.troika.philipsremote.remote.RKey

class IrSender(ctx: Context) {
    private val mgr = ctx.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
    private var toggle = 0

    fun available(): Boolean = mgr?.hasIrEmitter() == true

    /** @return id строки с ошибкой или null при успехе */
    fun send(k: RKey, st: UiSettings): Int? {
        if (!available()) return R.string.err_no_ir
        val code = st.irCodes[k.name] ?: IrProfile.defaults[k] ?: return R.string.err_no_ir_code
        return sendCode(code, st.irAddr, st.irFreq)
    }

    fun sendCode(code: Int, addr: Int, freq: Int): Int? {
        val m = mgr?.takeIf { it.hasIrEmitter() } ?: return R.string.err_no_ir
        toggle = toggle xor 1
        return try {
            m.transmit(freq, Rc6.pattern(addr, code, toggle))
            null
        } catch (e: Exception) { R.string.err_no_ir }
    }
}
