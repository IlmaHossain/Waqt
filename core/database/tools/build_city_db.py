#!/usr/bin/env python3
# Builds core/database/src/main/assets/cities.db, the prepackaged offline city index
# (FR-LOC-02, SRS §6), from GeoNames dumps (CC BY 4.0, https://www.geonames.org):
#   cities15000.txt, admin1CodesASCII.txt, alternateNamesV2.txt
# Tables and the identity hash are read from Room's exported schema JSON, so Room accepts
# the file as-is. Re-run after changing CityEntity (and bump CityDatabase's version).
#
# Usage: python3 build_city_db.py <geonames-dir> [schema.json] [out.db]

import csv
import json
import os
import sqlite3
import sys
import unicodedata

HERE = os.path.dirname(os.path.abspath(__file__))
MODULE = os.path.dirname(HERE)
DEFAULT_SCHEMA = os.path.join(MODULE, "schemas", "com.aimers.waqt.core.database.city.CityDatabase", "1.json")
DEFAULT_OUT = os.path.join(MODULE, "src", "main", "assets", "cities.db")

csv.field_size_limit(sys.maxsize)


def nfc(text):
    return unicodedata.normalize("NFC", text) if text else text


def read_tsv(path):
    with open(path, encoding="utf-8") as f:
        for row in csv.reader(f, delimiter="\t", quoting=csv.QUOTE_NONE):
            if row and not row[0].startswith("#"):
                yield row


def bangla_names(alt_path, wanted_ids):
    """geonameid -> best Bangla name: preferred, then short, skipping colloquial/historic."""
    best = {}
    for row in read_tsv(alt_path):
        if len(row) < 8 or row[2] != "bn":
            continue
        gid = int(row[1])
        if gid not in wanted_ids or row[6] == "1" or row[7] == "1":
            continue
        rank = (0 if row[4] == "1" else 1, 0 if row[5] == "1" else 1, len(row[3]))
        if gid not in best or rank < best[gid][0]:
            best[gid] = (rank, nfc(row[3]))
    return {gid: name for gid, (_, name) in best.items()}


def main():
    src = sys.argv[1]
    schema_path = sys.argv[2] if len(sys.argv) > 2 else DEFAULT_SCHEMA
    out = sys.argv[3] if len(sys.argv) > 3 else DEFAULT_OUT

    cities = []
    for r in read_tsv(os.path.join(src, "cities15000.txt")):
        cities.append({
            "id": int(r[0]), "name": nfc(r[1]), "ascii": r[2], "lat": float(r[4]), "lon": float(r[5]),
            "cc": r[8], "admin1": f"{r[8]}.{r[10]}", "pop": int(r[14] or 0), "tz": r[17],
        })
    admin1 = {r[0]: (r[1], int(r[3])) for r in read_tsv(os.path.join(src, "admin1CodesASCII.txt"))}

    wanted = {c["id"] for c in cities} | {gid for _, gid in admin1.values()}
    bn = bangla_names(os.path.join(src, "alternateNamesV2.txt"), wanted)

    db = json.load(open(schema_path, encoding="utf-8"))["database"]
    if os.path.exists(out):
        os.remove(out)
    con = sqlite3.connect(out)
    for entity in db["entities"]:
        table = entity["tableName"]
        con.execute(entity["createSql"].replace("${TABLE_NAME}", table))
        for index in entity.get("indices", []):
            con.execute(index["createSql"].replace("${TABLE_NAME}", table))
        for trigger in entity.get("contentSyncTriggers", []):
            con.execute(trigger)
    for query in db["setupQueries"]:
        con.execute(query)

    rows = []
    for c in cities:
        region_name, region_id = admin1.get(c["admin1"], (None, None))
        rows.append((
            c["id"], c["name"], c["ascii"], bn.get(c["id"]), region_name, bn.get(region_id) if region_id else None,
            c["cc"], c["lat"], c["lon"], c["tz"], c["pop"],
        ))
    con.executemany(
        "INSERT INTO city (id, name, ascii_name, name_bn, region, region_bn, country_code, latitude, longitude, "
        "timezone, population) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
        rows,
    )
    con.execute("INSERT INTO city_fts(city_fts) VALUES('optimize')")
    con.execute(f"PRAGMA user_version = {db['version']}")
    con.commit()
    con.execute("VACUUM")
    con.close()
    with_bn = sum(1 for r in rows if r[3])
    print(f"{len(rows)} cities ({with_bn} with Bangla names) -> {out} ({os.path.getsize(out) / 1e6:.1f} MB)")


if __name__ == "__main__":
    main()
