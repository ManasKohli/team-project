package use_case.remove_object;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.InMemorySceneDataAccess;
import entity.Ball;
import entity.ObjectPreset;
import entity.Scene;
import entity.Terrain;
import entity.Vector3D;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RemoveObjectInteractorTest {
    private static final ObjectPreset MARBLE =
            new ObjectPreset("Marble", 0.25, 0.125, 0.85, 0.1, 0xa92111);
    private static final ObjectPreset BOWLING =
            new ObjectPreset("Bowling ball", 1.4, 6, 0.28, 0.4, 0xb64732);

    private Scene scene;
    private RecordingPresenter presenter;
    private RemoveObjectInteractor interactor;

    @BeforeEach
    void setUp() {
        scene = new Scene(new Terrain("Flat", 2, new double[11][11]));
        presenter = new RecordingPresenter();
        interactor = new RemoveObjectInteractor(presenter, new InMemorySceneDataAccess(scene));
    }

    private Ball add(double x, double y, double z, ObjectPreset preset) {
        Ball ball = new Ball(new Vector3D(x, y, z), Vector3D.ZERO, preset);
        scene.addBall(ball);
        return ball;
    }

    @Test
    void removesTheBallUnderTheClick() {
        Ball keep = add(15, 15, 5, MARBLE);
        Ball target = add(5, 5, 5, MARBLE);

        interactor.removeAt(new RemoveObjectInputData(5.1, 5.1, 0));

        assertFalse(scene.getBalls().contains(target));
        assertTrue(scene.getBalls().contains(keep));
        assertEquals(1, presenter.last.getRemovedCount());
        assertEquals(1, presenter.last.getScene().getBalls().size());
    }

    @Test
    void ignoresHeightSoBallInTheAirCanBeRemoved() {
        add(5, 5, 40, MARBLE);
        interactor.removeAt(new RemoveObjectInputData(5, 5, 0));
        assertTrue(scene.getBalls().isEmpty());
    }

    @Test
    void clickJustOutsideTheBallMissesUnlessTheToleranceReachesIt() {
        add(5, 5, 5, MARBLE);

        interactor.removeAt(new RemoveObjectInputData(5.4, 5, 0));
        assertEquals(1, scene.getBalls().size());
        assertEquals(0, presenter.last.getRemovedCount());

        interactor.removeAt(new RemoveObjectInputData(5.4, 5, 0.2));
        assertTrue(scene.getBalls().isEmpty());
        assertEquals(1, presenter.last.getRemovedCount());
    }

    @Test
    void whenBallsOverlapFromAboveTheHighestOneGoesFirst() {
        Ball low = add(5, 5, 1.4, BOWLING);
        Ball high = add(5.1, 5, 4.5, MARBLE);

        interactor.removeAt(new RemoveObjectInputData(5, 5, 0));
        assertEquals(java.util.List.of(low), scene.getBalls());

        scene.addBall(high);
        interactor.removeAt(new RemoveObjectInputData(5, 5, 0));
        assertEquals(java.util.List.of(low), scene.getBalls());
    }

    @Test
    void clickingEmptyGroundChangesNothing() {
        add(5, 5, 5, MARBLE);
        interactor.removeAt(new RemoveObjectInputData(15, 15, 0.5));
        assertEquals(1, scene.getBalls().size());
        assertEquals(0, presenter.last.getRemovedCount());
    }

    @Test
    void removeAllEmptiesTheSceneAndReportsTheCount() {
        add(5, 5, 5, MARBLE);
        add(8, 8, 5, BOWLING);
        add(12, 3, 5, MARBLE);

        interactor.removeAll();

        assertTrue(scene.getBalls().isEmpty());
        assertEquals(3, presenter.last.getRemovedCount());
        assertTrue(presenter.last.getScene().getBalls().isEmpty());
    }

    @Test
    void removeAllOnAnEmptySceneRemovesNothing() {
        interactor.removeAll();
        assertEquals(0, presenter.last.getRemovedCount());
    }

    @Test
    void rejectsPositionsThatAreNotNumbers() {
        assertThrows(IllegalArgumentException.class,
                () -> new RemoveObjectInputData(Double.NaN, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new RemoveObjectInputData(0, 0, -1));
    }

    private static final class RecordingPresenter implements RemoveObjectOutputBoundary {
        private RemoveObjectOutputData last;

        @Override
        public void presentRemoveResult(RemoveObjectOutputData outputData) {
            last = outputData;
        }
    }
}
