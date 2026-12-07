package use_case.simulation;

/** Output boundary for the play, step, stop and rewind use cases. */
public interface SimulationOutputBoundary {
    /** Shows that the simulation is running. */
    void preparePlayingView();

    /** Shows the balls after one clock tick. */
    void prepareStepView(SimulationOutputData output);

    /** Shows the balls back where they started, with the simulation stopped. */
    void prepareStoppedView(SimulationOutputData output);

    /** Shows the balls at the frame the time slider moved to. */
    void prepareRewindView(SimulationOutputData output);
}
