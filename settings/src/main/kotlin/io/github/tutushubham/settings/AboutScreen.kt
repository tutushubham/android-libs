package io.github.tutushubham.settings

import android.content.ClipData
import android.content.ClipboardManager
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.designsystem.DsTokens
import io.github.tutushubham.designsystem.Posture
import io.github.tutushubham.designsystem.TabletopLayout
import io.github.tutushubham.designsystem.TwoPane
import io.github.tutushubham.designsystem.rememberAdaptiveInfo

/** How to reach the maker. [label] says what tapping does, such as "Email the developer". */
public data class AboutContact(
    public val label: String,
    public val value: String,
)

/** A library the app ships and the text of its licence, as the app's build collected them. */
public data class License(
    public val name: String,
    public val text: String,
)

/**
 * What the About screen says, all from the app. [maker] is the whole "Made by" line. [privacy] must match the
 * app's manifest. A null or blank [contact] value hides the row; the app decides whether a release may ship so.
 * [flavorLine] is absent when null. [licenses] need distinct names.
 */
public data class AboutInfo(
    public val appName: String,
    public val versionName: String,
    public val versionCode: Long,
    public val maker: String,
    public val privacy: String,
    public val contact: AboutContact? = null,
    public val flavorLine: String? = null,
    public val licenses: List<License> = emptyList(),
    @param:DrawableRes public val icon: Int? = null,
)

/**
 * Identity, contact, privacy and licences. The privacy policy button exists only with [onPrivacyPolicy];
 * [footer] follows the licences. In book posture identity and privacy sit on either side of the fold, in
 * tabletop posture identity sits above it.
 */
@Composable
public fun AboutScreen(
    info: AboutInfo,
    onContact: (AboutContact) -> Unit,
    modifier: Modifier = Modifier,
    onPrivacyPolicy: (() -> Unit)? = null,
    adaptive: AdaptiveInfo = rememberAdaptiveInfo(),
    footer: @Composable () -> Unit = {},
) {
    // Kept here and moved, not rebuilt, so that folding and unfolding keeps what the user opened and where they were.
    var open by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val scroll = rememberScrollState()
    val identity =
        remember {
            movableContentOf { about: AboutInfo, contact: (AboutContact) -> Unit -> Identity(about, contact) }
        }
    val rest = remember { movableContentOf { content: @Composable () -> Unit -> content() } }
    val below: @Composable () -> Unit = {
        rest {
            Column {
                Privacy(info.privacy, onPrivacyPolicy)
                Licenses(info.licenses, open) { open = if (it in open) open - it else open + it }
                footer()
            }
        }
    }
    val above: @Composable () -> Unit = { identity(info, onContact) }
    when (adaptive.posture) {
        Posture.Book -> {
            TwoPane(
                first = { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { above() } },
                second = { Column(Modifier.fillMaxSize().verticalScroll(scroll)) { below() } },
                modifier = modifier.fillMaxSize(),
                info = adaptive,
                scrollPanes = false,
            )
        }

        Posture.Tabletop -> {
            TabletopLayout(
                top = above,
                bottom = { Column(Modifier.fillMaxSize().verticalScroll(scroll)) { below() } },
                modifier = modifier.fillMaxSize(),
                info = adaptive,
                scrollBottom = false,
            )
        }

        Posture.Flat -> {
            ScreenColumn(modifier, scroll) {
                above()
                below()
            }
        }
    }
}

private val IconSize = 72.dp

@Composable
private fun Identity(
    info: AboutInfo,
    onContact: (AboutContact) -> Unit,
) {
    val padding = Modifier.fillMaxWidth().padding(horizontal = DsTokens.spacing.m, vertical = DsTokens.spacing.xs)
    Column {
        if (info.icon != null) Image(painterResource(info.icon), contentDescription = null, padding.size(IconSize))
        Text(info.appName, padding.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
        Version(stringResource(R.string.factory_settings_version, info.versionName, info.versionCode))
        Text(info.maker, padding, style = MaterialTheme.typography.bodyLarge)
        info.flavorLine?.let { Text(it, padding, style = MaterialTheme.typography.bodyMedium) }
        info.contact?.takeIf { it.value.isNotBlank() }?.let { contact ->
            SettingsRow(contact.label, onClick = { onContact(contact) }, supporting = contact.value)
        }
    }
}

/** Tap or long press copies the version, for a bug report. */
@Composable
private fun Version(version: String) {
    val context = LocalContext.current
    val label = stringResource(R.string.factory_settings_copy_version)
    val copy = {
        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(label, version))
    }
    Text(
        version,
        Modifier
            .fillMaxWidth()
            .combinedClickable(onClickLabel = label, onLongClickLabel = label, onLongClick = copy, onClick = copy)
            .semantics {
                customActions =
                    listOf(
                        CustomAccessibilityAction(label) {
                            copy()
                            true
                        },
                    )
            }.heightIn(min = DsTokens.spacing.touchTarget)
            .padding(horizontal = DsTokens.spacing.m, vertical = DsTokens.spacing.s),
        style = MaterialTheme.typography.bodyLarge,
    )
}

@Composable
private fun Privacy(
    text: String,
    onPolicy: (() -> Unit)?,
) {
    Card(Modifier.fillMaxWidth().padding(DsTokens.spacing.m)) {
        Column(Modifier.padding(DsTokens.spacing.m)) {
            Text(
                stringResource(R.string.factory_settings_privacy),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
            )
            Text(text, style = MaterialTheme.typography.bodyLarge)
            if (onPolicy != null) {
                OutlinedButton(onClick = onPolicy, Modifier.heightIn(min = DsTokens.spacing.touchTarget)) {
                    Text(stringResource(R.string.factory_settings_privacy_policy))
                }
            }
        }
    }
}

@Composable
private fun Licenses(
    licenses: List<License>,
    open: List<String>,
    onToggle: (String) -> Unit,
) {
    if (licenses.isEmpty()) return
    SectionHeader(stringResource(R.string.factory_settings_licenses))
    licenses.forEach { license ->
        val expanded = license.name in open
        val state =
            stringResource(if (expanded) R.string.factory_settings_expanded else R.string.factory_settings_collapsed)
        val toggle =
            Modifier
                .clickable(role = Role.Button) { onToggle(license.name) }
                .semantics { stateDescription = state }
        RowBody(license.name, supporting = null, modifier = toggle)
        if (expanded) {
            Text(
                license.text,
                Modifier.fillMaxWidth().padding(horizontal = DsTokens.spacing.m),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
