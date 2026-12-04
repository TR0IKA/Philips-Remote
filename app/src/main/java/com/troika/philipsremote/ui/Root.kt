package com.troika.philipsremote.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.troika.philipsremote.R
import com.troika.philipsremote.data.ControlMode
import com.troika.philipsremote.data.Settings
import com.troika.philipsremote.remote.RemoteController
import kotlinx.coroutines.launch

private data class Tab(val icon: ImageVector, val label: Int)

private val tabs = listOf(
    Tab(Icons.Filled.SettingsRemote, R.string.tab_remote),
    Tab(Icons.Filled.Keyboard, R.string.tab_keyboard),
    Tab(Icons.Filled.Bolt, R.string.tab_shortcuts),
    Tab(Icons.Filled.Apps, R.string.tab_apps),
    Tab(Icons.Filled.Settings, R.string.tab_settings),
)

@Composable
fun AppRoot(ctl: RemoteController, settings: Settings) {
    val sn by settings.flow.collectAsState(initial = null)
    val s = sn
    if (s == null) { Box(Modifier.fillMaxSize()); return }

    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }
    val a = remember { Actions(ctl, scope, snack) }
    val st by ctl.status.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val onMode = { m: ControlMode -> scope.launch { settings.edit { it.copy(mode = m) } }; Unit }

    AppTheme(s) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snack) },
            bottomBar = {
                if (s.design == 1) ClassicBar(tab) { tab = it }
                else NavigationBar {
                    tabs.forEachIndexed { i, t ->
                        NavigationBarItem(selected = tab == i, onClick = { tab = i }, icon = { Icon(t.icon, null) }, label = { Text(stringResource(t.label)) })
                    }
                }
            },
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize()) {
                Crossfade(tab, label = "tab") { t ->
                    when (t) {
                        0 -> if (s.design == 1) ClassicRemote(s, st, a, onMode) else M3Remote(s, st, a, onMode)
                        1 -> KeyboardScreen(s, a) { l -> scope.launch { settings.edit { it.copy(kbLang = l) } } }
                        2 -> ShortcutsScreen(s, a) { f -> scope.launch { settings.edit { it.copy(shortcuts = f(it.shortcuts)) } } }
                        3 -> AppsScreen(s, a) { f -> scope.launch { settings.edit { it.copy(apps = f(it.apps)) } } }
                        else -> SettingsScreen(ctl, settings, s, a)
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassicBar(sel: Int, onSel: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Color(0xFF0F0F11)).navigationBarsPadding().height(58.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEachIndexed { i, t ->
            val c = if (sel == i) MaterialTheme.colorScheme.primary else Color(0xFF7A7A82)
            Column(Modifier.weight(1f).fillMaxHeight().clickable { onSel(i) }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(t.icon, null, tint = c)
                Text(stringResource(t.label), color = c, fontSize = 10.sp, maxLines = 1)
            }
        }
    }
}
