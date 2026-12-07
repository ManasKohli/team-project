package use_case.generate_terrain;

import entity.Scene;

public interface GenerateTerrainDataAccessInterface {
    Scene getCurrentScene();

    /** Makes this the current scene and forgets the Play snapshot of the old one. */
    void replaceCurrentScene(Scene scene);
}