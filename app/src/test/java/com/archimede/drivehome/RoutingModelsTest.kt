package com.archimede.drivehome
import org.junit.Test
import org.junit.Assert.*
class RoutingModelsTest {
 @Test fun tiles(){assertEquals("E10_N40.rd5",RoutingModels.segment(RoutePoint(44.0,11.0)));assertEquals("W10_N30.rd5",RoutingModels.segment(RoutePoint(31.0,-7.0)));assertTrue(RoutingModels.segmentName("W10_N30.rd5"));assertFalse(RoutingModels.segmentName("../E10_N40.rd5"));assertFalse(RoutingModels.segmentName("E11_N40.rd5"))}
 @Test fun names(){assertEquals("fes",RoutingModels.normalized("Fès"));val row=listOf("1","Fès","Fes","","34.0","-5.0","P","PPLA","MA","","","","","","100000","","","","").joinToString("\t");assertEquals("Fès",RoutingModels.parsePlace(row,"MA")?.name);assertNull(RoutingModels.parsePlace(row,"IT"))}
}
