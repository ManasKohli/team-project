package interface_adapter.change_skybox;

import use_case.change_skybox.ChangeSkyboxInputBoundary;
import use_case.change_skybox.ChangeSkyboxInputData;

/** Turns the sky picker's actions into change-skybox requests. */
public final class ChangeSkyboxController {

    private final ChangeSkyboxInputBoundary changeSkyboxUseCase;

    /** Creates a controller that sends requests to this use case. */
    public ChangeSkyboxController(ChangeSkyboxInputBoundary changeSkyboxUseCase) {
        this.changeSkyboxUseCase = changeSkyboxUseCase;
    }

    /** Shows the sky with this id. */
    public void choose(String skyboxId) {
        changeSkyboxUseCase.execute(ChangeSkyboxInputData.choose(skyboxId));
    }

    /** Shows a random sky, different from the current one when there is a choice. */
    public void randomize() {
        changeSkyboxUseCase.execute(ChangeSkyboxInputData.random());
    }

    /** Called once when a screen is built: a random sky on app start, the same sky after that. */
    public void startUp() {
        changeSkyboxUseCase.execute(ChangeSkyboxInputData.startUp());
    }
}
