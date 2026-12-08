# feature-api

How an app shell learns about features without naming them. Uses Navigation 3.

| API | Use |
|---|---|
| `FeatureEntry` | Implemented once per feature module: id, title, icon, `tier`, `distributionClass` (PS, PC, PP), route, destinations, home card; optional order, `requiredAccess`, `premiumCapable`, help, widget action |
| `FeatureRegistry(entries)` | Stable order, lookup by id, union of required access, help, widget actions, `destinations(scope, onBack)` for the app's `entryProvider`; rejects duplicate ids |
| `Entitlements.AllEnabled` | Gating hook until a paywall exists |

Put each feature's strings and icons in its own module, so a build without the module has no trace of it.
