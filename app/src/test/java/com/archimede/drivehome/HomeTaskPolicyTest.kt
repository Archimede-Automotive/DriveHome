package com.archimede.drivehome
import org.junit.Assert.assertEquals
import org.junit.Test
class HomeTaskPolicyTest {
 @Test fun panelBackAlwaysReturnsOwnHome() {
  assertEquals(HomeBackAction.SHOW_HOME,homeBackAction(1,true))
  assertEquals(HomeBackAction.SHOW_HOME,homeBackAction(2,false))
 }
 @Test fun defaultHomeCannotExitViaBack() {
  assertEquals(HomeBackAction.STAY_HOME,homeBackAction(0,true))
  assertEquals(HomeBackAction.EXIT_NON_DEFAULT,homeBackAction(0,false))
 }
}
