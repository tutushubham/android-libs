package dev.aifactory.template

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeViewModelTest {
    @Test
    fun initialCountIsZero() {
        assertEquals(0, HomeViewModel().uiState.value.count)
    }

    @Test
    fun incrementRaisesCountByOne() {
        val viewModel = HomeViewModel()
        viewModel.onIncrement()
        viewModel.onIncrement()
        assertEquals(2, viewModel.uiState.value.count)
    }
}
