package com.troika.philipsremote.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.troika.philipsremote.R
import com.troika.philipsremote.data.ControlMode
import com.troika.philipsremote.data.Settings
import com.troika.philipsremote.data.Tv
import com.troika.philipsremote.data.UiSettings
import com.troika.philipsremote.ir.IrProfile
import com.troika.philipsremote.remote.RemoteController
import com.troika.philipsremote.wifi.TvPairing
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private val accents = listOf(0xFF7C9CFFL, 0xFF4DD0A1L, 0xFFFFB74DL, 0xFFFF7A90L, 0xFFC792EAL, 0xFF4FC3F7L)

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        content()
    }
}

@Composable
fun SettingsScreen(ctl: RemoteController, settings: Settings, s: UiSettings, a: Actions) {
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    fun edit(f: (UiSettings) -> UiSettings) { scope.launch { settings.edit(f) } }

    var pairTv by remember { mutableStateOf<Tv?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var showIr by remember { mutableStateOf(false) }
    var found by remember { mutableStateOf(listOf<Tv>()) }
    var scanning by remember { mutableStateOf(false) }
    var bonded by remember { mutableStateOf(listOf<Pair<String, String>>()) }
    val btInfo by ctl.bt.info.collectAsState()

    fun startBt() {
        ctl.bt.start()?.let { a.message(ctx.getString(it)) }
        bonded = ctl.bt.bondedDevices()
    }
    val btPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) startBt() else a.message(ctx.getString(R.string.err_bt_perm))
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        Section(stringResource(R.string.set_design)) {
            listOf(0 to R.string.set_design_m3, 1 to R.string.set_design_classic).forEach { (id, label) ->
                Card(
                    Modifier.fillMaxWidth().clickable { edit { it.copy(design = id) } },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = s.design == id, onClick = { edit { it.copy(design = id) } })
                        Text(stringResource(label))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to R.string.theme_dark, 1 to R.string.theme_light, 2 to R.string.theme_system).forEach { (id, label) ->
                    FilterChip(selected = s.theme == id, onClick = { edit { it.copy(theme = id) } }, label = { Text(stringResource(label)) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                accents.forEach { c ->
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(Color(c))
                            .then(if (s.accent == c) Modifier.border(3.dp, MaterialTheme.colorScheme.onBackground, CircleShape) else Modifier)
                            .clickable { edit { it.copy(accent = c) } },
                    )
                }
            }
        }

        Section(stringResource(R.string.set_language)) {
            val cur = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore('-')
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("" to R.string.lang_system, "ru" to R.string.lang_ru, "en" to R.string.lang_en).forEach { (tag, label) ->
                    FilterChip(
                        selected = cur == tag, label = { Text(stringResource(label)) },
                        onClick = {
                            AppCompatDelegate.setApplicationLocales(
                                if (tag.isEmpty()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag),
                            )
                        },
                    )
                }
            }
        }

        Section(stringResource(R.string.set_tvs)) {
            s.tvs.forEachIndexed { i, tv ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = s.activeTv == i, onClick = { edit { it.copy(activeTv = i) } })
                    Column(Modifier.weight(1f)) { Text(tv.name); Text(tv.host, style = MaterialTheme.typography.bodySmall) }
                    IconButton({ pairTv = tv }) { Icon(Icons.Filled.Link, stringResource(R.string.tv_pair)) }
                    IconButton({ edit { st -> st.copy(tvs = st.tvs.filterIndexed { j, _ -> j != i }, activeTv = 0) } }) { Icon(Icons.Filled.Delete, null) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = {
                    scope.launch {
                        scanning = true; found = emptyList()
                        withTimeoutOrNull(8000) {
                            ctl.discovery.discover().collect { f -> if (found.none { it.host == f.host }) found = found + f }
                        }
                        scanning = false
                    }
                }, enabled = !scanning) { Icon(Icons.Filled.Search, null); Spacer(Modifier.width(6.dp)); Text(stringResource(if (scanning) R.string.tv_scanning else R.string.tv_scan)) }
                OutlinedButton({ showAdd = true }) { Text(stringResource(R.string.tv_add)) }
            }
            found.filter { f -> s.tvs.none { it.host == f.host } }.forEach { f ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(f.name); Text(f.host, style = MaterialTheme.typography.bodySmall) }
                    TextButton({ edit { it.copy(tvs = it.tvs + f, activeTv = it.tvs.size) } }) { Text(stringResource(R.string.tv_add_found)) }
                }
            }
            Text(stringResource(R.string.wifi_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Section(stringResource(R.string.set_mode)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ControlMode.entries.forEach { m ->
                    FilterChip(selected = s.mode == m, onClick = { edit { it.copy(mode = m) } }, label = { Text(modeLabel(m)) })
                }
            }
        }

        Section(stringResource(R.string.set_ir)) {
            Text(stringResource(if (ctl.ir.available()) R.string.ir_available else R.string.ir_missing))
            OutlinedButton({ showIr = true }) { Text(stringResource(R.string.ir_profile)) }
        }

        Section(stringResource(R.string.set_bt)) {
            Text(stringResource(R.string.bt_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FilledTonalButton({
                if (Build.VERSION.SDK_INT >= 31) btPerm.launch(Manifest.permission.BLUETOOTH_CONNECT) else startBt()
            }) { Text(stringResource(R.string.bt_start)) }
            if (btInfo.isNotEmpty()) Text(btInfo, style = MaterialTheme.typography.bodySmall)
            bonded.forEach { (name, addr) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(name, Modifier.weight(1f))
                    TextButton({ if (!ctl.bt.connect(addr)) a.message(ctx.getString(R.string.err_bt_nohost)) }) { Text(stringResource(R.string.bt_connect)) }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var ip by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(stringResource(R.string.tv_add)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.tv_name)) }, singleLine = true)
                    OutlinedTextField(ip, { ip = it }, label = { Text(stringResource(R.string.tv_ip)) }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(enabled = ip.isNotBlank(), onClick = {
                    edit { it.copy(tvs = it.tvs + Tv(name.ifBlank { "Philips TV" }, ip.trim()), activeTv = it.tvs.size) }
                    showAdd = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton({ showAdd = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    pairTv?.let { tv -> PairDialog(tv, ctl) { pairTv = null } }

    if (showIr) IrDialog(ctl, s, onClose = { showIr = false }) { codes, addr, freq ->
        edit { it.copy(irCodes = codes, irAddr = addr, irFreq = freq) }
        showIr = false
    }
}

@Composable
private fun PairDialog(tv: Tv, ctl: RemoteController, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(0) }   // 0 ожидание, 1 ввод кода, 2 готово, 3 ошибка
    var code by remember { mutableStateOf("") }
    val pairing = remember { TvPairing(tv.host) }
    LaunchedEffect(Unit) { step = if (pairing.begin()) 1 else 3 }
    DisposableEffect(Unit) { onDispose { pairing.close() } }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.tv_pair) + ": " + tv.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (step) {
                    0 -> { CircularProgressIndicator(); Text(stringResource(R.string.tv_pair_starting)) }
                    1 -> {
                        Text(stringResource(R.string.tv_pair_enter))
                        OutlinedTextField(code, { code = it.uppercase().take(6) }, label = { Text(stringResource(R.string.tv_pair_code)) }, singleLine = true)
                    }
                    2 -> Text(stringResource(R.string.tv_pair_ok))
                    else -> Text(stringResource(R.string.tv_pair_fail))
                }
            }
        },
        confirmButton = {
            if (step == 1) TextButton(enabled = code.length == 6, onClick = {
                scope.launch {
                    step = 0
                    val ok = pairing.finish(code)
                    if (ok) ctl.wifi.close()
                    step = if (ok) 2 else 3
                }
            }) { Text(stringResource(R.string.ok)) }
            else TextButton(onClose) { Text(stringResource(R.string.close)) }
        },
    )
}

@Composable
private fun IrDialog(
    ctl: RemoteController, s: UiSettings, onClose: () -> Unit,
    onSave: (Map<String, Int>, Int, Int) -> Unit,
) {
    val keys = IrProfile.defaults.keys.toList()
    val texts = remember {
        mutableStateMapOf<String, String>().apply {
            keys.forEach { put(it.name, "%02X".format(s.irCodes[it.name] ?: IrProfile.defaults[it]!!)) }
        }
    }
    var addr by remember { mutableStateOf("%02X".format(s.irAddr)) }
    var freq by remember { mutableStateOf(s.irFreq.toString()) }
    val ctx = LocalContext.current
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.ir_profile)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.ir_profile_note), style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(addr, { addr = it.uppercase().take(2) }, Modifier.weight(1f), label = { Text(stringResource(R.string.ir_addr)) }, singleLine = true)
                    OutlinedTextField(freq, { freq = it.filter(Char::isDigit).take(6) }, Modifier.weight(1f), label = { Text(stringResource(R.string.ir_freq)) }, singleLine = true)
                }
                keys.forEach { k ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(k.name, Modifier.weight(1f))
                        OutlinedTextField(texts[k.name] ?: "", { texts[k.name] = it.uppercase().take(2) }, Modifier.width(80.dp), singleLine = true)
                        TextButton({
                            val c = texts[k.name]?.toIntOrNull(16) ?: return@TextButton
                            ctl.ir.sendCode(c, addr.toIntOrNull(16) ?: 0, freq.toIntOrNull() ?: 36000)
                                ?.let { Toast(ctx, it) }
                        }) { Text(stringResource(R.string.ir_test)) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton({
                val map = keys.mapNotNull { k -> texts[k.name]?.toIntOrNull(16)?.let { k.name to it } }.toMap()
                onSave(map, addr.toIntOrNull(16) ?: 0, freq.toIntOrNull() ?: 36000)
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClose) { Text(stringResource(R.string.cancel)) } },
    )
}

private fun Toast(ctx: android.content.Context, res: Int) {
    android.widget.Toast.makeText(ctx, res, android.widget.Toast.LENGTH_SHORT).show()
}
