package use_case.simulation;

/** Input boundary for advancing the simulation by one clock tick. */
public interface StepInputBoundary {
    /** Advances the simulation by this many seconds of real time. */
    void step(double seconds);
}
