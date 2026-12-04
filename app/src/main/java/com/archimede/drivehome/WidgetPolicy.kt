package com.archimede.drivehome

internal object WidgetPolicy {
 val heights=listOf(160,240,320,400)
 fun height(value:Int):Int=heights.minByOrNull{kotlin.math.abs(it.toLong()-value.toLong())}?:240
}
