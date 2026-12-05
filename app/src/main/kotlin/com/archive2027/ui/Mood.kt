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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.selected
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
        MonthControls(month.title(), month.year.toString(),
            { if (month.year > 1900 || month.monthValue > 1) monthKey = month.minusMonths(1).toString() },
            { if (month.year < 2200 || month.monthValue < 12) monthKey = month.plusMonths(1).toString() })
        PeriodArtwork(month) { shown -> JarPanel(data.month(shown).filter { it.mood != null }, shown, drop) }
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Section(if (selected == today) "Today’s mood" else selected.short())
                painted?.let { Label(it.label, Iris) }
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
                }, enabled = !busy, background = Lift, foreground = Ink)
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
                    Column(Modifier.weight(1f).heightIn(min = 70.dp)
                        .tactileClick(enabled = enabled, role = Role.RadioButton) { choose(mood) }
                        .semantics { this.selected = checked }.padding(vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(49.dp).clip(CircleShape)
                            .background(if (checked) Color(mood.tone).copy(alpha = .37f) else White)
                            .border(1.dp, if (checked) Glacier else Rule, CircleShape),
                            contentAlignment = Alignment.Center) { Stone(mood, Modifier.size(35.dp)) }
                        Text(mood.label, color = if (checked) Glacier else Ink,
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
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(34.dp))
        .background(Brush.linearGradient(listOf(White, Color(0xFFE0E4F9), Color(0xFFBDC6F1), Lavender)))
        .border(1.dp, White.copy(alpha = .88f), RoundedCornerShape(34.dp))
        .padding(horizontal = 17.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(entries.size.toString(), color = Ink, style = FigureStyle.copy(fontSize = 59.sp, lineHeight = 64.sp))
            Column(Modifier.padding(start = 11.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Label("of ${month.lengthOfMonth()} days", Glacier)
                Body(summary, color = PaperSlate)
            }
        }
        Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.matchParentSize()) {
                val center = Offset(size.width * .51f, size.height * .51f)
                drawCircle(White.copy(alpha = .42f), radius = size.height * .42f, center = center)
                drawCircle(White.copy(alpha = .75f), radius = size.height * .52f, center = center, style = Stroke(1.dp.toPx()))
                drawOval(Glacier.copy(alpha = .14f),
                    topLeft = Offset(size.width * .18f, size.height * .85f),
                    size = androidx.compose.ui.geometry.Size(size.width * .64f, size.height * .11f))
            }
            CrystalVessel(entries, drop, Modifier.widthIn(max = 263.dp).fillMaxWidth().fillMaxHeight())
        }
        if (tallies.isNotEmpty()) {
            FlowRow(Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Mood.entries.filter { it in tallies }.forEach { mood ->
                    Row(Modifier.padding(horizontal = 5.dp).semantics { contentDescription = "${mood.label}: ${tallies[mood]}" },
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Stone(mood, Modifier.size(19.dp))
                        Label(tallies[mood].toString(), Ink)
                    }
                }
            }
        }
    }
}

@Composable
private fun CrystalVessel(entries: List<Day>, drop: Pair<LocalDate, Mood>?, modifier: Modifier) {
    val glass = painterResource(R.drawable.jar_crystal)
    val reduced = LocalReduced.current
    BoxWithConstraints(modifier) {
        val jarWidth = maxWidth
        val jarHeight = maxHeight
        Image(glass, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
        Box(Modifier.fillMaxSize().drawWithContent {
            clipRect(top = size.height * .345f, bottom = size.height * .835f) { this@drawWithContent.drawContent() }
        }) {
            entries.forEachIndexed { index, day ->
                val mood = day.mood ?: return@forEachIndexed
                key(day.date) {
                    val row = index / 7
                    val col = index % 7
                    val motion = remember { Animatable(0f) }
                    LaunchedEffect(drop, mood) {
                        if (!reduced && drop == day.date to mood) {
                            motion.snapTo(1f)
                            motion.animateTo(0f, spring(dampingRatio = .60f, stiffness = 285f))
                        }
                    }
                    val x = .13f + col * .109f + if (row % 2 == 0) 0f else .024f
                    val y = .694f - row * .074f + (index * 5 % 7) * .004f
                    Stone(mood, Modifier.offset(jarWidth * x, jarHeight * y).size(jarWidth * .102f)
                        .graphicsLayer {
                            translationY = -motion.value * jarHeight.toPx() * .62f
                            rotationZ = (index * 37 % 115 - 57) + motion.value * 124
                            scaleX = 1f - motion.value * .11f
                            scaleY = 1f + motion.value * .12f
                        })
                }
            }
        }
        Image(glass, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds, alpha = .26f)
    }
}

@Composable
private fun MoodCalendar(data: Archive, month: YearMonth, selected: LocalDate, open: (LocalDate) -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(27.dp)).background(White).padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth()) {
            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach {
                Box(Modifier.weight(1f).height(29.dp), contentAlignment = Alignment.Center) { Label(it, PaperSlate) }
            }
        }
        monthGrid(month).chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                week.forEach { date ->
                    val mood = date?.let(data::day)?.mood
                    Column(Modifier.weight(1f).heightIn(min = 46.dp).clip(RoundedCornerShape(9.dp))
                        .background(if (date == selected) Lift else White).then(
                            if (date != null) Modifier.clickable(role = Role.Button) { open(date) }
                                .semantics { contentDescription = "${date.full()}, ${mood?.label ?: "no mood"}" } else Modifier
                        ), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        if (date != null) {
                            if (mood != null) Stone(mood, Modifier.size(24.dp))
                            else Box(Modifier.size(14.dp).background(Ink.copy(alpha = .08f), CircleShape))
                            Label(date.dayOfMonth.toString(), if (date == selected) Ink else PaperSlate)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MoodTimeline(entries: List<Day>, month: YearMonth) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(27.dp)).background(White).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Section("Mood across the month", color = Ink)
        if (entries.isEmpty()) Body("Logged days will appear here.", color = PaperSlate)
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
                        if (a.date.plusDays(1) == b.date) drawLine(PaperSlate.copy(alpha = .5f),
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
                listOf(1, 7, 14, 21, month.lengthOfMonth()).forEach { Label(it.toString(), PaperSlate) }
            }
        }
    }
}
