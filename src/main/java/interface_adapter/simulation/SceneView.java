package interface_adapter.simulation;

import java.nio.file.Path;
import java.util.function.Consumer;

/** Operations the presenter can ask the screen to perform. A cancelled chooser returns null. */
public interface SceneView {
    Path chooseSaveFile();

    Path chooseLoadFile();

    boolean confirmOverwrite(String fileName);

    void display(SimulationState state, CameraPose camera);

    /** Starts calling the presenter's clockTicked about 60 times a second. */
    void startClock();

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
