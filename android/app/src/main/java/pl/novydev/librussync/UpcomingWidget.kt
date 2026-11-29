package pl.novydev.librussync

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.RemoteViews

open class UpcomingWidget : AppWidgetProvider() {
    open val widgetLayoutResource: Int = R.layout.widget_upcoming

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_NEXT || intent.action == ACTION_PREVIOUS) {
            val prefs = context.getSharedPreferences("librussync", Context.MODE_PRIVATE)
            val current = prefs.getString("active_profile", "janek") ?: "janek"
            val next = if (current == "janek") "franek" else "janek"
            prefs.edit().putString("active_profile", next).apply()
            refresh(context)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateOne(context, manager, it) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        updateOne(context, manager, appWidgetId)
    }

    private fun updateOne(context: Context, manager: AppWidgetManager, id: Int) {
        val profile = context.getSharedPreferences("librussync", Context.MODE_PRIVATE)
            .getString("active_profile", "janek") ?: "janek"
        val views = RemoteViews(context.packageName, widgetLayoutResource)
        views.setTextViewText(R.id.widget_student, AgendaStore.profileName(context, profile))

        val previous = PendingIntent.getBroadcast(
            context,
            id * 10 + 1,
            Intent(context, UpcomingWidget::class.java).setAction(ACTION_PREVIOUS),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val next = PendingIntent.getBroadcast(
            context,
            id * 10 + 2,
            Intent(context, UpcomingWidget::class.java).setAction(ACTION_NEXT),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_previous, previous)
        views.setOnClickPendingIntent(R.id.widget_next, next)

        val adapterIntent = Intent(context, HomeworkWidgetService::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            data = Uri.parse("librussync://widget/$id")
        }
        views.setRemoteAdapter(R.id.widget_events_list, adapterIntent)
        views.setEmptyView(R.id.widget_events_list, R.id.widget_empty)

        val open = PendingIntent.getActivity(
            context,
            id,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, open)
        manager.updateAppWidget(id, views)
        manager.notifyAppWidgetViewDataChanged(id, R.id.widget_events_list)
    }

    companion object {
        const val ACTION_NEXT = "pl.novydev.librussync.WIDGET_NEXT"
        const val ACTION_PREVIOUS = "pl.novydev.librussync.WIDGET_PREVIOUS"

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val providers = listOf(
                UpcomingWidget::class.java,
                UpcomingWidget2x1::class.java,
                UpcomingWidget2x2::class.java
            )
            providers.forEach { provider ->
                val ids = manager.getAppWidgetIds(ComponentName(context, provider))
                if (ids.isNotEmpty()) {
                    val intent = Intent(context, provider).apply {
                        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                    }
                    context.sendBroadcast(intent)
                    manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_events_list)
                }
            }
        }
    }
}

class UpcomingWidget2x1 : UpcomingWidget() {
    override val widgetLayoutResource: Int = R.layout.widget_upcoming_2x1
}

class UpcomingWidget2x2 : UpcomingWidget() {
    override val widgetLayoutResource: Int = R.layout.widget_upcoming_2x2
}
