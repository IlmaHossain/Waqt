# Local time (Asia/Dhaka) when the sun's geometric centre reaches an altitude in the afternoon
# or evening at Dhaka, with the NOAA/Meeus position from solar.py. Expected values for
# GetPrayerVirtuesUseCaseTest (sun "yellowing" at +4°, stars at −6.5°). Run: python3 altitude.py
import math, datetime as dt
from solar import sun, transit, LAT, LON, loc

def after_noon(d, altitude):
    t = transit(d) + dt.timedelta(hours=4)
    for _ in range(8):
        decl, eot = sun(t)
        cosH = (math.sin(math.radians(altitude)) - math.sin(math.radians(LAT)) * math.sin(math.radians(decl))) / (
            math.cos(math.radians(LAT)) * math.cos(math.radians(decl)))
        H = math.degrees(math.acos(cosH)) / 15
        trn = 720 - 4 * LON - eot
        t = dt.datetime(d.year, d.month, d.day, tzinfo=dt.timezone.utc) + dt.timedelta(minutes=trn + H * 60)
    return t

if __name__ == "__main__":
    for s in ["2026-12-03", "2026-06-21"]:
        d = dt.date.fromisoformat(s)
        print(s, "alt +4.0", loc(after_noon(d, 4.0)), " alt -6.5", loc(after_noon(d, -6.5)))
