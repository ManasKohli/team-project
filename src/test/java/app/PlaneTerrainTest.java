package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.FileSceneDataAccess;
import data_access.InMemorySceneDataAccess;
import data_access.SceneTerrainMapper;
import entity.Ball;
import entity.Balls;
import entity.Scene;
import entity.SimplePhysicsEngine;
import entity.Vector3D;
import interface_adapter.drop_object.DropObjectController;
import interface_adapter.drop_object.DropObjectPresenter;
import interface_adapter.drop_object.DropObjectViewModel;
import interface_adapter.load_scene.LoadSceneController;
import interface_adapter.remove_object.RemoveObjectController;
import interface_adapter.remove_object.RemoveObjectPresenter;
import interface_adapter.remove_object.RemoveObjectViewModel;
import interface_adapter.save_scene.SaveSceneController;
import interface_adapter.simulation.CameraPose;
import interface_adapter.simulation.ScenePresenter;
import interface_adapter.simulation.SceneView;
import interface_adapter.simulation.SimulationController;
import interface_adapter.simulation.SimulationState;
import interface_adapter.simulation.SimulationViewModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.drop_object.DropObjectInteractor;
import use_case.load_scene.LoadSceneInteractor;
import use_case.remove_object.RemoveObjectInteractor;
import use_case.save_scene.SaveSceneInteractor;
import use_case.scene.SceneViewData;
import use_case.simulation.PlayInteractor;
import use_case.simulation.RewindInteractor;
import use_case.simulation.SetGravityInteractor;
import use_case.simulation.SetSpeedInteractor;
import use_case.simulation.StepInteractor;
import use_case.simulation.StopInteractor;

class PlaneTerrainTest {
    @TempDir
    Path directory;
    private Scene initialScene;
    private FileSceneDataAccess files;
    private ScenePresenter presenter;
    private DropObjectController drops;
    private RemoveObjectController removals;
    private final TestView view = new TestView();

    @BeforeEach
    void openFlatPreview() {
        SceneTerrainMapper mapper = new SceneTerrainMapper();
        initialScene = Main.flatPreviewScene();
        InMemorySceneDataAccess scenes = new InMemorySceneDataAccess(initialScene);
        files = new FileSceneDataAccess(scenes, mapper);
        SceneViewData data =
                SceneViewData.from(initialScene, mapper.toHeightGrid(initialScene.getTerrain()));
        SimulationViewModel model = new SimulationViewModel(SimulationState.from(data, ""));
        presenter = new ScenePresenter(model);
        drops = new DropObjectController(new DropObjectInteractor(new Balls(),
                new DropObjectPresenter(new DropObjectViewModel(), model), scenes));
        removals = new RemoveObjectController(new RemoveObjectInteractor(
                new RemoveObjectPresenter(new RemoveObjectViewModel(), model), scenes));
        SimulationController simulation = new SimulationController(
                new PlayInteractor(scenes, presenter),
                new StepInteractor(scenes, presenter, new SimplePhysicsEngine()),
                new StopInteractor(scenes, presenter), new SetSpeedInteractor(scenes, presenter),
                new SetGravityInteractor(scenes, presenter),
                new RewindInteractor(scenes, presenter));
        presenter.start(view, new SaveSceneController(new SaveSceneInteractor(files, presenter)),
                new LoadSceneController(new LoadSceneInteractor(files, presenter)), simulation);
    }

