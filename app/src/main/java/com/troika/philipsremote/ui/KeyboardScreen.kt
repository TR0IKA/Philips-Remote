package com.troika.philipsremote.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.troika.philipsremote.R
import com.troika.philipsremote.data.UiSettings
import com.troika.philipsremote.remote.RKey
import com.troika.philipsremote.voice.VoiceInput
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Раскладки. Чтобы добавить язык — добавьте строку в [letters]. */
object KbLayouts {
    val letters: LinkedHashMap<String, List<String>> = linkedMapOf(
        "ru" to listOf("йцукенгшщзхъ", "фывапролджэ", "ячсмитьбю"),
        "en" to listOf("qwertyuiop", "asdfghjkl", "zxcvbnm"),
    )
    val symbols = listOf("1234567890", "-/:;()&@\"#", ".,?!'+=_*%")
}

@Composable
fun KeyboardScreen(s: UiSettings, a: Actions, onLang: (String) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by rememberSaveable { mutableStateOf("") }
    var listening by remember { mutableStateOf(false) }
    var symbols by rememberSaveable { mutableStateOf(false) }
    var shift by rememberSaveable { mutableStateOf(false) }
    val errText = stringResource(R.string.kb_voice_error)

    val voice = remember {
        VoiceInput(ctx, { t, _ -> text = t }, { listening = it }, { a.message(errText) })
    }
    DisposableEffect(Unit) { onDispose { voice.stop() } }

    val micPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) voice.start(s.kbLang) else a.message(ctx.getString(R.string.kb_voice_perm))
    }
    fun toggleMic() {
        if (listening) { voice.stop(); return }
        if (!voice.available()) { a.message(ctx.getString(R.string.kb_voice_unavailable)); return }
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
            voice.start(s.kbLang)
        else micPerm.launch(Manifest.permission.RECORD_AUDIO)
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            value = text, onValueChange = { text = it }, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.kb_hint)) },
            supportingText = if (listening) ({ Text(stringResource(R.string.kb_voice_listening)) }) else null,
            trailingIcon = {
                Row {
                    IconButton(onClick = { toggleMic() }) {
                        Icon(Icons.Filled.Mic, null, tint = if (listening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { if (text.isNotEmpty()) { a.text(text); text = "" } }) {
                        Icon(Icons.AutoMirrored.Filled.Send, null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            },
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            KbLayouts.letters.keys.forEach { l ->
                FilterChip(selected = s.kbLang == l, onClick = { onLang(l) }, label = { Text(l.uppercase()) })
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = {
                scope.launch { repeat(40) { a.ctl.press(RKey.DEL); delay(40) } }
            }) { Text(stringResource(R.string.kb_clear)) }
        }

        val rows = if (symbols) KbLayouts.symbols else KbLayouts.letters[s.kbLang] ?: KbLayouts.letters.values.first()
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { ch ->
                    val shown = if (shift && !symbols) ch.uppercaseChar() else ch
                    FilledTonalButton(
                        onClick = { a.text(shown.toString()); shift = false },
                        modifier = Modifier.weight(1f).height(48.dp), contentPadding = PaddingValues(0.dp),
                    ) { Text(shown.toString(), fontSize = 18.sp) }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            FilledTonalButton({ symbols = !symbols }, Modifier.weight(1.3f).height(48.dp), contentPadding = PaddingValues(0.dp)) {
                Text(stringResource(if (symbols) R.string.kb_letters else R.string.kb_symbols))
            }
            FilledTonalButton(
                { shift = !shift }, Modifier.weight(1f).height(48.dp), contentPadding = PaddingValues(0.dp),
                colors = if (shift) ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) else ButtonDefaults.filledTonalButtonColors(),
            ) { Icon(Icons.Filled.ArrowUpward, null) }
            FilledTonalButton({ a.text(" ") }, Modifier.weight(3f).height(48.dp)) { Text("space") }
            FilledTonalButton({ a.press(RKey.DEL) }, Modifier.weight(1f).height(48.dp), contentPadding = PaddingValues(0.dp)) {
                Icon(Icons.AutoMirrored.Filled.Backspace, null)
            }
            FilledTonalButton({ a.press(RKey.ENTER) }, Modifier.weight(1f).height(48.dp), contentPadding = PaddingValues(0.dp)) {
                Icon(Icons.AutoMirrored.Filled.KeyboardReturn, null)
            }
        }
    }
}
