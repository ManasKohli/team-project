package use_case.simulation;

/** Updates the active scene so every ball uses the new gravity on the next physics step. */
public final class SetGravityInteractor implements SetGravityInputBoundary {
    private final SimulationDataAccessInterface scenes;
    private final SetGravityOutputBoundary presenter;

    /** Creates the interactor. */
    public SetGravityInteractor(SimulationDataAccessInterface scenes,
            SetGravityOutputBoundary presenter) {
        this.scenes = scenes;
        this.presenter = presenter;
    }

    @Override
    public void setGravity(double gravity) {
        if (!Double.isFinite(gravity) || gravity < 0 || gravity > 25) {
            presenter.prepareFailView("Gravity must be between 0 and 25 m/s²");
            return;
        }
        scenes.getCurrentScene().setGravity(gravity);
        presenter.prepareGravityView(gravity);
    }
}
