package io.github.tutushubham.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp

/** Window width class: Compact under 600dp, Medium 600 to 839dp, Expanded from 840dp. */
public enum class WidthClass { Compact, Medium, Expanded }

/** Window height class: Compact under 480dp, Medium 480 to 899dp, Expanded from 900dp. */
public enum class HeightClass { Compact, Medium, Expanded }

/** Book has a vertical hinge half open, Tabletop a horizontal one; everything else is Flat (no posture logic). */
public enum class Posture { Flat, Book, Tabletop }

/** Direction of the fold line: a [Vertical] fold splits the window left and right. */
public enum class FoldOrientation { Vertical, Horizontal }

/**
 * A fold in the window. [bounds] are in window pixels. [separating] folds split the window into two displays;
 * [occluding] folds hide content under the hinge.
 */
@Immutable
public data class Fold(
    val bounds: IntRect,
    val orientation: FoldOrientation,
    val halfOpened: Boolean,
    val separating: Boolean = halfOpened,
    val occluding: Boolean = false,
) {
    /** True when nothing may be drawn or touched across the fold (H2). */
    val avoid: Boolean get() = separating || occluding

    /** The fold bounds widened by [margin] pixels on each side across the fold (H1). */
    public fun safeZone(margin: Int): IntRect =
        when (orientation) {
            FoldOrientation.Vertical -> IntRect(bounds.left - margin, bounds.top, bounds.right + margin, bounds.bottom)
            FoldOrientation.Horizontal -> IntRect(bounds.left, bounds.top - margin, bounds.right, bounds.bottom + margin)
        }
}

/** What a layout needs to decide: size classes, posture and the fold. Build one with [of] for tests. */
@Immutable
public data class AdaptiveInfo(
    val widthClass: WidthClass,
    val heightClass: HeightClass,
    val posture: Posture,
    val fold: Fold?,
) {
    public companion object {
        /** Classify a window of [width] by [height] with an optional [fold]. */
        public fun of(
            width: Dp,
            height: Dp,
            fold: Fold? = null,
        ): AdaptiveInfo =
            AdaptiveInfo(
                widthClass =
                    if (width < 600.dp) {
                        WidthClass.Compact
                    } else if (width < 840.dp) {
                        WidthClass.Medium
                    } else {
                        WidthClass.Expanded
                    },
                heightClass =
                    if (height <
                        480.dp
                    ) {
                        HeightClass.Compact
                    } else if (height < 900.dp) {
                        HeightClass.Medium
                    } else {
                        HeightClass.Expanded
                    },
                posture =
                    when {
                        fold == null || !fold.halfOpened -> Posture.Flat
                        fold.orientation == FoldOrientation.Vertical -> Posture.Book
                        else -> Posture.Tabletop
                    },
                fold = fold,
            )
    }
}

/** The current [AdaptiveInfo]: window size from the window, the fold from the [FoldProvider]. */
@Composable
public fun rememberAdaptiveInfo(provider: FoldProvider = LocalFoldProvider.current): AdaptiveInfo {
    val context = LocalContext.current
    val fold by remember(provider, context) { provider.folds(context) }.collectAsState(initial = null)
    val size = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    return with(density) { AdaptiveInfo.of(size.width.toDp(), size.height.toDp(), fold) }
}
