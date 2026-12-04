# Waqt — Product & Technical Plan

Last updated: 4 Dec 2026 · Export of the "Adhan App — Product & Technical Plan" doc on claude.ai. If this plan and `SRS.md` disagree, **SRS.md wins**.

## Overview

The app (name: **Waqt** / **ওয়াক্ত**) is an offline-first Android app that calculates the five daily prayer times on the device, plays the adhan when each prayer begins, and lets the user move any reminder to a time of their choosing inside that prayer's window. It ships in English and Bangla, supports Hanafi and Shafi'i madhabs, and adds a Qibla compass plus a dual Hijri / Gregorian calendar.

**Primary users:** Muslims in Bangladesh and the Bangla-speaking diaspora, then any user worldwide (location-based calculation works everywhere).

**Goals for v1.0**

- Accurate prayer times for any location with no internet after first launch (GPS or manual city).
- Adhan alarms that fire on time even with Doze, battery saver and after a reboot.
- Per-prayer custom reminder: at start time, X minutes after start, or an exact clock time within the window (e.g. Asr 4:00–5:00 pm, remind at 4:30 pm).
- Full English / বাংলা UI including Bangla numerals.
- A modern Material 3 design with light/dark themes and dynamic colour.
- Clean architecture: testable domain logic, swappable data sources, modular codebase.

**Non-goals for v1.0:** Quran reader, mosque finder, community features, iOS. These are candidates for later releases.

## Feature specification

### 1. Prayer time table

- Shows Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha (+ optional Tahajjud / last third of night, Ishraq, Chasht) for today, with each prayer's **start and end time**.
- Hero card: current prayer, next prayer and a live countdown.
- Weekly and monthly table view, exportable as PDF / shareable image.
- Jumu'ah replaces Dhuhr on Fridays (label only; time is Dhuhr).
- Sehri and Iftar times highlighted during Ramadan.

### 2. Calculation settings

| Setting | Options | Default (Bangladesh) |
| --- | --- | --- |
| Calculation method | Karachi (Univ. of Islamic Sciences), MWL, ISNA, Umm al-Qura, Egyptian, Dubai, Qatar, Kuwait, Singapore, Turkey, Tehran, Moonsighting Committee, Custom angles | Karachi (Fajr 18°, Isha 18°) |
| Madhab (Asr) | Hanafi (shadow = 2×), Shafi'i / Maliki / Hanbali (shadow = 1×) | Hanafi |
| High-latitude rule | Middle of night, Seventh of night, Twilight angle | Auto by latitude |
| Manual adjustment | ±30 min per prayer | 0 |
| Location | GPS (auto-update on travel > 10 km) or manual city search | GPS |

Onboarding auto-suggests method and madhab from the detected country; the user can change both later.

### 3. Adhan & custom reminders (core feature)

Each prayer has its own notification profile:

| Field | Options |
| --- | --- |
| Enabled | On / Off (default: On for the five prayers, Off for Sunrise) |
| Trigger | At start time (default) · N minutes after start · Exact clock time within the window · N minutes before end |
| Sound | Full adhan (Makkah — default, Madinah, Mishary Alafasy, Abdul Basit, Bangladeshi muezzin) · Short takbir · Soft chime · Vibrate only · Silent (notification only) |
| Pre-reminder | Optional: N minutes before start (e.g. 10 min before Fajr) |
| Fajr only | Uses the dedicated Fajr adhan with "As-salatu khairun minan-nawm" |

**Example:** Asr runs 4:00–5:00 pm. The user picks *Exact time* and sets 4:30 pm. The app validates that 4:30 lies inside the window; if the window shifts on a later date so that 4:30 falls outside it, the reminder clamps to the window and the UI shows a small warning.

The adhan screen is a full-screen notification (works on the lock screen) with **Stop**, **Snooze 5 min** and a volume-key-to-mute shortcut. Adhan plays on the alarm stream, so it plays when the phone is on silent or vibrate unless the user turns off "Play adhan when phone is on silent" (default on). Do Not Disturb is respected unless the user turns on "Play adhan during Do Not Disturb" (default off).

### 4. Language: English & বাংলা

