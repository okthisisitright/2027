package com.archive2027.ui

import android.animation.ValueAnimator
import androidx.compose.animation.*
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.archive2027.R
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
            containerColor = Snow,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                Box(Modifier.fillMaxWidth().background(Lift).statusBarsPadding(), contentAlignment = Alignment.Center) {
                    Row(Modifier.widthIn(max = 680.dp).fillMaxWidth().padding(horizontal = 14.dp).height(59.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        if (route in sections) {
                            Row(Modifier.padding(start = 7.dp).semantics { contentDescription = "2027" },
                                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Image(painterResource(R.drawable.brand_mark), null, Modifier.size(31.dp))
                                Image(painterResource(R.drawable.brand_wordmark), null, Modifier.size(65.dp, 23.dp))
                            }
                            Spacer(Modifier.weight(1f))
                            if (data != null) IconAction("settings", "Settings", Slate) { nav.navigate("settings") }
                        } else {
                            IconAction("back", "Back") { nav.popBackStack() }
                            Spacer(Modifier.width(1.dp))
                            Label(when {
                                route.startsWith("stamp/") -> "Daily stamp"
                                route.startsWith("jar/") -> "Mood jar"
                                route.startsWith("report/") -> "Monthly report"
                                else -> "Settings"
                            }, Ink)
                        }
                    }
                }
            },
            bottomBar = { if (route in sections && data != null) NavigationBar(route, nav) },
            snackbarHost = { SnackbarHost(snack) }
        ) { inner ->
            if (data == null) {
                Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
                    if (loading) CircularProgressIndicator(Modifier.size(24.dp), color = Glacier, strokeWidth = 2.dp)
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
                            val next = sections.keys.indexOf(targetState.destination.route)
                            val previous = sections.keys.indexOf(initialState.destination.route)
                            when {
                                reduced -> EnterTransition.None
                                next >= 0 && previous >= 0 -> fadeIn(tween(200, 35)) +
                                    slideInHorizontally(spring(dampingRatio = .89f, stiffness = 410f)) { if (next > previous) it / 12 else -it / 12 }
                                else -> fadeIn(tween(210)) + slideInVertically(spring(dampingRatio = .90f, stiffness = 380f)) { it / 10 }
                            }
                        },
                        exitTransition = {
                            if (reduced) ExitTransition.None
                            else fadeOut(tween(150, easing = curve)) + scaleOut(tween(220, easing = curve), targetScale = .985f)
                        },
                        popEnterTransition = {
                            if (reduced) EnterTransition.None
                            else fadeIn(tween(160, 35)) + scaleIn(tween(270, easing = curve), initialScale = .98f)
                        },
                        popExitTransition = {
                            if (reduced) ExitTransition.None
                            else fadeOut(tween(155)) + slideOutVertically(tween(230, easing = curve)) { it / 12 }
                        }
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
    val reduced = LocalReduced.current
    val active = sections.keys.indexOf(current).coerceAtLeast(0)
    Box(Modifier.fillMaxWidth().background(Snow).navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center) {
        BoxWithConstraints(
            Modifier.widthIn(max = 610.dp).fillMaxWidth().height(66.dp)
                .shadow(9.dp, CircleShape, ambientColor = Color(0x30334591), spotColor = Color(0x33334591))
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(White, Color(0xFFF0F2FE))))
                .border(1.dp, White, CircleShape)
                .padding(horizontal = 4.dp, vertical = 4.dp)
        ) {
            val cell = maxWidth / sections.size
            val indicator by animateDpAsState(cell * active,
                if (reduced) snap() else spring(dampingRatio = .82f, stiffness = 450f), label = "selected tab")
            Box(Modifier.offset(x = indicator).width(cell).fillMaxHeight().padding(horizontal = 2.dp)
                .clip(CircleShape).background(Brush.linearGradient(listOf(Mint, Lavender))))
            Row(Modifier.fillMaxSize().selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
                sections.forEach { (key, title) ->
                    val selected = key == current
                    Column(
                        Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                            .selectable(selected, role = Role.Tab) { if (!selected) nav.section(key) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                    ) {
                        Glyph(key, if (selected) Glacier else Slate, Modifier.size(23.dp))
                        Text(title, color = if (selected) Ink else Slate, fontFamily = Jakarta,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold, fontSize = 10.sp,
                            maxLines = 1)
                    }
                }
            }
        }
    }
}
