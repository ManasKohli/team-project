package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SkyboxProjectionTest {
    private static final double TOLERANCE = 1e-9;
    private static final double START = SkyboxProjection.START_YAW;

    @Test
    void theStartingCameraLooksForwardAtTheHorizon() {
        double[] middle = middle(new SkyboxProjection(START, 0, 400, 300));
        assertEquals(0, middle[0], TOLERANCE);
        assertEquals(0, middle[1], TOLERANCE);
        assertEquals(1, middle[2], TOLERANCE);
    }

    @Test
    void screenRightIsSkyRightAndScreenUpIsSkyUp() {
        SkyboxProjection projection = new SkyboxProjection(START, 0, 400, 300);
        double[] direction = new double[3];
        projection.direction(399, 149.5, direction);
        assertTrue(direction[0] > 0);
        projection.direction(199.5, 0, direction);
        assertTrue(direction[1] > 0);
    }

    @Test
    void theTopOfThePanelIsHalfTheFieldOfViewUp() {
        double[] direction = new double[3];
        new SkyboxProjection(START, 0, 400, 300).direction(199.5, -0.5, direction);
        assertEquals(SkyboxProjection.VERTICAL_FIELD_OF_VIEW / 2,
                Math.atan2(direction[1], direction[2]), TOLERANCE);
    }

    @Test
    void increasingYawTurnsTheSkyCameraLeft() {
        double[] middle = middle(new SkyboxProjection(START + Math.PI / 2, 0, 400, 300));
        assertEquals(-1, middle[0], TOLERANCE);
        assertEquals(0, middle[2], TOLERANCE);
    }

    @Test
    void pitchingDownTiltsTheSkyCameraDownByShare() {
        double[] middle = middle(new SkyboxProjection(START, Math.PI / 2, 400, 300));
        double tilt = Math.atan2(-middle[1], middle[2]);
        assertEquals(SkyboxProjection.PITCH_SCALE * Math.PI / 2, tilt, TOLERANCE);
        // Out-of-range pitch is held at straight down.
        assertEquals(tilt, Math.atan2(-middle(new SkyboxProjection(START, 5, 400, 300))[1],
                middle(new SkyboxProjection(START, 5, 400, 300))[2]), TOLERANCE);
    }

    private static double[] middle(SkyboxProjection projection) {
        double[] direction = new double[3];
        projection.direction(199.5, 149.5, direction);
        return direction;
    }
}
