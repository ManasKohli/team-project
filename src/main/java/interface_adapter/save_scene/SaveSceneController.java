package interface_adapter.save_scene;

import java.nio.file.Path;
import use_case.save_scene.SaveSceneInputBoundary;
import use_case.save_scene.SaveSceneInputData;

/** Turns a chosen file into a save-scene request. */
public final class SaveSceneController {
    private final SaveSceneInputBoundary interactor;

    /** Creates a controller that sends requests to this use case. */
    public SaveSceneController(SaveSceneInputBoundary interactor) {
        this.interactor = interactor;
    }

    /** Saves the scene to this file, asking the user first if it already exists. */
    public void execute(Path path) {
        execute(path, false);
    }

    /**
     * Saves the scene to this file, replacing an existing one only when {@code overwrite} is true.
     */
    public void execute(Path path, boolean overwrite) {
        Path name = path.getFileName();
        interactor.execute(new SaveSceneInputData(path.toString(),
                name == null ? "" : name.toString(), overwrite));
    }
}
