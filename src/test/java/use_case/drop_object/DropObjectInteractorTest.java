package use_case.drop_object;

import data_access.InMemorySceneDataAccess;
import entity.Ball;
import entity.BallFactory;
import entity.ObjectPreset;
import entity.Obstacle;
import entity.Scene;
import entity.Terrain;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DropObjectInteractorTest {
    private static final ObjectPreset PRESET =
            new ObjectPreset("Bowling ball", 1.4, 6, 0.28, 0.4, 0xb64732);

    @Test
    void droppingOntoARoofLandsTheBallOnTopOfTheBuildingNotInsideIt() {
        // A 4 x 4 building standing on flat ground, roof at height 6.
        Terrain terrain = new Terrain("Street", 2, new double[6][6],
                List.of(new Obstacle(Obstacle.Kind.BUILDING, 4, 4, 4, 4, 0, 6)));
        Scene scene = new Scene(terrain);
        InMemorySceneDataAccess scenes = new InMemorySceneDataAccess(scene);
        RecordingPresenter presenter = new RecordingPresenter();
        DropObjectInteractor interactor = new DropObjectInteractor(new BallFactory(), presenter, scenes);

        interactor.execute(new DropObjectInputData(0, 4, 4, PRESET));

        assertTrue(presenter.lastResult.wasDropped());
        Ball ball = scene.getBalls().get(0);
        assertEquals(6 + PRESET.getRadius(), ball.getPosition().getZ(), 1e-9,
                "ball should rest on the roof, not spawn inside the building");
    }

    @Test
    void droppingAwayFromObstaclesStillLandsOnTheGround() {
        Terrain terrain = new Terrain("Street", 2, new double[6][6],
                List.of(new Obstacle(Obstacle.Kind.BUILDING, 4, 4, 4, 4, 0, 6)));
        Scene scene = new Scene(terrain);
        InMemorySceneDataAccess scenes = new InMemorySceneDataAccess(scene);
        RecordingPresenter presenter = new RecordingPresenter();
        DropObjectInteractor interactor = new DropObjectInteractor(new BallFactory(), presenter, scenes);

        interactor.execute(new DropObjectInputData(0, 0, 0, PRESET));

        Ball ball = scene.getBalls().get(0);
        assertEquals(PRESET.getRadius(), ball.getPosition().getZ(), 1e-9);
    }

    private static final class RecordingPresenter implements DropObjectOutputBoundary {
        private DropObjectOutputData lastResult;

        @Override
        public void presentDropResult(DropObjectOutputData outputData) {
            lastResult = outputData;
        }
    }
}
