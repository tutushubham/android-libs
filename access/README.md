# access

Asking for special access, and knowing whether the app has it. Declares no permission: the app declares the ones for the providers it uses, so a build without a feature carries no permission for it.

| API | Use |
|---|---|
| `AccessProvider` | One access: `state`, `refresh()`, `request()`. Implement it to add another |
| `AccessManager(providers)` | `states`, `missing(required)`, `request(id)`, `refresh()` |
| `writeSettingsAccess(context)` | Needs `android.permission.WRITE_SETTINGS` in the app manifest |
| `usageAccess(context)` | Needs `android.permission.PACKAGE_USAGE_STATS` in the app manifest |

`writeSettingsAccess` and `usageAccess` never report `AccessState.Blocked`: the platform does not say that a switch is greyed out (a "restricted setting" on a sideloaded build), so they stay `Needed`. `Blocked` is for your own `AccessProvider` that can tell.

Call `refresh()` when a screen resumes: the user grants these in system settings and nothing announces it. Pass an Activity as `context` to keep the settings page in the app's task; then create the providers in that Activity and keep them no longer than it lives (not in a ViewModel or singleton).

`request()` returning true means the request was started; read the grant from `state` after `refresh()`.

For tests use `FakeAccessProvider` and `verifyAccessProviderContract`: this module's test fixtures, also handed on by `testing`.
