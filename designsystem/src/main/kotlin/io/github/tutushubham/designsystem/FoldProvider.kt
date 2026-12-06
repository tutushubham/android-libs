package io.github.tutushubham.designsystem

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.IntRect
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** Where the fold comes from. The only posture input: tests and the posture lab swap it. */
public interface FoldProvider {
    /** The fold of the window of [context], or null when there is none. */
    public fun folds(context: Context): Flow<Fold?>
}

/** Reads the fold from the platform through `androidx.window`. */
public object WindowFoldProvider : FoldProvider {
    override fun folds(context: Context): Flow<Fold?> {
        val activity = context.findActivity() ?: return flowOf(null)
        return WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity).map { info ->
            info.displayFeatures
                .filterIsInstance<FoldingFeature>()
                .firstOrNull()
                ?.toFold()
        }
    }

    private tailrec fun Context.findActivity(): Activity? =
        when (this) {
            is Activity -> this
            is ContextWrapper -> baseContext.findActivity()
            else -> null
        }
}

internal fun FoldingFeature.toFold(): Fold =
    Fold(
        bounds = IntRect(bounds.left, bounds.top, bounds.right, bounds.bottom),
        orientation = if (orientation == FoldingFeature.Orientation.VERTICAL) FoldOrientation.Vertical else FoldOrientation.Horizontal,
        halfOpened = state == FoldingFeature.State.HALF_OPENED,
        separating = isSeparating,
        occluding = occlusionType == FoldingFeature.OcclusionType.FULL,
    )

/** A provider whose fold is set by hand, for tests, previews and the posture lab. */
public class MutableFoldProvider(
    initial: Fold? = null,
) : FoldProvider {
    private val state = MutableStateFlow(initial)

    /** The fold the provider reports now; set it to simulate folding. */
    public var fold: Fold?
        get() = state.value
        set(value) {
            state.value = value
        }

    override fun folds(context: Context): StateFlow<Fold?> = state
}

/** The provider [rememberAdaptiveInfo] uses; provide another to fake the fold below it. */
public val LocalFoldProvider: ProvidableCompositionLocal<FoldProvider> = compositionLocalOf { WindowFoldProvider }
