package use_case.simulation;

import entity.Scene;
import java.util.List;
import use_case.scene.SceneViewData;
import use_case.scene.SceneViewData.BallData;

/** Where every ball is now, plus where this frame sits in the rewind history. */
public final class SimulationOutputData {
    private final List<BallData> balls;
    private final int historyIndex;
    private final int historyLength;

    /** Creates the output. The list of balls is copied. */
    public SimulationOutputData(List<BallData> balls, int historyIndex, int historyLength) {
        this.balls = List.copyOf(balls);
        this.historyIndex = historyIndex;
        this.historyLength = historyLength;
    }

    static SimulationOutputData from(Scene scene, int historyIndex, int historyLength) {
        return new SimulationOutputData(SceneViewData.from(scene, null).getBalls(), historyIndex,
                historyLength);
    }

    public List<BallData> getBalls() {
        return balls;
    }

    /** Position of this frame in the recorded history, or -1 when nothing is recorded. */
    public int getHistoryIndex() {
        return historyIndex;
    }

    /** Number of frames recorded since Play, or 0 when nothing is recorded. */
    public int getHistoryLength() {
        return historyLength;
    }
}
