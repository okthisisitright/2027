package com.archive2027.ui

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
import androidx.compose.ui.text.style.TextOverflow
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
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Label(date.format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault())), Glacier)
                Label("Day ${date.dayOfYear} of ${date.lengthOfYear()}")
            }
            Heading(date.format(DateTimeFormatter.ofPattern("MMMM d", Locale.getDefault())))
        }

        DailyPrint(day, model, onOpen = { vibrate(); openStamp(date) })

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 94.dp).tactileClick { vibrate(); openJar(month) }
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(White, Mint, Lavender)))
                .border(1.dp, White, RoundedCornerShape(28.dp))
                .padding(start = 17.dp, top = 8.dp, bottom = 8.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Section(day.mood?.label ?: "How did today feel?")
                    Body(if (day.mood == null) "Log your mood" else "View or update your mood")
                }
                Box(Modifier.size(88.dp, 75.dp), contentAlignment = Alignment.Center) {
                    Image(painterResource(R.drawable.jar_crystal), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                    day.mood?.let { Stone(it, Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp).size(19.dp)) }
                }
                Glyph("next", Glacier, Modifier.size(17.dp))
            }
            WeekStrip(archive, date, showMood = true) { selected ->
                if (selected <= date) openStamp(selected)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Section("Checkpoints")
                if (check.due == 0) Action("Set a goal", openGrowth, background = White)
                else Label("${check.completed} of ${check.due} done", Glacier)
            }
            if (check.due == 0) {
                Body("Add a recurring checkpoint to a goal to see it here.")
            } else {
                Column(Modifier.clip(RoundedCornerShape(22.dp)).background(White)) {
                    archive.checkpoints(date).forEachIndexed { index, checkpoint ->
                        if (index > 0) Hairline()
                        CheckpointRow(checkpoint, Completion(checkpoint.id, date) in archive.completions, !busy) {
                            vibrate()
                            model.perform { model.store.toggle(checkpoint.id, date) }
                        }
                    }
                }
                WeekStrip(archive, date, showMood = false) { if (it <= date) openStamp(it) }
                val streak = archive.streak(date)
                if (streak > 0) Label("$streak-day completion streak", Iris)
            }
        }
        DailyReflection(day, model)
    }
}

