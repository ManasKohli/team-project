package entity;

import entity.TerrainFeature.Kind;

/** Hardcoded terrains for development and tests, so nobody has to wait for the LLM. */
public final class SampleTerrains {

    private SampleTerrains() {
    }

    /** Two hills, a valley between them and a ramp in one corner. */
    public static Terrain hills() {
        return new TerrainBuilder("Rolling hills")
                .addFeature(new TerrainFeature(Kind.HILL, 14, 16, 10, 14, null))
                .addFeature(new TerrainFeature(Kind.HILL, 34, 30, 12, 18, null))
                .addFeature(new TerrainFeature(Kind.VALLEY, 26, 22, 8, 6, null))
                .addFeature(new TerrainFeature(Kind.RAMP, 10, 38, 10, 8, "EAST"))
                .build();
    }

    /**
     * Hills and a valley in the west, a 3 x 3 grid of buildings on flat ground in the east,
     * and a row of trees along the south. A stand-in for an LLM-made town until UC1 is built.
     */
    public static Terrain town() {
        TerrainBuilder builder = new TerrainBuilder("Town")
                .addFeature(new TerrainFeature(Kind.HILL, 10, 12, 10, 14, null))
                .addFeature(new TerrainFeature(Kind.HILL, 12, 34, 9, 10, null))
                .addFeature(new TerrainFeature(Kind.VALLEY, 20, 23, 6, 5, null));
        double[] heights = {14, 8, 20, 10, 16, 12, 18, 9, 11};
        int index = 0;
        for (int y = 8; y <= 26; y += 9) {
            for (int x = 30; x <= 44; x += 7) {
                // The middle building is long and narrow, so not every footprint is square.
                boolean middle = index == 4;
                builder.addFeature(new TerrainFeature(Kind.BLOCK, x, y, 4, heights[index], null,
                        middle ? 5 : 4, middle ? 2.5 : 4));
                index++;
            }
        }
        for (int x = 28; x <= 44; x += 4) {
            builder.addFeature(new TerrainFeature(Kind.TREE, x, 38, 2, 8, null));
        }
        return builder.build();
    }

    /** Flat streets with a grid of buildings. */
    public static Terrain city() {
        TerrainBuilder builder = new TerrainBuilder("Simple city");
        for (int x = 8; x < 48; x += 12) {
            for (int y = 8; y < 48; y += 12) {
                builder.addFeature(new TerrainFeature(Kind.BLOCK, x, y, 6, 12, null));
            }
        }
        return builder.build();
    }
}
