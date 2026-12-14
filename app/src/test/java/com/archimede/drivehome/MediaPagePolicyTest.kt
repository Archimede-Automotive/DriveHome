package com.archimede.drivehome

import org.junit.Assert.*
import org.junit.Test

class MediaPagePolicyTest {
 @Test fun exactSixMediaTiles(){
  assertEquals(listOf(MediaTile.MUSIC_APPS,MediaTile.INTERNAL,MediaTile.USB,MediaTile.VIDEO,MediaTile.MULTIMEDIA_APPS,MediaTile.MANAGE),MediaPagePolicy.tiles)
 }
 @Test fun noInventedProgress(){
  assertNull(MediaPagePolicy.progress(null,100L))
  assertNull(MediaPagePolicy.progress(10L,null))
  assertNull(MediaPagePolicy.progress(10L,0L))
  assertNull(MediaPagePolicy.progress(-1L,100L))
  assertEquals(.5f,MediaPagePolicy.progress(50L,100L)!!,.001f)
  assertEquals(1f,MediaPagePolicy.progress(200L,100L)!!,.001f)
 }
 @Test fun videoFailsClosed(){assertFalse(MediaPagePolicy.videoPlaybackAllowed())}
 @Test fun futureVideoFitsWithoutStretch(){
  val landscape=MediaPagePolicy.fittedSize(900f,1600f,1920f,1080f)!!
  assertEquals(900f,landscape.first,.01f);assertEquals(506.25f,landscape.second,.01f)
  val portrait=MediaPagePolicy.fittedSize(900f,1600f,1080f,1920f)!!
  assertEquals(900f,portrait.first,.01f);assertEquals(1600f,portrait.second,.01f)
  assertNull(MediaPagePolicy.fittedSize(0f,1600f,1080f,1920f))
 }
}
