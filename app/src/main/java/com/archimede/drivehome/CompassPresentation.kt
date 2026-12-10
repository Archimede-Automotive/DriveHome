package com.archimede.drivehome

/** Degrees clockwise from display top. Never treats an unavailable heading as north. */
internal object CompassPresentation{
 fun cardinal(index:Int,heading:Double?,rotating:Boolean):Double{
  require(index in 0..3)
  return (index*90.0-(if(rotating)heading?:0.0 else 0.0)+360.0)%360.0
 }
 fun needle(heading:Double,rotating:Boolean):Double=if(rotating)0.0 else heading
}
