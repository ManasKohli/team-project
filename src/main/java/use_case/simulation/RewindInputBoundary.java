package use_case.simulation;

/** Input boundary for moving through the recorded frames with the time slider. */
public interface RewindInputBoundary {
    /** Moves the balls back (or forward) to the recorded frame at this position in the history. */
    void rewind(int index);
}
