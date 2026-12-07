package entity;

import java.util.Objects;

/**
 * A solid object standing on the terrain. Positions and sizes are in metres.
 *
 * <ul>
 *   <li>BUILDING: an axis-aligned box from base to base + height, with a width x depth footprint.
 *   <li>TREE: a sphere canopy of diameter width whose top touches base + height, on a thin trunk
 *       that runs from base up to the canopy centre.
 * </ul>
 *
 * <p>Immutable: an obstacle never changes after it is built.
 */
@SuppressWarnings("checkstyle:GoogleNonConstantFieldName") // coordinate names like x and y
public final class Obstacle {

    /** What an obstacle is. */
    public enum Kind { BUILDING, TREE }

    /** Radius of a tree trunk, in metres. */
    public static final double TRUNK_RADIUS = 0.3;

    private final Kind kind;
    private final double x;
    private final double y;
    private final double width;
    private final double depth;
    private final double base;
    private final double height;

    /**
     * Creates an obstacle. Position and base must be finite.
     *
     * @throws IllegalArgumentException if a value is out of range.
     */
    public Obstacle(Kind kind, double x, double y, double width, double depth, double base,
            double height) {
        this.kind = Objects.requireNonNull(kind, "kind");
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(base)) {
            throw new IllegalArgumentException("position and base must be finite");
        }
        if (!positive(width) || !positive(depth) || !positive(height)) {
            throw new IllegalArgumentException("width, depth and height must be positive");
        }
        if (kind == Kind.TREE && width / 2 >= height) {
            throw new IllegalArgumentException(
                    "a tree's canopy must be narrower than twice its height");
        }
        this.x = x;
        this.y = y;
        this.width = width;
        this.depth = depth;
        this.base = base;
        this.height = height;
    }

    public Kind getKind() {
        return kind;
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

    /** Ground height the obstacle stands on. */
    public double getBase() {
        return base;
    }

    /** Height above the base. */
    public double getHeight() {
        return height;
    }

    /** Height of the highest point. */
    public double top() {
        return base + height;
    }

    /** Radius of a tree's canopy. */
    public double canopyRadius() {
        return width / 2;
    }

    /** Height of a tree's canopy centre, which is also the top of its trunk. */
    public double canopyCentreZ() {
        return top() - canopyRadius();
    }

    /** Whether (px, py) is under the obstacle when seen from above. */
    public boolean covers(double px, double py) {
        if (kind == Kind.BUILDING) {
            return Math.abs(px - x) <= width / 2 && Math.abs(py - y) <= depth / 2;
        }
        return Math.hypot(px - x, py - y) <= canopyRadius();
    }

    /** Height of the obstacle's upper surface at (px, py), or NaN where it does not cover. */
    public double topAt(double px, double py) {
        if (!covers(px, py)) {
            return Double.NaN;
        }
        if (kind == Kind.BUILDING) {
            return top();
        }
        double r = canopyRadius();
        double d = Math.hypot(px - x, py - y);
        return canopyCentreZ() + Math.sqrt(r * r - d * d);
    }

    @Override
    public String toString() {
        return "Obstacle{" + kind + " at (" + x + ", " + y + "), " + width + " x " + depth
                + ", base=" + base + ", height=" + height + "}";
    }

    private static boolean positive(double value) {
        return Double.isFinite(value) && value > 0;
    }
}
