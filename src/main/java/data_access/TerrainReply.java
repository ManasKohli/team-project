package data_access;

import entity.TerrainFeature;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import use_case.generate_terrain.TerrainDescription;

/** The terrain JSON embedded in the assistant's message. */
record TerrainReply(String name, Double ground, List<Feature> features) {
    TerrainDescription toDescription() {
        if (features == null) {
            throw new IllegalArgumentException("missing features");
        }
        List<TerrainFeature> result = new ArrayList<>();
        for (Feature feature : features) {
            if (feature == null) {
                throw new IllegalArgumentException("feature must be an object");
            }
            result.add(feature.toFeature());
        }
        return new TerrainDescription(name == null ? "" : name,
                ground == null ? 0 : ground, result);
    }

    record Feature(String kind, Double x, Double y, Double size, Double height,
                   String direction, Double width, Double depth) {
        TerrainFeature toFeature() {
            if (kind == null || x == null || y == null || size == null || height == null) {
                throw new IllegalArgumentException(
                        "each feature requires kind, x, y, size and height");
            }
            TerrainFeature.Kind type =
                    TerrainFeature.Kind.valueOf(kind.trim().toUpperCase(Locale.ROOT));
            String heading = direction == null ? null : direction.trim().toUpperCase(Locale.ROOT);
            return new TerrainFeature(type, x, y, size, height, heading,
                    width == null ? size : width, depth == null ? size : depth);
        }
    }
}
