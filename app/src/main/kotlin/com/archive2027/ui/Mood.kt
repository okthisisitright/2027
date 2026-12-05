package com.archive2027.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.archive2027.ArchiveViewModel
import com.archive2027.R
import com.archive2027.domain.*
import java.time.LocalDate
import java.time.YearMonth

@Composable
internal fun MoodScreen(data: Archive, model: ArchiveViewModel, initial: YearMonth, focus: LocalDate?, today: LocalDate) {
    var monthKey by rememberSaveable(initial.toString()) { mutableStateOf(initial.toString()) }
    val month = YearMonth.parse(monthKey)
    var selectedKey by rememberSaveable(monthKey) {
        mutableStateOf((focus?.takeIf { YearMonth.from(it) == month }
            ?: today.takeIf { YearMonth.from(it) == month }
            ?: month.atDay(1)).toString())
    }
    val selected = LocalDate.parse(selectedKey)
    var drop by remember { mutableStateOf<Pair<LocalDate, Mood>?>(null) }
    val entries = data.month(month).filter { it.mood != null }
    val busy by model.saving.collectAsStateWithLifecycle()
    val vibrate = rememberMotionSignal()
    val painted = data.day(selected).mood

    Page {
        MonthControls(month.title(), "MOOD JAR · ${month.year}",
            { if (month.year > 1900 || month.monthValue > 1) monthKey = month.minusMonths(1).toString() },
            { if (month.year < 2200 || month.monthValue < 12) monthKey = month.plusMonths(1).toString() })
        JarPanel(entries, month, drop)
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Section(if (selected == today) "Today’s mood" else selected.short())
                painted?.let { Label(it.label.caps(), Moss) }
            }
            if (selected > today) Body("You can log this day once it arrives.")
            else {
                MoodPicker(painted, !busy) { mood ->
                    if (mood != painted) {
                        vibrate()
                        model.perform { model.store.setMood(selected, mood); drop = selected to mood }
                    }
                }
                if (painted != null) Action("Clear mood", {
                    model.perform { model.store.setMood(selected, null); drop = null }
                }, enabled = !busy, background = Lift, foreground = White)
            }
        }
        Section("Mood calendar")
        MoodCalendar(data, month, selected) { selectedKey = it.toString() }
        MoodTimeline(entries, month)
    }
}

