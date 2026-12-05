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
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.shape.CircleShape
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
            Label("${yearly.size} of ${Year.of(month.year).length()} stamps", Iris)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("Month", "Year", "Favorites").forEach { kind -> ToggleChip(kind, tab == kind, { tab = kind }) }
        }
        when (tab) {
            "Month" -> {
                PeriodArtwork(month) { shown ->
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(31.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF4E5186), CollectionInk)))
                        .border(1.dp, Color(0xFF65689F), RoundedCornerShape(31.dp))) {
                        ArchiveBanner(shown, data.month(shown).filter { it.photo != null }, photos, open,
                            { shift(-1) }, { shift(1) })
                        MonthCalendar(data, shown, photos, today, open, album = true)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Label("${memories.size} of ${month.lengthOfMonth()} saved", Iris)
                    Action("Monthly report", { report(month) }, background = White)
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
                MonthControls(month.year.toString(), "Standout days", { shift(-1) }, { shift(1) })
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
    BoxWithConstraints(Modifier.fillMaxWidth().height(213.dp)
        .pointerInput(month) {
            var travel = 0f
            detectHorizontalDragGestures(onDragStart = { travel = 0f }, onDragEnd = {
                if (abs(travel) > 45.dp.toPx()) if (travel > 0) previous() else next()
            }) { change, amount -> change.consume(); travel += amount }
        }) {
        GridBackdrop(Modifier.fillMaxSize(), White.copy(alpha = .08f))
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width * .68f, size.height * .32f)
            for (ring in 1..3) drawCircle(White.copy(alpha = .10f),
                22.dp.toPx() + ring * size.width / 8, center,
                style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
        }
        val stampWidth = (maxWidth * .31f).coerceAtMost(144.dp)
        val ordered = memories.takeLast(4).reversed()
        val emptyArts = listOf(R.drawable.volume_horizon, R.drawable.print_alpine)
        val count = if (ordered.isEmpty()) 2 else ordered.size
        val step = minOf(stampWidth * .68f, (maxWidth - stampWidth - 24.dp) / maxOf(1, count - 1))
        val start = (maxWidth - stampWidth - step * (count - 1)) * .55f
        repeat(count) { index ->
            val day = ordered.getOrNull(index)
            val offset = start + step * (count - index - 1)
            StampFrame(Modifier.offset(x = offset, y = (13 + index * 21).dp).size(stampWidth, stampWidth * .85f)
                .graphicsLayer { rotationZ = if (index % 2 == 0) 12f else -12f; alpha = if (day == null) .78f else 1f }
                .shadow(9.dp, RoundedCornerShape(3.dp))
                .then(if (day == null) Modifier else Modifier.tactileClick { open(day.date) })) {
                val photo = day?.photo
                if (photo == null) Image(painterResource(emptyArts[index]), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Photo(photos, photo, day.date.full(), Modifier.fillMaxSize(), small = true)
            }
        }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(99.dp).background(
            Brush.verticalGradient(listOf(Color.Transparent, CollectionInk.copy(alpha = .83f)))))
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 9.dp, end = 10.dp, bottom = 7.dp),
            verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f).padding(start = 8.dp, bottom = 4.dp)) {
                Label(month.year.toString(), CollectionSoft)
                Section(month.title(), color = White)
            }
            IconAction("prev", "Previous month", White, previous)
            IconAction("next", "Next month", White, next)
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
            subtitle?.let { Label(it, Iris) }
            Heading(title)
        }
        IconAction("prev", "Previous period", action = prev)
        IconAction("next", "Next period", action = next)
    }
}

@Composable
internal fun MonthCalendar(
    data: Archive, month: YearMonth, photos: PhotoLibrary, today: LocalDate, open: (LocalDate) -> Unit,
    album: Boolean = false
) {
    val text = if (album) White else Ink
    val minor = if (album) CollectionSoft else Slate
    val panel = if (album) Color.Transparent else White
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(23.dp)).background(panel).padding(horizontal = 11.dp)
        .padding(top = 3.dp, bottom = 12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            daysOfWeek.forEach { day ->
                Box(Modifier.weight(1f).height(29.dp), contentAlignment = Alignment.Center) { Label(day, minor) }
            }
        }
        monthGrid(month).chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                week.forEach { date ->
                    val day = date?.let(data::day)
                    val current = date == today
                    Box(Modifier.weight(1f).heightIn(min = 45.dp).aspectRatio(1.06f)
                        .then(if (date != null) Modifier.semantics {
                            contentDescription = "${date.full()}${if (day?.photo != null) ", saved stamp" else ", empty stamp"}"
                        }.tactileClick { open(date) } else Modifier), contentAlignment = Alignment.Center) {
                        val photo = day?.photo
                        if (date != null && photo != null) {
                            StampFrame(Modifier.sharedStamp(date).fillMaxSize().padding(3.dp), color = White) {
                                Photo(photos, photo, null, Modifier.fillMaxSize(), small = true)
                            }
                            Box(Modifier.align(Alignment.BottomEnd).padding(2.dp).clip(CircleShape)
                                .background(if (day.favorite) Apricot else White).padding(horizontal = 3.dp)) {
                                Label(date.dayOfMonth.toString(), Ink)
                            }
                        } else if (date != null) {
                            Box(Modifier.size(31.dp).clip(CircleShape).background(
                                if (current) if (album) Apricot else Lavender else Color.Transparent),
                                contentAlignment = Alignment.Center) {
                                Label(date.dayOfMonth.toString(), if (current) Ink else text)
                            }
                        }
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
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(CollectionInk).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(1.12f).semantics { contentDescription = "All $length days of $year" }) {
            val columns = 19
            val rows = (length + columns - 1) / columns
            val dx = size.width / columns
            val dy = size.height / rows
            days.forEachIndexed { index, day ->
                val center = Offset((index % columns + .5f) * dx, (index / columns + .5f) * dy)
                val photo = day?.photo
                if (photo == null) drawCircle(CollectionSoft.copy(alpha = .38f), radius = minOf(dx, dy) * .13f, center = center)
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
                    Action(month.title().take(3), { open(month) }, Modifier.weight(1f), background = White, foreground = Ink)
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
                    StampFrame(Modifier.sharedStamp(day.date).fillMaxWidth().aspectRatio(1.08f)) {
                        Photo(photos, checkNotNull(day.photo), day.date.full(), Modifier.fillMaxSize(), small = true)
                    }
                    Label(day.date.short(), Iris)
                }
            }
            repeat(3 - line.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}
