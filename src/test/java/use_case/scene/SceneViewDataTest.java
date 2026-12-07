package use_case.scene;

import entity.Obstacle;
import entity.Scene;
import entity.Terrain;
import org.junit.jupiter.api.Test;
import use_case.scene.SceneViewData.ObstacleData;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SceneViewDataTest {

    @Test
    void obstaclesBecomePlainNumbers() {
        Terrain terrain = new Terrain("Street", 2, new double[5][5], List.of(
                new Obstacle(Obstacle.Kind.BUILDING, 4, 5, 2, 3, 1, 6),
                new Obstacle(Obstacle.Kind.TREE, 6, 6, 2, 2, 0, 5)));
        SceneViewData data = SceneViewData.from(new Scene(terrain));

        assertEquals(2, data.getObstacles().size());
        ObstacleData building = data.getObstacles().get(0);
        assertFalse(building.isTree());
        assertEquals(4, building.getX());
        assertEquals(5, building.getY());
        assertEquals(2, building.getWidth());
        assertEquals(3, building.getDepth());
        assertEquals(1, building.getBase());
        assertEquals(6, building.getHeight());
        assertTrue(data.getObstacles().get(1).isTree());
    }

    @Test
    void sceneWithoutTerrainHasNoObstacles() {
        assertTrue(SceneViewData.from(new Scene()).getObstacles().isEmpty());
    }
}
