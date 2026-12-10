package online.dhiva404.dayora.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import online.dhiva404.dayora.ui.ads.AdBanner
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.flow.first
import online.dhiva404.dayora.core.AppContainer
import online.dhiva404.dayora.features.backup.RestoreScreen
import online.dhiva404.dayora.features.calendar.CalendarScreen
import online.dhiva404.dayora.features.diary.DiaryListScreen
import online.dhiva404.dayora.features.diary.EntryDetailScreen
import online.dhiva404.dayora.features.diary.EntryEditorScreen
import online.dhiva404.dayora.features.export.ExportScreen
import online.dhiva404.dayora.features.home.HomeScreen
import online.dhiva404.dayora.features.lock.LockScreen
import online.dhiva404.dayora.features.mood.MoodScreen
import online.dhiva404.dayora.features.onboarding.OnboardingScreen
import online.dhiva404.dayora.features.onthisday.OnThisDayScreen
import online.dhiva404.dayora.features.settings.SettingsScreen
import online.dhiva404.dayora.features.timeline.TimelineScreen
import online.dhiva404.dayora.ui.components.LoadingState

object Routes {
    const val ONBOARDING = "onboarding"
    const val LOCK = "lock"
    const val HOME = "home"
    const val DIARY = "diary"
    const val CALENDAR = "calendar"
    const val MOOD = "mood"
    const val ONTHISDAY = "onthisday"
    const val TIMELINE = "timeline"
    const val EXPORT = "export"
    const val RESTORE = "restore"
    const val SETTINGS = "settings"
    const val DETAIL = "entry/{entryId}"
    const val EDITOR_BASE = "editor"
    const val EDITOR = "editor?entryId={entryId}&date={date}"
}

/** Opens the entry editor. No arguments = new entry for today. */
fun NavController.openEditor(entryId: String? = null, date: String? = null) {
    val query = buildList {
        if (entryId != null) add("entryId=$entryId")
        if (date != null) add("date=$date")
    }
    navigate(
        if (query.isEmpty()) Routes.EDITOR_BASE
        else "${Routes.EDITOR_BASE}?${query.joinToString("&")}"
    )
}

/** Opens the read-only preview of a saved entry. */
fun NavController.openEntry(entryId: String) {
    navigate("entry/$entryId")
}

/** Switches between the four bottom-bar tabs while keeping each tab's state. */
fun NavController.navigateTab(route: String) {
    navigate(route) {
        popUpTo(Routes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.HOME, "Home", Icons.Filled.Home),
    Tab(Routes.DIARY, "Diary", Icons.Filled.AutoStories),
    Tab(Routes.CALENDAR, "Calendar", Icons.Filled.CalendarMonth),
    Tab(Routes.MOOD, "Mood", Icons.Filled.EmojiEmotions)
)

@Composable
fun DayoraNavHost(container: AppContainer) {
    val navController = rememberNavController()

    // Decide the start screen once; re-deriving it later would reset the back stack.
    var startRoute by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        val done = container.securityPreferences.onboardingComplete.first()
        startRoute = if (done) Routes.LOCK else Routes.ONBOARDING
    }

    val start = startRoute
    if (start == null) {
        LoadingState()
        return
    }

    val isLocked by container.lockManager.isLocked.collectAsState()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Whenever the app gets locked (background timeout) send the user to the lock screen.
    LaunchedEffect(isLocked, currentRoute) {
        if (isLocked && currentRoute != null &&
            currentRoute != Routes.LOCK && currentRoute != Routes.ONBOARDING
        ) {
            navController.navigate(Routes.LOCK) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    val showBottomBar = tabs.any { it.route == currentRoute }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .wrapContentWidth(Alignment.CenterHorizontally)
                        .widthIn(max = ContentMaxWidth),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AdBanner()
                    FloatingNavBar(
                        currentRoute = currentRoute,
                        onSelect = { navController.navigateTab(it) }
                    )
                }
            }
        }
    ) { inner ->
        // On tablets (e.g. Fire HD) keep content in a readable centred column.
        Box(
            Modifier
                .fillMaxSize()
                .padding(inner),
            contentAlignment = Alignment.TopCenter
        ) {
        NavHost(
            navController = navController,
            startDestination = start,
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = ContentMaxWidth)
                .fillMaxWidth()
        ) {
            composable(Routes.ONBOARDING) {
                OnboardingScreen(container) {
                    container.lockManager.unlock()
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                }
            }
            composable(Routes.LOCK) {
                LockScreen(container) {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LOCK) { inclusive = true }
                    }
                }
            }
            composable(Routes.HOME) { HomeScreen(container, navController) }
            composable(Routes.DIARY) { DiaryListScreen(container, navController) }
            composable(Routes.CALENDAR) { CalendarScreen(container, navController) }
            composable(Routes.MOOD) { MoodScreen(container) }
            composable(
                route = Routes.EDITOR,
                arguments = listOf(
                    navArgument("entryId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("date") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { entry ->
                EntryEditorScreen(
                    container = container,
                    navController = navController,
                    entryId = entry.arguments?.getString("entryId"),
                    initialDate = entry.arguments?.getString("date")
                )
            }
            composable(
                route = Routes.DETAIL,
                arguments = listOf(navArgument("entryId") { type = NavType.StringType })
            ) { entry ->
                EntryDetailScreen(
                    container = container,
                    navController = navController,
                    entryId = entry.arguments?.getString("entryId").orEmpty()
                )
            }
            composable(Routes.ONTHISDAY) { OnThisDayScreen(container, navController) }
            composable(Routes.TIMELINE) { TimelineScreen(container, navController) }
            composable(Routes.EXPORT) { ExportScreen(container, navController) }
            composable(Routes.RESTORE) { RestoreScreen(container, navController) }
            composable(Routes.SETTINGS) { SettingsScreen(container, navController) }
        }
        }
    }
}

/** Widest the app content grows on tablets before it is centred. */
private val ContentMaxWidth = 640.dp

/** Floating pill navigation bar: the selected tab expands into a gold pill with its label. */
@Composable
private fun FloatingNavBar(currentRoute: String?, onSelect: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = scheme.surface,
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, scheme.outlineVariant),
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val selected = currentRoute == tab.route
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (selected) scheme.secondaryContainer else Color.Transparent)
                        .clickable { onSelect(tab.route) }
                        .padding(horizontal = if (selected) 18.dp else 14.dp, vertical = 11.dp)
                        .animateContentSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        tab.icon,
                        contentDescription = tab.label,
                        tint = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant
                    )
                    if (selected) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
    }
}
