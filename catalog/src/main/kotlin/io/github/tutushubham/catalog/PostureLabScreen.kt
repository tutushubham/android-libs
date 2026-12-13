package io.github.tutushubham.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.designsystem.Fold
import io.github.tutushubham.designsystem.FoldOrientation
import io.github.tutushubham.designsystem.TabletopLayout
import io.github.tutushubham.designsystem.TwoPane
import kotlin.math.roundToInt

enum class LabPosture { Closed, Flat, Book, Tabletop }

private val widths = listOf(360, 411, 600, 840)
private const val HEIGHT = 480
private const val HINGE = 16

/**
 * A fold simulator: pick a width, a posture, where the fold is and whether it hides content, and see the
 * layouts place themselves. The tinted band is the safe zone nothing may cross. A test aid, not a user feature.
 */
@Composable
// The SliderState overload adds nothing to a test aid; move when the value overload is removed.
@Suppress("DEPRECATION")
fun PostureLabScreen(
    initialWidth: Int = 840,
    initialPosture: LabPosture = LabPosture.Book,
) {
    var width by rememberSaveable { mutableIntStateOf(initialWidth) }
    var posture by rememberSaveable { mutableStateOf(initialPosture) }
    var position by rememberSaveable { mutableFloatStateOf(0.5f) }
    var occluding by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Window width", style = MaterialTheme.typography.titleMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            widths.forEach { FilterChip(selected = it == width, onClick = { width = it }, label = { Text("$it") }) }
        }
        Text("Posture", style = MaterialTheme.typography.titleMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LabPosture.entries.forEach { FilterChip(selected = it == posture, onClick = { posture = it }, label = { Text(it.name) }) }
        }
        Text("Fold position ${(position * 100).roundToInt()}%")
        Slider(
            value = position,
            onValueChange = { position = it },
            valueRange = 0.2f..0.8f,
            modifier =
                Modifier.semantics {
                    contentDescription = "Fold position"
                    // The range is 20-80%; without this TalkBack reads the share of the range.
                    stateDescription = "${(position * 100).roundToInt()}%"
                },
        )
        // The whole row toggles, so the switch is announced with its label.
        Row(
            modifier =
                Modifier
                    .heightIn(min = 48.dp)
                    .toggleable(value = occluding, role = Role.Switch) { occluding = it },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Switch(checked = occluding, onCheckedChange = null)
            Text("The hinge hides content")
        }
        SimulatedWindow(width, posture, position, occluding)
    }
}

@Composable
private fun SimulatedWindow(
    width: Int,
    posture: LabPosture,
    position: Float,
    occluding: Boolean,
) {
    val density = LocalDensity.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    val shownWidth = if (posture == LabPosture.Closed) widths.first() else width
    val local =
        with(density) {
            when (posture) {
                LabPosture.Book -> {
                    val x = (shownWidth.dp.toPx() * position).roundToInt()
                    val half = (HINGE.dp.toPx() / 2).roundToInt()
                    IntRect(x - half, 0, x + half, HEIGHT.dp.roundToPx())
                }

                LabPosture.Tabletop -> {
                    val y = (HEIGHT.dp.toPx() * position).roundToInt()
                    val half = (HINGE.dp.toPx() / 2).roundToInt()
                    IntRect(0, y - half, shownWidth.dp.roundToPx(), y + half)
                }

                else -> {
                    null
                }
            }
        }
    val fold =
        local?.let {
            Fold(
                bounds =
                    IntRect(
                        it.left + origin.x.roundToInt(),
                        it.top + origin.y.roundToInt(),
                        it.right + origin.x.roundToInt(),
                        it.bottom + origin.y.roundToInt(),
                    ),
                orientation = if (posture == LabPosture.Book) FoldOrientation.Vertical else FoldOrientation.Horizontal,
                halfOpened = true,
                occluding = occluding,
            )
        }
    val info = AdaptiveInfo.of(shownWidth.dp, HEIGHT.dp, fold)
    Box(Modifier.horizontalScroll(rememberScrollState())) {
        Box(
            Modifier
                .size(shownWidth.dp, HEIGHT.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline)
                .onGloballyPositioned { origin = it.positionInWindow() },
        ) {
            if (posture == LabPosture.Tabletop) {
                TabletopLayout(info = info, top = { Sample("Top region") }, bottom = { Sample("Bottom region") })
            } else {
                TwoPane(info = info, first = { Sample("First pane") }, second = { Sample("Second pane") })
            }
            local?.let { SafeZone(it, posture) }
        }
    }
}

@Composable
private fun Sample(name: String) {
    Box(
        Modifier.fillMaxWidth().height(120.dp).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(name, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@Composable
private fun SafeZone(
    fold: IntRect,
    posture: LabPosture,
) {
    val density = LocalDensity.current
    with(density) {
        val margin = 16.dp
        val zone =
            if (posture == LabPosture.Book) {
                Modifier.offset(x = fold.left.toDp() - margin).width(fold.width.toDp() + margin * 2).fillMaxSize()
            } else {
                Modifier.offset(y = fold.top.toDp() - margin).height(fold.height.toDp() + margin * 2).fillMaxWidth()
            }
        Box(zone.background(MaterialTheme.colorScheme.error.copy(alpha = 0.18f)))
    }
}
