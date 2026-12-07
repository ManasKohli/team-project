package use_case.save_scene;

import java.util.Objects;

/**
 * The file to save to, the name shown to the user, and whether an existing file may be replaced.
 */
public final class SaveSceneInputData {
    private final String filePath;
    private final String fileName;
    private final boolean overwrite;

    /** Creates the input. The path and name are required. */
    public SaveSceneInputData(String filePath, String fileName, boolean overwrite) {
        this.filePath = Objects.requireNonNull(filePath, "filePath");
        this.fileName = Objects.requireNonNull(fileName, "fileName");
        this.overwrite = overwrite;
    }

    public String getFilePath() {
        return filePath;
    }

    public String getFileName() {
        return fileName;
    }

    /** Returns whether the user has agreed to replace an existing file. */
    public boolean mayOverwrite() {
        return overwrite;
    }
}
