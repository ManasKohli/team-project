package use_case.load_scene;

import java.util.Objects;

/** The file to load: its full path, and the name shown to the user. */
public final class LoadSceneInputData {
    private final String filePath;
    private final String fileName;

    /** Creates the input. Both values are required. */
    public LoadSceneInputData(String filePath, String fileName) {
        this.filePath = Objects.requireNonNull(filePath, "filePath");
        this.fileName = Objects.requireNonNull(fileName, "fileName");
    }

    public String getFilePath() {
        return filePath;
    }

    public String getFileName() {
        return fileName;
    }
}
