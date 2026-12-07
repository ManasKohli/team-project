package use_case.simulation;

/** Output boundary for changing the simulation speed. */
public interface SetSpeedOutputBoundary {
    /** Shows the new simulation speed. */
    void prepareSpeedView(double speed);

    /** Reports why the speed was not changed. */
    void prepareSpeedFailView(String error);
}
