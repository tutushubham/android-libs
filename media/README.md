# media

The phone's photos and videos as albums, and the only way to trash or delete them: the system's own dialog, behind `safety`. It declares no permission, holds no UI and no text.

| API | Use |
|---|---|
| `MediaSource(context).access()` | `Full`, `Selected` (only the items the user picked), `ImagesOnly`, `VideosOnly` or `None` |
| `MediaSource(context).version()` | MediaStore version of the phone's own storage |
| `MediaSource(context).albums()` | Flow of `Album` (MediaStore bucket): id, name, count, bytes, cover; newest first |
| `MediaSource(context).items(albumId)` | Flow of `MediaItem`: id, uri, type, bytes, date, duration; newest first |
| `MediaSource(context).largest(minBytes)` | Flow of `MediaFile` (item, file name, folder relative to its volume): photos and videos of at least that size, largest first |
| `MediaRemover(context).remove(safety, confirmation, kind, confirm)` | Trash or permanent delete; returns `RemovalOutcome` |
| `MAX_ITEMS_PER_REQUEST` | 2000, one system dialog each |

## Access
The app declares and requests `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO` and, for a real `Selected` answer on Android 14 and later, `READ_MEDIA_VISUAL_USER_SELECTED` (without it the platform reports a temporary full grant). On Android 12 it is `READ_EXTERNAL_STORAGE`.

## Reading
Trashed and unfinished items are left out. The flows read off the main thread and emit again when MediaStore changes. They fail, rather than emit an empty list, when MediaStore does not answer. A permission change emits nothing: collect again. An album's `name` can be null. Thumbnails and playback are the app's (`Album.cover.uri`, `MediaItem.uri`).

Store `version()` beside anything that keeps ids or uris (progress, marks). If it has changed, MediaStore rebuilt its database and an old id may name another file: drop them before previewing a removal. It covers the phone's own storage, not SD cards.

## Removing
Keys are `MediaItem.uri` as text:

```kotlin
val preview = safety.preview(FeatureId("clean"), marked.map { it.uri.toString() })
// In the user's confirming tap, from a scope that outlives the screen (a ViewModel):
val confirmation = preview.confirm() ?: return
val outcome = remover.remove(safety, confirmation, RemovalKind.Trash) { request ->
    launchAndAwaitResultOk(request) // StartIntentSenderForResult with request.intentSender
}
```

- `confirm` returns true only for `RESULT_OK`. It is called once per chunk; the first false or exception stops the run, and earlier chunks stay removed. An exception marks the later chunks `Failed`, a false `Cancelled`.
- After an approval each item is looked up again, and only what MediaStore no longer shows (or shows as trashed) counts as removed. An item that something else removed while the dialog was open counts too.
- `Unverified` (`ChunkOutcome.unknown`, history `ActionStatus.Unverified`): the items may or may not be gone. It happens when MediaStore cannot be read afterwards, when the caller is cancelled while the dialog is up (the user can still allow it), and when an item is no longer visible but the app's `access()` changed or its volume was removed. Never tell the user nothing was removed; read the library again.
- "Not visible" is otherwise taken as gone. Under `Selected` access a selection narrowed between the two looks cannot be told from a removal.
- `RemovalOutcome`: `chunks` (`Removed`, `Cancelled`, `Failed`, `Unverified`), `missing` (gone or already trashed before the dialog), `rejected` (not one photo or video item on external storage; never sent). A uri whose volume or type does not match the item is `missing`; `external` matches any external volume. `requested` covers only the keys `safety` let through.
- `removedBytes` is what left the library. Trashing frees no space until the trash is emptied, so the history records a size for `Delete` only.
- A `ProtectedList` sees keys as given: use the uris this module emits.
- If the process dies while a dialog is open, nothing is recorded.

For tests use `FakeMediaSource`, `FakeMediaRemover` and `testMediaItem` from `testing`.

## Checked on the JVM only
Tests run against a stand-in provider. On a phone, still to check: the system dialogs and their limit, what MediaStore shows of trashed items, selected-photos access, and SD card volumes.

Test: `./gradlew :media:check`.
