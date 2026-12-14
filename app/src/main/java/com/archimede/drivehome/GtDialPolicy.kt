package com.archimede.drivehome

/** Visual scale and local vehicle-label preference, independent of sensors or transport. */
internal object GtDialPolicy {
 const val MAX_SPEED = 220
 const val START = 162f
 const val SWEEP = 216f
 fun fraction(speed:Int?):Float = (speed?.coerceIn(0,MAX_SPEED)?:0).toFloat()/MAX_SPEED
 // Curated optional suggestions; only actual launchable, non-hidden apps are shown.
 val suggestedPackages=listOf(
  listOf("com.google.android.apps.maps"),
  listOf("com.spotify.music"),
  listOf("com.google.android.youtube"),
  listOf("com.google.android.dialer","com.samsung.android.dialer","com.android.dialer"),
  listOf("com.whatsapp","com.whatsapp.w4b"),
  // DriveRadio currently retains the released DriveDAB package. Suggestions are optional.
  listOf("com.archimede.drivedab"),
  listOf("com.archimede.drivelink")
 )
 fun radius(width:Float,height:Float):Float = minOf(width*.405f,(height-8f).coerceAtLeast(1f)/1.31f).coerceAtLeast(1f)
 /** One radius for the semicircle and ticks; inset also leaves room for the existing glow. */
 fun rpmRadius(width:Float,height:Float,inset:Float):Float=
  minOf((width-2*inset)*.5f,height*.86f,height-2*inset).coerceAtLeast(0f)
 fun vehicleLabel(value:String):String = value.filterNot{it.isISOControl()}.take(40)
}
