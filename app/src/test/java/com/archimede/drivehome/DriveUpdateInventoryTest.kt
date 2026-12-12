package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class DriveUpdateInventoryTest{
 @Test fun sixAppsAndOnlyVerifiedPins(){
  val apps=DriveUpdateInventory.apps
  assertEquals(6,apps.size)
  assertEquals(6,apps.map{it.packageName}.distinct().size)
  val pins=apps.mapNotNull{it.signer}
  assertEquals(5,pins.size)
  assertEquals(5,pins.distinct().size)
  assertTrue(pins.all{it.matches(Regex("[0-9a-f]{64}"))})
  assertNull(apps.single{it.name=="DriveCAN"}.signer)
  assertEquals("com.archimede.drivecan",apps.single{it.name=="DriveCAN"}.packageName)
  assertEquals("0f7daad9a95d79d39996d4b9764f83d43a06aea0ab29066c0314436041ca25b5",apps.single{it.name=="DriveRoad"}.signer)
 }
}
