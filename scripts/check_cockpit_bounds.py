"""Assert actual accessibility bounds, not a rendered mockup. No private device data."""
import re
import sys
import xml.etree.ElementTree as ET

path, density, orientation = sys.argv[1:]
scale = int(density) / 160
nodes = list(ET.parse(path).getroot().iter("node"))

def get(tag):
    found = [n for n in nodes if n.get("resource-id", "").rsplit("/", 1)[-1] == tag]
    assert len(found) == 1, (tag, len(found))
    a = tuple(map(int, re.findall(r"-?\d+", found[0].get("bounds", ""))))
    assert len(a) == 4 and a[2] > a[0] and a[3] > a[1], (tag, a)
    return a

header, trip, compass, clock = map(get, ("travel_header", "trip_zone", "compass_zone", "hybrid_zone"))
a, b = get("trip_a"), get("trip_b")
dock, nav = get("cockpit_dock"), get("navigate_action")
tile, media = get("favorite_tile"), get("media_panel")
more, gauge = get("favorite_more"), get("gt_speed_dial")
assert trip[2] <= compass[0] and compass[2] <= clock[0], (trip, compass, clock)
assert max(trip[1], compass[1], clock[1]) < min(trip[3], compass[3], clock[3]), "Zones do not share a row"
assert (header[3] - header[1]) / scale <= 128, ("oversize header", header, scale)
for name, bounds in (("Trip A", a), ("Trip B", b)):
    assert (bounds[2]-bounds[0])/scale >= 47 and (bounds[3]-bounds[1])/scale >= 47, (name,bounds,scale)
assert header[3] <= nav[1] < dock[1], "Navigation off screen"
assert tile[3] <= dock[1] and (tile[3]-tile[1])/scale >= 63, ("favorite clipped", tile,dock)
assert more[3] <= dock[1] and (more[2]-more[0])/scale >= 48, ("More clipped",more,dock)
assert gauge[3] <= nav[1], ("gauge overlaps navigation",gauge,nav)
if orientation == "0":
    # This gate is enabled by the corrected Home candidate. A fitted tag means
    # actual measured scroll range is zero, not just disabled gesture handling.
    get("home_portrait_fitted")
    assert not any(n.get("resource-id", "").rsplit("/", 1)[-1] in ("home_drive_radio", "home_drive_link") for n in nodes), "Unexpected Home shortcuts"
    assert (dock[3]-dock[1])/scale >= 64, ("dock clipped",dock)
    ratio=(gauge[3]-gauge[1])/(gauge[2]-gauge[0])
    assert 0.39 <= ratio <= 0.65, ("gauge proportions",ratio)
assert media[3] <= dock[1] and (media[3]-media[1])/scale >= 48, ("media clipped",media,dock)
print("Actual UI bounds verified:", path, "header dp:", round((header[3]-header[1])/scale,1), "favorite dp:",round((tile[3]-tile[1])/scale,1))
