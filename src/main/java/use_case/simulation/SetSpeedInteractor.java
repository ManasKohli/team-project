package use_case.simulation;

/**
 * Changes the scene's sim speed. The next Step uses the new speed, whether or not the clock is
 * running.
 */
public final class SetSpeedInteractor implements SetSpeedInputBoundary {
    public static final double MIN_SPEED = 0.25;
    public static final double MAX_SPEED = 4.0;

    private final SimulationDataAccessInterface dataAccess;
    private final SetSpeedOutputBoundary presenter;

    /** Creates the interactor. */
    public SetSpeedInteractor(SimulationDataAccessInterface dataAccess,
            SetSpeedOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void setSpeed(double speed) {
        if (!Double.isFinite(speed) || speed < MIN_SPEED || speed > MAX_SPEED) {
            presenter.prepareSpeedFailView("Speed must be between " + MIN_SPEED + "x and "
                    + MAX_SPEED + "x");
            return;
        }
        dataAccess.getCurrentScene().setSimSpeed(speed);
        presenter.prepareSpeedView(speed);
    }
}
