package com.troika.philipsremote.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.troika.philipsremote.remote.RKey
import com.troika.philipsremote.remote.RemoteController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class Actions(val ctl: RemoteController, val scope: CoroutineScope, val snack: SnackbarHostState) {
    private fun show(msg: String) {
        scope.launch { snack.currentSnackbarData?.dismiss(); snack.showSnackbar(msg) }
    }
    fun press(k: RKey) { scope.launch { ctl.press(k)?.let { show(it) } } }
    fun text(t: String) { scope.launch { ctl.text(t)?.let { show(it) } } }
    fun link(l: String) { scope.launch { ctl.launch(l)?.let { show(it) } } }
    fun message(m: String) = show(m)

    /** Выход из приложения: Назад ×3, затем Домой (принудительно завершить чужой процесс без ADB нельзя). */
    fun backOut() {
        scope.launch {
            repeat(3) { ctl.press(RKey.BACK); delay(300) }
            ctl.press(RKey.HOME)?.let { show(it) }
        }
    }

    /** Перезапуск: на главный экран и повторный запуск по ссылке. */
    fun restart(l: String) {
        scope.launch {
            val e = ctl.press(RKey.HOME)
            if (e != null) { show(e); return@launch }
            delay(1000)
            ctl.launch(l)?.let { show(it) }
        }
    }
}

fun RKey.icon(): ImageVector? = when (this) {
    RKey.UP -> Icons.Filled.KeyboardArrowUp
    RKey.DOWN -> Icons.Filled.KeyboardArrowDown
    RKey.LEFT -> Icons.Filled.KeyboardArrowLeft
    RKey.RIGHT -> Icons.Filled.KeyboardArrowRight
    RKey.BACK -> Icons.AutoMirrored.Filled.ArrowBack
    RKey.HOME -> Icons.Filled.Home
    RKey.MENU -> Icons.Filled.Menu
    RKey.POWER -> Icons.Filled.PowerSettingsNew
    RKey.MUTE -> Icons.Filled.VolumeOff
    RKey.PLAY -> Icons.Filled.PlayArrow
    RKey.PAUSE -> Icons.Filled.Pause
    RKey.STOP -> Icons.Filled.Stop
    RKey.FF -> Icons.Filled.FastForward
    RKey.REW -> Icons.Filled.FastRewind
    RKey.NEXT -> Icons.Filled.SkipNext
    RKey.PREV -> Icons.Filled.SkipPrevious
    RKey.INPUT -> Icons.Filled.Input
    RKey.SETTINGS -> Icons.Filled.Settings
    RKey.INFO -> Icons.Filled.Info
    else -> null
}

/** Круговая навигация: стрелки по краям и OK в центре. */
@Composable
fun DPad(
    onKey: (RKey) -> Unit, size: Dp,
    ring: Color, ringContent: Color, okBg: Color, okFg: Color,
) {
    val h = LocalHapticFeedback.current
    val tap = { k: RKey -> h.performHapticFeedback(HapticFeedbackType.LongPress); onKey(k) }
    Box(Modifier.size(size).clip(CircleShape).background(ring), contentAlignment = Alignment.Center) {
        val arm = size / 3
        DPadArm(RKey.UP, Alignment.TopCenter, arm, ringContent, tap)
        DPadArm(RKey.DOWN, Alignment.BottomCenter, arm, ringContent, tap)
        DPadArm(RKey.LEFT, Alignment.CenterStart, arm, ringContent, tap)
        DPadArm(RKey.RIGHT, Alignment.CenterEnd, arm, ringContent, tap)
        Box(
            Modifier.size(size / 2.5f).clip(CircleShape).background(okBg).clickable { tap(RKey.OK) },
            contentAlignment = Alignment.Center,
        ) { Text("OK", color = okFg, fontWeight = FontWeight.Bold, fontSize = 20.sp) }
    }
}

@Composable
private fun BoxScope.DPadArm(k: RKey, al: Alignment, arm: Dp, tint: Color, tap: (RKey) -> Unit) {
    Box(
        Modifier.align(al).size(arm).clip(CircleShape).clickable { tap(k) },
        contentAlignment = Alignment.Center,
    ) { Icon(k.icon()!!, null, tint = tint, modifier = Modifier.size(34.dp)) }
}

/** Вертикальная «таблетка» с двумя кнопками (громкость / каналы). */
@Composable
fun Pill(
    top: ImageVector, bottom: ImageVector, label: String,
    onTop: () -> Unit, onBottom: () -> Unit,
    bg: Color, fg: Color, width: Dp = 76.dp, height: Dp = 190.dp,
) {
    val h = LocalHapticFeedback.current
    Column(
        Modifier.width(width).height(height).clip(RoundedCornerShape(width / 2)).background(bg),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        IconButton(onClick = { h.performHapticFeedback(HapticFeedbackType.LongPress); onTop() }) { Icon(top, null, tint = fg) }
        Text(label, color = fg.copy(alpha = 0.7f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
        IconButton(onClick = { h.performHapticFeedback(HapticFeedbackType.LongPress); onBottom() }) { Icon(bottom, null, tint = fg) }
    }
}

@Composable
fun KeyCell(
    onClick: () -> Unit, modifier: Modifier = Modifier, bg: Color, shape: Shape,
    content: @Composable () -> Unit,
) {
    val h = LocalHapticFeedback.current
    Box(
        modifier.clip(shape).background(bg)
            .clickable { h.performHapticFeedback(HapticFeedbackType.LongPress); onClick() },
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
fun NumPad(onKey: (RKey) -> Unit, bg: Color, fg: Color, shape: Shape, cell: Dp, modifier: Modifier = Modifier) {
    val rows = listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9), listOf(-1, 0, -1))
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { r ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                r.forEach { d ->
                    if (d < 0) Spacer(Modifier.weight(1f).height(cell))
                    else KeyCell({ onKey(RKey.valueOf("N$d")) }, Modifier.weight(1f).height(cell), bg, shape) {
                        Text("$d", color = fg, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
fun MediaRow(onKey: (RKey) -> Unit, bg: Color, fg: Color, shape: Shape, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(RKey.REW, RKey.PLAY, RKey.PAUSE, RKey.STOP, RKey.FF).forEach { k ->
            KeyCell({ onKey(k) }, Modifier.weight(1f).height(52.dp), bg, shape) { Icon(k.icon()!!, null, tint = fg) }
        }
    }
}
