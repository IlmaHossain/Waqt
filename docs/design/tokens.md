# Waqt — design tokens

Exact values taken from the design screens (`screens/*.png`). Design px = Android dp / sp at 1:1 (screens are drawn at 390 × 844 dp, exported at 2×).

## Colours

| Token | Light | Dark | Used for |
| --- | --- | --- | --- |
| `background` | `#F4F5F1` | `#0E1412` | App background |
| `surface` (cards, sheets, nav bar) | `#FFFFFF` | `#18201D` | Cards, bottom sheet, bottom bar |
| `onSurface` (main text) | `#15201C` | `#E6ECE9` | Body and title text |
| `onSurfaceVariant` (secondary text) | `#5A6662` | `#A9B5B0` | Sub-lines, labels |
| `primary` (fill) | `#0F5C4A` | `#1E7A62` | Buttons, current-prayer icon, switches, today in calendar |
| `primary` (as text / icon) | `#0F5C4A` | `#6FD3B4` | Links, active nav icon, radio dot |
| `onPrimary` | `#FFFFFF` | `#FFFFFF` | Text on primary fills |
| `primaryStrongText` | `#0B3D33` | `#BDEBDD` | Current-prayer name, selected segment text |
| `primaryContainer` (tint) | `#E3F2EC` | `#16362D` | Current-prayer row, info tiles |
| `navIndicator` | `#D7EEE6` | `#1D4238` | Active pill in bottom bar |
| `selectedContainer` | `#F1F8F5` | `#16302A` | Selected radio row / card |
| `hero` | `#0D4337` | `#0A2721` | Home hero, onboarding hero, dark strips |
| `heroDeep` | `#082F27` | `#082F27` | Adhan full-screen alert |
| `accent` (gold) | `#C8A24A` | `#C8A24A` | Qibla needle, markers, event dots |
| `accentOnDark` | `#E3C26F` | `#E3C26F` | Countdown ring, Hijri date on hero, "Stop adhan" button |
| `accentPaleText` | `#F1DCA2` | `#F1DCA2` | Gold text on dark (Arabic line, chips) |
| `accentContainer` | `#F6EBCB` | `#3A311A` | "Recommended"/"For you" badges, next-prayer icon |
| `onAccentContainer` | `#7A5C12` / `#8A6A1C` | `#E3C26F` | Text/icons on gold tints |
| `warningContainer` | `#FFF8E6` | `#2B2617` | Info/warning notes |
| `onWarningContainer` | `#5C4A1A` | `#EBD9A8` | Text in notes |
| `surfaceVariant` | `#EEF2EF` | `#222B28` | Segmented-control track, icon tiles, dividers inside cards |
| `outline` | `#D3D9D6` | `#33403B` | Outlined buttons, unselected cards |
| `outlineVariant` | `#E4E8E5` | `#2A3430` | Bottom-bar top border, table rules |
| `disabled` | `#A3ADA9` | `#A3ADA9` | Off switch, unselected radio ring |
| `iconMuted` | `#8A9590` | `#7D8A85` | Chevrons, off-bell |
| `qiblaNorth` | `#C0392B` | `#FF8A7A` | "N" on compass |

Dynamic colour (Material You) is opt-in; these brand colours are the default.

## Typography

Fonts: **Inter** (Latin), **Hind Siliguri** (Bangla), **Amiri** (Arabic). In Bangla mode use Hind Siliguri for everything, digits included (Bangla numerals).

| Role | Size (sp) | Weight | Where |
| --- | --- | --- | --- |
| Clock (adhan alert) | 56 | Light 300 | Lock-screen time |
| Display | 44–52 | Bold 700 | Qibla degrees (44), "Asr" on adhan alert (52) |
| Countdown | 30 | Bold 700, tabular figures | Inside Home ring |
| Headline | 26 | Bold 700 | Screen titles (Qibla, Calendar, Settings), onboarding titles |
| Hero prayer name | 26 | Bold 700 | "Dhuhr" in hero |
| Sheet / sub-screen title | 20–22 | Bold 700 | Reminder editor, City search |
| Title | 15–17 | SemiBold 600 | Row names, card titles, buttons (16) |
| Body | 15 | Regular 400 | Paragraphs (line height 22) |
| Secondary | 13 | Regular / Medium | Sub-lines |
| Label | 12 | SemiBold 600 / Bold 700 | Section labels (UPPERCASE, letter-spacing 1), chips |
| Caption | 11 | Medium 500 | Calendar Hijri digits, table header |
| Arabic | 26–28 | Amiri | Adhan alert, welcome |

## Shape

| Element | Corner radius (dp) |
| --- | --- |
| Hero bottom corners | 32 |
| Bottom sheet top corners | 28 |
| Cards / grouped lists | 20–24 |
| Primary button | 16–18 (height 52–56) |
| Segmented control | 14 track / 10 segment |
| Icon tile | 10–12 |
| Chips, pills, bottom-bar indicator | fully rounded |

## Spacing & layout

- Screen side margin: 16 (cards) / 20–24 (text blocks).
- Gaps: 8 / 12 / 16; list rows 52–68 high; touch targets ≥ 48 dp in code (designs show ≥ 44).
- Bottom navigation: 80 high, 4 items (Times, Qibla, Calendar, Settings), active item has a 56 × 30 pill.
- Home hero: 372 high, contains a 150 dp countdown ring (stroke 10, gold progress on 12% white track).
- Decorative girih pattern: thin white strokes at 6–7% opacity on hero surfaces only.

## Icons

Outline icons, 2 dp stroke, rounded caps and joins, 18–20 dp in rows, 22 dp for back arrows. Material Symbols (Rounded, weight 400) are a close match.
