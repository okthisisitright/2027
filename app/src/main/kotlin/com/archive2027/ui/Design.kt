package com.archive2027.ui

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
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

internal val Ink = Color(0xFF101715)
internal val Raised = Color(0xFF19231F)
internal val Lift = Color(0xFF24322B)
internal val Rule = Color(0xFF34443B)
internal val White = Color(0xFFF1F4E8)
internal val Muted = Color(0xFFADBCB1)
internal val Lime = Color(0xFFD4F578)
internal val Moss = Color(0xFFA9CAA8)
internal val Mint = Color(0xFFDEEDD7)
internal val Paper = Color(0xFFF4F0E8)
internal val Rose = Color(0xFFF3BBD0)
internal val Lavender = Color(0xFFC8C6FB)
internal val PaperMuted = Color(0xFF45584E)
internal val AccentDark = Color(0xFF314921)
internal val LocalReduced = staticCompositionLocalOf { false }
@OptIn(ExperimentalSharedTransitionApi::class)
internal val LocalShared = compositionLocalOf<SharedTransitionScope?> { null }
internal val LocalEntry = compositionLocalOf<AnimatedVisibilityScope?> { null }

internal val Manrope = FontFamily(
    Font(R.font.manrope_regular, FontWeight.Normal),
    Font(R.font.manrope_semibold, FontWeight.SemiBold),
    Font(R.font.manrope_bold, FontWeight.Bold),
    Font(R.font.manrope_extra, FontWeight.ExtraBold)
)

internal val LabelStyle = TextStyle(
    fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 0.8.sp
)
internal val FigureStyle = TextStyle(
    fontFamily = Manrope, fontSize = 43.sp, lineHeight = 46.sp,
    fontWeight = FontWeight.ExtraBold, letterSpacing = (-2.2).sp, fontFeatureSettings = "tnum"
)

@Composable
internal fun ArchiveTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Lime, onPrimary = Ink, background = Ink, onBackground = White,
            surface = Raised, onSurface = White, surfaceVariant = Lift, onSurfaceVariant = Muted,
            outline = Rule, secondary = Lavender, error = Rose
        ),
        typography = Typography(
            bodyLarge = TextStyle(fontFamily = Manrope, fontSize = 16.sp, lineHeight = 25.sp),
            bodyMedium = TextStyle(fontFamily = Manrope, fontSize = 14.sp, lineHeight = 22.sp),
            bodySmall = TextStyle(fontFamily = Manrope, fontSize = 12.sp, lineHeight = 18.sp),
            titleMedium = TextStyle(fontFamily = Manrope, fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold),
            titleLarge = TextStyle(fontFamily = Manrope, fontSize = 23.sp, lineHeight = 29.sp, fontWeight = FontWeight.ExtraBold)
        ),
        content = content
    )
}

@Composable
internal fun Label(text: String, color: Color = Muted, modifier: Modifier = Modifier) =
    Text(text, modifier, color = color, style = LabelStyle)

@Composable
internal fun Heading(text: String, modifier: Modifier = Modifier, color: Color = White) =
    Text(text, modifier.semantics { heading() }, color = color, style = TextStyle(
        fontFamily = Manrope, fontSize = 39.sp, lineHeight = 43.sp,
        letterSpacing = (-1.8).sp, fontWeight = FontWeight.ExtraBold))

@Composable
internal fun Section(text: String, modifier: Modifier = Modifier, color: Color = White) =
    Text(text, modifier.semantics { heading() }, color = color, style = MaterialTheme.typography.titleLarge)

@Composable
internal fun Body(text: String, modifier: Modifier = Modifier, color: Color = Muted) =
    Text(text, modifier, color = color, style = MaterialTheme.typography.bodyMedium)

@Composable
internal fun Hairline(color: Color = Rule) = HorizontalDivider(color = color, thickness = 1.dp)

@Composable
internal fun Page(
    modifier: Modifier = Modifier,
    background: Color = Ink,
    horizontal: Int = 22,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(modifier.fillMaxSize().background(background), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 680.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = horizontal.dp).padding(top = 14.dp, bottom = 38.dp),
            verticalArrangement = Arrangement.spacedBy(19.dp),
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
    background: Color = Lime,
    foreground: Color = Ink
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduced = LocalReduced.current
    val scale by animateFloatAsState(
        if (pressed && !reduced) .975f else 1f,
        if (reduced) snap() else spring(Spring.DampingRatioNoBouncy, 800f), label = "press"
    )
    Box(modifier.minimumInteractiveComponentSize().heightIn(min = 48.dp).graphicsLayer { scaleX = scale; scaleY = scale }
        .clip(RoundedCornerShape(13.dp)).background(if (enabled) background else Lift)
        .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.ExtraBold,
            color = if (enabled) foreground else Muted)
    }
}

@Composable
internal fun ToggleChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.minimumInteractiveComponentSize().heightIn(min = 42.dp).clip(CircleShape)
        .background(if (selected) Lime else Raised)
        .border(1.dp, if (selected) Lime else Rule, CircleShape)
        .clickable(role = Role.RadioButton, onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
        Text(text, color = if (selected) Ink else White, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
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
        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Rule, focusedBorderColor = Moss,
            unfocusedContainerColor = Raised, focusedContainerColor = Raised))
}

@Composable
internal fun Glyph(name: String, color: Color = White, modifier: Modifier = Modifier.size(22.dp)) {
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
                ring(5f, 12f, 12f)
                line(12f, 1.5f, 12f, 4f); line(12f, 20f, 12f, 22.5f)
                line(1.5f, 12f, 4f, 12f); line(20f, 12f, 22.5f, 12f)
                line(4.5f, 4.5f, 6.4f, 6.4f); line(17.6f, 17.6f, 19.5f, 19.5f)
                line(4.5f, 19.5f, 6.4f, 17.6f); line(17.6f, 6.4f, 19.5f, 4.5f)
            }
            "archive" -> {
                poly(3 to 6, 21 to 6, 21 to 21, 3 to 21, 3 to 6)
                line(3f, 10f, 21f, 10f); line(7f, 3f, 7f, 7f); line(17f, 3f, 17f, 7f)
                line(8f, 15.5f, 10f, 15.5f); line(14f, 15.5f, 16f, 15.5f)
            }
            "growth" -> {
                poly(3 to 20, 9 to 13, 13 to 16, 21 to 5)
                poly(15 to 5, 21 to 5, 21 to 11)
            }
            "rewards" -> {
                poly(3 to 7, 21 to 7, 21 to 10, 18 to 12, 21 to 14, 21 to 17, 3 to 17, 3 to 14, 6 to 12, 3 to 10, 3 to 7)
                line(12f, 9f, 12f, 10f); line(12f, 12f, 12f, 13f); line(12f, 15f, 12f, 16f)
            }
            "yearbook" -> {
                poly(3 to 5, 8 to 5, 12 to 8, 16 to 5, 21 to 5, 21 to 18, 16 to 18, 12 to 21, 8 to 18, 3 to 18, 3 to 5)
                line(12f, 8f, 12f, 21f)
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
internal fun IconAction(name: String, description: String, color: Color = White, action: () -> Unit) {
    Box(Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = action)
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
        else Glyph("photo", Muted, Modifier.size(17.dp))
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
internal fun sharedStamp(date: LocalDate): Modifier {
    val shared = LocalShared.current ?: return Modifier
    val entry = LocalEntry.current ?: return Modifier
    if (LocalReduced.current) return Modifier
    return with(shared) {
        Modifier.sharedElement(rememberSharedContentState("stamp:$date"), entry,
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
internal fun String.caps(): String = uppercase(Locale.getDefault())
