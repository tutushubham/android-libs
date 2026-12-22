# media

The phone's photos and videos as albums, and the only way to trash or delete them: the system's own dialog, behind `safety`. It declares no permission, holds no UI and no text.

| API | Use |
|---|---|
| `MediaSource(context).access()` | `Full`, `Selected` (only the items the user picked), `ImagesOnly`, `VideosOnly` or `None` |
| `MediaSource(context).albums()` | Flow of `Album` (MediaStore bucket): id, name, count, bytes, cover; newest first |
| `MediaSource(context).items(albumId)` | Flow of `MediaItem`: id, uri, type, bytes, date, duration; newest first |
| `MediaRemover(context).remove(safety, confirmation, kind, confirm)` | Trash or permanent delete; returns `RemovalOutcome` |
| `MAX_ITEMS_PER_REQUEST` | 2000, one system dialog each |

## Access
The app declares and requests `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO` and, for a real `Selected` answer on Android 14 and later, `READ_MEDIA_VISUAL_USER_SELECTED` (without it the platform reports a temporary full grant). On Android 12 it is `READ_EXTERNAL_STORAGE`.

## Reading
Trashed and unfinished items are left out. The flows read off the main thread and emit again when MediaStore changes. They fail, rather than emit an empty list, when MediaStore does not answer. A permission change emits nothing: collect again. An album's `name` can be null. Thumbnails and playback are the app's (`Album.cover.uri`, `MediaItem.uri`).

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

- `confirm` returns true only for `RESULT_OK`. It is called once per chunk; the first false stops the run, and earlier chunks stay removed.
- After an approval each item is looked up again, and only what MediaStore no longer shows (or shows as trashed) counts as removed. If it cannot be read, nothing is claimed. An item that something else removed while the dialog was open counts as removed.
- `RemovalOutcome`: `chunks` (`Removed`, `Cancelled`, `Failed`), `missing` (gone or already trashed before the dialog), `rejected` (not one photo or video item; never sent). `requested` covers only the keys `safety` let through.
- `removedBytes` is what left the library. Trashing frees no space until the trash is emptied, so the history records a size for `Delete` only.
- A `ProtectedList` sees keys as given: use the uris this module emits.
- If the process dies while a dialog is open, nothing is recorded.

For tests use `FakeMediaSource`, `FakeMediaRemover` and `testMediaItem` from `testing`.

## Checked on the JVM only
Tests run against a stand-in provider. On a phone, still to check: the system dialogs and their limit, what MediaStore shows of trashed items, selected-photos access, and SD card volumes.

Test: `./gradlew :media:check`.
