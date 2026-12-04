package com.troika.philipsremote.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.troika.philipsremote.R
import com.troika.philipsremote.data.ControlMode
import com.troika.philipsremote.data.UiSettings
import com.troika.philipsremote.remote.RKey
import com.troika.philipsremote.remote.RemoteController

/** Дизайн 2: Classic Remote — тёмный компактный «физический» пульт. */
@Composable
fun ClassicRemote(s: UiSettings, st: RemoteController.Status, a: Actions, onMode: (ControlMode) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val key = Color(0xFF26262B)
    val keyFg = Color(0xFFEDEDED)
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ControlMode.entries.forEach { m ->
                val sel = s.mode == m
                Text(
                    modeLabel(m).uppercase(),
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { onMode(m) }.padding(horizontal = 10.dp, vertical = 6.dp),
                    color = if (sel) cs.primary else Color(0xFF7A7A82),
                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, fontSize = 13.sp,
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                st.text.ifEmpty { s.tvs.getOrNull(s.activeTv)?.name ?: stringResource(R.string.tv_none) },
                color = if (st.ok) Color(0xFF8A8A92) else cs.error, fontSize = 12.sp, maxLines = 1,
            )
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KeyCell({ a.press(RKey.POWER) }, Modifier.size(52.dp), Color(0xFFB3261E), CircleShape) {
                Icon(Icons.Filled.PowerSettingsNew, null, tint = Color.White)
            }
            Spacer(Modifier.weight(1f))
            KeyCell({ a.press(RKey.INPUT) }, Modifier.size(width = 76.dp, height = 52.dp), key, shape) { Icon(Icons.Filled.Input, null, tint = keyFg) }
            KeyCell({ a.press(RKey.SETTINGS) }, Modifier.size(width = 76.dp, height = 52.dp), key, shape) { Icon(Icons.Filled.Settings, null, tint = keyFg) }
        }

        DPad(
            onKey = a::press, size = 270.dp, ring = Color(0xFF1C1C20), ringContent = keyFg,
            okBg = key, okFg = keyFg,
        )

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(RKey.BACK, RKey.HOME, RKey.MENU).forEach { k ->
                KeyCell({ a.press(k) }, Modifier.weight(1f).height(52.dp), key, shape) { Icon(k.icon()!!, null, tint = keyFg) }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Pill(Icons.Filled.Add, Icons.Filled.Remove, "VOL", { a.press(RKey.VOL_UP) }, { a.press(RKey.VOL_DOWN) }, key, keyFg, 60.dp, 224.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NumPad(a::press, key, keyFg, shape, 46.dp)
            }
            Pill(Icons.Filled.KeyboardArrowUp, Icons.Filled.KeyboardArrowDown, "CH", { a.press(RKey.CH_UP) }, { a.press(RKey.CH_DOWN) }, key, keyFg, 60.dp, 224.dp)
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KeyCell({ a.press(RKey.MUTE) }, Modifier.weight(1f).height(48.dp), key, shape) { Icon(Icons.Filled.VolumeOff, null, tint = keyFg) }
            KeyCell({ a.press(RKey.INFO) }, Modifier.weight(1f).height(48.dp), key, shape) { Icon(Icons.Filled.Info, null, tint = keyFg) }
            KeyCell({ a.press(RKey.GUIDE) }, Modifier.weight(1f).height(48.dp), key, shape) { Text("GUIDE", color = keyFg, fontSize = 12.sp) }
        }
        MediaRow(a::press, key, keyFg, shape, Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
    }
}