@Composable
internal fun MoodPicker(selected: Mood?, enabled: Boolean, choose: (Mood) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Mood.entries.chunked(4).forEach { line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                line.forEach { mood ->
                    val checked = selected == mood
                    Column(Modifier.weight(1f).heightIn(min = 73.dp).clip(RoundedCornerShape(12.dp))
                        .background(if (checked) Lift else Raised)
                        .border(1.dp, if (checked) Color(mood.tone) else Rule, RoundedCornerShape(12.dp))
                        .clickable(enabled = enabled, role = Role.Button) { choose(mood) }.padding(vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Stone(mood, Modifier.size(33.dp))
                        Text(mood.label, color = if (checked) Color(mood.tone) else White,
                            style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun JarPanel(entries: List<Day>, month: YearMonth, drop: Pair<LocalDate, Mood>? = null) {
    val tallies = entries.mapNotNull(Day::mood).groupingBy { it }.eachCount()
    val topCount = tallies.values.maxOrNull()
    val leaders = tallies.filterValues { it == topCount }.keys
    val summary = when {
        leaders.isEmpty() -> "Mood entries"
        leaders.size == 1 -> "Most logged · ${leaders.first().label}"
        else -> "${leaders.size} moods tied for most logged"
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(
        Brush.verticalGradient(listOf(Lavender, Mint, Mint))).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(entries.size.toString(), color = Ink, style = FigureStyle.copy(fontSize = 59.sp, lineHeight = 62.sp))
            Column(Modifier.padding(start = 9.dp)) {
                Label("OF ${month.lengthOfMonth()} DAYS", Ink)
                Body(summary, color = PaperMuted)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BoxWithConstraints(Modifier.weight(1f).aspectRatio(1.055f)) {
                Image(painterResource(R.drawable.mood_jar), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                entries.forEachIndexed { index, day ->
                    val mood = day.mood ?: return@forEachIndexed
                    val row = index / 7
                    val col = index % 7
                    val motion = remember(day.date) { Animatable(0f) }
                    val reduced = LocalReduced.current
                    LaunchedEffect(drop, mood) {
                        if (!reduced && drop == day.date to mood) {
                            motion.snapTo(-104f)
                            motion.animateTo(0f, spring(dampingRatio = .66f, stiffness = 380f))
                        }
                    }
                    val stagger = if (row % 2 == 0) 0f else .026f
                    val x = .13f + col * .103f + stagger
                    val y = .765f - row * .093f + ((index * 5) % 7) * .0029f
                    Stone(mood, Modifier.offset(maxWidth * x, maxHeight * y).size(maxWidth * .115f)
                        .graphicsLayer { translationY = motion.value.dp.toPx(); rotationZ = (index * 31 % 130 - 65).toFloat() })
                }
            }
            Column(Modifier.padding(start = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (tallies.isEmpty()) {
                    Mood.entries.take(4).forEach { Stone(it, Modifier.size(21.dp).graphicsLayer { alpha = .55f }) }
                } else Mood.entries.filter { it in tallies }.forEach { mood ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Stone(mood, Modifier.size(19.dp))
                        Label(tallies[mood].toString(), Ink)
                    }
                }
            }
        }
        if (entries.isEmpty()) Body("Your first mood entry will place a stone in this jar.", color = PaperMuted)
    }
}

@Composable
private fun MoodCalendar(data: Archive, month: YearMonth, selected: LocalDate, open: (LocalDate) -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Paper).padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth()) {
            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach {
                Box(Modifier.weight(1f).height(29.dp), contentAlignment = Alignment.Center) { Label(it, PaperMuted) }
            }
        }
        monthGrid(month).chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                week.forEach { date ->
                    val mood = date?.let(data::day)?.mood
                    Column(Modifier.weight(1f).heightIn(min = 46.dp).clip(RoundedCornerShape(9.dp))
                        .background(if (date == selected) Mint else Paper).then(
                            if (date != null) Modifier.clickable(role = Role.Button) { open(date) }
                                .semantics { contentDescription = "${date.full()}, ${mood?.label ?: "no mood"}" } else Modifier
                        ), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        if (date != null) {
                            if (mood != null) Stone(mood, Modifier.size(24.dp))
                            else Box(Modifier.size(14.dp).background(Ink.copy(alpha = .08f), CircleShape))
                            Label(date.dayOfMonth.toString(), if (date == selected) Ink else PaperMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MoodTimeline(entries: List<Day>, month: YearMonth) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Paper).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Section("Mood across the month", color = Ink)
        if (entries.isEmpty()) Body("Logged days will appear here.", color = PaperMuted)
        else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.height(120.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Mood.entries.forEach { Stone(it, Modifier.size(13.dp)) }
                }
                Canvas(Modifier.weight(1f).height(120.dp).padding(start = 5.dp).semantics {
                    contentDescription = entries.joinToString { "${it.date.dayOfMonth}: ${it.mood?.label}" }
                }) {
                    fun point(day: Int, mood: Mood) = Offset(
                        4.dp.toPx() + (size.width - 8.dp.toPx()) * (day - 1) / (month.lengthOfMonth() - 1),
                        6.dp.toPx() + (size.height - 12.dp.toPx()) * mood.ordinal / (Mood.entries.size - 1))
                    Mood.entries.forEach { mood ->
                        val y = point(1, mood).y
                        drawLine(Ink.copy(alpha = .12f), Offset(0f, y), Offset(size.width, y))
                    }
                    entries.zipWithNext().forEach { (a, b) ->
                        if (a.date.plusDays(1) == b.date) drawLine(PaperMuted.copy(alpha = .5f),
                            point(a.date.dayOfMonth, checkNotNull(a.mood)), point(b.date.dayOfMonth, checkNotNull(b.mood)), 1.4.dp.toPx())
                    }
                    entries.forEach { day ->
                        val mood = checkNotNull(day.mood)
                        val center = point(day.date.dayOfMonth, mood)
                        drawCircle(Ink.copy(alpha = .5f), 4.dp.toPx(), center)
                        drawCircle(Color(mood.tone), 3.dp.toPx(), center)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(start = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf(1, 7, 14, 21, month.lengthOfMonth()).forEach { Label(it.toString(), PaperMuted) }
            }
        }
    }
}
