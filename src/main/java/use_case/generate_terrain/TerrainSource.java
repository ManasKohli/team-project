package use_case.generate_terrain;

/** Where terrain descriptions come from. The use case owns this; outer layers implement it. */
public interface TerrainSource {
    TerrainDescription describe(String prompt) throws TerrainUnavailableException;
}