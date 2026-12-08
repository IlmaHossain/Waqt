# core/

`core/` holds the code that is **shared by many screens** but is not a screen itself.
Feature modules (`feature/*`) are the screens; `core/*` is what they stand on.

| Module | Layer | What it does |
| --- | --- | --- |
| `domain` | Domain (centre) | Prayer-time maths, reminder rules, entities, repository interfaces, use cases. Pure Kotlin, no Android. |
| `common` | Shared helpers | Dispatcher qualifiers, `Result` wrapper. Pure Kotlin. |
| `data` | Data | Repository implementations that combine the storage modules below. |
| `database` | Data | Room database (reminder rules, cities, alarm log). |
| `datastore` | Data | Proto DataStore (user settings). |
| `location` | Platform | GPS, geocoding, offline city search. |
| `alarm` | Platform | AlarmManager scheduling, adhan playback service, notifications. |
| `designsystem` | Presentation (shared) | Theme from `docs/design/tokens.md`, fonts, shared components. |
| `ui` | Presentation (shared) | Shared composables and the English/Bangla formatter. |

Dependencies point inward: features → `domain`, and data/platform modules implement
interfaces declared in `domain`. `domain` depends on no other project module, so the most
error-prone logic (prayer times, reminder clamping) is tested on the JVM in seconds.
