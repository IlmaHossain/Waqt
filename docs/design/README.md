# Waqt — design screens

Each PNG is one phone screen at 390 × 844 dp, exported at 2× (780 × 1688 px). Every light screen has a dark twin named `<Screen>Dark.png`; Home's is `HomeDark.png` (for `Main.png`), and the adhan alert is dark-only. Colours, type and spacing: `tokens.md`. Requirement IDs refer to `../SRS.md`.

Each screen also exists as a standalone HTML file in `html/` with the same name (`html/Main.html` ↔ `screens/Main.png`). Open it in a browser, or read its inline styles for exact sizes, padding, colours, weights and radii (1 px = 1 dp/sp). The HTML is a static export of the screen's first state: buttons don't do anything, and icons are inline SVG you can copy into vector drawables. Fonts are in `html/fonts/` (Inter, Hind Siliguri, Amiri — SIL Open Font License, see the LICENSE files).

Sample data on the screens is Dhaka on Thursday 3 December 2026 (Karachi method, Hanafi). Real values come from the prayer engine.

| Screen file | What it shows | Feature module | Requirements |
| --- | --- | --- | --- |
| `Main.png` | Home (English): hero with countdown to next prayer, today's list with bell per prayer, custom reminder chip | `:feature:home` | FR-HOME-01…04, FR-ADH-15 |
| `HomeBangla.png` | Home in Bangla (Bangla numerals and day-part words) | `:feature:home` | FR-LANG-01…03 |
| `Reminder.png` | Asr reminder editor sheet: window bar, 4 trigger modes, time wheel, sound, early heads-up, clamp note | `:feature:reminder` | FR-ADH-01…05 (the per-prayer silent override from FR-ADH-17 is not drawn yet) |
| `Adhan.png` | Full-screen adhan alert on lock screen with Stop / Snooze | `:core:alarm` | FR-ADH-09…10 |
| `Qibla.png` | Qibla compass: dial, Kaaba marker, alignment pill, bearing, distance. **Superseded 16 Dec 2026** by the owner-approved "Kaaba guide" (option A, https://claude.ai/artifact/QRCniavh2kbX3MXoi8XwHC): no letters or ticks, large Kaaba on the rim, turn instruction in words, vibration on alignment | `:feature:qibla` | FR-QIB-01…05 |
| `Calendar.png` | Month grid with Gregorian + Hijri per day, selected-day strip, upcoming events | `:feature:calendar` | FR-CAL-01…06 |
| `Settings.png` | Settings: location, method, madhab segmented, language, Hijri offset, notifications, reliability warning | `:feature:settings` | FR-SET-01, FR-REL-03 |
| `OnboardLanguage.png` | Onboarding 1/3: choose Bangla or English | `:feature:onboarding` | FR-ONB-01…02 |
| `OnboardLocation.png` | Onboarding 2/3: use location or choose city | `:feature:onboarding` | FR-LOC-01…03 |
| `OnboardMethod.png` | Onboarding 3/3: recommended method, madhab cards, live preview | `:feature:onboarding` | FR-ONB-03…04 |
| `PermNotifications.png` | Explainer before the notification permission request | `:feature:onboarding` | FR-ONB-05 |
| `PermExactAlarm.png` | Explainer before the exact-alarm setting | `:feature:onboarding` | FR-ONB-05 |
| `Reliability.png` | "Make adhan reliable" checklist (5 checks, brand detection) | `:feature:settings` | FR-REL-01…03 |
| `CitySearch.png` | Offline city search in English/Bangla, saved places | `:feature:settings` | FR-LOC-02, FR-LOC-05 |
| `MethodPicker.png` | Calculation method list with angles | `:feature:settings` | FR-PT-02, FR-PT-04 |
| `SoundPicker.png` | Adhan voices with preview, short/quiet options | `:feature:reminder` | FR-ADH-06…08 |
| `MonthlyTable.png` | December 2026 timetable for Dhaka, today and Fridays highlighted | `:feature:home` | FR-HOME-06 |
| `Diagnostics.png` | Test adhan countdown, permission status, scheduled alarms | `:feature:settings` | FR-REL-04…05 |

## Navigation map

```
First launch:
OnboardLanguage → OnboardLocation ─┬→ OnboardMethod → PermNotifications → PermExactAlarm → Reliability → Main
                                   └→ CitySearch ──┘                                           (Diagnostics from Reliability)

Bottom bar:  Main (Times) · Qibla · Calendar · Settings

From Main:      long-press a prayer → Reminder → SoundPicker
                "Monthly table" → MonthlyTable
From Settings:  Location → CitySearch · Calculation method → MethodPicker
                Adhan & reminders → Reminder · Make adhan reliable → Reliability → Diagnostics
Any time:       alarm fires → Adhan (full screen)
```
