package view;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Objects;

/**
 * Paints a sky behind the terrain. It turns with the camera's yaw and tilts with its pitch. The
 * picture is traced at a lower resolution, since the sky is soft, and kept until the angle or size
 * changes, so the simulation running does not redraw it.
 */
final class Skybox {
    /** Trace one sky ray for each square of this many pixels. */
    private static final int TRACE_STEP = 2;

    private final SkyTexture texture;
    private BufferedImage picture;
    private int pictureWidth = -1;
    private int pictureHeight = -1;
    private double pictureYaw = Double.NaN;
    private double picturePitch = Double.NaN;

    Skybox(SkyTexture texture) {
        this.texture = Objects.requireNonNull(texture, "texture");
    }

    void paint(Graphics2D graphics, int width, int height, double yaw, double pitch) {
        if (width <= 0 || height <= 0) {
            return;
        }
        if (picture == null || width != pictureWidth || height != pictureHeight
                || yaw != pictureYaw || pitch != picturePitch) {
            picture = render(width, height, yaw, pitch);
            pictureWidth = width;
            pictureHeight = height;
            pictureYaw = yaw;
            picturePitch = pitch;
        }
        graphics.drawImage(picture, 0, 0, null);
    }

    private BufferedImage render(int width, int height, double yaw, double pitch) {
        int traceWidth = Math.ceilDiv(width, TRACE_STEP);
        int traceHeight = Math.ceilDiv(height, TRACE_STEP);
        SkyboxProjection projection = new SkyboxProjection(yaw, pitch, traceWidth, traceHeight);
        int[] pixels = new int[traceWidth * traceHeight];
        double[] direction = new double[3];
        for (int row = 0; row < traceHeight; row++) {
            for (int column = 0; column < traceWidth; column++) {
                projection.direction(column, row, direction);
                pixels[row * traceWidth + column] =
                        texture.colourToward(direction[0], direction[1], direction[2]);
            }
        }
        BufferedImage traced =
                new BufferedImage(traceWidth, traceHeight, BufferedImage.TYPE_INT_RGB);
        traced.setRGB(0, 0, traceWidth, traceHeight, pixels, 0, traceWidth);

        BufferedImage full = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D drawing = full.createGraphics();
        try {
            drawing.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            drawing.drawImage(traced, 0, 0, traceWidth * TRACE_STEP,
                    traceHeight * TRACE_STEP, null);
        } finally {
            drawing.dispose();
        }
        return full;
    }
}
