package use_case.change_skybox;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

/** Picks the sky to show and tells the presenter which one it is, along with every sky on offer. */
public final class ChangeSkyboxInteractor implements ChangeSkyboxInputBoundary {

    private final ChangeSkyboxDataAccessInterface dataAccess;
    private final ChangeSkyboxOutputBoundary outputBoundary;
    private final RandomGenerator random;

    /** Creates the interactor. The random generator decides random picks, so tests can fix it. */
    public ChangeSkyboxInteractor(ChangeSkyboxDataAccessInterface dataAccess,
            ChangeSkyboxOutputBoundary outputBoundary, RandomGenerator random) {
        this.dataAccess = Objects.requireNonNull(dataAccess, "dataAccess");
        this.outputBoundary = Objects.requireNonNull(outputBoundary, "outputBoundary");
        this.random = Objects.requireNonNull(random, "random");
    }

    @Override
    public void execute(ChangeSkyboxInputData inputData) {
        Objects.requireNonNull(inputData, "inputData");
        List<SkyboxOption> options = dataAccess.availableSkyboxes();
        if (options.isEmpty()) {
            outputBoundary.prepareFailView("No skyboxes are available");
            return;
        }

        String current = dataAccess.getCurrentSkyboxId();
        SkyboxOption selected = switch (inputData.getMode()) {
            case CHOOSE -> find(options, inputData.getSkyboxId());
            case RANDOM -> pickRandom(options, current);
            case START_UP -> {
                SkyboxOption kept = find(options, current);
                yield kept != null ? kept : pickRandom(options, null);
            }
        };
        if (selected == null) {
            outputBoundary.prepareFailView("Unknown skybox: " + inputData.getSkyboxId());
            return;
        }

        dataAccess.setCurrentSkyboxId(selected.id());
        outputBoundary.prepareSuccessView(new ChangeSkyboxOutputData(selected, options));
    }

    private static SkyboxOption find(List<SkyboxOption> options, String id) {
        for (SkyboxOption option : options) {
            if (option.id().equals(id)) {
                return option;
            }
        }
        return null;
    }

    /**
     * Any sky but the current one, so asking for a random sky always changes it when there is a
     * choice.
     */
    private SkyboxOption pickRandom(List<SkyboxOption> options, String currentId) {
        List<SkyboxOption> candidates = new ArrayList<>(options);
        if (candidates.size() > 1) {
            candidates.removeIf(option -> option.id().equals(currentId));
        }
        return candidates.get(random.nextInt(candidates.size()));
    }
}
