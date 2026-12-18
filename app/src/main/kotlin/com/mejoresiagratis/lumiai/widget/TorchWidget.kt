package com.mejoresiagratis.lumiai.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.mejoresiagratis.lumiai.R
import com.mejoresiagratis.lumiai.core.torch.TorchController
import com.mejoresiagratis.lumiai.data.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Widget de un toque para la linterna. RemoteViews clásico: sin dependencias extra y con el mismo
 * aspecto en todos los launchers (One UI incluido). El estado lo empuja LumiApp desde TorchCallback.
 */
@AndroidEntryPoint
class TorchWidget : AppWidgetProvider() {
    @Inject lateinit var torch: TorchController
    @Inject lateinit var settings: SettingsRepository

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        render(context, torch.state.value.isOn, manager, ids)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action != ACTION_TOGGLE) return
        val pending = goAsync()
        scope.launch {
            try {
                torch.toggle(settings.settings.first().level)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE = "com.mejoresiagratis.lumiai.action.WIDGET_TOGGLE"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

        /** Repinta todos los widgets con el estado real del LED. */
        fun updateAll(context: Context, isOn: Boolean) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, TorchWidget::class.java))
            if (ids.isNotEmpty()) render(context, isOn, manager, ids)
        }

        private fun render(context: Context, isOn: Boolean, manager: AppWidgetManager, ids: IntArray) {
            val toggle = PendingIntent.getBroadcast(
                context, 0,
                Intent(context, TorchWidget::class.java).setAction(ACTION_TOGGLE),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val views = RemoteViews(context.packageName, R.layout.widget_torch).apply {
                setInt(R.id.widget_root, "setBackgroundResource",
                    if (isOn) R.drawable.widget_bg_on else R.drawable.widget_bg_off)
                setTextViewText(R.id.widget_state, context.getString(if (isOn) R.string.torch_on else R.string.torch_off))
                setInt(R.id.widget_icon, "setColorFilter", if (isOn) 0xFF17130A.toInt() else 0xFFFFC04D.toInt())
                setTextColor(R.id.widget_state, if (isOn) 0xFF17130A.toInt() else 0xFFF3E6CF.toInt())
                setContentDescription(R.id.widget_root,
                    context.getString(R.string.torch) + ", " + context.getString(if (isOn) R.string.torch_on else R.string.torch_off))
                setOnClickPendingIntent(R.id.widget_root, toggle)
            }
            manager.updateAppWidget(ids, views)
        }
    }
}
