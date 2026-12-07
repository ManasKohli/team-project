package use_case.simulation;

import entity.SceneSnapshot;

/**
 * Starts or resumes the simulation. The first Play after a stop remembers where the balls started.
 */
public final class PlayInteractor implements PlayInputBoundary {
    private final SimulationDataAccessInterface dataAccess;
    private final SimulationOutputBoundary presenter;

    /** Creates the interactor. */
    public PlayInteractor(SimulationDataAccessInterface dataAccess,
            SimulationOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void play() {
        if (dataAccess.getStartSnapshot() == null) {
            SceneSnapshot start = SceneSnapshot.capture(dataAccess.getCurrentScene());
            dataAccess.setStartSnapshot(start);
            dataAccess.clearHistory();
            dataAccess.recordSnapshot(start);
        }
        presenter.preparePlayingView();
    }
}
