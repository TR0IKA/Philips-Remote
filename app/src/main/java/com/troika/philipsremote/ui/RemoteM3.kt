package com.troika.philipsremote.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.troika.philipsremote.R
import com.troika.philipsremote.data.ControlMode
import com.troika.philipsremote.data.UiSettings
import com.troika.philipsremote.remote.RKey
import com.troika.philipsremote.remote.RemoteController

@Composable
fun modeLabel(m: ControlMode) = stringResource(
    when (m) { ControlMode.IR -> R.string.mode_ir; ControlMode.WIFI -> R.string.mode_wifi; ControlMode.BT -> R.string.mode_bt },
)

/** Дизайн 1: Material 3. */
@Composable
fun M3Remote(s: UiSettings, st: RemoteController.Status, a: Actions, onMode: (ControlMode) -> Unit) {
    val cs = MaterialTheme.colorScheme
    var nums by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceVariant)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Filled.Tv, null, tint = cs.primary)
                    Column {
                        Text(s.tvs.getOrNull(s.activeTv)?.name ?: stringResource(R.string.tv_none), fontWeight = FontWeight.SemiBold)
                        Text(
                            st.text.ifEmpty { stringResource(R.string.status_idle) },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (st.ok) cs.onSurfaceVariant else cs.error,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ControlMode.entries.forEach { m ->
                        FilterChip(selected = s.mode == m, onClick = { onMode(m) }, label = { Text(modeLabel(m)) })
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            FilledIconButton(
                onClick = { a.press(RKey.POWER) }, modifier = Modifier.size(56.dp),
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = cs.errorContainer, contentColor = cs.onErrorContainer),
            ) { Icon(Icons.Filled.PowerSettingsNew, null) }
            FilledTonalIconButton(onClick = { a.press(RKey.INPUT) }, Modifier.size(56.dp)) { Icon(Icons.Filled.Input, null) }
            FilledTonalIconButton(onClick = { a.press(RKey.SETTINGS) }, Modifier.size(56.dp)) { Icon(Icons.Filled.Settings, null) }
        }

        DPad(
            onKey = a::press, size = 250.dp, ring = cs.surfaceVariant, ringContent = cs.onSurfaceVariant,
            okBg = cs.primary, okFg = cs.onPrimary,
        )

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf(RKey.BACK, RKey.HOME, RKey.MENU).forEach { k ->
                FilledTonalIconButton(onClick = { a.press(k) }, Modifier.size(width = 84.dp, height = 56.dp)) { Icon(k.icon()!!, null) }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            Pill(Icons.Filled.Add, Icons.Filled.Remove, "VOL", { a.press(RKey.VOL_UP) }, { a.press(RKey.VOL_DOWN) }, cs.surfaceVariant, cs.onSurfaceVariant)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalIconButton(onClick = { a.press(RKey.MUTE) }, Modifier.size(64.dp)) { Icon(Icons.Filled.VolumeOff, null) }
                FilledTonalIconButton(onClick = { a.press(RKey.INFO) }, Modifier.size(64.dp)) { Icon(Icons.Filled.Info, null) }
            }
            Pill(Icons.Filled.KeyboardArrowUp, Icons.Filled.KeyboardArrowDown, "CH", { a.press(RKey.CH_UP) }, { a.press(RKey.CH_DOWN) }, cs.surfaceVariant, cs.onSurfaceVariant)
        }

        MediaRow(a::press, cs.surfaceVariant, cs.onSurfaceVariant, RoundedCornerShape(18.dp), Modifier.fillMaxWidth())

        TextButton(onClick = { nums = !nums }) { Text(stringResource(R.string.numbers)) }
        AnimatedVisibility(nums) {
            NumPad(a::press, cs.surfaceVariant, cs.onSurface, RoundedCornerShape(18.dp), 54.dp, Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(8.dp))
    }
}
