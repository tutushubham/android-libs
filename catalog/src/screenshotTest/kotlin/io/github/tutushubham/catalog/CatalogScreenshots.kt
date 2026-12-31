package io.github.tutushubham.catalog

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.android.tools.screenshot.PreviewTest
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.designsystem.DsTheme
import io.github.tutushubham.designsystem.DsTokens
import io.github.tutushubham.designsystem.FillCell
import io.github.tutushubham.designsystem.TabletopLayout
import io.github.tutushubham.designsystem.TwoPane
import io.github.tutushubham.designsystem.neutralColorScheme
import io.github.tutushubham.testing.PreviewAdaptive
import io.github.tutushubham.testing.bookFold
import io.github.tutushubham.testing.tabletopFold

@Composable
private fun Themed(
    dark: Boolean = false,
    content: @Composable () -> Unit,
) {
    DsTheme(colorScheme = neutralColorScheme(dark), darkTheme = dark, reducedMotion = true, content = content)
}

class CatalogScreenshots {
    @PreviewTest
    @PreviewAdaptive
    @Composable
    fun CatalogIndexPreview() {
        Themed { CatalogIndex(catalogEntries) }
    }

    @PreviewTest
    @PreviewAdaptive
    @Composable
    fun TokensPreview() {
        Themed { TokensScreen() }
    }

    @PreviewTest
    @Preview(widthDp = 400, heightDp = 2400, showBackground = true)
    @Composable
    fun TokensFullPreview() {
        Themed { TokensScreen() }
    }

    @PreviewTest
    @Preview(widthDp = 400, heightDp = 700, showBackground = true)
    @Preview(widthDp = 900, heightDp = 400, showBackground = true)
    @Composable
    fun FoundationPreview() {
        Themed { FoundationScreen() }
    }

