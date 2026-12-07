package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.SceneTerrainMapper;
import entity.Obstacle;
import entity.Scene;
import entity.Terrain;
import interface_adapter.simulation.CameraPose;
import interface_adapter.simulation.ScenePresenter;
import interface_adapter.simulation.SimulationState;
import interface_adapter.simulation.SimulationViewModel;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import use_case.scene.SceneViewData;

class CameraTest {
    private static final double TOLERANCE = 1e-9;

    @Test
    void yawAndPitchRotateTheProjectionAroundSeparateAxes() {
        Camera.Point front = new Camera(0, 0).project(2, 3, 4);
        assertEquals(2, front.x, TOLERANCE);
        assertEquals(-4, front.y, TOLERANCE);
        assertEquals(3, front.depth, TOLERANCE);

        Camera.Point side = new Camera(Math.PI / 2, 0).project(2, 3, 4);
        assertEquals(-3, side.x, TOLERANCE);
        assertEquals(-4, side.y, TOLERANCE);
        assertEquals(2, side.depth, TOLERANCE);

        Camera.Point top = new Camera(0, Math.PI / 2).project(2, 3, 4);
        assertEquals(2, top.x, TOLERANCE);
        assertEquals(3, top.y, TOLERANCE);
        assertEquals(4, top.depth, TOLERANCE);
    }

    @Test
    void fullTurnsKeepTheHeadingAndPitchStopsAtEachPole() {
        CameraPose start = new CameraPose();
        CameraPose top = start.orbit(4 * Math.PI, 10);
        assertEquals(start.yaw, top.yaw, TOLERANCE);
        assertEquals(Math.PI / 2, top.pitch, TOLERANCE);
        assertEquals(-Math.PI / 2, top.orbit(0, -10).pitch, TOLERANCE);
        assertEquals(top.pitch - 0.1, top.orbit(0, -0.1).pitch, TOLERANCE);
    }

    @Test
    void swingOrbitGesturesUpdateTheCameraAndRedrawPitchChanges() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Terrain terrain = new Terrain("Flat terrain", 1, new double[3][3]);
            SceneViewData scene = SceneViewData.from(new Scene(terrain),
                    new SceneTerrainMapper().toHeightGrid(terrain));
            SimulationViewModel model = new SimulationViewModel(SimulationState.from(scene, ""));
            TerrainView3D canvas = new TerrainView3D(new ScenePresenter(model));
            canvas.setSize(300, 240);
            model.setListener(canvas::display);
            CameraPose start = model.getCamera();

            drag(canvas, MouseEvent.BUTTON2, 0, 20, 0);
            CameraPose side = model.getCamera();
            assertEquals(start.yaw - 0.2, side.yaw, TOLERANCE);
            assertEquals(start.pitch, side.pitch, TOLERANCE);
            final int[] beforePitch = pixels(canvas);

            drag(canvas, MouseEvent.BUTTON2, 0, 0, 20);
            assertEquals(side.yaw, model.getCamera().yaw, TOLERANCE);
            assertEquals(start.pitch + 0.2, model.getCamera().pitch, TOLERANCE);
            assertFalse(Arrays.equals(beforePitch, pixels(canvas)),
                    "Vertical drag redraws the projected plane");

            drag(canvas, MouseEvent.BUTTON1, InputEvent.ALT_DOWN_MASK, -20, -20);
            assertEquals(start.yaw, model.getCamera().yaw, TOLERANCE);
            assertEquals(start.pitch, model.getCamera().pitch, TOLERANCE);

            drag(canvas, MouseEvent.BUTTON1, 0, 20, 20);
            assertEquals(start.yaw - 0.2, model.getCamera().yaw, TOLERANCE,
                    "plain left-drag orbits");
            assertEquals(start.pitch + 0.2, model.getCamera().pitch, TOLERANCE);
            drag(canvas, MouseEvent.BUTTON1, 0, -20, -20);
            assertEquals(start.yaw, model.getCamera().yaw, TOLERANCE);
            assertEquals(start.pitch, model.getCamera().pitch, TOLERANCE);

