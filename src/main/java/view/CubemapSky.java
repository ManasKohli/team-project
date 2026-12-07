package view;

import java.awt.image.BufferedImage;

/**
 * Six square photos on the inside of a cube. Seen from inside, {@code right} is to the right of
 * {@code front}, side faces have the sky at the top, and the bottom edge of {@code up} and the top
 * edge of {@code down} touch {@code front}.
 */
final class CubemapSky implements SkyTexture {
    private final Face front;
    private final Face right;
    private final Face back;
    private final Face left;
    private final Face up;
    private final Face down;

    CubemapSky(BufferedImage front, BufferedImage right, BufferedImage back,
               BufferedImage left, BufferedImage up, BufferedImage down) {
        this.front = new Face(front);
        this.right = new Face(right);
        this.back = new Face(back);
        this.left = new Face(left);
        this.up = new Face(up);
        this.down = new Face(down);
    }

    @Override
    public int colourToward(double x, double y, double z) {
        double ax = Math.abs(x);
        double ay = Math.abs(y);
        double az = Math.abs(z);
        // Each face covers the directions whose largest component points at it.
        if (az >= ax && az >= ay) {
            return z > 0 ? front.sample(x / az, -y / az) : back.sample(-x / az, -y / az);
        }
        if (ax >= ay) {
            return x > 0 ? right.sample(-z / ax, -y / ax) : left.sample(z / ax, -y / ax);
        }
        return y > 0 ? up.sample(x / ay, z / ay) : down.sample(x / ay, -z / ay);
    }

    private static final class Face {
        private final int width;
        private final int height;
        private final int[] pixels;

        private Face(BufferedImage image) {
            width = image.getWidth();
            height = image.getHeight();
            if (width <= 0 || height <= 0) {
                throw new IllegalArgumentException("Cubemap faces must not be empty");
            }
            pixels = image.getRGB(0, 0, width, height, null, 0, width);
        }

        /** Returns the pixel at (s, t), with s left to right and t top to bottom, from -1 to 1. */
        private int sample(double s, double t) {
            int column = Math.clamp((long) ((s + 1) / 2 * width), 0, width - 1);
            int row = Math.clamp((long) ((t + 1) / 2 * height), 0, height - 1);
            return pixels[row * width + column] & 0xffffff;
        }
    }
}
