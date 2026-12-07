package use_case.remove_object;

import entity.Scene;

public interface RemoveObjectDataAccessInterface {

    Scene getCurrentScene();

    void saveCurrentScene(Scene scene);
}
