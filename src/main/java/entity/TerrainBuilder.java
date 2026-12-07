package entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Builds a Terrain from a ground level plus a list of TerrainFeatures. Feature positions and sizes
 * are in grid cells, so the same features give the same shape at any cell size. Overlapping ground
 * features add together.
 *
 * <p>BLOCK features become buildings and TREE features become trees. Each stands on the lowest
 * ground under it, so it never floats.
 */
public final class TerrainBuilder {

    public static final int DEFAULT_GRID_SIZE = 48;
    public static final double DEFAULT_CELL_SIZE = 2.0;

    private final String name;
    private final List<TerrainFeature> features = new ArrayList<>();
    private double ground;
    private int rows = DEFAULT_GRID_SIZE;
    private int cols = DEFAULT_GRID_SIZE;
    private double cellSize = DEFAULT_CELL_SIZE;

    /** Starts a terrain with this name, using the default grid and cell size. */
    public TerrainBuilder(String name) {
        this.name = name;
    }

    /** Sets the base ground height in metres. */
    public TerrainBuilder ground(double ground) {
        this.ground = ground;
        return this;
    }

    /** Sets the number of grid points in each direction. Both must be at least 2. */
    public TerrainBuilder gridSize(int rows, int cols) {
        if (rows < 2 || cols < 2) {
            throw new IllegalArgumentException("grid must be at least 2 x 2");
        }
        this.rows = rows;
        this.cols = cols;
        return this;
    }

    /** Sets the distance between grid points in metres. It must be positive. */
    public TerrainBuilder cellSize(double cellSize) {
        if (cellSize <= 0) {
            throw new IllegalArgumentException("cellSize must be positive");
        }
        this.cellSize = cellSize;
        return this;
    }

    /** Adds one hill, valley, ramp, block or tree. */
    public TerrainBuilder addFeature(TerrainFeature feature) {
        features.add(Objects.requireNonNull(feature, "feature"));
        return this;
    }

    /** Adds every feature in the list. */
    public TerrainBuilder addFeatures(List<TerrainFeature> features) {
        for (TerrainFeature feature : features) {
            addFeature(feature);
        }
        return this;
    }

    /**
     * Builds the terrain: the ground plus every feature, with buildings and trees standing on the
     * lowest ground under them.
     */
    public Terrain build() {
        double[][] heights = new double[rows][cols];
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                double height = ground;
                for (TerrainFeature feature : features) {
                    height += feature.heightAt(col, row);
                }
                heights[row][col] = height;
            }
        }
        Terrain ground = new Terrain(name, cellSize, heights);
        List<Obstacle> obstacles = new ArrayList<>();
        for (TerrainFeature feature : features) {
            if (feature.getKind() == TerrainFeature.Kind.BLOCK) {
                obstacles.add(building(ground, feature));
            } else if (feature.getKind() == TerrainFeature.Kind.TREE) {
                obstacles.add(tree(ground, feature));
            }
        }
        return new Terrain(name, cellSize, heights, obstacles);
    }

    private Obstacle building(Terrain ground, TerrainFeature feature) {
        double x = feature.getX() * cellSize;
        double y = feature.getY() * cellSize;
        double halfWidth = feature.getWidth() * cellSize / 2;
        double halfDepth = feature.getDepth() * cellSize / 2;
        double base = lowestGroundUnder(ground, x - halfWidth, x + halfWidth, y - halfDepth,
                y + halfDepth);
        return new Obstacle(Obstacle.Kind.BUILDING, x, y, halfWidth * 2, halfDepth * 2, base,
                feature.getHeight());
    }

    private Obstacle tree(Terrain ground, TerrainFeature feature) {
        double x = feature.getX() * cellSize;
        double y = feature.getY() * cellSize;
        double canopy = feature.getSize() * cellSize;
        double base = lowestGroundUnder(ground,
                x - Obstacle.TRUNK_RADIUS, x + Obstacle.TRUNK_RADIUS,
                y - Obstacle.TRUNK_RADIUS, y + Obstacle.TRUNK_RADIUS);
        return new Obstacle(Obstacle.Kind.TREE, x, y, canopy, canopy, base, feature.getHeight());
    }

    /**
     * The lowest ground height anywhere under a footprint, checking every grid point the footprint
     * touches rather than just its corners. A dip between two corners would otherwise leave the
     * surface below the obstacle's base, so a ball could fall into the gap at the edge of the wall
     * instead of bouncing off it.
     */
    private static double lowestGroundUnder(Terrain ground, double minX, double maxX, double minY,
            double maxY) {
        double cell = ground.getCellSize();
        int colStart = Math.max(0, (int) Math.floor(minX / cell));
        int colEnd = Math.min(ground.getCols() - 1, (int) Math.ceil(maxX / cell));
        int rowStart = Math.max(0, (int) Math.floor(minY / cell));
        int rowEnd = Math.min(ground.getRows() - 1, (int) Math.ceil(maxY / cell));
        double lowest = Double.POSITIVE_INFINITY;
        for (int row = rowStart; row <= rowEnd; row++) {
            for (int col = colStart; col <= colEnd; col++) {
                lowest = Math.min(lowest, ground.getHeight(row, col));
            }
        }
        return lowest;
    }
}
