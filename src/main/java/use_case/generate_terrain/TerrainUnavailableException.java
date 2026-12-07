package use_case.generate_terrain;

/** Thrown by any source when it can't give a usable description. */
public class TerrainUnavailableException extends Exception {
    public TerrainUnavailableException(String message) { super(message); }
    public TerrainUnavailableException(String message, Throwable cause) { super(message, cause); }
}