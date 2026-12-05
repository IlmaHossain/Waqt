# Reference timetables

`dhaka_karachi_hanafi_2026.csv` and `dhaka_karachi_shafi_2026.csv` hold every day of 2026 for
Dhaka (23.8103 N, 90.4125 E, Asia/Dhaka), Karachi method (Fajr 18°, Isha 18°), local time HH:mm.

Source: Aladhan API (`api.aladhan.com/v1/calendar`, method=1, school=1 / 0), fetched 5 Dec 2026
with `tools/fetch_ref.py`. Aladhan is an independent implementation from adhan2, so the test is
not circular. The CSV files are kept exactly as fetched.

How `DhakaPrayerTimesTest` reads them:

- **Dhuhr** is compared against reference + 1 minute. The Karachi preset starts Dhuhr 1 minute
  after solar noon as a safety margin; Aladhan uses plain solar noon.
- **Shafi'i Asr, 7 days in Sep–Oct** are overridden in the test (`SHAFI_ASR_REFERENCE_CORRECTIONS`).
  On those days Aladhan is more than 1 minute later than the exact astronomical time, while
  adhan2 is within 1 minute. Exact times come from `tools/solar.py` (NOAA solar position,
  iterated on the Asr instant): `python3 tools/solar.py`.

TODO(SRS-question): SRS open issue #3 — the official reference for NFR-01 should be the
Islamic Foundation Bangladesh timetable. Replace or add to these files once it is chosen.
