package io.github.tutushubham.feature

import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Test

private data object Home : NavKey

private data class Detail(
    val id: Int,
) : NavKey

class FeatureNavigatorTest {
    private val backStack = mutableListOf<NavKey>(Home)
    private val navigator = FeatureNavigator(backStack)

    @Test
    fun `a key equal to the top is not added twice`() {
        navigator.push(Detail(1))
        navigator.push(Detail(1))

        assertEquals(listOf(Home, Detail(1)), backStack)
    }

    @Test
    fun `other arguments, or a key further down, are added`() {
        navigator.push(Detail(1))
        navigator.push(Detail(2))
        navigator.push(Detail(1))

        assertEquals(listOf(Home, Detail(1), Detail(2), Detail(1)), backStack)
    }
}
