package com.troika.philipsremote

import android.app.Application
import com.troika.philipsremote.data.Settings
import com.troika.philipsremote.remote.RemoteController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class App : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val settings by lazy { Settings(this) }
    val controller by lazy { RemoteController(this, settings) }
}
