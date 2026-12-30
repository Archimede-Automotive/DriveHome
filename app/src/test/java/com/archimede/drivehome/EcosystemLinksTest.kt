package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class EcosystemLinksTest {
 @Test fun resolvesOnlyExplicitInstalledArchimedeComponent(){
  val apps=listOf("com.archimede.drivemusic/A","com.nwd.music/A","com.archimede.drivehome/A")
  fun get(id:String?)=EcosystemLinks.resolve(id,apps,{it},{it.substringBefore("/")})
  assertEquals(apps[0],get(apps[0]))
  assertNull(get(null));assertNull(get("com.archimede.drivemusic/B"))
  assertNull(get(apps[1]));assertNull(get(apps[2]))
 }
}
