package dev.personal.dearme.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.personal.dearme.data.Habit
import dev.personal.dearme.ui.screens.ArticleScreen
import dev.personal.dearme.ui.screens.ExploreScreen
import dev.personal.dearme.ui.screens.FocusScreen
import dev.personal.dearme.ui.screens.HabitDetailScreen
import dev.personal.dearme.ui.screens.HabitEditorScreen
import dev.personal.dearme.ui.screens.IdeaPickerScreen
import dev.personal.dearme.ui.screens.JournalEntryScreen
import dev.personal.dearme.ui.screens.JournalScreen
import dev.personal.dearme.ui.screens.ManageHabitsScreen
import dev.personal.dearme.ui.screens.OnboardingScreen
import dev.personal.dearme.ui.screens.RoutineDetailScreen
import dev.personal.dearme.ui.screens.SettingsScreen
import dev.personal.dearme.ui.screens.StatsScreen
import dev.personal.dearme.ui.screens.TodayScreen
import java.time.LocalDate

/** All navigation actions in one place so screens stay simple. */
class Nav(private val nc: NavHostController, private val vm: AppViewModel) {
    fun back() { nc.popBackStack() }
    fun backToToday() { nc.popBackStack("today", inclusive = false) }
    fun tab(route: String) = nc.navigate(route) {
        popUpTo(nc.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
    fun explore() = tab("explore")
    fun ideas() = nc.navigate("ideas")
    fun editor(habitId: Long, idea: Int = -1, name: String = "", task: Boolean = false, day: Long = LocalDate.now().toEpochDay()) =
        nc.navigate("editor?habitId=$habitId&idea=$idea&name=${android.net.Uri.encode(name)}&task=$task&day=$day")
    fun habit(id: Long) = nc.navigate("habit/$id")
    fun routine(id: String) = nc.navigate("routine/$id")
    fun article(id: String) = nc.navigate("article/$id")
    fun journalEntry(day: Long, mood: Int) = nc.navigate("journalEntry/$day?mood=$mood")
    fun settings() = nc.navigate("settings")
    fun manage() = nc.navigate("manage")
    fun quiz() = nc.navigate("quiz")
    fun focusFor(h: Habit) { vm.focusSelect(h.id, h.name); tab("focus") }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("today", "Today", Icons.Default.CheckCircle),
    Tab("explore", "Explore", Icons.Default.Explore),
    Tab("focus", "Focus", Icons.Default.Timer),
    Tab("journal", "Journal", Icons.Default.AutoStories),
    Tab("stats", "Progress", Icons.Default.Insights),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(vm: AppViewModel, startRoute: String?, onRouteConsumed: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    if (!settings.onboarded) {
        OnboardingScreen(vm) {}
        return
    }
    val nc = rememberNavController()
    val nav = Nav(nc, vm)
    val entry by nc.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    LaunchedEffect(startRoute) {
        if (startRoute != null && tabs.any { it.route == startRoute }) { nav.tab(startRoute); onRouteConsumed() }
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (tabs.any { it.route == route }) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    tabs.forEach { t ->
                        NavigationBarItem(
                            selected = route == t.route,
                            onClick = { nav.tab(t.route) },
                            icon = { Icon(t.icon, contentDescription = null) },
                            label = { Text(t.label) },
                            modifier = Modifier.testTag("tab_${t.route}"),
                        )
                    }
                }
            }
        },
    ) { pad ->
        NavHost(nc, startDestination = "today", modifier = Modifier.padding(pad)) {
            composable("today") { Box(Modifier.statusBarsPadding()) { TodayScreen(vm, nav) } }
            composable("explore") { Box(Modifier.statusBarsPadding()) { ExploreScreen(vm, nav) } }
            composable("focus") { Box(Modifier.statusBarsPadding()) { FocusScreen(vm) } }
            composable("journal") { Box(Modifier.statusBarsPadding()) { JournalScreen(vm, nav) } }
            composable("stats") { Box(Modifier.statusBarsPadding()) { StatsScreen(vm, nav) } }
            composable("ideas") { IdeaPickerScreen(nav) }
            composable(
                "editor?habitId={habitId}&idea={idea}&name={name}&task={task}&day={day}",
                arguments = listOf(
                    navArgument("habitId") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("idea") { type = NavType.IntType; defaultValue = -1 },
                    navArgument("name") { type = NavType.StringType; defaultValue = "" },
                    navArgument("task") { type = NavType.BoolType; defaultValue = false },
                    navArgument("day") { type = NavType.LongType; defaultValue = 0L },
                ),
            ) { e ->
                val a = e.arguments!!
                HabitEditorScreen(
                    vm, nav, a.getLong("habitId"), a.getInt("idea"), a.getString("name").orEmpty(), a.getBoolean("task"),
                    a.getLong("day").takeIf { it != 0L } ?: LocalDate.now().toEpochDay(),
                )
            }
            composable("habit/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                HabitDetailScreen(vm, nav, e.arguments!!.getLong("id"))
            }
            composable("routine/{id}") { e -> RoutineDetailScreen(vm, nav, e.arguments!!.getString("id")!!) }
            composable("article/{id}") { e -> ArticleScreen(nav, e.arguments!!.getString("id")!!) }
            composable(
                "journalEntry/{day}?mood={mood}",
                arguments = listOf(navArgument("day") { type = NavType.LongType }, navArgument("mood") { type = NavType.IntType; defaultValue = 0 }),
            ) { e -> JournalEntryScreen(vm, nav, e.arguments!!.getLong("day"), e.arguments!!.getInt("mood")) }
            composable("settings") { SettingsScreen(vm, nav) }
            composable("manage") { ManageHabitsScreen(vm, nav) }
            composable("quiz") { OnboardingScreen(vm, quizOnly = true) { nav.backToToday() } }
        }
    }
}
