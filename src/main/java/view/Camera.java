package view;

/** Orthographic camera for the heightmap and objects drawn over it. */
final class Camera {
    private final double cosYaw;
    private final double sinYaw;
    private final double sinPitch;
    private final double cosPitch;

    Camera(double yaw, double pitch) {
        cosYaw = Math.cos(yaw);
        sinYaw = Math.sin(yaw);
        sinPitch = Math.sin(pitch);
        cosPitch = Math.cos(pitch);
    }

    Point project(double x, double y, double z) {
        double across = x * cosYaw - y * sinYaw;
        double forward = x * sinYaw + y * cosYaw;
        return new Point(across, forward * sinPitch - z * cosPitch,
                forward * cosPitch + z * sinPitch);
    }

    /** Whether a flat face whose outward normal is (nx, ny, nz) points toward the viewer. */
    boolean facesViewer(double nx, double ny, double nz) {
        // Depth grows toward the viewer, so the viewer looks back along this direction.
        double towardViewer = nx * sinYaw * cosPitch + ny * cosYaw * cosPitch + nz * sinPitch;
        return towardViewer > 1e-9;
    }

    @SuppressWarnings("checkstyle:GoogleNonConstantFieldName") // coordinate names like x and y
    static final class Point {
        final double x;
        final double y;
        final double depth;

        Point(double x, double y, double depth) {
            this.x = x;
            this.y = y;
            this.depth = depth;
        }
    }
}
