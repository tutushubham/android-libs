package consumer

import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.device.SystemScreens
import io.github.tutushubham.feature.FeatureRegistry
import io.github.tutushubham.haptics.HapticEvent
import io.github.tutushubham.model.FeatureId
import io.github.tutushubham.prefs.Settings
import io.github.tutushubham.testing.RecordingHaptics

// One public type of each library: compiling this proves they resolve and link.
fun use(screens: SystemScreens): List<Any?> =
    listOf(
        FeatureId("a"),
        AdaptiveInfo::class,
        Settings(),
        screens,
        FeatureRegistry(emptyList()),
        RecordingHaptics().apply { perform(HapticEvent.Confirm) },
    )
