package consumer

import android.app.Activity
import android.os.Bundle
import android.util.Log
import io.github.tutushubham.access.AccessManager
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.device.SystemScreens
import io.github.tutushubham.disclosure.DisclosureText
import io.github.tutushubham.feature.FeatureRegistry
import io.github.tutushubham.haptics.HapticEvent
import io.github.tutushubham.media.MediaItem
import io.github.tutushubham.model.FeatureId
import io.github.tutushubham.prefs.Settings
import io.github.tutushubham.safety.Safety
import io.github.tutushubham.scan.PathPolicy
import io.github.tutushubham.settings.AboutContact
import io.github.tutushubham.widgetkit.WidgetLayout

// One public type of each library: compiling and shrinking this proves they resolve and link.
class ConsumerActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val used =
            listOf(
                FeatureId("a"),
                AccessManager::class,
                AdaptiveInfo::class,
                SystemScreens::class,
                DisclosureText::class,
                FeatureRegistry(emptyList()),
                HapticEvent.Confirm,
                MediaItem::class,
                Settings(),
                Safety::class,
                PathPolicy::class,
                AboutContact::class,
                WidgetLayout::class,
            )
        Log.d("consumer", used.toString())
    }
}
