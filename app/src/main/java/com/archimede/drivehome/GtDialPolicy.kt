package com.archimede.drivehome

/** Visual scale and local vehicle-label preference, independent of sensors or transport. */
internal object GtDialPolicy {
 const val MAX_SPEED = 220
 const val START = 162f
 const val SWEEP = 216f
 fun fraction(speed:Int?):Float = (speed?.coerceIn(0,MAX_SPEED)?:0).toFloat()/MAX_SPEED
 fun vehicleLabel(value:String):String = value.filterNot{it.isISOControl()}.take(40)
}
