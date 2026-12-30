package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class DriveCanDoorConsumerTest {
 private fun frame(seq:Long=1, session:String="s1", cadence:String="PERIODIC",
  continuity:String="UNVERIFIED", state:String="OPEN", stamp:Long=1000L,
  connection:String="CONNECTED")=DoorWireV2(2,session,seq,connection,cadence,continuity,
  FiestaDoor.entries.map{it.name}, List(6){if(it==4&&connection=="CONNECTED")"SUPPORTED" else "UNKNOWN"},
  List(6){if(it==4)state else "UNKNOWN"}, List(6){if(it==4&&state!="UNKNOWN")"NWD_G5_OEM" else "NONE"},
  List(6){if(it==4&&state!="UNKNOWN")stamp else 0L})
 @Test fun repeatedPeriodicDoesNotRefreshSample(){
  val p=DoorStatusProvider();val c=DriveCanDoorConsumer(p);val f=frame()
  assertTrue(c.receive(f,1000));assertTrue(c.receive(f,4000))
  assertEquals(listOf(FiestaDoor.HATCH),p.read(4000).opened)
  assertTrue(p.read(4501).opened.isEmpty())
 }
 @Test fun verifiedEventRetainedOnlyWithLiveIpc(){
  val p=DoorStatusProvider();val c=DriveCanDoorConsumer(p);val f=frame(cadence="EVENT_ON_CHANGE",continuity="VERIFIED")
  assertTrue(c.receive(f,1000));assertTrue(c.receive(f,4000));assertTrue(c.receive(f,7000))
  assertEquals(listOf(FiestaDoor.HATCH),p.read(8000).opened);assertTrue(p.read(10501).opened.isEmpty())
  assertFalse(c.receive(f,10501))
 }
 @Test fun malformedReplayAndSameSequenceConflictFailClosed(){
  val p=DoorStatusProvider();val c=DriveCanDoorConsumer(p)
  assertTrue(c.receive(frame(2),1000));assertFalse(c.receive(frame(1),1001));assertTrue(p.read(1001).opened.isEmpty())
  val d=DriveCanDoorConsumer(p);assertTrue(d.receive(frame(),1000))
  assertFalse(d.receive(frame(state="CLOSED"),1001));assertTrue(p.read(1001).opened.isEmpty())
 }
 @Test fun sessionTransitionRetiresOldGeneration(){
  val p=DoorStatusProvider();val c=DriveCanDoorConsumer(p)
  assertTrue(c.receive(frame(),1000))
  assertTrue(c.receive(frame(0,"s2",state="UNKNOWN"),1001))
  assertTrue(p.read(1001).opened.isEmpty())
  assertFalse(c.receive(frame(2),1002));assertTrue(p.read(1002).opened.isEmpty())
 }
 @Test fun invalidFutureAndUnverifiedSourceRejected(){
  val p=DoorStatusProvider();val c=DriveCanDoorConsumer(p)
  assertFalse(c.receive(frame(stamp=2000),1000))
  val d=DriveCanDoorConsumer(p);assertFalse(d.receive(frame().copy(source=List(6){"NONE"}),1000))
 }
 @Test fun nonConnectedAndResetDoNotInventClosure(){
  val p=DoorStatusProvider();val c=DriveCanDoorConsumer(p)
  assertTrue(c.receive(frame(),1000))
  assertTrue(c.receive(frame(0,"",cadence="UNKNOWN",state="UNKNOWN",connection="DISABLED"),1001))
  assertFalse(p.read(1001).allClosed);assertTrue(p.read(1001).opened.isEmpty())
 }
 @Test fun strictPrimitiveShape(){
  val f=frame()
  val map=mapOf("version" to 2,"sessionId" to f.sessionId,"sequence" to 1L,
  "sourceConnection" to f.sourceConnection,"cadence" to f.cadence,"continuity" to f.continuity,
  "doorIds" to f.doorIds.toTypedArray(),"support" to f.support.toTypedArray(),
  "lastState" to f.lastState.toTypedArray(),"source" to f.source.toTypedArray(),
  "observedElapsedMs" to f.observedElapsedMs.toLongArray())
  assertEquals(f,DoorWireV2.decode(map))
  assertNull(DoorWireV2.decode(map+("sequence" to 1)));assertNull(DoorWireV2.decode(map+("extra" to 1)))
 }
 @Test fun sameTimestampCannotChangeStateEvenWithNewSequence(){
  val p=DoorStatusProvider();val c=DriveCanDoorConsumer(p)
  assertTrue(c.receive(frame(),1000))
  assertFalse(c.receive(frame(seq=2,state="CLOSED"),1001));assertTrue(p.read(1001).opened.isEmpty())
 }
 @Test fun inactiveSourceCannotClaimCapability(){
  val p=DoorStatusProvider();val c=DriveCanDoorConsumer(p)
  val off=frame(0,"",cadence="UNKNOWN",state="UNKNOWN",connection="DISABLED")
  assertFalse(c.receive(off.copy(support=List(6){"SUPPORTED"}),1000))
 }
}
