# Waqt — Software Requirements Specification (SRS) v1.4

Last updated: 4 Dec 2026 · Source of truth: the "Waqt — Software Requirements Specification" doc on claude.ai (this file is an export).

## 1. Introduction

### 1.1 Purpose

This SRS defines what version 1.0 of **Waqt** (ওয়াক্ত), an Android prayer-time and adhan app, must do. Developers, testers and the product owner use it to agree on scope and to check the finished app. It follows the structure of ISO/IEC/IEEE 29148.

### 1.2 Scope

Waqt calculates the five daily prayer times on the device and plays the adhan when each prayer begins. Users can move any prayer's reminder to a time of their choosing inside that prayer's window. The app supports English and Bangla, Hanafi and Shafi'i madhabs, a Qibla compass, and a combined Hijri and Gregorian calendar. It works offline after setup.

**Out of scope for v1.0:** Quran reader, mosque finder, community features, cloud accounts, iOS, Wear OS and home-screen widgets (planned for v1.1+).

### 1.3 Definitions

| Term | Meaning |
| --- | --- |
| Adhan | The call to prayer, played as audio |
| Prayer window | Period from a prayer's start time to its end time |
| Madhab | School of jurisprudence; here it only changes Asr time (Hanafi: shadow = 2× object height; Shafi'i/Maliki/Hanbali: 1×) |
| Calculation method | Set of sun angles used for Fajr and Isha (e.g. Karachi: 18°/18°) |
| Hijri | Islamic lunar calendar |
| Qibla | Direction of the Kaaba in Makkah (21.4225° N, 39.8262° E) |
| Reminder rule | User setting for when a prayer's alert fires: at start, N min after start, exact clock time, or N min before end |
| Exact alarm | Android alarm that fires at the scheduled minute even in power-saving modes |
| Must / Should / Could | Requirement priority (MoSCoW): Must = release blocker; Should = expected in v1.0, can slip; Could = if time allows |

### 1.4 References

- `docs/PLAN.md` — Product & Technical Plan (architecture, tech stack, roadmap)
- `docs/design/` — UI design: 35 screen images (light and dark) and `tokens.md`
- ISO/IEC/IEEE 29148:2018, Requirements engineering
- Android developer documentation: exact alarms, notification permission, foreground services, per-app language

## 2. Overall description

### 2.1 Product perspective

Waqt is a standalone, offline-first Android app. It needs no backend server: prayer times, Qibla direction and Hijri dates are computed on the device. It uses the phone's location services, compass sensors, alarm and notification system, and audio output.

### 2.2 Product functions (summary)

- Calculate and display daily and monthly prayer times for any location.
- Play the adhan or a notification for each prayer, at a time the user controls.
- Show the Qibla direction with a live compass.
- Show a month calendar with Gregorian and Hijri dates and Islamic events.
- Run fully in English or Bangla.
- Guide the user through permissions and phone settings that affect adhan reliability.

### 2.3 User classes

| User class | Description | Key needs |
| --- | --- | --- |
| Daily worshipper (primary) | Prays five times a day, mostly in Bangladesh; may not read English comfortably | Accurate local times, reliable adhan, Bangla UI |
| Working professional | Prays at work or between meetings | Custom reminder times inside the window, silent/vibrate options |
| Traveller | Moves between cities or countries | Automatic location update, correct time zone, Qibla anywhere |
| Diaspora user | Bangla speaker abroad (UK, Middle East, North America) | Bangla UI with non-Bangladesh methods (MWL, ISNA, Umm al-Qura) |
| Elderly / low-vision user | Uses large text, may need clear contrast | Large-text support, simple navigation, loud reliable adhan |

### 2.4 Operating environment

- Android 8.0 (API 26) and above; phones only for v1.0 (tablets render but are not optimised).
- Works without internet after the first launch. Location lookup by city works offline from a bundled city database.
- Common devices in Bangladesh, including Xiaomi, Samsung, Oppo, Realme, Vivo and Pixel.

### 2.5 Design and implementation constraints

- Kotlin, Jetpack Compose, Material 3, clean architecture with a pure-Kotlin domain layer (see `docs/PLAN.md`).
- Must comply with Google Play policies on exact alarms, full-screen intents and foreground services.
- Adhan audio must be licensed or freely redistributable.
- No ads and no third-party analytics that collect personal data in v1.0.

### 2.6 Assumptions and dependencies

- The device has a working clock and time zone; GPS or a manually chosen city is available.
- A magnetometer is present for the compass; otherwise a fallback view is shown.
- Prayer-time calculation uses an established open-source astronomical library (adhan / adhan2).
- Hijri dates follow the Umm al-Qura calendar with a user offset; local moon-sighting announcements are not fetched automatically in v1.0.

## 3. Functional requirements

Each requirement has an ID used in testing and traceability. "The system shall" is implied in every row.

### 3.1 Onboarding (ONB)

| ID | Requirement | Priority |
| --- | --- | --- |
| FR-ONB-01 | On first launch, show a 3-step setup: language → location → calculation method and madhab. | Must |
| FR-ONB-02 | Show the language step bilingually (English and Bangla) and apply the chosen language immediately to later steps. | Must |
| FR-ONB-03 | Pre-select calculation method and madhab from the detected country (Bangladesh: Karachi, Hanafi). | Must |
| FR-ONB-04 | Show a preview of today's five prayer times on the method step that updates when the madhab changes. | Should |
| FR-ONB-05 | After setup, request notification and exact-alarm permissions, each with an explanation screen and a "Not now" option. | Must |
| FR-ONB-06 | Allow going back to any earlier step without losing choices. | Should |

### 3.2 Location (LOC)

| ID | Requirement | Priority |
| --- | --- | --- |
| FR-LOC-01 | Obtain location using coarse (approximate) location permission only. | Must |
| FR-LOC-02 | Allow choosing a city manually, without location permission, via offline search in English and Bangla. | Must |
| FR-LOC-03 | Store the location's latitude, longitude, name and IANA time zone. | Must |
| FR-LOC-04 | In GPS mode, detect a move of more than 10 km and recalculate times and reschedule alarms. | Should |
| FR-LOC-05 | Let the user save up to 10 favourite places and switch between them. | Could |

### 3.3 Prayer time calculation (PT)

| ID | Requirement | Priority |
| --- | --- | --- |
| FR-PT-01 | Calculate Fajr, Sunrise, Dhuhr, Asr, Maghrib and Isha for any date and location on the device. | Must |
| FR-PT-02 | Support at least these methods: Karachi, MWL, ISNA, Umm al-Qura, Egyptian, Dubai, Moonsighting Committee, and custom Fajr/Isha angles. | Must |
| FR-PT-03 | Let the user choose one of four schools: Hanafi (Asr at 2× shadow), Shafi'i, Maliki or Hanbali (Asr at 1× shadow). | Must |
| FR-PT-04 | Apply a high-latitude rule (middle of night, seventh of night, or twilight angle) automatically above 48° latitude, with manual override. | Should |
| FR-PT-05 | Allow a manual adjustment of −30 to +30 minutes per prayer. | Should |
| FR-PT-06 | Calculate an end time for each prayer: Fajr ends at sunrise, Dhuhr at Asr, Asr at Maghrib, Maghrib at Isha, Isha at next Fajr. | Must |
| FR-PT-07 | Compute all times in the location's time zone, not the device's. | Must |
| FR-PT-09 | For each prayer, show the parts of its window that the user's school marks as preferred ("Preferred until …"), makruh ("Makruh from …") or allowed only with an excuse ("Only with an excuse from …"), computed on the device from that day's sun positions. Show nothing for a prayer that has no such part in that school. Where a boundary is an approximation that a scholar has not yet confirmed, say so in a friendly note. | Should |

### 3.4 Home and timetable (HOME)

| ID | Requirement | Priority |
| --- | --- | --- |
| FR-HOME-01 | Show the current prayer, the next prayer and a live countdown to the next prayer. | Must |
| FR-HOME-02 | Show today's Gregorian date and Hijri date. | Must |
| FR-HOME-03 | List today's prayers with start time, end time and an adhan on/off control per prayer. | Must |
| FR-HOME-04 | Highlight the current prayer and show the custom reminder time for any prayer that has one. | Must |
| FR-HOME-05 | Label Dhuhr as Jumu'ah on Fridays. | Should |
| FR-HOME-06 | Show a monthly timetable with all prayer times per day, highlighting today and Fridays. | Should |
| FR-HOME-07 | Export or share the monthly timetable as PDF or image. | Could |
| FR-HOME-08 | During Ramadan, show Sehri (Fajr) and Iftar (Maghrib) times prominently. | Should |

### 3.5 Adhan and reminders (ADH)

| ID | Requirement | Priority |
| --- | --- | --- |
| FR-ADH-01 | Keep a separate reminder rule for each of the five prayers. | Must |
| FR-ADH-02 | Support four reminder triggers: at start; N minutes after start; exact clock time; N minutes before end. | Must |
| FR-ADH-03 | In the reminder editor, limit the time picker to the prayer's window for today and show a visual bar of start, end and reminder time. | Must |
| FR-ADH-04 | If a saved exact time falls outside the window on a later date, fire at the nearest valid time inside the window (no later than 1 minute before the end) and show a warning in the editor. | Must |
| FR-ADH-05 | Support an optional early heads-up N minutes before a prayer starts. | Should |
| FR-ADH-06 | Offer sound options: at least 5 full adhan voices, takbir only, soft chime, vibrate only, silent notification. | Must |
| FR-ADH-07 | Use a dedicated Fajr adhan (with "as-salatu khayrun min an-nawm") for Fajr. | Must |
| FR-ADH-08 | Let the user preview each sound before choosing it. | Should |
| FR-ADH-09 | When an adhan fires, show a full-screen alert on the lock screen (where Android permits) with Stop and Snooze (5 min). | Must |
| FR-ADH-10 | Stop the adhan when a volume key is pressed. | Should |
| FR-ADH-11 | Play adhan on the alarm audio stream; respect Do Not Disturb unless the user turns on "Play adhan during Do Not Disturb". | Must |
| FR-ADH-12 | Fall back to a high-priority notification when full-screen alerts are not permitted. | Must |
| FR-ADH-13 | Reschedule all alarms after reboot, app update, time change, time-zone change, settings change and location change. | Must |
| FR-ADH-14 | Default reminders: after setup, enable reminders for Fajr, Dhuhr, Asr, Maghrib and Isha with trigger "At start" and the default full adhan (Makkah; its Fajr version for Fajr). Sunrise has no reminder by default. The user does not need to set any alarm for the adhan to play. | Must |
| FR-ADH-15 | Turning off a prayer's bell disables only its alert; that prayer's times stay visible on Home, in the monthly timetable and in the calendar. | Must |
| FR-ADH-16 | If notification permission is denied, show a persistent banner on Home ("Adhan is off — tap to allow") that opens the permission request or system settings. If exact alarms are denied, still schedule alarms (they may be up to an hour late, or arrive as a silent notification, on Android 12 and later; the app says so in plain words) and flag it in the reliability checklist. | Must |
| FR-ADH-17 | Provide a setting "Play adhan when phone is on silent", ON by default. When it is OFF and the phone's ringer is on vibrate, show the adhan notification with vibration only; when the ringer is on silent, show the notification with no sound or vibration. The setting applies to all prayers. (A per-prayer override is deferred to v1.1.) | Must |

### 3.6 Language and localization (LANG)

| ID | Requirement | Priority |
| --- | --- | --- |
| FR-LANG-01 | Provide the complete UI in English and Bangla, switchable in-app without restart. | Must |
| FR-LANG-02 | In Bangla, show digits as Bangla numerals (০–৯) and use Bangla prayer, month and weekday names. | Must |
| FR-LANG-03 | In Bangla, show times with day-part words that follow that day's prayer times at the location: ভোর from Fajr, সকাল from sunrise, দুপুর from Dhuhr, বিকাল from Asr, সন্ধ্যা from Maghrib, রাত from Isha until the next Fajr. Where the times are unknown, use clock hours. | Should |
| FR-LANG-04 | Register both languages with Android 13+ per-app language settings. | Should |

### 3.7 Qibla compass (QIB)

| ID | Requirement | Priority |
| --- | --- | --- |
| FR-QIB-01 | Calculate the Qibla bearing from the current location using the great-circle formula. | Must |
| FR-QIB-02 | Show a live compass that rotates with the phone and marks the Qibla direction, corrected from magnetic to true north. Shown as a "Kaaba guide" for older users: a large Kaaba moves around a plain circle as the phone turns, and the user turns until it is under a fixed arrow at the top, with "Turn left / Turn right" in words. No compass letters or tick marks. | Must |
| FR-QIB-03 | Indicate alignment within ±3° by colour change, text and one short vibration (felt even when system touch feedback is off). When compass accuracy is medium, also say "roughly facing" within ±10°, without the haptic tick. | Must |
| FR-QIB-04 | Show the bearing in degrees and the distance to Makkah in km. | Should |
| FR-QIB-05 | Detect low sensor accuracy and show a calibration prompt. | Must |
| FR-QIB-06 | Without a magnetometer, show the Qibla bearing in degrees, the distance and a plain instruction. (The map view with a Qibla line is deferred to v1.1, because it needs the network.) | Could |

### 3.8 Calendar (CAL)

| ID | Requirement | Priority |
| --- | --- | --- |
| FR-CAL-01 | Show a month grid with the Gregorian date and the Hijri date in each day cell. | Must |
| FR-CAL-02 | Allow swapping which calendar is shown first. | Could |
| FR-CAL-03 | Apply a user Hijri offset of −2 to +2 days. Until the user sets one, the default is −1 when the location's time zone is Asia/Dhaka (Bangladesh starts months one day after Umm al-Qura) and 0 elsewhere. | Must |
| FR-CAL-04 | Advance the Hijri date at Maghrib, not midnight, where the current Hijri date is shown. | Should |
| FR-CAL-05 | Mark Islamic events (Ramadan, Eid ul-Fitr, Eid ul-Adha, Arafah, Ashura, Shab-e-Barat, Shab-e-Qadr, Shab-e-Miraj, Islamic New Year, Mawlid) and list upcoming ones, labelled as subject to moon sighting. Night events (Shab-e-Miraj, Shab-e-Barat, Shab-e-Qadr) are shown on their Hijri date, as Islamic Foundation Bangladesh lists them, and the evening before is marked "tonight". | Must |
| FR-CAL-06 | Tapping a day shows its Hijri date and a link to that day's prayer times. | Should |

### 3.9 Settings and appearance (SET)

| ID | Requirement | Priority |
| --- | --- | --- |
| FR-SET-01 | Provide settings for location, method, madhab, high-latitude rule, manual adjustments, language, Hijri offset and notifications. | Must |
| FR-SET-02 | Support light, dark and system theme. | Must |
| FR-SET-03 | Offer Material You dynamic colour as an opt-in. | Could |

### 3.10 Reliability and diagnostics (REL)

| ID | Requirement | Priority |
| --- | --- | --- |
| FR-REL-01 | Provide a "Make adhan reliable" checklist showing the status of notifications, exact alarms, full-screen alerts, battery optimisation and autostart. | Must |
| FR-REL-02 | Detect the phone brand and deep-link to its battery/autostart settings where known (Xiaomi, Oppo, Realme, Vivo, Samsung, Huawei). | Should |
| FR-REL-03 | Show a warning in Settings while any reliability check is failing. | Should |
| FR-REL-04 | Provide a "Test adhan in 1 minute" function. | Must |
| FR-REL-05 | Show the next scheduled alarms and the result of the last adhan (played, stopped, missed). | Should |
| FR-REL-06 | Let the user share a diagnostics report (no location coordinates) with support. | Could |

## 4. Non-functional requirements

Each target below is measurable so it can be tested before release.

| ID | Category | Requirement | Priority |
| --- | --- | --- | --- |
| NFR-01 | Accuracy | Calculated times for Dhaka, Chattogram, Sylhet, London and New York match a reference table for the same method and madhab within ±1 minute on every day of a full year. | Must |
| NFR-02 | Accuracy | Qibla bearing is within ±0.5° of the great-circle value; on-screen heading within ±5° when sensor accuracy is "high". | Must |
| NFR-03 | Reliability | On the reference device matrix with all reliability checks passed, ≥ 99% of scheduled adhans start within 60 seconds of their time over a 7-day soak test, including Doze and overnight idle. | Must |
| NFR-04 | Reliability | Alarms are restored within 2 minutes after reboot, without the user opening the app. | Must |
| NFR-05 | Reliability | Crash-free sessions ≥ 99.5% in the closed beta. | Must |
| NFR-06 | Performance | Cold start to interactive Home screen ≤ 1.5 s on a mid-range device (e.g. 4 GB RAM, 2021-era chipset). | Should |
| NFR-07 | Performance | A full month of prayer times is calculated in ≤ 50 ms; city search returns results in ≤ 150 ms. | Should |
| NFR-08 | Performance | Compass updates at ≥ 30 frames per second with no visible jitter after smoothing. | Should |
| NFR-09 | Battery | Background battery use ≤ 1% per day when no adhan plays (no polling, no background location). | Must |
| NFR-10 | Size | Install size ≤ 25 MB including one full adhan voice; extra voices can be bundled up to 40 MB total. | Should |
| NFR-11 | Usability | A first-time user completes onboarding in ≤ 60 seconds; changing a reminder takes ≤ 4 taps from Home. | Should |
| NFR-12 | Accessibility | Meets WCAG 2.1 AA contrast (4.5:1 text); all controls ≥ 48 dp and labelled for TalkBack; layouts work at 200% font size. | Must |
| NFR-13 | Localization | 100% of user-facing strings exist in English and Bangla; no hard-coded text; Bangla renders correctly with conjuncts. | Must |
| NFR-14 | Privacy | Location never leaves the device; no account or personal data is collected; no ads or ad SDKs. A plain-language privacy policy is published. | Must |
| NFR-15 | Security | Only the components Android requires are exported (launcher activity, boot and time-change receivers); scheduled-alarm state is excluded from cloud backup so a restored phone reschedules cleanly. | Should |
| NFR-16 | Compatibility | Runs on Android 8.0–16, phones 5.0–6.9 inch, light and dark mode. | Must |
| NFR-17 | Maintainability | Domain layer has no Android dependencies and ≥ 90% unit-test line coverage; whole project ≥ 70%. | Should |
| NFR-18 | Offline | All features except the Qibla map fallback work with no network. | Must |

## 5. External interface requirements

### 5.1 User interface

The UI follows the design in `docs/design/` (35 screens in light and dark, Material 3). See `docs/design/README.md` for the screen list and `docs/design/tokens.md` for colours and type.

- **Navigation:** bottom bar with Times, Qibla, Calendar, Settings.
- **Screens:** Home (EN/BN), reminder editor, adhan alert, Qibla, calendar, settings, 3 onboarding steps, 2 permission explainers, reliability checklist, city search, method picker, sound picker, monthly timetable, diagnostics.
- **Brand:** emerald primary (#0F5C4A), gold accent (#C8A24A); Inter for Latin, Hind Siliguri for Bangla, Amiri for Arabic.

### 5.2 Hardware interfaces

| Hardware | Use | If missing |
| --- | --- | --- |
| GPS / network location | Approximate position | Manual city selection |
| Magnetometer + accelerometer (rotation vector) | Compass heading | Map fallback, message shown |
| Speaker / alarm audio stream | Adhan playback | Notification + vibration |
| Vibration motor | Vibrate-only mode, Qibla haptic tick | Silent |

### 5.3 Software interfaces

| Interface | Purpose |
| --- | --- |
| Android AlarmManager (setAlarmClock / setExactAndAllowWhileIdle) | Fire reminders at exact times |
| NotificationManager, full-screen intent | Adhan alert and notifications |
| Foreground service (mediaPlayback) | Play adhan audio |
| Fused Location Provider / LocationManager | Location |
| SensorManager, GeomagneticField | Compass and declination |
| java.time HijrahDate (Umm al-Qura) | Hijri dates |
| WorkManager | Daily safety-net rescheduling |
| Per-app locale (LocaleManager / AppCompat) | Language switching |

### 5.4 Communication interfaces

None required in v1.0. The app makes no network calls except an optional map tile request for the Qibla map fallback.

## 6. Data requirements

Prayer times are computed, never stored or downloaded; the app stores only user choices, a city index and alarm bookkeeping, all on the device.

| Data | Fields | Storage | Retention |
| --- | --- | --- | --- |
| User settings | language, method, madhab, high-latitude rule, manual adjustments, Hijri offset, theme, dynamic colour, location mode, play on silent (default on), play during Do Not Disturb (default off), onboarding done | Proto DataStore | Until uninstall or reset |
| Current location | latitude, longitude, display name (EN/BN), IANA time zone | Proto DataStore | Replaced on change |
| Reminder rules | prayer, enabled, trigger type, trigger value, sound, early heads-up minutes | Room table `reminder_rule` (5 rows) | Until changed |
| Saved places | name EN/BN, latitude, longitude, time zone, country | Room table `saved_city` (≤ 10 rows) | Until deleted |
| City index | name, ASCII name, Bangla name, latitude, longitude, time zone, country | Pre-packaged read-only Room FTS table | Shipped with app |
| Scheduled alarms | request code, prayer, trigger time | Room table `scheduled_alarm` | Cleared after firing |
| Adhan log | prayer, scheduled time, outcome (played / stopped / snoozed / missed) | Room table, last 30 days | Rolling 30 days |
| Adhan audio | Licensed recordings, one regular and one Fajr version per voice | APK assets (or downloadable packs in v1.2) | Shipped with app |

**Validation rules:** manual adjustment −30…+30 min; Hijri offset −2…+2 days; N minutes in reminder triggers 0…120 and must leave the trigger inside the window; latitude −90…+90, longitude −180…+180.

## 7. Key use cases

Six use cases cover the paths that matter most; each lists the requirements it exercises.

### UC-01 First-time setup

**Actor:** new user · **Precondition:** app installed, first launch · **Covers:** FR-ONB-01…06, FR-LOC-01…03, FR-ADH-14, FR-ADH-16

1. User picks Bangla or English.
2. User taps "Use my location" and grants approximate location; the app shows the detected city.
3. App proposes Karachi + Hanafi for Bangladesh; user accepts or changes them.
4. App explains and requests notification and exact-alarm permissions.
5. App opens the reliability checklist, then Home with today's times; alarms are scheduled.

**Alternate:** 2a. User declines location → chooses a city by search. 4a. User taps "Not now" → Home shows a banner that adhan may not play.

### UC-02 Set a custom reminder inside the prayer window

**Actor:** user · **Precondition:** setup done · **Covers:** FR-ADH-01…04

1. On Home, user long-presses Asr (window 3:36–5:13 PM).
2. Reminder editor opens; user selects "Exact time" and sets 4:30 PM.
3. The window bar shows the reminder marker at 4:30; user taps Save.
4. Home shows "Reminder 4:30 PM" on Asr; the alarm is rescheduled.

**Alternate:** 2a. User picks a time outside the window → picker does not allow it. 4a. On a later date Asr ends before 4:30 → reminder fires at the latest valid time and the editor shows a warning.

### UC-03 Receive the adhan

**Actor:** system, user · **Precondition:** reminder enabled, permissions granted · **Covers:** FR-ADH-06…13

1. At the trigger time the alarm fires, even if the phone is locked or idle.
2. App shows the full-screen adhan alert and plays the chosen voice on the alarm stream.
3. User taps Stop, presses a volume key, or lets the adhan finish; or taps Snooze to repeat in 5 minutes.
4. App logs the outcome and schedules the next alarm.

**Alternate:** 2a. Full-screen not permitted → heads-up notification. 2b. Do Not Disturb on and "Play adhan during Do Not Disturb" off → silent notification only.

### UC-04 Find the Qibla

**Actor:** user · **Covers:** FR-QIB-01…05

1. User opens the Qibla tab and holds the phone flat.
2. The dial rotates; the Kaaba marker shows the bearing (e.g. 278° from Dhaka).
3. When the phone points within ±3°, the status turns to "Facing the Qibla" with a haptic tick.

**Alternate:** 2a. Low accuracy → calibration prompt (figure-8 motion).

### UC-05 Travel to another city

**Actor:** traveller · **Covers:** FR-LOC-04, FR-PT-07, FR-ADH-13

1. User arrives in a city more than 10 km away; on next app open or daily refresh the app detects the move.
2. App updates the location name and time zone, recalculates times and reschedules alarms.
3. Home shows the new city; Qibla uses the new position.

### UC-06 Fix adhan reliability

**Actor:** user on a Xiaomi phone · **Covers:** FR-REL-01…05

1. Settings shows "Make adhan reliable · 1 step left".
2. User opens the checklist; battery optimisation and autostart are flagged.
3. User taps Fix / Open; the app deep-links to the phone's settings; on return the checks pass.
4. User runs "Test adhan in 1 minute", locks the phone and hears the adhan.

## 8. Acceptance criteria and traceability

v1.0 is accepted for public release when every **Must** requirement passes its test and the release gates below are met.

### 8.1 Release gates

- [ ] All Must FRs pass on the reference device matrix (Pixel, Samsung, Xiaomi, Oppo/Realme; Android 10, 12, 14, 16).
- [ ] NFR-01 accuracy test passes for 5 reference cities × 365 days.
- [ ] NFR-03 7-day adhan soak test passes on each matrix device.
- [ ] Crash-free sessions ≥ 99.5% over a 2-week closed beta with ≥ 50 testers.
- [ ] Bangla UI reviewed by a native speaker; no untranslated strings.
- [ ] TalkBack walkthrough of every screen with no blockers.
- [ ] Google Play pre-launch report has no policy or accessibility errors; privacy policy published.

### 8.2 Sample acceptance tests

| Test | Steps | Expected result | Verifies |
| --- | --- | --- | --- |
| AT-01 Hanafi vs Shafi'i | Set Dhaka, Karachi; switch madhab | Asr changes; other times unchanged | FR-PT-03 |
| AT-02 Exact reminder | Set Asr reminder 4:30 PM; lock phone; wait | Adhan starts 4:30 PM ± 60 s with full-screen alert | FR-ADH-02, 09 |
| AT-03 Window clamp | Set Asr exact time later than Maghrib on a test date | Fires 1 min before Maghrib; editor shows warning | FR-ADH-04 |
| AT-04 Reboot | Schedule a reminder; reboot; do not open app | Adhan plays on time | FR-ADH-13, NFR-04 |
| AT-05 Bangla | Switch to বাংলা | All text and digits in Bangla, no restart | FR-LANG-01…02 |
| AT-06 Qibla | Stand in Dhaka; align phone with a known bearing of 278° | Status shows "Facing the Qibla" within ±3° | FR-QIB-01…03 |
| AT-07 Hijri offset | Set offset −1 | Every Hijri date shifts back one day | FR-CAL-03 |
| AT-08 Time zone | Change location from Dhaka to London | Times shown in Europe/London time; alarms rescheduled | FR-PT-07, FR-LOC-04 |
| AT-09 Silent mode | Enable Do Not Disturb; "Play adhan during Do Not Disturb" off | Notification only, no sound | FR-ADH-11 |
| AT-10 Diagnostics | Tap "Test adhan in 1 minute" | Adhan plays after 60 s ± 5 s | FR-REL-04 |
| AT-11 Defaults | Fresh install; finish setup without opening any reminder settings; lock phone | Adhan plays at the start of the next prayer; Sunrise stays silent | FR-ADH-14 |
| AT-12 Permission denied | Deny notification permission during setup | Home shows the "Adhan is off" banner; tapping it re-requests permission | FR-ADH-16 |
| AT-13 Silent phone | Ringer on vibrate; run with "Play adhan when phone is on silent" on, then off | On: adhan plays at alarm volume. Off: notification with vibration only, no sound | FR-ADH-11, FR-ADH-17 |

### 8.3 Traceability

| Requirement group | Screens (`docs/design/screens/`) | Test level |
| --- | --- | --- |
| ONB | OnboardLanguage, OnboardLocation, OnboardMethod, PermNotifications, PermExactAlarm | UI test, manual |
| LOC | OnboardLocation, CitySearch | Unit, integration |
| PT | Main, MonthlyTable, MethodPicker | Unit (reference tables) |
| HOME | Main, HomeBangla, HomeDark, MonthlyTable | UI test, screenshot |
| ADH | Reminder, Adhan, SoundPicker | Unit, Robolectric, device soak |
| LANG | HomeBangla, OnboardLanguage, Settings | Screenshot (EN/BN) |
| QIB | Qibla, QiblaDark | Unit, manual field test |
| CAL | Calendar | Unit, UI test |
| SET | Settings, MethodPicker | UI test |
| REL | Reliability, Diagnostics | Manual device matrix |

## 9. Open issues

These decisions are needed before development starts; each affects the requirements noted.

| # | Question | Affects |
| --- | --- | --- |
| 1 | App icon. (Name decided on 4 Dec 2026: Waqt / ওয়াক্ত.) | Branding, store listing |
| 2 | Which adhan recordings can be licensed or are freely redistributable, and who records the local Bangladeshi muezzin? **Decided 15 Dec 2026: commission recordings (a Bangladeshi muezzin first); until then the app shows only voices it has a licensed recording for, named by style, not by reciter.** | FR-ADH-06…07, NFR-10 |
| 3 | Which official Bangladesh prayer timetable (e.g. Islamic Foundation Bangladesh) is the reference for the accuracy test? **Decided 15 Dec 2026: Islamic Foundation Bangladesh for Dhaka, Chattogram, Sylhet; East London Mosque for London; Kemenag for Jakarta. The IFB permanent timetable must still be obtained from IFB.** | NFR-01 |
| 4 | Default Hijri offset for Bangladesh: fixed −1, 0, or fetched from remote config in a later release? **Decided 16 Dec 2026: default −1 for Asia/Dhaka, 0 elsewhere (FR-CAL-03). Checked against IFB's 2027 month-start list: all 13 months are Umm al-Qura − 1 day.** | FR-CAL-03 |
| 5 | Will Google Play accept the app under its alarm-app policy for `USE_EXACT_ALARM` and full-screen intents, or must it rely on the user granting them? **Decided 15 Dec 2026: keep `SCHEDULE_EXACT_ALARM`, which the user grants.** | FR-ADH-09, FR-ONB-05 |
| 6 | Is the Qibla map fallback worth its network dependency in v1.0, or should it move to v1.1? **Decided 15 Dec 2026: moved to v1.1 (FR-QIB-06).** | FR-QIB-06, NFR-18 |

### Revision history

| Version | Date | Change |
| --- | --- | --- |
| 1.0 | 4 Dec 2026 | First full draft from the product plan and UI design |
| 1.1 | 4 Dec 2026 | Added default reminders, permission-denied behaviour and silent-phone setting (FR-ADH-14…17, AT-11…13); app renamed to Waqt |
| 1.2 | 16 Dec 2026 | Four schools and per-prayer makruh times (FR-PT-03, FR-PT-09); owner decisions on open issues 2–6 applied to FR-ADH-16, FR-ADH-17, FR-QIB-03, FR-QIB-06, FR-CAL-03, FR-CAL-05 |
| 1.3 | 16 Dec 2026 | Bangla day-part words follow the prayer times (FR-LANG-03, owner decision D8) |
| 1.4 | 16 Dec 2026 | Owner change requests: Qibla "Kaaba guide" layout with a vibration on alignment (FR-QIB-02, FR-QIB-03); Bangla digits drawn with Noto Sans Bengali (FR-LANG-02) |
