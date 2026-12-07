package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.InMemorySceneDataAccess;
import entity.Ball;
import entity.Balls;
import entity.Obstacle;
import entity.Scene;
import entity.Terrain;
import interface_adapter.drop_object.DropObjectController;
import interface_adapter.drop_object.DropObjectPresenter;
import interface_adapter.drop_object.DropObjectViewModel;
import interface_adapter.remove_object.RemoveObjectController;
import interface_adapter.remove_object.RemoveObjectPresenter;
import interface_adapter.remove_object.RemoveObjectViewModel;
import interface_adapter.simulation.SimulationState;
import interface_adapter.simulation.SimulationViewModel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import use_case.drop_object.DropObjectInteractor;
import use_case.remove_object.RemoveObjectInteractor;
import use_case.scene.SceneViewData;

class DropObjectPanelTest {
    @Test
    void miniMapShowsBuildingsAndTrees() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            // A 20 m x 20 m street: a building in the middle and a tree near one corner.
            Terrain terrain = new Terrain("Street", 2, new double[11][11], List.of(
                    new Obstacle(Obstacle.Kind.BUILDING, 10, 10, 4, 4, 0, 8),
                    new Obstacle(Obstacle.Kind.TREE, 4, 4, 2, 2, 0, 5)));
            Scene scene = new Scene(terrain);
            InMemorySceneDataAccess scenes = new InMemorySceneDataAccess(scene);
            DropObjectViewModel drop = new DropObjectViewModel();
            SimulationViewModel simulation =
                    new SimulationViewModel(SimulationState.from(SceneViewData.from(scene), ""));
            RemoveObjectViewModel remove = new RemoveObjectViewModel();
            DropObjectPanel panel = new DropObjectPanel(
                    new DropObjectController(new DropObjectInteractor(
                            new Balls(), new DropObjectPresenter(drop, simulation), scenes)), drop,
                    new RemoveObjectController(new RemoveObjectInteractor(
                            new RemoveObjectPresenter(remove, simulation), scenes)), remove);
            panel.setSimulationState(SimulationState.from(SceneViewData.from(scene), ""));
            JPanel map = findControl(panel, JPanel.class, "Drop location");
            map.setSize(201, 201);

