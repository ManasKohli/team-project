package use_case.simulation;

public interface RewindInputBoundary {
    /** Moves the balls back (or forward) to the recorded frame at this position in the history. */
    void rewind(int index);
}
