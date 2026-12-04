package com.archive2027.ui

import android.animation.ValueAnimator
import androidx.compose.animation.*
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.archive2027.ArchiveViewModel
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.delay

private val sections = linkedMapOf(
    "today" to "Today", "archive" to "Archive", "growth" to "Growth", "rewards" to "Rewards", "yearbook" to "Yearbook"
)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun ArchiveRoot(model: ArchiveViewModel) {
    val archive by model.state.collectAsStateWithLifecycle()
    val loading by model.saving.collectAsStateWithLifecycle()
    val data = archive
    val toast by model.message.collectAsStateWithLifecycle()
    val snack = remember { SnackbarHostState() }
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: "today"
    var today by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            today = LocalDate.now()
            delay(15_000)
        }
    }
    LaunchedEffect(toast) {
        toast?.let {
            snack.showSnackbar(it, withDismissAction = true)
            model.clearMessage()
        }
    }
    val reduced = data?.preferences?.reducedMotion == true || !ValueAnimator.areAnimatorsEnabled()
    CompositionLocalProvider(LocalReduced provides reduced) {
        Scaffold(
            containerColor = Ink,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                Box(Modifier.fillMaxWidth().statusBarsPadding().background(Ink), contentAlignment = Alignment.Center) {
                    Row(Modifier.widthIn(max = 680.dp).fillMaxWidth().padding(horizontal = 14.dp).height(59.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        if (route in sections) {
                            Box(Modifier.padding(start = 8.dp)) {
                                Text("2027", color = White, fontFamily = Manrope, fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-1.25).sp, fontSize = 29.sp)
                            }
                            Spacer(Modifier.width(9.dp))
                            Box(Modifier.size(5.dp).background(Lime, RoundedCornerShape(1.dp)))
                            Spacer(Modifier.weight(1f))
                            if (data != null) IconAction("settings", "Settings", Muted) { nav.navigate("settings") }
                        } else {
                            IconAction("back", "Back") { nav.popBackStack() }
                            Spacer(Modifier.width(1.dp))
                            Label(when {
                                route.startsWith("stamp/") -> "DAILY STAMP"
                                route.startsWith("jar/") -> "MOOD JAR"
                                route.startsWith("report/") -> "MONTHLY REPORT"
                                else -> "SETTINGS"
                            }, White)
                        }
                    }
                }
            },
            bottomBar = { if (route in sections && data != null) NavigationBar(route, nav) },
            snackbarHost = { SnackbarHost(snack) }
        ) { inner ->
            if (data == null) {
                Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
                    if (loading) CircularProgressIndicator(Modifier.size(24.dp), color = Lime, strokeWidth = 2.dp)
                    else Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Body("The archive couldn’t open.")
                        Action("Try again", { model.reload() })
                    }
                }
            } else {
                val curve = CubicBezierEasing(.22f, 1f, .36f, 1f)
                SharedTransitionLayout(Modifier.padding(inner).fillMaxSize()) {
                    val shared = this
                    NavHost(nav, "today",
                        enterTransition = {
                            if (reduced) EnterTransition.None
                            else fadeIn(tween(145)) + slideInHorizontally(tween(265, easing = curve)) { it / 13 }
                        },
                        exitTransition = { if (reduced) ExitTransition.None else fadeOut(tween(140)) },
                        popEnterTransition = {
                            if (reduced) EnterTransition.None
                            else fadeIn(tween(145)) + slideInHorizontally(tween(235, easing = curve)) { -it / 22 }
                        },
                        popExitTransition = { if (reduced) ExitTransition.None else fadeOut(tween(140)) }
                    ) {
                        composable("today") {
                            CompositionLocalProvider(LocalShared provides shared, LocalEntry provides this) {
                                TodayScreen(data, model, today,
                                    openStamp = { nav.navigate("stamp/$it") },
                                    openJar = { nav.navigate("jar/$it") },
                                    openGrowth = { nav.section("growth") })
                            }
                        }
                        composable("archive") {
                            CompositionLocalProvider(LocalShared provides shared, LocalEntry provides this) {
                                ArchiveScreen(data, model.photos, today, { nav.navigate("stamp/$it") },
                                    { nav.navigate("report/$it") })
                            }
                        }
                        composable("growth") { GrowthScreen(data, model, today) }
                        composable("rewards") { RewardsScreen(data, model, today) }
                        composable("yearbook") {
                            CompositionLocalProvider(LocalShared provides shared, LocalEntry provides this) {
                                YearbookScreen(data, model.photos, today, { nav.navigate("report/$it") },
                                    { nav.navigate("stamp/$it") }, { nav.section("archive") })
                            }
                        }
                        composable("stamp/{date}", arguments = listOf(navArgument("date") { type = NavType.StringType })) { stack ->
                            val date = LocalDate.parse(stack.arguments!!.getString("date"))
                            CompositionLocalProvider(LocalShared provides shared, LocalEntry provides this) {
                                StampScreen(data.day(date), model, { nav.popBackStack() }, { nav.navigate("jar/$it?day=$date") })
                            }
                        }
                        composable("jar/{month}?day={day}", arguments = listOf(
                            navArgument("month") { type = NavType.StringType },
                            navArgument("day") { type = NavType.StringType; nullable = true; defaultValue = null }
                        )) { stack ->
                            MoodScreen(data, model, YearMonth.parse(stack.arguments!!.getString("month")),
                                stack.arguments?.getString("day")?.let(LocalDate::parse), today)
                        }
                        composable("report/{month}", arguments = listOf(navArgument("month") { type = NavType.StringType })) { stack ->
                            ReportScreen(data, model, YearMonth.parse(stack.arguments!!.getString("month")), today,
                                openStamp = { nav.navigate("stamp/$it") }, openJar = { nav.navigate("jar/$it") })
                        }
                        composable("settings") {
                            key(data.preferences) { SettingsScreen(data.preferences, model) { nav.popBackStack() } }
                        }
                    }
                }
            }
        }
    }
}

private fun NavController.section(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun NavigationBar(current: String, nav: NavController) {
    Surface(color = Ink, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Hairline()
            Row(Modifier.widthIn(max = 680.dp).fillMaxWidth().heightIn(min = 66.dp).padding(horizontal = 7.dp, vertical = 5.dp)
                .selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
                sections.forEach { (key, title) ->
                    val selected = key == current
                    Column(
                        Modifier.weight(1f).heightIn(min = 55.dp).clip(RoundedCornerShape(14.dp))
                            .selectable(selected, role = Role.Tab) { nav.section(key) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(Modifier.width(41.dp).height(28.dp).clip(RoundedCornerShape(8.dp))
                            .background(if (selected) Lift else Ink), contentAlignment = Alignment.Center) {
                            Glyph(key, if (selected) Lime else Muted, Modifier.size(19.dp))
                        }
                        Text(title, color = if (selected) Lime else Muted, fontFamily = Manrope,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}
