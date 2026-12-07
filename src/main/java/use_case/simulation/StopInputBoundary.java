package use_case.simulation;

/** Input boundary for stopping the simulation. */
public interface StopInputBoundary {
    /** Stops the simulation and puts the balls back where they were when Play was first pressed. */
    void stop();
}
