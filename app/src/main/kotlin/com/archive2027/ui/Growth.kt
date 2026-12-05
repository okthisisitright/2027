package com.archive2027.ui

import android.app.DatePickerDialog
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.archive2027.ArchiveViewModel
import com.archive2027.data.uuid
import com.archive2027.domain.*
import java.time.LocalDate
import java.time.YearMonth

@Composable
internal fun GrowthScreen(data: Archive, model: ArchiveViewModel, date: LocalDate) {
    var period by rememberSaveable { mutableStateOf(Horizon.MONTH.name) }
    var selection by rememberSaveable { mutableStateOf<String?>(null) }
    var goalFilter by rememberSaveable { mutableStateOf<String?>(null) }
    val horizon = Horizon.valueOf(period)
    val start = horizon.starts(date)
    val pastGoal = data.goals.any { it.retired != null || it.ends < date }
    val goals = data.goals.filter { goalFilter == null || it.horizon.name == goalFilter }
    Page {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Heading("Growth", Modifier.weight(1f))
            Action("+ New goal", { selection = "new" })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf(Horizon.WEEK, Horizon.MONTH, Horizon.QUARTER, Horizon.YEAR).forEach { type ->
                ToggleChip(type.name.lowercase().replaceFirstChar(Char::uppercaseChar),
                    horizon == type, { period = type.name })
            }
        }
        ProgressSummary(data, start, date, horizon.label)
        ActivityBars(data, date)
        Section("Goals")
        if (data.goals.isEmpty()) {
            Body("Set a goal for the year, quarter, month or week. Add repeatable checkpoints to make it part of your day.")
            Action("Create a goal", { selection = "new" }, background = Lift, foreground = Ink)
        } else {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                ToggleChip("All", goalFilter == null, { goalFilter = null })
                listOf(Horizon.YEAR to "Year", Horizon.QUARTER to "Quarter", Horizon.MONTH to "Month", Horizon.WEEK to "Week").forEach { (type, label) ->
                    ToggleChip(label, goalFilter == type.name, { goalFilter = type.name })
                }
            }
            if (goals.isEmpty()) Body("There are no goals for this period.")
            val visible = goals.filter { it.retired == null && it.ends >= date }
            visible.forEach { GoalRow(it, data, date) { selection = it.id } }
            if (pastGoal) {
                val past = goals - visible.toSet()
                if (past.isNotEmpty()) Section("Past goals")
                past.forEach { GoalRow(it, data, date) { selection = it.id } }
            }
        }
    }
    selection?.let { id ->
        val goal = data.goals.firstOrNull { it.id == id }
        GoalEditor(goal, data.checkpoints.filter { it.goal == id && it.retired == null }, date, model) { selection = null }
    }
}

@Composable
internal fun ProgressSummary(data: Archive, start: LocalDate, end: LocalDate, period: String) {
    val count = remember(data, start, end) { data.attendance(start, end) }
    val categories = remember(data, start, end) {
        data.goals.filter { it.starts <= end && it.ends >= start }.groupBy(Goal::category)
            .mapValues { (_, goals) -> goals.sumOf { goal -> data.attendance(start, end, goal.id).completed } }
            .filterValues { it > 0 }.toList().sortedByDescending { it.second }
    }
    val reduced = LocalReduced.current
    val share by animateFloatAsState(count.share, if (reduced) snap() else spring(dampingRatio = .87f, stiffness = 300f), label = "completion")
    val streak = if (end < start) 0 else data.streak(end)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp))
        .background(Brush.linearGradient(listOf(White, Color(0xFFE4E6FA), Color(0xFFCCD2F4))))
        .border(1.dp, White, RoundedCornerShape(32.dp)).padding(horizontal = 17.dp, vertical = 15.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Label("$period checkpoints", Glacier)
                Text(if (count.due > 0) "${count.percent}%" else "–", color = Ink,
                    style = FigureStyle.copy(fontSize = 57.sp, lineHeight = 64.sp, letterSpacing = (-3.6).sp))
                Body(if (count.due > 0) "${count.completed} of ${count.due} complete" else "No checkpoints due", color = Slate)
                if (streak > 0) Label("$streak-day streak", Glacier)
            }
            Box(Modifier.size(116.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val rim = 9.dp.toPx()
                    val padding = rim / 2
                    val dimension = Size(size.width - rim, size.height - rim)
                    drawCircle(White.copy(alpha = .64f), radius = size.width * .36f)
                    drawArc(White, 128f, 284f, false, Offset(padding, padding), dimension, style = Stroke(rim, cap = StrokeCap.Round))
                    if (share > 0f) drawArc(Brush.sweepGradient(listOf(Glacier, Violet, Color(0xFF9CCBF4), Glacier)),
                        128f, 284f * share, false, Offset(padding, padding), dimension,
                        style = Stroke(rim, cap = StrokeCap.Round))
                    drawCircle(Glacier.copy(alpha = .15f), radius = size.width * .32f, style = Stroke(1.dp.toPx()))
                }
                Glyph("growth", Glacier, Modifier.size(37.dp))
            }
        }
        if (categories.isNotEmpty()) {
            Hairline()
            Label("By category")
            Row(Modifier.fillMaxWidth().height(7.dp).clip(CircleShape), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                categories.forEachIndexed { i, (_, done) ->
                    Spacer(Modifier.weight(done.toFloat()).fillMaxHeight().background(chartColor(i)))
                }
            }
            categories.forEachIndexed { index, pair ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).background(chartColor(index), CircleShape))
                    Body(pair.first, Modifier.weight(1f).padding(start = 8.dp), Ink)
                    Label(pair.second.toString())
                }
            }
        }
    }
}

