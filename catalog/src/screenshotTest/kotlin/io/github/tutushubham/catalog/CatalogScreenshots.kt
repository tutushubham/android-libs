package io.github.tutushubham.catalog

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import io.github.tutushubham.testing.PreviewAdaptive

class CatalogScreenshots {
    @PreviewTest
    @PreviewAdaptive
    @Composable
    fun CatalogIndexPreview() {
        MaterialTheme {
            CatalogIndex(catalogEntries)
        }
    }
}
