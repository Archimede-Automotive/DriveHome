"""Read-only one-pass audit of five existing pinned release assets.
Never publishes or changes an asset. Only public integrity metadata is printed.
Uses the ephemeral repository read token through gh, never includes it in output.
"""
import gzip
import hashlib
import json
import os
from pathlib import Path
import subprocess
import tempfile

REPO = "Archimede-Automotive/DriveHome"
ARCHIVES = (
    ("nord-ovest", "limits-nord-ovest-20261205-47497854360", 181739786, 626585600, "454301d911497d194b136b1c06263c478174aadcf1b1dd2c676670cc2882d14c"),
    ("nord-est", "limits-nord-est-20261206-47655869651", 163986620, 593342464, "7ab303a17b50483d1c0cc1d87991d7796bb573e21da48ba1f41a2f42070d8750"),
    ("centro", "limits-centro-20261206-47655869651", 154413924, 575471616, "bbe81237b44a226abaed5b9835d8af5a1ebd2e43eac9b063bc3dc56468241872"),
    ("sud", "limits-sud-20261206-47655869651", 158661904, 599228416, "4bc655cdd6ed2d07c875cf8c0362696e8f9d4d367f07298c036cd7e914db7c96"),
    ("isole", "limits-isole-20261206-47655869651", 97952826, 399745024, "c2b284075b91871c7231b369cb3e199fbdb5d0a5ab1c2761b08760f1b9ce226b"),
)

def digest(stream, expected_bytes):
    sha = hashlib.sha256()
    total = 0
    while True:
        chunk = stream.read(1024 * 1024)
        if not chunk:
            break
        total += len(chunk)
        if total > expected_bytes:
            raise ValueError("archive exceeds pinned size")
        sha.update(chunk)
    if total != expected_bytes:
        raise ValueError("archive length mismatch")
    return sha.hexdigest()

def main():
    if os.environ.get("GITHUB_REPOSITORY") != REPO:
        raise SystemExit("Run only in authorized source repository")
    records = []
    for region, tag, packed_size, expanded_size, packed_hash in ARCHIVES:
        name = f"DriveHome-limits-{region}.sqlite.gz"
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / name
            subprocess.run(["gh", "release", "download", tag, "--repo", REPO,
                            "--pattern", name, "--dir", tmp], check=True, timeout=120)
            if path.stat().st_size != packed_size:
                raise ValueError(f"{region}: compressed size mismatch")
            with path.open("rb") as stream:
                if digest(stream, packed_size) != packed_hash:
                    raise ValueError(f"{region}: compressed SHA-256 mismatch")
            with gzip.open(path, "rb") as stream:
                expanded_hash = digest(stream, expanded_size)
            records.append(dict(region=region, tag=tag, compressed_bytes=packed_size,
                                expanded_bytes=expanded_size, compressed_sha256=packed_hash,
                                expanded_sha256=expanded_hash))
    print("VERIFIED_ARCHIVE_METADATA=" + json.dumps(records, separators=(",", ":"), sort_keys=True))
    summary = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary:
        with open(summary, "a", encoding="utf-8") as out:
            out.write("## Verified existing archive metadata\n\n```json\n")
            out.write(json.dumps(records, indent=2, sort_keys=True))
            out.write("\n```\n")

if __name__ == "__main__":
    main()