private fun chartColor(index: Int) = listOf(Glacier, Lavender, Rose, Iris, Color(0xFFE5CD87))[index % 5]

@Composable
private fun ActivityBars(data: Archive, date: LocalDate) {
    val week = Horizon.WEEK.starts(date)
    val days = List(7) { week.plusDays(it.toLong()) }
    val values = days.map { if (it <= date) data.attendance(it) else Attendance(0, 0) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 3.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Section("This week")
        Canvas(Modifier.fillMaxWidth().height(78.dp).semantics {
            contentDescription = days.zip(values).joinToString { (day, value) -> "${day.short()}: ${value.completed} of ${value.due}" }
        }) {
            val width = size.width / 7
            repeat(3) { index ->
                val y = size.height * (index + 1) / 3
                drawLine(Rule, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            }
            values.forEachIndexed { i, value ->
                val middle = (i + .5f) * width
                val bar = width * .29f
                val height = (size.height - 5.dp.toPx()) * value.share
                if (height > 0) drawRoundRect(
                    Brush.verticalGradient(listOf(if (days[i] == date) Violet else Glacier, Color(0xFFB8C7F1))),
                    Offset(middle - bar / 2, size.height - height), Size(bar, height), CornerRadius(5.dp.toPx()))
                else drawCircle(if (days[i] == date) Glacier else Rule, 2.8.dp.toPx(), Offset(middle, size.height - 3.dp.toPx()))
            }
        }
        Row(Modifier.fillMaxWidth()) {
            days.forEach { day -> Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Label(day.dayOfWeek.name.take(1), if (day == date) Glacier else Slate)
            } }
        }
    }
}

@Composable
internal fun GoalRow(goal: Goal, data: Archive, date: LocalDate, edit: (() -> Unit)? = null) {
    val activity = remember(data, goal, date) { data.attendance(goal.starts, minOf(goal.ends, date), goal.id) }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(21.dp)).background(White).border(1.dp, Rule, RoundedCornerShape(21.dp))
        .then(if (edit != null) Modifier.tactileClick(onClick = edit) else Modifier).padding(13.dp),
        verticalAlignment = Alignment.CenterVertically) {
        ProgressRing(activity.share, Modifier.size(40.dp), 3f, if (goal.achieved != null) Iris else Glacier)
        Column(Modifier.weight(1f).padding(horizontal = 11.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(goal.title, color = Ink, style = MaterialTheme.typography.titleMedium)
            Body("${goal.category} · ${goal.horizon.label} · ${activity.completed}/${activity.due}", color = Slate)
            if (goal.outcome.isNotBlank()) Body(goal.outcome, color = Ink)
            if (goal.achieved != null) Label("Achieved ${goal.achieved.short()}", Iris)
        }
        if (edit != null) Glyph("next", Slate, Modifier.size(17.dp))
    }
}

