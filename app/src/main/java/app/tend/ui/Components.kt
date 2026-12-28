package app.tend.ui

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.foundation.layout.width
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.tend.ui.theme.Palette

/** The single easing curve used everywhere. */
val Ease = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
fun <T> quick() = tween<T>(160, easing = Ease)
fun <T> settle() = tween<T>(360, easing = Ease)

private val CardShadow = Color(0xFF1F1B16)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TendCard(
    modifier: Modifier = Modifier,
    color: Color = Palette.Paper,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    longClickLabel: String? = null,
    padding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    var m = modifier
        .then(
            if (color == Palette.Paper) {
                Modifier.shadow(2.dp, shape, ambientColor = CardShadow.copy(alpha = 0.04f), spotColor = CardShadow.copy(alpha = 0.06f))
            } else Modifier,
        )
        .clip(shape)
        .background(color)
        .border(1.dp, Palette.Line, shape)
    if (onClick != null || onLongClick != null) {
        m = m.combinedClickable(role = Role.Button, onLongClickLabel = longClickLabel, onClick = { onClick?.invoke() }, onLongClick = onLongClick)
    }
    Column(m.padding(padding), content = content)
}

@Composable
fun IconBadge(icon: String, background: Color = Palette.Cream, tint: Color = Palette.InkSoft, size: Dp = 40.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(background), contentAlignment = Alignment.Center) {
        Icon(iconFor(icon), contentDescription = null, tint = tint, modifier = Modifier.size(size / 2))
    }
}

@Composable
fun ScreenHeader(
    title: String,
    eyebrow: String? = null,
    inset: Dp = 24.dp,
    titleAction: @Composable (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = inset, end = 12.dp, top = 24.dp, bottom = 16.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (eyebrow != null) Text(eyebrow, style = MaterialTheme.typography.bodyMedium, color = Palette.Muted)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f, fill = false).semantics { heading() })
                titleAction?.invoke()
            }
        }
        trailing?.invoke()
    }
}

/** The top of a screen opened from another one: a back arrow and its title. */
@Composable
fun BackBar(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
    }
}

/** One of a few choices; the chosen one fills with sage. */
@Composable
fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    style: TextStyle = MaterialTheme.typography.labelLarge,
) = FilterChip(
    selected = selected,
    onClick = onClick,
    label = { Text(label, style = style) },
    shape = shape,
    colors = FilterChipDefaults.filterChipColors(
        containerColor = Palette.Paper,
        selectedContainerColor = Palette.Sage,
        selectedLabelColor = Palette.Paper,
    ),
    border = FilterChipDefaults.filterChipBorder(enabled = true, selected = selected, selectedBorderColor = Palette.Sage),
    modifier = modifier.heightIn(min = 40.dp).semantics { role = Role.RadioButton }, // one of several, not a tick box
)

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, inset: Dp = 24.dp, icon: String? = null) {
    Row(
        modifier.padding(start = inset, end = inset, top = 24.dp, bottom = 8.dp).semantics(mergeDescendants = true) { heading() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(iconFor(icon), contentDescription = null, tint = Palette.Muted, modifier = Modifier.size(16.dp))
            Spacer(Modifier.size(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelMedium, color = Palette.InkSoft)
    }
}

/** Signature: the sage tick ring marks anything that is done. */
@Composable
fun TickRing(done: Boolean, modifier: Modifier = Modifier) {
    val fill = if (done) Palette.Sage else Color.Transparent
    Box(
        modifier.size(28.dp).clip(CircleShape).background(fill)
            .border(1.5.dp, if (done) Palette.Sage else Palette.Outline, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (done) Icon(Icons.Filled.Check, contentDescription = null, tint = Palette.Paper, modifier = Modifier.size(18.dp))
    }
}

/** A numbered list of things to do. */
@Composable
fun Steps(steps: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        steps.forEachIndexed { i, step ->
            Row {
                Text("${i + 1}", style = MaterialTheme.typography.titleMedium, color = Palette.Sage, modifier = Modifier.width(24.dp))
                Text(step, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

/** A plain list, for things in no particular order. */
@Composable
fun Bullets(lines: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        lines.forEach {
            Row {
                Text("\u2022", style = MaterialTheme.typography.bodyLarge, color = Palette.Sage, modifier = Modifier.width(16.dp))
                Text(it, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

/** A screen of information opened from another one: a title with a back arrow, then cards. */
@Composable
fun InfoPage(title: String, onBack: () -> Unit, content: LazyListScope.() -> Unit) {
    Surface(color = Palette.Cream, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.statusBarsPadding().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            BackBar(title, onBack)
            LazyColumn(Modifier.widthIn(max = 640.dp), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp), content = content)
        }
    }
}

/** A titled card on an [InfoPage]. */
@Composable
fun InfoCard(title: String, color: Color = Palette.Paper, content: @Composable () -> Unit) {
    TendCard(color = color, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            content()
        }
    }
}

/** A card that opens another screen. */
@Composable
fun LinkCard(icon: String, title: String, summary: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TendCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(summary, style = MaterialTheme.typography.bodyMedium, color = Palette.InkSoft)
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = Palette.Muted)
        }
    }
}

/** What went wrong in a dialog, read out as soon as it appears. */
@Composable
fun ErrorText(text: String) = Text(
    text,
    style = MaterialTheme.typography.bodyMedium,
    color = Palette.Clay,
    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
)

@Composable
fun VSpace(h: Dp) = Spacer(Modifier.height(h))

/**
 * The confirm button of a dialog that deletes data. Its dialog ignores taps while another app draws
 * over the screen, so an overlay can't trick someone into confirming (tapjacking).
 */
@Composable
fun DeleteButton(label: String, color: Color = Palette.Clay, onClick: () -> Unit) {
    val view = LocalView.current
    DisposableEffect(view) {
        view.filterTouchesWhenObscured = true
        onDispose { view.filterTouchesWhenObscured = false }
    }
    TextButton(onClick = onClick) { Text(label, color = color) }
}
