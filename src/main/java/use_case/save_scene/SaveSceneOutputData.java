package use_case.save_scene;

/** The file a scene was saved to, or would replace. */
public final class SaveSceneOutputData {
    private final String filePath;
    private final String fileName;

    /** Creates the output. */
    public SaveSceneOutputData(String filePath, String fileName) {
        this.filePath = filePath;
        this.fileName = fileName;
    }

    public String getFilePath() {
        return filePath;
    }

    public String getFileName() {
        return fileName;
    }
}
