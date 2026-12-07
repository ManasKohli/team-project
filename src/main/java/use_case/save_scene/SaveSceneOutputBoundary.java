package use_case.save_scene;

/** Output boundary for saving a scene. */
public interface SaveSceneOutputBoundary {
    /** Reports that the scene was saved. */
    void prepareSuccessView(SaveSceneOutputData output);

    /** Asks the user whether to replace the existing file. */
    void prepareOverwriteView(SaveSceneOutputData output);

    /** Reports why the scene could not be saved. */
    void prepareFailView(String error);
}
