package use_case.drop_object;

import use_case.scene.SceneViewData;

/** The result of a drop: whether it happened, the new scene, and the rewind history length. */
public class DropObjectOutputData {

    private final boolean dropped;
    private final SceneViewData scene;
    private final int historyLength;

    /** Creates a result with no rewind history. */
    public DropObjectOutputData(boolean dropped, SceneViewData scene) {
        this(dropped, scene, 0);
    }

    /** Creates a result. */
    public DropObjectOutputData(boolean dropped, SceneViewData scene, int historyLength) {
        this.dropped = dropped;
        this.scene = scene;
        this.historyLength = historyLength;
    }

    /** Returns whether a ball was added; false when the position was off the terrain. */
    public boolean wasDropped() {
        return dropped;
    }

    public int getHistoryLength() {
        return historyLength;
    }

    public SceneViewData getScene() {
        return scene;
    }
}
