package use_case.simulation;

import entity.Scene;
import entity.SceneSnapshot;

import java.util.List;

/**
 * Restores a frame recorded since Play. The later frames are kept until the next step,
 * so the time slider can still move forward again.
 */
public final class RewindInteractor implements RewindInputBoundary {
    private final SimulationDataAccessInterface dataAccess;
    private final SimulationOutputBoundary presenter;

    public RewindInteractor(SimulationDataAccessInterface dataAccess, SimulationOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void rewind(int index) {
        List<SceneSnapshot> history = dataAccess.getHistory();
        if (history.isEmpty()) {
            return;
        }
        int clamped = Math.max(0, Math.min(index, history.size() - 1));
        Scene scene = dataAccess.getCurrentScene();
        SceneSnapshot frame = history.get(clamped);
        if (scene.getBalls().size() != frame.getBallCount()) {
            // A ball was dropped or removed after this frame was recorded, so it cannot be restored.
            return;
        }
        frame.restore(scene);
        dataAccess.setHistoryIndex(clamped);
        presenter.prepareRewindView(SimulationOutputData.from(scene, clamped, history.size()));
    }
}
