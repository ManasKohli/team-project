package interface_adapter.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Obstacle;
import entity.Scene;
import entity.Terrain;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.scene.SceneViewData;

class SimulationStateTest {

    @Test
    void obstaclesSurviveBallMovesStatusAndSpeedChanges() {
        Terrain terrain = new Terrain("Street", 2, new double[5][5],
                List.of(new Obstacle(Obstacle.Kind.TREE, 4, 4, 2, 2, 0.5, 5)));
        SimulationState state = SimulationState.from(SceneViewData.from(new Scene(terrain)), "");

        assertEquals(1, state.getObstacles().size());
        SimulationState.Obstacle tree = state.getObstacles().get(0);
        assertTrue(tree.tree);
        assertEquals(4, tree.x);
        assertEquals(0.5, tree.base);
        assertEquals(5, tree.height);

        SimulationState moved =
                state.withBalls(List.of(), "Playing").withSimSpeed(2).withFileStatus("Saved");
        assertSame(state.getObstacles(), moved.getObstacles());
    }

    @Test
    void withHistoryTracksThePositionInRecordedFrames() {
        Terrain terrain = new Terrain("Street", 2, new double[5][5], List.of());
        SimulationState state = SimulationState.from(SceneViewData.from(new Scene(terrain)), "");
        assertEquals(-1, state.getHistoryIndex());
        assertEquals(0, state.getHistoryLength());

        SimulationState played = state.withHistory(List.of(), "Playing", 2, 5);
        assertEquals(2, played.getHistoryIndex());
        assertEquals(5, played.getHistoryLength());

        SimulationState stopped = played.withBalls(List.of(), "Stopped");
        assertEquals(2, stopped.getHistoryIndex(), "withBalls leaves history position untouched");
        assertEquals(5, stopped.getHistoryLength());
    }
}
