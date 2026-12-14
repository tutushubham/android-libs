package io.github.tutushubham.testing

import io.github.tutushubham.access.AccessProvider
import io.github.tutushubham.device.BatteryReader
import io.github.tutushubham.device.BatteryStatus
import io.github.tutushubham.device.SystemScreen
import io.github.tutushubham.device.SystemScreens
import io.github.tutushubham.haptics.HapticEvent
import io.github.tutushubham.haptics.Haptics
import io.github.tutushubham.model.AccessId
import io.github.tutushubham.model.AccessState
import io.github.tutushubham.prefs.Settings
import io.github.tutushubham.prefs.SettingsRepository
import io.github.tutushubham.prefs.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** A [SettingsRepository] that keeps nothing on disk. */
public class InMemorySettingsRepository(
    initial: Settings = Settings(),
) : SettingsRepository {
    private val state = MutableStateFlow(initial)

    override val settings: Flow<Settings> = state

    override suspend fun setThemeMode(mode: ThemeMode): Unit = state.update { it.copy(themeMode = mode) }

    override suspend fun setHaptics(enabled: Boolean): Unit = state.update { it.copy(haptics = enabled) }

    override suspend fun setSound(enabled: Boolean): Unit = state.update { it.copy(sound = enabled) }

    override suspend fun setOnboardingDone(done: Boolean): Unit = state.update { it.copy(onboardingDone = done) }

    override suspend fun setAdsConsentShown(shown: Boolean): Unit = state.update { it.copy(adsConsentShown = shown) }
}

/** A [BatteryReader] whose [status] the test sets. */
public class FakeBatteryReader(
    initial: BatteryStatus,
) : BatteryReader {
    public val status: MutableStateFlow<BatteryStatus> = MutableStateFlow(initial)

    override fun battery(): Flow<BatteryStatus> = status
}

/** A [SystemScreens] with only the [available] screens; [opened] records what was opened. */
public class FakeSystemScreens(
    private val available: Set<SystemScreen> = SystemScreen.entries.toSet(),
) : SystemScreens {
    public val opened: MutableList<SystemScreen> = mutableListOf()

    override fun open(screen: SystemScreen): Boolean = (screen in available).also { if (it) opened += screen }
}

/** A [Haptics] that records instead of vibrating. */
public class RecordingHaptics : Haptics {
    public val events: MutableList<HapticEvent> = mutableListOf()

    override fun perform(event: HapticEvent) {
        events += event
    }
}

/**
 * An [AccessProvider] whose platform answer the test sets with [granted] or [platformState], seen after
 * [refresh] like a real one. [request] returns false when [opensSettings] is false or the last refreshed state is Unavailable.
 */
public class FakeAccessProvider(
    override val id: AccessId,
    granted: Boolean = false,
) : AccessProvider {
    /** What the platform would answer now. */
    public var platformState: AccessState = if (granted) AccessState.Granted else AccessState.Needed

    /** True when [platformState] is Granted; setting it sets Granted or Needed. */
    public var granted: Boolean
        get() = platformState == AccessState.Granted
        set(value) {
            platformState = if (value) AccessState.Granted else AccessState.Needed
        }

    /** False stands for a device with no settings screen to open. */
    public var opensSettings: Boolean = true

    private val current = MutableStateFlow(platformState)

    override val state: StateFlow<AccessState> = current

    /** How many times the user was sent to grant it. */
    public var requests: Int = 0
        private set

    override fun refresh() {
        current.value = platformState
    }

    override fun request(): Boolean {
        requests++
        return opensSettings && current.value != AccessState.Unavailable
    }
}

/**
 * What every [AccessProvider] must do. Start with the access not granted;
 * [setGranted] changes what the platform answers.
 */
public fun verifyAccessProviderContract(
    provider: AccessProvider,
    setGranted: (Boolean) -> Unit,
) {
    check(provider.state.value == AccessState.Needed) { "Not granted must read Needed, was ${provider.state.value}" }
    check(provider.request()) { "A needed access must have somewhere to send the user" }
    setGranted(true)
    check(provider.state.value == AccessState.Needed) { "State must change only on refresh" }
    provider.refresh()
    check(provider.state.value == AccessState.Granted) { "Granted must read Granted, was ${provider.state.value}" }
    setGranted(false)
    provider.refresh()
    check(provider.state.value == AccessState.Needed) { "Revoked must read Needed again, was ${provider.state.value}" }
}
