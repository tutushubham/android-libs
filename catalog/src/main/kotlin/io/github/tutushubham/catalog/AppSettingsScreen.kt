package io.github.tutushubham.catalog

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import io.github.tutushubham.feature.FeatureRegistry
import io.github.tutushubham.feature.HelpEntry
import io.github.tutushubham.prefs.SettingsRepository
import io.github.tutushubham.settings.AboutContact
import io.github.tutushubham.settings.AboutInfo
import io.github.tutushubham.settings.AboutScreen
import io.github.tutushubham.settings.HelpDetail
import io.github.tutushubham.settings.HelpList
import io.github.tutushubham.settings.HelpTopic
import io.github.tutushubham.settings.License
import io.github.tutushubham.settings.SettingsRow
import io.github.tutushubham.settings.SettingsSection
import io.github.tutushubham.settings.helpTopics
import io.github.tutushubham.settings.SettingsScreen as LibrarySettingsScreen

private val sampleTopics =
    helpTopics(
        FeatureRegistry(emptyList()),
        listOf(
            HelpTopic(
                "guide",
                R.string.help_sample_title,
                listOf(HelpEntry(R.string.help_sample_question, R.string.help_sample_answer)),
            ),
        ),
    )

private val sampleAbout =
    AboutInfo(
        appName = "Library catalog",
        versionName = "0.1.0",
        versionCode = 1,
        maker = "Made by the app",
        privacy = "The catalog has no internet permission.",
        contact = AboutContact("Email the developer", "developer@example.com"),
        licenses = listOf(License("Sample library", "The licence text the app collected.")),
    )

/** The `settings` library's screens. The words about the app are the catalog's, as an app's would be. */
@Composable
fun AppSettingsScreen() {
    val context = LocalContext.current
    val repository = remember(context) { SettingsRepository(context) }
    // "", "help", "about" or a help topic id.
    var page by rememberSaveable { mutableStateOf("") }
    val topic = sampleTopics.firstOrNull { it.id == page }
    BackHandler(enabled = page.isNotEmpty()) { page = if (topic != null) "help" else "" }
    when {
        topic != null -> {
            HelpDetail(topic)
        }

        page == "help" -> {
            HelpList(sampleTopics, onOpen = { page = it.id })
        }

        page == "about" -> {
            AboutScreen(sampleAbout, onContact = {})
        }

        else -> {
            LibrarySettingsScreen(
                repository,
                onHelp = { page = "help" },
                onAbout = { page = "about" },
                data = SettingsSection("Data") { SettingsRow("History", onClick = {}) },
            )
        }
    }
}
