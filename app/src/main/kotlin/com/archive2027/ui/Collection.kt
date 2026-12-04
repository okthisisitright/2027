package com.archive2027.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.archive2027.R
import com.archive2027.data.PhotoLibrary
import com.archive2027.domain.Archive
import com.archive2027.domain.Day
import com.archive2027.domain.monthGrid
import java.time.LocalDate
import java.time.Year
import java.time.YearMonth
import kotlin.math.abs

private val daysOfWeek = listOf("S", "M", "T", "W", "T", "F", "S")

@Composable
internal fun ArchiveScreen(
    data: Archive, photos: PhotoLibrary, today: LocalDate, open: (LocalDate) -> Unit, report: (YearMonth) -> Unit
) {
    var selected by rememberSaveable { mutableStateOf(YearMonth.from(today).toString()) }
    var tab by rememberSaveable { mutableStateOf("Month") }
    val month = YearMonth.parse(selected)
    val memories = data.month(month).filter { it.photo != null }
    val yearly = data.days.values.filter { it.date.year == month.year && it.photo != null }
    fun shift(delta: Long) {
        val target = if (tab == "Month") month.plusMonths(delta) else month.plusYears(delta)
        if (target.year in 1900..2200) selected = target.toString()
    }

    Page {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Heading("Archive")
            Label("${yearly.size} / ${Year.of(month.year).length()} STAMPS", Moss)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("Month", "Year", "Favorites").forEach { kind -> ToggleChip(kind, tab == kind, { tab = kind }) }
        }
        when (tab) {
            "Month" -> {
                ArchiveBanner(month, memories, photos, open, { shift(-1) }, { shift(1) })
                MonthCalendar(data, month, photos, today, open)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Label("${memories.size} OF ${month.lengthOfMonth()} STAMPS", Moss)
                    Action("Monthly report", { report(month) }, background = Lift, foreground = White)
                }
                if (memories.isEmpty()) Body("Tap a date to save a stamp or fill in a missed day.")
            }
            "Year" -> {
                MonthControls(month.year.toString(), null, { shift(-1) }, { shift(1) })
                YearField(data, photos, month.year) { yearMonth ->
                    selected = yearMonth.toString()
                    tab = "Month"
                }
                Body("Choose a month to open its daily stamps.")
            }
            else -> {
                MonthControls(month.year.toString(), "STANDOUT DAYS", { shift(-1) }, { shift(1) })
                StampGallery(yearly.filter(Day::favorite), photos, open, "Mark a stamp as a standout day to find it here.")
            }
        }
    }
}

@Composable
private fun ArchiveBanner(
    month: YearMonth,
    memories: List<Day>,
    photos: PhotoLibrary,
    open: (LocalDate) -> Unit,
    previous: () -> Unit,
    next: () -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(207.dp).clip(RoundedCornerShape(16.dp)).background(Raised)
        .pointerInput(month) {
            var travel = 0f
            detectHorizontalDragGestures(onDragStart = { travel = 0f }, onDragEnd = {
                if (abs(travel) > 45.dp.toPx()) if (travel > 0) previous() else next()
            }) { change, amount -> change.consume(); travel += amount }
        }) {
        GridBackdrop(Modifier.fillMaxSize(), Rule.copy(alpha = .52f))
        val stampWidth = (maxWidth * .265f).coerceAtMost(125.dp)
        val ordered = memories.takeLast(4).reversed()
        val emptyArts = listOf(R.drawable.cover_ocean, R.drawable.cover_aurora, R.drawable.cover_ocean)
        val count = if (ordered.isEmpty()) 3 else ordered.size
        val step = minOf(stampWidth * .68f, (maxWidth - stampWidth - 24.dp) / maxOf(1, count - 1))
        val start = (maxWidth - stampWidth - step * (count - 1)) / 2
        repeat(count) { index ->
            val day = ordered.getOrNull(index)
            val offset = start + step * (count - index - 1)
            StampFrame(Modifier.offset(x = offset, y = (22 + index * 27).dp).size(stampWidth, stampWidth * .9f)
                .graphicsLayer { rotationZ = if (index % 2 == 0) -11f + index * 2 else 9f; alpha = if (day == null) .62f else 1f }
                .then(if (day == null) Modifier else Modifier.clickable { open(day.date) })) {
                val photo = day?.photo
                if (photo == null) Image(painterResource(emptyArts[index]), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Photo(photos, photo, day.date.full(), Modifier.fillMaxSize(), small = true)
            }
        }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(99.dp).background(
            Brush.verticalGradient(listOf(Color.Transparent, Ink.copy(alpha = .91f)))))
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 9.dp, end = 10.dp, bottom = 7.dp),
            verticalAlignment = Alignment.Bottom) {
            IconAction("prev", "Previous month", White, previous)
            IconAction("next", "Next month", White, next)
            Spacer(Modifier.weight(1f))
            Column(Modifier.padding(end = 5.dp, bottom = 5.dp), horizontalAlignment = Alignment.End) {
                Label(month.year.toString(), Moss)
                Heading(month.title())
            }
        }
    }
}

