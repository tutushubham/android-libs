package io.github.tutushubham.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import io.github.tutushubham.designsystem.DarkStatusColors
import io.github.tutushubham.designsystem.DsShapes
import io.github.tutushubham.designsystem.DsSpacing
import io.github.tutushubham.designsystem.LightStatusColors
import io.github.tutushubham.designsystem.StatusColors
import io.github.tutushubham.designsystem.neutralColorScheme

private fun contrast(
    a: Color,
    b: Color,
): Double {
    val (high, low) = listOf(a.luminance(), b.luminance()).sortedDescending()
    return (high + 0.05) / (low + 0.05)
}

@Composable
private fun Swatch(
    name: String,
    color: Color,
    on: Color,
    onName: String,
) {
    // Wraps the contrast onto its own line when the name and contrast do not fit (large font).
    FlowRow(
        modifier = Modifier.fillMaxWidth().background(color).padding(8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(name, color = on, style = MaterialTheme.typography.labelLarge)
        Text("$onName ${"%.1f".format(contrast(on, color))}:1", color = on, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun StatusRoles(
    title: String,
    status: StatusColors,
) {
    Text(title, style = MaterialTheme.typography.titleMedium)
    Swatch("ok", status.ok, status.onOk, "onOk")
    Swatch("okContainer", status.okContainer, status.onOkContainer, "onOkContainer")
    Swatch("caution", status.caution, status.onCaution, "onCaution")
    Swatch("cautionContainer", status.cautionContainer, status.onCautionContainer, "onCautionContainer")
    Swatch("blocked", status.blocked, status.onBlocked, "onBlocked")
    Swatch("blockedContainer", status.blockedContainer, status.onBlockedContainer, "onBlockedContainer")
}

/** Colour roles with measured contrast, status roles in both modes, the type scale, spacing and shapes. */
@Composable
fun TokensScreen() {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Colour roles (neutral scheme)", style = MaterialTheme.typography.headlineSmall)
            listOf(false, true).forEach { dark ->
                val scheme = neutralColorScheme(dark)
                Text(if (dark) "Dark" else "Light", style = MaterialTheme.typography.titleMedium)
                Swatch("primary", scheme.primary, scheme.onPrimary, "onPrimary")
                Swatch("primaryContainer", scheme.primaryContainer, scheme.onPrimaryContainer, "onPrimaryContainer")
                Swatch("secondary", scheme.secondary, scheme.onSecondary, "onSecondary")
                Swatch("tertiary", scheme.tertiary, scheme.onTertiary, "onTertiary")
                Swatch("surface", scheme.surface, scheme.onSurface, "onSurface")
                Swatch("error", scheme.error, scheme.onError, "onError")
            }
            Text("Status roles", style = MaterialTheme.typography.headlineSmall)
            StatusRoles("Light", LightStatusColors)
            StatusRoles("Dark", DarkStatusColors)
            Text("Type scale", style = MaterialTheme.typography.headlineSmall)
            val type = MaterialTheme.typography
            listOf(
                "displaySmall 1,234.5" to type.displaySmall,
                "headlineSmall" to type.headlineSmall,
                "titleLarge" to type.titleLarge,
                "titleMedium" to type.titleMedium,
                "bodyLarge" to type.bodyLarge,
                "bodyMedium" to type.bodyMedium,
                "labelLarge" to type.labelLarge,
                "labelMedium" to type.labelMedium,
            ).forEach { (name, style) -> Text(name, style = style) }
            Text("Spacing", style = MaterialTheme.typography.headlineSmall)
            val spacing = DsSpacing()
            listOf("xs" to spacing.xs, "s" to spacing.s, "m" to spacing.m, "l" to spacing.l, "xl" to spacing.xl).forEach { (name, size) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("$name ${size.value.toInt()}dp", modifier = Modifier.width(96.dp))
                    Box(Modifier.height(16.dp).width(size).background(MaterialTheme.colorScheme.primary))
                }
            }
            Text("Shape", style = MaterialTheme.typography.headlineSmall)
            listOf(
                "extraSmall 4dp" to DsShapes.extraSmall,
                "small 8dp" to DsShapes.small,
                "medium 12dp" to DsShapes.medium,
                "large 16dp" to DsShapes.large,
                "extraLarge 28dp" to DsShapes.extraLarge,
            ).forEach { (name, shape) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).background(MaterialTheme.colorScheme.secondaryContainer, shape))
                    Text(name, modifier = Modifier.padding(start = 16.dp))
                }
            }
        }
    }
}
