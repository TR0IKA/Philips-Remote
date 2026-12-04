package com.troika.philipsremote.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.troika.philipsremote.R
import com.troika.philipsremote.data.Shortcut
import com.troika.philipsremote.data.UiSettings
import com.troika.philipsremote.remote.RKey

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ShortcutsScreen(s: UiSettings, a: Actions, onChange: ((List<Shortcut>) -> List<Shortcut>) -> Unit) {
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Shortcut?>(null) }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3), modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(s.shortcuts, key = { it.id }) { sc ->
            val icon = if (sc.kind == "KEY") runCatching { RKey.valueOf(sc.value).icon() }.getOrNull() ?: Icons.Filled.Bolt
            else Icons.Filled.PlayCircle
            ElevatedCard(
                Modifier.fillMaxWidth().height(96.dp).combinedClickable(
                    onClick = {
                        if (sc.kind == "KEY") runCatching { RKey.valueOf(sc.value) }.getOrNull()?.let { a.press(it) }
                        else a.link(sc.value)
                    },
                    onLongClick = { deleting = sc },
                ),
            ) {
                Column(Modifier.fillMaxSize().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(6.dp))
                    Text(sc.title, maxLines = 2, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        item {
            OutlinedCard(Modifier.fillMaxWidth().height(96.dp).combinedClickable(onClick = { adding = true })) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(Icons.Filled.Add, null) }
            }
        }
    }

    if (adding) AddShortcutDialog(
        onDismiss = { adding = false },
        onSave = { sc -> onChange { it + sc }; adding = false },
    )
    deleting?.let { d ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.delete_q, d.title)) },
            confirmButton = { TextButton({ onChange { l -> l.filter { it.id != d.id } }; deleting = null }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton({ deleting = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
fun AddShortcutDialog(onDismiss: () -> Unit, onSave: (Shortcut) -> Unit) {
    var title by remember { mutableStateOf("") }
    var link by remember { mutableStateOf(false) }
    var value by remember { mutableStateOf("") }
    var key by remember { mutableStateOf(RKey.HOME) }
    var menu by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.sc_add)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text(stringResource(R.string.sc_title)) }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(!link, { link = false }, { Text(stringResource(R.string.sc_kind_key)) })
                    FilterChip(link, { link = true }, { Text(stringResource(R.string.sc_kind_link)) })
                }
                if (link) OutlinedTextField(value, { value = it }, label = { Text(stringResource(R.string.sc_value_link)) }, singleLine = true)
                else Box {
                    OutlinedButton({ menu = true }) { Text(key.name) }
                    DropdownMenu(menu, { menu = false }) {
                        RKey.entries.forEach { k -> DropdownMenuItem({ Text(k.name) }, { key = k; menu = false }) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() && (!link || value.isNotBlank()),
                onClick = { onSave(Shortcut(System.currentTimeMillis().toString(), title.trim(), if (link) "LINK" else "KEY", if (link) value.trim() else key.name)) },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
