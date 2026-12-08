import json, sys, urllib.request, time
school = int(sys.argv[1]); out = sys.argv[2]
rows = ["date,fajr,sunrise,dhuhr,asr,maghrib,isha"]
for m in range(1, 13):
    url = f"https://api.aladhan.com/v1/calendar/2026/{m}?latitude=23.8103&longitude=90.4125&method=1&school={school}&timezonestring=Asia/Dhaka&latitudeAdjustmentMethod=1"
    d = json.load(urllib.request.urlopen(url, timeout=30))
    for day in d["data"]:
        t = day["timings"]; g = day["date"]["gregorian"]["date"]  # DD-MM-YYYY
        dd, mm, yy = g.split("-")
        clean = lambda k: t[k].split(" ")[0]
        rows.append(",".join([f"{yy}-{mm}-{dd}"] + [clean(k) for k in ["Fajr","Sunrise","Dhuhr","Asr","Maghrib","Isha"]]))
    time.sleep(0.3)
open(out, "w").write("\n".join(rows) + "\n")
print(len(rows) - 1, "days")