@Composable
private fun DailyPrint(day: Day, model: ArchiveViewModel, onOpen: () -> Unit) {
    BoxWithConstraints(
        Modifier.fillMaxWidth().heightIn(min = 223.dp).tactileClick(onClick = onOpen)
            .clip(RoundedCornerShape(33.dp))
            .background(Brush.linearGradient(listOf(Color(0xFFF5F5FF), Color(0xFFD9DDF9), Color(0xFFA9B7ED))))
            .border(1.dp, White.copy(alpha = .78f), RoundedCornerShape(33.dp))
    ) {
        val printWidth = (maxWidth * .48f).coerceAtMost(220.dp)
        Canvas(Modifier.matchParentSize()) {
            val center = Offset(size.width * .73f, size.height * .46f)
            listOf(.29f, .47f, .66f).forEach { radius ->
                drawCircle(White.copy(alpha = .56f), size.width * radius, center, style = Stroke(1.dp.toPx()))
            }
            drawArc(White.copy(alpha = .35f), 20f, 135f, false,
                topLeft = Offset(size.width * .42f, size.height * .12f),
                size = Size(size.width * .57f, size.height * .89f), style = Stroke(12.dp.toPx()))
        }
        Box(Modifier.align(Alignment.CenterEnd).padding(end = 18.dp).width(printWidth).aspectRatio(.82f)) {
            Box(Modifier.matchParentSize().graphicsLayer {
                rotationZ = 7f
                translationX = (-5).dp.toPx()
                translationY = 3.dp.toPx()
            }.shadow(9.dp, RoundedCornerShape(3.dp)).background(Color(0xFFB2BDEE), RoundedCornerShape(3.dp)))
            StampFrame((if (day.photo == null) Modifier else Modifier.sharedStamp(day.date))
                .fillMaxSize().graphicsLayer { rotationZ = -7f }.shadow(12.dp, RoundedCornerShape(4.dp)),
                color = White, caption = day.date.short()) {
                if (day.photo != null) Photo(model.photos, day.photo, "Today’s saved photograph", Modifier.fillMaxSize())
                else Image(painterResource(R.drawable.print_alpine), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
        }
        Column(Modifier.align(Alignment.CenterStart).padding(start = 18.dp, top = 21.dp, bottom = 21.dp)
            .width((maxWidth - printWidth - 48.dp).coerceAtLeast(100.dp)), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Section("Daily stamp")
            Text(day.caption.ifBlank { if (day.photo == null) "Save one photo from today." else "Today’s photograph" },
                color = Slate, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(Modifier.size(38.dp).background(Glacier, CircleShape), contentAlignment = Alignment.Center) {
                    Glyph(if (day.photo == null) "plus" else "next", White, Modifier.size(18.dp))
                }
                Label(if (day.photo == null) "Add photo" else "Open", Glacier)
            }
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
            Column(Modifier.weight(1f).heightIn(min = 64.dp).clip(RoundedCornerShape(20.dp))
                .background(if (current) Lift else Color.Transparent)
                .border(1.dp, if (current) Color(0xFFCCD3F0) else Color.Transparent, RoundedCornerShape(20.dp))
                .clickable(enabled = date <= today, role = Role.Button) { open(date) }
                .semantics { contentDescription = "${date.full()}, $status" }.padding(vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Label(date.dayOfWeek.name.take(1), if (current) Glacier else Slate)
                Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                    if (showMood && mood != null) Stone(mood, Modifier.size(19.dp))
                    else if (!showMood && attendance.complete) Glyph("check", Glacier, Modifier.size(17.dp))
                    else if (!showMood && attendance.completed > 0) ProgressRing(attendance.share, Modifier.size(16.dp), 1.5f)
                    else Box(Modifier.size(5.dp).background(Rule, CircleShape))
                }
                Label(date.dayOfMonth.toString(), if (current) Glacier else Slate)
            }
        }
    }
}

@Composable
internal fun CheckpointRow(item: Checkpoint, complete: Boolean, enabled: Boolean, toggle: () -> Unit) {
    val reduced = LocalReduced.current
    val tone by animateColorAsState(if (complete) Glacier else Lift, if (reduced) snap() else tween(190), label = "check color")
    val mark by animateFloatAsState(if (complete) 1f else 0f,
        if (reduced) snap() else spring(dampingRatio = .68f, stiffness = 520f), label = "check mark")
    Row(Modifier.fillMaxWidth().heightIn(min = 55.dp)
        .toggleable(value = complete, enabled = enabled, role = Role.Checkbox) { toggle() }
        .padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(27.dp).background(tone, CircleShape).border(1.dp, if (complete) Glacier else Rule, CircleShape),
            contentAlignment = Alignment.Center) {
            Glyph("check", White, Modifier.size(16.dp).graphicsLayer {
                scaleX = mark
                scaleY = mark
                alpha = mark.coerceIn(0f, 1f)
            })
        }
        Text(item.title, Modifier.padding(start = 12.dp), color = Ink,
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
        else if (day.reflection.isNotBlank()) Label("Saved", Iris)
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
    val imprint = remember { Animatable(0f) }
    var placed by remember { mutableStateOf(false) }
    LaunchedEffect(placed) {
        if (placed) {
            if (!reduced) imprint.animateTo(1f, tween(210, easing = androidx.compose.animation.core.FastOutSlowInEasing))
            close()
        }
    }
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
                settle.snapTo(0f)
                settle.animateTo(1f, spring(dampingRatio = .81f, stiffness = 390f))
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
            Label(day.date.format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault())), Iris)
            Heading(day.date.full())
        }
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp))
            .background(Brush.linearGradient(listOf(Lift, Lavender, White))).padding(18.dp),
            contentAlignment = Alignment.Center) {
            StampFrame((if (day.photo == null) Modifier else Modifier.sharedStamp(day.date))
                .widthIn(max = 360.dp).fillMaxWidth().aspectRatio(1.15f)
                .graphicsLayer {
                    val scale = (.88f + settle.value * .12f) * (1f - imprint.value * .09f)
                    scaleX = scale
                    scaleY = scale
                    rotationZ = if (reduced) 0f else -5f + settle.value * 3.5f + imprint.value * 2f
                    translationY = if (reduced) 0f else ((1f - settle.value) * 26 - imprint.value * 18).dp.toPx()
                }.shadow(12.dp, RoundedCornerShape(4.dp)),
                color = Paper, caption = day.date.short()) {
                val bitmap = selectedPreview
                if (bitmap != null) Image(bitmap.asImageBitmap(), "Selected picture", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else if (existing != null) Photo(model.photos, existing, "Saved picture", Modifier.fillMaxSize())
                else Box(Modifier.fillMaxSize().background(
                    Brush.linearGradient(listOf(Color(0xFFF0F2FD), Color(0xFFD5DBFA))))
                    .clickable { request.launch(arrayOf("image/*")) },
                    contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Glyph("photo", Iris, Modifier.size(38.dp))
                        Body("A photo for this day")
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
            Action(if (hasPhoto) "Replace photo" else "Choose photo", { request.launch(arrayOf("image/*")) },
                enabled = !busy, background = Lift, foreground = Ink)
            if (hasPhoto) Action("Remove", {
                selected = null; selectedPreview = null; cleared = true; favorite = false
            }, enabled = !busy, background = Raised, foreground = Danger)
        }
        Field(caption, { caption = it }, "Stamp caption", lines = 2)
        if (hasPhoto) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).background(Raised)
                .toggleable(favorite, role = Role.Checkbox) { favorite = it }.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Glyph("star", if (favorite) Glacier else Slate)
                Body(if (favorite) "Standout day" else "Mark as a standout day", Modifier.padding(start = 12.dp), Ink)
            }
        }
        Action(when {
            placed -> "Stamp saved"
            cleared && day.photo != null -> "Save removal"
            else -> "Save stamp"
        }, {
            vibrate()
            model.saveStamp(day.date, existing, selected?.let(Uri::parse), caption, favorite) { placed = true }
        }, Modifier.fillMaxWidth(), enabled = !busy && !placed && (hasPhoto || day.photo != null) && (selected == null || selectedPreview != null))
        Hairline()
        Action(if (day.mood == null) "Log mood" else "Mood · ${day.mood.label}",
            { openMood(YearMonth.from(day.date)) }, background = Lift, foreground = Ink)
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
internal fun ProgressRing(fraction: Float, modifier: Modifier, width: Float = 5f, color: Color = Glacier) {
    Canvas(modifier) {
        val stroke = width.dp.toPx()
        val padding = stroke / 2
        drawCircle(Rule, radius = size.minDimension / 2 - padding, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
        if (fraction > 0) drawArc(color, -90f, fraction.coerceIn(0f, 1f) * 360f, false,
            topLeft = Offset(padding, padding), size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
            style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
    }
}
