package dev.personal.dearme

import android.app.Application
import android.content.Context
import dev.personal.dearme.data.AppDatabase
import dev.personal.dearme.data.Prefs
import dev.personal.dearme.data.RepoEffects
import dev.personal.dearme.data.Repository
import dev.personal.dearme.notify.FocusController
import dev.personal.dearme.notify.Notifier
import dev.personal.dearme.notify.ReminderScheduler
import dev.personal.dearme.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Simple service locator: one instance of each dependency for the whole app. */
class AppGraph(context: Context) {
    private val app = context.applicationContext
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val db: AppDatabase = AppDatabase.build(app)
    val prefs = Prefs(app)
    val reminders = ReminderScheduler(app, prefs)
    val repository: Repository = Repository(db, object : RepoEffects {
        override suspend fun habitsChanged() {
            reminders.rescheduleAll(repository.allHabits())
            WidgetUpdater.update(app)
        }
        override suspend fun progressChanged() {
            WidgetUpdater.update(app)
        }
    })
    val focus = FocusController(app, prefs, repository, scope)
}

class DearMeApp : Application() {
    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
        Notifier.createChannels(this)
        graph.scope.launch {
            graph.reminders.rescheduleAll(graph.repository.allHabits())
        }
    }
}

val Context.graph: AppGraph get() = (applicationContext as DearMeApp).graph
