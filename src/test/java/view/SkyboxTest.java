package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

class SkyboxTest {

    @Test
    void fillsTheWholePanelAtEveryAngle() {
        int sky = 0x4682c8;
        Skybox skybox = new Skybox((x, y, z) -> sky);
        for (double yaw = -Math.PI; yaw <= Math.PI; yaw += 0.7) {
            for (double pitch = -Math.PI / 2; pitch <= Math.PI / 2; pitch += 0.7) {
                BufferedImage panel = paint(skybox, 301, 151, yaw, pitch);
                for (int[] p : new int[][] {{0, 0}, {300, 0}, {0, 150}, {300, 150}, {150, 75}}) {
                    assertEquals(sky, panel.getRGB(p[0], p[1]) & 0xffffff,
                            "pixel " + p[0] + "," + p[1]);
                }
            }
        }
    }

    @Test
    void redrawsOnlyWhenTheAngleOrSizeChanges() {
        int[] rays = {0};
        Skybox skybox = new Skybox((x, y, z) -> {
            rays[0]++;
            return 0;
        });
        paint(skybox, 100, 80, 0.3, 0.2);
        int once = rays[0];
        assertTrue(once > 0);
        paint(skybox, 100, 80, 0.3, 0.2);
        assertEquals(once, rays[0]);
        paint(skybox, 100, 80, 0.4, 0.2);
        assertEquals(2 * once, rays[0]);
        paint(skybox, 120, 80, 0.4, 0.2);
        assertTrue(rays[0] > 2 * once);
    }

    @Test
    void ignoresAnEmptyPanelAndRejectsMissingTexture() {
        new Skybox((x, y, z) -> 0)
                .paint(new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB)
                .createGraphics(), 0, 0, 0, 0);
        assertThrows(NullPointerException.class, () -> new Skybox(null));
    }

    private static BufferedImage paint(Skybox skybox, int width, int height, double yaw,
            double pitch) {
        BufferedImage panel = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = panel.createGraphics();
        skybox.paint(graphics, width, height, yaw, pitch);
        graphics.dispose();
        return panel;
    }
}