- Per-app language switch (Android 13+ native per-app locale; AppCompat fallback for older versions), no app restart.
- Bangla numerals (০–৯) and Bangla prayer names (ফজর, যোহর, আসর, মাগরিব, ইশা).
- Bangla month names for both calendars; Bengali (Bangabda) calendar date as an optional third line.
- Font: Hind Siliguri for Bangla, Inter for English, Amiri for Arabic text.

### 5. Qibla compass

- Great-circle bearing from the user's location to the Kaaba (21.4225° N, 39.8262° E).
- Rotation-vector sensor with low-pass smoothing; heading corrected from magnetic to true north using the device's geomagnetic field model.
- Haptic tick and colour change when aligned within ±3°.
- Calibration prompt (figure-8) when sensor accuracy is low; fallback map view showing the Qibla line if no magnetometer.
- Shows distance to Makkah in km.

### 6. Hijri + Gregorian calendar

- Month grid shows Gregorian date large and Hijri date small in each cell (toggle to swap).
- Hijri computed with Umm al-Qura tables, plus a **±2 day adjustment** because Bangladesh often follows local moon sighting.
- Islamic events marked: Ramadan, Eid ul-Fitr, Eid ul-Adha, Day of Arafah, Ashura, Shab-e-Barat, Shab-e-Qadr, Shab-e-Miraj, Mawlid, Islamic New Year.
- Tap a day to see that day's prayer times.

### 7. Extras (v1.x)

- Home-screen widgets (next prayer + countdown; full-day table) built with Glance.
- Prayer tracker (did I pray?) with weekly streaks.
- Wear OS tile.

## UX & design system

The look is calm and modern: deep emerald night-sky hero, warm gold accent, generous whitespace, rounded 24 dp cards and a subtle geometric (girih) pattern used only as texture in the hero. Screen images are in `docs/design/screens/`; exact values are in `docs/design/tokens.md`.

### Navigation

Bottom navigation bar with four destinations: **Times** (Home), **Qibla**, **Calendar**, **Settings**.

1. **Home** — next-prayer hero with countdown ring, today's list with per-prayer bell toggles.
2. **Qibla** — full-screen compass.
3. **Calendar** — Hijri + Gregorian month grid, events list.
4. **Settings** — location, method, madhab, language, theme, notification profiles.

Secondary screens: Onboarding (3 steps: language → location → method/madhab), permission explainers (notifications, exact alarms), reliability checklist, prayer reminder editor (bottom sheet), adhan full-screen alert, monthly timetable, city search, method picker, sound picker, diagnostics.

### Interaction details

- Countdown ring animates smoothly; current prayer row gets a tinted pill background.
- Tapping a row's bell toggles that prayer's adhan; long-press on the row opens the reminder editor sheet.
- Reminder editor uses a segmented control (At start / After start / Exact time / Before end) and a time-wheel limited to the prayer's window.
- All touch targets ≥ 48 dp; TalkBack labels on every icon; text scales to 200%.
- Edge-to-edge layout, predictive back gesture, splash screen API.

## Clean architecture

The app uses three layers with one rule: dependencies point inward to the domain. The domain is plain Kotlin, so prayer-time maths, reminder rules and Qibla bearing are unit-tested on the JVM with no emulator.

```
┌──────────────────────────────────────────────────────────────┐
│ Presentation · feature modules (Android)                     │
│   Compose screens · ViewModels · UiState + events · Navigation│
└───────────────────────────┬──────────────────────────────────┘
                            │ calls use cases, observes Flows
                            ▼
┌──────────────────────────────────────────────────────────────┐
│ Domain · pure Kotlin, no Android imports                     │
│   Use cases · Entities · Repository ports · Prayer/Qibla math│
└───────────────────────────▲──────────────────────────────────┘
                            │ implements ports (bound with Hilt)
┌───────────────────────────┴──────────────────────────────────┐
│ Data + platform · core modules (Android)                     │
│   Repository impls · Room + DataStore · Location, sensors ·  │
│   Alarm scheduler                                            │
└──────────────────────────────────────────────────────────────┘
```

Presentation talks only to use cases; the data layer implements the repository interfaces the domain declares, and Hilt wires the two together at runtime.

