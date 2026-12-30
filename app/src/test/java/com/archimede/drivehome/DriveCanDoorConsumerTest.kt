package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class DriveCanDoorConsumerTest {
 private fun reading(source:String="NWD_G5_OEM", time:Long=1000)=
  DriveCanDoorReading("HATCH","SUPPORTED","OPEN",source,time)
 private fun frame(seq:Long=1, session:String?="s1", status:String="AVAILABLE",
  rows:List<DriveCanDoorReading> = listOf(reading()), version:Int=1)=
  DriveCanDoorFrame(version,session,seq,status,rows)
 @Test fun compatibleNamesAndExpiry(){
  val p=DoorStatusProvider();val c=DriveCanDoorConsumer(p)
  assertTrue(c.receive(frame(),1000));assertEquals(listOf(FiestaDoor.HATCH),p.read(1000).opened)
  assertFalse(c.receive(frame(),2000));assertTrue(p.read(4501).opened.isEmpty())
 }
 @Test fun sourceNoneAndFutureNeverBecomeReal(){
  val p=DoorStatusProvider();val c=DriveCanDoorConsumer(p)
  assertTrue(c.receive(frame(rows=listOf(reading("NONE"))),1000))
  assertTrue(p.read(1000).opened.isEmpty())
  assertTrue(c.receive(frame(2,rows=listOf(reading(time=4000))),1000))
  assertTrue(p.read(4000).opened.isEmpty())
 }
 @Test fun resetAndDisconnectAreFailClosed(){
  val p=DoorStatusProvider();val c=DriveCanDoorConsumer(p)
  c.receive(frame(),1000)
  assertTrue(c.receive(frame(2,status="AWAITING_SAMPLE"),1001))
  assertTrue(p.read(1001).opened.isEmpty())
  assertFalse(c.receive(frame(1),1002))
  assertFalse(c.receive(frame(3,session=null,status="DISCONNECTED"),1002))
  assertFalse(c.receive(frame(4),1002));assertEquals(DoorSource.NONE,p.read(1002).source)
 }
 @Test fun rejectsDuplicateElementsAndSessionChange(){
  val p=DoorStatusProvider();val c=DriveCanDoorConsumer(p)
  c.receive(frame(),1000)
  assertFalse(c.receive(frame(2,rows=listOf(reading(),reading())),1001))
  assertTrue(p.read(1001).opened.isEmpty())
  val next=DriveCanDoorConsumer(p)
  assertTrue(next.receive(frame(),1000))
  assertFalse(next.receive(frame(2,session="s2"),1001))
  assertTrue(p.read(1001).opened.isEmpty())
 }
 @Test fun unknownVersionInvalidatesEvenWithOldSequence(){
  val p=DoorStatusProvider();val c=DriveCanDoorConsumer(p)
  c.receive(frame(2),1000)
  assertFalse(c.receive(frame(1,version=2),1001));assertTrue(p.read(1001).opened.isEmpty())
 }
}
