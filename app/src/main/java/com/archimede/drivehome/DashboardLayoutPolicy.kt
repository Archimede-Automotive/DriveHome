package com.archimede.drivehome

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/** Reserve readable controls; never compress a provider below its declared minimum.
 * A short window keeps the preferred widget height and scrolls rather than clipping controls.
 */
internal object DashboardLayoutPolicy {
 fun providerMinimum(minHeightPx:Int,minResizeHeightPx:Int,verticalResize:Boolean,density:Float):Int{
  val pixels=if(verticalResize&&minResizeHeightPx>0)minResizeHeightPx else minHeightPx
  val safeDensity=if(density.isFinite()&&density>0f)density else 1f
  return ceil(pixels.coerceAtLeast(0)/safeDensity).toInt().coerceIn(160,800)
 }
 fun widgetHeight(available:Int,width:Float,fontScale:Float,preferred:Int,minimum:Int,wide:Boolean,
  media:Boolean,actions:Boolean,favorites:Boolean,speed:Boolean,rpm:Boolean):Int{
  val floor=minimum.coerceIn(160,800)
  val wanted=max(floor,preferred.coerceIn(160,400))
  val scale=fontScale.coerceAtLeast(1f)
  val nav=if(width>=300f)64 else 88
  val header=54
  val instruments=if(speed||rpm)84 else 64
  val mediaReserve=if(media)if(width>=330f&&scale<=1.15f)76 else 122 else 0
  val dock=if(actions)70 else 0
  val fav=if(favorites)76 else 0
  val budget=(if(wide)nav+header+20 else nav+header+instruments+mediaReserve+dock+fav+36)*scale
  val free=available-budget.toInt()
  return if(free>=floor)min(wanted,free) else floor
 }
}
