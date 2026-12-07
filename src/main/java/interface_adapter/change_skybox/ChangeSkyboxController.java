package interface_adapter.change_skybox;

import use_case.change_skybox.ChangeSkyboxInputBoundary;
import use_case.change_skybox.ChangeSkyboxInputData;

public final class ChangeSkyboxController {

    private final ChangeSkyboxInputBoundary changeSkyboxUseCase;

    public ChangeSkyboxController(ChangeSkyboxInputBoundary changeSkyboxUseCase) {
        this.changeSkyboxUseCase = changeSkyboxUseCase;
    }

    public void choose(String skyboxId) {
        changeSkyboxUseCase.execute(ChangeSkyboxInputData.choose(skyboxId));
    }

    public void randomize() {
        changeSkyboxUseCase.execute(ChangeSkyboxInputData.random());
    }

    /** Called once when a screen is built: a random sky on app start, the same sky after that. */
    public void startUp() {
        changeSkyboxUseCase.execute(ChangeSkyboxInputData.startUp());
    }
}
