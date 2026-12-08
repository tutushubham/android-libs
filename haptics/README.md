# haptics

| API | Use |
|---|---|
| `Haptics(view) { settings }.perform(event)` | ToggleOn/Off, Confirm (also completion), Reject, SegmentTick, LongPress |
| `Sound(view) { settings }.completion()` | System click; off by default |

Uses platform view feedback, so the system settings are honoured and no permission is needed. With TalkBack on only Confirm and Reject are felt. For tests use `RecordingHaptics` from `testing`.
