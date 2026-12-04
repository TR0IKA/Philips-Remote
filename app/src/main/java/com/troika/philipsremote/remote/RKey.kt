package com.troika.philipsremote.remote

/** Кнопки пульта. [ac] — Android KeyEvent keycode (используется в Wi-Fi режиме). */
enum class RKey(val ac: Int) {
    POWER(26), UP(19), DOWN(20), LEFT(21), RIGHT(22), OK(23), BACK(4), HOME(3), MENU(82),
    VOL_UP(24), VOL_DOWN(25), MUTE(164), CH_UP(166), CH_DOWN(167),
    N0(7), N1(8), N2(9), N3(10), N4(11), N5(12), N6(13), N7(14), N8(15), N9(16),
    PLAY(126), PAUSE(127), PLAY_PAUSE(85), STOP(86), NEXT(87), PREV(88), REW(89), FF(90),
    INPUT(178), SETTINGS(176), INFO(165), GUIDE(172), RECENTS(187), DEL(67), ENTER(66);

    val digit: Int? get() = if (ordinal in N0.ordinal..N9.ordinal) ordinal - N0.ordinal else null
}
