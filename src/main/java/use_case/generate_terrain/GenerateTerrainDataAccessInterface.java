package use_case.generate_terrain;

import entity.Scene;

/** What the generate-terrain use case needs from the scene storage. */
public interface GenerateTerrainDataAccessInterface {
    /** Returns the scene on screen, whose gravity and speed the new scene keeps. */
    Scene getCurrentScene();

    /** Makes this the current scene and forgets the Play snapshot of the old one. */
    void replaceCurrentScene(Scene scene);
}