    @Test
    void playPauseAndStopDriveTheClockAndBalls() {
        presenter.orbitCamera(10, -5);
        final CameraPose camera = view.camera;
        // Give the ball a push so it visibly moves on the flat plane.
        initialScene.getBalls().get(0).setVelocity(new Vector3D(3, 0, 0));

        presenter.clockTicked(0.1);
        assertEquals(15.0, view.state.getBalls().get(0).x, "ticks before Play are ignored");

        presenter.playRequested();
        assertTrue(view.clockRunning);
        assertEquals("Playing", view.state.getStatusText());
        presenter.clockTicked(0.5);
        assertTrue(view.state.getBalls().get(0).x > 15.0);
        assertSame(camera, view.camera, "moving balls does not re-centre the camera");

        presenter.pauseRequested();
        assertFalse(view.clockRunning);
        assertEquals("Paused", view.state.getStatusText());
        double pausedX = view.state.getBalls().get(0).x;
        presenter.clockTicked(0.5);
        assertEquals(pausedX, view.state.getBalls().get(0).x);

        presenter.playRequested();
        presenter.clockTicked(0.5);
        presenter.stopRequested();
        assertFalse(view.clockRunning);
        assertEquals("Stopped", view.state.getStatusText());
        assertPlaneWithBall(view.state);
    }

    @Test
    void droppingAfterRewindStartsNewHistoryFromTheSelectedFrame() {
        final Ball original = initialScene.getBalls().getFirst();
        presenter.playRequested();
        drops.execute(1, 4, 4, 0);
        drops.execute(2, 8, 8, 0);
        presenter.clockTicked(0.1);
        presenter.clockTicked(0.1);
        final int oldEnd = view.state.getHistoryIndex();

        presenter.rewindRequested(0);
        assertEquals(List.of(original), initialScene.getBalls());
        drops.execute(2, 6, 6, 0);
        final Ball newDrop = initialScene.getBalls().get(1);
        assertEquals(1, view.state.getHistoryIndex(), "the slider moves to the drop immediately");
        assertEquals(2, view.state.getHistoryLength());

        presenter.rewindRequested(0);
        assertEquals(List.of(original), initialScene.getBalls());
        presenter.rewindRequested(oldEnd);
        assertEquals(List.of(original, newDrop), initialScene.getBalls());
        presenter.playRequested();
        presenter.clockTicked(0.1);
        assertEquals(List.of(original, newDrop), initialScene.getBalls());
        presenter.stopRequested();
        assertEquals(List.of(original), initialScene.getBalls());
    }

    @Test
    void removingAfterRewindKeepsTheRemovedBallOutOfTheNewFuture() {
        final Ball original = initialScene.getBalls().getFirst();
        presenter.playRequested();
        drops.execute(1, 4, 4, 0);
        presenter.clockTicked(0.1);
        presenter.clockTicked(0.1);
        int oldLength = view.state.getHistoryLength();
        presenter.rewindRequested(1);

        removals.removeAt(0, 0, 0);
        assertEquals(oldLength, view.state.getHistoryLength(),
                "a missed removal preserves the future");
        removals.removeAt(4, 4, 0);
        assertEquals(List.of(original), initialScene.getBalls());
        presenter.rewindRequested(oldLength - 1);
        presenter.playRequested();
        presenter.clockTicked(0.1);
        assertEquals(List.of(original), initialScene.getBalls());
        assertEquals(1, view.state.getBalls().size());
    }

    @Test
    void loadingStopsTheClock() throws Exception {
        view.savePath = directory.resolve("plane.json");
        presenter.saveRequested();
        presenter.playRequested();
        view.loadPath = view.savePath;
        presenter.loadRequested();
        assertFalse(view.clockRunning);
        assertPlaneWithBall(view.state);
    }

    @Test
    void speedChangesReachTheDisplayAndSurviveSaveAndLoad() {
        assertEquals(1.0, view.state.getSimSpeed());
        presenter.speedRequested(2.0);
        assertEquals(2.0, view.state.getSimSpeed());
        assertEquals(2.0, initialScene.getSimSpeed());

        presenter.speedRequested(10.0);
        assertEquals(2.0, view.state.getSimSpeed(), "a rejected speed keeps the old one");
        assertTrue(view.state.getStatusText().startsWith("Speed must be"));

        view.savePath = directory.resolve("fast.json");
        presenter.saveRequested();
        presenter.speedRequested(0.5);
        view.loadPath = view.savePath;
        presenter.loadRequested();
        assertEquals(2.0, view.state.getSimSpeed(), "the loaded scene brings back its speed");
    }

