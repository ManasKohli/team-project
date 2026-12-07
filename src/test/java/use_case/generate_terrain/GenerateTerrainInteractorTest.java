package use_case.generate_terrain;

import entity.Ball;
import entity.ObjectPreset;
import entity.Scene;
import entity.Terrain;
import entity.TerrainFeature;
import entity.TerrainFeature.Kind;
import entity.Vector3D;
import org.junit.jupiter.api.Test;
import use_case.scene.SceneViewData;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GenerateTerrainInteractorTest {

    private static final double DELTA = 1e-9;

    private static TerrainFeature feature(Kind kind, double x, double y, double size, double height,
                                          String direction) {
        return new TerrainFeature(kind, x, y, size, height, direction);
    }

    private static TerrainFeature hill() {
        return feature(Kind.HILL, 12, 30, 8, 20, null);
    }

    private static TerrainDescription description(TerrainFeature... features) {
        return new TerrainDescription("Hills", 0, List.of(features));
    }

    // Everything one test needs: a fake source, a fake data access holding the start scene, a recording presenter.
    private static final class Setup {
        private final FakeSource source;
        private final Scene startScene;
        private final FakeDataAccess dataAccess;
        private final RecordingPresenter presenter = new RecordingPresenter();

        private Setup(FakeSource source, Scene startScene) {
            this.source = source;
            this.startScene = startScene;
            this.dataAccess = new FakeDataAccess(startScene);
        }

        private Setup(FakeSource source) {
            this(source, new Scene());
        }

        private void generate(String prompt) {
            new GenerateTerrainInteractor(source, dataAccess, presenter)
                    .execute(new GenerateTerrainInputData(prompt));
        }

        private void assertRejected() {
            assertNull(presenter.success);
            assertNotNull(presenter.error);
            assertEquals(0, dataAccess.replaceCalls);
            assertSame(startScene, dataAccess.getCurrentScene());
        }
    }

    private static final class FakeSource implements TerrainSource {
        private final TerrainDescription result;
        private final TerrainUnavailableException failure;
        private int calls;
        private String lastPrompt;

        private FakeSource(TerrainDescription result, TerrainUnavailableException failure) {
            this.result = result;
            this.failure = failure;
        }

        static FakeSource returning(TerrainDescription result) {
            return new FakeSource(result, null);
        }

        static FakeSource failing(String message) {
            return new FakeSource(null, new TerrainUnavailableException(message));
        }

        @Override
        public TerrainDescription describe(String prompt) throws TerrainUnavailableException {
            calls++;
            lastPrompt = prompt;
            if (failure != null) {
                throw failure;
            }
            return result;
        }
    }

    private static final class FakeDataAccess implements GenerateTerrainDataAccessInterface {
        private Scene scene;
        private int replaceCalls;

        private FakeDataAccess(Scene scene) {
            this.scene = scene;
        }

        @Override
        public Scene getCurrentScene() {
            return scene;
        }

        @Override
        public void replaceCurrentScene(Scene newScene) {
            scene = newScene;
            replaceCalls++;
        }
    }

    private static final class RecordingPresenter implements GenerateTerrainOutputBoundary {
        private GenerateTerrainOutputData success;
        private String error;

        @Override
        public void prepareSuccessView(GenerateTerrainOutputData output) {
            success = output;
        }

        @Override
        public void prepareFailView(String message) {
            error = message;
        }
    }

    // ---- success path ----

    @Test
    void validDescriptionBuildsTerrainAndReplacesScene() {
        Setup setup = new Setup(FakeSource.returning(description(hill())));
        setup.generate("rolling hills");

        assertNull(setup.presenter.error);
        assertNotNull(setup.presenter.success);
        assertEquals(1, setup.dataAccess.replaceCalls);

        SceneViewData.HeightGrid grid = setup.presenter.success.getScene().getTerrain();
        assertEquals("Hills", grid.getName());
        assertEquals(48, grid.getRows());
        assertEquals(48, grid.getCols());
        assertEquals(20, grid.getHeight(30, 12), DELTA);

        Terrain terrain = setup.dataAccess.getCurrentScene().getTerrain();
        assertEquals(20, terrain.heightAt(24, 60), DELTA);
    }

    @Test
    void newSceneHasNoBallsButKeepsGravityAndSpeed() {
        Scene old = new Scene();
        old.setSimSpeed(4);
        old.setGravity(3.7);
        old.addBall(new Ball(new Vector3D(1, 1, 1), Vector3D.ZERO,
                new ObjectPreset("Test", 1, 1, 0.5, 0.1, 0)));
        Setup setup = new Setup(FakeSource.returning(description(hill())), old);
        setup.generate("hills");

        Scene scene = setup.dataAccess.getCurrentScene();
        assertEquals(0, scene.getBalls().size());
        assertEquals(4, scene.getSimSpeed(), DELTA);
        assertEquals(3.7, scene.getGravity(), DELTA);
        assertEquals(4, setup.presenter.success.getScene().getSimSpeed(), DELTA);
    }

    @Test
    void promptIsTrimmedBeforeItReachesTheSource() {
        Setup setup = new Setup(FakeSource.returning(description(hill())));
        setup.generate("  hills  ");
        assertEquals("hills", setup.source.lastPrompt);
    }

    @Test
    void blankNameFallsBackToThePrompt() {
        TerrainDescription unnamed = new TerrainDescription(" ", 0, List.of(hill()));
        Setup setup = new Setup(FakeSource.returning(unnamed));
        setup.generate("a green valley");
        assertEquals("a green valley", setup.presenter.success.getScene().getTerrain().getName());
    }

    @Test
    void rampWithADirectionIsAccepted() {
        Setup setup = new Setup(FakeSource.returning(
                description(feature(Kind.RAMP, 5, 5, 6, 10, "EAST"))));
        setup.generate("a ski slope");
        assertNotNull(setup.presenter.success);
        assertNull(setup.presenter.error);
    }

    @Test
    void emptyFeatureListGivesFlatGround() {
        Setup setup = new Setup(FakeSource.returning(description()));
        setup.generate("flat land");
        assertNotNull(setup.presenter.success);
        assertEquals(0, setup.presenter.success.getScene().getTerrain().getHeight(10, 10), DELTA);
    }

    // ---- fail path: prompt and source ----

    @Test
    void blankPromptFailsWithoutCallingTheSource() {
        Setup setup = new Setup(FakeSource.returning(description(hill())));
        setup.generate("   ");
        setup.assertRejected();
        assertEquals(0, setup.source.calls);
    }

    @Test
    void nullPromptFailsWithoutCallingTheSource() {
        Setup setup = new Setup(FakeSource.returning(description(hill())));
        setup.generate(null);
        setup.assertRejected();
        assertEquals(0, setup.source.calls);
    }

    @Test
    void unavailableSourceKeepsTheOldScene() {
        Setup setup = new Setup(FakeSource.failing("LLM unreachable"));
        setup.generate("hills");
        setup.assertRejected();
        assertTrue(setup.presenter.error.contains("LLM unreachable"));
    }

    @Test
    void nullDescriptionFails() {
        Setup setup = new Setup(FakeSource.returning(null));
        setup.generate("hills");
        setup.assertRejected();
    }

    // ---- fail path: validation ----

    @Test
    void tooManyFeaturesFail() {
        TerrainFeature[] features = new TerrainFeature[GenerateTerrainInteractor.MAX_FEATURES + 1];
        java.util.Arrays.fill(features, hill());
        Setup setup = new Setup(FakeSource.returning(description(features)));
        setup.generate("lots of hills");
        setup.assertRejected();
    }

    @Test
    void exactlyTheMaximumNumberOfFeaturesIsAccepted() {
        TerrainFeature[] features = new TerrainFeature[GenerateTerrainInteractor.MAX_FEATURES];
        java.util.Arrays.fill(features, hill());
        Setup setup = new Setup(FakeSource.returning(description(features)));
        setup.generate("many hills");
        assertNotNull(setup.presenter.success);
    }

    @Test
    void featureTallerThanTheLimitFails() {
        Setup setup = new Setup(FakeSource.returning(
                description(feature(Kind.HILL, 12, 30, 8, 51, null))));
        setup.generate("a huge mountain");
        setup.assertRejected();
    }

    @Test
    void negativeHeightFails() {
        Setup setup = new Setup(FakeSource.returning(
                description(feature(Kind.HILL, 12, 30, 8, -1, null))));
        setup.generate("hills");
        setup.assertRejected();
    }

    @Test
    void notANumberHeightFails() {
        Setup setup = new Setup(FakeSource.returning(
                description(feature(Kind.HILL, 12, 30, 8, Double.NaN, null))));
        setup.generate("hills");
        setup.assertRejected();
    }

    @Test
    void groundOutsideTheLimitFails() {
        TerrainDescription tooHigh = new TerrainDescription("Hills", 60, List.of(hill()));
        Setup setup = new Setup(FakeSource.returning(tooHigh));
        setup.generate("hills");
        setup.assertRejected();
    }

    @Test
    void featureOutsideTheGridFails() {
        Setup setup = new Setup(FakeSource.returning(
                description(feature(Kind.HILL, 48, 10, 8, 20, null))));
        setup.generate("hills");
        setup.assertRejected();
    }

    @Test
    void negativeCoordinateFails() {
        Setup setup = new Setup(FakeSource.returning(
                description(feature(Kind.HILL, 10, -1, 8, 20, null))));
        setup.generate("hills");
        setup.assertRejected();
    }

    @Test
    void zeroSizeFails() {
        Setup setup = new Setup(FakeSource.returning(
                description(feature(Kind.BLOCK, 10, 10, 0, 20, null))));
        setup.generate("a city");
        setup.assertRejected();
    }

    @Test
    void featureWithoutAKindFails() {
        Setup setup = new Setup(FakeSource.returning(
                description(feature(null, 10, 10, 4, 20, null))));
        setup.generate("hills");
        setup.assertRejected();
    }

    @Test
    void rampWithoutADirectionFails() {
        Setup setup = new Setup(FakeSource.returning(
                description(feature(Kind.RAMP, 5, 5, 6, 10, null))));
        setup.generate("a ski slope");
        setup.assertRejected();
    }

    @Test
    void rampWithAnUnknownDirectionFails() {
        Setup setup = new Setup(FakeSource.returning(
                description(feature(Kind.RAMP, 5, 5, 6, 10, "UP"))));
        setup.generate("a ski slope");
        setup.assertRejected();
    }

    @Test
    void rejectedDescriptionDoesNotChangeTheScene() {
        Setup setup = new Setup(FakeSource.returning(
                description(feature(Kind.HILL, 12, 30, 8, 99, null))));
        setup.generate("hills");
        assertFalse(setup.dataAccess.replaceCalls > 0);
        assertSame(setup.startScene, setup.dataAccess.getCurrentScene());
    }
}