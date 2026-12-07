package use_case.save_scene;

/** Input boundary for saving the scene to a file. */
public interface SaveSceneInputBoundary {
    /** Saves the current scene to the chosen file, asking first before replacing one. */
    void execute(SaveSceneInputData input);
}
