package use_case.simulation;

/** Output boundary for changing gravity. */
public interface SetGravityOutputBoundary {
    /** Shows the new gravity, in metres per second squared. */
    void prepareGravityView(double gravity);

    /** Reports why the gravity was not changed. */
    void prepareFailView(String error);
}
