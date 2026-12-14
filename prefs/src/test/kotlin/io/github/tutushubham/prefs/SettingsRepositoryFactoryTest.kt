package io.github.tutushubham.prefs

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/** The public factory. Its store is one per process, so this stays the only test that opens it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsRepositoryFactoryTest {
    @Test
    fun aCorruptStoreIsReplacedAndCanBeWritten() =
        runBlocking {
            val app = RuntimeEnvironment.getApplication()
            val file = File(app.filesDir, "datastore/factory_settings.preferences_pb")
            file.parentFile!!.mkdirs()
            file.writeBytes(byteArrayOf(1, 2, 3, 4, 5))

            withTimeout(5_000) {
                val repository = SettingsRepository(app)
                assertEquals(Settings(), repository.settings.first())
                repository.setSound(true)
                assertEquals(Settings(sound = true), SettingsRepository(app).settings.first())
            }
        }
}
