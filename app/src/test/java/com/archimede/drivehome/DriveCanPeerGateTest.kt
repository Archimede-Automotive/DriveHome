package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class DriveCanPeerGateTest {
 private val pin="a".repeat(64)
 private fun check(expected:String?=pin,actual:String?=pin,
  packages:List<String> = listOf(DriveCanPeerGate.PACKAGE), uid:Int=123, serviceUid:Int=123,
  endpoint:String=DriveCanPeerGate.SERVICE, exported:Boolean=true, enabled:Boolean=true)=
  DriveCanPeerGate.matches(expected,actual,packages,uid,serviceUid,endpoint,exported,enabled)
 @Test fun exactIdentityOnly(){
  assertTrue(check());assertFalse(check(expected=null));assertFalse(check(actual="b".repeat(64)))
  assertFalse(check(packages=listOf(DriveCanPeerGate.PACKAGE,"other")));assertFalse(check(serviceUid=124))
  assertFalse(check(endpoint="wrong"));assertFalse(check(exported=false));assertFalse(check(enabled=false))
  assertEquals(com.archimede.vehicle.ipc.CAN_CERT,DriveCanPeerGate.approvedSigner)
  assertFalse(com.archimede.vehicle.ipc.matchesPeer(123,123,listOf(DriveCanPeerGate.PACKAGE),true,DriveCanPeerGate.PACKAGE,listOf(com.archimede.vehicle.ipc.CAN_CERT),com.archimede.vehicle.ipc.CAN_CERT))
 }
}
