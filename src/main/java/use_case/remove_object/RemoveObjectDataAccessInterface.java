package use_case.remove_object;

import entity.Scene;

public interface RemoveObjectDataAccessInterface {

    Scene getCurrentScene();

    /** Saves a ball edit and returns the number of frames in the resulting rewind history. */
    int saveCurrentScene(Scene scene);
}
