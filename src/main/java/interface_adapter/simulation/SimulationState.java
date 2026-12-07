package interface_adapter.simulation;

import java.util.ArrayList;
import java.util.List;
import use_case.scene.SceneViewData;
import use_case.scene.SceneViewData.HeightGrid;

/** Read-only display values for the Swing panels. */
public final class SimulationState {
    private final HeightGrid terrain;
    private final List<Ball> balls;
    private final String statusText;
    private final double simSpeed;
    private final double gravity;
    private final List<Obstacle> obstacles;
    private final int historyIndex;
    private final int historyLength;

    private SimulationState(HeightGrid terrain, List<Ball> balls, String statusText,
            double simSpeed, double gravity, List<Obstacle> obstacles, int historyIndex,
            int historyLength) {
        this.terrain = terrain;
        this.balls = balls;
        this.statusText = statusText;
        this.simSpeed = simSpeed;
        this.gravity = gravity;
        this.obstacles = obstacles;
        this.historyIndex = historyIndex;
        this.historyLength = historyLength;
    }

    /** Creates the state for a scene. An empty status shows the terrain's name instead. */
    public static SimulationState from(SceneViewData scene, String status) {
        HeightGrid terrain = scene.getTerrain();
        String text = status.isEmpty() && terrain != null ? terrain.getName() : status;
        List<Obstacle> obstacles = new ArrayList<>();
        for (SceneViewData.ObstacleData obstacle : scene.getObstacles()) {
            obstacles.add(new Obstacle(obstacle));
        }
        return new SimulationState(terrain, toBalls(scene.getBalls()), text, scene.getSimSpeed(),
                scene.getGravity(), List.copyOf(obstacles), -1, 0);
    }

    SimulationState withFileStatus(String status) {
        return new SimulationState(terrain, balls, status, simSpeed, gravity, obstacles,
                historyIndex, historyLength);
    }

    /** Same terrain with the balls moved, so the camera is not re-centred. History is unchanged. */
    public SimulationState withBalls(List<SceneViewData.BallData> newBalls, String status) {
        return new SimulationState(terrain, toBalls(newBalls), status, simSpeed, gravity, obstacles,
                historyIndex, historyLength);
    }

    /** Same terrain with the balls moved, and a new position in the rewind history. */
    public SimulationState withHistory(List<SceneViewData.BallData> newBalls, String status,
            int historyIndex, int historyLength) {
        return new SimulationState(terrain, toBalls(newBalls), status, simSpeed, gravity, obstacles,
                historyIndex, historyLength);
    }

    /** Same terrain and balls at a new sim speed. */
    SimulationState withSimSpeed(double speed) {
        return new SimulationState(terrain, balls, statusText, speed, gravity, obstacles,
                historyIndex, historyLength);
    }

    SimulationState withGravity(double acceleration) {
        return new SimulationState(terrain, balls, statusText, simSpeed, acceleration, obstacles,
                historyIndex, historyLength);
    }

    public double getGravity() {
        return gravity;
    }

    private static List<Ball> toBalls(List<SceneViewData.BallData> data) {
        List<Ball> balls = new ArrayList<>();
        for (SceneViewData.BallData ball : data) {
            balls.add(new Ball(ball));
        }
        return List.copyOf(balls);
    }

    public String getStatusText() {
        return statusText;
    }

    /** Simulation seconds per real second. */
    public double getSimSpeed() {
        return simSpeed;
    }

    /** Returns whether there is a terrain to draw. */
    public boolean hasTerrain() {
        return terrain != null;
    }

    /**
     * Returns whether the other state shows the very same terrain, so the camera need not be
     * re-centred.
     */
    public boolean hasSameTerrain(SimulationState other) {
        return terrain == other.terrain;
    }

    public int getRows() {
        return terrain.getRows();
    }

    public int getCols() {
        return terrain.getCols();
    }

    public double getCellSize() {
        return terrain.getCellSize();
    }

    /** Returns the height in metres at this grid point. */
    public double getHeight(int row, int col) {
        return terrain.getHeight(row, col);
    }

    public List<Ball> getBalls() {
        return balls;
    }

    /** Buildings and trees to draw. They do not move while the simulation runs. */
    public List<Obstacle> getObstacles() {
        return obstacles;
    }

    /** Position of the current frame in the rewind history, or -1 when nothing is recorded. */
    public int getHistoryIndex() {
        return historyIndex;
    }

    /** Number of frames recorded since Play, or 0 when nothing is recorded. */
    public int getHistoryLength() {
        return historyLength;
    }

    /** A building or tree's position and size in metres. A tree's canopy diameter is its width. */
    @SuppressWarnings("checkstyle:GoogleNonConstantFieldName") // coordinate names like x and y
    public static final class Obstacle {
        public final boolean tree;
        public final double x;
        public final double y;
        public final double width;
        public final double depth;
        public final double base;
        public final double height;

        private Obstacle(SceneViewData.ObstacleData obstacle) {
            tree = obstacle.isTree();
            x = obstacle.getX();
            y = obstacle.getY();
            width = obstacle.getWidth();
            depth = obstacle.getDepth();
            base = obstacle.getBase();
            height = obstacle.getHeight();
        }
    }

    /** A ball's drawing coordinates, radius and RGB colour. */
    @SuppressWarnings("checkstyle:GoogleNonConstantFieldName") // coordinate names like x and y
    public static final class Ball {
        public final double x;
        public final double y;
        public final double z;
        public final double radius;
        public final int colour;

        private Ball(SceneViewData.BallData ball) {
            x = ball.getX();
            y = ball.getY();
            z = ball.getZ();
            radius = ball.getRadius();
            colour = ball.getColour();
        }
    }
}
