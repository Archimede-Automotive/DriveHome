package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class HomeFavoritesPolicyTest {
 @Test fun fiveSlotsAndLegacyFavorites(){
  assertEquals(listOf(1,2,3,4,5),HomeFavoritesPolicy.slots((1..7).toList(),listOf(8)))
  assertFalse(HomeFavoritesPolicy.canAdd(7))
  assertFalse(HomeFavoritesPolicy.canAdd(5))
  assertTrue(HomeFavoritesPolicy.canAdd(4))
  assertEquals(listOf(1,2,null,null,null),HomeFavoritesPolicy.slots(listOf(1),listOf(1,2)))
 }
}
