#!/usr/bin/env python3
# Independent cross-check for QiblaMathTest: great-circle initial bearing and haversine
# distance to the Kaaba (21.4225 N, 39.8262 E), computed with Python's math library.
# Usage: python3 qibla.py

import math

KAABA = (21.4225, 39.8262)
R = 6371.0088

PLACES = {
    "Dhaka": (23.8103, 90.4125),
    "London": (51.5074, -0.1278),
    "New York": (40.7128, -74.0060),
    "Auckland": (-36.8485, 174.7633),
    "Honolulu": (21.3069, -157.8583),
    "Cape Town": (-33.9249, 18.4241),
    "Jakarta": (-6.2088, 106.8456),
}


def bearing(lat1, lon1, lat2, lon2):
    p1, p2, dl = math.radians(lat1), math.radians(lat2), math.radians(lon2 - lon1)
    y = math.sin(dl) * math.cos(p2)
    x = math.cos(p1) * math.sin(p2) - math.sin(p1) * math.cos(p2) * math.cos(dl)
    return (math.degrees(math.atan2(y, x)) + 360) % 360


def distance(lat1, lon1, lat2, lon2):
    dp, dl = math.radians(lat2 - lat1), math.radians(lon2 - lon1)
    a = math.sin(dp / 2) ** 2 + math.cos(math.radians(lat1)) * math.cos(math.radians(lat2)) * math.sin(dl / 2) ** 2
    return 2 * R * math.asin(math.sqrt(a))


for name, (lat, lon) in PLACES.items():
    print(f'"{name}, {lat}, {lon}, {bearing(lat, lon, *KAABA):.2f}, {distance(lat, lon, *KAABA):.0f}",')
