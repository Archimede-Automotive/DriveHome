package com.archimede.drivehome

import android.os.SystemClock
import com.archimede.driveroad.*

/** Only aggregate comparisons leave the UI collector. Values are not rendered or persisted. */
internal enum class ShadowComparison { BOTH_AGREE, BOTH_DIFFER, ROAD_ONLY, LEGACY_ONLY, NEITHER, ERROR }
internal data class RoadShadowStats(
 val samples:Long=0,val agree:Long=0,val differ:Long=0,val roadOnly:Long=0,
 val legacyOnly:Long=0,val neither:Long=0,val errors:Long=0
){
 fun record(comparison:ShadowComparison)=copy(samples=samples+1,
  agree=agree+if(comparison==ShadowComparison.BOTH_AGREE)1 else 0,
  differ=differ+if(comparison==ShadowComparison.BOTH_DIFFER)1 else 0,
  roadOnly=roadOnly+if(comparison==ShadowComparison.ROAD_ONLY)1 else 0,
  legacyOnly=legacyOnly+if(comparison==ShadowComparison.LEGACY_ONLY)1 else 0,
  neither=neither+if(comparison==ShadowComparison.NEITHER)1 else 0,
  errors=errors+if(comparison==ShadowComparison.ERROR)1 else 0)
}
internal fun compareShadow(road:Int?,legacy:Int?):ShadowComparison=when{
 road==null&&legacy==null->ShadowComparison.NEITHER
 road==null->ShadowComparison.LEGACY_ONLY
 legacy==null->ShadowComparison.ROAD_ONLY
 road==legacy->ShadowComparison.BOTH_AGREE
 else->ShadowComparison.BOTH_DIFFER
}

/** Construct and observe on one dedicated background thread. No reader survives a call. */
internal class RoadShadowProbe{
 private var reader:RegionalRoadReader?=null
 private val live=LiveRoadLimit(ContinuityMatcher(CandidateLookup{fix,radius,wall->
  reader?.query(fix.latitude,fix.longitude,radius,wall)?:CandidateBatch(CandidateStatus.NO_DATA)
 }))
 fun reset(){live.reset()}
 fun observe(source:RegionalRoadReader,fix:GpsFix):Pair<MatchStage,Int?>{
  reader=source
  try{
   val result=live.observe(fix,SystemClock.elapsedRealtime(),System.currentTimeMillis())
   return result.stage to live.currentLimit(SystemClock.elapsedRealtime(),System.currentTimeMillis())?.kmh
  }finally{reader=null}
 }
}
