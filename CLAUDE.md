# Waqt (ওয়াক্ত) — project brief for Claude Code

Waqt is an offline-first Android app that calculates the five daily prayer times on the phone, plays the adhan when each prayer begins, and lets the user move any prayer's reminder to a time inside that prayer's window. English + Bangla, Hanafi + Shafi'i, Qibla compass, Hijri + Gregorian calendar. No backend.

## Sources of truth (read before building a feature)

| File | Use it for |
| --- | --- |
| `docs/SRS.md` | **What** to build. Every requirement has an ID (FR-ADH-14, NFR-03 …). SRS wins over everything else. |
| `docs/PLAN.md` | **How** to build it: architecture, modules, tech stack, code sketches, roadmap. |
| `docs/design/README.md` | Which screen image belongs to which feature and requirement, plus the navigation map. |
| `docs/design/screens/*.png` | The UI to match, one image per screen, light and `*Dark.png`. Open the image before building or changing a screen. |
| `docs/design/html/*.html` | The same screens as static HTML (same file names). Read a screen's HTML for exact per-element values: sizes, padding, gaps, colours, font weights, radii (1 px = 1 dp/sp), and to lift inline SVG icons. It is a reference to translate into Compose, not code to embed (no WebView). |
| `docs/design/tokens.md` | Exact colours, type sizes, radii, spacing. Use these, never eyeball from the PNG. |

The PNGs use sample data (Dhaka, 3 Dec 2026). Never hard-code their times or dates.

## Architecture rules (do not break)

- Clean architecture, three layers. Dependencies point inward to `:core:domain`.
- `:core:domain` is a pure Kotlin/JVM module: **no `android.*` imports**, no Compose, no Room. Entities, repository interfaces (ports), use cases.
- Data/platform code (`:core:data`, `:core:database`, `:core:datastore`, `:core:location`, `:core:alarm`) implements the ports. Hilt binds them.
- Features (`:feature:*`) talk only to use cases. One ViewModel per screen exposing an immutable `UiState` via `StateFlow`; one-off events via `Channel`. Composables are stateless; a `*Route` composable collects state.
- Inject a `Clock`/time source everywhere time matters; never call `Instant.now()` or `System.currentTimeMillis()` directly in domain or ViewModels.
- Use the **location's `ZoneId`** for all prayer-time maths, never the device default (FR-PT-07).

Module list and package layout: `docs/PLAN.md` → "Gradle module structure".

## Tech stack

Kotlin, coroutines/Flow · Jetpack Compose + Material 3 · Compose Navigation (type-safe routes) · Hilt · `adhan2` (Batoul Apps) for prayer times · `java.time.chrono.HijrahDate` + user offset · Room + Proto DataStore · Fused Location (fallback `LocationManager`) · AlarmManager + foreground service (`mediaPlayback`) · WorkManager · Media3 ExoPlayer · JUnit 5, Turbine, MockK, Robolectric, Compose UI tests. Versions live only in `gradle/libs.versions.toml`. minSdk 26, targetSdk latest. Package: `com.<you>.waqt` (set this once and keep it).

## Domain behaviour that is easy to get wrong

- **Times are never stored.** Calculate each date's times when needed. Reminders are stored as rules (`ReminderTrigger.AtStart`, `AfterStart(n)`, `ExactTime(t)`, `BeforeEnd(n)`) and resolved against that day's window.
- **Window clamp (FR-ADH-04):** a resolved reminder must lie in `[start, end − 1 min]`; if clamping changed it, the editor shows a warning.
- **Defaults (FR-ADH-14):** after setup, Fajr/Dhuhr/Asr/Maghrib/Isha are ON, trigger AtStart, Makkah adhan (Fajr uses its Fajr version). Sunrise OFF. The user never has to set an alarm.
- **Scheduling:** keep only the next 1–2 alarms booked; after one fires, compute and book the next. Re-run `ScheduleAllRemindersUseCase` on boot, package replaced, time/zone change, settings change, location move > 10 km, and from a daily WorkManager job after midnight.
- **Audio (FR-ADH-11, FR-ADH-17):** play on `USAGE_ALARM`. Ringer silent/vibrate → play unless "Play adhan when phone is on silent" is OFF (default ON). DND → stay silent unless "Play adhan during Do Not Disturb" is ON (default OFF).
- **Permissions denied (FR-ADH-16):** no notifications → persistent Home banner; no exact alarms → still schedule (may be late) and flag in the reliability checklist.
- **Hijri:** date + user offset (−2…+2); the Hijri day advances at Maghrib.
- **Qibla:** great-circle bearing to 21.4225° N, 39.8262° E; heading from `TYPE_ROTATION_VECTOR` + `GeomagneticField` declination; aligned within ±3°. Dhaka ≈ 278°, ≈ 5,172 km.

## Localization

- Every user-facing string in `values/strings.xml` **and** `values-bn/strings.xml`. No hard-coded text in Kotlin or Compose.
- Bangla mode: Bangla digits (০–৯) and day-part words (ভোর, সকাল, দুপুর, বিকাল, সন্ধ্যা, রাত) via one formatter in `:core:ui`. Fonts: Inter, Hind Siliguri, Amiri (bundle them in `res/font`).
- Per-app language via `AppCompatDelegate.setApplicationLocales`; `locales_config.xml` declares `en` and `bn`.

## UI rules

- Match the PNG for the screen; take per-element values from its HTML file and shared values from `tokens.md`. Map repeated HTML colours to theme colours, not hard-coded hex. Build a Compose theme in `:core:designsystem` (light + dark colour schemes from the tokens) and reuse its components.
- Touch targets ≥ 48 dp, `contentDescription` on every icon-only control, text must scale to 200%, contrast ≥ 4.5:1.
- Support light, dark and system theme; dynamic colour is opt-in only.

## Working agreement

- Build in roadmap order (`docs/PLAN.md` → "Roadmap"): Foundation → Core times → Adhan → Qibla & Hijri → Beta. The adhan engine must be solid before beta.
- Start every file with a short header comment (1–3 plain lines) saying what it is for and where it fits: `//` above `package`/`plugins` in Kotlin and `.kts`, `#` in TOML. A module's `build.gradle.kts` header describes the module's responsibility. Add one when substantially rewriting a file that lacks it. Keep KDoc on public classes too.
- Reference requirement IDs in test names or KDoc and in commit messages, e.g. `feat(reminder): clamp exact time to window (FR-ADH-04)`.
- Write domain unit tests first for anything in "Domain behaviour that is easy to get wrong". Prayer-time tests compare against a published reference timetable within ±1 minute (NFR-01).
- If a requirement is unclear or the SRS and a PNG disagree, follow the SRS and leave a `TODO(SRS-question): …` note instead of guessing.
- Don't add network calls, analytics SDKs or ads (NFR-14). The only allowed network use in v1.0 is the optional Qibla map fallback.

## Commands

```bash
./gradlew assembleDebug          # build
./gradlew test                   # JVM unit tests (domain, ViewModels, Robolectric)
./gradlew connectedDebugAndroidTest  # instrumented tests on a device/emulator
./gradlew lint detekt ktlintCheck    # static checks (once configured)
```

CI (`.github/workflows/ci.yml`) runs `test lint detekt ktlintCheck assembleDebug` on every push and pull request.

Manual adhan checks on a real device: force Doze with `adb shell dumpsys deviceidle force-idle`, reboot with a reminder booked, and test on at least one Xiaomi or Oppo/Realme phone.
