package io.github.tutushubham.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import io.github.tutushubham.designsystem.DsTokens
import io.github.tutushubham.feature.DistributionClass
import io.github.tutushubham.feature.FeatureEntry
import io.github.tutushubham.feature.FeatureNavigator
import io.github.tutushubham.feature.FeatureRegistry
import io.github.tutushubham.feature.Tier
import io.github.tutushubham.model.FeatureId
import kotlinx.serialization.Serializable

// Keys are @Serializable and not private, so rememberNavBackStack can save and restore the back stack.
@Serializable
internal data object Home : NavKey

@Serializable
internal data class SampleList(
    val name: String,
) : NavKey

@Serializable
internal data class SampleDetail(
    val name: String,
) : NavKey

/** A sample feature with two screens: a list, and a detail it opens itself. */
private class SampleFeature(
    private val name: String,
    override val distributionClass: DistributionClass,
) : FeatureEntry {
    override val id = FeatureId(name)
    override val title = android.R.string.untitled
    override val icon = android.R.drawable.ic_menu_info_details
    override val tier = Tier.L0
    override val route: NavKey = SampleList(name)

    override fun EntryProviderScope<NavKey>.destinations(navigator: FeatureNavigator) {
        addEntryProvider(SampleList(name), name) { _: NavKey ->
            SampleScreen("Screen of $name", navigator) {
                OutlinedButton(onClick = { navigator.push(SampleDetail(name)) }) { Text("Open $name detail") }
            }
        }
        addEntryProvider(SampleDetail(name), "$name detail") { _: NavKey ->
            SampleScreen("Detail of $name", navigator) {}
        }
    }

    @Composable
    override fun HomeCard(onOpen: () -> Unit) {
        OutlinedCard(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
            Text("$name ($distributionClass)", Modifier.padding(DsTokens.spacing.m))
        }
    }
}

@Composable
private fun SampleScreen(
    text: String,
    navigator: FeatureNavigator,
    content: @Composable () -> Unit,
) {
    Column(Modifier.padding(DsTokens.spacing.m), verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.s)) {
        Text(text)
        content()
        OutlinedButton(onClick = navigator::back) { Text("Back") }
    }
}

/** A home screen built only from a registry of two sample features, shown with Navigation 3. */
@Composable
fun FeaturesScreen() {
    val registry =
        remember {
            FeatureRegistry(listOf(SampleFeature("Battery", DistributionClass.PS), SampleFeature("Cache", DistributionClass.PP)))
        }
    val backStack = rememberNavBackStack(Home)
    val navigator = remember(backStack) { FeatureNavigator(backStack) }
    NavDisplay(
        backStack = backStack,
        onBack = navigator::back,
        entryProvider =
            entryProvider {
                addEntryProvider(Home, "home") { _: NavKey ->
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DsTokens.spacing.m),
                        verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.s),
                    ) {
                        registry.entries.forEach { entry -> entry.HomeCard { navigator.push(entry.route) } }
                    }
                }
                registry.destinations(this, navigator)
            },
    )
}
