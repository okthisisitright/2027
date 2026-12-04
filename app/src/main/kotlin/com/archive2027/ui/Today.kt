package com.archive2027.ui

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CancellationException

@Composable
internal fun TodayScreen(
    archive: Archive,
    model: ArchiveViewModel,
    date: LocalDate,
    openStamp: (LocalDate) -> Unit,
    openJar: (YearMonth) -> Unit,
    openGrowth: () -> Unit
) {
    val day = archive.day(date)
    val month = YearMonth.from(date)
    val check = archive.attendance(date)
    val vibrate = rememberMotionSignal()
    val busy by model.saving.collectAsStateWithLifecycle()
    Page {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Label(date.format(DateTimeFormatter.ofPattern("EEEE · uuuu", Locale.getDefault())).caps(), Moss)
                Label("DAY ${date.dayOfYear} / ${date.lengthOfYear()}", Muted)
            }
            Heading(date.format(DateTimeFormatter.ofPattern("MMMM d", Locale.getDefault())))
            DayTicks(date.dayOfYear.toFloat() / date.lengthOfYear())
        }
        Box(Modifier.fillMaxWidth().aspectRatio(1.63f).clip(RoundedCornerShape(20.dp)).background(Raised)
            .clickable(role = Role.Button) { vibrate(); openStamp(date) }) {
            if (day.photo != null) {
                Photo(model.photos, day.photo, "Today’s saved photograph", sharedStamp(date).fillMaxSize())
            } else {
                Image(painterResource(R.drawable.cover_aurora), null, Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop, alignment = Alignment.Center)
            }
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(
                Ink.copy(alpha = .55f), Color.Transparent, Ink.copy(alpha = .93f)))))
            Canvas(Modifier.fillMaxSize().padding(12.dp)) {
                val c = White.copy(alpha = .32f)
                val l = 13.dp.toPx()
                listOf(Offset(0f, 0f), Offset(size.width, 0f), Offset(0f, size.height), Offset(size.width, size.height))
                    .forEach { p ->
                        drawLine(c, p, p + Offset(if (p.x == 0f) l else -l, 0f), 1.dp.toPx())
                        drawLine(c, p, p + Offset(0f, if (p.y == 0f) l else -l), 1.dp.toPx())
                    }
            }
            Label("DAILY STAMP", White, Modifier.align(Alignment.TopStart).padding(18.dp))
            Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(17.dp),
                verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(if (day.photo == null) "One day, one frame." else day.caption.ifBlank { "Today’s stamp" },
                        color = White, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleLarge, maxLines = 2)
                    Text(if (day.photo == null) "Add a photo to keep today." else "View or edit this memory",
                        color = White.copy(alpha = .86f), style = MaterialTheme.typography.bodySmall)
                }
                Box(Modifier.size(43.dp).clip(CircleShape).background(Lime), contentAlignment = Alignment.Center) {
                    Glyph(if (day.photo == null) "plus" else "next", Ink)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Section("Mood")
                Text(month.title(), color = Moss, style = MaterialTheme.typography.bodySmall)
            }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Mint)
                .clickable(role = Role.Button) { openJar(month) }.padding(start = 15.dp, top = 7.dp, bottom = 7.dp, end = 11.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(day.mood?.label ?: "How did today feel?", color = Ink, style = MaterialTheme.typography.titleMedium)
                    Body(if (day.mood == null) "Add a stone to your jar" else "View or update your mood", color = PaperMuted)
                }
                if (day.mood == null) Image(painterResource(R.drawable.mood_jar), null, Modifier.size(58.dp))
                else Stone(day.mood, Modifier.size(46.dp))
                Spacer(Modifier.width(12.dp))
                Glyph("next", Ink, Modifier.size(17.dp))
            }
            WeekStrip(archive, date, showMood = true) { selected ->
                if (selected <= date) openStamp(selected)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Section("Checkpoints")
                if (check.due == 0) Action("Set a goal", openGrowth, background = Lift, foreground = White)
                else Label("${check.completed} / ${check.due}", Lime)
            }
            if (check.due == 0) {
                Body("Create a goal with a daily checkpoint to start tracking your progress.")
            } else {
                archive.checkpoints(date).forEach { checkpoint ->
                    CheckpointRow(checkpoint, Completion(checkpoint.id, date) in archive.completions, !busy) {
                        vibrate()
                        model.perform { model.store.toggle(checkpoint.id, date) }
                    }
                }
                WeekStrip(archive, date, showMood = false) { if (it <= date) openStamp(it) }
                Label("${archive.streak(date)} DAY COMPLETION STREAK", Moss)
            }
        }
        DailyReflection(day, model)
    }
}

