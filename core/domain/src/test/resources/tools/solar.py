# Iterative NOAA/Meeus solar position: find exact transit and Asr (shadow factor) in local time.
import math, datetime as dt
LAT, LON, TZ = 23.8103, 90.4125, 6
def jd(t):  # t: UTC datetime
    return t.timestamp()/86400 + 2440587.5
def sun(t):
    T = (jd(t) - 2451545.0)/36525
    L0 = (280.46646 + T*(36000.76983 + 0.0003032*T)) % 360
    M = 357.52911 + T*(35999.05029 - 0.0001537*T)
    e = 0.016708634 - T*(0.000042037 + 0.0000001267*T)
    Mr = math.radians(M)
    C = math.sin(Mr)*(1.914602 - T*(0.004817 + 0.000014*T)) + math.sin(2*Mr)*(0.019993 - 0.000101*T) + math.sin(3*Mr)*0.000289
    lam = L0 + C - 0.00569 - 0.00478*math.sin(math.radians(125.04 - 1934.136*T))
    eps0 = 23 + (26 + (21.448 - T*(46.815 + T*(0.00059 - T*0.001813)))/60)/60
    eps = eps0 + 0.00256*math.cos(math.radians(125.04 - 1934.136*T))
    decl = math.degrees(math.asin(math.sin(math.radians(eps))*math.sin(math.radians(lam))))
    y = math.tan(math.radians(eps/2))**2
    L0r = math.radians(L0)
    eot = 4*math.degrees(y*math.sin(2*L0r) - 2*e*math.sin(Mr) + 4*e*y*math.sin(Mr)*math.cos(2*L0r) - 0.5*y*y*math.sin(4*L0r) - 1.25*e*e*math.sin(2*Mr))
    return decl, eot
def transit(d):
    t = dt.datetime(d.year, d.month, d.day, 6, tzinfo=dt.timezone.utc)
    for _ in range(5):
        _, eot = sun(t)
        mins = 720 - 4*LON - eot
        t = dt.datetime(d.year, d.month, d.day, tzinfo=dt.timezone.utc) + dt.timedelta(minutes=mins)
    return t
def asr(d, factor):
    tr = transit(d); t = tr + dt.timedelta(hours=3)
    for _ in range(6):
        decl, _ = sun(t)
        alt = math.degrees(math.atan(1/(factor + math.tan(math.radians(abs(LAT - decl))))))
        cosH = (math.sin(math.radians(alt)) - math.sin(math.radians(LAT))*math.sin(math.radians(decl)))/(math.cos(math.radians(LAT))*math.cos(math.radians(decl)))
        H = math.degrees(math.acos(cosH))/15
        _, eot = sun(t); trn = 720 - 4*LON - eot
        t = dt.datetime(d.year, d.month, d.day, tzinfo=dt.timezone.utc) + dt.timedelta(minutes=trn + H*60)
    return t
loc = lambda t: (t + dt.timedelta(hours=TZ)).strftime("%H:%M:%S")
if __name__ == "__main__":
    for s in ["2026-09-20","2026-09-21","2026-09-22"]:
        d = dt.date.fromisoformat(s); print(s, "transit", loc(transit(d)))
    for s in ["2026-09-01","2026-09-02","2026-09-05","2026-09-10","2026-09-28","2026-10-05","2026-10-17","2026-12-03"]:
        d = dt.date.fromisoformat(s); print(s, "asr shafi", loc(asr(d,1)), " hanafi", loc(asr(d,2)))
