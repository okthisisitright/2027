package com.archive2027.ui

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.composed
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.archive2027.R
import com.archive2027.data.PhotoLibrary
import com.archive2027.domain.Mood
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max

internal val Ink = Color(0xFF232749)
internal val Snow = Color(0xFFF8F9FF)
internal val Raised = Color(0xFFEEF0FA)
internal val Lift = Color(0xFFE4E8FA)
internal val Rule = Color(0xFFD4D9EB)
internal val White = Color(0xFFFEFDFF)
internal val Slate = Color(0xFF555E7C)
internal val Glacier = Color(0xFF414DA1)
internal val Iris = Color(0xFF55539A)
internal val Mint = Color(0xFFDDECF1)
internal val Paper = Color(0xFFFFFCF6)
internal val Rose = Color(0xFFF4D8E1)
internal val Lavender = Color(0xFFD9D7F9)
internal val PaperSlate = Color(0xFF5A5A73)
internal val AccentDark = Color(0xFF63507B)
internal val Apricot = Color(0xFFF8E0CB)
internal val Violet = Color(0xFF7975BB)
internal val CollectionInk = Color(0xFF262749)
internal val CollectionSoft = Color(0xFFD0D1F2)
internal val Danger = Color(0xFF942E52)
internal val LocalReduced = staticCompositionLocalOf { false }
@OptIn(ExperimentalSharedTransitionApi::class)
internal val LocalShared = compositionLocalOf<SharedTransitionScope?> { null }
internal val LocalEntry = compositionLocalOf<AnimatedVisibilityScope?> { null }

internal val Jakarta = FontFamily(
    Font(R.font.jakarta_regular, FontWeight.Normal),
    Font(R.font.jakarta_semibold, FontWeight.SemiBold),
    Font(R.font.jakarta_bold, FontWeight.Bold),
    Font(R.font.jakarta_extra, FontWeight.ExtraBold)
)

internal val LabelStyle = TextStyle(
    fontFamily = Jakarta, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.02.sp, fontFeatureSettings = "tnum"
)
internal val FigureStyle = TextStyle(
    fontFamily = Jakarta, fontSize = 50.sp, lineHeight = 54.sp,
    fontWeight = FontWeight.ExtraBold, letterSpacing = (-2.2).sp, fontFeatureSettings = "tnum"
)

@Composable
internal fun ArchiveTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Glacier, onPrimary = White, background = Snow, onBackground = Ink,
            surface = White, onSurface = Ink, surfaceVariant = Lift, onSurfaceVariant = Slate,
            outline = Rule, secondary = Iris, error = Danger
        ),
        typography = Typography(
            bodyLarge = TextStyle(fontFamily = Jakarta, fontSize = 16.sp, lineHeight = 25.sp),
            bodyMedium = TextStyle(fontFamily = Jakarta, fontSize = 14.sp, lineHeight = 22.sp),
            bodySmall = TextStyle(fontFamily = Jakarta, fontSize = 12.sp, lineHeight = 18.sp),
            titleMedium = TextStyle(fontFamily = Jakarta, fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold),
            titleLarge = TextStyle(fontFamily = Jakarta, fontSize = 23.sp, lineHeight = 29.sp, letterSpacing = (-.85).sp, fontWeight = FontWeight.Bold)
        ),
        content = content
    )
}

@Composable
internal fun Label(text: String, color: Color = Slate, modifier: Modifier = Modifier) =
    Text(text, modifier, color = color, style = LabelStyle)

@Composable
internal fun Heading(text: String, modifier: Modifier = Modifier, color: Color = Ink) =
    Text(text, modifier.semantics { heading() }, color = color, style = TextStyle(
        fontFamily = Jakarta, fontSize = 44.sp, lineHeight = 49.sp,
        letterSpacing = (-2.35).sp, fontWeight = FontWeight.Bold))

@Composable
internal fun Section(text: String, modifier: Modifier = Modifier, color: Color = Ink) =
    Text(text, modifier.semantics { heading() }, color = color, style = MaterialTheme.typography.titleLarge)

@Composable
internal fun Body(text: String, modifier: Modifier = Modifier, color: Color = Slate) =
    Text(text, modifier, color = color, style = MaterialTheme.typography.bodyMedium)

@Composable
internal fun Hairline(color: Color = Rule) = HorizontalDivider(color = color, thickness = 1.dp)

