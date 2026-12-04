package com.troika.philipsremote.ir

import com.troika.philipsremote.remote.RKey

/** Кодировщик Philips RC-6 (mode 0), несущая 36 кГц, t = 444 мкс. */
object Rc6 {
    private const val T = 444

    fun pattern(address: Int, command: Int, toggle: Int): IntArray {
        val half = ArrayList<Pair<Boolean, Int>>()
        half += true to 6
        half += false to 2
        fun bit(b: Int, u: Int = 1) {
            if (b == 1) { half += true to u; half += false to u } else { half += false to u; half += true to u }
        }
        bit(1)                       // start bit
        bit(0); bit(0); bit(0)       // mode 0
        bit(toggle, 2)               // trailer / toggle (двойная длина)
        for (i in 7 downTo 0) bit((address shr i) and 1)
        for (i in 7 downTo 0) bit((command shr i) and 1)

        val merged = ArrayList<Pair<Boolean, Int>>()
        for (h in half) {
            if (merged.isNotEmpty() && merged.last().first == h.first) {
                merged[merged.size - 1] = h.first to (merged.last().second + h.second)
            } else merged += h
        }
        if (merged.last().first) merged += false to 6
        else merged[merged.size - 1] = false to (merged.last().second + 6)
        return IntArray(merged.size) { merged[it].second * T }
    }
}

/**
 * Профиль Philips RC-6 по умолчанию (адрес 0 = TV). Коды стандартные для Philips,
 * но на конкретной модели не проверялись — их можно изменить и протестировать
 * в Настройки → ИК → Профиль.
 */
object IrProfile {
    val defaults: Map<RKey, Int> = linkedMapOf(
        RKey.POWER to 0x0C, RKey.MUTE to 0x0D,
        RKey.VOL_UP to 0x10, RKey.VOL_DOWN to 0x11,
        RKey.CH_UP to 0x20, RKey.CH_DOWN to 0x21,
        RKey.N0 to 0x00, RKey.N1 to 0x01, RKey.N2 to 0x02, RKey.N3 to 0x03, RKey.N4 to 0x04,
        RKey.N5 to 0x05, RKey.N6 to 0x06, RKey.N7 to 0x07, RKey.N8 to 0x08, RKey.N9 to 0x09,
        RKey.UP to 0x58, RKey.DOWN to 0x59, RKey.LEFT to 0x5A, RKey.RIGHT to 0x5B, RKey.OK to 0x5C,
        RKey.BACK to 0x0A, RKey.HOME to 0x54, RKey.MENU to 0x40,
        RKey.INPUT to 0x38, RKey.INFO to 0x0F,
        RKey.PLAY to 0x2C, RKey.PAUSE to 0x30, RKey.STOP to 0x31, RKey.FF to 0x28, RKey.REW to 0x2B,
    )
}
