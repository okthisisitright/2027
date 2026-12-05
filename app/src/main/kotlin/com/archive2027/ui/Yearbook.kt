package com.archive2027.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.archive2027.ArchiveViewModel
import com.archive2027.R
import com.archive2027.data.PhotoLibrary
import com.archive2027.domain.*
import java.time.LocalDate
import java.time.Year
import java.time.YearMonth

@Composable
internal fun YearbookScreen(
    data: Archive,
    photos: PhotoLibrary,
    today: LocalDate,
    report: (YearMonth) -> Unit,
    stamp: (LocalDate) -> Unit,
    archive: () -> Unit
) {
    var year by rememberSaveable { mutableIntStateOf(maxOf(2027, today.year)) }
    var tab by rememberSaveable { mutableStateOf("Chapters") }
    var collectionMonth by rememberSaveable(year) { mutableIntStateOf(0) }
    val entries = data.days.values.filter { it.date.year == year }.sortedBy(Day::date)
    val stamps = entries.filter { it.photo != null }
    val moods = entries.mapNotNull(Day::mood)
    val goals = data.goals.filter { it.starts.year <= year && it.ends.year >= year }
    val vouchers = data.vouchers.filter { it.redeemed.year == year }
    val credits = data.credits.filter { it.date.year == year }

    Page {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Heading("Yearbook", Modifier.weight(1f))
            IconAction("prev", "Previous year") { if (year > 1900) year-- }
            IconAction("next", "Next year") { if (year < 2200) year++ }
        }
        YearCover(year, stamps.size, moods.size, data.reflections.count { it.key.year == year })
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Chapters", "Collection", "Review").forEach { kind -> ToggleChip(kind, tab == kind, { tab = kind }) }
        }
        when (tab) {
            "Chapters" -> {
                Section("Monthly chapters")
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    (1..12).forEach { number ->
                        val month = YearMonth.of(year, number)
                        val days = data.month(month)
                        val totals = listOfNotNull(
                            "${days.count { it.photo != null }} stamps".takeIf { days.any { it.photo != null } },
                            "${days.count { it.mood != null }} moods".takeIf { days.any { it.mood != null } },
                            "Reflection".takeIf { !data.reflections[month].isNullOrBlank() }
                        )
                        Chapter(month, totals.joinToString(" · ").ifEmpty { "Open monthly report" }) { report(month) }
                    }
                }
            }
            "Collection" -> {
                YearField(data, photos, year) { collectionMonth = it.monthValue }
                if (collectionMonth > 0) {
                    val month = YearMonth.of(year, collectionMonth)
                    Section(month.title())
                    MonthCalendar(data, month, photos, today, stamp)
                }
                Action("Browse the archive", archive, background = Lift, foreground = White)
                Section("Standout days")
                StampGallery(stamps.filter(Day::favorite), photos, stamp, "Mark your favorite stamps to feature them here.")
            }
            else -> {
                Section("Year in review")
                val counts = moods.groupingBy { it }.eachCount().toList().sortedByDescending { it.second }
                if (counts.isEmpty()) Body("Your mood summary will appear after you log an entry.")
                else counts.forEach { (mood, number) ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Stone(mood, Modifier.size(26.dp))
                        Body(mood.label, Modifier.weight(1f), White)
                        Label(if (number == 1) "1 DAY" else "$number DAYS", Moss)
                    }
                }
                Hairline()
                Section("Highlights")
                val highlights = stamps.filter(Day::favorite).ifEmpty { stamps.takeLast(6) }
                StampGallery(highlights, photos, stamp, "The year’s photos will appear here.")
                Hairline()
                Section("Goals and milestones")
                if (goals.isEmpty()) Body("Goals scheduled for this year will appear here.")
                else goals.forEach { GoalRow(it, data, minOf(today, LocalDate.of(year, 12, 31))) }
                Section("Monthly reflections")
                val reflections = data.reflections.filter { it.key.year == year && it.value.isNotBlank() }.toSortedMap()
                if (reflections.isEmpty()) Body("Write a monthly reflection to include it in the year’s review.")
                else reflections.forEach { (month, reflection) ->
                    TimelineEntry(month.title(), reflection) { report(month) }
                }
                Section("Memorable moments")
                val notes = entries.filter { it.reflection.isNotBlank() || it.favorite && it.caption.isNotBlank() }
                if (notes.isEmpty()) Body("Daily reflections and favorite stamp captions appear here.")
                else notes.forEach { entry ->
                    TimelineEntry(entry.date.short(), entry.reflection.ifBlank { entry.caption }) { stamp(entry.date) }
                }
                Section("Reward history")
                CreditTotals(credits, data.preferences.creditName)
                if (vouchers.isEmpty()) Body("Redeemed rewards for the year will appear here.")
                else vouchers.forEach { voucher ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Body(voucher.title, Modifier.weight(1f), White)
                        Label(voucher.redeemed.short(), if (voucher.used == null) Rose else Moss)
                    }
                }
                val transfers = data.transfers.filter {
                    it.grant.occurredAt.atZone(java.time.ZoneId.systemDefault()).year == year
                }
                if (transfers.isNotEmpty()) Body("${transfers.size} sealed collectibles · ${transfers.count { it.confirmed }} delivered")
            }
        }
    }
}

