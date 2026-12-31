package io.github.tutushubham.designsystem

import androidx.compose.ui.geometry.Rect

/**
 * Squarified treemap (Bruls, Huizing, van Wijk): one rectangle per value, in the order given, together
 * covering [width] by [height], each with an area in proportion to its value. [values] are finite, above zero
 * and largest first. The first rectangle is at the top left.
 */
internal fun squarify(
    values: List<Double>,
    width: Float,
    height: Float,
): List<Rect> {
    if (values.isEmpty() || width <= 0f || height <= 0f) return emptyList()
    // Shares of the largest first, so that summing very large values cannot overflow.
    val largest = values.max()
    val shares = values.map { it / largest }
    val scale = width.toDouble() * height / shares.sum()
    val areas = shares.map { it * scale }
    val rects = ArrayList<Rect>(areas.size)
    var x = 0.0
    var y = 0.0
    var w = width.toDouble()
    var h = height.toDouble()
    var start = 0
    while (start < areas.size) {
        val side = minOf(w, h)
        var end = start + 1
        var sum = areas[start]
        // Largest first, so the first of a row is its largest and the last its smallest.
        var worst = worstRatio(areas[start], areas[start], sum, side)
        while (end < areas.size) {
            val next = worstRatio(areas[start], areas[end], sum + areas[end], side)
            if (next > worst) break
            worst = next
            sum += areas[end]
            end++
        }
        val last = end == areas.size
        if (w >= h) {
            // A column at the left, as wide as its area needs; the last one takes what is left.
            val column = if (last) w else sum / h
            var top = y
            for (i in start until end) {
                val tall = if (i == end - 1) y + h - top else areas[i] / column
                rects += Rect(x.toFloat(), top.toFloat(), (x + column).toFloat(), (top + tall).toFloat())
                top += tall
            }
            x += column
            w -= column
        } else {
            val row = if (last) h else sum / w
            var left = x
            for (i in start until end) {
                val wide = if (i == end - 1) x + w - left else areas[i] / row
                rects += Rect(left.toFloat(), y.toFloat(), (left + wide).toFloat(), (y + row).toFloat())
                left += wide
            }
            y += row
            h -= row
        }
        start = end
    }
    return rects
}

private fun worstRatio(
    largest: Double,
    smallest: Double,
    sum: Double,
    side: Double,
): Double {
    val square = sum * sum
    val along = side * side
    return maxOf(along * largest / square, square / (along * smallest))
}
