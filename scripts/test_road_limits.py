import unittest
from build_road_limits import numeric,limits,cells
class RoadLimitsTest(unittest.TestCase):
    def test_numeric(self):
        self.assertEqual(numeric("50"),50)
        self.assertEqual(numeric("30 mph"),48)
        for v in ("IT:urban","none","signals","50;70","walk","200"):
            self.assertEqual(numeric(v),0)
    def test_direction(self):
        self.assertEqual(limits({"highway":"primary","maxspeed":"50","maxspeed:forward":"70"}),(70,50))
        self.assertEqual(limits({"highway":"primary","maxspeed":"50","oneway":"-1"}),(0,50))
        self.assertEqual(limits({"highway":"motorway","maxspeed":"130"}),(130,0))
    def test_uncertainty(self):
        for k in ("maxspeed:conditional","maxspeed:forward:conditional","maxspeed:lanes","maxspeed:variable","oneway:conditional"):
            self.assertEqual(limits({"highway":"primary","maxspeed":"50",k:"yes"}),(0,0))
        self.assertEqual(limits({"highway":"residential"}),(0,0))
        self.assertEqual(limits({"highway":"service","access":"private","maxspeed":"30"}),(0,0))
    def test_grid(self):
        r=list(cells(44999900,9000000,45000100,9000000,50,70))
        self.assertEqual({(x[0],x[1]) for x in r},{(8999,1800),(9000,1800)})
        self.assertTrue(all(x[-2:]==(50,70) for x in r))
        self.assertEqual(list(cells(0,0,0,0,0,0)),[])
if __name__=="__main__":
    unittest.main()
