package io.github.tutushubham.catalog

import androidx.compose.runtime.Composable
import io.github.tutushubham.model.FeatureId

/** One row per library or screen; a row with [content] opens that screen. */
data class CatalogEntry(
    val id: FeatureId,
    val summary: String,
    val content: (@Composable () -> Unit)? = null,
)

val catalogEntries =
    listOf(
        CatalogEntry(FeatureId("model"), "Shared types. No screen of its own."),
        CatalogEntry(
            FeatureId("designsystem: tokens"),
            "Colour roles, status roles with contrast, type, spacing, shape.",
        ) { TokensScreen() },
        CatalogEntry(
            FeatureId("designsystem: foundation"),
            "Screen background, hero number, tiles and number styles.",
        ) { FoundationScreen() },
        CatalogEntry(
            FeatureId("designsystem: charts"),
            "Ring gauge, sparkline and bar chart, with missing values.",
        ) { ChartsScreen() },
        CatalogEntry(
            FeatureId("designsystem: map and cell"),
            "Treemap with zoom, selection and its list; fill cell.",
        ) { MapScreen() },
        CatalogEntry(
            FeatureId("designsystem: components"),
            "Source label, state card, result card, locked badge, empty state.",
        ) { ComponentsScreen() },
        CatalogEntry(
            FeatureId("designsystem: lists and sheets"),
            "Selectable list with locked rows and totals, confirm sheet.",
        ) { ListsScreen() },
        CatalogEntry(
            FeatureId("designsystem: ad slot"),
            "Ad slot frame with a fake creative, with none, with a long label.",
        ) { AdSlotScreen() },
        CatalogEntry(
            FeatureId("designsystem: adaptive shell"),
            "Navigation bar or rail by width, list beside a placeholder.",
        ) { AdaptiveShellScreen() },
        CatalogEntry(
            FeatureId("designsystem: posture lab"),
            "Fold simulator: width, posture, fold position, safe zone.",
        ) { PostureLabScreen() },
        CatalogEntry(
            FeatureId("device"),
            "Live battery, memory and display values; system screen buttons.",
        ) { DeviceScreen() },
        CatalogEntry(
            FeatureId("scan"),
            "Scan a sample folder, cancel it, and the delete allow-list.",
        ) { ScanScreen() },
        CatalogEntry(
            FeatureId("media"),
            "Photo access state and the albums it shows.",
        ) { MediaScreen() },
        CatalogEntry(
            FeatureId("access"),
            "State of each special access, and the way to grant it.",
        ) { AccessScreen() },
        CatalogEntry(
            FeatureId("disclosure"),
            "Disclosure sheet before notifications and usage access; the last result.",
        ) { DisclosureScreen() },
        CatalogEntry(
            FeatureId("widgetkit"),
            "A home-screen widget whose button deep links here.",
        ) { WidgetScreen() },
        CatalogEntry(
            FeatureId("prefs and haptics"),
            "Stored settings, every haptic and the completion sound.",
        ) { SettingsScreen() },
        CatalogEntry(
            FeatureId("feature-api"),
            "A home screen and destinations built from a feature registry.",
        ) { FeaturesScreen() },
        CatalogEntry(
            FeatureId("settings"),
            "Settings, Help and About screens with sample app content.",
        ) { AppSettingsScreen() },
    )
