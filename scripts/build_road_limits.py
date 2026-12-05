#!/usr/bin/env python3
"""Build a versioned offline DriveHome database from an OSM PBF (ODbL).
Unknown roads are included; do not infer limits from road classes.
"""
import argparse
import datetime as dt
import gzip
import math
import pathlib
import re
import shutil
import sqlite3

CELL = 5000
APP_ID = 1145588813
REGIONS = ("nord-ovest", "nord-est", "centro", "sud", "isole", "italy")
MOTOR_ROADS = set("motorway motorway_link trunk trunk_link primary primary_link secondary secondary_link tertiary tertiary_link unclassified residential living_street service track road busway escape".split())
# Unknown maxspeed variants (lanes, conditional, variable, vehicle, weather...) may change the limit.
SUPPORTED = {"maxspeed", "maxspeed:forward", "maxspeed:backward",
             "maxspeed:motorcar", "maxspeed:motorcar:forward", "maxspeed:motorcar:backward",
             "maxspeed:forward:motorcar", "maxspeed:backward:motorcar",
             "maxspeed:type", "maxspeed:source", "maxspeed:advisory"}
def numeric(value):
    m = re.fullmatch(r"([0-9]{1,3})(?:\s*(km/h|kph|mph))?", (value or "").strip().lower())
    if not m:
        return 0
    n = int(m[1])
    if m[2] == "mph":
        n = math.floor(n * 1.609344 + 0.5)
    return n if 5 <= n <= 150 else 0

def limits(t):
    if any((k.startswith("maxspeed:") and k not in SUPPORTED) or
           k.startswith("oneway:") or k in ("access:conditional", "vehicle:conditional", "motor_vehicle:conditional", "motorcar:conditional")
           for k in t):
        return 0, 0
    if t.get("highway") not in MOTOR_ROADS:
        return 0, 0
    if any(t.get(k) in ("no", "private", "destination", "customers", "permit") for k in ("access", "vehicle", "motor_vehicle", "motorcar")):
        return 0, 0
    general = t.get("maxspeed:motorcar", t.get("maxspeed"))
    def direction(d):
        keys = (f"maxspeed:motorcar:{d}", f"maxspeed:{d}:motorcar")
        if all(k in t for k in keys) and t[keys[0]] != t[keys[1]]:
            return 0
        for k in keys:
            if k in t:
                return numeric(t[k])
        if "maxspeed:motorcar" in t and f"maxspeed:{d}" in t:
            return 0 # conflicting general vehicle vs directional restriction
        return numeric(t.get(f"maxspeed:{d}", general))
    a, b = direction("forward"), direction("backward")
    oneway = t.get("oneway", "yes" if t.get("junction") in ("roundabout", "circular") or t.get("highway") == "motorway" else "no")
    if oneway in ("yes", "1", "true"):
        b = 0
    elif oneway == "-1":
        a = 0
    elif oneway not in ("no", "0", "false"):
        a = b = 0
    return a, b

def cells(ay, ax, by, bx, forward, backward):
    if (ay, ax) == (by, bx):
        return
    n = max(1, math.ceil(max(abs(by-ay), abs(bx-ax))/CELL))
    if n > 2000:
        raise ValueError("unreasonable segment length")
    y1, x1 = ay, ax
    for i in range(1, n+1):
        y2 = round(ay+(by-ay)*i/n)
        x2 = round(ax+(bx-ax)*i/n)
        if (y1,x1) != (y2,x2):
            for cy in range(min(y1,y2)//CELL,max(y1,y2)//CELL+1):
                for cx in range(min(x1,x2)//CELL,max(x1,x2)//CELL+1):
                    yield cy,cx,y1,x1,y2,x2,forward,backward
        y1,x1 = y2,x2

def main():
    import osmium
    p=argparse.ArgumentParser()
    p.add_argument("pbf",type=pathlib.Path)
    p.add_argument("region",choices=REGIONS)
    p.add_argument("output",type=pathlib.Path,help="new .sqlite.gz archive")
    args=p.parse_args()
    raw=args.output.with_suffix("")
    if raw.exists() or args.output.exists() or not str(args.output).endswith(".sqlite.gz"):
        raise ValueError("choose a new .sqlite.gz output")
    reader=osmium.io.Reader(str(args.pbf))
    try:
        stamp=reader.header().get("osmosis_replication_timestamp")
    finally:
        reader.close()
    timestamp=int(dt.datetime.fromisoformat(stamp.replace("Z","+00:00")).timestamp()*1000)
    now=int(dt.datetime.now(dt.timezone.utc).timestamp()*1000)
    if not 0 <= now-timestamp <= 90*86400000:
        raise ValueError("missing, future or stale OSM source timestamp")
    db=sqlite3.connect(raw)
    db.executescript(f"""PRAGMA application_id={APP_ID}; PRAGMA user_version=1;
    PRAGMA journal_mode=OFF; PRAGMA synchronous=OFF; PRAGMA temp_store=FILE;
    CREATE TABLE metadata(id INTEGER PRIMARY KEY, region TEXT NOT NULL, timestamp INTEGER NOT NULL, rows INTEGER NOT NULL);
    CREATE TABLE segments(cy INTEGER NOT NULL,cx INTEGER NOT NULL,ay INTEGER NOT NULL,ax INTEGER NOT NULL,by INTEGER NOT NULL,bx INTEGER NOT NULL,forward INTEGER NOT NULL,backward INTEGER NOT NULL);
    """)
    class Roads(osmium.SimpleHandler):
        def __init__(self):
            super().__init__()
            self.batch=[]
            self.count=0
            self.known=0
        def flush(self):
            if self.batch:
                db.executemany("INSERT INTO segments VALUES (?,?,?,?,?,?,?,?)",self.batch)
                self.count+=len(self.batch)
                self.known+=sum(bool(r[6] or r[7]) for r in self.batch)
                self.batch.clear()
                db.commit()
        def way(self,w):
            t=dict(w.tags)
            if t.get("highway") not in MOTOR_ROADS and not (t.get("highway") and any(t.get(k) in ("yes","designated","permissive") for k in ("motorcar","motor_vehicle"))):
                return
            a,b=limits(t)
            previous=None
            for node in w.nodes:
                if not node.location.valid():
                    raise ValueError("missing road geometry in source")
                current=round(node.lat*1e6),round(node.lon*1e6)
                if previous is not None:
                    self.batch.extend(cells(*previous,*current,a,b))
                previous=current
                if len(self.batch)>=50000:
                    self.flush()
    h=Roads()
    try:
        h.apply_file(str(args.pbf),locations=True,idx="flex_mem")
        h.flush()
        if not (0<h.known<=h.count<=100000000):
            raise ValueError("missing usable limits or oversized dataset")
        db.execute("INSERT INTO metadata VALUES (1,?,?,?)",(args.region,timestamp,h.count))
        db.execute("CREATE INDEX segments_cell ON segments(cy,cx)")
        db.commit()
        if db.execute("PRAGMA quick_check(1)").fetchone()!=("ok",):
            raise ValueError("database integrity failed")
    finally:
        db.close()
    size=raw.stat().st_size
    if size>1800000000:
        raise ValueError("archive exceeds Android import bound; select smaller region")
    with raw.open("rb") as src, gzip.open(args.output,"wb",compresslevel=5) as dst:
        shutil.copyfileobj(src,dst,1024*1024)
    print(f"region={args.region}, source={stamp}, rows={h.count}, known_rows={h.known}, sqlite_bytes={size}, gzip_bytes={args.output.stat().st_size}")
if __name__=="__main__":
    main()