@Composable
private fun DayTicks(fraction: Float) {
    Canvas(Modifier.fillMaxWidth().height(5.dp)) {
        val segments = 38
        val interval = size.width / segments
        repeat(segments) { n ->
            drawLine(if ((n + 1f) / segments <= fraction) Moss else Rule,
                Offset(n * interval, size.height / 2), Offset((n + .65f) * interval, size.height / 2), 2.dp.toPx())
        }
    }
}

@Composable
internal fun WeekStrip(archive: Archive, today: LocalDate, showMood: Boolean, open: (LocalDate) -> Unit) {
    val monday = Horizon.WEEK.starts(today)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        (0L..6L).forEach { offset ->
            val date = monday.plusDays(offset)
            val mood = archive.day(date).mood
            val attendance = archive.attendance(date)
            val current = today == date
            val status = if (showMood) mood?.label ?: "No mood" else "${attendance.completed} of ${attendance.due} complete"
            Column(Modifier.weight(1f).heightIn(min = 62.dp).clip(RoundedCornerShape(18.dp))
                .background(if (current) Lift else Raised)
                .border(1.dp, if (current) Moss else Rule, RoundedCornerShape(18.dp))
                .clickable(enabled = date <= today, role = Role.Button) { open(date) }
                .semantics { contentDescription = "${date.full()}, $status" }.padding(vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Label(date.dayOfWeek.name.take(1), if (current) Lime else Muted)
                Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                    if (showMood && mood != null) Stone(mood, Modifier.size(19.dp))
                    else if (!showMood && attendance.complete) Glyph("check", Lime, Modifier.size(17.dp))
                    else if (!showMood && attendance.completed > 0) ProgressRing(attendance.share, Modifier.size(16.dp), 1.5f)
                    else Box(Modifier.size(5.dp).background(Rule, CircleShape))
                }
                Label(date.dayOfMonth.toString(), if (current) Lime else Muted)
            }
        }
    }
}

@Composable
internal fun CheckpointRow(item: Checkpoint, complete: Boolean, enabled: Boolean, toggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 49.dp).clip(RoundedCornerShape(12.dp))
        .background(Raised).toggleable(value = complete, enabled = enabled, role = Role.Checkbox) { toggle() }
        .padding(horizontal = 13.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(if (complete) Lime else Lift)
            .border(1.dp, if (complete) Lime else Rule, CircleShape), contentAlignment = Alignment.Center) {
            if (complete) Glyph("check", Ink, Modifier.size(16.dp))
        }
        Text(item.title, Modifier.padding(start = 11.dp), color = White,
            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
internal fun DailyReflection(day: Day, model: ArchiveViewModel) {
    var input by rememberSaveable(day.date.toString(), day.reflection) { mutableStateOf(day.reflection) }
    val busy by model.saving.collectAsStateWithLifecycle()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Section("Daily reflection")
        Field(input, { input = it }, "What do you want to remember?", lines = 3, max = 8000)
        if (input != day.reflection) Action("Save reflection", {
            model.perform { model.store.reflect(day.date, input); model.show("Reflection saved.") }
        }, enabled = !busy)
        else if (day.reflection.isNotBlank()) Label("SAVED ON THIS DEVICE", Moss)
    }
}

