package interface_adapter.generate_terrain;

import interface_adapter.simulation.ScenePresenter;
import use_case.generate_terrain.GenerateTerrainOutputBoundary;
import use_case.generate_terrain.GenerateTerrainOutputData;

import java.util.concurrent.Executor;

/**
 * Receives the use case's result and hands it to the scene presenter.
 * The use case runs on a background thread, so the result is passed to the screen's own thread
 * through an Executor. AppBuilder supplies one that runs on the Swing thread.
 */
public final class GenerateTerrainPresenter implements GenerateTerrainOutputBoundary {
    private final ScenePresenter scene;
    private final Executor screenThread;

    public GenerateTerrainPresenter(ScenePresenter scene, Executor screenThread) {
        this.scene = scene;
        this.screenThread = screenThread;
    }

    @Override
    public void prepareSuccessView(GenerateTerrainOutputData output) {
        screenThread.execute(() -> scene.terrainGenerated(output));
    }

    @Override
    public void prepareFailView(String error) {
        screenThread.execute(() -> scene.generationFailed(error));
    }
}