@Composable
private fun YearCover(year: Int, stamps: Int, moods: Int, reflections: Int) {
    Box(Modifier.fillMaxWidth().height(197.dp)) {
        Box(Modifier.fillMaxSize().padding(start = 12.dp, top = 25.dp).clip(RoundedCornerShape(14.dp)).background(Lavender))
        Box(Modifier.fillMaxSize().padding(start = 6.dp, top = 18.dp, end = 5.dp, bottom = 6.dp)
            .clip(RoundedCornerShape(14.dp)).background(Rose))
        Box(Modifier.fillMaxSize().padding(top = 10.dp, end = 11.dp, bottom = 12.dp)
            .clip(RoundedCornerShape(14.dp)).background(Paper)) {
            Image(painterResource(R.drawable.cover_ocean), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Ink.copy(alpha = .72f), Color.Transparent,
                Ink.copy(alpha = .77f)))))
            Column(Modifier.fillMaxSize().padding(start = 15.dp, top = 10.dp, end = 15.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Label("ANNUAL RETROSPECTIVE", White, Modifier.padding(top = 6.dp))
                    Text(year.toString(), color = White,
                        style = FigureStyle.copy(fontSize = 73.sp, lineHeight = 76.sp, letterSpacing = (-5).sp))
                }
                Label("$stamps STAMPS   ·   $moods MOODS   ·   $reflections REFLECTIONS", White)
            }
        }
        Canvas(Modifier.fillMaxWidth().height(18.dp).padding(horizontal = 13.dp)) {
            val number = 17
            repeat(number) { i ->
                val x = (i + .5f) * size.width / number
                drawArc(PaperMuted, 102f, 280f, false, Offset(x - 3.dp.toPx(), 0f),
                    androidx.compose.ui.geometry.Size(6.dp.toPx(), 15.dp.toPx()), style = Stroke(2.4.dp.toPx()))
                drawArc(Paper, 122f, 225f, false, Offset(x - 3.dp.toPx(), 0f),
                    androidx.compose.ui.geometry.Size(6.dp.toPx(), 15.dp.toPx()), style = Stroke(.85.dp.toPx()))
            }
        }
    }
}

@Composable
private fun Chapter(month: YearMonth, subtitle: String, open: () -> Unit) {
    val palette = listOf(Mint, Lavender, Paper, Rose)
    val color = palette[(month.monthValue - 1) % palette.size]
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(color)
        .clickable(role = Role.Button, onClick = open)) {
        Canvas(Modifier.matchParentSize()) {
            val edge = 23.dp.toPx()
            val x = size.width
            val y = size.height
            drawPath(Path().apply { moveTo(x - edge, y); lineTo(x - edge, y - edge); lineTo(x, y - edge); close() },
                Ink.copy(alpha = .10f))
            drawPath(Path().apply { moveTo(x - edge, y); lineTo(x, y - edge); lineTo(x, y); close() }, Ink)
        }
        Row(Modifier.fillMaxWidth().padding(start = 13.dp, end = 20.dp, top = 11.dp, bottom = 11.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Label(month.monthValue.toString().padStart(2, '0'), PaperMuted)
            Column(Modifier.weight(1f)) {
                Text(month.title(), color = Ink, style = MaterialTheme.typography.titleMedium)
                Body(subtitle, color = PaperMuted)
            }
            Glyph("next", Ink, Modifier.size(16.dp))
        }
    }
}

