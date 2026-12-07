package entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Everything being simulated: the terrain, the balls on it, gravity and the simulation speed. */
public class Scene {

    private Terrain terrain;
    private final List<Ball> balls;
    private double gravity;
    private double simSpeed;

    /** Creates an empty scene with no terrain. */
    public Scene() {
        this(null);
    }

    /** Creates a scene on this terrain, with no balls, Earth gravity and normal speed. */
    public Scene(Terrain terrain) {
        this.terrain = terrain;
        this.balls = new ArrayList<>();
        this.gravity = 9.81;
        this.simSpeed = 1.0;
    }

    public Terrain getTerrain() {
        return terrain;
    }

    public void setTerrain(Terrain terrain) {
        this.terrain = terrain;
    }

    public double getGravity() {
        return gravity;
    }

    public void setGravity(double gravity) {
        this.gravity = gravity;
    }

    public double getSimSpeed() {
        return simSpeed;
    }

    public void setSimSpeed(double simSpeed) {
        this.simSpeed = simSpeed;
    }

    /** Adds a ball to the scene. */
    public void addBall(Ball ball) {
        balls.add(Objects.requireNonNull(ball, "ball"));
    }

    /** Removes a ball from the scene. Returns whether it was there. */
    public boolean removeBall(Ball ball) {
        return balls.remove(ball);
    }

    public List<Ball> getBalls() {
        return Collections.unmodifiableList(balls);
    }

    /**
     * Returns a copy with the same terrain and settings and a copy of every ball, so moving, adding
     * or removing balls in one scene does not affect the other.
     */
    public Scene copy() {
        Scene copy = new Scene(terrain);
        copy.gravity = gravity;
        copy.simSpeed = simSpeed;
        for (Ball ball : balls) {
            copy.addBall(new Ball(ball.getPosition(), ball.getVelocity(), ball.getPreset()));
        }
        return copy;
    }
}
