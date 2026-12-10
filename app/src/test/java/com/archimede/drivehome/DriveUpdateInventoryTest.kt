package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class DriveUpdateInventoryTest{
 @Test fun allFivePermanentIdentitiesArePinned(){
  val apps=DriveUpdateInventory.apps
  assertEquals(5,apps.size)
  assertEquals(5,apps.map{it.packageName}.distinct().size)
  assertEquals(5,apps.map{it.signer}.distinct().size)
  assertTrue(apps.all{it.signer.matches(Regex("[0-9a-f]{64}"))})
  assertEquals("0f7daad9a95d79d39996d4b9764f83d43a06aea0ab29066c0314436041ca25b5",apps.single{it.name=="DriveRoad"}.signer)
 }
}