@Composable
internal fun ReportScreen(
    data: Archive, model: ArchiveViewModel, month: YearMonth, today: LocalDate,
    openStamp: (LocalDate) -> Unit, openJar: (YearMonth) -> Unit
) {
    val entries = data.month(month)
    val stamps = entries.filter { it.photo != null }
    val previous = data.reflections[month].orEmpty()
    var reflection by rememberSaveable(month.toString(), previous) { mutableStateOf(previous) }
    val end = minOf(month.atEndOfMonth(), today)
    val goals = data.goals.filter { it.starts <= month.atEndOfMonth() && it.ends >= month.atDay(1) }
    val credits = data.credits.filter { YearMonth.from(it.date) == month }
    val busy by model.saving.collectAsStateWithLifecycle()
    Page {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Label("${month.title().caps()} ${month.year}", Moss)
            Heading("Monthly report")
            Body("${stamps.size} stamps · ${entries.count { it.reflection.isNotBlank() }} daily reflections")
        }
        val moods = entries.filter { it.mood != null }
        JarPanel(moods, month)
        Action("Open mood calendar", { openJar(month) }, background = Mint)
        MoodTimeline(moods, month)
        Section("Progress")
        ProgressSummary(data, month.atDay(1), end, month.title())
        if (goals.isNotEmpty()) {
            Section("Goal performance")
            goals.forEach { goal ->
                val activity = remember(data, month, goal, end) { data.attendance(month.atDay(1), end, goal.id) }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Body(goal.title, Modifier.weight(1f), White)
                    Label("${activity.completed}/${activity.due}", Moss)
                }
                if (goal.achieved?.let { YearMonth.from(it) == month } == true) {
                    Label("MILESTONE ACHIEVED · ${goal.achieved.short().caps()}", Lavender)
                }
                Hairline()
            }
        }
        Section("Selected memories")
        StampGallery(stamps.filter(Day::favorite).ifEmpty { stamps.takeLast(6) }, model.photos, openStamp,
            "Stamps and standout days from this month will appear here.")
        val notable = entries.filter { it.reflection.isNotBlank() }.takeLast(3)
        notable.forEach { day -> TimelineEntry(day.date.short(), day.reflection) { openStamp(day.date) } }
        Section("Reflection")
        Body("What stayed with you? What changed? What will you carry into next month?")
        Field(reflection, { reflection = it }, "Monthly reflection", lines = 4, max = 12000)
        Action("Save monthly reflection", {
            model.perform { model.store.reflect(month, reflection); model.show("Monthly reflection saved.") }
        }, enabled = !busy && reflection != previous)
        Section("Credits")
        CreditTotals(credits, data.preferences.creditName)
    }
}

@Composable
private fun CreditTotals(credits: List<Credit>, name: String) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Raised).padding(14.dp)) {
        Column(Modifier.weight(1f)) {
            Label("EARNED", Moss)
            Text(credits.filter { it.amount > 0 }.sumOf(Credit::amount).toString(), color = White, style = FigureStyle)
        }
        Column(Modifier.weight(1f)) {
            Label("SPENT", Rose)
            Text((-credits.filter { it.amount < 0 }.sumOf(Credit::amount)).toString(), color = White, style = FigureStyle)
        }
        Label(name.caps(), Muted, Modifier.align(Alignment.Bottom))
    }
}

@Composable
private fun TimelineEntry(title: String, copy: String, open: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Raised).clickable(role = Role.Button, onClick = open)
        .padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Label(title.caps(), Moss)
        Text(copy, color = White, style = MaterialTheme.typography.bodyMedium, maxLines = 5)
    }
}
