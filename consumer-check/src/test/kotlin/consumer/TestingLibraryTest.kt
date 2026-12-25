package consumer

import io.github.tutushubham.haptics.HapticEvent
import io.github.tutushubham.testing.RecordingHaptics
import org.junit.Test

class TestingLibraryTest {
    @Test
    fun aTestCanUseTheTestingLibrary() {
        RecordingHaptics().perform(HapticEvent.Confirm)
    }
}
