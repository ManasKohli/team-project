package use_case.change_skybox;

import java.util.List;

public interface ChangeSkyboxDataAccessInterface {

    /** Every sky that can be shown, in the order the user should see them. */
    List<SkyboxOption> availableSkyboxes();

    /** The id of the sky on screen, or null if none has been chosen while the app has been running. */
    String getCurrentSkyboxId();

    void setCurrentSkyboxId(String skyboxId);
}
