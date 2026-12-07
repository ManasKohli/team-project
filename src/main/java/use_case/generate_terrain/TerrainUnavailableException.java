package use_case.generate_terrain;

/** Thrown by any source when it can't give a usable description. */
public class TerrainUnavailableException extends Exception {
    /** Creates the exception with a message for the user. */
    public TerrainUnavailableException(String message) {
        super(message);
    }

    /** Creates the exception with a message for the user and the error that caused it. */
    public TerrainUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}