### Layer responsibilities

- **Domain** — entities (`Prayer`, `PrayerTimes`, `Location`, `ReminderRule`, `HijriDate`, `CalculationSettings`), repository interfaces, and use cases such as `GetPrayerTimesForDateUseCase`, `GetNextPrayerUseCase`, `ResolveReminderTimeUseCase`, `ScheduleAllRemindersUseCase`, `GetQiblaDirectionUseCase`, `GetMonthCalendarUseCase`.
- **Data** — repository implementations, Room database (reminder rules, saved cities, city index, alarm bookkeeping), Proto DataStore (settings), `FusedLocationProvider`, sensor manager wrapper, `AlarmManager` scheduler, bundled adhan audio.
- **Presentation** — one ViewModel per screen exposing an immutable `UiState` via `StateFlow`; one-off events via a `Channel`. Compose UI is stateless and previewable.

### Gradle module structure

```
:app                      → Application, MainActivity, NavHost, Hilt entry
:core:domain              → entities, repository interfaces, use cases (kotlin-jvm)
:core:data                → repository impls, mappers
:core:database            → Room DB, DAOs, entities
:core:datastore           → Proto DataStore (user settings)
:core:location            → GPS + reverse geocoding + city DB
:core:alarm               → AlarmScheduler, receivers, AdhanService, notification channels
:core:designsystem        → theme, colours, typography, shared components
:core:ui                  → common composables, formatters (Bangla numerals)
:core:common              → dispatchers, Result wrapper, clock abstraction
:feature:onboarding
:feature:home
:feature:qibla
:feature:calendar
:feature:settings
:feature:reminder         → per-prayer reminder editor
:widget                   → Glance home-screen widgets (v1.1)
build-logic/              → convention plugins (android-library, compose, hilt)
```

### Package layout inside a feature (example `:feature:home`)

```
feature/home/
 ├─ HomeRoute.kt          // collects state, passes lambdas
 ├─ HomeScreen.kt         // stateless UI
 ├─ HomeViewModel.kt
 ├─ HomeUiState.kt
 ├─ components/
 │   ├─ NextPrayerHero.kt
 │   ├─ CountdownRing.kt
 │   └─ PrayerRow.kt
 └─ navigation/HomeNavigation.kt
```

### Data flow example: user sets Asr reminder to 4:30 pm

1. `ReminderEditorViewModel` calls `UpdateReminderRuleUseCase(Prayer.ASR, ReminderTrigger.ExactTime(16:30))`.
2. The use case validates against today's Asr window and saves via `ReminderRepository` (Room).
3. It then calls `ScheduleAllRemindersUseCase`, which computes the next trigger instant for every enabled prayer and hands them to the `AlarmScheduler` port.
4. `AndroidAlarmScheduler` (data layer) cancels old `PendingIntent`s and sets exact alarms.
5. At 4:30 pm `AdhanAlarmReceiver` starts `AdhanPlaybackService` (foreground, media type), which posts the full-screen notification and plays the audio, then reschedules the next alarm.

## Tech stack & key libraries

Use the latest stable versions at project start and pin them in a Gradle version catalog (`libs.versions.toml`).

| Area | Choice | Why |
| --- | --- | --- |
| Language | Kotlin, coroutines + Flow | Standard for modern Android |
| UI | Jetpack Compose, Material 3, Compose Navigation (type-safe routes) | Declarative UI, easy theming |
| DI | Hilt | Binds domain ports to data impls |
| Prayer times | `adhan2` (Batoul Apps, Kotlin Multiplatform) | Proven astronomical engine; supports all methods + madhab |
| Hijri | `java.time.chrono.HijrahDate` (Umm al-Qura) + user offset | Built in, no extra dependency (API 26+) |
| Persistence | Room, Proto DataStore | Typed settings, migrations |
| Location | Play Services Fused Location, Android `Geocoder`; bundled offline city DB (GeoNames cities15000) | Works offline and on devices without Play Services (fallback to `LocationManager`) |
| Alarms | `AlarmManager.setExactAndAllowWhileIdle` / `setAlarmClock`, `BroadcastReceiver`, foreground service | Exact firing under Doze |
| Background | WorkManager (daily rescheduling, location refresh) | Survives process death |
| Audio | Media3 ExoPlayer | Audio focus, fade-in |
| Widgets | Jetpack Glance | Compose-style widgets |
| Localization | String resources `values/` + `values-bn/`, `AppCompatDelegate.setApplicationLocales` | Per-app language |
| Testing | JUnit 5, Turbine, MockK, Compose UI test, Robolectric | See testing section |
| Quality | ktlint / Detekt, Android Lint, Baseline Profiles, LeakCanary (debug) | Consistency and startup speed |
| CI | GitHub Actions: lint → unit tests → assemble → instrumented tests on emulator | |

