package use_case.simulation;

import entity.Scene;
import entity.SceneSnapshot;

/**
 * Stops the simulation and puts the balls back where they were when Play was first pressed.
 * Balls dropped after that are removed, since they were not there at the start, and balls removed
 * after that come back.
 */
public final class StopInteractor implements StopInputBoundary {
    private final SimulationDataAccessInterface dataAccess;
    private final SimulationOutputBoundary presenter;

    /** Creates the interactor. */
    public StopInteractor(SimulationDataAccessInterface dataAccess,
            SimulationOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void stop() {
        Scene scene = dataAccess.getCurrentScene();
        SceneSnapshot snapshot = dataAccess.getStartSnapshot();
        if (snapshot != null) {
            snapshot.restore(scene);
            dataAccess.setStartSnapshot(null);
        }
        dataAccess.clearHistory();
        presenter.prepareStoppedView(SimulationOutputData.from(scene, -1, 0));
    }
}
