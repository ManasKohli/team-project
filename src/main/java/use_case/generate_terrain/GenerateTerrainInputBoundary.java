package use_case.generate_terrain;

/** Input boundary for making a terrain from a text description. */
public interface GenerateTerrainInputBoundary {
    /** Generates a terrain from the user's description and makes it the current scene. */
    void execute(GenerateTerrainInputData inputData);
}