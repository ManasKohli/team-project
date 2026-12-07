package use_case.drop_object;

import entity.Scene;

public interface DropObjectDataAccessInterface {

    Scene getCurrentScene();

    /** Returns whether the current scene's terrain contains this world position. */
    boolean isInsideTerrain(double x, double y);

    /** Returns the height of the ground, or the top of any building or tree, at an in-bounds world position. */
    double getSurfaceHeightAt(double x, double y);

    void saveCurrentScene(Scene scene);
}
