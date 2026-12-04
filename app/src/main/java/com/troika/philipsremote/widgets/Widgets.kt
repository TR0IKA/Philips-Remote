package com.troika.philipsremote.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.troika.philipsremote.App
import com.troika.philipsremote.R
import com.troika.philipsremote.remote.RKey
import kotlinx.coroutines.launch

private const val ACTION = "com.troika.philipsremote.KEY"

private fun keyIntent(ctx: Context, key: RKey): PendingIntent = PendingIntent.getBroadcast(
    ctx, key.ordinal,
    Intent(ctx, KeyReceiver::class.java).setAction(ACTION).putExtra("key", key.name),
    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
)

abstract class BaseWidget(private val layout: Int, private val map: Map<Int, RKey>) : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        for (id in ids) {
            val rv = RemoteViews(ctx.packageName, layout)
            map.forEach { (viewId, key) -> rv.setOnClickPendingIntent(viewId, keyIntent(ctx, key)) }
            mgr.updateAppWidget(id, rv)
        }
    }
}

class MiniWidget : BaseWidget(
    R.layout.widget_mini,
    mapOf(
        R.id.w_up to RKey.UP, R.id.w_down to RKey.DOWN, R.id.w_left to RKey.LEFT,
        R.id.w_right to RKey.RIGHT, R.id.w_ok to RKey.OK, R.id.w_back to RKey.BACK, R.id.w_home to RKey.HOME,
    ),
)

class VolumeWidget : BaseWidget(
    R.layout.widget_volume,
    mapOf(R.id.w_vdown to RKey.VOL_DOWN, R.id.w_mute to RKey.MUTE, R.id.w_vup to RKey.VOL_UP),
)

class QuickWidget : BaseWidget(
    R.layout.widget_quick,
    mapOf(
        R.id.w_power to RKey.POWER, R.id.w_qmute to RKey.MUTE, R.id.w_qhome to RKey.HOME,
        R.id.w_qback to RKey.BACK, R.id.w_input to RKey.INPUT,
    ),
)

/** Отправляет команду без открытия приложения, используя текущий режим и ТВ из настроек. */
class KeyReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val key = intent.getStringExtra("key")?.let { runCatching { RKey.valueOf(it) }.getOrNull() } ?: return
        val app = ctx.applicationContext as App
        val pending = goAsync()
        app.appScope.launch {
            try { app.controller.press(key) } finally { pending.finish() }
        }
    }
}
