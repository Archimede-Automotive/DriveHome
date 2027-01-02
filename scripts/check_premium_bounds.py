"""Premium2 objective assertions. Actual measured UI tree and scroll, never a static preview."""
import pathlib,re,sys,xml.etree.ElementTree as ET
path,density,orientation,range_file,profile=sys.argv[1:]
scale=int(density)/160
nodes=list(ET.parse(path).getroot().iter("node"))
tags=[n.get("resource-id","").rsplit("/",1)[-1] for n in nodes]
print("Actual tagged bounds:",profile,[(tag,n.get("bounds")) for tag,n in zip(tags,nodes) if tag],flush=True)
def get(tag):
    found=[n for n in nodes if n.get("resource-id","").rsplit("/",1)[-1]==tag]
    assert len(found)==1,(tag,len(found))
    b=tuple(map(int,re.findall(r"-?\d+",found[0].get("bounds",""))))
    assert len(b)==4 and b[2]>b[0] and b[3]>b[1],(tag,b)
    return b
def contains(o,i):return o[0]<=i[0] and o[1]<=i[1] and o[2]>=i[2] and o[3]>=i[3]
def touch(b,min_dp=47):assert (b[2]-b[0])/scale>=min_dp and (b[3]-b[1])/scale>=min_dp,b
assert not any(t.startswith("favorite_slot_") or t in ("favorite_more","home_drive_radio","home_drive_link") for t in tags),"Favorites row or obsolete shortcuts on Home"
if orientation=="0":
    samples=re.findall(r"portraitScrollMaxPx=(\d+)",pathlib.Path(range_file).read_text())
    assert samples and int(samples[-1])==0,("missing actual scroll or overflow",profile,samples)
if profile.startswith("nwd-"):
    assert scale==1 and orientation=="0"
    header,nav,preview,places,stage,speed,odo,telemetry,trip,a,b,media,dock=map(get,("v6_header","v6_navigation_card","v6_nav_preview","v6_places","v6_speed_stage","v6_gps_speed","cockpit_odo","v6_telemetry","trip_zone","trip_a","trip_b","media_panel","cockpit_dock"))
    assert header[0]>=28 and 48<=header[3]-header[1]<=128,("safe header",header)
    assert header[3]<=nav[1] and contains(nav,preview) and contains(nav,places) and places[2]<=preview[0],("map and actions",nav,places,preview)
    assert preview[3]-preview[1]>=100 and preview[2]-preview[0]>=100
    home,work,go=map(get,("v6_home_action","v6_work_action","v6_go_action"))
    for x in (home,work,go):
        assert contains(places,x);touch(x)
    assert home[3]<=work[1] and work[3]<=go[1],(home,work,go)
    assert nav[3]<=stage[1] and contains(stage,speed) and contains(stage,odo) and speed[3]<=odo[1],("speed and ODO",stage,speed,odo)
    assert stage[3]<=telemetry[1] and contains(telemetry,trip) and telemetry[3]<=media[1] and media[3]<=dock[1],("telemetry/media/dock",stage,telemetry,trip,media,dock)
    assert media[3]-media[1]>=96 and media[2]-media[0]>=nav[2]-nav[0]-8
    for status in ("v6_gps_status","v6_bt_status","v6_obd_status"):assert contains(header,get(status)),status
    assert dock[3]-dock[1]>=64
    height={"nwd-portrait":1024,"nwd-compact":904,"nwd-freeform":816}[profile]
    assert dock[3]<=height and dock[0]>=28 and dock[2]<=768
    assert "navigate_action" not in tags
else:
    header,trip,compass,clock=map(get,("travel_header","trip_zone","compass_zone","hybrid_zone"))
    a,b,dock,nav,media,odo,gauge=map(get,("trip_a","trip_b","cockpit_dock","navigate_action","media_panel","cockpit_odo","gt_speed_dial"))
    assert trip[2]<=compass[0] and compass[2]<=clock[0],(trip,compass,clock)
    assert max(trip[1],compass[1],clock[1])<min(trip[3],compass[3],clock[3])
    assert (header[3]-header[1])/scale<=128
    assert header[3]<=nav[1]<dock[1]
    assert gauge[3]<=odo[1] and odo[3]<=nav[1]
    if orientation=="0":
        ratio=(gauge[3]-gauge[1])/(gauge[2]-gauge[0])
        # Larger dial is intentional after removing Home favorites; preserve lower bound and measured zero scroll.
        assert .39<=ratio<=.74,("gauge ratio",ratio)
        assert (dock[3]-dock[1])/scale>=64
    assert media[3]<=dock[1] and (media[3]-media[1])/scale>=48
for x in (a,b):
    assert contains(trip,x);touch(x)
if profile.startswith("nwd-"):
    assert a[2]<=b[0],("Premium Trip A/B must be horizontally separated",profile,a,b)
else:
    assert a[3]<=b[1],("Legacy Trip A/B must be vertically separated",profile,a,b)
print("Premium2 actual bounds",profile,"OK",flush=True)
