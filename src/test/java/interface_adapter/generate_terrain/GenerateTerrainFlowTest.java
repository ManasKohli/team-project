package interface_adapter.generate_terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.InMemorySceneDataAccess;
import entity.SampleTerrains;
import entity.Scene;
import entity.TerrainFeature;
import entity.TerrainFeature.Kind;
import interface_adapter.simulation.CameraPose;
import interface_adapter.simulation.ScenePresenter;
import interface_adapter.simulation.SceneView;
import interface_adapter.simulation.SimulationState;
import interface_adapter.simulation.SimulationViewModel;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import use_case.generate_terrain.GenerateTerrainInteractor;
import use_case.generate_terrain.TerrainDescription;
import use_case.generate_terrain.TerrainSource;
import use_case.generate_terrain.TerrainUnavailableException;
import use_case.scene.SceneViewData;

class GenerateTerrainFlowTest {

    private static TerrainDescription hillsDescription() {
        return new TerrainDescription("Test hills", 0,
                List.of(new TerrainFeature(Kind.HILL, 12, 30, 8, 20, null)));
    }

    // A view that records what it was asked to do. It can hold background tasks instead of running
    // them.
    private static final class TestView implements SceneView {
        private final boolean holdTasks;
        private final List<Runnable> heldTasks = new ArrayList<>();
        private SimulationState lastState;
        private int stopClockCalls;
        private int loadChooserCalls;

        private TestView(boolean holdTasks) {
            this.holdTasks = holdTasks;
        }

        @Override
        public Path chooseSaveFile() {
            return null;
        }

        @Override
        public Path chooseLoadFile() {
            loadChooserCalls++;
            return null;
        }

        @Override
        public boolean confirmOverwrite(String fileName) {
            return false;
        }

        @Override
        public void display(SimulationState state, CameraPose camera) {
            lastState = state;
        }

        @Override
        public void startClock() {
        }

        @Override
        public void stopClock() {
            stopClockCalls++;
        }

        @Override
        public void runInBackground(Runnable task, Consumer<String> onFailure) {
            if (holdTasks) {
                heldTasks.add(task);
            } else {
                SceneView.super.runInBackground(task, onFailure);
            }
        }
    }

    // A source that fails with an unexpected error on its first call, then works.
    private static final class FlakySource implements TerrainSource {
        private int calls;

        @Override
        public TerrainDescription describe(String prompt) {
            calls++;
            if (calls == 1) {
                throw new IllegalStateException("boom");
            }
            return hillsDescription();
        }
    }

    private static final class Rig {
        private final Scene startScene = new Scene(SampleTerrains.hills());
        private final InMemorySceneDataAccess scenes = new InMemorySceneDataAccess(startScene);
        private final SimulationViewModel viewModel =
                new SimulationViewModel(SimulationState.from(SceneViewData.from(startScene), ""));
        private final ScenePresenter presenter = new ScenePresenter(viewModel);
        private final TestView view;

        private Rig(TerrainSource source, boolean holdTasks) {
            view = new TestView(holdTasks);
            presenter.start(view, null, null, null);
            presenter.setGenerateTerrain(new GenerateTerrainController(
                    new GenerateTerrainInteractor(source, scenes,
                            new GenerateTerrainPresenter(presenter, Runnable::run))));
        }
    }

    @Test
    void generatedTerrainIsShownAndTheClockStops() {
        Rig rig = new Rig(prompt -> hillsDescription(), false);
        SimulationState before = rig.view.lastState;

        rig.presenter.generateRequested("hills");

        assertEquals("Generated Test hills", rig.view.lastState.getStatusText());
        assertFalse(rig.view.lastState.hasSameTerrain(before));
        assertEquals("Test hills", rig.scenes.getCurrentScene().getTerrain().getName());
        assertEquals(1, rig.view.stopClockCalls);
    }

    @Test
    void failedGenerationKeepsTheOldTerrainAndShowsTheError() {
        TerrainSource down = prompt -> {
            throw new TerrainUnavailableException("LLM unreachable");
        };
        Rig rig = new Rig(down, false);
        SimulationState before = rig.view.lastState;

        rig.presenter.generateRequested("hills");

        assertEquals("Could not generate terrain: LLM unreachable",
                rig.view.lastState.getStatusText());
        assertTrue(rig.view.lastState.hasSameTerrain(before));
        assertSame(rig.startScene, rig.scenes.getCurrentScene());
    }

    @Test
    void unexpectedErrorIsReportedAndDoesNotLockTheApp() {
        Rig rig = new Rig(new FlakySource(), false);

        rig.presenter.generateRequested("hills");
        assertEquals("Could not generate terrain: boom", rig.view.lastState.getStatusText());

        rig.presenter.generateRequested("hills");
        assertEquals("Generated Test hills", rig.view.lastState.getStatusText());
    }

    @Test
    void secondRequestWhileBusyIsIgnoredUntilTheFirstFinishes() {
        Rig rig = new Rig(prompt -> hillsDescription(), true);

        rig.presenter.generateRequested("hills");
        rig.presenter.generateRequested("hills again");
        assertEquals(1, rig.view.heldTasks.size());
        assertEquals("Generating terrain...", rig.view.lastState.getStatusText());

        rig.view.heldTasks.get(0).run();
        assertEquals("Generated Test hills", rig.view.lastState.getStatusText());

        rig.presenter.generateRequested("one more");
        assertEquals(2, rig.view.heldTasks.size());
    }

    @Test
    void loadingFileIsIgnoredWhileGenerating() {
        Rig rig = new Rig(prompt -> hillsDescription(), true);

        rig.presenter.generateRequested("hills");
        rig.presenter.loadRequested();

        assertEquals(0, rig.view.loadChooserCalls);
    }
}