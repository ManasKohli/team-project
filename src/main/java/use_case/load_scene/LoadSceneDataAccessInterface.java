package use_case.load_scene;

import entity.Scene;
import entity.Terrain;
import use_case.scene.SceneFileException;
import use_case.scene.SceneViewData.HeightGrid;

/** What the load-scene use case needs from scene storage. */
public interface LoadSceneDataAccessInterface {
    /**
     * Reads a scene from a file.
     *
     * @throws SceneFileException if the file cannot be read or is not a valid scene.
     */
    Scene load(String filePath) throws SceneFileException;

    /**
     * Converts a terrain into the height grid the view draws.
     *
     * @throws SceneFileException if the terrain cannot be converted.
     */
    HeightGrid getHeightGrid(Terrain terrain) throws SceneFileException;

    /** Makes this the current scene. */
    void replaceCurrentScene(Scene scene);
}
