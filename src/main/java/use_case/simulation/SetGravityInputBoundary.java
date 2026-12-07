package use_case.simulation;

/** Input boundary for changing gravity. */
public interface SetGravityInputBoundary {
    /** Downward acceleration in metres per second squared. */
    void setGravity(double gravity);
}
