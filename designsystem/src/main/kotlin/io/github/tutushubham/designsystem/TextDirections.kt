package io.github.tutushubham.designsystem

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection

/** For a caller's text, which reads in its own direction: "31 GB" stays in that order in a right-to-left layout. */
internal fun TextStyle.ownDirection(): TextStyle = copy(textDirection = TextDirection.Content)
