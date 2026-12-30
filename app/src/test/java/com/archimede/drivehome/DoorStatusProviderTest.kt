package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class DoorStatusProviderTest {
 @Test fun unknownAndSimulationNeverMix(){
  val p=DoorStatusProvider();assertFalse(p.read().allClosed)
  p.enableSimulation();assertTrue(p.read().allClosed)
  FiestaDoor.entries.forEach{p.setOpen(it,true)}
  assertEquals(6,p.read().opened.size);p.disableSimulation()
  assertTrue(p.read().opened.isEmpty());assertFalse(p.read().allClosed)
 }
 @Test fun oldHandleCannotReanimate(){
  val p=DoorStatusProvider();val old=p.beginVerifiedSession();val next=p.beginVerifiedSession()
  val open=mapOf(FiestaDoor.HATCH to DoorObservation(DoorSupport.SUPPORTED,DoorState.OPEN,1000))
  assertFalse(p.accept(old,open,1000));assertTrue(p.accept(next,open,1000))
  p.disconnect(old);assertEquals(1,p.read(1000).opened.size)
  p.disconnect(next);assertTrue(p.read(1000).opened.isEmpty())
 }
 @Test fun supportedHoodAndStaleData(){
  val p=DoorStatusProvider();val s=p.beginVerifiedSession()
  val closed=FiestaDoor.entries.filter{it!=FiestaDoor.HOOD}.associateWith{
   DoorObservation(DoorSupport.SUPPORTED,DoorState.CLOSED,1000)}
  assertTrue(p.accept(s,closed,1000));assertFalse(p.read(1000).allClosed)
  assertTrue(p.accept(s,closed+(FiestaDoor.HOOD to DoorObservation(DoorSupport.UNSUPPORTED)),1000))
  assertTrue(p.read(1000).allClosed);assertFalse(p.read(4501).allClosed)
 }
}
