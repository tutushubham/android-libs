package io.github.tutushubham.disclosure

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.tutushubham.model.AccessState

/** Reads runtime permission state; separate so tests can answer for the platform. */
internal interface PermissionReader {
    fun granted(permission: String): Boolean

    fun rationale(permission: String): Boolean
}

private class ContextPermissionReader(
    private val context: Context,
) : PermissionReader {
    // A permission the platform does not define yet is granted: the system never asks for it.
    override fun granted(permission: String): Boolean =
        !definedOn(permission, Build.VERSION.SDK_INT) || context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    override fun rationale(permission: String): Boolean = context.findActivity()?.shouldShowRequestPermissionRationale(permission) ?: false
}

/** Runtime permissions added after minSdk 31, with the API level that defines them. Others exist on every supported level. */
private val introducedIn =
    mapOf(
        "android.permission.POST_NOTIFICATIONS" to 33,
        "android.permission.READ_MEDIA_IMAGES" to 33,
        "android.permission.READ_MEDIA_VIDEO" to 33,
        "android.permission.READ_MEDIA_AUDIO" to 33,
        "android.permission.NEARBY_WIFI_DEVICES" to 33,
        "android.permission.BODY_SENSORS_BACKGROUND" to 33,
        "android.permission.READ_MEDIA_VISUAL_USER_SELECTED" to 34,
    )

internal fun definedOn(
    permission: String,
    sdk: Int,
): Boolean = sdk >= (introducedIn[permission] ?: 0)

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

/** Where a flow is. Saved, so a sheet or a pending request survives rotation and process recreation. */
internal enum class Step { Idle, Sheet, AwaitingPermission, AwaitingSettings, AwaitingReturn }

/**
 * A requester for [target] that shows the disclosure ([DisclosureSheet] with [text]) first and requests only after
 * accept. A runtime target uses the Activity Result API; a special target calls `AccessProvider.request()` and reads
 * the state again when the screen resumes. [onResult] receives one [DisclosureResult] per launch, also after
 * recreation. Needs an Activity Result registry owner (any `ComponentActivity`).
 */
@Composable
public fun rememberDisclosureRequester(
    target: DisclosureTarget,
    text: DisclosureText,
    onResult: (DisclosureResult) -> Unit,
): DisclosureRequester {
    val context = LocalContext.current
    val reader = remember(context) { ContextPermissionReader(context) }
    return rememberDisclosureRequester(target, text, onResult, reader)
}

@Composable
internal fun rememberDisclosureRequester(
    target: DisclosureTarget,
    text: DisclosureText,
    onResult: (DisclosureResult) -> Unit,
    reader: PermissionReader,
): DisclosureRequester {
    val context = LocalContext.current
    val currentTarget by rememberUpdatedState(target)
    val currentOnResult by rememberUpdatedState(onResult)
    var step by rememberSaveable { mutableStateOf(Step.Idle) }
    // Known permanently denied: the next launch offers App Info.
    var blocked by rememberSaveable { mutableStateOf(false) }
    // The user left the screen after a special access request.
    var left by rememberSaveable { mutableStateOf(false) }
    // Permanent needs evidence: the rationale was shown before this request, or this requester saw a denial before.
    // Closing the system dialog on a first request leaves the rationale false too, and is only Denied.
    var rationaleBefore by rememberSaveable { mutableStateOf(false) }
    var deniedBefore by rememberSaveable { mutableStateOf(false) }

    fun finish(result: DisclosureResult) {
        step = Step.Idle
        currentOnResult(result)
    }

    fun permissions() = (currentTarget as? DisclosureTarget.Runtime)?.permissions.orEmpty()

    val permissionLauncher =
        rememberLauncherForActivityResult(RequestMultiplePermissions()) { answers ->
            if (step != Step.AwaitingPermission) return@rememberLauncherForActivityResult
            val missing = permissions().filterNot { answers[it] == true || reader.granted(it) }
            when {
                missing.isEmpty() -> {
                    finish(DisclosureResult.Granted)
                }

                missing.any { !reader.rationale(it) } && (rationaleBefore || deniedBefore) -> {
                    blocked = true
                    finish(DisclosureResult.PermanentlyDenied)
                }

                else -> {
                    deniedBefore = true
                    finish(DisclosureResult.Denied)
                }
            }
        }
    val settingsLauncher =
        rememberLauncherForActivityResult(StartActivityForResult()) {
            if (step != Step.AwaitingSettings) return@rememberLauncherForActivityResult
            if (permissions().all(reader::granted)) {
                blocked = false
                finish(DisclosureResult.Granted)
            } else {
                finish(DisclosureResult.PermanentlyDenied)
            }
        }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (step != Step.AwaitingReturn) return@LifecycleEventObserver
                when (event) {
                    Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                        left = true
                    }

                    Lifecycle.Event.ON_RESUME -> {
                        if (left) {
                            left = false
                            val provider = (currentTarget as DisclosureTarget.Special).provider
                            provider.refresh()
                            val granted = provider.state.value == AccessState.Granted
                            finish(if (granted) DisclosureResult.Granted else DisclosureResult.Denied)
                        }
                    }

                    else -> {
                        Unit
                    }
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (step == Step.Sheet) {
        DisclosureSheet(
            text = text,
            permanentlyDenied = blocked,
            onAccept = {
                when (val t = currentTarget) {
                    is DisclosureTarget.Runtime -> {
                        if (blocked) {
                            step = Step.AwaitingSettings
                            val appInfo =
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                            try {
                                settingsLauncher.launch(appInfo)
                            } catch (_: ActivityNotFoundException) {
                                finish(DisclosureResult.PermanentlyDenied)
                            }
                        } else {
                            rationaleBefore = t.permissions.any(reader::rationale)
                            step = Step.AwaitingPermission
                            permissionLauncher.launch(t.permissions.toTypedArray())
                        }
                    }

                    is DisclosureTarget.Special -> {
                        step = Step.AwaitingReturn
                        left = false
                        if (!t.provider.request()) finish(DisclosureResult.Denied)
                    }
                }
            },
            onDecline = { finish(DisclosureResult.Declined) },
        )
    }

    return remember {
        DisclosureRequester {
            if (step != Step.Idle) return@DisclosureRequester
            when (val t = currentTarget) {
                is DisclosureTarget.Runtime -> {
                    if (t.permissions.all(reader::granted)) {
                        blocked = false
                        currentOnResult(DisclosureResult.Granted)
                    } else {
                        step = Step.Sheet
                    }
                }

                is DisclosureTarget.Special -> {
                    t.provider.refresh()
                    // Allow list: only an access the user can still grant gets a disclosure.
                    when (t.provider.state.value) {
                        AccessState.Granted -> currentOnResult(DisclosureResult.Granted)
                        AccessState.Needed, AccessState.Blocked -> step = Step.Sheet
                        else -> currentOnResult(DisclosureResult.Denied)
                    }
                }
            }
        }
    }
}
