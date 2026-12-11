# scan

Pure Kotlin file scanning for cleaners. No Android dependency, no permissions: the app passes the roots it can read.

| API | Contract |
|---|---|
| `Scanner.scan()` | `Flow<ScanEvent>`: `Progress` (at most every 100 files, and once at the end), then one `Finished` with the files and the folders that could not be read |
| `FileTreeScanner(roots, dispatcher, include)` | Walks `roots` on `dispatcher` (default `Dispatchers.IO`), never the caller's thread; skips symbolic links; checks cancellation before every entry, so cancelling the collector stops the walk at once. A missing root is listed in `unreadable` |
| `PathPolicy(ownPackage).canDelete(path)` | `Allowed` only for shared storage and this app's own private folders; `OtherAppData` for any other app's `/data/...` or `Android/data|obb|media`; `UserMedia` for the media folders (DCIM, Pictures, Movies, Music, ...) and media extensions anywhere; `StorageRoot` for a root itself; `OutsideStorage` otherwise. Paths are normalised first; names compare ignoring case |
| `formatBytes(bytes, locale)` | SI units as Android shows them: `999 B`, `1.5 kB`, `12.3 MB`, `150 MB` |

Check every found file with `PathPolicy` before offering it for deletion. A file the user picks to delete goes through the system's own delete request instead.

Test: `./gradlew :scan:check`. The public API is dumped in `scan/api/`.
