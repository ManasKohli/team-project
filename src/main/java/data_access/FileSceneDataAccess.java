package data_access;

import com.google.gson.JsonParseException;
import entity.Scene;
import entity.Terrain;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import use_case.load_scene.LoadSceneDataAccessInterface;
import use_case.save_scene.SaveSceneDataAccessInterface;
import use_case.scene.SceneFileException;
import use_case.scene.SceneViewData.HeightGrid;

/** Saves the current scene to a JSON file and loads scenes back from one. */
public final class FileSceneDataAccess
        implements SaveSceneDataAccessInterface, LoadSceneDataAccessInterface {
    private final InMemorySceneDataAccess scenes;
    private final TerrainMapper terrainMapper;

    /**
     * Creates file storage for the scenes held in memory, using this mapper for terrain heights.
     */
    public FileSceneDataAccess(InMemorySceneDataAccess scenes, TerrainMapper terrainMapper) {
        this.scenes = scenes;
        this.terrainMapper = terrainMapper;
    }

    /** Maps terrain samples between the team entity and the scene file format. */
    public interface TerrainMapper {
        /** Returns the height grid for this terrain. */
        HeightGrid toHeightGrid(Terrain terrain);

        /** Returns the terrain for this height grid. */
        Terrain toTerrain(HeightGrid grid);
    }

    @Override
    public HeightGrid getHeightGrid(Terrain terrain) throws SceneFileException {
        HeightGrid grid = terrainMapper.toHeightGrid(terrain);
        if (grid == null) {
            throw new SceneFileException("No height data is available for this terrain.");
        }
        return grid;
    }

    @Override
    public Scene getCurrentScene() {
        return scenes.getCurrentScene();
    }

    @Override
    public void replaceCurrentScene(Scene scene) {
        scenes.replaceCurrentScene(scene);
    }

    @Override
    public boolean save(String filePath, Scene scene, boolean overwrite) throws SceneFileException {
        Path path = selectedPath(filePath);
        try {
            String contents = SceneFileJson.encode(scene, getHeightGrid(scene.getTerrain()))
                    + System.lineSeparator();
            return writeFile(path, contents, overwrite);
        } catch (IOException | SecurityException e) {
            throw new SceneFileException("Could not write the scene file.", e);
        } catch (JsonParseException | IllegalArgumentException | NullPointerException e) {
            throw new SceneFileException("The current scene contains invalid data.", e);
        }
    }

    @Override
    public Scene load(String filePath) throws SceneFileException {
        Path path = selectedPath(filePath);
        try {
            return SceneFileJson.decode(Files.readString(path), terrainMapper);
        } catch (NoSuchFileException e) {
            throw new SceneFileException("The scene file could not be found.", e);
        } catch (IOException | SecurityException e) {
            throw new SceneFileException("Could not read the scene file.", e);
        } catch (JsonParseException | IllegalStateException | IllegalArgumentException
                | ArithmeticException e) {
            throw new SceneFileException("The file does not contain a valid scene.", e);
        }
    }

    private static Path selectedPath(String filePath) throws SceneFileException {
        try {
            Path path = Path.of(filePath).toAbsolutePath();
            if (filePath.isEmpty() || path.getFileName() == null) {
                throw new SceneFileException("Choose a scene file.");
            }
            return path;
        } catch (InvalidPathException | SecurityException e) {
            throw new SceneFileException("The scene file path is invalid.", e);
        }
    }

    private static boolean writeFile(Path path, String contents, boolean overwrite)
            throws IOException {
        Path temp = Files.createTempFile(path.getParent(), "scene-", ".tmp");
        try {
            Files.writeString(temp, contents);
            if (!overwrite) {
                try {
                    Files.move(temp, path);
                    return true;
                } catch (FileAlreadyExistsException e) {
                    return false;
                }
            }
            try {
                Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
