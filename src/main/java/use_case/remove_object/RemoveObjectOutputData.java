package use_case.remove_object;

import use_case.scene.SceneViewData;

/** The result of a removal: how many balls went, the new scene, and the rewind history length. */
public final class RemoveObjectOutputData {

    private final int removedCount;
    private final SceneViewData scene;
    private final int historyLength;

    /** Creates a result with no rewind history. */
    public RemoveObjectOutputData(int removedCount, SceneViewData scene) {
        this(removedCount, scene, 0);
    }

    /** Creates a result. */
    public RemoveObjectOutputData(int removedCount, SceneViewData scene, int historyLength) {
        this.removedCount = removedCount;
        this.scene = scene;
        this.historyLength = historyLength;
    }

    public int getRemovedCount() {
        return removedCount;
    }

    public int getHistoryLength() {
        return historyLength;
    }

    public SceneViewData getScene() {
        return scene;
    }
}
