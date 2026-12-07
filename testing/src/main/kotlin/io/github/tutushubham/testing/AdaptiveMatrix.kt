package io.github.tutushubham.testing

import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import io.github.tutushubham.designsystem.AdaptiveInfo
import io.github.tutushubham.designsystem.Fold
import io.github.tutushubham.designsystem.FoldOrientation
import io.github.tutushubham.designsystem.Posture

/** A half-open vertical hinge in the middle of a window of [width] by [height] pixels, [hinge] pixels wide. */
public fun bookFold(
    width: Int,
    height: Int,
    hinge: Int = 0,
    occluding: Boolean = false,
): Fold =
    Fold(
        bounds = IntRect((width - hinge) / 2, 0, (width + hinge) / 2, height),
        orientation = FoldOrientation.Vertical,
        halfOpened = true,
        occluding = occluding,
    )

/** A half-open horizontal hinge in the middle of the window. */
public fun tabletopFold(
    width: Int,
    height: Int,
    hinge: Int = 0,
    occluding: Boolean = false,
): Fold =
    Fold(
        bounds = IntRect(0, (height - hinge) / 2, width, (height + hinge) / 2),
        orientation = FoldOrientation.Horizontal,
        halfOpened = true,
        occluding = occluding,
    )

/** One cell of the size x posture matrix. Fold bounds assume one pixel per dp, as in JVM layout tests. */
public data class AdaptiveCase(
    public val size: ScreenSize,
    public val posture: Posture,
) {
    public val fold: Fold?
        get() =
            when (posture) {
                Posture.Flat -> null
                Posture.Book -> bookFold(size.widthDp, size.heightDp)
                Posture.Tabletop -> tabletopFold(size.widthDp, size.heightDp)
            }

    public val info: AdaptiveInfo get() = AdaptiveInfo.of(size.widthDp.dp, size.heightDp.dp, fold)
}

/** Every flat size of [screenSizeMatrix], plus book and tabletop at 610 and 900dp wide (testing-strategy.md 4). */
public val adaptiveMatrix: List<AdaptiveCase> =
    screenSizeMatrix.map { AdaptiveCase(it, Posture.Flat) } +
        screenSizeMatrix
            .filter { it.widthDp >= 610 }
            .flatMap { listOf(AdaptiveCase(it, Posture.Book), AdaptiveCase(it, Posture.Tabletop)) }
