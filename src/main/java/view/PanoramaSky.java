package view;

import java.awt.image.BufferedImage;

/**
 * A wide photo of the sky above the horizon. It covers half a turn and is mirrored for the other
 * half, so its ends meet without a seam. Below the horizon the sky is reflected, like calm water.
 */
final class PanoramaSky implements SkyTexture {
    /** Below the horizon the reflection is this bright. */
    private static final double REFLECTION = 0.7;

    private final int width;
    private final int height;
    private final int[] pixels;
    /** The photo's height in radians of elevation, keeping its aspect ratio over half a turn. */
    private final double elevationSpan;

    PanoramaSky(BufferedImage photo) {
        width = photo.getWidth();
        height = photo.getHeight();
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Panorama needs a non-empty photo");
        }
        pixels = photo.getRGB(0, 0, width, height, null, 0, width);
        elevationSpan = Math.PI * height / width;
    }

    @Override
    public int colourToward(double x, double y, double z) {
        double azimuth = Math.atan2(x, z);
        double elevation = Math.atan2(y, Math.hypot(x, z));
        int colour = sample(textureU(azimuth), 1 - Math.abs(elevation) / elevationSpan);
        return elevation >= 0 ? colour : darken(colour, REFLECTION);
    }

    /**
     * Across the photo, 0 to 1: the middle faces forward, and the far half is the photo mirrored.
     */
    static double textureU(double azimuth) {
        if (azimuth > Math.PI / 2) {
            return 1.5 - azimuth / Math.PI;
        }
        if (azimuth < -Math.PI / 2) {
            return -0.5 - azimuth / Math.PI;
        }
        return 0.5 + azimuth / Math.PI;
    }

    private int sample(double u, double v) {
        int column = Math.clamp((long) (u * width), 0, width - 1);
        int row = Math.clamp((long) (v * height), 0, height - 1);
        return pixels[row * width + column] & 0xffffff;
    }

    private static int darken(int colour, double factor) {
        int red = (int) (((colour >> 16) & 0xff) * factor);
        int green = (int) (((colour >> 8) & 0xff) * factor);
        int blue = (int) ((colour & 0xff) * factor);
        return (red << 16) | (green << 8) | blue;
    }
}
