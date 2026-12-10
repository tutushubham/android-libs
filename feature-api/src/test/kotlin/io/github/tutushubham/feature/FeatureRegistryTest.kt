package io.github.tutushubham.feature

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import io.github.tutushubham.model.AccessId
import io.github.tutushubham.model.FeatureId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

private data class Key(
    val name: String,
) : NavKey

private class Fake(
    name: String,
    override val order: Int = 0,
    override val requiredAccess: Set<AccessId> = emptySet(),
    override val widgetAction: WidgetAction? = null,
) : FeatureEntry {
    override val id = FeatureId(name)
    override val title = 0
    override val icon = 0
    override val tier = Tier.L0
    override val distributionClass = DistributionClass.PS
    override val route = Key(name)
    private val detail = Key("$name detail")

    /** What the first screen's "open" button does; set when the destinations are registered. */
    var openDetail: () -> Unit = {}

    override fun EntryProviderScope<NavKey>.destinations(navigator: FeatureNavigator) {
        openDetail = { navigator.push(detail) }
        addEntryProvider(route, route.name) { _: NavKey -> }
        addEntryProvider(detail, detail.name) { _: NavKey -> }
    }

    @Composable
    override fun HomeCard(onOpen: () -> Unit) = Unit
}

class FeatureRegistryTest {
    @Test
    fun orderDoesNotDependOnArrival() {
        val registry = FeatureRegistry(setOf(Fake("c"), Fake("b"), Fake("a", order = 1)))
        assertEquals(listOf("b", "c", "a"), registry.entries.map { it.id.value })
    }

    @Test
    fun aFeatureThatIsNotInTheBuildIsNull() {
        assertNull(FeatureRegistry(emptyList())[FeatureId("a")])
    }

    @Test
    fun accessIsTheUnionOfWhatFeaturesNeed() {
        val registry =
            FeatureRegistry(
                listOf(
                    Fake("a", requiredAccess = setOf(AccessId.UsageAccess)),
                    Fake("b", requiredAccess = setOf(AccessId.UsageAccess, AccessId.Media)),
                ),
            )
        assertEquals(setOf(AccessId.UsageAccess, AccessId.Media), registry.requiredAccess)
    }

    @Test
    fun duplicateIdsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) { FeatureRegistry(listOf(Fake("a"), Fake("a"))) }
        val action = WidgetAction("run", 0, 0)
        assertThrows(IllegalArgumentException::class.java) {
            FeatureRegistry(listOf(Fake("a", widgetAction = action), Fake("b", widgetAction = action)))
        }
    }

    @Test
    fun everyFeatureRegistersItsRoute() {
        val registry = FeatureRegistry(listOf(Fake("a"), Fake("b")))
        val provider = entryProvider<NavKey> { registry.destinations(this, FeatureNavigator(mutableListOf())) }
        registry.entries.forEach { assertEquals(it.id.value, provider(it.route).contentKey) }
        assertThrows(IllegalStateException::class.java) { provider(Key("missing")) }
    }

    @Test
    fun aFeatureOpensItsOwnSecondScreenAndBackReturnsToTheFirst() {
        val feature = Fake("a")
        val backStack = mutableListOf<NavKey>(feature.route)
        val provider = entryProvider<NavKey> { FeatureRegistry(listOf(feature)).destinations(this, FeatureNavigator(backStack)) }

        feature.openDetail()
        assertEquals(listOf(Key("a"), Key("a detail")), backStack)
        assertEquals("a detail", provider(backStack.last()).contentKey)

        FeatureNavigator(backStack).back()
        assertEquals(listOf<NavKey>(Key("a")), backStack)
        FeatureNavigator(backStack).back()
        assertEquals("the last screen stays", listOf<NavKey>(Key("a")), backStack)
    }

    @Test
    fun everythingIsEnabledWithoutAPaywall() {
        assertTrue(Entitlements.AllEnabled.isEnabled(FeatureId("a")))
    }
}
