package use_case.simulation;

import entity.Scene;
import entity.SceneSnapshot;
import java.util.List;

/**
 * Restores a frame recorded since Play. The later frames are kept until the next step or ball edit,
 * so the time slider can still move forward again.
 */
public final class RewindInteractor implements RewindInputBoundary {
    private final SimulationDataAccessInterface dataAccess;
    private final SimulationOutputBoundary presenter;

    /** Creates the interactor. */
    public RewindInteractor(SimulationDataAccessInterface dataAccess,
            SimulationOutputBoundary presenter) {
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
        // Also puts back the balls of that moment: balls dropped later disappear, removed ones
        // return.
        history.get(clamped).restore(scene);
        dataAccess.setHistoryIndex(clamped);
        presenter.prepareRewindView(SimulationOutputData.from(scene, clamped, history.size()));
    }
}
