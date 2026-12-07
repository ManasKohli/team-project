package app;

import data_access.SceneTerrainMapper;
import entity.Ball;
import entity.ObjectPreset;
import entity.SampleTerrains;
import entity.Scene;
import entity.Terrain;
import entity.Vector3D;
import java.awt.BorderLayout;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import view.ScenePanel;
import view.ThemeMenu;

/** Starts the Terrain Physics Simulator window. */
public final class Main {
    private Main() {
    }

    /** Opens the main window on the Swing thread. */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            installLookAndFeel();
            JFrame window = new JFrame("Terrain Physics Simulator");
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            JMenuBar menuBar = menuBar();
            window.setJMenuBar(menuBar);
            window.setContentPane(testingGrounds(menuBar));
            window.pack();
            window.setLocationRelativeTo(null);
            window.setVisible(true);
        });
    }

    /**
     * Must run before any Swing component is created. Uses the theme picked last time,
     * and falls back to the default look if FlatLaf can't start.
     */
    private static void installLookAndFeel() {
        UIManager.put("Button.arc", 10);
        UIManager.put("Component.arc", 10);
        UIManager.put("TextComponent.arc", 8);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.width", 12);
        UIManager.put("Slider.trackWidth", 4);
        UIManager.put("Component.focusWidth", 1);
        ThemeMenu.install(ThemeMenu.savedTheme());
    }

    /**
     * The menu bar with only "View"; {@link #showScene} puts each scene's "File" menu in front of
     * it.
     */
    private static JMenuBar menuBar() {
        JMenu view = new JMenu("View");
        view.add(ThemeMenu.create());
        JMenuBar bar = new JMenuBar();
        bar.add(view);
        return bar;
    }

    static Map<String, Supplier<Scene>> sampleScenes() {
        Map<String, Supplier<Scene>> scenes = new LinkedHashMap<>();
        // The first entry is the scene the app opens on.
        scenes.put("Town", Main::townPreviewScene);
        scenes.put("Rolling hills", Main::hillsPreviewScene);
        scenes.put("Simple city", Main::cityPreviewScene);
        scenes.put("Flat (debug)", Main::flatPreviewScene);
        return scenes;
    }

    static JPanel testingGrounds(JMenuBar menuBar) {
        Map<String, Supplier<Scene>> scenes = sampleScenes();
        JPanel center = new JPanel(new BorderLayout());
        JComboBox<String> picker = new JComboBox<>(scenes.keySet().toArray(new String[0]));
        picker.addActionListener(event -> showScene(
                createPreview(scenes.get(picker.getSelectedItem()).get()),
                picker, center, menuBar));

        String first = scenes.keySet().iterator().next();
        showScene(createPreview(scenes.get(first).get()), picker, center, menuBar);
        return center;
    }

    /**
     * Shows the scene in the center, moves the template picker into its left panel, and makes its
     * File menu the first menu in the bar, so Save and Load act on the scene on screen.
     */
    private static void showScene(ScenePanel scene, JComboBox<String> picker, JPanel center,
            JMenuBar menuBar) {
        scene.showTemplatePicker(picker);
        center.removeAll();
        center.add(scene, BorderLayout.CENTER);
        center.revalidate();
        center.repaint();

        if (menuBar.getMenuCount() > 1) {
            menuBar.remove(0);
        }
        menuBar.add(scene.fileMenu(), 0);
        menuBar.revalidate();
        menuBar.repaint();
    }

    static ScenePanel createPreview(Scene scene) {
        return new AppBuilder(scene, new SceneTerrainMapper())
                .addSimulationView()
                .addSkyboxUseCase()
                .addSaveSceneUseCase()
                .addSimulationControlUseCases()
                .addGenerateTerrainUseCase()
                .build();
    }

    static Scene hillsPreviewScene() {
        Terrain terrain = SampleTerrains.hills();
        Scene scene = new Scene(terrain);
        ObjectPreset preset = new ObjectPreset("Bowling ball", 1.4, 6, 0.28, 0.4, 0xb64732);
        // On the east side of the first hill, so it rolls down toward the valley when it is played
        double x = 36;
        double y = 32;
        scene.addBall(new Ball(new Vector3D(x, y, terrain.heightAt(x, y) + preset.getRadius()),
                Vector3D.ZERO, preset));
        return scene;
    }

    static Scene cityPreviewScene() {
        Terrain terrain = SampleTerrains.city();
        Scene scene = new Scene(terrain);
        ObjectPreset preset = new ObjectPreset("Bowling ball", 1.4, 6, 0.28, 0.4, 0xb64732);
        // On a flat street between blocks,so play just drops it in place
        double x = 28;
        double y = 28;
        scene.addBall(new Ball(new Vector3D(x, y, terrain.heightAt(x, y) + preset.getRadius()),
                Vector3D.ZERO, preset));
        return scene;
    }

    static Scene townPreviewScene() {
        Terrain terrain = SampleTerrains.town();
        Scene scene = new Scene(terrain);
        ObjectPreset preset = new ObjectPreset("Bowling ball", 1.4, 6, 0.28, 0.4, 0xb64732);
        // On the east side of the west hill, so it rolls down toward the valley when a client
        // plays.
        double x = 36;
        double y = 28;
        scene.addBall(new Ball(new Vector3D(x, y, terrain.heightAt(x, y) + preset.getRadius()),
                Vector3D.ZERO, preset));
        return scene;
    }

    static Scene flatPreviewScene() {
        Terrain terrain = new Terrain("Flat terrain", 2.0, new double[16][16]);
        Scene scene = new Scene(terrain);
        ObjectPreset preset = new ObjectPreset("Bowling ball", 1.4, 6, 0.28, 0.4, 0xb64732);
        double centerX = terrain.width() / 2;
        double centerY = terrain.depth() / 2;
        Vector3D position = new Vector3D(centerX, centerY, preset.getRadius());
        scene.addBall(new Ball(position, Vector3D.ZERO, preset));
        return scene;
    }
}
