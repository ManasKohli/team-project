package use_case.generate_terrain;

public interface GenerateTerrainOutputBoundary {
    void prepareSuccessView(GenerateTerrainOutputData output);

    void prepareFailView(String error);
}