            final CameraPose released = model.getCamera();
            mouse(canvas, MouseEvent.MOUSE_DRAGGED, MouseEvent.NOBUTTON, 0, 50, 60);
            drag(canvas, MouseEvent.BUTTON1, InputEvent.CTRL_DOWN_MASK, 20, 20);
            drag(canvas, MouseEvent.BUTTON3, 0, 20, 20);
            drag(canvas, MouseEvent.BUTTON2, InputEvent.SHIFT_DOWN_MASK, 20, 20);
            assertSame(released, model.getCamera());
            for (char key : "wasdqeWASDQE".toCharArray()) {
                assertNull(canvas.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                        .get(KeyStroke.getKeyStroke(key)));
            }
        });
    }

    @Test
    void fractionalWheelInputZoomsAroundTheTerrainCenterOnBothPlatforms() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            checkWheelZoom(false, 0.5); // Windows wheel down
            checkWheelZoom(true, -0.5); // macOS reports the opposite sign for this gesture
        });
    }

    private static void checkWheelZoom(boolean onMac, double zoomInRotation) {
        Terrain terrain = new Terrain("Plane", 1, new double[3][3]);
        SimulationState state = SimulationState.from(SceneViewData.from(new Scene(terrain)), "");
        SimulationViewModel model = new SimulationViewModel(state);
        TerrainView3D canvas = new TerrainView3D(new ScenePresenter(model), onMac);
        canvas.setSize(300, 240);
        model.setListener(canvas::display);
        CameraPose initial = model.getCamera();
        final Rectangle originalBounds = terrainBounds(canvas);

        wheel(canvas, zoomInRotation);
        CameraPose closer = model.getCamera();
        assertTrue(closer.zoom > initial.zoom);
        assertEquals(initial.yaw, closer.yaw, TOLERANCE);
        assertEquals(initial.pitch, closer.pitch, TOLERANCE);
        Rectangle larger = terrainBounds(canvas);
        assertTrue(larger.width > originalBounds.width);
        assertTrue(larger.height > originalBounds.height);
        assertEquals(canvas.getWidth() / 2.0, larger.getCenterX(), 1);
        assertEquals(canvas.getHeight() / 2.0, larger.getCenterY(), 1);

        drag(canvas, MouseEvent.BUTTON2, 0, 10, 5);
        assertEquals(closer.zoom, model.getCamera().zoom, TOLERANCE);
        wheel(canvas, -zoomInRotation);
        assertEquals(initial.zoom, model.getCamera().zoom, TOLERANCE);
        wheel(canvas, -zoomInRotation);
        assertTrue(model.getCamera().zoom < initial.zoom);

        wheel(canvas, 100_000 * zoomInRotation);
        double maximum = model.getCamera().zoom;
        assertTrue(Double.isFinite(maximum) && maximum > closer.zoom);
        wheel(canvas, zoomInRotation);
        assertEquals(maximum, model.getCamera().zoom);
        wheel(canvas, -100_000 * zoomInRotation);
        double minimum = model.getCamera().zoom;
        assertTrue(minimum > 0 && minimum < initial.zoom);
        wheel(canvas, -zoomInRotation);
        assertEquals(minimum, model.getCamera().zoom);
    }

    private static void wheel(TerrainView3D canvas, double rotation) {
        canvas.dispatchEvent(new MouseWheelEvent(canvas, MouseEvent.MOUSE_WHEEL, 0L, 0,
                20, 30, 20, 30, 0, false, MouseWheelEvent.WHEEL_UNIT_SCROLL,
                1, (int) rotation, rotation));
    }

    private static Rectangle terrainBounds(TerrainView3D canvas) {
        int[] image = pixels(canvas);
        int background = canvas.getBackground().getRGB();
        // Skip the rounded frame around the edge; only the sky inside it counts as background.
        int frame = TerrainView3D.FRAME_MARGIN + TerrainView3D.FRAME_ARC / 2;
        Rectangle bounds = new Rectangle(0, 0, -1, -1);
        for (int i = 0; i < image.length; i++) {
            int x = i % canvas.getWidth();
            int y = i / canvas.getWidth();
            boolean inFrame = x < frame || y < frame
                    || x >= canvas.getWidth() - frame || y >= canvas.getHeight() - frame;
            if (!inFrame && image[i] != background) {
                bounds.add(x, y);
            }
        }
        return bounds;
    }

    private static void drag(TerrainView3D canvas, int button, int modifiers, int dx, int dy) {
        int held = modifiers | InputEvent.getMaskForButton(button);
        mouse(canvas, MouseEvent.MOUSE_PRESSED, button, held, 40, 40);
        mouse(canvas, MouseEvent.MOUSE_DRAGGED, MouseEvent.NOBUTTON, held, 40 + dx, 40 + dy);
        mouse(canvas, MouseEvent.MOUSE_RELEASED, button, modifiers, 40 + dx, 40 + dy);
    }

    private static void mouse(TerrainView3D canvas, int type, int button, int modifiers,
            int x, int y) {
        canvas.dispatchEvent(new MouseEvent(canvas, type, 0L, modifiers, x, y, 0, false, button));
    }

    @Test
    void onlyFacesPointingAtTheViewerAreVisible() {
        Camera front = new Camera(0, 0);
        assertTrue(front.facesViewer(0, 1, 0));
        assertFalse(front.facesViewer(0, -1, 0));
        assertFalse(front.facesViewer(1, 0, 0));

        Camera above = new Camera(0, Math.PI / 2);
        assertTrue(above.facesViewer(0, 0, 1));
        assertFalse(above.facesViewer(0, 0, -1));
    }

    @Test
    void buildingsAndTreesAreDrawn() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            int[] empty = render(List.of());
            int[] building =
                    render(List.of(new Obstacle(Obstacle.Kind.BUILDING, 10, 10, 4, 4, 0, 8)));
            int[] tree = render(List.of(new Obstacle(Obstacle.Kind.TREE, 10, 10, 4, 4, 0, 8)));
            assertTrue(changed(empty, building) > 500, "the building covers part of the view");
            assertTrue(changed(empty, tree) > 200, "the tree covers part of the view");
            assertFalse(Arrays.equals(building, tree), "buildings and trees look different");
        });
    }

    private static int[] render(List<Obstacle> obstacles) {
        Terrain terrain = new Terrain("Street", 2, new double[11][11], obstacles);
        SimulationViewModel model = new SimulationViewModel(
                SimulationState.from(SceneViewData.from(new Scene(terrain)), ""));
        TerrainView3D canvas = new TerrainView3D(new ScenePresenter(model));
        canvas.setSize(300, 240);
        model.setListener(canvas::display);
        return pixels(canvas);
    }

    private static int changed(int[] before, int[] after) {
        int count = 0;
        for (int i = 0; i < before.length; i++) {
            if (before[i] != after[i]) {
                count++;
            }
        }
        return count;
    }

    private static int[] pixels(TerrainView3D canvas) {
        int width = canvas.getWidth();
        int height = canvas.getHeight();
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            canvas.paint(graphics);
        } finally {
            graphics.dispose();
        }
        return image.getRGB(0, 0, width, height, null, 0, width);
    }
}
