package interface_adapter.simulation;

/** Turntable angles in radians and magnification relative to the fitted terrain view. */
public final class CameraPose {
    private static final double ZOOM_PER_STEP = 1.2;
    private static final double MIN_ZOOM = 0.25;
    private static final double MAX_ZOOM = 8.0;

    public final double yaw;
    public final double pitch;
    public final double zoom;

    /**
     * Creates the starting view: turned 37 degrees, tilted 34 degrees, with the terrain fitted to
     * the view.
     */
    public CameraPose() {
        this(Math.toRadians(37), Math.toRadians(34), 1.0);
    }

    private CameraPose(double yaw, double pitch, double zoom) {
        this.yaw = yaw;
        this.pitch = pitch;
        this.zoom = zoom;
    }

    /**
     * Returns this pose turned and tilted by these angles in radians. The tilt stops at straight up
     * and straight down.
     */
    public CameraPose orbit(double deltaYaw, double deltaPitch) {
        double nextYaw = Math.IEEEremainder(yaw + deltaYaw, 2 * Math.PI);
        double nextPitch = Math.max(-Math.PI / 2, Math.min(Math.PI / 2, pitch + deltaPitch));
        return new CameraPose(nextYaw, nextPitch, zoom);
    }

    /**
     * Returns this pose zoomed in by this many steps, or out for negative steps, within the zoom
     * limits. Returns this pose when nothing changes.
     */
    public CameraPose zoomBy(double steps) {
        if (!Double.isFinite(steps)) {
            return this;
        }
        double nextZoom = Math.clamp(zoom * Math.pow(ZOOM_PER_STEP, steps), MIN_ZOOM, MAX_ZOOM);
        return nextZoom == zoom ? this : new CameraPose(yaw, pitch, nextZoom);
    }
}
