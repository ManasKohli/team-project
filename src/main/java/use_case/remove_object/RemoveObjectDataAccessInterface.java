package use_case.remove_object;

import entity.Scene;

/** What the remove-object use case needs from the scene storage. */
public interface RemoveObjectDataAccessInterface {

    /** Returns the scene balls are removed from. */
    Scene getCurrentScene();

    /** Saves a ball edit and returns the number of frames in the resulting rewind history. */
    int saveCurrentScene(Scene scene);
}
