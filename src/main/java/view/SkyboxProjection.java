package view;

import interface_adapter.simulation.CameraPose;

/**
 * Which way through the sky each pixel of the panel looks, for one camera angle. The terrain is
 * drawn without perspective, so the sky has its own pinhole camera that turns with the terrain's
 * yaw and tilts with a gentler share of its pitch, so the default view still shows the horizon.
 * Like {@link Camera}, this is drawing math and belongs to the view layer only.
 */
final class SkyboxProjection {
    /** How far the sky camera sees from the top of the panel to the bottom. */
    static final double VERTICAL_FIELD_OF_VIEW = Math.toRadians(70);
    /** The sky camera tilts this fraction of the terrain camera's pitch. */
    static final double PITCH_SCALE = 0.35;
    /** The yaw at which the sky's forward direction is in the middle of the view. */
    static final double START_YAW = new CameraPose().yaw;

    private final double centreX;
    private final double centreY;
    private final double focal;
    // The camera's right, up and forward directions in sky coordinates.
    private final double rightX;
    private final double rightZ;
    private final double upX;
    private final double upY;
    private final double upZ;
    private final double forwardX;
    private final double forwardY;
    private final double forwardZ;

    SkyboxProjection(double yaw, double pitch, int width, int height) {
        centreX = width / 2.0;
        centreY = height / 2.0;
        focal = centreY / Math.tan(VERTICAL_FIELD_OF_VIEW / 2);
        double tilt = PITCH_SCALE * Math.clamp(pitch, -Math.PI / 2, Math.PI / 2);
        // {@link Camera} looks toward world angle -pi/2 - yaw and screen right is increasing angle,
        // so a larger yaw turns the sky camera left and the sky slides right, like the far side of
        // the terrain.
        double turn = START_YAW - yaw;
        double cosTurn = Math.cos(turn);
        double sinTurn = Math.sin(turn);
        rightX = cosTurn;
        rightZ = -sinTurn;
        double cosTilt = Math.cos(tilt);
        double sinTilt = Math.sin(tilt);
        upX = sinTilt * sinTurn;
        upY = cosTilt;
        upZ = sinTilt * cosTurn;
        forwardX = cosTilt * sinTurn;
        forwardY = -sinTilt;
        forwardZ = cosTilt * cosTurn;
    }

    /**
     * Writes the direction through the middle of pixel (column, row) into {@code out}, as x, y, z.
     */
    void direction(double column, double row, double[] out) {
        double across = (column + 0.5 - centreX) / focal;
        double rise = (centreY - row - 0.5) / focal;
        out[0] = forwardX + across * rightX + rise * upX;
        out[1] = forwardY + rise * upY;
        out[2] = forwardZ + across * rightZ + rise * upZ;
    }
}
