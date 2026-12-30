"""Check package contents and measure APK size, without opening device data."""
import argparse
import pathlib
import zipfile

p = argparse.ArgumentParser()
p.add_argument("apk", type=pathlib.Path)
p.add_argument("--baseline", type=int)
a = p.parse_args()
with zipfile.ZipFile(a.apk) as z:
    names = z.namelist()
    assert not any(n.startswith(("assets/brouter/", "assets/geonames/", "assets/glyphs/", "assets/weather/")) for n in names), "Legacy routing assets"
    assert not any(n.startswith("lib/") and "maplibre" in n.lower() for n in names), "MapLibre native library remains"
    forbidden = (b"api.open-meteo.com", b"Lcom/archimede/drivehome/CockpitWeatherKt;", b"Lorg/maplibre/android/", b"Lcom/google/android/gms/maps/", b"Lcom/google/android/gms/location/", b"Lcom/archimede/drivehome/OfflineMapStore;", b"Lbtools/router/", b"Lcom/archimede/drivehome/OfflineRoutingStore;", b"Lcom/archimede/drivehome/CountrySearchStore;", b"Lcom/archimede/drivehome/CountryImportService;", b"Lcom/archimede/drivehome/ItalianSearchIndex;", b"Lcom/archimede/drivehome/SavedDestinationStore;")
    for n in names:
        if n.startswith("classes") and n.endswith(".dex"):
            data = z.read(n)
            assert not any(marker in data for marker in forbidden), f"Routing class remains in {n}"
    assert z.testzip() is None, "APK CRC failure"
size = a.apk.stat().st_size
print(f"APK: {size:,} bytes")
if a.baseline:
    print(f"Baseline signed APK: {a.baseline:,} bytes")
    delta = a.baseline - size
    print(f"Reduction: {delta:,} bytes ({delta/a.baseline*100:.2f}%)")
