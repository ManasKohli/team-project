package use_case.generate_terrain;

/** Where terrain descriptions come from. The use case owns this; outer layers implement it. */
public interface TerrainSource {
    /**
     * Returns a terrain description for the prompt.
     *
     * @throws TerrainUnavailableException if the source cannot give a usable description.
     */
    TerrainDescription describe(String prompt) throws TerrainUnavailableException;
}