private data class CheckDraft(val id: String?, val title: String)

@Composable
private fun GoalEditor(goal: Goal?, checkpoints: List<Checkpoint>, today: LocalDate, model: ArchiveViewModel, close: () -> Unit) {
    var title by rememberSaveable { mutableStateOf(goal?.title.orEmpty()) }
    var category by rememberSaveable { mutableStateOf(goal?.category.orEmpty()) }
    var outcome by rememberSaveable { mutableStateOf(goal?.outcome.orEmpty()) }
    var type by rememberSaveable { mutableStateOf(goal?.horizon?.name ?: Horizon.YEAR.name) }
    var date by rememberSaveable { mutableStateOf((goal?.starts ?: today).toString()) }
    val drafts = remember { mutableStateListOf<CheckDraft>().apply {
        addAll(checkpoints.map { CheckDraft(it.id, it.title) })
        if (isEmpty()) add(CheckDraft(null, ""))
    } }
    val horizon = Horizon.valueOf(type)
    val anchor = LocalDate.parse(date)
    val start = goal?.starts ?: horizon.starts(anchor)
    val end = goal?.ends ?: horizon.ends(start)
    val context = LocalContext.current
    val busy by model.saving.collectAsStateWithLifecycle()
    FormDialog(if (goal == null) "New goal" else "Edit goal", close) {
        Field(title, { title = it }, "Goal", max = 100)
        Field(category, { category = it }, "Category", max = 60)
        if (goal == null) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(Horizon.YEAR to "Year", Horizon.QUARTER to "Quarter", Horizon.MONTH to "Month", Horizon.WEEK to "Week").forEach { (h, label) ->
                    ToggleChip(label, type == h.name, { type = h.name })
                }
            }
            Action("Choose period date", {
                DatePickerDialog(context, { _, year, month, day -> date = LocalDate.of(year, month + 1, day).toString() },
                    anchor.year, anchor.monthValue - 1, anchor.dayOfMonth).show()
            }, background = Lift, foreground = Ink)
        }
        Label("${start.full()} – ${end.full()}", Iris)
        Section("Daily checkpoints")
        drafts.forEachIndexed { i, draft ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Field(draft.title, { drafts[i] = draft.copy(title = it) }, "Checkpoint ${i + 1}", Modifier.weight(1f), max = 100)
                IconAction("close", "Remove checkpoint ${i + 1}", Slate) { drafts.removeAt(i) }
            }
        }
        if (drafts.size < 24) Action("+ Add checkpoint", { drafts.add(CheckDraft(null, "")) }, background = Lift, foreground = Ink)
        Field(outcome, { outcome = it }, "Outcome or milestone note", lines = 2, max = 4000)
        val valid = title.isNotBlank() && category.isNotBlank() && !busy
        fun save(achieve: Boolean) {
            val stored = Goal(goal?.id ?: uuid(), title, category, horizon, start, end, outcome)
            model.perform {
                model.store.saveGoal(stored, checkpoints, drafts.filter { it.title.isNotBlank() }.map { it.id to it.title }, today)
                if (achieve) model.store.achieve(stored, today)
                close()
            }
        }
        Action("Save goal", { save(false) }, Modifier.fillMaxWidth(), enabled = valid)
        if (goal != null && goal.achieved == null && goal.retired == null && start <= today) {
            Action("Mark achieved", { save(true) }, Modifier.fillMaxWidth(), enabled = valid, background = Lavender)
        }
        if (goal != null && goal.retired == null) Action("Retire goal", {
            model.perform { model.store.retireGoal(goal.id, today); close() }
        }, enabled = !busy, background = Lift, foreground = Danger)
    }
}

@Composable
internal fun FormDialog(title: String, close: () -> Unit, body: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxWidth().padding(18.dp).imePadding(), contentAlignment = Alignment.Center) {
            Surface(Modifier.widthIn(max = 520.dp).fillMaxWidth(), shape = RoundedCornerShape(29.dp), color = Snow) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Section(title, Modifier.weight(1f))
                        IconAction("close", "Close dialog", Slate, close)
                    }
                    body()
                }
            }
        }
    }
}
