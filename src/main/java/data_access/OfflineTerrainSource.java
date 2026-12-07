package data_access;

import entity.TerrainFeature;
import entity.TerrainFeature.Kind;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import use_case.generate_terrain.TerrainDescription;
import use_case.generate_terrain.TerrainSource;

/**
 * A terrain source that needs no network: it picks a ready-made description from keywords in the
 * prompt. It stands in for the LLM until LlmTerrainSource exists, and keeps the demo working if the
 * LLM is down.
 */
public final class OfflineTerrainSource implements TerrainSource {

    @Override
    public TerrainDescription describe(String prompt) {
        String text = prompt.toLowerCase(Locale.ROOT);
        if (text.contains("city") || text.contains("town") || text.contains("building")) {
            return city();
        }
        if (text.contains("ski") || text.contains("slope") || text.contains("ramp")) {
            return new TerrainDescription("Ski slope", 0,
                    List.of(new TerrainFeature(Kind.RAMP, 24, 24, 40, 30, "EAST")));
        }
        if (text.contains("valley") || text.contains("canyon")) {
            return new TerrainDescription("Valley", 10, List.of(
                    new TerrainFeature(Kind.VALLEY, 24, 24, 18, 9, null),
                    new TerrainFeature(Kind.HILL, 6, 10, 10, 8, null),
                    new TerrainFeature(Kind.HILL, 42, 38, 10, 8, null)));
        }
        return new TerrainDescription("Rolling hills", 0, List.of(
                new TerrainFeature(Kind.HILL, 14, 16, 10, 14, null),
                new TerrainFeature(Kind.HILL, 34, 30, 12, 18, null),
                new TerrainFeature(Kind.VALLEY, 26, 22, 8, 6, null)));
    }

    // Nine buildings of different heights on flat ground, with streets between them.
    private static TerrainDescription city() {
        double[] heights = {12, 25, 18, 22, 10, 28, 16, 24, 14};
        List<TerrainFeature> features = new ArrayList<>();
        int index = 0;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                features.add(new TerrainFeature(Kind.BLOCK, 8 + col * 16, 8 + row * 16, 6,
                        heights[index], null));
                index++;
            }
        }
        return new TerrainDescription("Simple city", 0, features);
    }
}