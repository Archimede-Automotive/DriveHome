"""Check the exact reviewed upstream source snapshot without network or credentials."""
import hashlib
import json
from pathlib import Path
root = Path(__file__).resolve().parents[1]
pin = json.loads((root / "docs/driveroad-source-pin.json").read_text())
assert pin["repository"] == "archimede-projects/DriveRoad"
assert pin["commit"] == "3149bba0b1529533782eaabbcba03f54c74a9485"
expected = {entry["path"] for entry in pin["files"]}
actual = {p.relative_to(root).as_posix() for p in (root / "app/src/main/java/com/archimede/driveroad").rglob("*.kt")}
assert actual == expected, "DriveRoad source set differs from pinned manifest"
for entry in pin["files"]:
    data = (root / entry["path"]).read_bytes()
    blob = hashlib.sha1(f"blob {len(data)}\0".encode() + data).hexdigest()
    assert blob == entry["git_blob_sha1"], f"DriveRoad source mismatch: {entry['path']}"
print(f"Verified {len(expected)} pinned DriveRoad sources: {pin['commit']}")
