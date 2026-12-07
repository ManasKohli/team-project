package view;

import java.awt.image.BufferedImage;

/**
 * The colour of the sky in any direction. Directions are relative to the camera's starting heading:
 * x points right, y up and z forward. They do not need to be unit length.
 */
public interface SkyTexture {

    /** Packed 0xRRGGBB colour of the sky seen along (x, y, z). */
    int colourToward(double x, double y, double z);

    /**
     * A photo that covers half a turn, mirrored for the other half; the start view faces its
     * middle.
     */
    static SkyTexture panorama(BufferedImage photo) {
        return new PanoramaSky(photo);
    }

    /**
     * Six square faces: the start view faces {@code front}; see {@link CubemapSky} for the layout.
     */
    static SkyTexture cubemap(BufferedImage front, BufferedImage right, BufferedImage back,
                              BufferedImage left, BufferedImage up, BufferedImage down) {
        return new CubemapSky(front, right, back, left, up, down);
    }
}
