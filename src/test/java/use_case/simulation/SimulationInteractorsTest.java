package use_case.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Ball;
import entity.ObjectPreset;
import entity.PhysicsEngine;
import entity.Scene;
import entity.SceneSnapshot;
import entity.TerrainBuilder;
import entity.Vector3D;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SimulationInteractorsTest {
    private static final ObjectPreset PRESET =
            new ObjectPreset("Marble", 0.5, 1, 0.2, 0.3, 0x3366cc);

    private final FakeDataAccess data = new FakeDataAccess();
    private final RecordingPresenter presenter = new RecordingPresenter();
    private final RecordingEngine engine = new RecordingEngine();
    private Ball ball;

    @BeforeEach
    void setUp() {
        data.scene = new Scene(new TerrainBuilder("Flat").gridSize(10, 10).build());
        ball = new Ball(new Vector3D(5, 5, 0.5), Vector3D.ZERO, PRESET);
        data.scene.addBall(ball);
    }

    @Test
    void playRemembersTheStartOnlyOnce() {
        PlayInteractor play = new PlayInteractor(data, presenter);
        play.play();
        SceneSnapshot first = data.snapshot;
        assertNotNull(first);
        assertEquals(1, presenter.playingViews);
        assertEquals(1, data.getHistory().size(), "the start is recorded as the first frame");

        play.play();
        assertSame(first, data.snapshot, "resuming after pause keeps the original start");
        assertEquals(2, presenter.playingViews);
        assertEquals(1, data.getHistory().size(), "resuming does not record a second start frame");
    }

    @Test
    void stepRunsTheEngineScaledBySimSpeed() {
        data.scene.setSimSpeed(2);
        new StepInteractor(data, presenter, engine).step(0.25);
        assertSame(data.scene, engine.scene);
        assertEquals(0.5, engine.dt, 1e-12);
        assertEquals(1, presenter.lastStep.getBalls().size());
        assertEquals(6, presenter.lastStep.getBalls().get(0).getX(), 1e-12);
        assertEquals(0, presenter.lastStep.getHistoryIndex());
        assertEquals(1, presenter.lastStep.getHistoryLength());
    }

    @Test
    void eachStepAppendsFrameAfterTheStart() {
        new PlayInteractor(data, presenter).play();
        new StepInteractor(data, presenter, engine).step(0.1);
        new StepInteractor(data, presenter, engine).step(0.1);

        assertEquals(3, data.getHistory().size(), "start, plus one frame per step");
        assertEquals(2, presenter.lastStep.getHistoryIndex());
        assertEquals(3, presenter.lastStep.getHistoryLength());
        assertEquals(7, ball.getPosition().getX(), 1e-12);
    }

    @Test
    void rewindRestoresAnOlderFrameAndMovesThePointer() {
        new PlayInteractor(data, presenter).play();
        new StepInteractor(data, presenter, engine).step(0.1);
        new StepInteractor(data, presenter, engine).step(0.1);

        new RewindInteractor(data, presenter).rewind(0);

        assertEquals(5, ball.getPosition().getX(), 1e-12, "the ball goes back to where it started");
        assertEquals(0, presenter.lastRewind.getHistoryIndex());
        assertEquals(3, presenter.lastRewind.getHistoryLength(),
                "rewinding alone keeps the later frames");
    }

    @Test
    void rewindClampsOutOfRangeIndices() {
        new PlayInteractor(data, presenter).play();
        new StepInteractor(data, presenter, engine).step(0.1);
        RewindInteractor rewind = new RewindInteractor(data, presenter);

        rewind.rewind(100);
        assertEquals(6, ball.getPosition().getX(), 1e-12, "clamped to the newest frame");
        assertEquals(1, presenter.lastRewind.getHistoryIndex());

        rewind.rewind(-5);
        assertEquals(5, ball.getPosition().getX(), 1e-12, "clamped to the oldest frame");
        assertEquals(0, presenter.lastRewind.getHistoryIndex());
    }

    @Test
    void rewindDoesNothingWhenNothingWasRecorded() {
        new RewindInteractor(data, presenter).rewind(0);
        assertEquals(5, ball.getPosition().getX(), 1e-12);
        assertNull(presenter.lastRewind);
    }

    @Test
    void steppingAfterRewindDropsTheDiscardedFutureFrames() {
        new PlayInteractor(data, presenter).play();
        new StepInteractor(data, presenter, engine).step(0.1);
        new StepInteractor(data, presenter, engine).step(0.1);
        new RewindInteractor(data, presenter).rewind(0);

        new StepInteractor(data, presenter, engine).step(0.1);

        assertEquals(6, ball.getPosition().getX(), 1e-12,
                "stepping continues from the rewound frame");
        assertEquals(2, data.getHistory().size(),
                "the old future frames are replaced, not kept alongside the new one");
        assertEquals(1, presenter.lastStep.getHistoryIndex());
        assertEquals(2, presenter.lastStep.getHistoryLength());
    }

    @Test
    void stopPutsBallsBackAndForgetsTheStart() {
        new PlayInteractor(data, presenter).play();
        ball.setPosition(new Vector3D(9, 9, 0.5));
        data.scene.addBall(new Ball(new Vector3D(1, 1, 0.5), Vector3D.ZERO, PRESET));

        new StopInteractor(data, presenter).stop();

        assertEquals(1, data.scene.getBalls().size(), "balls dropped after Play are removed");
        assertEquals(5, ball.getPosition().getX(), 1e-12);
        assertNull(data.snapshot);
        assertEquals(5, presenter.lastStop.getBalls().get(0).getX(), 1e-12);
        assertTrue(data.getHistory().isEmpty(), "stop forgets the rewind history too");
        assertEquals(-1, presenter.lastStop.getHistoryIndex());
        assertEquals(0, presenter.lastStop.getHistoryLength());
    }

    @Test
    void rewindingPastDropTakesTheBallOutAndScrubbingForwardPutsTheSameBallBack() {
        new PlayInteractor(data, presenter).play();
        new StepInteractor(data, presenter, engine).step(0.1);
        Ball dropped = new Ball(new Vector3D(2, 2, 0.5), Vector3D.ZERO, PRESET);
        data.scene.addBall(dropped);
        new StepInteractor(data, presenter, engine).step(0.1);
        RewindInteractor rewind = new RewindInteractor(data, presenter);

        rewind.rewind(0);
        assertEquals(List.of(ball), data.scene.getBalls(),
                "the ball dropped later is not there at the start");
        assertEquals(5, ball.getPosition().getX(), 1e-12,
                "the first ball goes back to where it started");
        assertEquals(0, presenter.lastRewind.getHistoryIndex(),
                "the slider position is reported back");
        assertEquals(1, presenter.lastRewind.getBalls().size());

        rewind.rewind(2);
        assertEquals(List.of(ball, dropped), data.scene.getBalls(),
                "the same dropped ball returns");
        assertEquals(3, dropped.getPosition().getX(), 1e-12,
                "at the position recorded after the drop");
        assertEquals(2, presenter.lastRewind.getHistoryIndex());
    }

    @Test
    void rewindingPastRemovalBringsTheBallBack() {
        new PlayInteractor(data, presenter).play();
        new StepInteractor(data, presenter, engine).step(0.1);
        data.scene.removeBall(ball);
        new StepInteractor(data, presenter, engine).step(0.1);

        new RewindInteractor(data, presenter).rewind(1);

        assertEquals(List.of(ball), data.scene.getBalls());
        assertEquals(6, ball.getPosition().getX(), 1e-12);
    }

    @Test
    void stopBringsBackBallsRemovedAfterPlay() {
        new PlayInteractor(data, presenter).play();
        data.scene.removeBall(ball);

        new StopInteractor(data, presenter).stop();

        assertEquals(List.of(ball), data.scene.getBalls());
        assertEquals(5, ball.getPosition().getX(), 1e-12);
    }

    @Test
    void stopWithoutPlayLeavesBallsWhereTheyAre() {
        ball.setPosition(new Vector3D(7, 7, 0.5));
        new StopInteractor(data, presenter).stop();
        assertEquals(7, ball.getPosition().getX(), 1e-12);
        assertEquals(1, presenter.lastStop.getBalls().size());
    }

    @Test
    void setSpeedChangesTheSceneAndReportsIt() {
        SpeedPresenter speeds = new SpeedPresenter();
        new SetSpeedInteractor(data, speeds).setSpeed(2.5);
        assertEquals(2.5, data.scene.getSimSpeed(), 1e-12);
        assertEquals(2.5, speeds.shown, 1e-12);
        assertNull(speeds.error);

        new StepInteractor(data, presenter, engine).step(0.1);
        assertEquals(0.25, engine.dt, 1e-12, "the next step uses the new speed");
    }

    @Test
    void setSpeedAcceptsBothLimits() {
        SpeedPresenter speeds = new SpeedPresenter();
        SetSpeedInteractor interactor = new SetSpeedInteractor(data, speeds);
        interactor.setSpeed(SetSpeedInteractor.MIN_SPEED);
        assertEquals(SetSpeedInteractor.MIN_SPEED, data.scene.getSimSpeed(), 1e-12);
        interactor.setSpeed(SetSpeedInteractor.MAX_SPEED);
        assertEquals(SetSpeedInteractor.MAX_SPEED, data.scene.getSimSpeed(), 1e-12);
        assertNull(speeds.error);
    }

    @Test
    void setSpeedRejectsValuesOutsideTheRange() {
        for (double bad : new double[] {0, 0.2, 4.5, -1, Double.NaN, Double.POSITIVE_INFINITY}) {
            SpeedPresenter speeds = new SpeedPresenter();
            new SetSpeedInteractor(data, speeds).setSpeed(bad);
            assertEquals(1.0, data.scene.getSimSpeed(), 1e-12, "speed unchanged for " + bad);
            assertNotNull(speeds.error, "error shown for " + bad);
            assertTrue(Double.isNaN(speeds.shown), "no success view for " + bad);
        }
    }

    private static final class SpeedPresenter implements SetSpeedOutputBoundary {
        private double shown = Double.NaN;
        private String error;

        @Override
        public void prepareSpeedView(double speed) {
            shown = speed;
        }

        @Override
        public void prepareSpeedFailView(String error) {
            this.error = error;
        }
    }

    private static final class FakeDataAccess implements SimulationDataAccessInterface {
        private Scene scene;
        private SceneSnapshot snapshot;
        private final List<SceneSnapshot> history = new ArrayList<>();
        private int historyIndex = -1;

        @Override
        public Scene getCurrentScene() {
            return scene;
        }

        @Override
        public SceneSnapshot getStartSnapshot() {
            return snapshot;
        }

        @Override
        public void setStartSnapshot(SceneSnapshot snapshot) {
            this.snapshot = snapshot;
        }

        @Override
        public List<SceneSnapshot> getHistory() {
            return List.copyOf(history);
        }

        @Override
        public void recordSnapshot(SceneSnapshot snapshot) {
            while (history.size() > historyIndex + 1) {
                history.remove(history.size() - 1);
            }
            history.add(snapshot);
            historyIndex = history.size() - 1;
        }

        @Override
        public void setHistoryIndex(int index) {
            historyIndex = index;
        }

        @Override
        public void clearHistory() {
            history.clear();
            historyIndex = -1;
        }
    }

    private static final class RecordingPresenter implements SimulationOutputBoundary {
        private int playingViews;
        private SimulationOutputData lastStep;
        private SimulationOutputData lastStop;
        private SimulationOutputData lastRewind;

        @Override
        public void preparePlayingView() {
            playingViews++;
        }

        @Override
        public void prepareStepView(SimulationOutputData output) {
            lastStep = output;
        }

        @Override
        public void prepareStoppedView(SimulationOutputData output) {
            lastStop = output;
        }

        @Override
        public void prepareRewindView(SimulationOutputData output) {
            lastRewind = output;
        }
    }

    /** Moves every ball 1 m along x so the test can see the step reached the output. */
    private static final class RecordingEngine implements PhysicsEngine {
        private Scene scene;
        private double dt;

        @Override
        public void step(Scene scene, double dt) {
            this.scene = scene;
            this.dt = dt;
            for (Ball ball : scene.getBalls()) {
                ball.setPosition(ball.getPosition().add(new Vector3D(1, 0, 0)));
            }
        }
    }
}
