# Permission disclosure: survey and spec

For `disclosure` (android-libs#17). Question: adopt an open-source permission library for the in-app disclosure shown before every access request, or build our own. Checked 2026-12-11.

## 1. What Play requires

Sources: [User Data policy](https://support.google.com/googleplay/android-developer/answer/10144311), [Prominent disclosure best practices](https://support.google.com/googleplay/android-developer/answer/11150561). Neither page shows an update date; re-check before a Play submission.

| Rule | Detail |
|---|---|
| When | Access, collection, use or sharing of personal or sensitive data the user may not reasonably expect, such as in the background |
| Named triggers | Background location, Accessibility API, package (app) visibility and installed-app inventory, contacts, SMS and call data, microphone, camera, screen recording, restricted permissions used in the background for tracking, research or marketing |
| Where | In the app, during normal use; not only in a privacy policy, terms, settings, store listing or website; not bundled with unrelated disclosures |
| When shown | Immediately before the runtime permission prompt or consent request |
| Content | What data, which feature it enables, how it is used or shared. Suggested form: "[App] collects/uses [data] to enable [feature], [when]." Plain wording |
| Consent | An affirmative action (tap an accept button). Back, home, tapping outside or a timeout is not consent. No auto-dismiss. Offer a decline |
| After a decline | Respect repeated declines; degrade the feature, do not nag |
| Declarations | The permissions declaration may ask for a video of the disclosure, the accept and decline flows, and how the disclosure comes back |

## 2. Which accesses in Phone Optimizer

| Access | Play requires it | Shown by choice |
|---|---|---|
| Usage access (`PACKAGE_USAGE_STATS`, F4.2) | Yes in practice: installed-app inventory and usage | |
| `READ_MEDIA_IMAGES` / `VIDEO` (F10, F11) | Likely: user photos, sensitive | |
| All-files access (F9, F11) | Likely: broad file access; declaration needed | |
| Shizuku / elevated (F7, F8; `full` only) | Not on Play (excluded from `play`) | Yes |
| `WRITE_SETTINGS` (F5) | No: not personal data | Yes |
| Notifications, if ever added | No | Yes |

The owner wants it before every request, so the module shows it for all of them; the split above only matters for the Play declaration text.

## 3. Libraries surveyed

GitHub data read with `gh api` on 2026-12-11. All are Apache-2.0.

| Library | Maintenance | What it does | Disclosure UI | Fit |
|---|---|---|---|---|
| [Accompanist Permissions](https://github.com/google/accompanist) | Active repo, v0.37.3 (2025-04); permissions API still experimental | Compose state for runtime permissions, `shouldShowRationale` | None | Only state; no special access |
| [XXPermissions](https://github.com/getActivity/XXPermissions) | Active, 28.3 (2026-06), 6.8k stars | Runtime and special permissions (all-files, usage, write settings, overlay), OEM quirks | Callback hook, no Compose UI | Broad but View/Fragment based and large; duplicates our `access` |
| [PermissionX](https://github.com/guolindev/PermissionX) | Last push 2024-08 | Runtime permissions, `explainReasonBeforeRequest` dialog | View dialog | Rationale dialog is View-based, not Compose; slowing |
| [PermissionsDispatcher](https://github.com/permissions-dispatcher/PermissionsDispatcher) | Last release 2021, last push 2023 | Annotation processor for runtime permissions | None | Unmaintained; kapt |
| [EasyPermissions](https://github.com/googlesamples/easypermissions) | Archived | Runtime permissions, rationale dialog | View dialog | Archived |
| [Dexter](https://github.com/Karumi/Dexter) | Archived | Runtime permissions | None | Archived |
| [RxPermissions](https://github.com/tbruyelle/RxPermissions) | Archived | RxJava runtime permissions | None | Archived; RxJava |
| [Assent](https://github.com/afollestad/assent) | Archived | Kotlin runtime permissions | None | Archived |
| [permissions-ktx](https://github.com/marcelpinto/permissions-ktx) | Last push 2023, 50 stars | Kotlin runtime permissions | None | Small, quiet |

No library gives a Compose disclosure that meets the consent rules (dismiss is a decline, no auto-dismiss) for both runtime permissions and special access. The requesting part is already covered by AndroidX (`ActivityResultContracts.RequestPermission` / `RequestMultiplePermissions`) and by our `access` providers.

## 4. Edge cases the module must handle

| Case | Expected |
|---|---|
| Decline | No request; result `Declined`; the feature falls back |
| Dismiss by back, swipe down or tap outside | Same as decline, never consent |
| Accept | Then, and only then, the runtime prompt or the settings screen |
| Accepted, then denied in the system prompt | Result `Denied`; the disclosure is not shown again in the same flow |
| Permanently denied (second denial; `shouldShowRequestPermissionRationale` false after a request) | No prompt can appear: the disclosure says so and its accept opens App Info |
| Already granted | Nothing shown |
| Special access granted in Settings (or revoked there) | State read on resume (`access.refresh()`); a granted access shows nothing |
| Several permissions | One disclosure per access, in order; one decline does not cancel the others; unrelated accesses are not bundled |
| Repeated declines | The app decides when to ask again (first use of the feature, X1); the module adds no nagging |
| Rotation, process recreation | Visible sheet and pending step survive (`rememberSaveable`); a result arriving after recreation is delivered once |
| Large font (200 %) | Sheet scrolls; buttons stack and stay reachable |
| TalkBack | Pane title announced, focus moves to the title, buttons labelled with their action, the sheet is not dismissed by an accessibility action as consent |

## 5. Decision

Build our own `disclosure` module (android-libs#17). Reasons: nothing maintained offers a Compose disclosure with the required consent behaviour; the request part needs no library (AndroidX plus `access`); adopting XXPermissions would duplicate `access` and add a large View-based dependency. No `repo-intake` needed since nothing is reused.

API outline (for the Plan stage of #17 to settle):

```kotlin
data class DisclosureText(title, body, acceptLabel, declineLabel, settingsNote) // all from the app
sealed interface DisclosureResult { Granted; Declined; Denied; PermanentlyDenied }

// One access: runtime permission(s) or an AccessProvider
sealed interface DisclosureTarget {
    data class Runtime(val permissions: List<String>) : DisclosureTarget
    data class Special(val provider: AccessProvider) : DisclosureTarget
}

@Composable fun rememberDisclosureRequester(target, text, onResult): DisclosureRequester
interface DisclosureRequester { fun launch() } // shows the sheet unless already granted
@Composable fun DisclosureSheet(text, onAccept, onDecline) // stateless, for the catalog and tests
```

The library declares no permission and holds no app text.
