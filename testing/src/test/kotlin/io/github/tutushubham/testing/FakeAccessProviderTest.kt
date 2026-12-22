package io.github.tutushubham.testing

import io.github.tutushubham.model.AccessId
import io.github.tutushubham.model.AccessState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeAccessProviderTest {
    private val provider = FakeAccessProvider(AccessId.Media)

    @Test
    fun `any state is read on refresh and not before`() {
        for (state in AccessState.entries - AccessState.Needed) {
            provider.platformState = AccessState.Needed
            provider.refresh()

            provider.platformState = state
            assertEquals(AccessState.Needed, provider.state.value)

            provider.refresh()
            assertEquals(state, provider.state.value)
        }
    }

    @Test
    fun `request fails without a settings screen or when unavailable`() {
        assertTrue(provider.request())

        provider.opensSettings = false
        assertFalse(provider.request())

        provider.opensSettings = true
        provider.platformState = AccessState.Unavailable
        assertTrue(provider.request())
        provider.refresh()
        assertFalse(provider.request())

        assertEquals(4, provider.requests)
    }

    @Test
    fun `granted still works as before and keeps the contract`() {
        assertTrue(FakeAccessProvider(AccessId.Media, granted = true).granted)
        assertEquals(AccessState.Granted, FakeAccessProvider(AccessId.Media, true).state.value)
        verifyAccessProviderContract(provider) { provider.granted = it }
    }
}
