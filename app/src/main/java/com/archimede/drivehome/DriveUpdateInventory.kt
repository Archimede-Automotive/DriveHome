package com.archimede.drivehome

import android.content.pm.PackageManager

/** Local package metadata and independently pinned release signer; no online update check. */
internal data class UpdateEntry(val name:String,val packageName:String?,val signer:String?){
 val releaseUrl get()="https://github.com/Archimede-Automotive/$name/releases"
}
internal object DriveUpdateInventory{
 val apps=listOf(UpdateEntry("DriveHome","com.archimede.drivehome","a75e87839f49a5def15ae0b6ead62c6c631bba1b4be4d084d48e4422f887ab24"),
  UpdateEntry("DriveNav","com.archimede.drivenav","fbdf6057fdf2f55bab8a8664bf565e2354168b7be6285c09512dc6b60c4adcc2"),UpdateEntry("DriveWave","com.archimede.drivewave","4e5f5b2728262093b1ab3f5105d7ca8c3c600e233e4f7f80c24a3e825cb165d8"),
  UpdateEntry("DriveLink","com.archimede.drivelink","9a03dbb65fd28cea2487be47f807cacdc075b1c855da66c349b27dbf837406c4"),UpdateEntry("DriveRoad","com.archimede.driveroad","0f7daad9a95d79d39996d4b9764f83d43a06aea0ab29066c0314436041ca25b5"),
  // DriveCAN is released, but its independently verified public pin is not yet available here.
  UpdateEntry("DriveCAN","com.archimede.drivecan",null))
 @Suppress("DEPRECATION")
 fun installedVersion(pm:PackageManager,entry:UpdateEntry):String?{
  val pkg=entry.packageName?:return null
  return try{pm.getPackageInfo(pkg,0).versionName?.take(64)}catch(_:PackageManager.NameNotFoundException){null}catch(_:SecurityException){null}
 }
}
