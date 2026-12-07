package use_case.generate_terrain;

/** Output boundary for generating a terrain. */
public interface GenerateTerrainOutputBoundary {
    /** Shows the new scene. */
    void prepareSuccessView(GenerateTerrainOutputData output);

    /** Reports why no terrain could be generated. */
    void prepareFailView(String error);
}