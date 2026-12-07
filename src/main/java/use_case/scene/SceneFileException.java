package use_case.scene;

/** Thrown when a scene file cannot be read, written, or holds invalid values. */
public class SceneFileException extends Exception {
    /** Creates the exception with a message for the user. */
    public SceneFileException(String message) {
        super(message);
    }

    /** Creates the exception with a message for the user and the error that caused it. */
    public SceneFileException(String message, Throwable cause) {
        super(message, cause);
    }
}
