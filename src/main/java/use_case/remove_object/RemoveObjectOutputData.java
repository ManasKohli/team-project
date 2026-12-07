package use_case.remove_object;

import use_case.scene.SceneViewData;

public final class RemoveObjectOutputData {

    private final int removedCount;
    private final SceneViewData scene;

    public RemoveObjectOutputData(int removedCount, SceneViewData scene) {
        this.removedCount = removedCount;
        this.scene = scene;
    }

    public int getRemovedCount() {
        return removedCount;
    }

    public SceneViewData getScene() {
        return scene;
    }
}