    @Test
    void changingGravityDuringPlayAcceleratesEveryAirborneBallFromItsCurrentVelocity() {
        Ball first = initialScene.getBalls().getFirst();
        first.setPosition(new Vector3D(3, 3, 20));
        Ball second = new Ball(new Vector3D(8, 8, 15), new Vector3D(0, 0, -2), first.getPreset());
        initialScene.addBall(second);

        presenter.playRequested();
        presenter.gravityRequested(10);
        presenter.clockTicked(0.1);
        assertEquals(-1, first.getVelocity().getZ(), 1e-9);
        assertEquals(-3, second.getVelocity().getZ(), 1e-9);

        presenter.gravityRequested(0);
        presenter.clockTicked(0.1);
        assertEquals(-1, first.getVelocity().getZ(), 1e-9);
        assertEquals(-3, second.getVelocity().getZ(), 1e-9);
        assertTrue(view.clockRunning);
    }

    @Test
    void loadedSceneRestoresItsGravityAndInvalidRequestsPreserveIt() {
        presenter.gravityRequested(1.62);
        view.savePath = directory.resolve("moon.json");
        presenter.saveRequested();
        presenter.gravityRequested(25);
        view.loadPath = view.savePath;
        presenter.loadRequested();
        assertEquals(1.62, view.state.getGravity());
        for (double invalid : new double[] {-1, 26, Double.NaN}) {
            presenter.gravityRequested(invalid);
            assertEquals(1.62, files.getCurrentScene().getGravity());
            assertEquals(1.62, view.state.getGravity());
        }
    }

