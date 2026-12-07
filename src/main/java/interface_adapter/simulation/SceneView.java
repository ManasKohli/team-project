package interface_adapter.simulation;

import java.nio.file.Path;
import java.util.function.Consumer;

/** Operations the presenter can ask the screen to perform. A cancelled chooser returns null. */
public interface SceneView {
    /** Asks the user where to save the scene. */
    Path chooseSaveFile();

    /** Asks the user which scene file to load. */
    Path chooseLoadFile();

    /** Asks the user whether to replace the existing file with this name. */
    boolean confirmOverwrite(String fileName);

    /** Shows this state from this camera pose. */
    void display(SimulationState state, CameraPose camera);

    /** Starts calling the presenter's clockTicked about 60 times a second. */
    void startClock();

    /** Stops calling the presenter's clockTicked. */
    void stopClock();

    /**
     * Runs a slow task off the screen's thread and shows that the app is busy.
     * If the task throws, onFailure gets the message back on the screen's thread.
     * The default runs the task right here, which is what simple test views want.
     */
    default void runInBackground(Runnable task, Consumer<String> onFailure) {
        try {
            task.run();
        } catch (RuntimeException e) {
            onFailure.accept(String.valueOf(e.getMessage()));
        }
    }
}
