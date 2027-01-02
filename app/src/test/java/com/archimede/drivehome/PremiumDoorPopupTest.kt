package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class PremiumDoorPopupTest{
 @Test fun allFiveDoorCombinationsExcludeHoodAndRequireSafety(){
  for(mask in 0 until 32){
   val selected=premiumDoors.filterIndexed{i,_->(mask and (1 shl i))!=0}
   val values=FiestaDoor.entries.associateWith{if(it in selected||it==FiestaDoor.HOOD)DoorState.OPEN else DoorState.CLOSED}
   val snap=DoorSnapshot(values,DoorSource.SIMULATION)
   assertEquals(selected,snap.premiumOpen())
   assertEquals(mask!=0,snap.showAjarPopup())
   assertFalse(snap.copy(source=DoorSource.AUTHENTICATED_DRIVECAN).showAjarPopup())
   assertEquals(mask!=0,snap.copy(source=DoorSource.AUTHENTICATED_DRIVECAN).showAjarPopup(true))
  }
 }
 @Test fun unknownRemainsUnknown(){
  val snap=DoorSnapshot(mapOf(FiestaDoor.FRONT_LEFT to DoorState.OPEN),DoorSource.SIMULATION)
  assertTrue(snap.hasUnknown);assertFalse(snap.allClosed)
 }
}