    @PreviewTest
    @Preview(widthDp = 400, heightDp = 700, showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
    @Composable
    fun FoundationDarkPreview() {
        Themed(dark = true) { FoundationScreen() }
    }

    @PreviewTest
    @Preview(widthDp = 360, heightDp = 900, showBackground = true, fontScale = 2f)
    @Composable
    fun FoundationLargeFontPreview() {
        Themed { FoundationScreen() }
    }

    @PreviewTest
    @Preview(widthDp = 400, heightDp = 700, showBackground = true)
    @Composable
    fun FoundationRtlPreview() {
        Rtl { FoundationScreen() }
    }

    @PreviewTest
    @Preview(widthDp = 400, heightDp = 1000, showBackground = true)
    @Composable
    fun ChartsPreview() {
        Themed { ChartsScreen() }
    }

    @PreviewTest
    @Preview(widthDp = 400, heightDp = 1000, showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
    @Composable
    fun ChartsDarkPreview() {
        Themed(dark = true) { ChartsScreen() }
    }

    @PreviewTest
    @Preview(widthDp = 360, heightDp = 2000, showBackground = true, fontScale = 2f)
    @Composable
    fun ChartsLargeFontPreview() {
        Themed { ChartsScreen() }
    }

    @PreviewTest
    @Preview(widthDp = 400, heightDp = 1000, showBackground = true)
    @Composable
    fun ChartsRtlPreview() {
        Rtl { ChartsScreen() }
    }

    @PreviewTest
    @Preview(widthDp = 400, heightDp = 1600, showBackground = true)
    @Composable
    fun MapPreview() {
        Themed { MapScreen() }
    }

    @PreviewTest
    @Preview(widthDp = 400, heightDp = 1600, showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
    @Composable
    fun MapDarkPreview() {
        Themed(dark = true) { MapScreen() }
    }

    @PreviewTest
    @Preview(widthDp = 360, heightDp = 2100, showBackground = true, fontScale = 2f)
    @Composable
    fun MapLargeFontPreview() {
        Themed { MapScreen() }
    }

    @PreviewTest
    @Preview(widthDp = 400, heightDp = 1600, showBackground = true)
    @Composable
    fun MapRtlPreview() {
        Rtl { MapScreen() }
    }

    @PreviewTest
    @Preview(widthDp = 900, heightDp = 500, showBackground = true)
    @Composable
    fun MapWidePreview() {
        Themed { MapScreen() }
    }

    /** With animations on, the first frame of the ripple. */
    @PreviewTest
    @Preview(widthDp = 240, heightDp = 320, showBackground = true)
    @Composable
    fun FillCellRipplePreview() {
        DsTheme(colorScheme = neutralColorScheme(false), darkTheme = false, reducedMotion = false) {
            FillCell(0.5f, live = true, Modifier.padding(DsTokens.spacing.m)) { Text("50%") }
        }
    }

    @PreviewTest
    @Preview(widthDp = 400, heightDp = 1900, showBackground = true)
    @Composable
    fun ComponentsPreview() {
        Themed { ComponentsScreen() }
    }

    @PreviewTest
    @Preview(widthDp = 400, heightDp = 1900, showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
    @Composable
    fun ComponentsDarkPreview() {
        Themed(dark = true) { ComponentsScreen() }
    }

    @PreviewTest
    @Preview(widthDp = 400, heightDp = 2800, showBackground = true, fontScale = 2f)
    @Composable
    fun ComponentsLargeFontPreview() {
        Themed { ComponentsScreen() }
    }

    @PreviewTest
    @Preview(widthDp = 400, heightDp = 1900, showBackground = true)
    @Composable
    fun ComponentsRtlPreview() {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Themed { ComponentsScreen() } }
    }

    @PreviewTest
    @Preview(widthDp = 400, heightDp = 1200, showBackground = true)
    @Composable
    fun ListsPreview() {
        Themed { ListsScreen(initial = setOf("Item A", "Item D"), listHeight = 640.dp) }
    }

    @PreviewTest
    @Preview(widthDp = 400, heightDp = 1400, showBackground = true, fontScale = 2f)
    @Composable
    fun ListsLargeFontPreview() {
        Themed { ListsScreen() }
    }

    @PreviewTest
    @Preview(widthDp = 400, heightDp = 500, showBackground = true)
    @Composable
    fun ListsReadOnlyPreview() {
        Themed { ListsScreen(initial = setOf("Item A", "Item D"), readOnly = true) }
    }

    @PreviewTest
    @Preview(widthDp = 400, heightDp = 900, showBackground = true)
    @Composable
    fun AdSlotPreview() {
        Themed { AdSlotScreen() }
    }

    @PreviewTest
    @Preview(widthDp = 400, heightDp = 1500, showBackground = true, fontScale = 2f)
    @Composable
    fun AdSlotLargeFontPreview() {
        Themed { AdSlotScreen() }
    }

    @PreviewTest
    @Preview(widthDp = 400, heightDp = 700, showBackground = true)
    @Preview(widthDp = 900, heightDp = 500, showBackground = true)
    @Composable
    fun AdaptiveShellPreview() {
        Themed {
            BoxWithConstraints {
                AdaptiveShellScreen(info = AdaptiveInfo.of(maxWidth, maxHeight))
            }
        }
    }

    @PreviewTest
    @Preview(widthDp = 400, heightDp = 1200, showBackground = true)
    @Composable
    fun ListsRtlPreview() {
        Rtl { ListsScreen(initial = setOf("Item A", "Item D"), listHeight = 640.dp) }
    }

    @PreviewTest
    @Preview(widthDp = 400, heightDp = 900, showBackground = true)
    @Composable
    fun AdSlotRtlPreview() {
        Rtl { AdSlotScreen() }
    }

    @PreviewTest
    @Preview(widthDp = 900, heightDp = 500, showBackground = true)
    @Composable
    fun AdaptiveShellRtlPreview() {
        Rtl { BoxWithConstraints { AdaptiveShellScreen(info = AdaptiveInfo.of(maxWidth, maxHeight)) } }
    }

    @PreviewTest
    @Preview(widthDp = 610, heightDp = 500, showBackground = true)
    @Preview(widthDp = 900, heightDp = 500, showBackground = true)
    @Composable
    fun BookPreview() {
        Themed { Folded(book = true) }
    }

    @PreviewTest
    @Preview(widthDp = 610, heightDp = 500, showBackground = true)
    @Preview(widthDp = 900, heightDp = 500, showBackground = true)
    @Composable
    fun TabletopPreview() {
        Themed { Folded(book = false) }
    }

    @PreviewTest
    @Preview(widthDp = 900, heightDp = 900, showBackground = true)
    @Composable
    fun PostureLabPreview() {
        Themed { PostureLabScreen() }
    }
}

@Composable
private fun Rtl(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Themed(content = content) }
}

/** The layouts at full preview size with a simulated 16dp occluding hinge in the middle. */
@Composable
private fun Folded(book: Boolean) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val hinge = with(LocalDensity.current) { 16.dp.roundToPx() }
        val fold = if (book) bookFold(width, height, hinge, true) else tabletopFold(width, height, hinge, true)
        val info = AdaptiveInfo.of(maxWidth, maxHeight, fold)
        if (book) {
            TwoPane(info = info, first = { Region("First pane") }, second = { Region("Second pane") })
        } else {
            TabletopLayout(info = info, top = { Region("Top region") }, bottom = { Region("Bottom region") })
        }
    }
}

@Composable
private fun Region(name: String) {
    Box(
        Modifier.fillMaxWidth().height(160.dp).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(name, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}
