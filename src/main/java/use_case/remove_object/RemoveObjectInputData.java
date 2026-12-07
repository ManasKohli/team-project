package use_case.remove_object;

/** A world position seen from above, and how far past a ball's edge still counts as clicking it. */
@SuppressWarnings("checkstyle:GoogleNonConstantFieldName") // coordinate names like x and y
public final class RemoveObjectInputData {

    private final double x;
    private final double y;
    private final double tolerance;

    /** Creates the input. The position must be finite and the tolerance must not be negative. */
    public RemoveObjectInputData(double x, double y, double tolerance) {
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("Position must be finite");
        }
        if (!Double.isFinite(tolerance) || tolerance < 0) {
            throw new IllegalArgumentException("Tolerance must be finite and non-negative");
        }
        this.x = x;
        this.y = y;
        this.tolerance = tolerance;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getTolerance() {
        return tolerance;
    }
}
