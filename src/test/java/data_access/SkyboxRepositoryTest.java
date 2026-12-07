package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.change_skybox.SkyboxOption;

class SkyboxRepositoryTest {

    @Test
    void listsTheBundledSkies() {
        List<SkyboxOption> options = new SkyboxRepository().availableSkyboxes();
        assertEquals(17, options.size());
        assertEquals(new SkyboxOption("sunset", "Sunset clouds"), options.get(0));
        assertEquals("Sky 01 (2 May 2025, 17:01)", options.get(1).name());
    }

    @Test
    void everyBundledSkyLoads() {
        SkyboxRepository skies = new SkyboxRepository();
        for (SkyboxOption option : skies.availableSkyboxes()) {
            assertTrue(skies.loadImages(option.id()).isPresent(), option.id());
        }
    }

    @Test
    void rejectsInvalidCubemapPrefixesBeforeReadingFaces() {
        for (String prefix : List.of("/texture/cubemaps/", "/texture/other/sky",
                "/texture/cubemaps/..", "/texture/cubemaps/sub/sky",
                "/texture/cubemaps/sub\\sky", "/texture/cubemaps/sky.jpg")) {
            IOException error = assertThrows(IOException.class,
                    () -> SkyboxRepository.readCubemap(prefix), prefix);
            assertEquals("Invalid cubemap resource prefix", error.getMessage(), prefix);
        }
    }

    @Test
    void cubemapHasSixSquareFacesAndIsReadOnce() {
        SkyboxRepository skies = new SkyboxRepository();
        SkyboxImages images = skies.loadImages("20250701_162804_0694").orElseThrow();
        assertTrue(images.isCubemap());
        assertEquals(6, images.cubeFaces().size());
        for (BufferedImage face : images.cubeFaces()) {
            assertEquals(face.getWidth(), face.getHeight());
        }
        assertSame(images, skies.loadImages("20250701_162804_0694").orElseThrow());
    }

    @Test
    void thePanoramaIsOnePicture() {
        SkyboxImages images = new SkyboxRepository().loadImages("sunset").orElseThrow();
        assertFalse(images.isCubemap());
        assertTrue(images.panorama().getWidth() > 2 * images.panorama().getHeight());
    }

    @Test
    void unknownSkiesAndMissingIndexAreEmpty() {
        assertTrue(new SkyboxRepository().loadImages("nope").isEmpty());
        assertTrue(new SkyboxRepository().loadImages(null).isEmpty());
        assertTrue(new SkyboxRepository("/texture/missing-index.txt")
                .availableSkyboxes().isEmpty());
    }

    @Test
    void remembersTheCurrentSky() {
        SkyboxRepository skies = new SkyboxRepository();
        assertNull(skies.getCurrentSkyboxId());
        skies.setCurrentSkyboxId("sunset");
        assertEquals("sunset", skies.getCurrentSkyboxId());
    }

    @Test
    void rotationsTurnQuarterEachWay() {
        // 2 wide, 1 tall: left pixel 1, right pixel 2.
        BufferedImage image = new BufferedImage(2, 1, BufferedImage.TYPE_INT_RGB);
        image.setRGB(0, 0, 1);
        image.setRGB(1, 0, 2);

        BufferedImage clockwise = SkyboxRepository.rotateClockwise(image);
        assertEquals(1, clockwise.getWidth());
        assertEquals(2, clockwise.getHeight());
        assertEquals(1, clockwise.getRGB(0, 0) & 0xffffff);
        assertEquals(2, clockwise.getRGB(0, 1) & 0xffffff);

        BufferedImage anticlockwise = SkyboxRepository.rotateAnticlockwise(image);
        assertEquals(2, anticlockwise.getRGB(0, 0) & 0xffffff);
        assertEquals(1, anticlockwise.getRGB(0, 1) & 0xffffff);
    }
}
