package data_access;

import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.imageio.ImageIO;
import use_case.change_skybox.ChangeSkyboxDataAccessInterface;
import use_case.change_skybox.SkyboxOption;

/**
 * The skies bundled with the app, listed in a classpath index file, and the one on screen. Each
 * index line is {@code id | panorama or cubemap | display name | resource path}; a cubemap's path
 * is the prefix its six faces share, before {@code _ft.jpg}, {@code _bk.jpg} and so on. The most
 * recently loaded sky's pictures are kept, so switching scenes does not read them again.
 */
public final class SkyboxRepository implements ChangeSkyboxDataAccessInterface {
    public static final String DEFAULT_INDEX = "/texture/skyboxes.txt";

    /**
     * File suffixes in FRONT, RIGHT, BACK, LEFT, UP, DOWN order. The bundled pack names its faces
     * mirrored: facing {@code ft}, the {@code lf} face is on the right.
     */
    private static final String[] FACE_SUFFIXES = {"ft", "lf", "bk", "rt", "up", "dn"};

    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private String currentSkyboxId;
    private String cachedId;
    private SkyboxImages cachedImages;

    /** Creates a repository for the skies listed in the default index file. */
    public SkyboxRepository() {
        this(DEFAULT_INDEX);
    }

    /** Creates a repository for the skies listed in this classpath index file. */
    public SkyboxRepository(String indexResource) {
        for (Entry entry : readIndex(indexResource)) {
            entries.put(entry.id, entry);
        }
    }

    @Override
    public synchronized List<SkyboxOption> availableSkyboxes() {
        List<SkyboxOption> options = new ArrayList<>();
        for (Entry entry : entries.values()) {
            options.add(new SkyboxOption(entry.id, entry.name));
        }
        return options;
    }

    @Override
    public synchronized String getCurrentSkyboxId() {
        return currentSkyboxId;
    }

    @Override
    public synchronized void setCurrentSkyboxId(String skyboxId) {
        currentSkyboxId = skyboxId;
    }

    /**
     * The pictures for a sky, or empty if the id is unknown or a picture is missing or unreadable.
     */
    public synchronized Optional<SkyboxImages> loadImages(String skyboxId) {
        if (skyboxId != null && skyboxId.equals(cachedId)) {
            return Optional.of(cachedImages);
        }
        Entry entry = entries.get(skyboxId);
        if (entry == null) {
            return Optional.empty();
        }
        try {
            SkyboxImages images = entry.cubemap ? readCubemap(entry.path)
                    : SkyboxImages.panorama(readImage(entry.path));
            cachedId = skyboxId;
            cachedImages = images;
            return Optional.of(images);
        } catch (IOException | UncheckedIOException e) {
            System.err.println("Could not read skybox " + skyboxId + ": " + e.getMessage());
            return Optional.empty();
        }
    }

    static SkyboxImages readCubemap(String prefix) throws IOException {
        if (!prefix.matches("/texture/cubemaps/[A-Za-z0-9_-]+")) {
            throw new IOException("Invalid cubemap resource prefix");
        }
        List<BufferedImage> faces = new ArrayList<>();
        for (String suffix : FACE_SUFFIXES) {
            faces.add(readImage(prefix + "_" + suffix + ".jpg"));
        }
        // The pack's up and down faces both have the front face along their right edge.
        faces.set(SkyboxImages.UP, rotateClockwise(faces.get(SkyboxImages.UP)));
        faces.set(SkyboxImages.DOWN, rotateAnticlockwise(faces.get(SkyboxImages.DOWN)));
        return SkyboxImages.cubemap(faces);
    }

    private static BufferedImage readImage(String resource) throws IOException {
        try (InputStream in = SkyboxRepository.class.getResourceAsStream(resource)) {
            if (in == null) {
                throw new IOException("not found on the classpath: " + resource);
            }
            BufferedImage image = ImageIO.read(in);
            if (image == null) {
                throw new IOException("not a readable image: " + resource);
            }
            return image;
        }
    }

    static BufferedImage rotateClockwise(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        BufferedImage rotated = new BufferedImage(height, width, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                rotated.setRGB(height - 1 - y, x, image.getRGB(x, y));
            }
        }
        return rotated;
    }

    static BufferedImage rotateAnticlockwise(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        BufferedImage rotated = new BufferedImage(height, width, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                rotated.setRGB(y, width - 1 - x, image.getRGB(x, y));
            }
        }
        return rotated;
    }

    private static List<Entry> readIndex(String resource) {
        List<Entry> result = new ArrayList<>();
        InputStream in = SkyboxRepository.class.getResourceAsStream(resource);
        if (in == null) {
            System.err.println("Skybox index not found on the classpath: " + resource);
            return result;
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in,
                StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.strip();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split("\\|");
                if (parts.length != 4) {
                    System.err.println("Skipping malformed skybox index line: " + line);
                    continue;
                }
                String kind = parts[1].strip();
                if (!kind.equals("cubemap") && !kind.equals("panorama")) {
                    System.err.println("Skipping skybox of unknown kind: " + line);
                    continue;
                }
                result.add(new Entry(parts[0].strip(), kind.equals("cubemap"), parts[2].strip(),
                        parts[3].strip()));
            }
        } catch (IOException e) {
            System.err.println("Could not read skybox index " + resource + ": " + e.getMessage());
        }
        return result;
    }

    private record Entry(String id, boolean cubemap, String name, String path) {
    }
}
