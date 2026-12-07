package entity;

/**
 * A ball in the scene: where it is, how fast it moves, and the preset that sets its size and
 * material.
 */
public class Ball {

    private Vector3D position;
    private Vector3D velocity;
    private ObjectPreset preset;

    /** Creates a ball. Position and velocity are in metres and metres per second. */
    public Ball(Vector3D position, Vector3D velocity, ObjectPreset preset) {
        this.position = position;
        this.velocity = velocity;
        this.preset = preset;
    }

    public Vector3D getPosition() {
        return position;
    }

    public Vector3D getVelocity() {
        return velocity;
    }

    public void setPosition(Vector3D position) {
        this.position = position;
    }

    public void setVelocity(Vector3D velocity) {
        this.velocity = velocity;
    }

    public ObjectPreset getPreset() {
        return preset;
    }

    public void setPreset(ObjectPreset preset) {
        this.preset = preset;
    }

    /**
     * True when the bottom of the ball touches or is below the surface under its centre: ground,
     * roof or canopy.
     */
    public boolean isOnGround(Terrain terrain) {
        double ground = terrain.surfaceHeightAt(position.getX(), position.getY());
        return position.getZ() - preset.getRadius() <= ground + 1e-6;
    }

    @Override
    public String toString() {
        return "Ball{position=" + position + ", velocity=" + velocity
                + ", preset=" + preset + "}";
    }
}
