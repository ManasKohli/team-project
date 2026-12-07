package interface_adapter.simulation;

import interface_adapter.generate_terrain.GenerateTerrainController;
import interface_adapter.load_scene.LoadSceneController;
import interface_adapter.save_scene.SaveSceneController;
import java.nio.file.Path;
import java.util.Locale;
import use_case.generate_terrain.GenerateTerrainOutputData;
import use_case.load_scene.LoadSceneOutputBoundary;
import use_case.load_scene.LoadSceneOutputData;
import use_case.save_scene.SaveSceneOutputBoundary;
import use_case.save_scene.SaveSceneOutputData;
import use_case.simulation.SetGravityOutputBoundary;
import use_case.simulation.SetSpeedOutputBoundary;
import use_case.simulation.SimulationOutputBoundary;
import use_case.simulation.SimulationOutputData;

/** Handles user input and receives the use cases' callbacks through their output boundaries. */
public final class ScenePresenter implements SaveSceneOutputBoundary, LoadSceneOutputBoundary,
        SimulationOutputBoundary, SetSpeedOutputBoundary, SetGravityOutputBoundary,
        SimulationViewModel.Listener {
    private static final double ORBIT_RADIANS_PER_PIXEL = 0.01;

    private final SimulationViewModel viewModel;
    private SceneView view;
    private SaveSceneController save;
    private LoadSceneController load;
    private SimulationController simulation;
    private GenerateTerrainController generate;
    private boolean playing;
    private boolean generating;

    /** Creates a presenter for this view model. Call start before the window opens. */
    public ScenePresenter(SimulationViewModel viewModel) {
        this.viewModel = viewModel;
    }

    /** Completes the two-way connections before the Swing window opens. */
    public void start(SceneView view, SaveSceneController save, LoadSceneController load,
                      SimulationController simulation) {
        this.view = view;
        this.save = save;
        this.load = load;
        this.simulation = simulation;
        viewModel.setListener(this);
    }

    /**
     * Connects the Generate terrain use case. Separate from start so the other wiring is unchanged.
     */
    public void setGenerateTerrain(GenerateTerrainController generate) {
        this.generate = generate;
    }

    /**
     * Starts or resumes the simulation, unless it is already playing or terrain is being generated.
     */
    public void playRequested() {
        if (!playing && !generating) {
            simulation.play();
        }
    }

    /** Pauses the simulation, keeping the balls where they are. */
    public void pauseRequested() {
        if (playing) {
            playing = false;
            view.stopClock();
            viewModel.setFileStatus("Paused");
        }
    }

    /** Stops the simulation and puts the balls back where they were when Play was first pressed. */
    public void stopRequested() {
        playing = false;
        view.stopClock();
        simulation.stop();
    }

    /** Changes gravity, unless terrain is being generated. */
    public void gravityRequested(double gravity) {
        if (!generating) {
            simulation.setGravity(gravity);
        }
    }

    /** Changes how fast the simulation runs. */
    public void speedRequested(double speed) {
        simulation.setSpeed(speed);
    }

    /** Scrubbing the time slider pauses playback so the clock does not fight the rewind. */
    public void rewindRequested(int index) {
        if (playing) {
            playing = false;
            view.stopClock();
            viewModel.setFileStatus("Paused");
        }
        simulation.rewind(index);
    }

    /** Advances the simulation by this many seconds when it is playing. */
    public void clockTicked(double seconds) {
        if (playing) {
            simulation.step(seconds);
        }
    }

    /**
     * Pauses the simulation and generates terrain in the background. Ignored while one is already
     * running.
     */
    public void generateRequested(String prompt) {
        if (generate == null || generating) {
            return;
        }
        generating = true;
        playing = false;
        view.stopClock();
        viewModel.setFileStatus("Generating terrain...");
        view.runInBackground(() -> generate.execute(prompt),
                message -> generationFailed("Could not generate terrain: " + message));
    }

    /** Called on the screen's thread once new terrain is ready. */
    public void terrainGenerated(GenerateTerrainOutputData output) {
        generating = false;
        viewModel.setState(SimulationState.from(output.getScene(),
                "Generated " + output.getScene().getTerrain().getName()));
    }

    /** Called on the screen's thread when generating failed. The old scene is kept. */
    public void generationFailed(String error) {
        generating = false;
        viewModel.setFileStatus(error);
    }

    /**
     * Asks the user for a file and saves the scene to it, adding ".json" when the name has no
     * extension.
     */
    public void saveRequested() {
        Path path = view.chooseSaveFile();
        if (path != null && path.getFileName() != null) {
            String name = path.getFileName().toString();
            if (!name.toLowerCase(Locale.ROOT).endsWith(".json")) {
                path = path.resolveSibling(name + ".json");
            }
            save.execute(path);
        }
    }

    /** Asks the user for a file and loads the scene in it, unless terrain is being generated. */
    public void loadRequested() {
        if (generating) {
            return;
        }
        Path path = view.chooseLoadFile();
        if (path != null) {
            load.execute(path);
        }
    }

    /** Zooms the camera by this many steps when there is terrain to look at. */
    public void zoomCamera(double steps) {
        if (viewModel.getState().hasTerrain()) {
            CameraPose current = viewModel.getCamera();
            CameraPose zoomed = current.zoomBy(steps);
            if (zoomed != current) {
                viewModel.setCamera(zoomed);
            }
        }
    }

    /**
     * Turns and tilts the camera by a mouse drag of this many pixels when there is terrain to look
     * at.
     */
    public void orbitCamera(int deltaX, int deltaY) {
        if (viewModel.getState().hasTerrain()) {
            CameraPose pose = viewModel.getCamera();
            viewModel.setCamera(pose.orbit(-deltaX * ORBIT_RADIANS_PER_PIXEL,
                    deltaY * ORBIT_RADIANS_PER_PIXEL));
        }
    }

    @Override
    public void prepareSuccessView(SaveSceneOutputData output) {
        viewModel.setFileStatus("Saved " + output.getFileName());
    }

    @Override
    public void prepareSuccessView(LoadSceneOutputData output) {
        playing = false;
        view.stopClock();
        viewModel.setState(SimulationState.from(output.getScene(),
                "Loaded " + output.getFileName()));
    }

    @Override
    public void prepareOverwriteView(SaveSceneOutputData output) {
        if (view.confirmOverwrite(output.getFileName())) {
            save.execute(Path.of(output.getFilePath()), true);
        }
    }

    @Override
    public void preparePlayingView() {
        playing = true;
        view.startClock();
        viewModel.setFileStatus("Playing");
    }

    @Override
    public void prepareStepView(SimulationOutputData output) {
        viewModel.setState(viewModel.getState().withHistory(output.getBalls(), "Playing",
                output.getHistoryIndex(), output.getHistoryLength()));
    }

    @Override
    public void prepareStoppedView(SimulationOutputData output) {
        viewModel.setState(viewModel.getState().withHistory(output.getBalls(), "Stopped",
                output.getHistoryIndex(), output.getHistoryLength()));
    }

    @Override
    public void prepareRewindView(SimulationOutputData output) {
        viewModel.setState(viewModel.getState().withHistory(output.getBalls(), "Paused",
                output.getHistoryIndex(), output.getHistoryLength()));
    }

    @Override
    public void prepareGravityView(double gravity) {
        viewModel.setState(viewModel.getState().withGravity(gravity));
    }

    @Override
    public void prepareSpeedView(double speed) {
        viewModel.setState(viewModel.getState().withSimSpeed(speed));
    }

    @Override
    public void prepareSpeedFailView(String error) {
        viewModel.setFileStatus(error);
    }

    @Override
    public void prepareFailView(String error) {
        viewModel.setFileStatus(error);
    }

    @Override
    public void displayChanged(SimulationState state, CameraPose camera) {
        view.display(state, camera);
    }
}
