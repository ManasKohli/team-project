package data_access;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Objects;

/**
 * The pictures for one sky: either a single panorama photo, or six cube faces. Cube faces are in a
 * standard layout whatever the files were exported as: seen from inside the cube, {@code right} is
 * to the right of {@code front}, the bottom edge of {@code up} and the top edge of {@code down}
 * touch {@code front}, and every side face has the sky at the top.
 */
public record SkyboxImages(BufferedImage panorama, List<BufferedImage> cubeFaces) {
    public static final int FRONT = 0;
    public static final int RIGHT = 1;
    public static final int BACK = 2;
    public static final int LEFT = 3;
    public static final int UP = 4;
    public static final int DOWN = 5;

    /**
     * Checks that the sky is either one panorama or exactly six cube faces, and copies the faces.
     */
    public SkyboxImages {
        if ((panorama == null) == (cubeFaces == null)) {
            throw new IllegalArgumentException("A sky is either one panorama or six cube faces");
        }
        if (cubeFaces != null) {
            cubeFaces = List.copyOf(cubeFaces);
            if (cubeFaces.size() != 6) {
                throw new IllegalArgumentException("A cubemap needs six faces, got "
                        + cubeFaces.size());
            }
        }
    }

    /** Creates a sky from one panorama photo. */
    public static SkyboxImages panorama(BufferedImage panorama) {
        return new SkyboxImages(Objects.requireNonNull(panorama, "panorama"), null);
    }

    /** Faces in the order FRONT, RIGHT, BACK, LEFT, UP, DOWN. */
    public static SkyboxImages cubemap(List<BufferedImage> faces) {
        return new SkyboxImages(null, faces);
    }

    public boolean isCubemap() {
        return cubeFaces != null;
    }
}
