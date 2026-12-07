package use_case.load_scene;

/** Output boundary for loading a scene. */
public interface LoadSceneOutputBoundary {
    /** Shows the loaded scene. */
    void prepareSuccessView(LoadSceneOutputData output);

    /** Reports why the file could not be loaded. */
    void prepareFailView(String error);
}
