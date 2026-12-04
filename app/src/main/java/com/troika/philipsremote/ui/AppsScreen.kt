package com.troika.philipsremote.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.troika.philipsremote.R
import com.troika.philipsremote.data.AppEntry
import com.troika.philipsremote.data.UiSettings
import com.troika.philipsremote.remote.RKey

/**
 * Протокол Android TV Remote не отдаёт список установленных приложений и не умеет убивать процессы,
 * поэтому список ведётся вручную (ссылка приложения), а «закрыть» = выход + повторный запуск.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppsScreen(s: UiSettings, a: Actions, onChange: ((List<AppEntry>) -> List<AppEntry>) -> Unit) {
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<AppEntry?>(null) }
    val sorted = s.apps.sortedByDescending { it.fav }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Text(stringResource(R.string.apps_note), Modifier.padding(14.dp), style = MaterialTheme.typography.bodySmall)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton({ a.backOut() }, Modifier.weight(1f)) { Text(stringResource(R.string.apps_back_out)) }
                FilledTonalButton({ a.press(RKey.RECENTS) }, Modifier.weight(1f)) { Text(stringResource(R.string.apps_recents)) }
            }
        }
        items(sorted, key = { it.title + "|" + it.link }) { app ->
            ElevatedCard(Modifier.fillMaxWidth().combinedClickable(onClick = { a.link(app.link) }, onLongClick = { deleting = app })) {
                Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(app.title, style = MaterialTheme.typography.titleMedium)
                        Text(app.link, style = MaterialTheme.typography.bodySmall, maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton({ a.restart(app.link) }) { Icon(Icons.Filled.RestartAlt, stringResource(R.string.apps_restart)) }
                    IconButton({ onChange { l -> l.map { if (it.link == app.link) it.copy(fav = !it.fav) else it } } }) {
                        Icon(if (app.fav) Icons.Filled.Star else Icons.Filled.StarBorder, null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        item { OutlinedButton({ adding = true }, Modifier.fillMaxWidth()) { Icon(Icons.Filled.Add, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.apps_add)) } }
    }

    if (adding) {
        var name by remember { mutableStateOf("") }
        var link by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text(stringResource(R.string.apps_add)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.apps_name)) }, singleLine = true)
                    OutlinedTextField(link, { link = it }, label = { Text(stringResource(R.string.sc_value_link)) }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(enabled = name.isNotBlank() && link.isNotBlank(), onClick = {
                    onChange { it + AppEntry(name.trim(), link.trim(), false) }; adding = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton({ adding = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    deleting?.let { d ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.delete_q, d.title)) },
            confirmButton = { TextButton({ onChange { l -> l.filter { it.link != d.link } }; deleting = null }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton({ deleting = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
