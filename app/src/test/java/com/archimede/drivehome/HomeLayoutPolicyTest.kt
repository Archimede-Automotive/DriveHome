package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class HomeLayoutPolicyTest {
 @Test fun normalPortraitKeepsMapAndMediaVisible(){
  assertTrue(HomeLayoutPolicy.fixedPortrait(720f,1f,true,false,true,true,false))
 }
 @Test fun shortWindowOrLargeFontsUseScroll(){
  assertFalse(HomeLayoutPolicy.fixedPortrait(400f,1f,true,false,true,true,false))
  assertFalse(HomeLayoutPolicy.fixedPortrait(720f,1.5f,true,false,true,true,false))
 }
 @Test fun routePreviewAndFavoritesIncreaseRequiredSpace(){
  assertFalse(HomeLayoutPolicy.fixedPortrait(650f,1f,true,true,true,true,true))
  assertTrue(HomeLayoutPolicy.fixedPortrait(650f,1f,true,false,false,false,false))
 }
}
