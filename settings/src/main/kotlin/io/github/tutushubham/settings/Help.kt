package io.github.tutushubham.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.tutushubham.designsystem.DsTokens
import io.github.tutushubham.feature.FeatureRegistry
import io.github.tutushubham.feature.HelpEntry

/** One subject on the Help screen. [id] is what a feature screen's help button passes to open it. */
public data class HelpTopic(
    public val id: String,
    @param:StringRes public val title: Int,
    public val entries: List<HelpEntry>,
)

/**
 * One topic per feature in [registry], in its order and under its id, then [extra] (guides, privacy). A feature
 * this build does not contain has none. A repeated id is a wiring error.
 */
public fun helpTopics(
    registry: FeatureRegistry,
    extra: List<HelpTopic> = emptyList(),
): List<HelpTopic> {
    val topics = registry.entries.map { HelpTopic(it.id.value, it.title, it.help) } + extra
    val repeated = topics.groupBy { it.id }.filterValues { it.size > 1 }.keys
    require(repeated.isEmpty()) { "Duplicate help topic id: $repeated" }
    return topics
}

/** The list of help topics; [footer] follows the last one. The app opens a [HelpDetail] from [onOpen]. */
@Composable
public fun HelpList(
    topics: List<HelpTopic>,
    onOpen: (HelpTopic) -> Unit,
    modifier: Modifier = Modifier,
    footer: @Composable () -> Unit = {},
) {
    ScreenColumn(modifier) {
        topics.forEach { topic -> SettingsRow(stringResource(topic.title), onClick = { onOpen(topic) }) }
        footer()
    }
}

/** One topic: its name, then each question as a heading with its answer. */
@Composable
public fun HelpDetail(
    topic: HelpTopic,
    modifier: Modifier = Modifier,
) {
    ScreenColumn(modifier) {
        val padding = Modifier.fillMaxWidth().padding(horizontal = DsTokens.spacing.m, vertical = DsTokens.spacing.s)
        Text(stringResource(topic.title), padding.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        if (topic.entries.isEmpty()) {
            Text(stringResource(R.string.factory_settings_help_empty), padding, style = MaterialTheme.typography.bodyLarge)
        }
        topic.entries.forEach {
            Text(stringResource(it.question), padding.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(it.answer), padding, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
