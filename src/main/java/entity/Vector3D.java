package entity;

/**
 * An immutable 3D vector. x and y run across the terrain grid, z is height. Every operation returns
 * a new vector.
 */
@SuppressWarnings("checkstyle:GoogleNonConstantFieldName") // coordinate names like x and y
public final class Vector3D {

    public static final Vector3D ZERO = new Vector3D(0, 0, 0);

    private final double x;
    private final double y;
    private final double z;

    /** Creates a vector from its three components. */
    public Vector3D(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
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

    /** Returns this vector plus the other one. */
    public Vector3D add(Vector3D other) {
        return new Vector3D(x + other.x, y + other.y, z + other.z);
    }

    /** Returns this vector minus the other one. */
    public Vector3D subtract(Vector3D other) {
        return new Vector3D(x - other.x, y - other.y, z - other.z);
    }

    /** Returns this vector multiplied by a number. */
    public Vector3D scale(double factor) {
        return new Vector3D(x * factor, y * factor, z * factor);
    }

    /** Returns the dot product of this vector and the other one. */
    public double dot(Vector3D other) {
        return x * other.x + y * other.y + z * other.z;
    }

    /** Returns the length of this vector. */
    public double length() {
        return Math.sqrt(dot(this));
    }

    /**
     * Returns a vector with the same direction and length 1. The zero vector has no direction, so
     * it returns ZERO instead of dividing by zero.
     */
    public Vector3D normalize() {
        double length = length();
        if (length == 0) {
            return ZERO;
        }
        return scale(1 / length);
    }

    @Override
    public String toString() {
        return "(" + x + ", " + y + ", " + z + ")";
    }
}
