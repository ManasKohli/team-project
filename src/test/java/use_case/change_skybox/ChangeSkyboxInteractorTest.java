package use_case.change_skybox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class ChangeSkyboxInteractorTest {
    private static final List<SkyboxOption> SKIES = List.of(
            new SkyboxOption("a", "Sky A"), new SkyboxOption("b", "Sky B"),
            new SkyboxOption("c", "Sky C"));

    @Test
    void choosingKnownSkyShowsItAndRemembersIt() {
        FakeSkies skies = new FakeSkies(SKIES, null);
        RecordingPresenter presenter = new RecordingPresenter();
        new ChangeSkyboxInteractor(skies, presenter, new Random(1))
                .execute(ChangeSkyboxInputData.choose("b"));

        assertEquals("b", skies.current);
        assertEquals(new SkyboxOption("b", "Sky B"), presenter.success.getSelected());
        assertEquals(SKIES, presenter.success.getOptions());
        assertNull(presenter.error);
    }

    @Test
    void choosingAnUnknownSkyFailsAndKeepsTheCurrentOne() {
        FakeSkies skies = new FakeSkies(SKIES, "a");
        RecordingPresenter presenter = new RecordingPresenter();
        new ChangeSkyboxInteractor(skies, presenter, new Random(1))
                .execute(ChangeSkyboxInputData.choose("zzz"));

        assertEquals("a", skies.current);
        assertNull(presenter.success);
        assertEquals("Unknown skybox: zzz", presenter.error);
    }

    @Test
    void randomNeverRepeatsTheCurrentSky() {
        for (int seed = 0; seed < 50; seed++) {
            FakeSkies skies = new FakeSkies(SKIES, "b");
            RecordingPresenter presenter = new RecordingPresenter();
            new ChangeSkyboxInteractor(skies, presenter, new Random(seed))
                    .execute(ChangeSkyboxInputData.random());
            assertNotEquals("b", skies.current);
            assertEquals(skies.current, presenter.success.getSelected().id());
        }
    }

    @Test
    void randomReachesEveryOtherSky() {
        List<String> seen = new ArrayList<>();
        Random random = new Random(7);
        for (int i = 0; i < 100; i++) {
            FakeSkies skies = new FakeSkies(SKIES, "a");
            new ChangeSkyboxInteractor(skies, new RecordingPresenter(), random)
                    .execute(ChangeSkyboxInputData.random());
            if (!seen.contains(skies.current)) {
                seen.add(skies.current);
            }
        }
        assertTrue(seen.containsAll(List.of("b", "c")) && seen.size() == 2, "saw " + seen);
    }

    @Test
    void randomWithOnlyOneSkyKeepsIt() {
        FakeSkies skies = new FakeSkies(List.of(new SkyboxOption("only", "Only")), "only");
        RecordingPresenter presenter = new RecordingPresenter();
        new ChangeSkyboxInteractor(skies, presenter, new Random(3))
                .execute(ChangeSkyboxInputData.random());
        assertEquals("only", presenter.success.getSelected().id());
    }

    @Test
    void firstStartUpPicksRandomSky() {
        List<String> picked = new ArrayList<>();
        for (int seed = 0; seed < 30; seed++) {
            FakeSkies skies = new FakeSkies(SKIES, null);
            new ChangeSkyboxInteractor(skies, new RecordingPresenter(), new Random(seed))
                    .execute(ChangeSkyboxInputData.startUp());
            picked.add(skies.current);
        }
        assertTrue(picked.containsAll(List.of("a", "b", "c")), "picked " + picked);
    }

    @Test
    void laterStartUpsKeepTheChosenSky() {
        FakeSkies skies = new FakeSkies(SKIES, "c");
        RecordingPresenter presenter = new RecordingPresenter();
        new ChangeSkyboxInteractor(skies, presenter, new Random(1))
                .execute(ChangeSkyboxInputData.startUp());
        assertEquals("c", presenter.success.getSelected().id());
    }

    @Test
    void startUpReplacesSkyThatNoLongerExists() {
        FakeSkies skies = new FakeSkies(SKIES, "gone");
        RecordingPresenter presenter = new RecordingPresenter();
        new ChangeSkyboxInteractor(skies, presenter, new Random(1))
                .execute(ChangeSkyboxInputData.startUp());
        assertTrue(SKIES.contains(presenter.success.getSelected()));
    }

    @Test
    void noSkiesIsFailure() {
        FakeSkies skies = new FakeSkies(List.of(), null);
        RecordingPresenter presenter = new RecordingPresenter();
        new ChangeSkyboxInteractor(skies, presenter, new Random(1))
                .execute(ChangeSkyboxInputData.startUp());
        assertEquals("No skyboxes are available", presenter.error);
        assertNull(skies.current);
    }

    private static final class FakeSkies implements ChangeSkyboxDataAccessInterface {
        private final List<SkyboxOption> options;
        private String current;

        private FakeSkies(List<SkyboxOption> options, String current) {
            this.options = options;
            this.current = current;
        }

        @Override
        public List<SkyboxOption> availableSkyboxes() {
            return options;
        }

        @Override
        public String getCurrentSkyboxId() {
            return current;
        }

        @Override
        public void setCurrentSkyboxId(String skyboxId) {
            current = skyboxId;
        }
    }

    private static final class RecordingPresenter implements ChangeSkyboxOutputBoundary {
        private ChangeSkyboxOutputData success;
        private String error;

        @Override
        public void prepareSuccessView(ChangeSkyboxOutputData outputData) {
            success = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
