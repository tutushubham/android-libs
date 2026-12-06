package io.github.tutushubham.catalog

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import io.github.tutushubham.designsystem.DsTheme
import io.github.tutushubham.designsystem.neutralColorScheme
import io.github.tutushubham.testing.PreviewAdaptive

@Composable
private fun Themed(dark: Boolean = false, content: @Composable () -> Unit) {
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
    @Preview(widthDp = 400, heightDp = 1000, showBackground = true)
    @Composable
    fun ListsPreview() {
        Themed { ListsScreen(initial = setOf("Item A", "Item D")) }
    }

    @PreviewTest
    @Preview(widthDp = 400, heightDp = 1400, showBackground = true, fontScale = 2f)
    @Composable
    fun ListsLargeFontPreview() {
        Themed { ListsScreen() }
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
}
