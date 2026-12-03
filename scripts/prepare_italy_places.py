"""Fetch data only from the official GeoNames country dump over HTTPS.
The upstream daily snapshot is mutable. Record the exact SHA256 for this build.
No executable content or ZIP paths are extracted."""
import hashlib
import io
import pathlib
import urllib.request
import zipfile
import math
import datetime

URL = "https://download.geonames.org/export/dump/IT.zip"
MAX_ZIP = 16 * 1024 * 1024
MAX_RAW = 128 * 1024 * 1024
class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        raise ValueError("Unexpected redirect")
with urllib.request.build_opener(NoRedirect()).open(URL, timeout=60) as response:
    if response.status != 200:
        raise ValueError("Unexpected HTTP status")
    data = response.read(MAX_ZIP + 1)
if not 0 < len(data) <= MAX_ZIP:
    raise ValueError("Unexpected country ZIP size")
with zipfile.ZipFile(io.BytesIO(data)) as archive:
    entries = archive.infolist()
    if len(entries) > 8:
        raise ValueError("Unexpected ZIP entries")
    entry = archive.getinfo("IT.txt")
    if not 0 < entry.file_size <= MAX_RAW:
        raise ValueError("Unexpected uncompressed size")
    count = 0
    with archive.open(entry) as raw:
        for line in raw:
            if len(line) > 65536:
                raise ValueError("Oversized row")
            f = line.decode("utf-8").rstrip("\r\n").split("\t")
            if len(f) >= 19 and f[6] == "P" and f[8] == "IT" and f[1].strip():
                lat, lon = float(f[4]), float(f[5])
                if math.isfinite(lat) and math.isfinite(lon) and 35 <= lat <= 48 and 6 <= lon <= 19:
                    count += 1
    if not 1000 <= count <= 500000:
        raise ValueError("Unexpected Italian place count")
out = pathlib.Path("app/src/main/assets/geonames")
out.mkdir(parents=True, exist_ok=True)
(out / "IT.zip").write_bytes(data)
notice = f"GeoNames — https://www.geonames.org/ — CC BY 4.0 https://creativecommons.org/licenses/by/4.0/\nSource: {URL}\nDownloaded UTC: {datetime.datetime.now(datetime.timezone.utc).isoformat()}\nSHA-256: {hashlib.sha256(data).hexdigest()}\nItalian populated places checked: {count}\nDriveHome filters populated places locally. No street addresses.\n"
(out / "SOURCE.txt").write_text(notice, encoding="utf-8")
print(notice)
