package use_case.drop_object;

import entity.Scene;

/** What the drop-object use case needs from the scene storage. */
public interface DropObjectDataAccessInterface {

    /** Returns the scene the ball is dropped into. */
    Scene getCurrentScene();

    /** Returns whether the current scene's terrain contains this world position. */
    boolean isInsideTerrain(double x, double y);

    /**
     * Returns the height of the ground, or the top of any building or tree, at an in-bounds world
     * position.
     */
    double getSurfaceHeightAt(double x, double y);

    /** Saves a ball edit and returns the number of frames in the resulting rewind history. */
    int saveCurrentScene(Scene scene);
}