    @Test
    void draggingGravityChangesTheActiveSceneBeforeRelease() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Scene scene = Main.flatPreviewScene();
            JPanel preview = Main.createPreview(scene);
            JPanel controls = (JPanel) ((BorderLayout) preview.getLayout())
                    .getLayoutComponent(BorderLayout.SOUTH);
            JSlider gravity = allComponents(controls).stream()
                    .filter(JSlider.class::isInstance).map(JSlider.class::cast)
                    .filter(slider -> "Gravity".equals(
                            slider.getAccessibleContext().getAccessibleName()))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("Missing global gravity slider"));
            assertEquals(9.81, scene.getGravity());
            gravity.setValueIsAdjusting(true);
            gravity.setValue(gravity.getMaximum());
            assertEquals(25.0, scene.getGravity());
            gravity.setValue(gravity.getMinimum());
            assertEquals(0.0, scene.getGravity());
            gravity.setValueIsAdjusting(false);
        });
    }

    /** Every component inside the container, however deeply nested. */
    private static List<Component> allComponents(Container container) {
        List<Component> found = new ArrayList<>();
        for (Component component : container.getComponents()) {
            found.add(component);
            if (component instanceof Container nested) {
                found.addAll(allComponents(nested));
            }
        }
        return found;
    }

    @Test
    void swingPreviewDrawsThePlaneAndItsBall() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JPanel screen = Main.createPreview(Main.flatPreviewScene());
            BorderLayout layout = (BorderLayout) screen.getLayout();
            JPanel canvas = (JPanel) layout.getLayoutComponent(BorderLayout.CENTER);
            int width = 360;
            int height = 260;
            canvas.setSize(width, height);
            BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = image.createGraphics();
            try {
                canvas.paint(graphics);
            } finally {
                graphics.dispose();
            }

            int sky = image.getRGB(0, 0);
            int leftGround = image.getRGB(width / 3, height / 2);
            int rightGround = image.getRGB(2 * width / 3, height / 2);
            int ball = image.getRGB(width / 2, height / 2 - height / 32);
            assertEquals(leftGround, rightGround, "Both sides of the plane have the same shading");
            assertNotEquals(sky, leftGround, "The plane is visible");
            assertNotEquals(sky, ball);
            assertNotEquals(leftGround, ball, "The centered ball is visible against the plane");
        });
    }

    @Test
    void flatPreviewAndBallRoundTripThroughThePresenterAndJsonStore() {
        assertEquals("Flat terrain", view.state.getStatusText());
        assertPlaneWithBall(view.state);
        view.savePath = directory.resolve("plane");
        presenter.saveRequested();
        Path file = directory.resolve("plane.json");
        assertTrue(Files.isRegularFile(file));
        assertEquals("Saved plane.json", view.state.getStatusText());

        CameraPose initial = view.camera;
        presenter.orbitCamera(12, 9);
        CameraPose turned = view.camera;
        assertNotEquals(initial.yaw, turned.yaw);
        assertNotEquals(initial.pitch, turned.pitch);
        view.loadPath = file;
        presenter.loadRequested();

        assertNotSame(initialScene, files.getCurrentScene());
        assertEquals("Loaded plane.json", view.state.getStatusText());
        assertPlaneWithBall(view.state);
        assertEquals(turned.yaw, view.camera.yaw);
        assertEquals(turned.pitch, view.camera.pitch);
    }

    @Test
    void cancellingAndFailedLoadsPreserveThePlane() {
        presenter.orbitCamera(8, -12);
        final CameraPose camera = view.camera;
        SimulationState original = view.state;
        presenter.saveRequested();
        presenter.loadRequested();
        assertSame(original, view.state);

        view.loadPath = directory.resolve("missing.json");
        presenter.loadRequested();
        assertSame(initialScene, files.getCurrentScene());
        assertSame(camera, view.camera);
        assertEquals("The scene file could not be found.", view.state.getStatusText());
        assertPlaneWithBall(view.state);
    }

    @Test
    void presenterAsksTheViewBeforeReplacingFile() throws Exception {
        view.savePath = directory.resolve("plane.json");
        Files.writeString(view.savePath, "original contents");
        presenter.saveRequested();
        assertEquals("plane.json", view.confirmedName);
        assertEquals("original contents", Files.readString(view.savePath));

        view.allowOverwrite = true;
        presenter.saveRequested();
        assertEquals("Saved plane.json", view.state.getStatusText());
        view.loadPath = view.savePath;
        presenter.loadRequested();
        assertEquals("Loaded plane.json", view.state.getStatusText());
        assertPlaneWithBall(view.state);
    }

    private static void assertPlaneWithBall(SimulationState state) {
        assertEquals(16, state.getRows());
        assertEquals(16, state.getCols());
        assertEquals(2.0, state.getCellSize());
        for (int row = 0; row < state.getRows(); row++) {
            for (int col = 0; col < state.getCols(); col++) {
                assertEquals(0.0, state.getHeight(row, col));
            }
        }
        assertEquals(1, state.getBalls().size());
        SimulationState.Ball ball = state.getBalls().get(0);
        assertEquals(15.0, ball.x);
        assertEquals(15.0, ball.y);
        assertEquals(0.0, ball.z - ball.radius);
    }

    private static final class TestView implements SceneView {
        private Path savePath;
        private Path loadPath;
        private String confirmedName;
        private boolean allowOverwrite;
        private SimulationState state;
        private CameraPose camera;
        private boolean clockRunning;

        @Override
        public void startClock() {
            clockRunning = true;
        }

        @Override
        public void stopClock() {
            clockRunning = false;
        }

        @Override
        public Path chooseSaveFile() {
            return savePath;
        }

        @Override
        public Path chooseLoadFile() {
            return loadPath;
        }

        @Override
        public boolean confirmOverwrite(String fileName) {
            confirmedName = fileName;
            return allowOverwrite;
        }

        @Override
        public void display(SimulationState state, CameraPose camera) {
            this.state = state;
            this.camera = camera;
        }
    }
}
