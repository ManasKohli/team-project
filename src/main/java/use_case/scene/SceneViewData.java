package use_case.scene;

import entity.Ball;
import entity.Obstacle;
import entity.Scene;
import entity.Vector3D;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Immutable values to display after a scene is loaded or updated. */
public final class SceneViewData {
    private final HeightGrid terrain;
    private final List<BallData> balls;
    private final double simSpeed;
    private final double gravity;
    private final List<ObstacleData> obstacles;

    private SceneViewData(HeightGrid terrain, List<BallData> balls, double simSpeed,
                          double gravity, List<ObstacleData> obstacles) {
        this.terrain = terrain;
        this.balls = List.copyOf(balls);
        this.simSpeed = simSpeed;
        this.gravity = gravity;
        this.obstacles = List.copyOf(obstacles);
    }

    /** Copies the scene into plain display values, using this grid for the terrain heights. */
    public static SceneViewData from(Scene scene, HeightGrid grid) {
        List<BallData> balls = new ArrayList<>();
        for (Ball ball : scene.getBalls()) {
            balls.add(new BallData(ball));
        }
        List<ObstacleData> obstacles = new ArrayList<>();
        if (scene.getTerrain() != null) {
            for (Obstacle obstacle : scene.getTerrain().getObstacles()) {
                obstacles.add(new ObstacleData(obstacle));
            }
        }
        return new SceneViewData(grid, balls, scene.getSimSpeed(), scene.getGravity(), obstacles);
    }

    /** Builds display-only scene values directly from the current domain scene. */
    public static SceneViewData from(Scene scene) {
        HeightGrid grid = null;
        if (scene.getTerrain() != null) {
            grid = new HeightGrid(scene.getTerrain().getName(), scene.getTerrain().getCellSize(),
                    scene.getTerrain().getHeights());
        }
        return from(scene, grid);
    }

    public HeightGrid getTerrain() {
        return terrain;
    }

    public List<BallData> getBalls() {
        return balls;
    }

    public double getGravity() {
        return gravity;
    }

    public double getSimSpeed() {
        return simSpeed;
    }

    /** The buildings and trees standing on the terrain. */
    public List<ObstacleData> getObstacles() {
        return obstacles;
    }

    /** A terrain's heights in metres on a regular grid, with the spacing between grid points. */
    public static final class HeightGrid {
        private final String name;
        private final double cellSize;
        private final double[][] heights;

        /**
         * Creates a grid, copying the heights. The grid needs at least two rows and columns, all
         * the same length, and every value must be finite.
         */
        public HeightGrid(String name, double cellSize, double[][] heights) {
            this.name = Objects.requireNonNull(name, "name");
            if (!Double.isFinite(cellSize) || cellSize <= 0) {
                throw new IllegalArgumentException("Cell size must be positive and finite");
            }
            if (heights == null || heights.length < 2 || heights[0] == null
                    || heights[0].length < 2) {
                throw new IllegalArgumentException(
                        "The height grid needs at least two rows and columns");
            }

            this.cellSize = cellSize;
            this.heights = new double[heights.length][];
            int columns = heights[0].length;
            for (int row = 0; row < heights.length; row++) {
                if (heights[row] == null || heights[row].length != columns) {
                    throw new IllegalArgumentException(
                            "Height grid rows must have the same length");
                }
                this.heights[row] = heights[row].clone();
                for (double height : this.heights[row]) {
                    if (!Double.isFinite(height)) {
                        throw new IllegalArgumentException("Heights must be finite");
                    }
                }
            }
        }

        public String getName() {
            return name;
        }

        public double getCellSize() {
            return cellSize;
        }

        public int getRows() {
            return heights.length;
        }

        public int getCols() {
            return heights[0].length;
        }

        /** Returns the height in metres at this grid point. */
        public double getHeight(int row, int col) {
            return heights[row][col];
        }
    }

    /** A building (box) or tree (trunk and round canopy), in metres. */
    @SuppressWarnings("checkstyle:GoogleNonConstantFieldName") // coordinate names like x and y
    public static final class ObstacleData {
        private final boolean tree;
        private final double x;
        private final double y;
        private final double width;
        private final double depth;
        private final double base;
        private final double height;

        private ObstacleData(Obstacle obstacle) {
            tree = obstacle.getKind() == Obstacle.Kind.TREE;
            x = obstacle.getX();
            y = obstacle.getY();
            width = obstacle.getWidth();
            depth = obstacle.getDepth();
            base = obstacle.getBase();
            height = obstacle.getHeight();
        }

        public boolean isTree() {
            return tree;
        }

        public double getX() {
            return x;
        }

        public double getY() {
            return y;
        }

        public double getWidth() {
            return width;
        }

        public double getDepth() {
            return depth;
        }

        /** Ground height it stands on. */
        public double getBase() {
            return base;
        }

        /** Height above the base. */
        public double getHeight() {
            return height;
        }
    }

    /** A ball's position, radius and colour, in metres. */
    @SuppressWarnings("checkstyle:GoogleNonConstantFieldName") // coordinate names like x and y
    public static final class BallData {
        private final double x;
        private final double y;
        private final double z;
        private final double radius;
        private final int colour;

        private BallData(Ball ball) {
            Vector3D position = ball.getPosition();
            x = position.getX();
            y = position.getY();
            z = position.getZ();
            radius = ball.getPreset().getRadius();
            colour = ball.getPreset().getColour();
        }

        public double getX() {
            return x;
        }

        public double getY() {
            return y;
        }

        public double getZ() {
            return z;
        }

        public double getRadius() {
            return radius;
        }

        public int getColour() {
            return colour;
        }
    }
}
