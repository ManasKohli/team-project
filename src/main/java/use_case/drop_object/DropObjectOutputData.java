package use_case.drop_object;

import use_case.scene.SceneViewData;

public class DropObjectOutputData {

    private final boolean dropped;
    private final SceneViewData scene;
    private final int historyLength;

    public DropObjectOutputData(boolean dropped, SceneViewData scene) {
        this(dropped, scene, 0);
    }

    public DropObjectOutputData(boolean dropped, SceneViewData scene, int historyLength) {
        this.dropped = dropped;
        this.scene = scene;
        this.historyLength = historyLength;
    }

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