@Composable
internal fun GridBackdrop(modifier: Modifier, color: Color) {
    Canvas(modifier) {
        val step = 15.dp.toPx()
        for (i in 1..(size.width / step).toInt()) {
            val x = i * step
            drawLine(color, Offset(x, 0f), Offset(x, size.height), 1f)
        }
        for (i in 1..(size.height / step).toInt()) {
            val y = i * step
            drawLine(color, Offset(0f, y), Offset(size.width, y), 1f)
        }
    }
}

@Composable
internal fun MonthControls(title: String, subtitle: String?, prev: () -> Unit, next: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            subtitle?.let { Label(it, Moss) }
            Section(title)
        }
        IconAction("prev", "Previous period", action = prev)
        IconAction("next", "Next period", action = next)
    }
}

@Composable
internal fun MonthCalendar(
    data: Archive, month: YearMonth, photos: PhotoLibrary, today: LocalDate, open: (LocalDate) -> Unit
) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Raised)
        .border(1.dp, Rule, RoundedCornerShape(12.dp)).padding(3.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            daysOfWeek.forEach { day ->
                Box(Modifier.weight(1f).height(30.dp), contentAlignment = Alignment.Center) { Label(day) }
            }
        }
        monthGrid(month).chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                week.forEach { date ->
                    val day = date?.let(data::day)
                    val canOpen = date != null
                    val color = if (date == today) Moss else Rule.copy(alpha = .56f)
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(bottom = 2.dp)
                        .border(1.dp, color, RoundedCornerShape(4.dp)).clip(RoundedCornerShape(4.dp))
                        .then(if (canOpen) Modifier.semantics {
                            contentDescription = "${date.full()}${if (day?.photo != null) ", saved stamp" else ", empty stamp"}"
                        }.clickable(role = Role.Button) { open(date) } else Modifier), contentAlignment = Alignment.Center) {
                        val photo = day?.photo
                        if (date != null && photo != null) {
                            StampFrame(sharedStamp(date).fillMaxSize().padding(2.dp)) {
                                Photo(photos, photo, null, Modifier.fillMaxSize(), small = true)
                            }
                            if (day.favorite) Glyph("star", Lime, Modifier.align(Alignment.TopEnd).padding(3.dp).size(10.dp))
                        } else if (date != null) Label(date.dayOfMonth.toString(), if (date == today) Lime else Muted)
                    }
                }
            }
        }
    }
}

@Composable
internal fun YearField(data: Archive, photos: PhotoLibrary, year: Int, open: (YearMonth) -> Unit) {
    val length = Year.of(year).length()
    val first = LocalDate.of(year, 1, 1)
    val days = remember(data.days, year) { List(length) { n -> data.days[first.plusDays(n.toLong())] } }
    val IDs = remember(days) { days.mapNotNull { it?.photo } }
    val thumbnails by produceState(emptyMap<String, android.graphics.Bitmap>(), IDs) {
        value = photos.yearThumbnails(IDs)
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Raised).padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(1.12f).semantics { contentDescription = "All $length days of $year" }) {
            val columns = 19
            val rows = (length + columns - 1) / columns
            val dx = size.width / columns
            val dy = size.height / rows
            days.forEachIndexed { index, day ->
                val center = Offset((index % columns + .5f) * dx, (index / columns + .5f) * dy)
                val photo = day?.photo
                if (photo == null) drawCircle(Rule, radius = minOf(dx, dy) * .13f, center = center)
                else {
                    val half = minOf(dx, dy) * .35f
                    val left = center.x - half
                    val top = center.y - half
                    val color = if (day.favorite) Rose else Paper
                    drawRoundRect(color, Offset(left, top), androidx.compose.ui.geometry.Size(half * 2, half * 2),
                        androidx.compose.ui.geometry.CornerRadius(1.4f))
                    val image = thumbnails[photo]?.asImageBitmap()
                    if (image != null) drawImage(image,
                        dstOffset = IntOffset((left + 1).toInt(), (top + 1).toInt()),
                        dstSize = IntSize((half * 2 - 2).toInt().coerceAtLeast(1), (half * 2 - 2).toInt().coerceAtLeast(1)))
                }
            }
        }
        (1..12).chunked(4).forEach { line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                line.forEach { number ->
                    val month = YearMonth.of(year, number)
                    Action(month.title().take(3), { open(month) }, Modifier.weight(1f), background = Lift, foreground = White)
                }
            }
        }
    }
}

@Composable
internal fun StampGallery(entries: List<Day>, photos: PhotoLibrary, open: (LocalDate) -> Unit, empty: String) {
    val stamps = entries.filter { it.photo != null }
    if (stamps.isEmpty()) Body(empty)
    else stamps.chunked(3).forEach { line ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            line.forEach { day ->
                Column(Modifier.weight(1f).clip(RoundedCornerShape(7.dp)).clickable(role = Role.Button) { open(day.date) },
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    StampFrame(sharedStamp(day.date).fillMaxWidth().aspectRatio(1.08f)) {
                        Photo(photos, checkNotNull(day.photo), day.date.full(), Modifier.fillMaxSize(), small = true)
                    }
                    Label(day.date.short(), Moss)
                }
            }
            repeat(3 - line.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}
