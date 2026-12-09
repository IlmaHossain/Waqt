# Adhan sounds

## Bundled recordings

| Resource | Source | Licence |
| --- | --- | --- |
| `adhan_regular.ogg` | [Beautiful adhan](https://commons.wikimedia.org/wiki/File:Beautiful_adhan.ogg) by Adam-synagda, unmodified | CC0 |
| `adhan_fajr.ogg` | [Eid al-Fitr Fajr azan at Malmö Mosque](https://commons.wikimedia.org/wiki/File:Eid_al-Fitr_Fajr_azan_at_Malm%C3%B6_Mosque_-_19_August_2012.webm) by Islamic Center Malmö; audio only, trimmed to 0:04–3:59, faded, mono Opus | CC BY 3.0: the credit in the sound picker must stay |
| `takbir.ogg` | The opening takbirs of `adhan_regular.ogg` (same Adam-synagda CC0 recording): 2.3 s–30.9 s (ends where the takbirs end, before the next phrase), 0.05 s fade-in, 0.6 s fade-out, Opus 48 kbps (28.6 s) | CC0 |

Rebuild command: `ffmpeg -ss 2.3 -to 30.9 -i adhan_regular.ogg -af "afade=t=in:d=0.05,afade=t=out:st=28.0:d=0.6" -c:a libopus -b:a 48k takbir.ogg`.
An earlier cut from Commons `Allahuakbar.opus` was dropped: a noisy 2.6 s phone-quality clip.

Only voices with a recording are offered in the picker
(`AdhanSound.recordedAdhans`).

TODO(SRS-question): FR-ADH-06 asks for five voices; one is bundled so far.

## Files needed (FR-ADH-06, FR-ADH-07)

One regular and one Fajr version ("aṣ-ṣalātu khayrun min an-nawm") per voice. Keep each
under ~1.5 MB (OGG/Opus or AAC) to meet NFR-10 (≤ 25 MB with one voice, ≤ 40 MB with all).

| Sound | Regular resource | Fajr resource |
| --- | --- | --- |
| Makkah (default) | `adhan_makkah` | `adhan_makkah_fajr` |
| Madinah | `adhan_madinah` | `adhan_madinah_fajr` |
| Mishary Alafasy | `adhan_alafasy` | `adhan_alafasy_fajr` |
| Abdul Basit | `adhan_abdul_basit` | `adhan_abdul_basit_fajr` |
| Bangladeshi muezzin | `adhan_bangladesh` | `adhan_bangladesh_fajr` |
| Short takbir | `takbir` (bundled, final) | — |
| Soft chime | `soft_chime` (synthesized, final) | — |

When a file is added, point its entry in `SoundRegistry.kt` at it and delete the placeholder.
