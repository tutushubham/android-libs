package consumer

import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.device.SystemScreens
import io.github.tutushubham.disclosure.DisclosureResult
import io.github.tutushubham.feature.FeatureRegistry
import io.github.tutushubham.haptics.HapticEvent
import io.github.tutushubham.media.MAX_ITEMS_PER_REQUEST
import io.github.tutushubham.model.FeatureId
import io.github.tutushubham.prefs.Settings
import io.github.tutushubham.scan.formatBytes
import io.github.tutushubham.testing.RecordingHaptics
import io.github.tutushubham.widgetkit.WidgetUpdates

// One public type of each library: compiling this proves they resolve and link.
fun use(screens: SystemScreens): List<Any?> =
    listOf(
        FeatureId("a"),
        AdaptiveInfo::class,
        Settings(),
        formatBytes(1_000),
        screens,
        FeatureRegistry(emptyList()),
        RecordingHaptics().apply { perform(HapticEvent.Confirm) },
        DisclosureResult.Declined,
        WidgetUpdates.DEFAULT_INTERVAL_MINUTES,
        MAX_ITEMS_PER_REQUEST,
    )
