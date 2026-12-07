package data_access;

import entity.Scene;
import entity.SceneSnapshot;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import use_case.drop_object.DropObjectDataAccessInterface;
import use_case.generate_terrain.GenerateTerrainDataAccessInterface;
import use_case.remove_object.RemoveObjectDataAccessInterface;
import use_case.simulation.SimulationDataAccessInterface;

/** The single scene that all use cases in the running app share. */
public final class InMemorySceneDataAccess implements SimulationDataAccessInterface,
        DropObjectDataAccessInterface, RemoveObjectDataAccessInterface,
        GenerateTerrainDataAccessInterface {
    private Scene currentScene;
    private SceneSnapshot startSnapshot;
    private final List<SceneSnapshot> history = new ArrayList<>();
    private int historyIndex = -1;

    /** Creates the store with this scene as the current one. */
    public InMemorySceneDataAccess(Scene initialScene) {
        replaceCurrentScene(initialScene);
    }

    @Override
    public Scene getCurrentScene() {
        return currentScene;
    }

    @Override
    public boolean isInsideTerrain(double x, double y) {
        return currentScene.getTerrain() != null && currentScene.getTerrain().isInside(x, y);
    }

    @Override
    public double getSurfaceHeightAt(double x, double y) {
        if (currentScene.getTerrain() == null || !currentScene.getTerrain().isInside(x, y)) {
            throw new IllegalArgumentException("Position is outside the current terrain");
        }
        return currentScene.getTerrain().surfaceHeightAt(x, y);
    }

    @Override
    public int saveCurrentScene(Scene scene) {
        currentScene = Objects.requireNonNull(scene, "scene");
        if (!history.isEmpty()) {
            recordSnapshot(SceneSnapshot.capture(scene));
        }
        return history.size();
    }

    /** Also forgets the Play snapshot and rewind history, since they belonged to the old scene. */
    @Override
    public void replaceCurrentScene(Scene scene) {
        currentScene = Objects.requireNonNull(scene, "scene");
        startSnapshot = null;
        clearHistory();
    }

    @Override
    public SceneSnapshot getStartSnapshot() {
        return startSnapshot;
    }

    @Override
    public void setStartSnapshot(SceneSnapshot snapshot) {
        startSnapshot = snapshot;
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
