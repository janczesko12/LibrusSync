package pl.novydev.librussync

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object SyncEngine {
    fun syncProfile(context: Context, profile: String): ResultSummary {
        val login = AgendaStore.login(context, profile) ?: return ResultSummary(false, "Brak loginu dla ${AgendaStore.profileName(context, profile)}", 0)
        val password = AgendaStore.password(context, profile) ?: return ResultSummary(false, "Brak hasła do konta", 0)
        return try {
            val events = LibrusApi().fetchAssessments(login, password)
            val changed = AgendaStore.saveEvents(context, profile, events)
            val name = AgendaStore.profileName(context, profile)
            changed.take(5).forEach { event ->
                Notifications.show(context, "Nowa lub zmieniona praca • $name",
                    "${event.title} • ${event.countdown} • ${event.dateLabel}", (profile + event.id).hashCode())
            }
            ReminderScheduler.schedule(context, profile, events)
            AgendaStore.markSyncError(context, profile, "")
            UpcomingWidget.refresh(context)
            ResultSummary(true, "Zsynchronizowano ${events.size} prac", events.size)
        } catch (error: Exception) {
            val message = error.message ?: "Nieznany błąd synchronizacji"
            AgendaStore.markSyncError(context, profile, message)
            ResultSummary(false, message, 0)
        }
    }
    fun syncAll(context: Context): Boolean {
        val connected = listOf("janek", "franek").filter { AgendaStore.isConnected(context, it) }
        if (connected.isEmpty()) return false
        val results = connected.map { syncProfile(context, it).success }
        return results.all { it }
    }
}

data class ResultSummary(val success: Boolean, val message: String, val count: Int)

object ReminderScheduler {
    private val reminderDays = listOf(7, 2)

    fun schedule(context: Context, profile: String, events: List<SchoolEvent>) {
        val workManager = WorkManager.getInstance(context)
        val reminderTag = "reminders_$profile"
        val now = System.currentTimeMillis()

        events.filter { it.isUpcoming }.forEach { event ->
            reminderDays.forEach reminderLoop@{ daysBefore ->
                val trigger = if (event.isAllDay) {
                    // Librus często zapisuje pracę tylko jako datę, bez godziny.
                    // W takim przypadku przypomnienie ustaw na 08:00 danego dnia.
                    val zone = ZoneId.systemDefault()
                    val today = LocalDate.now(zone)
                    val dueDate = Instant.ofEpochMilli(event.timestamp).atZone(zone).toLocalDate()
                    val reminderDate = dueDate.minusDays(daysBefore.toLong())
                    if (reminderDate.isBefore(today)) {
                        null
                    } else {
                        val morning = reminderDate.atTime(LocalTime.of(8, 0))
                            .atZone(zone).toInstant().toEpochMilli()
                        maxOf(morning, now + 60_000L)
                    }
                } else {
                    event.timestamp - TimeUnit.DAYS.toMillis(daysBefore.toLong())
                }
                // Nie wysyłaj zaległych przypomnień. Jeśli pracę dodano w dniu
                // przypomnienia po 08:00, przypomnienie zostanie wysłane zaraz po synchronizacji.
                if (trigger == null || trigger <= now + 60_000L) return@reminderLoop

                val data = Data.Builder()
                    .putString("profile", profile)
                    .putString("event_id", event.id)
                    .putString("title", event.title)
                    .putLong("timestamp", event.timestamp)
                    .putInt("days_before", daysBefore)
                    .build()

                val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                    .setInputData(data)
                    .addTag(reminderTag)
                    .setInitialDelay(trigger - now, TimeUnit.MILLISECONDS)
                    .build()

                val uniqueName = "reminder_${profile}_${event.id.hashCode()}_${event.timestamp}_${daysBefore}d"
                workManager.enqueueUniqueWork(uniqueName, ExistingWorkPolicy.KEEP, request)
            }
        }
    }
}
