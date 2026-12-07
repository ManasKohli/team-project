package use_case.simulation;

import entity.Scene;
import entity.SceneSnapshot;
import java.util.List;

/** The current scene, plus the snapshot taken when Play was pressed so Stop can go back to it. */
public interface SimulationDataAccessInterface {
    /** Returns the scene being simulated. */
    Scene getCurrentScene();

    /** Null when nothing has been played since the last stop or load. */
    SceneSnapshot getStartSnapshot();

    /** Remembers where the balls were when Play was pressed, or forgets it when given null. */
    void setStartSnapshot(SceneSnapshot snapshot);

    /** Frames recorded since Play, oldest first, for the time slider to rewind through. */
    List<SceneSnapshot> getHistory();

    /** Appends a frame, dropping any frames after the current position first. */
    void recordSnapshot(SceneSnapshot snapshot);

    /** Moves the history position without changing which frames are recorded. */
    void setHistoryIndex(int index);

    /** Forgets every recorded frame, for example when Play starts a new run or a scene loads. */
    void clearHistory();
}
