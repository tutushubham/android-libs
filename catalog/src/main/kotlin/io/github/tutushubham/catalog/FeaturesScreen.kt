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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import io.github.tutushubham.designsystem.DsTokens
import io.github.tutushubham.feature.DistributionClass
import io.github.tutushubham.feature.FeatureEntry
import io.github.tutushubham.feature.FeatureRegistry
import io.github.tutushubham.feature.Tier
import io.github.tutushubham.model.FeatureId

private data object Home : NavKey

private data class Sample(
    val name: String,
) : NavKey

private class SampleFeature(
    private val name: String,
    override val distributionClass: DistributionClass,
) : FeatureEntry {
    override val id = FeatureId(name)
    override val title = android.R.string.untitled
    override val icon = android.R.drawable.ic_menu_info_details
    override val tier = Tier.L0
    override val route: NavKey = Sample(name)

    override fun EntryProviderScope<NavKey>.destinations(onBack: () -> Unit) {
        addEntryProvider(Sample(name), name) { _: NavKey ->
            Column(Modifier.padding(DsTokens.spacing.m)) {
                Text("Screen of $name")
                OutlinedButton(onClick = onBack) { Text("Back") }
            }
        }
    }

    @Composable
    override fun HomeCard(onOpen: () -> Unit) {
        OutlinedCard(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
            Text("$name ($distributionClass)", Modifier.padding(DsTokens.spacing.m))
        }
    }
}

/** A home screen built only from a registry of two sample features. */
@Composable
fun FeaturesScreen() {
    val registry =
        remember {
            FeatureRegistry(listOf(SampleFeature("Battery", DistributionClass.PS), SampleFeature("Cache", DistributionClass.PP)))
        }
    val backStack = remember { mutableStateListOf<NavKey>(Home) }
    val onBack: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
    val provider =
        entryProvider<NavKey> {
            addEntryProvider(Home, "home") { _: NavKey ->
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DsTokens.spacing.m),
                    verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.s),
                ) {
                    registry.entries.forEach { entry -> entry.HomeCard { backStack.add(entry.route) } }
                }
            }
            registry.destinations(this, onBack)
        }
    // The catalog only needs the current destination; an app renders the back stack with NavDisplay.
    provider(backStack.last()).Content()
}
