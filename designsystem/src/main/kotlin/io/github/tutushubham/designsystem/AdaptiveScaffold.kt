package io.github.tutushubham.designsystem

import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier

/** One top-level destination. [icon] is decorative: the [label] names it. */
@Immutable
public data class DsDestination(
    val label: String,
    val icon: @Composable () -> Unit,
)

/** Where the navigation sits. */
public enum class NavigationKind { Bar, Rail }

/** A bottom bar on compact widths, a rail from medium width, whatever the height or posture (ux-flows 6.2). */
public fun navigationFor(info: AdaptiveInfo): NavigationKind =
    if (info.widthClass == WidthClass.Compact) NavigationKind.Bar else NavigationKind.Rail

/**
 * The app shell: a navigation bar or rail chosen by [navigationFor] around [content]. Selection is the
 * caller's state. Back stacks, list-detail and insets inside the content stay with the app.
 */
@Composable
public fun AdaptiveScaffold(
    destinations: List<DsDestination>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    info: AdaptiveInfo = rememberAdaptiveInfo(),
    content: @Composable () -> Unit,
) {
    NavigationSuiteScaffold(
        navigationSuiteItems = {
            destinations.forEachIndexed { index, destination ->
                item(
                    selected = index == selected,
                    onClick = { onSelect(index) },
                    icon = destination.icon,
                    label = { Text(destination.label) },
                )
            }
        },
        modifier = modifier,
        layoutType =
            when (navigationFor(info)) {
                NavigationKind.Bar -> NavigationSuiteType.NavigationBar
                NavigationKind.Rail -> NavigationSuiteType.NavigationRail
            },
        content = content,
    )
}
