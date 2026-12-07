package use_case.load_scene;

/** Input boundary for loading a scene from a file. */
public interface LoadSceneInputBoundary {
    /** Loads the scene in the chosen file and makes it the current scene. */
    void execute(LoadSceneInputData input);
}