@Composable
internal fun StampScreen(day: Day, model: ArchiveViewModel, close: () -> Unit, openMood: (YearMonth) -> Unit) {
    var selected by rememberSaveable(day.date.toString()) { mutableStateOf<String?>(null) }
    var cleared by rememberSaveable(day.date.toString()) { mutableStateOf(false) }
    var caption by rememberSaveable(day.date.toString()) { mutableStateOf(day.caption) }
    var favorite by rememberSaveable(day.date.toString()) { mutableStateOf(day.favorite) }
    var selectedPreview by remember { mutableStateOf<Bitmap?>(null) }
    val context = LocalContext.current
    val busy by model.saving.collectAsStateWithLifecycle()
    val reduced = LocalReduced.current
    val vibrate = rememberMotionSignal()
    val settle = remember { Animatable(1f) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val resolver = context.contentResolver
            resolver.persistedUriPermissions.filter { it.uri != uri }.forEach {
                runCatching { resolver.releasePersistableUriPermission(it.uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            }
            runCatching { resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            selected = uri.toString()
            cleared = false
        }
    }
    LaunchedEffect(selected) {
        if (selected == null) {
            selectedPreview = null
        } else try {
            selectedPreview = model.photos.preview(Uri.parse(selected))
            if (!reduced) {
                settle.snapTo(.92f)
                settle.animateTo(1f, spring(dampingRatio = .78f, stiffness = 440f))
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            selected = null
            model.show("This image couldn’t be opened. Choose another photo.")
        }
    }
    val existing = day.photo.takeUnless { cleared }
    val hasPhoto = existing != null || selectedPreview != null
    Page {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Label(day.date.dayOfWeek.name, Moss)
            Heading(day.date.full())
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            StampFrame((if (day.photo == null) Modifier else sharedStamp(day.date))
                .widthIn(max = 360.dp).fillMaxWidth().aspectRatio(1.15f)
                .graphicsLayer { scaleX = settle.value; scaleY = settle.value },
                caption = "${day.date}   •   2027") {
                val bitmap = selectedPreview
                if (bitmap != null) Image(bitmap.asImageBitmap(), "Selected picture", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else if (existing != null) Photo(model.photos, existing, "Saved picture", Modifier.fillMaxSize())
                else Box(Modifier.fillMaxSize().background(Ink).clickable { request.launch(arrayOf("image/*")) },
                    contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Glyph("photo", Moss, Modifier.size(38.dp))
                        Body("A photo for this day")
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
            Action(if (hasPhoto) "Replace photo" else "Choose photo", { request.launch(arrayOf("image/*")) },
                enabled = !busy, background = Lift, foreground = White)
            if (hasPhoto) Action("Remove", {
                selected = null; selectedPreview = null; cleared = true; favorite = false
            }, enabled = !busy, background = Raised, foreground = Rose)
        }
        Field(caption, { caption = it }, "Stamp caption", lines = 2)
        if (hasPhoto) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).background(Raised)
                .toggleable(favorite, role = Role.Checkbox) { favorite = it }.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Glyph("star", if (favorite) Lime else Muted)
                Body(if (favorite) "Standout day" else "Mark as a standout day", Modifier.padding(start = 12.dp), White)
            }
        }
        Action(if (cleared && day.photo != null) "Save removal" else "Save stamp", {
            vibrate()
            model.saveStamp(day.date, existing, selected?.let(Uri::parse), caption, favorite, close)
        }, Modifier.fillMaxWidth(), enabled = !busy && (hasPhoto || day.photo != null) && (selected == null || selectedPreview != null))
        Hairline()
        Action(if (day.mood == null) "Log mood" else "Mood · ${day.mood.label}",
            { openMood(YearMonth.from(day.date)) }, background = Lift, foreground = White)
        DailyReflection(day, model)
        StampCheckpoints(day.date, model)
    }
}

@Composable
private fun StampCheckpoints(date: LocalDate, model: ArchiveViewModel) {
    val archive by model.state.collectAsStateWithLifecycle()
    val data = archive ?: return
    val items = data.checkpoints(date)
    val busy by model.saving.collectAsStateWithLifecycle()
    if (items.isNotEmpty() && date <= LocalDate.now()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Section("Day’s checkpoints")
            items.forEach { checkpoint ->
                CheckpointRow(checkpoint, Completion(checkpoint.id, date) in data.completions, !busy) {
                    model.perform { model.store.toggle(checkpoint.id, date) }
                }
            }
        }
    }
}

@Composable
internal fun ProgressRing(fraction: Float, modifier: Modifier, width: Float = 5f, color: Color = Lime) {
    Canvas(modifier) {
        val stroke = width.dp.toPx()
        val padding = stroke / 2
        drawCircle(Rule, radius = size.minDimension / 2 - padding, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
        if (fraction > 0) drawArc(color, -90f, fraction.coerceIn(0f, 1f) * 360f, false,
            topLeft = Offset(padding, padding), size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
            style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
    }
}
