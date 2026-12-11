package io.github.tutushubham.disclosure

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import io.github.tutushubham.designsystem.DsTokens

/**
 * The body of a [DisclosureSheet]: the title (pane title and heading, focused first), the body, the settings note when
 * [permanentlyDenied], then accept above decline, full width. In a bounded height the text scrolls and the buttons stay
 * below it.
 */
@Composable
public fun DisclosureSheetContent(
    text: DisclosureText,
    permanentlyDenied: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val titleFocus = remember { FocusRequester() }
    BoxWithConstraints(modifier = modifier.fillMaxWidth().semantics { paneTitle = text.title }) {
        val boundedHeight = constraints.hasBoundedHeight
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = DsTokens.spacing.m, vertical = DsTokens.spacing.s),
            verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.s),
        ) {
            val textModifier =
                if (boundedHeight) Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()) else Modifier
            Column(modifier = textModifier, verticalArrangement = Arrangement.spacedBy(DsTokens.spacing.s)) {
                Text(
                    text.title,
                    modifier = Modifier.focusRequester(titleFocus).focusable().semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(text.body, style = MaterialTheme.typography.bodyLarge)
                if (permanentlyDenied) {
                    Text(
                        text.settingsNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Button(
                onClick = onAccept,
                modifier = Modifier.fillMaxWidth().heightIn(min = DsTokens.spacing.touchTarget),
            ) { Text(if (permanentlyDenied) text.settingsLabel else text.acceptLabel) }
            OutlinedButton(
                onClick = onDecline,
                modifier = Modifier.fillMaxWidth().heightIn(min = DsTokens.spacing.touchTarget),
            ) { Text(text.declineLabel) }
        }
    }
    LaunchedEffect(Unit) { titleFocus.requestFocus() }
}

/**
 * A modal bottom sheet that discloses an access before it is requested. Stateless: [onAccept] and [onDecline] decide.
 * Any dismissal (back, swipe down, tap outside, accessibility dismiss) is [onDecline], never consent. It does not
 * close by itself.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun DisclosureSheet(
    text: DisclosureText,
    permanentlyDenied: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalBottomSheet(
        onDismissRequest = onDecline,
        modifier = modifier,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        DisclosureSheetContent(text, permanentlyDenied, onAccept, onDecline)
    }
}
