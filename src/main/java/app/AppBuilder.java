package app;

import data_access.FileSceneDataAccess;
import data_access.FileSceneDataAccess.TerrainMapper;
import data_access.InMemorySceneDataAccess;
import data_access.LlmTerrainSource;
import data_access.OfflineTerrainSource;
import data_access.SkyboxImages;
import data_access.SkyboxRepository;
import entity.Balls;
import entity.Scene;
import entity.SimplePhysicsEngine;
import interface_adapter.change_skybox.ChangeSkyboxController;
import interface_adapter.change_skybox.ChangeSkyboxPresenter;
import interface_adapter.change_skybox.SkyboxViewModel;
import interface_adapter.drop_object.DropObjectController;
import interface_adapter.drop_object.DropObjectPresenter;
import interface_adapter.drop_object.DropObjectViewModel;
import interface_adapter.generate_terrain.GenerateTerrainController;
import interface_adapter.generate_terrain.GenerateTerrainPresenter;
import interface_adapter.load_scene.LoadSceneController;
import interface_adapter.remove_object.RemoveObjectController;
import interface_adapter.remove_object.RemoveObjectPresenter;
import interface_adapter.remove_object.RemoveObjectViewModel;
import interface_adapter.save_scene.SaveSceneController;
import interface_adapter.simulation.ScenePresenter;
import interface_adapter.simulation.SimulationController;
import interface_adapter.simulation.SimulationState;
import interface_adapter.simulation.SimulationViewModel;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Random;
import javax.swing.SwingUtilities;
import use_case.change_skybox.ChangeSkyboxInteractor;
import use_case.drop_object.DropObjectInteractor;
import use_case.generate_terrain.GenerateTerrainInteractor;
import use_case.generate_terrain.TerrainSource;
import use_case.load_scene.LoadSceneInteractor;
import use_case.remove_object.RemoveObjectInteractor;
import use_case.save_scene.SaveSceneInteractor;
import use_case.scene.SceneViewData;
import use_case.simulation.PlayInteractor;
import use_case.simulation.RewindInteractor;
import use_case.simulation.SetGravityInteractor;
import use_case.simulation.SetSpeedInteractor;
import use_case.simulation.StepInteractor;
import use_case.simulation.StopInteractor;
import view.ScenePanel;
import view.SkyTexture;

/**
 * Wires the entities, use cases, adapters and Swing views for one scene into a ScenePanel. Call the
 * add methods for the features wanted, then build.
 */
public final class AppBuilder {
    /**
     * One per app run, shared by every scene built in it: switching scenes keeps the sky the user
     * chose and reuses its decoded pictures. A new run starts with no sky chosen, so it gets a
     * random one.
     */
    private static final SkyboxRepository SKYBOXES = new SkyboxRepository();

    private final ScenePanel app;

    /**
     * Starts building a scene panel for this scene. The mapper converts its terrain to and from the
     * height grid that scene files and the view use.
     */
    public AppBuilder(Scene initialScene, TerrainMapper terrainMapper) {
        InMemorySceneDataAccess scenes = new InMemorySceneDataAccess(initialScene);
        FileSceneDataAccess files = new FileSceneDataAccess(scenes, terrainMapper);
        SceneViewData display = SceneViewData.from(initialScene,
                initialScene.getTerrain() == null
                        ? null
                        : terrainMapper.toHeightGrid(initialScene.getTerrain()));

        SimulationViewModel viewModel = new SimulationViewModel(SimulationState.from(display, ""));
        ScenePresenter presenter = new ScenePresenter(viewModel);
        DropObjectViewModel dropViewModel = new DropObjectViewModel();
        DropObjectController dropController = new DropObjectController(
                new DropObjectInteractor(new Balls(),
                        new DropObjectPresenter(dropViewModel, viewModel), scenes));
        RemoveObjectViewModel removeViewModel = new RemoveObjectViewModel();
        RemoveObjectController removeController = new RemoveObjectController(
                new RemoveObjectInteractor(
                        new RemoveObjectPresenter(removeViewModel, viewModel), scenes));
        app = new ScenePanel(presenter, dropController, dropViewModel, removeController,
                removeViewModel);
        SaveSceneController save =
                new SaveSceneController(new SaveSceneInteractor(files, presenter));
        LoadSceneController load =
                new LoadSceneController(new LoadSceneInteractor(files, presenter));
        SimulationController simulation = new SimulationController(
                new PlayInteractor(scenes, presenter),
                new StepInteractor(scenes, presenter, new SimplePhysicsEngine()),
                new StopInteractor(scenes, presenter),
                new SetSpeedInteractor(scenes, presenter),
                new SetGravityInteractor(scenes, presenter),
                new RewindInteractor(scenes, presenter));
        presenter.start(app, save, load, simulation);
        presenter.setGenerateTerrain(new GenerateTerrainController(
                new GenerateTerrainInteractor(terrainSource(), scenes,
                        new GenerateTerrainPresenter(presenter, SwingUtilities::invokeLater))));
    }

    /** OpenRouter when an API key is configured, otherwise the offline keyword-based source. */
    private static TerrainSource terrainSource() {
        return terrainSource(System.getenv("LLM_API_KEY"));
    }

    static TerrainSource terrainSource(String apiKey) {
        return apiKey == null || apiKey.isBlank()
                ? new OfflineTerrainSource()
                : LlmTerrainSource.fromEnvironment();
    }

    /** Adds the 3D terrain view and the drop-object panel. */
    public AppBuilder addSimulationView() {
        app.addSimulationView();
        return this;
    }

    /**
     * Adds the sky picker and draws a sky behind the terrain: random on app start, the user's
     * choice after.
     */
    public AppBuilder addSkyboxUseCase() {
        return addSkyboxUseCase(SKYBOXES, new Random());
    }

    AppBuilder addSkyboxUseCase(SkyboxRepository skyboxes, Random random) {
        SkyboxViewModel viewModel = new SkyboxViewModel();
        ChangeSkyboxController controller = new ChangeSkyboxController(
                new ChangeSkyboxInteractor(skyboxes, new ChangeSkyboxPresenter(viewModel), random));
        app.addSkyboxControls(controller, viewModel,
                id -> skyboxes.loadImages(id).map(AppBuilder::skyTexture));
        controller.startUp();
        return this;
    }

    /** Adapts the pictures read by data access to the view's sky texture. */
    static SkyTexture skyTexture(SkyboxImages images) {
        if (!images.isCubemap()) {
            return SkyTexture.panorama(images.panorama());
        }
        List<BufferedImage> faces = images.cubeFaces();
        return SkyTexture.cubemap(faces.get(SkyboxImages.FRONT), faces.get(SkyboxImages.RIGHT),
                faces.get(SkyboxImages.BACK), faces.get(SkyboxImages.LEFT),
                faces.get(SkyboxImages.UP), faces.get(SkyboxImages.DOWN));
    }

    /** Adds the status line used by Save Scene and Load Scene. */
    public AppBuilder addSaveSceneUseCase() {
        app.addFileControls();
        return this;
    }

    /** Adds the left panel with the template picker, the sky picker and the prompt box. */
    public AppBuilder addGenerateTerrainUseCase() {
        app.addPromptPanel();
        return this;
    }

    /** Adds the Play, Pause and Stop buttons and the speed, gravity and time sliders. */
    public AppBuilder addSimulationControlUseCases() {
        app.addSimulationControls();
        return this;
    }

    /** Returns the finished scene panel. */
    public ScenePanel build() {
        return app;
    }
}
