package io.github.tutushubham.catalog

import android.net.Uri
import io.github.tutushubham.widgetkit.deepLinkIntent
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class WidgetDeepLinkTest {
    @Test
    fun theWidgetsLinkResolvesToTheCatalog() {
        val context = RuntimeEnvironment.getApplication()
        val intent = deepLinkIntent(context, Uri.parse("factory-catalog://open/widgetkit"))

        val activity =
            context.packageManager
                .resolveActivity(intent, 0)
                ?.activityInfo
                ?.name

        assertEquals(MainActivity::class.java.name, activity)
        assertEquals(1, catalogEntries.count { it.id.value == intent.data?.lastPathSegment && it.content != null })
        Robolectric.buildActivity(MainActivity::class.java, intent).setup().close()
    }
}
