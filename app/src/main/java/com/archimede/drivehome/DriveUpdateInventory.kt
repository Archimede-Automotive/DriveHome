package com.archimede.drivehome

import android.content.pm.PackageManager

/** Local package metadata only. It is not proof of authenticity or an online update check. */
internal data class UpdateEntry(val name:String,val packageName:String?){
 val releaseUrl get()="https://github.com/Archimede-Automotive/$name/releases"
}
internal object DriveUpdateInventory{
 val apps=listOf(UpdateEntry("DriveHome","com.archimede.drivehome"),
  UpdateEntry("DriveNav","com.archimede.drivenav"),UpdateEntry("DriveWave","com.archimede.drivewave"),
  UpdateEntry("DriveLink","com.archimede.drivelink"),UpdateEntry("DriveRoad","com.archimede.driveroad"))
 @Suppress("DEPRECATION")
 fun installedVersion(pm:PackageManager,entry:UpdateEntry):String?{
  val pkg=entry.packageName?:return null
  return try{pm.getPackageInfo(pkg,0).versionName?.take(64)}catch(_:PackageManager.NameNotFoundException){null}catch(_:SecurityException){null}
 }
}
