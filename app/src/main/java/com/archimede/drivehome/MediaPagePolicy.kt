package com.archimede.drivehome

/** Page tiles are separate from logical AudioHub sources and transport identity. */
internal enum class MediaTile { MUSIC_APPS, INTERNAL, USB, VIDEO, MULTIMEDIA_APPS, MANAGE }
internal object MediaPagePolicy {
 val tiles=MediaTile.entries.toList()
 fun progress(positionMs:Long?,durationMs:Long?):Float? =
  if(positionMs==null||durationMs==null||durationMs<=0L||positionMs<0L)null
  else (positionMs.toDouble()/durationMs).coerceIn(0.0,1.0).toFloat()
 // Phase 2A/0.5.36 has no validated vehicle interlock or video engine.
 // Fail closed even if an untrusted caller says the vehicle is stationary.
 fun videoPlaybackAllowed():Boolean=false
 /** Candidate fit policy for future video renderer. No cropping or rotation. */
 fun fittedSize(viewWidth:Float,viewHeight:Float,videoWidth:Float,videoHeight:Float):Pair<Float,Float>? {
  if(listOf(viewWidth,viewHeight,videoWidth,videoHeight).any{!it.isFinite()||it<=0f})return null
  val scale=minOf(viewWidth/videoWidth,viewHeight/videoHeight)
  return videoWidth*scale to videoHeight*scale
 }
}
internal data class MediaPresentation(
 val artist:String?=null,val album:String?=null,val positionMs:Long?=null,val durationMs:Long?=null,
 val repeatMode:Int?=null,val shuffleEnabled:Boolean?=null
)