@Composable
internal fun Page(
    modifier: Modifier = Modifier,
    background: Color = Snow,
    horizontal: Int = 22,
    tint: Color = Lift,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(modifier.fillMaxSize().background(Brush.verticalGradient(listOf(tint, background, background))), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 680.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = horizontal.dp).padding(top = 12.dp, bottom = 34.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
            content = content
        )
    }
}

@Composable
internal fun Action(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    background: Color = Glacier,
    foreground: Color = if (background == Glacier || background == Ink) White else Ink
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduced = LocalReduced.current
    val scale by animateFloatAsState(
        if (pressed && !reduced) .955f else 1f,
        if (reduced) snap() else spring(Spring.DampingRatioNoBouncy, 800f), label = "press"
    )
    val fill = when {
        !enabled -> Brush.linearGradient(listOf(Raised, Lift))
        background == Glacier -> Brush.linearGradient(listOf(Color(0xFF5665BC), Glacier, Color(0xFF363B80)))
        else -> Brush.linearGradient(listOf(background, background))
    }
    Box(modifier.minimumInteractiveComponentSize().heightIn(min = 48.dp).graphicsLayer { scaleX = scale; scaleY = scale }
        .clip(CircleShape).background(fill)
        .border(1.dp, if (background == Glacier && enabled) White.copy(alpha = .20f) else Rule.copy(alpha = .65f), CircleShape)
        .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold,
            color = if (enabled) foreground else Slate)
    }
}

