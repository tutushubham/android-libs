package io.github.tutushubham.access

import android.Manifest
import android.app.AppOpsManager
import android.os.Process
import io.github.tutushubham.model.AccessState
import io.github.tutushubham.testing.FakeSystemScreens
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The public factories against the platform's own answers. */
@RunWith(RobolectricTestRunner::class)
// 32 is the oldest runtime at hand (minSdk is 31); 35 is the test phone.
@Config(sdk = [32, 35, 36])
class PlatformAccessTest {
    private val app = RuntimeEnvironment.getApplication()
    private val screens = FakeSystemScreens()

    private fun declare(permission: String) {
        shadowOf(app.packageManager).getInternalMutablePackageInfo(app.packageName).requestedPermissions = arrayOf(permission)
    }

    @Test
    fun writeSettingsAsksThePlatform() {
        declare(Manifest.permission.WRITE_SETTINGS)

        // Settings.System.canWrite is not shadowed: it asks AppOps, so the test answers there.
        setMode(AppOpsManager.OPSTR_WRITE_SETTINGS, AppOpsManager.MODE_IGNORED)
        val access = writeSettingsAccess(app, screens)
        assertEquals(AccessState.Needed, access.state.value)
        setMode(AppOpsManager.OPSTR_WRITE_SETTINGS, AppOpsManager.MODE_ALLOWED)
        access.refresh()
        assertEquals(AccessState.Granted, access.state.value)
    }

    private fun setMode(
        op: String,
        mode: Int,
    ) {
        shadowOf(app.getSystemService(AppOpsManager::class.java)).setMode(op, Process.myUid(), app.packageName, mode)
    }

    @Test
    fun usageAccessInDefaultModeFollowsThePermission() {
        declare(Manifest.permission.PACKAGE_USAGE_STATS)
        setMode(AppOpsManager.OPSTR_GET_USAGE_STATS, AppOpsManager.MODE_DEFAULT)

        shadowOf(app).denyPermissions(Manifest.permission.PACKAGE_USAGE_STATS)
        val access = usageAccess(app, screens)
        assertEquals(AccessState.Needed, access.state.value)
        shadowOf(app).grantPermissions(Manifest.permission.PACKAGE_USAGE_STATS)
        access.refresh()
        assertEquals(AccessState.Granted, access.state.value)
    }
}
