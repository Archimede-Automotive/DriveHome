"""Fetch pinned SIL OFL glyph assets at build time, never in the app."""
from pathlib import Path
from urllib.request import urlopen
import hashlib

REV="028c18f713baecad011301ff7a69acc39bcc2ae7"
ROOT=f"https://raw.githubusercontent.com/protomaps/basemaps-assets/{REV}/fonts/"
OUT=Path("app/src/main/assets/offline-glyphs")
ASSETS={
 "Noto Sans Regular/0-255.pbf":"7f65901599b368dc8c1d70d5fed9642148db9836",
 "Noto Sans Regular/256-511.pbf":"f0302889321b2fb9f83e13b5df1a9a6b0b10e6f3",
 "Noto Sans Regular/512-767.pbf":"5cde89d339b3cf0be2039f376fe20cadc75e533e",
 "Noto Sans Regular/768-1023.pbf":"a1d0bd9140db88a231ba88991e3d3e2191387448",
 "Noto Sans Regular/8192-8447.pbf":"9d7bcf0e89f0d1605c5b5cc75960f6deac70d18e",
 "OFL.txt":"0c037d104dabb21d9da0cc1af681dcb3e775f7dc",
}
for path, expected in ASSETS.items():
 with urlopen(ROOT+path.replace(" ","%20"),timeout=45) as response:
  data=response.read(1024*1024+1)
 assert len(data)<=1024*1024, "Oversized font asset"
 assert hashlib.sha1(f"blob {len(data)}\0".encode()+data).hexdigest()==expected, "Glyph integrity mismatch"
 dest=OUT/path
 dest.parent.mkdir(parents=True,exist_ok=True)
 dest.write_bytes(data)
