package io.github.tutushubham.access

import android.Manifest
import android.app.AppOpsManager
import android.os.Process
import io.github.tutushubham.device.SystemScreen
import io.github.tutushubham.device.SystemScreens
import io.github.tutushubham.model.AccessId
import io.github.tutushubham.model.AccessState
import io.github.tutushubham.testing.FakeAccessProvider
import io.github.tutushubham.testing.FakeSystemScreens
import io.github.tutushubham.testing.verifyAccessProviderContract
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class AccessTest {
    private val app = RuntimeEnvironment.getApplication()
    private val screens = FakeSystemScreens()

    private fun declare(vararg permissions: String) {
        shadowOf(app.packageManager).getInternalMutablePackageInfo(app.packageName).requestedPermissions =
            arrayOf(*permissions)
    }

    private fun setUsageStats(mode: Int) {
        shadowOf(app.getSystemService(AppOpsManager::class.java))
            .setMode(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), app.packageName, mode)
    }

    @Test
    fun writeSettingsKeepsTheContract() {
        declare(Manifest.permission.WRITE_SETTINGS)
        var canWrite = false

        verifyAccessProviderContract(writeSettingsAccess(app, screens) { canWrite }) { canWrite = it }
        assertEquals(listOf(SystemScreen.WriteSettings), screens.opened)
    }

    @Test
    fun usageAccessKeepsTheContract() {
        declare(Manifest.permission.PACKAGE_USAGE_STATS)
        setUsageStats(AppOpsManager.MODE_IGNORED)

        verifyAccessProviderContract(usageAccess(app, screens)) {
            setUsageStats(if (it) AppOpsManager.MODE_ALLOWED else AppOpsManager.MODE_IGNORED)
        }
    }

    @Test
    fun theFakeKeepsTheContract() {
        val fake = FakeAccessProvider(AccessId.Media)

        verifyAccessProviderContract(fake) { fake.granted = it }
    }

    @Test
    fun anUndeclaredPermissionIsUnavailableAndOpensNothing() {
        declare()
        val providers = listOf(writeSettingsAccess(app, screens), usageAccess(app, screens))

        providers.forEach {
            assertEquals(AccessState.Unavailable, it.state.value)
            assertFalse(it.request())
        }
        assertTrue(screens.opened.isEmpty())
    }

    @Test
    fun usageAccessTriesThisAppsPageFirst() {
        declare(Manifest.permission.PACKAGE_USAGE_STATS)

        assertTrue(usageAccess(app, screens).request())
        assertEquals(listOf(SystemScreen.UsageAccessForApp), screens.opened)
    }

    @Test
    fun thePerAppPageNamesThisApp() {
        SystemScreens(app).open(SystemScreen.WriteSettings)

        assertEquals("package:${app.packageName}", shadowOf(app).nextStartedActivity.dataString)
    }

    @Test
    fun usageAccessFallsBackToTheListOfApps() {
        declare(Manifest.permission.PACKAGE_USAGE_STATS)
        val onlyList = FakeSystemScreens(setOf(SystemScreen.UsageAccessList))

        assertTrue(usageAccess(app, onlyList).request())
        assertEquals(listOf(SystemScreen.UsageAccessList), onlyList.opened)
    }

    @Test
    fun managerReportsWhatIsMissingAndFollowsChanges() =
        runBlocking {
            val write = FakeAccessProvider(AccessId.WriteSettings)
            val manager = AccessManager(listOf(write))
            val required = setOf(AccessId.WriteSettings, AccessId.Elevated)

            assertEquals(required, manager.missing(required).first())
            write.granted = true
            manager.refresh()
            assertEquals(setOf(AccessId.Elevated), manager.missing(required).first())
            assertEquals(AccessState.Unavailable, manager.state(AccessId.Elevated))
            assertFalse(manager.request(AccessId.Elevated))
        }

    @Test
    fun managerWithoutProvidersStillAnswers() =
        runBlocking {
            assertTrue(AccessManager(emptyList()).states.first().isEmpty())
        }

    @Test
    fun twoProvidersForOneAccessAreRefused() {
        assertThrows(IllegalArgumentException::class.java) {
            AccessManager(listOf(FakeAccessProvider(AccessId.Media), FakeAccessProvider(AccessId.Media)))
        }
    }

    @Test
    fun theContractRefusesARequestThatChangesState() {
        val state = MutableStateFlow(AccessState.Needed)
        val eager =
            object : AccessProvider {
                override val id = AccessId("Eager")
                override val state = state

                override fun refresh() = Unit

                override fun request(): Boolean {
                    state.value = AccessState.Granted
                    return true
                }
            }

        val failure = assertThrows(IllegalStateException::class.java) { verifyAccessProviderContract(eager) {} }

        assertTrue(failure.message.orEmpty().startsWith("request() must not change state"))
    }
}
