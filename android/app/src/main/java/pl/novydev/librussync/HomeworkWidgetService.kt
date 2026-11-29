package pl.novydev.librussync

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService

class HomeworkWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        HomeworkWidgetFactory(applicationContext)
}

private class HomeworkWidgetFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {
    private var events: List<SchoolEvent> = emptyList()
    private var profile: String = "janek"

    override fun onCreate() = Unit

    override fun onDataSetChanged() {
        profile = context.getSharedPreferences("librussync", Context.MODE_PRIVATE)
            .getString("active_profile", "janek") ?: "janek"
        events = AgendaStore.allEvents(context, profile)
    }

    override fun onDestroy() {
        events = emptyList()
    }

    override fun getCount(): Int = events.size

    override fun getViewAt(position: Int): RemoteViews? {
        val event = events.getOrNull(position) ?: return null
        val subject = event.subject.ifBlank { event.category.ifBlank { "Praca szkolna" } }
        val views = RemoteViews(context.packageName, R.layout.widget_event_item)
        views.setTextViewText(R.id.widget_event_subject, subject)
        views.setTextViewText(R.id.widget_event_detail, event.title)
        views.setTextViewText(R.id.widget_event_meta, "${event.countdown} • ${event.dateLabel}")
        views.setInt(
            R.id.widget_event_card,
            "setBackgroundColor",
            SubjectColors.widgetBackground(subject, profile)
        )
        views.setInt(
            R.id.widget_event_accent,
            "setBackgroundColor",
            SubjectColors.widgetAccent(subject, profile)
        )
        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long =
        events.getOrNull(position)?.let { (it.id + it.timestamp).hashCode().toLong() } ?: position.toLong()

    override fun hasStableIds(): Boolean = true
}
