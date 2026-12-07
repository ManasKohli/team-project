package use_case.load_scene;

import use_case.scene.SceneViewData;

/** The loaded scene and the name of the file it came from. */
public final class LoadSceneOutputData {
    private final String fileName;
    private final SceneViewData scene;

    /** Creates the output. */
    public LoadSceneOutputData(String fileName, SceneViewData scene) {
        this.fileName = fileName;
        this.scene = scene;
    }

    public String getFileName() {
        return fileName;
    }

    public SceneViewData getScene() {
        return scene;
    }
}
