package com.archimede.drivehome

import org.json.JSONArray
import org.json.JSONObject

/** All resources are device-local. Separate schema mapping, no downloaded style execution. */
internal fun offlineStyle(path:String?,info:MapInfo?,dark:Boolean):String {
 val sources=JSONObject()
 val layers=JSONArray()
 fun obj(vararg pairs:Pair<String,Any>):JSONObject=JSONObject().apply{pairs.forEach{(k,v)->put(k,v)}}
 fun arr(vararg values:Any)=JSONArray().apply{values.forEach{put(it)}}
 fun shade(day:String,night:String)=if(dark)night else day
 fun layer(id:String,type:String,paint:JSONObject,sourceLayer:String?=null,source:String?=null,minZoom:Double?=null,layout:JSONObject?=null,filter:JSONArray?=null) {
  val o=obj("id" to id,"type" to type,"paint" to paint)
  if(source!=null)o.put("source",source)
  if(sourceLayer!=null)o.put("source-layer",sourceLayer)
  if(minZoom!=null)o.put("minzoom",minZoom)
  if(layout!=null)o.put("layout",layout)
  if(filter!=null)o.put("filter",filter)
  layers.put(o)
 }
 val bg=shade("#F0EDE7","#232D3A")
 layer("base","background",obj("background-color" to bg))
 if(path!=null&&info!=null){
  val vector=info.format=="pbf"
  val uri=if(info.archive=="pmtiles")"pmtiles://file://"+path else "mbtiles://"+path
  val attribution=info.attribution.ifBlank{if(vector)"© OpenStreetMap contributors" else "Imported map"}
  sources.put("local",obj("type" to if(vector)"vector" else "raster","url" to uri,"minzoom" to info.minZoom,"maxzoom" to info.maxZoom,"attribution" to attribution).apply{if(!vector)put("tileSize",256)})
  if(!vector)layer("raster","raster",obj("raster-opacity" to 1.0),source="local")
  else {
   val proto=info.schema=="protomaps"
   val shortbread=info.schema=="shortbread"
   fun exists(name:String)=name in info.layers
   fun fill(id:String,name:String,color:String,min:Double=0.0){
    if(exists(name))layer(id,"fill",obj("fill-color" to color),name,"local",min)
   }
   fill("earth","earth",bg)
   fill("landcover","landcover",shade("#DCE7D1","#293F38"))
   fill("landuse","landuse",shade("#E4E4D9","#303C44"))
   fill("natural","natural",shade("#CEDFC5","#29443D"))
   fill("water","water",shade("#A9D0E7","#1A344C"))
   if(shortbread){
    fill("ocean","ocean",shade("#A9D0E7","#1A344C"))
    fill("shortbread-land","land",shade("#DCE7D1","#293F38"))
    fill("shortbread-water","water_polygons",shade("#A9D0E7","#1A344C"))
    fill("shortbread-sites","sites",shade("#E4E4D9","#303C44"),12.0)
   }
   val building=if(proto||shortbread)"buildings" else "building"
   fill("building-footprints",building,shade("#D5CFC5","#465565"),14.0)
   if(exists(building)&&!shortbread){
    val height=if(proto)"height" else "render_height"
    val base=if(proto)"min_height" else "render_min_height"
    layer("buildings-3d","fill-extrusion",obj(
      "fill-extrusion-color" to shade("#D2CCC2","#4D5C70"),
      "fill-extrusion-height" to arr("max",0,arr("coalesce",arr("get",height),0)),
      "fill-extrusion-base" to arr("max",0,arr("min",arr("coalesce",arr("get",height),0),arr("coalesce",arr("get",base),0))),
      "fill-extrusion-opacity" to 0.83),building,"local",15.0,filter=arr("all",arr("has",height),arr("==",arr("geometry-type"),"Polygon")))
   }
   val roads=when{shortbread->"streets";proto->"roads";else->"transportation"}
   val kind=if(proto||shortbread)"kind" else "class"
   val major=if(proto)arr("highway","major_road") else arr("motorway","trunk","primary","secondary")
   val minor=if(proto)arr("minor_road","medium_road","other") else arr("tertiary","minor","service","residential","unclassified","living_street","motorway_link","trunk_link","primary_link","secondary_link","tertiary_link","track","pedestrian")
   fun match(kinds:JSONArray)=arr("in",arr("get",kind),arr("literal",kinds))
   fun width(low:Double,mid:Double,high:Double)=arr("interpolate",arr("linear"),arr("zoom"),6,low,12,mid,18,high)
   fun road(id:String,classes:JSONArray,color:String,edge:String,min:Double,w:JSONArray,outline:JSONArray){
    if(!exists(roads))return
    val layout=obj("line-join" to "round","line-cap" to "round")
    layer(id+"-edge","line",obj("line-color" to edge,"line-width" to outline),roads,"local",min,layout,match(classes))
    layer(id,"line",obj("line-color" to color,"line-width" to w),roads,"local",min,layout,match(classes))
   }
   road("local-roads",minor,shade("#FFFFFF","#78899F"),shade("#C0B9AF","#354356"),11.0,width(0.3,1.3,9.0),width(0.5,2.1,11.0))
   road("main-roads",major,shade("#F2C680","#B7BBC3"),shade("#D4A15F","#596B81"),5.0,width(0.6,3.0,15.0),width(1.0,4.4,18.0))
   fun label(id:String,name:String,min:Double,size:Double,line:Boolean=false,filter:JSONArray?=null){
    if(!exists(name))return
    val layout=obj("text-field" to arr("coalesce",arr("get","name:it"),arr("get","name"),arr("get","name_en"),arr("get","ref"),""),
      "text-font" to arr("Noto Sans Regular"),"text-size" to size,"text-max-width" to 8.0)
    if(line)layout.put("symbol-placement","line")
    layer(id,"symbol",obj("text-color" to shade("#343D48","#E1E7EF"),"text-halo-color" to shade("#F4F2ED","#263545"),"text-halo-width" to 1.3),name,"local",min,layout,filter)
   }
   label("place-labels",when{shortbread->"place_labels";proto->"places";else->"place"},5.0,14.0)
   label("road-labels",when{shortbread->"street_labels";proto->"roads";else->"transportation_name"},12.0,12.0,true,if(proto)arr("any",match(major),match(minor)) else null)
  }
 }
 val empty=obj("type" to "FeatureCollection","features" to JSONArray())
 sources.put("gps-accuracy",obj("type" to "geojson","data" to empty))
 layer("gps-accuracy","fill",obj("fill-color" to "#3b91ef","fill-opacity" to 0.18),source="gps-accuracy")
 sources.put("gps",obj("type" to "geojson","data" to empty))
 layer("position","circle",obj("circle-radius" to 8,"circle-color" to "#3b91ef","circle-stroke-color" to "#ffffff","circle-stroke-width" to 2),source="gps")
 return obj("version" to 8,"sources" to sources,"layers" to layers,"glyphs" to "asset://offline-glyphs/{fontstack}/{range}.pbf").toString()
}
