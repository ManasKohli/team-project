package interface_adapter.generate_terrain;

import use_case.generate_terrain.GenerateTerrainInputBoundary;
import use_case.generate_terrain.GenerateTerrainInputData;

/** Passes the prompt the user typed on to the Generate terrain use case. */
public final class GenerateTerrainController {
    private final GenerateTerrainInputBoundary generateTerrain;

    /** Creates a controller that sends requests to this use case. */
    public GenerateTerrainController(GenerateTerrainInputBoundary generateTerrain) {
        this.generateTerrain = generateTerrain;
    }

    /** Generates a terrain from the text the user typed. */
    public void execute(String prompt) {
        generateTerrain.execute(new GenerateTerrainInputData(prompt));
    }
}