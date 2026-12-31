package io.github.tutushubham.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.max

/**
 * The screen background of [DsTheme]: a soft glow from the top centre. It paints what is behind [content] only,
 * so wrap a screen's content in it, not a scaffold that paints its own surface.
 */
@Composable
public fun ScreenBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val gradient = DsTokens.gradient
    Box(
        modifier =
            modifier.drawBehind {
                drawRect(gradient.bottom)
                val radius = max(size.width, size.height) * GLOW_REACH
                if (radius > 0f) {
                    drawRect(
                        Brush.radialGradient(
                            listOf(gradient.top, gradient.bottom),
                            center = Offset(size.width / 2, 0f),
                            radius = radius,
                        ),
                    )
                }
            },
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) { content() }
    }
}

private const val GLOW_REACH = 0.75f

/**
 * A contained card on the [ScreenBackground]. With [onClick] the whole tile is one button; without it the
 * content keeps its own focus stops.
 */
@Composable
public fun Tile(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    val color = MaterialTheme.colorScheme.surfaceContainerLow
    val contentColor = MaterialTheme.colorScheme.onSurface
    val border = BorderStroke(TileBorder, MaterialTheme.colorScheme.outlineVariant)
    val body: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(DsTokens.spacing.m),
            verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.xs),
            content = content,
        )
    }
    if (onClick == null) {
        Surface(modifier = modifier, shape = shape, color = color, contentColor = contentColor, border = border, content = body)
    } else {
        Surface(
            onClick = onClick,
            modifier =
                modifier
                    .defaultMinSize(DsTokens.spacing.touchTarget, DsTokens.spacing.touchTarget)
                    .semantics { role = Role.Button },
            shape = shape,
            color = color,
            contentColor = contentColor,
            border = border,
            content = body,
        )
    }
}

private val TileBorder = 1.dp

/**
 * The one big number of a screen: [value] with its [unit] beside it and [label] under it, read as one item.
 * A value that is not reported is passed as those words; it wraps and is never cut.
 */
@Composable
public fun HeroNumber(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
) {
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(DsTokens.spacing.xs, Alignment.CenterHorizontally)) {
            Text(value, modifier = Modifier.alignByBaseline(), style = DsTokens.numbers.hero.ownDirection(), textAlign = TextAlign.Center)
            unit?.let { Text(it, modifier = Modifier.alignByBaseline(), style = DsTokens.numbers.medium.ownDirection()) }
        }
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium.ownDirection(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
