package use_case.generate_terrain;

import entity.Scene;
import entity.Terrain;
import entity.TerrainBuilder;
import entity.TerrainFeature;
import java.util.Set;
import use_case.scene.SceneViewData;

/** Asks a terrain source for a description, checks it, and builds a new scene from it. */
public final class GenerateTerrainInteractor implements GenerateTerrainInputBoundary {
    static final int MAX_FEATURES = 40;
    static final double MAX_HEIGHT = 50;
    private static final Set<String> DIRECTIONS = Set.of("NORTH", "SOUTH", "EAST", "WEST");

    private final TerrainSource source;
    private final GenerateTerrainDataAccessInterface dataAccess;
    private final GenerateTerrainOutputBoundary presenter;

    /** Creates the interactor. */
    public GenerateTerrainInteractor(TerrainSource source,
            GenerateTerrainDataAccessInterface dataAccess,
            GenerateTerrainOutputBoundary presenter) {
        this.source = source;
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void execute(GenerateTerrainInputData inputData) {
        String prompt = inputData.getPrompt() == null ? "" : inputData.getPrompt().trim();
        if (prompt.isEmpty()) {
            presenter.prepareFailView("Describe a landscape first.");
            return;
        }

        TerrainDescription description;
        try {
            description = source.describe(prompt);
        } catch (TerrainUnavailableException e) {
            presenter.prepareFailView("Could not generate terrain: " + e.getMessage());
            return;
        }

        String problem = findProblem(description);
        if (problem != null) {
            presenter.prepareFailView("The terrain description was not usable: " + problem + ".");
            return;
        }

        String name = description.getName() == null || description.getName().isBlank()
                ? prompt : description.getName();
        Terrain terrain = new TerrainBuilder(name)
                .ground(description.getGround())
                .addFeatures(description.getFeatures())
                .build();

        Scene scene = new Scene(terrain);
        Scene old = dataAccess.getCurrentScene();
        if (old != null) {
            scene.setGravity(old.getGravity());
            scene.setSimSpeed(old.getSimSpeed());
        }
        dataAccess.replaceCurrentScene(scene);
        presenter.prepareSuccessView(new GenerateTerrainOutputData(SceneViewData.from(scene)));
    }

    private static String findProblem(TerrainDescription description) {
        if (description == null) {
            return "the source returned nothing";
        }
        if (!isHeight(description.getGround())) {
            return "ground must be between 0 and " + (int) MAX_HEIGHT;
        }
        if (description.getFeatures().size() > MAX_FEATURES) {
            return "more than " + MAX_FEATURES + " features";
        }
        double last = TerrainBuilder.DEFAULT_GRID_SIZE - 1;
        for (TerrainFeature feature : description.getFeatures()) {
            if (feature.getKind() == null) {
                return "a feature has no kind";
            }
            if (!isBetween(feature.getX(), 0, last) || !isBetween(feature.getY(), 0, last)) {
                return "a feature is outside the grid (0 to " + (int) last + ")";
            }
            if (!Double.isFinite(feature.getSize()) || feature.getSize() <= 0) {
                return "a feature has no size";
            }
            if (!isHeight(feature.getHeight())) {
                return "feature heights must be between 0 and " + (int) MAX_HEIGHT;
            }
            if (feature.getKind() == TerrainFeature.Kind.RAMP
                    && (feature.getDirection() == null
                            || !DIRECTIONS.contains(feature.getDirection()))) {
                return "a ramp needs a direction of NORTH, SOUTH, EAST or WEST";
            }
        }
        return null;
    }

    private static boolean isHeight(double value) {
        return isBetween(value, 0, MAX_HEIGHT);
    }

    private static boolean isBetween(double value, double min, double max) {
        return Double.isFinite(value) && value >= min && value <= max;
    }
}