package entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ObstacleTest {
    private static final double DELTA = 1e-9;

    @Test
    void buildingTopIsFlatInsideFootprint() {
        Obstacle building = new Obstacle(Obstacle.Kind.BUILDING, 10, 20, 4, 6, 2, 12);
        assertEquals(14, building.top(), DELTA);
        assertEquals(14, building.topAt(11.9, 22.9), DELTA);
        assertTrue(Double.isNaN(building.topAt(12.1, 20)));
        assertTrue(building.covers(8, 17));
        assertFalse(building.covers(10, 23.1));
    }

    @Test
    void treeCanopyIsARoundTop() {
        Obstacle tree = new Obstacle(Obstacle.Kind.TREE, 5, 5, 4, 4, 0, 8);
        assertEquals(2, tree.canopyRadius(), DELTA);
        assertEquals(6, tree.canopyCentreZ(), DELTA);
        assertEquals(8, tree.topAt(5, 5), DELTA);
        assertEquals(6, tree.topAt(7, 5), DELTA);
        assertTrue(Double.isNaN(tree.topAt(7.1, 5)));
        assertTrue(tree.covers(6, 6));
        assertFalse(tree.covers(7, 7));
    }

    @Test
    void rejectsBadSizes() {
        for (double bad : new double[] {0, -1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class,
                    () -> new Obstacle(Obstacle.Kind.BUILDING, 0, 0, bad, 1, 0, 1));
            assertThrows(IllegalArgumentException.class,
                    () -> new Obstacle(Obstacle.Kind.BUILDING, 0, 0, 1, bad, 0, 1));
            assertThrows(IllegalArgumentException.class,
                    () -> new Obstacle(Obstacle.Kind.BUILDING, 0, 0, 1, 1, 0, bad));
        }
        assertThrows(IllegalArgumentException.class,
                () -> new Obstacle(Obstacle.Kind.BUILDING, Double.NaN, 0, 1, 1, 0, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new Obstacle(Obstacle.Kind.BUILDING, 0, 0, 1, 1, Double.NaN, 1));
        assertThrows(NullPointerException.class, () -> new Obstacle(null, 0, 0, 1, 1, 0, 1));
    }

    @Test
    void rejectsCanopyTallerThanTree() {
        assertThrows(IllegalArgumentException.class,
                () -> new Obstacle(Obstacle.Kind.TREE, 0, 0, 10, 10, 0, 4));
    }
}