            BufferedImage image = new BufferedImage(201, 201, BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = image.createGraphics();
            map.paint(graphics);
            graphics.dispose();

            Color building = new Color(image.getRGB(100, 100));
            assertTrue(Math.abs(building.getRed() - building.getGreen()) < 20
                    && Math.abs(building.getGreen() - building.getBlue()) < 20,
                    "building is grey: " + building);
            Color tree = new Color(image.getRGB(46, 46));
            assertTrue(tree.getGreen() > tree.getRed() + 20 && tree.getGreen() < 120,
                    "tree is dark green: " + tree);
        });
    }

    @Test
    void clickingTheMapDropsTheSelectedBallIntoTheCurrentScene() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Scene empty = new Scene();
            InMemorySceneDataAccess scenes = new InMemorySceneDataAccess(empty);
            SimulationViewModel simulation =
                    new SimulationViewModel(SimulationState.from(SceneViewData.from(empty), ""));
            DropObjectViewModel drop = new DropObjectViewModel();
            DropObjectController controller = new DropObjectController(new DropObjectInteractor(
                    new Balls(), new DropObjectPresenter(drop, simulation), scenes));
            RemoveObjectViewModel remove = new RemoveObjectViewModel();
            DropObjectPanel panel = new DropObjectPanel(controller, drop,
                    new RemoveObjectController(new RemoveObjectInteractor(
                            new RemoveObjectPresenter(remove, simulation), scenes)),
                    remove);
            simulation.setListener((state, camera) -> panel.setSimulationState(state));

            JPanel map = findControl(panel, JPanel.class, "Drop location");
            map.setSize(201, 201);
            JSlider height = findControl(panel, JSlider.class, "Drop height");
            assertFalse(height.isEnabled());
            click(map, MouseEvent.BUTTON1, 100, 100);
            assertTrue(empty.getBalls().isEmpty());

            Terrain terrain =
                    new Terrain("Wide slope", 2, new double[][] {{1, 2, 3, 4}, {2, 3, 4, 5}});
            Scene scene = new Scene(terrain);
            scenes.replaceCurrentScene(scene);
            simulation.setState(SimulationState.from(SceneViewData.from(scene), ""));
            JList<?> presets = findControl(panel, JList.class, null);
            presets.setSelectedValue("Beach ball", true);
            findControl(panel, JSlider.class, "Drop speed").setValue(7);
            assertTrue(height.isEnabled());
            assertEquals(2, height.getValue());
            height.setValue(8);

            click(map, MouseEvent.BUTTON1, 100, 1);
            click(map, MouseEvent.BUTTON3, 100, 100);
            assertTrue(scene.getBalls().isEmpty());

            click(map, MouseEvent.BUTTON1, 100, 100);
            assertEquals(1, scene.getBalls().size());
            Ball ball = scene.getBalls().get(0);
            assertEquals("Beach ball", ball.getPreset().getName());
            assertEquals(-7.0, ball.getVelocity().getZ());
            assertEquals(3.0, ball.getPosition().getX(), 0.05);
            assertEquals(1.0, ball.getPosition().getY(), 0.05);
            double ground = terrain.heightAt(ball.getPosition().getX(), ball.getPosition().getY());
            assertEquals(ground + ball.getPreset().getRadius() + 8,
                    ball.getPosition().getZ(), 1e-9);
            assertEquals(1, simulation.getState().getBalls().size());
            assertTrue(drop.wasLastDropSuccessful());

            click(map, MouseEvent.BUTTON1, 100, 100, 2);
            click(map, MouseEvent.BUTTON1, 100, 100, 3);
            assertEquals(1, scene.getBalls().size(), "a multi-click gesture drops one ball");
            assertEquals(1, simulation.getState().getBalls().size());

            height.setValue(0);
            click(map, MouseEvent.BUTTON1, 100, 100);
            assertEquals(2, scene.getBalls().size(),
                    "a separate click at the same spot drops another ball");
            Ball second = scene.getBalls().get(1);
            assertEquals(ground + second.getPreset().getRadius(),
                    second.getPosition().getZ(), 1e-9);
            assertEquals(8, ball.getPosition().getZ() - second.getPosition().getZ(), 1e-9);
        });
    }

    @Test
    void rightClickingBallRemovesItAndTheClearButtonRemovesTheRest() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Terrain terrain = new Terrain("Flat", 2, new double[11][11]);
            Scene scene = new Scene(terrain);
            InMemorySceneDataAccess scenes = new InMemorySceneDataAccess(scene);
            SimulationViewModel simulation =
                    new SimulationViewModel(SimulationState.from(SceneViewData.from(scene), ""));
            DropObjectViewModel drop = new DropObjectViewModel();
            RemoveObjectViewModel remove = new RemoveObjectViewModel();
            DropObjectPanel panel = new DropObjectPanel(
                    new DropObjectController(new DropObjectInteractor(
                            new Balls(), new DropObjectPresenter(drop, simulation), scenes)),
                    drop,
                    new RemoveObjectController(new RemoveObjectInteractor(
                            new RemoveObjectPresenter(remove, simulation), scenes)),
                    remove);
            simulation.setListener((state, camera) -> panel.setSimulationState(state));
            simulation.setState(SimulationState.from(SceneViewData.from(scene), ""));

            JPanel map = findControl(panel, JPanel.class, "Drop location");
            map.setSize(201, 201);
            JButton clear = findControl(panel, JButton.class, "Clear all balls");
            assertFalse(clear.isEnabled(), "nothing to clear yet");
            final java.awt.Dimension size = panel.getPreferredSize();

            click(map, MouseEvent.BUTTON1, 50, 50);
            click(map, MouseEvent.BUTTON1, 150, 150);
            click(map, MouseEvent.BUTTON1, 150, 50);
            assertEquals(3, scene.getBalls().size());
            assertTrue(clear.isEnabled());

            click(map, MouseEvent.BUTTON3, 100, 150);
            assertEquals(3, scene.getBalls().size(), "right-clicking empty ground removes nothing");
            assertEquals("No ball there", remove.getStatusMessage());
            assertEquals(size, panel.getPreferredSize(),
                    "a new hint message must not resize the panel");

            click(map, MouseEvent.BUTTON3, 150, 150);
            assertEquals(2, scene.getBalls().size());
            assertEquals(2, simulation.getState().getBalls().size());
            assertEquals("Ball removed", remove.getStatusMessage());

            clear.doClick();
            assertTrue(scene.getBalls().isEmpty());
            assertTrue(simulation.getState().getBalls().isEmpty());
            assertFalse(clear.isEnabled());
            assertEquals(size, panel.getPreferredSize());
        });
    }

    private static void click(JPanel map, int button, int x, int y) {
        click(map, button, x, y, 1);
    }

    private static void click(JPanel map, int button, int x, int y, int clickCount) {
        map.dispatchEvent(new MouseEvent(map, MouseEvent.MOUSE_CLICKED, 0, 0, x, y, clickCount,
                false, button));
    }

    private static <T
            extends JComponent> T findControl(Container root, Class<T> type, String name) {
        ArrayDeque<Component> components = new ArrayDeque<>();
        components.add(root);
        while (!components.isEmpty()) {
            Component component = components.remove();
            if (type.isInstance(component)
                    && (name == null
                            || name.equals(component.getAccessibleContext().getAccessibleName()))) {
                return type.cast(component);
            }
            if (component instanceof Container container) {
                Collections.addAll(components, container.getComponents());
            }
        }
        throw new AssertionError("Missing " + type.getSimpleName() + " " + name);
    }
}
