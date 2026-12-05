#!/usr/bin/env python3
"""Download the Geofabrik extract and its exact snapshot checksum over HTTPS.
A same-host legacy HTTP Location is upgraded before a request is made.
Reject all other origins, paths, credentials, query strings and fragments.
"""
import argparse
import hashlib
import pathlib
import re
import sys
import urllib.parse
import urllib.request

HOST = "download.geofabrik.de"
REGIONS = {"nord-ovest", "nord-est", "centro", "sud", "isole", "italy"}
MAX_BYTES = 4_000_000_000

def checked_url(url, region, checksum=False):
    if region not in REGIONS:
        raise ValueError("unsupported region")
    p = urllib.parse.urlsplit(url)
    directory = "/europe/" if region == "italy" else "/europe/italy/"
    name = re.escape(region) + r"-(?:latest|[0-9]{6})\.osm\.pbf"
    if checksum:
        name += r"\.md5"
    if (p.scheme not in ("http", "https") or p.netloc != HOST or
            p.query or p.fragment or not re.fullmatch(re.escape(directory) + "(?:" + re.escape(region) + "/)?" + name, p.path)):
        raise ValueError("unexpected Geofabrik redirect host/path: " + repr((p.hostname, p.path[:200])))
    return urllib.parse.urlunsplit(("https", HOST, p.path, "", ""))

class SecureRedirect(urllib.request.HTTPRedirectHandler):
    def __init__(self, region, checksum=False):
        self.region = region
        self.checksum = checksum
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        safe = checked_url(newurl, self.region, self.checksum)
        return super().redirect_request(req, fp, code, msg, headers, safe)

def opener(region, checksum=False):
    return urllib.request.build_opener(SecureRedirect(region, checksum))

def request(url):
    return urllib.request.Request(url, headers={"User-Agent": "DriveHome-offline-limits/1.0"})

def download(region, target):
    directory = "/europe/" if region == "italy" else "/europe/italy/"
    url = checked_url("https://" + HOST + directory + region + "/" + region + "-latest.osm.pbf", region)
    if target.exists():
        raise ValueError("target already exists")
    temp = target.with_name(target.name + ".part")
    if temp.exists():
        raise ValueError("temporary target already exists")
    digest = hashlib.md5(usedforsecurity=False)
    try:
        with opener(region).open(request(url), timeout=120) as response:
            final = checked_url(response.geturl(), region)
            print("Downloading snapshot: " + final, file=sys.stderr)
            # Use the same dated snapshot for the checksum, not a mutable latest alias.
            check_url = checked_url(final + ".md5", region, True)
            with opener(region, True).open(request(check_url), timeout=60) as check:
                raw = check.read(1025).decode("ascii").strip()
                checked_url(check.geturl(), region, True)
            expected = raw.split()[0] if raw else ""
            if len(raw) > 1024 or not re.fullmatch(r"[a-fA-F0-9]{32}", expected):
                raise ValueError("invalid upstream checksum")
            total = 0
            next_log = 128 * 1024 * 1024
            with temp.open("xb") as out:
                while True:
                    data = response.read(1024 * 1024)
                    if not data:
                        break
                    total += len(data)
                    if total > MAX_BYTES:
                        raise ValueError("extract exceeds size bound")
                    digest.update(data)
                    out.write(data)
                    if total >= next_log:
                        print("Downloaded %d MiB" % (total // (1024*1024)), file=sys.stderr)
                        next_log += 128 * 1024 * 1024
            if total == 0 or digest.hexdigest() != expected.lower():
                raise ValueError("upstream checksum mismatch")
        temp.replace(target)
        print("Checksum OK, %d bytes" % total, file=sys.stderr)
        return final
    finally:
        if temp.exists():
            temp.unlink()

if __name__ == "__main__":
    p = argparse.ArgumentParser()
    p.add_argument("region", choices=sorted(REGIONS))
    p.add_argument("output", type=pathlib.Path)
    args = p.parse_args()
    print(download(args.region, args.output))
