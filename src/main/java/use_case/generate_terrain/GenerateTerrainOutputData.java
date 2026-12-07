package use_case.generate_terrain;

import use_case.scene.SceneViewData;

/** The new scene, as plain display values. */
public final class GenerateTerrainOutputData {
    private final SceneViewData scene;

    /** Creates the output for the new scene. */
    public GenerateTerrainOutputData(SceneViewData scene) {
        this.scene = scene;
    }

    public SceneViewData getScene() {
        return scene;
    }
}