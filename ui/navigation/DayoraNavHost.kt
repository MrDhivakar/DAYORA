package online.dhiva404.dayora.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import online.dhiva404.dayora.core.AppContainer
import online.dhiva404.dayora.features.onboarding.OnboardingScreen
import online.dhiva404.dayora.features.lock.LockScreen
import online.dhiva404.dayora.features.home.HomeScreen
import online.dhiva404.dayora.features.diary.DiaryListScreen
import online.dhiva404.dayora.features.diary.EntryEditorScreen
import online.dhiva404.dayora.features.mood.MoodScreen
import online.dhiva404.dayora.features.calendar.CalendarScreen
import online.dhiva404.dayora.features.onthisday.OnThisDayScreen
import online.dhiva404.dayora.features.timeline.TimelineScreen
import online.dhiva404.dayora.features.export.ExportScreen
import online.dhiva404.dayora.features.backup.RestoreScreen
import online.dhiva404.dayora.features.settings.SettingsScreen

@Composable
fun DayoraNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val onboardingComplete by container.securityPreferences.onboardingComplete.collectAsState(initial = false)
    val isLocked by container.lockManager.isLocked.collectAsState()

    val startDestination = when {
        !onboardingComplete -> "onboarding"
        isLocked -> "lock"
        else -> "home"
    }

    NavHost(navController = navController, startDestination = startDestination) {
        composable("onboarding") {
            OnboardingScreen(container) {
                container.lockManager.unlock()
                navController.navigate("home") { popUpTo("onboarding") { inclusive = true } }
            }
        }
        composable("lock") {
            LockScreen(container) {
                navController.navigate("home") { popUpTo("lock") { inclusive = true } }
            }
        }
        composable("home") {
            HomeScreen(container, navController)
        }
        composable("diary") { DiaryListScreen(container, navController) }
        composable("editor?entryId={entryId}") { backStackEntry ->
            EntryEditorScreen(container, navController, backStackEntry.arguments?.getString("entryId"))
        }
        composable("mood") { MoodScreen(container) }
        composable("calendar") { CalendarScreen(container, navController) }
        composable("onthisday") { OnThisDayScreen(container) }
        composable("timeline") { TimelineScreen(container, navController) }
        composable("export") { ExportScreen(container) }
        composable("restore") { RestoreScreen(container) }
        composable("settings") { SettingsScreen(container, navController) }
    }
}