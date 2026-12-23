# feature-api

How an app shell learns about features without naming them. Uses Navigation 3.

| API | Use |
|---|---|
| `FeatureEntry` | Implemented once per feature module: id, title, icon, `tier`, `distributionClass` (PS, PC, PP), route, destinations, home card; optional order, `requiredAccess`, `premiumCapable`, help |
| `FeatureRegistry(entries)` | Stable order, lookup by id, union of required access, help, `destinations(scope, navigator)` for the app's `entryProvider`; rejects duplicate ids |
| `FeatureNavigator` | What a feature's destinations receive: `push(key)` opens another of its screens (nothing happens if an equal key is already on top, so a double tap opens one) and must only push keys the feature registers in its own `destinations` (any other key makes the shell throw when drawn); `back()` pops whatever is on top. `FeatureNavigator(backStack)` wraps the app's back stack |
| `Entitlements.AllEnabled` | Gating hook until a paywall exists |

Route keys, and every key a feature pushes, must be `@Serializable` `NavKey`s, and not private (the saver finds their serializer by reflection), so the app can keep its back stack with `rememberNavBackStack` and restore it after process death. The catalog's Features screen shows the whole loop: `rememberNavBackStack`, `NavDisplay` and a feature with a list and a detail screen.

A feature's home-screen widget buttons are not part of `FeatureEntry`: it offers any number of `widgetkit` `WidgetAction`s, which the app passes to its widget (`widgetkit/README.md`).

Put each feature's strings and icons in its own module, so a build without the module has no trace of it.
