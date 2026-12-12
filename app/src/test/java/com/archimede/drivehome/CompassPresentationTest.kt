package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class CompassPresentationTest{
 @Test fun northUpKeepsCardinalsFixed(){assertEquals(0.0,CompassPresentation.cardinal(0,45.0,false),0.0);assertEquals(45.0,CompassPresentation.needle(45.0,false),0.0)}
 @Test fun headingUpShowsRelativeNorth(){assertEquals(315.0,CompassPresentation.cardinal(0,45.0,true),0.0);assertEquals(0.0,CompassPresentation.cardinal(1,90.0,true),0.0);assertEquals(0.0,CompassPresentation.needle(45.0,true),0.0)}
 @Test fun absentHeadingHasNeutralDial(){assertEquals(0.0,CompassPresentation.cardinal(0,null,true),0.0)}
}