@Composable
internal fun ToggleChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.minimumInteractiveComponentSize().heightIn(min = 42.dp).clip(CircleShape)
        .background(if (selected) Ink else White.copy(alpha = .68f))
        .border(1.dp, if (selected) Ink else Rule, CircleShape)
        .clickable(role = Role.RadioButton, onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
        Text(text, color = if (selected) White else Ink, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun Field(
    value: String, change: (String) -> Unit, label: String, modifier: Modifier = Modifier,
    lines: Int = 1, max: Int = 280, keyboard: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default
) {
    OutlinedTextField(value, { if (it.length <= max) change(it) }, modifier.fillMaxWidth(),
        label = { Text(label, style = MaterialTheme.typography.bodySmall) },
        keyboardOptions = keyboard, singleLine = lines == 1, minLines = lines, shape = RoundedCornerShape(13.dp),
        textStyle = MaterialTheme.typography.bodyMedium,
        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Rule, focusedBorderColor = Iris,
            unfocusedContainerColor = White.copy(alpha = .82f), focusedContainerColor = White))
}

@Composable
internal fun Glyph(name: String, color: Color = Ink, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier) {
        val u = size.minDimension / 24
        fun point(x: Float, y: Float) = Offset(x * u, y * u)
        fun line(x: Float, y: Float, a: Float, b: Float) = drawLine(color, point(x, y), point(a, b), 1.55f * u, StrokeCap.Round)
        fun ring(r: Float, x: Float, y: Float) = drawCircle(color, r * u, point(x, y), style = Stroke(1.45f * u))
        fun poly(vararg points: Pair<Int, Int>) = points.toList().zipWithNext().forEach { (a, b) ->
            line(a.first.toFloat(), a.second.toFloat(), b.first.toFloat(), b.second.toFloat())
        }
        when (name) {
            "today" -> {
                drawArc(color, 180f, 180f, false, point(6f, 8.5f), Size(12f * u, 12f * u),
                    style = Stroke(1.65f * u, cap = StrokeCap.Round))
                line(3f, 15f, 21f, 15f)
                line(5f, 19f, 19f, 19f)
                line(12f, 2.5f, 12f, 4.5f)
                line(3.8f, 7.1f, 5.3f, 8.6f)
                line(20.2f, 7.1f, 18.7f, 8.6f)
            }
            "archive" -> {
                poly(6 to 4, 20 to 4, 20 to 17, 6 to 17, 6 to 4)
                poly(3 to 8, 3 to 20, 17 to 20)
                poly(8 to 14, 11 to 10, 14 to 13, 16 to 11, 18 to 14)
                drawCircle(color, 1.15f * u, point(16.5f, 8f))
            }
            "growth" -> {
                drawPath(Path().apply {
                    moveTo(3f * u, 20f * u)
                    cubicTo(5f * u, 13f * u, 8f * u, 14f * u, 10f * u, 17f * u)
                    cubicTo(13f * u, 20f * u, 15f * u, 10f * u, 21f * u, 5f * u)
                }, color, style = Stroke(1.7f * u, cap = StrokeCap.Round))
                poly(16 to 5, 21 to 5, 21 to 10)
            }
            "rewards" -> {
                drawPath(Path().apply {
                    moveTo(3f * u, 7f * u); lineTo(21f * u, 7f * u); lineTo(21f * u, 10f * u)
                    quadraticTo(16f * u, 12f * u, 21f * u, 14f * u)
                    lineTo(21f * u, 17f * u); lineTo(3f * u, 17f * u); lineTo(3f * u, 14f * u)
                    quadraticTo(8f * u, 12f * u, 3f * u, 10f * u); close()
                }, color, style = Stroke(1.55f * u, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                poly(12 to 9, 13 to 11, 15 to 12, 13 to 13, 12 to 15, 11 to 13, 9 to 12, 11 to 11, 12 to 9)
            }
            "yearbook" -> {
                drawPath(Path().apply {
                    moveTo(3f * u, 5f * u)
                    quadraticTo(8f * u, 4f * u, 12f * u, 8f * u)
                    quadraticTo(16f * u, 4f * u, 21f * u, 5f * u)
                    lineTo(21f * u, 17f * u)
                    quadraticTo(16f * u, 16f * u, 12f * u, 21f * u)
                    quadraticTo(8f * u, 16f * u, 3f * u, 17f * u)
                    close()
                }, color, style = Stroke(1.55f * u, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                line(12f, 8f, 12f, 20f)
                line(16f, 8f, 16f, 13f)
            }
            "settings" -> {
                ring(3f, 12f, 12f)
                poly(10 to 2, 14 to 2, 15 to 5, 18 to 5, 20 to 8, 19 to 11, 21 to 13, 20 to 17, 17 to 17,
                    15 to 21, 11 to 22, 9 to 19, 6 to 19, 3 to 16, 5 to 13, 3 to 10, 5 to 6, 8 to 6, 10 to 2)
            }
            "back" -> { poly(13 to 5, 6 to 12, 13 to 19); line(6f, 12f, 21f, 12f) }
            "prev" -> poly(15 to 5, 8 to 12, 15 to 19)
            "next" -> poly(9 to 5, 16 to 12, 9 to 19)
            "plus" -> { line(12f, 5f, 12f, 19f); line(5f, 12f, 19f, 12f) }
            "check" -> poly(5 to 12, 10 to 17, 19 to 7)
            "close" -> { line(5f, 5f, 19f, 19f); line(19f, 5f, 5f, 19f) }
            "star" -> poly(12 to 2, 15 to 9, 22 to 10, 17 to 15, 18 to 22, 12 to 18, 6 to 22, 7 to 15, 2 to 10, 9 to 9, 12 to 2)
            "photo" -> { poly(3 to 4, 21 to 4, 21 to 20, 3 to 20, 3 to 4); poly(3 to 17, 9 to 11, 13 to 15, 16 to 12, 21 to 19); ring(1.2f, 16f, 8f) }
            "mood" -> { ring(8f, 12f, 12f); ring(3f, 14f, 10f) }
            else -> poly(5 to 18, 18 to 5, 18 to 12, 18 to 5, 11 to 5)
        }
    }
}

@Composable
internal fun IconAction(name: String, description: String, color: Color = Ink, action: () -> Unit) {
    Box(Modifier.size(48.dp).tactileClick(onClick = action).clip(CircleShape)
        .semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        Glyph(name, color)
    }
}

@DrawableRes
internal fun Mood.art(): Int = when (this) {
    Mood.GREAT -> R.drawable.stone_great
    Mood.GOOD -> R.drawable.stone_good
    Mood.CALM -> R.drawable.stone_calm
    Mood.FOCUSED -> R.drawable.stone_focused
    Mood.TIRED -> R.drawable.stone_tired
    Mood.STRESSED -> R.drawable.stone_stressed
    Mood.SAD -> R.drawable.stone_sad
    Mood.MIXED -> R.drawable.stone_mixed
}

@Composable
internal fun Stone(mood: Mood, modifier: Modifier = Modifier.size(28.dp)) =
    Image(painterResource(mood.art()), null, modifier, contentScale = ContentScale.Fit)

@Composable
internal fun Photo(
    photos: PhotoLibrary, id: String, description: String?, modifier: Modifier = Modifier, small: Boolean = false
) {
    val bitmap by produceState<Bitmap?>(null, id, small) { value = photos.get(id, small) }
    val image = bitmap
    Box(modifier.background(Lift), contentAlignment = Alignment.Center) {
        if (image != null) Image(image.asImageBitmap(), description, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Glyph("photo", Slate, Modifier.size(17.dp))
    }
}

internal object Perforation : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val pitch = with(density) { 9.dp.toPx() }
        val nx = max(3, (size.width / pitch).toInt())
        val ny = max(3, (size.height / pitch).toInt())
        val w = size.width
        val h = size.height
        val rx = w / nx
        val ry = h / ny
        val r = minOf(rx, ry) * .39f
        val path = Path().apply {
            moveTo(0f, 0f)
            repeat(nx) { i -> val x = i * rx; quadraticTo(x + rx / 2, r * 2, x + rx, 0f) }
            repeat(ny) { i -> val y = i * ry; quadraticTo(w - r * 2, y + ry / 2, w, y + ry) }
            repeat(nx) { i -> val x = w - i * rx; quadraticTo(x - rx / 2, h - r * 2, x - rx, h) }
            repeat(ny) { i -> val y = h - i * ry; quadraticTo(r * 2, y - ry / 2, 0f, y - ry) }
            close()
        }
        return Outline.Generic(path)
    }
}

@Composable
@OptIn(ExperimentalSharedTransitionApi::class)
internal fun Modifier.sharedStamp(date: LocalDate): Modifier {
    val shared = LocalShared.current ?: return this
    val entry = LocalEntry.current ?: return this
    if (LocalReduced.current) return this
    return with(shared) {
        this@sharedStamp.sharedElement(rememberSharedContentState("stamp:$date"), entry,
            boundsTransform = { _, _ -> spring(dampingRatio = .93f, stiffness = 450f) })
    }
}

@Composable
internal fun StampFrame(
    modifier: Modifier = Modifier,
    color: Color = Paper,
    caption: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val padding = if (caption == null) 4.dp else 9.dp
    Column(modifier.clip(Perforation).background(color).padding(padding)) {
        Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(1.dp)), content = content)
        if (caption != null) Label(caption, Ink, Modifier.padding(start = 3.dp, top = 4.dp))
    }
}

@Composable
internal fun rememberMotionSignal(): () -> Unit {
    val haptics = LocalHapticFeedback.current
    return remember(haptics) { { haptics.performHapticFeedback(HapticFeedbackType.LongPress) } }
}

private val monthFormatter = DateTimeFormatter.ofPattern("MMMM", Locale.ROOT)
private val dateFormatter = DateTimeFormatter.ofPattern("MMM d, uuuu", Locale.ROOT)
private val shortFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.ROOT)
internal fun YearMonth.title(): String = format(monthFormatter.withLocale(Locale.getDefault()))
internal fun LocalDate.short(): String = format(shortFormatter.withLocale(Locale.getDefault()))
internal fun LocalDate.full(): String = format(dateFormatter.withLocale(Locale.getDefault()))

@Composable
internal fun <T : Comparable<T>> PeriodArtwork(value: T, content: @Composable (T) -> Unit) {
    val reduced = LocalReduced.current
    AnimatedContent(
        targetState = value,
        transitionSpec = {
            if (reduced) EnterTransition.None togetherWith ExitTransition.None
            else {
                val direction = if (targetState > initialState) 1 else -1
                (slideInHorizontally(tween(320, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { direction * it / 7 }
                    + fadeIn(tween(170, delayMillis = 35))) togetherWith
                    (slideOutHorizontally(tween(220)) { -direction * it / 10 } + fadeOut(tween(130)))
            }
        },
        label = "period",
        content = { content(it) }
    )
}

internal fun Modifier.tactileClick(
    enabled: Boolean = true,
    role: Role = Role.Button,
    onClick: () -> Unit
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduced = LocalReduced.current
    val scale by animateFloatAsState(if (pressed && !reduced) .978f else 1f,
        if (reduced) snap() else spring(dampingRatio = .82f, stiffness = 640f), label = "touch")
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }.clickable(interactionSource = interaction, indication = null, enabled = enabled, role = role, onClick = onClick)
}
