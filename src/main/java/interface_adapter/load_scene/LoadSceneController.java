package interface_adapter.load_scene;

import java.nio.file.Path;
import use_case.load_scene.LoadSceneInputBoundary;
import use_case.load_scene.LoadSceneInputData;

/** Turns a chosen file into a load-scene request. */
public final class LoadSceneController {
    private final LoadSceneInputBoundary interactor;

    /** Creates a controller that sends requests to this use case. */
    public LoadSceneController(LoadSceneInputBoundary interactor) {
        this.interactor = interactor;
    }

    /** Loads the scene in this file. */
    public void execute(Path path) {
        Path name = path.getFileName();
        interactor.execute(new LoadSceneInputData(path.toString(),
                name == null ? "" : name.toString()));
    }
}
