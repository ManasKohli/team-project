package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

class SkyTextureTest {
    private static final int FRONT = 0x100000;
    private static final int RIGHT = 0x200000;
    private static final int BACK = 0x300000;
    private static final int LEFT = 0x400000;
    private static final int UP_NEAR_FRONT = 0x500000;
    private static final int UP_FAR = 0x510000;
    private static final int DOWN_NEAR_FRONT = 0x600000;
    private static final int DOWN_FAR = 0x610000;

    private final SkyTexture cube = SkyTexture.cubemap(
            solid(FRONT), solid(RIGHT), solid(BACK), solid(LEFT),
            halves(UP_FAR, UP_NEAR_FRONT), halves(DOWN_NEAR_FRONT, DOWN_FAR));

    @Test
    void eachAxisLooksAtItsFace() {
        assertEquals(FRONT, cube.colourToward(0, 0, 1));
        assertEquals(RIGHT, cube.colourToward(1, 0, 0));
        assertEquals(BACK, cube.colourToward(0, 0, -1));
        assertEquals(LEFT, cube.colourToward(-1, 0, 0));
    }

    @Test
    void upAndDownFacesTouchTheFrontAlongTheRightEdges() {
        // Looking up and a little forward sees the bottom half of the up face.
        assertEquals(UP_NEAR_FRONT, cube.colourToward(0, 1, 0.5));
        assertEquals(UP_FAR, cube.colourToward(0, 1, -0.5));
        // Looking down and a little forward sees the top half of the down face.
        assertEquals(DOWN_NEAR_FRONT, cube.colourToward(0, -1, 0.5));
        assertEquals(DOWN_FAR, cube.colourToward(0, -1, -0.5));
    }

    @Test
    void panoramaMiddleFacesForwardAndMirrorsBehind() {
        assertEquals(0.5, PanoramaSky.textureU(0), 1e-12);
        assertEquals(1.0, PanoramaSky.textureU(Math.PI / 2), 1e-12);
        assertEquals(0.0, PanoramaSky.textureU(-Math.PI / 2), 1e-12);
        assertEquals(0.5, PanoramaSky.textureU(Math.PI), 1e-12);
        assertEquals(0.5, PanoramaSky.textureU(-Math.PI), 1e-12);
        assertEquals(PanoramaSky.textureU(Math.PI / 2 - 0.3),
                PanoramaSky.textureU(Math.PI / 2 + 0.3), 1e-12);
    }

    @Test
    void panoramaReflectsDarkerBelowTheHorizon() {
        SkyTexture panorama = SkyTexture.panorama(solid(0x8080ff));
        int above = panorama.colourToward(0, 0.2, 1);
        int below = panorama.colourToward(0, -0.2, 1);
        assertEquals(0x8080ff, above);
        assertTrue((below & 0xff) < (above & 0xff));
    }

    private static BufferedImage solid(int rgb) {
        BufferedImage image = new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(new Color(rgb));
        graphics.fillRect(0, 0, 8, 8);
        graphics.dispose();
        return image;
    }

    private static BufferedImage halves(int top, int bottom) {
        BufferedImage image = solid(top);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(new Color(bottom));
        graphics.fillRect(0, 4, 8, 4);
        graphics.dispose();
        return image;
    }
}
