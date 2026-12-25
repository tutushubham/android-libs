# widgetkit

Home-screen widgets on Jetpack Glance: an app's colour schemes, a status-and-buttons layout, buttons that features contribute, and periodic refresh. Holds no text and no icon.

| API | Use |
|---|---|
| `DsWidgetTheme(light, dark, dynamicColor, content)`, `dsWidgetColors(light, dark)` | The schemes the app gives `DsTheme`, as Glance colours |
| `StatusWidgetContent(title, actions, modifier, lines, compactAction)` | Title, text lines and buttons in three layouts (`WidgetLayout`) |
| `WidgetAction`, `widgetActions(context, actions)` | A button a feature contributes; the available ones in order |
| `deepLinkAction(context, uri)`, `deepLinkIntent` | Open a deep link in this app only |
| `RefreshingWidgetReceiver` | `GlanceAppWidgetReceiver` that schedules refresh while a widget is placed |
| `WidgetUpdates` | `schedule`, `cancel`, `requestUpdate` for a receiver class |

Behaviour:
- Buttons: a widget shows only the actions passed to it. There is no discovery, so put an optional feature's action in the source set of the build that has the feature. `isAvailable` hides it while it cannot be used.
- No content slot: nothing else, an ad included, can be put on the layout. `dependencyGuard` keeps `ads-*` out of this module.
- Every button is at least 48 dp and speaks `spokenLabel`; buttons that do not fit are left out from the end (order them by importance). Text lines, then labels, give way to the buttons. A full layout without room for the lines under the title puts them beside it. A compact one puts the parts of its first line, separated by ` · `, on two rows (smaller text on a short widget).
- Set `sizeMode = SizeMode.Exact`. Read changing values inside `provideContent`: Glance may keep a session alive and only recompose it.
- Refresh is periodic (default 30 minutes, floor 15) and the system may delay it. Show when values were read. Call `requestUpdate` when the app itself changes them.
- A system screen that may not exist: link to an app screen and open it there (`device`), which can show a message.
- The app declares the receiver, its `appwidget-provider` XML, the deep link's intent filter and ProGuard rules for its own `ActionCallback` classes. See `catalog`.
- Permissions: none declared here. WorkManager, which Glance depends on, merges `WAKE_LOCK`, `ACCESS_NETWORK_STATE`, `RECEIVE_BOOT_COMPLETED` and `FOREGROUND_SERVICE` into the app.

Dependencies: `androidx.glance:glance-appwidget` and `glance-material3`, `androidx.work:work-runtime-ktx` (all Apache-2.0). No sibling module: `designsystem` takes the app's `ColorScheme`, and so does this.
