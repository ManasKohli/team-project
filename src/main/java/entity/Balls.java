package entity;

import java.util.Objects;

/** Creates balls for the scene. */
public final class Balls {

    /** Creates a ball factory. */
    public Balls() {
    }

    /**
     * Creates a ball whose bottom is at {@code bottomHeight} above (x, y), falling at {@code
     * dropSpeed} metres per second.
     *
     * @throws IllegalArgumentException if the drop speed is negative.
     */
    public static Ball createDroppedBall(ObjectPreset preset, double x, double y,
                                  double bottomHeight, double dropSpeed) {
        Objects.requireNonNull(preset, "preset");
        if (dropSpeed < 0) {
            throw new IllegalArgumentException("dropSpeed must be non-negative");
        }

        Vector3D position = new Vector3D(x, y, bottomHeight + preset.getRadius());
        Vector3D velocity = new Vector3D(0, 0, -dropSpeed);
        return new Ball(position, velocity, preset);
    }

    /** Creates a ball at a position with a velocity. None of the arguments may be null. */
    public static Ball createBall(Vector3D position, Vector3D velocity, ObjectPreset preset) {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(velocity, "velocity");
        Objects.requireNonNull(preset, "preset");
        return new Ball(position, velocity, preset);
    }
}