**Min SDK 26** (Android 8.0) for `java.time` and notification channels; **target SDK = latest**.

## Core implementation details

### Domain models

```kotlin
enum class Prayer { FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA }

enum class Madhab { HANAFI, SHAFI }

data class PrayerWindow(val prayer: Prayer, val start: Instant, val end: Instant)

data class DailyPrayerTimes(val date: LocalDate, val windows: List<PrayerWindow>)

sealed interface ReminderTrigger {
    data object AtStart : ReminderTrigger
    data class AfterStart(val minutes: Int) : ReminderTrigger
    data class ExactTime(val time: LocalTime) : ReminderTrigger
    data class BeforeEnd(val minutes: Int) : ReminderTrigger
}

data class ReminderRule(
    val prayer: Prayer,
    val enabled: Boolean,
    val trigger: ReminderTrigger,
    val sound: AdhanSound,
    val preReminderMinutes: Int?
)
```

### Prayer windows (end times)

| Prayer | Starts | Ends |
| --- | --- | --- |
| Fajr | Fajr angle | Sunrise |
| Dhuhr | Solar noon (+ small safety margin) | Asr start |
| Asr | Shadow length 1× (Shafi'i) or 2× (Hanafi) | Maghrib (makruh time ~15 min before sunset flagged in UI) |
| Maghrib | Sunset | Isha start |
| Isha | Isha angle | Fajr of next day (UI also shows Islamic midnight) |

### Resolving the reminder time

```kotlin
class ResolveReminderTimeUseCase @Inject constructor() {
    operator fun invoke(window: PrayerWindow, rule: ReminderRule, zone: ZoneId): Instant {
        val raw = when (val t = rule.trigger) {
            ReminderTrigger.AtStart -> window.start
            is ReminderTrigger.AfterStart -> window.start.plus(t.minutes.toLong(), MINUTES)
            is ReminderTrigger.BeforeEnd -> window.end.minus(t.minutes.toLong(), MINUTES)
            is ReminderTrigger.ExactTime -> window.start.atZone(zone)
                .with(t.time).toInstant()
        }
        // keep the reminder inside the prayer window
        return raw.coerceIn(window.start, window.end.minusSeconds(60))
    }
}
```

The editor UI shows a warning chip when the clamp changes the user's chosen time (e.g. Asr window shrinks in winter).

### How times stay current

- Times are never stored: each date's times are calculated from the location and the sun's position when needed (Home on open and at midnight; the monthly table for the whole month).
- Reminders are stored as **rules** ("Asr, at start", "Asr, exact 4:30"), not clock times, and resolved against each day's freshly calculated window.

### Alarm scheduling strategy

- Schedule only the **next 2 triggers** at a time (one exact alarm per upcoming reminder); after each fires, compute and schedule the following one. This keeps the alarm count low and self-corrects after time-zone or location changes.
- Use `setAlarmClock()` for adhan alarms (highest reliability, shows alarm icon) or `setExactAndAllowWhileIdle()` if the user turns off "show in status bar".
- Reschedule on: `BOOT_COMPLETED`, `LOCKED_BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, `MY_PACKAGE_REPLACED`, settings change, location change > 10 km.
- A daily WorkManager job just after midnight acts as a safety net that re-runs `ScheduleAllRemindersUseCase`.
- `AdhanPlaybackService` is a foreground service (`mediaPlayback` type) that requests audio focus on `USAGE_ALARM`, stops on Stop, on volume-key press, or when the audio ends.

### Qibla bearing

Great-circle initial bearing from the user (φ1, λ1) to the Kaaba (φ2 = 21.4225°, λ2 = 39.8262°):

```
θ = atan2( sin Δλ · cos φ2 ,  cos φ1 · sin φ2 − sin φ1 · cos φ2 · cos Δλ )
```

The compass needle angle = θ − device true heading. Heading comes from `TYPE_ROTATION_VECTOR` → `getRotationMatrix` → `getOrientation`, plus `GeomagneticField(lat, lon, alt, time).declination` to convert magnetic to true north. Smooth with a low-pass filter (α ≈ 0.15) handling the 359°→0° wrap. For Dhaka the bearing is about 278° (just north of west) and the distance to Makkah about 5,172 km.

### Hijri date

```kotlin
fun hijriFor(date: LocalDate, offsetDays: Int): HijrahDate =
    HijrahDate.from(date.plusDays(offsetDays.toLong()))
```

The Hijri day changes at Maghrib, not midnight: after sunset the app shows the next Hijri date. Bangladesh users can set the offset (typically −1) in Settings; a future version can fetch the official offset from a small remote config.

### Localization

- All strings in `values/strings.xml` and `values-bn/strings.xml`; plurals for minutes.
- `LocaleAwareFormatter` in `:core:ui` converts digits to Bangla (০–৯) and formats times as "ভোর ৪:৫২" / "4:52 AM".
- `locales_config.xml` declares `en` and `bn` so Android 13+ shows the app in system per-app language settings.

## Data model & persistence

Prayer times are always **computed, never downloaded**, so storage only holds user choices and a small cache.

**Proto DataStore — `UserSettings`**

| Field | Type | Example / default |
| --- | --- | --- |
| language | enum EN / BN | BN |
| calculationMethod | enum | KARACHI |
| madhab | enum | HANAFI |
| highLatitudeRule | enum | MIDDLE_OF_NIGHT |
| manualAdjustments | map<Prayer, Int> | {FAJR: 0, ISHA: +2} |
| hijriOffsetDays | Int (−2…+2) | −1 |
| themeMode | enum SYSTEM / LIGHT / DARK | SYSTEM |
| useDynamicColor | Boolean | false |
| locationMode | enum GPS / MANUAL | GPS |
| currentLocation | lat, lon, name, timezone | 23.8103, 90.4125, Dhaka, Asia/Dhaka |
| playOnSilent | Boolean | true |
| playDuringDnd | Boolean | false |
| onboardingDone | Boolean | true |

**Room database — `waqt.db`**

| Table | Columns | Purpose |
| --- | --- | --- |
| reminder_rule | prayer (PK), enabled, triggerType, triggerValue, sound, preReminderMin | One row per prayer |
| saved_city | id, nameEn, nameBn, lat, lon, timezone, country | Manual locations & favourites |
| city_index (FTS4, prepackaged asset) | name, asciiName, nameBn, lat, lon, tz, country | Offline city search |
| scheduled_alarm | requestCode, prayer, triggerAt | Lets us cancel stale PendingIntents reliably |
| adhan_log | prayer, scheduledAt, outcome | Diagnostics, last 30 days |
| prayer_log | date, prayer, status (prayed / missed / qaza) | Prayer tracker (v1.1) |

Mappers convert Room/DataStore types to domain entities inside `:core:data`; nothing above the data layer sees a Room entity.

## Android platform concerns

Reliable adhan delivery is the hardest engineering problem in this app; most user complaints about prayer apps are "adhan didn't play".

| Concern | What to do |
| --- | --- |
| Notification permission (Android 13+) | Request `POST_NOTIFICATIONS` in onboarding with a clear explanation screen. |
| Exact alarms (Android 12+) | Declare `SCHEDULE_EXACT_ALARM`; check `canScheduleExactAlarms()` and deep-link to the system setting if off. Consider `USE_EXACT_ALARM` only if Google Play accepts the app under its alarm-app policy. Listen for `ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` to reschedule. |
| Full-screen adhan (Android 14+) | `USE_FULL_SCREEN_INTENT` is limited to alarm/calling apps; check `canUseFullScreenIntent()` and fall back to a high-priority heads-up notification. |
| Foreground service type (Android 14+) | Declare `foregroundServiceType="mediaPlayback"` for `AdhanPlaybackService` and the matching permission. |
| Doze / App Standby | `setAlarmClock()` is exempt from Doze; also offer the "Ignore battery optimizations" request. |
| OEM battery killers | Xiaomi, Oppo, Vivo, Realme, Samsung (common in Bangladesh) aggressively kill apps. Add a "Make adhan reliable" checklist screen with per-brand deep links to autostart / battery settings. |
| Reboot & updates | Receivers for boot, time/zone change and package replaced re-run the scheduler. Use direct-boot-aware storage for the next alarm so it survives an encrypted reboot before unlock. |
| Location | Request `ACCESS_COARSE_LOCATION` only (fine accuracy is not needed for prayer times); no background location. Manual city avoids location permission entirely. |
| Audio | Play on the alarm stream (`USAGE_ALARM`) so media volume at zero does not silence adhan; honour the "play on silent" and "play during DND" settings. |
| Time zone | Always compute with the location's `ZoneId`, not the device default, so travellers see correct times. |

**Diagnostics screen:** a "Test adhan in 1 minute" button and a status list (exact alarm ✓, notifications ✓, battery optimisation ✗) dramatically cuts support requests.

## Testing strategy

Most risk sits in the domain, so most tests sit there too (pyramid: ~70% unit, ~20% integration, ~10% UI).

| Level | What | Tools |
| --- | --- | --- |
| Domain unit | Prayer times for reference cities (Dhaka, Chattogram, London, New York, Oslo in summer) checked against Islamic Foundation Bangladesh and other published tables within ±1 min; Hanafi vs Shafi'i Asr; reminder resolution and clamping; Qibla bearing; Hijri offset and Maghrib day change | JUnit 5, fixed `Clock` |
| ViewModel | State transitions, countdown ticking, errors | Turbine, coroutine test dispatcher, fakes for repositories |
| Data integration | Room DAOs and migrations, DataStore serializers, city FTS search in Bangla and English | Robolectric / instrumented |
| Alarm | Scheduler sets correct `PendingIntent`s; reschedule after boot & time-zone change | Robolectric `ShadowAlarmManager` + manual device matrix |
| UI | Screenshot tests in EN/BN, light/dark, font scale 1.0 and 2.0 | Compose UI test, Roborazzi or Paparazzi |
| Manual device matrix | Xiaomi, Samsung, Oppo/Realme, Pixel across Android 10–16; Doze forced via `adb shell dumpsys deviceidle force-idle` | Checklist per release |

## Roadmap & milestones

v1.0 ships in about 12 weeks (estimate for one experienced Android developer; about 7–8 weeks with two). The adhan phase is the gate: nothing goes to beta until alarms fire reliably on the device matrix.

| Phase | Weeks | Scope |
| --- | --- | --- |
| 1. Foundation | 1–2 | Modules, CI, design system, domain models, prayer engine |
| 2. Core times | 3–5 | Onboarding, Home screen, location + city search, settings, EN/BN |
| 3. Adhan (gate) | 6–8 | Reminder editor, alarm scheduler, adhan service, reliability UX |
| 4. Qibla & Hijri | 9–10 | Compass, calendar grid, Islamic events, monthly table |
| 5. Beta & launch | 11–12 | Bangla QA, device matrix, closed beta, Play release |

Each phase ends with a working build: after phase 2 the app shows correct times, after phase 3 it is a usable adhan app (internal test track), and phases 4–5 complete the v1.0 scope.

**After launch**

- **v1.1** — home-screen widgets, prayer tracker with streaks, Ramadan mode (Sehri/Iftar alarms).
- **v1.2** — Wear OS tile, more adhan voices as downloadable packs, monthly timetable PDF export.
- **v2.0** — Kotlin Multiplatform domain shared with an iOS app, optional cloud backup of settings.

**Open questions**

- App icon (name decided: Waqt / ওয়াক্ত).
- Which adhan recordings can be licensed or are freely redistributable?
- Should the default Hijri offset for Bangladesh be fixed at −1 or fetched from remote config?
