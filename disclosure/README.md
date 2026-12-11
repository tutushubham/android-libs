# disclosure

A prominent disclosure before an access is requested (Google Play's rule for sensitive permissions and special access), as a Material 3 bottom sheet. The request runs only after the user accepts. Declares no permission and holds no text: the app passes every word and declares the permissions it asks for.

| API | Use |
|---|---|
| `rememberDisclosureRequester(target, text, onResult)` | Returns a `DisclosureRequester`; `launch()` shows the sheet, then requests on accept |
| `DisclosureTarget.Runtime(permissions)` | Runtime permissions asked together as one access (Activity Result API) |
| `DisclosureTarget.Special(provider)` | A special access from `access`, read again when the screen resumes |
| `DisclosureText` | `title`, `body`, `acceptLabel`, `declineLabel`, `settingsNote`, `settingsLabel` |
| `DisclosureResult` | `Granted`, `Declined`, `Denied`, `PermanentlyDenied`; one per launch |
| `DisclosureSheet`, `DisclosureSheetContent` | The stateless sheet and its body, for previews and custom flows |

Behaviour:
- Already granted: nothing shown, `Granted`. An access this build cannot grant (`Unavailable`): nothing shown, `Denied`.
- Decline and every dismissal (back, swipe, tap outside, accessibility dismiss) give `Declined` and request nothing. The sheet never closes by itself.
- Refused in the system prompt: `Denied`, or `PermanentlyDenied` when the system will not ask again (rationale shown before this request, or a second denial; closing the dialog on a first request is `Denied`). `POST_NOTIFICATIONS` below API 33 is not a platform permission: it counts as granted and nothing is shown. No other permission is guessed: where a newer permission replaces an older one (`READ_MEDIA_*` for `READ_EXTERNAL_STORAGE`, `NEARBY_WIFI_DEVICES`, `BODY_SENSORS_BACKGROUND`), the app passes the permission list for the running API level. The same requester's next launch shows `settingsNote`, and its accept (`settingsLabel`) opens App Info; the permission is read again on return.
- Several accesses: one requester each, launched in turn from `onResult`. One decline does not cancel the others. When to ask again is the app's call; the library never nags.
- The sheet and a pending request survive rotation and process recreation; the result is delivered once.

Needs a `ComponentActivity` host (Activity Result registry). For a special access, create the provider in that Activity (see `access`).

Dependencies: `access`, `designsystem`, Compose Material 3, AndroidX Activity Compose.

Tests: `DisclosureTest` (Robolectric) covers each case above, recreation, 200 % font and what TalkBack reads.
