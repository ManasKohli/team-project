package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SampleTerrainsTest {

    @Test
    void hillsHaveHighAndLowGround() {
        Terrain hills = SampleTerrains.hills();
        assertEquals(48, hills.getRows());
        assertEquals(14, hills.getHeight(16, 14), 1e-9);
        assertTrue(hills.getHeight(22, 26) < 0, "valley dips below ground");
    }

    @Test
    void cityHasFlatStreetsAndBuildings() {
        Terrain city = SampleTerrains.city();
        assertEquals(0, city.getHeight(2, 2), 1e-9);
        assertEquals(0, city.getHeight(8, 8), 1e-9, "blocks are buildings, not ground");
        assertEquals(16, city.getObstacles().size());
        assertEquals(12, city.surfaceHeightAt(16, 16), 1e-9, "roof of the block at cell (8, 8)");
    }

    @Test
    void townHasHillsBuildingsAndTrees() {
        Terrain town = SampleTerrains.town();
        assertEquals("Town", town.getName());
        long buildings = town.getObstacles().stream()
                .filter(o -> o.getKind() == Obstacle.Kind.BUILDING).count();
        long trees =
                town.getObstacles().stream().filter(o -> o.getKind() == Obstacle.Kind.TREE).count();
        assertEquals(9, buildings);
        assertTrue(trees >= 4);
        double highest = 0;
        for (double[] row : town.getHeights()) {
            for (double height : row) {
                highest = Math.max(highest, height);
            }
        }
        assertTrue(highest > 8, "has real hills");
    }

    @Test
    void townObstaclesAreInsideTheTerrain() {
        Terrain town = SampleTerrains.town();
        for (Obstacle o : town.getObstacles()) {
            assertTrue(o.getX() - o.getWidth() / 2 >= 0
                    && o.getX() + o.getWidth() / 2 <= town.width(), o.toString());
            assertTrue(o.getY() - o.getDepth() / 2 >= 0
                    && o.getY() + o.getDepth() / 2 <= town.depth(), o.toString());
        }
    }
}
