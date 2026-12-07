package use_case.change_skybox;

import java.util.List;

/** Where the change-skybox use case finds the skies it can show and remembers the one on screen. */
public interface ChangeSkyboxDataAccessInterface {

    /** Every sky that can be shown, in the order the user should see them. */
    List<SkyboxOption> availableSkyboxes();

    /**
     * The id of the sky on screen, or null if none has been chosen while the app has been running.
     */
    String getCurrentSkyboxId();

    /** Remembers the id of the sky now on screen. */
    void setCurrentSkyboxId(String skyboxId);
}
