package use_case.generate_terrain;

import entity.TerrainFeature;
import java.util.List;

/** What a source returns: the plan section 13 JSON as plain Java. */
public final class TerrainDescription {
    private final String name;
    private final double ground;
    private final List<TerrainFeature> features;

    public TerrainDescription(String name, double ground, List<TerrainFeature> features) {
        this.name = name;
        this.ground = ground;
        this.features = List.copyOf(features);
    }

    public String getName() { return name; }
    public double getGround() { return ground; }
    public List<TerrainFeature> getFeatures() { return features; }
}