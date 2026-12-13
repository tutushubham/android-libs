package io.github.tutushubham.widgetkit

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.glance.action.Action
import androidx.glance.appwidget.action.actionStartActivity

/**
 * One button a feature adds to a widget. Data only: an action cannot draw anything.
 *
 * There is no discovery. A widget shows the actions its app passes in, so an app adds the actions of an optional
 * feature in the source set of the build that has that feature.
 */
public interface WidgetAction {
    /** Unique among the actions of one widget. */
    public val id: String

    @get:StringRes
    public val label: Int

    /** What a screen reader says: the destination or effect, not the icon. */
    @get:StringRes
    public val spokenLabel: Int

    @get:DrawableRes
    public val icon: Int

    /** Lower comes first. */
    public val order: Int

    /** Read at every render. False leaves the button out, for a feature that is switched off or lacks its access. */
    public fun isAvailable(context: Context): Boolean = true

    public fun onClick(context: Context): Action
}

/** The buttons to show: the available [actions] by [WidgetAction.order]. Two actions with one id are a wiring error. */
public fun widgetActions(
    context: Context,
    actions: Collection<WidgetAction>,
): List<WidgetAction> {
    val duplicates = actions.groupBy { it.id }.filterValues { it.size > 1 }.keys
    require(duplicates.isEmpty()) { "duplicate widget action ids: $duplicates" }
    return actions.filter { it.isAvailable(context) }.sortedWith(compareBy({ it.order }, { it.id }))
}

/** An intent that only this app can receive. CLEAR_TOP makes a running activity start again with [uri]. */
public fun deepLinkIntent(
    context: Context,
    uri: Uri,
): Intent =
    Intent(Intent.ACTION_VIEW, uri)
        .setPackage(context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

/** Opens [uri] in this app. The app declares the intent filter. */
public fun deepLinkAction(
    context: Context,
    uri: Uri,
): Action = actionStartActivity(deepLinkIntent(context, uri))
